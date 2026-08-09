package com.superdevice.fileexplorer.data

import android.content.Context
import com.superdevice.core.common.di.ApplicationScope
import com.superdevice.core.network.model.ConnectionState
import com.superdevice.core.network.transport.WifiDirectTransportQualifier
import com.superdevice.core.network.transport.PeerTransport
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Orchestrates the file-explorer protocol (`FileExplorerMessage`) over an
 * already-connected [PeerTransport]. A single instance handles BOTH
 * directions at once: serving this device's shared folder to whichever
 * peer asks, and this device's own outgoing browse/download/delete/
 * rename requests to the peer -- both roles share the same underlying
 * Wi-Fi Direct socket, since `PeerTransport` only models one connection
 * at a time.
 *
 * ## Concurrency model
 * A single "message pump" coroutine (`ensurePumpStarted`) collects every
 * incoming frame and either (a) serves it, if it's a request from the
 * peer, or (b) completes a pending [CompletableDeferred], if it's a
 * response to one of *our* outgoing requests. [pendingResponses] and
 * [activeDownloads] are the correlation tables that make this work over
 * one shared stream of incoming messages.
 *
 * ## Known gaps (tracked, not hidden)
 * - No encryption on top of the raw socket yet -- same gap `core:network`'s
 *   README already documents for `WifiDirectTransport` generally.
 * - No resume-on-disconnect for interrupted downloads.
 * - Only one shared folder per device (see `SafFileAccess`'s KDoc for why).
 */
@Singleton
class FileExplorerRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @WifiDirectTransportQualifier private val transport: PeerTransport,
    private val safFileAccess: SafFileAccess,
    private val sharedFolderPreferences: SharedFolderPreferences,
    @ApplicationScope private val applicationScope: CoroutineScope,
) {
    private val pendingResponses = ConcurrentHashMap<String, CompletableDeferred<FileExplorerMessage>>()
    private val activeDownloads = ConcurrentHashMap<String, DownloadSink>()
    private var pumpJob: Job? = null

    private class DownloadSink(
        val outputStream: OutputStream,
        val destinationFile: File,
        val deferred: CompletableDeferred<Result<File>>,
    )

    // ---- Client side: browsing the peer's shared folder ----

    fun observeConnectionState(): Flow<ConnectionState> = transport.observeConnectionState()

    suspend fun listDirectory(path: String): Result<List<RemoteFileEntry>> {
        ensurePumpStarted()
        return when (val response = sendRequestAndAwait(FileExplorerMessage.ListDirectoryRequest(newRequestId(), path))) {
            is Outcome.Success -> when (val message = response.value) {
                is FileExplorerMessage.ListDirectoryResponse -> Result.success(message.entries)
                is FileExplorerMessage.Error -> Result.failure(IOException(message.message))
                else -> Result.failure(IllegalStateException("Unexpected response to list request"))
            }
            is Outcome.Failure -> Result.failure(response.error)
        }
    }

    suspend fun deleteRemote(path: String): Result<Unit> {
        ensurePumpStarted()
        return when (val response = sendRequestAndAwait(FileExplorerMessage.DeleteRequest(newRequestId(), path))) {
            is Outcome.Success -> operationResultToResult(response.value)
            is Outcome.Failure -> Result.failure(response.error)
        }
    }

    suspend fun renameRemote(path: String, newName: String): Result<Unit> {
        ensurePumpStarted()
        return when (val response = sendRequestAndAwait(FileExplorerMessage.RenameRequest(newRequestId(), path, newName))) {
            is Outcome.Success -> operationResultToResult(response.value)
            is Outcome.Failure -> Result.failure(response.error)
        }
    }

    /** Downloads a file from the peer's shared folder into this app's own external files directory. Returns the local [File] on success. */
    suspend fun downloadFile(path: String): Result<File> {
        ensurePumpStarted()
        val requestId = newRequestId()
        val startDeferred = CompletableDeferred<FileExplorerMessage>()
        pendingResponses[requestId] = startDeferred

        val sendResult = transport.send(FileExplorerMessageCodec.encode(FileExplorerMessage.DownloadRequest(requestId, path)))
        if (sendResult.isFailure) {
            pendingResponses.remove(requestId)
            return Result.failure(sendResult.exceptionOrNull() ?: IOException("Failed to send download request"))
        }

        val startMessage = withTimeoutOrNull(REQUEST_TIMEOUT_MS) { startDeferred.await() }
        pendingResponses.remove(requestId)
        val start = when (startMessage) {
            null -> return Result.failure(TimeoutException("Peer did not respond to the download request"))
            is FileExplorerMessage.Error -> return Result.failure(IOException(startMessage.message))
            is FileExplorerMessage.DownloadStart -> startMessage
            else -> return Result.failure(IllegalStateException("Unexpected response to download request"))
        }
        if (!start.success) {
            return Result.failure(IOException(start.errorMessage ?: "Peer declined the download"))
        }

        val destinationDir = context.getExternalFilesDir(DOWNLOAD_SUBDIRECTORY)
            ?: File(context.filesDir, DOWNLOAD_SUBDIRECTORY)
        destinationDir.mkdirs()
        val destinationFile = uniqueDestinationFile(destinationDir, start.fileName)

        val downloadDeferred = CompletableDeferred<Result<File>>()
        val sink = withContext(Dispatchers.IO) {
            DownloadSink(destinationFile.outputStream(), destinationFile, downloadDeferred)
        }
        activeDownloads[requestId] = sink

        val result = withTimeoutOrNull(DOWNLOAD_TIMEOUT_MS) { downloadDeferred.await() }
        activeDownloads.remove(requestId)
        return result ?: run {
            runCatching { sink.outputStream.close() }
            Result.failure(TimeoutException("Download timed out"))
        }
    }

    // ---- Host side: serving this device's own shared folder ----

    private fun handleIncoming(message: FileExplorerMessage) {
        when (message) {
            is FileExplorerMessage.ListDirectoryRequest -> serveListDirectory(message)
            is FileExplorerMessage.DeleteRequest -> serveDelete(message)
            is FileExplorerMessage.RenameRequest -> serveRename(message)
            is FileExplorerMessage.DownloadRequest -> applicationScope.launch(Dispatchers.IO) { serveDownload(message) }

            // Responses/chunks to OUR outgoing requests: complete whatever's waiting.
            is FileExplorerMessage.ListDirectoryResponse -> completeResponse(message.requestId, message)
            is FileExplorerMessage.OperationResult -> completeResponse(message.requestId, message)
            is FileExplorerMessage.DownloadStart -> completeResponse(message.requestId, message)
            is FileExplorerMessage.Error -> completeResponse(message.requestId, message)
            is FileExplorerMessage.DownloadChunk -> handleDownloadChunk(message)
        }
    }

    private fun serveListDirectory(request: FileExplorerMessage.ListDirectoryRequest) {
        val treeUri = sharedFolderPreferences.sharedTreeUri.value
        val response = if (treeUri == null) {
            FileExplorerMessage.Error(request.requestId, "This device isn't sharing a folder right now")
        } else {
            FileExplorerMessage.ListDirectoryResponse(request.requestId, safFileAccess.listChildren(treeUri, request.path))
        }
        applicationScope.launch { transport.send(FileExplorerMessageCodec.encode(response)) }
    }

    private fun serveDelete(request: FileExplorerMessage.DeleteRequest) {
        val treeUri = sharedFolderPreferences.sharedTreeUri.value
        val response = if (treeUri == null) {
            FileExplorerMessage.Error(request.requestId, "This device isn't sharing a folder right now")
        } else {
            val result = safFileAccess.delete(treeUri, request.path)
            FileExplorerMessage.OperationResult(request.requestId, result.isSuccess, result.exceptionOrNull()?.message)
        }
        applicationScope.launch { transport.send(FileExplorerMessageCodec.encode(response)) }
    }

    private fun serveRename(request: FileExplorerMessage.RenameRequest) {
        val treeUri = sharedFolderPreferences.sharedTreeUri.value
        val response = if (treeUri == null) {
            FileExplorerMessage.Error(request.requestId, "This device isn't sharing a folder right now")
        } else {
            val result = safFileAccess.rename(treeUri, request.path, request.newName)
            FileExplorerMessage.OperationResult(request.requestId, result.isSuccess, result.exceptionOrNull()?.message)
        }
        applicationScope.launch { transport.send(FileExplorerMessageCodec.encode(response)) }
    }

    private suspend fun serveDownload(request: FileExplorerMessage.DownloadRequest) {
        val treeUri = sharedFolderPreferences.sharedTreeUri.value
        if (treeUri == null) {
            transport.send(FileExplorerMessageCodec.encode(FileExplorerMessage.Error(request.requestId, "This device isn't sharing a folder right now")))
            return
        }
        val input = safFileAccess.openInputStream(treeUri, request.path)
        if (input == null) {
            transport.send(FileExplorerMessageCodec.encode(FileExplorerMessage.Error(request.requestId, "File not found")))
            return
        }

        val fileName = request.path.substringAfterLast('/')
        val totalBytes = safFileAccess.fileSize(treeUri, request.path)
        transport.send(
            FileExplorerMessageCodec.encode(
                FileExplorerMessage.DownloadStart(request.requestId, success = true, fileName = fileName, totalBytes = totalBytes, errorMessage = null),
            ),
        )

        input.use { stream ->
            val buffer = ByteArray(FileExplorerMessage.DOWNLOAD_CHUNK_SIZE_BYTES)
            var sequenceNumber = 0
            while (true) {
                val bytesRead = stream.read(buffer)
                if (bytesRead <= 0) {
                    // Signal completion with an empty, isLast=true chunk.
                    transport.send(
                        FileExplorerMessageCodec.encode(
                            FileExplorerMessage.DownloadChunk(request.requestId, sequenceNumber, isLast = true, bytes = ByteArray(0)),
                        ),
                    )
                    break
                }
                val chunk = buffer.copyOf(bytesRead)
                transport.send(
                    FileExplorerMessageCodec.encode(
                        FileExplorerMessage.DownloadChunk(request.requestId, sequenceNumber, isLast = false, bytes = chunk),
                    ),
                )
                sequenceNumber++
            }
        }
    }

    private fun handleDownloadChunk(chunk: FileExplorerMessage.DownloadChunk) {
        val sink = activeDownloads[chunk.requestId] ?: return
        if (chunk.bytes.isNotEmpty()) {
            runCatching { sink.outputStream.write(chunk.bytes) }
        }
        if (chunk.isLast) {
            runCatching { sink.outputStream.close() }
            sink.deferred.complete(Result.success(sink.destinationFile))
        }
    }

    // ---- Shared plumbing ----

    private fun ensurePumpStarted() {
        if (pumpJob != null) return
        pumpJob = applicationScope.launch {
            transport.receive().collect { frame ->
                val message = runCatching { FileExplorerMessageCodec.decode(frame) }.getOrNull() ?: return@collect
                handleIncoming(message)
            }
        }
    }

    private suspend fun sendRequestAndAwait(request: FileExplorerMessage): Outcome<FileExplorerMessage> {
        val deferred = CompletableDeferred<FileExplorerMessage>()
        pendingResponses[request.requestId] = deferred

        val sendResult = transport.send(FileExplorerMessageCodec.encode(request))
        if (sendResult.isFailure) {
            pendingResponses.remove(request.requestId)
            return Outcome.Failure(sendResult.exceptionOrNull() ?: IOException("Failed to send request"))
        }

        val response = withTimeoutOrNull(REQUEST_TIMEOUT_MS) { deferred.await() }
        pendingResponses.remove(request.requestId)
        return response?.let { Outcome.Success(it) } ?: Outcome.Failure(TimeoutException("Peer did not respond in time"))
    }

    private fun completeResponse(requestId: String, message: FileExplorerMessage) {
        pendingResponses.remove(requestId)?.complete(message)
    }

    private fun operationResultToResult(message: FileExplorerMessage): Result<Unit> = when (message) {
        is FileExplorerMessage.OperationResult ->
            if (message.success) Result.success(Unit) else Result.failure(IOException(message.errorMessage ?: "Operation failed"))
        is FileExplorerMessage.Error -> Result.failure(IOException(message.message))
        else -> Result.failure(IllegalStateException("Unexpected response type"))
    }

    private fun uniqueDestinationFile(dir: File, desiredName: String): File {
        var candidate = File(dir, desiredName)
        var counter = 1
        val dotIndex = desiredName.lastIndexOf('.')
        val base = if (dotIndex > 0) desiredName.substring(0, dotIndex) else desiredName
        val extension = if (dotIndex > 0) desiredName.substring(dotIndex) else ""
        while (candidate.exists()) {
            candidate = File(dir, "$base ($counter)$extension")
            counter++
        }
        return candidate
    }

    private fun newRequestId(): String = UUID.randomUUID().toString()

    /** Distinct from kotlin.Result so sendRequestAndAwait can carry either a decoded message or an error uniformly, without kotlin.Result's "success value must not be Result itself" restriction getting in the way. */
    private sealed class Outcome<out T> {
        data class Success<T>(val value: T) : Outcome<T>()
        data class Failure(val error: Throwable) : Outcome<Nothing>()
    }

    private companion object {
        const val REQUEST_TIMEOUT_MS = 15_000L
        const val DOWNLOAD_TIMEOUT_MS = 120_000L
        const val DOWNLOAD_SUBDIRECTORY = "downloads"
    }
}
