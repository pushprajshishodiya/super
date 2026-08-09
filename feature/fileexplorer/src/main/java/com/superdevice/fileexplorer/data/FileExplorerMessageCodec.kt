package com.superdevice.fileexplorer.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Encodes/decodes [FileExplorerMessage]s to/from the raw bytes sent over
 * a [com.superdevice.core.network.transport.PeerTransport]. Same binary
 * (not JSON) framing style as `core:security`'s `PairingMessageCodec`,
 * for the same reasons: compact, and testable on a plain JVM with no
 * Android framework dependency.
 */
object FileExplorerMessageCodec {

    fun encode(message: FileExplorerMessage): ByteArray {
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(bytes)
        out.writeByte(message.type.toInt())
        writeUtf8(out, message.requestId)
        when (message) {
            is FileExplorerMessage.ListDirectoryRequest -> writeUtf8(out, message.path)
            is FileExplorerMessage.ListDirectoryResponse -> writeEntries(out, message.entries)
            is FileExplorerMessage.DeleteRequest -> writeUtf8(out, message.path)
            is FileExplorerMessage.RenameRequest -> {
                writeUtf8(out, message.path)
                writeUtf8(out, message.newName)
            }
            is FileExplorerMessage.OperationResult -> {
                out.writeBoolean(message.success)
                writeNullableUtf8(out, message.errorMessage)
            }
            is FileExplorerMessage.DownloadRequest -> writeUtf8(out, message.path)
            is FileExplorerMessage.DownloadStart -> {
                out.writeBoolean(message.success)
                writeUtf8(out, message.fileName)
                out.writeLong(message.totalBytes)
                writeNullableUtf8(out, message.errorMessage)
            }
            is FileExplorerMessage.DownloadChunk -> {
                out.writeInt(message.sequenceNumber)
                out.writeBoolean(message.isLast)
                writeLengthPrefixedBytes(out, message.bytes)
            }
            is FileExplorerMessage.Error -> writeUtf8(out, message.message)
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): FileExplorerMessage {
        val input = DataInputStream(ByteArrayInputStream(bytes))
        val type = input.readByte()
        val requestId = readUtf8(input)
        return when (type) {
            FileExplorerMessage.TYPE_LIST_REQUEST ->
                FileExplorerMessage.ListDirectoryRequest(requestId, readUtf8(input))
            FileExplorerMessage.TYPE_LIST_RESPONSE ->
                FileExplorerMessage.ListDirectoryResponse(requestId, readEntries(input))
            FileExplorerMessage.TYPE_DELETE_REQUEST ->
                FileExplorerMessage.DeleteRequest(requestId, readUtf8(input))
            FileExplorerMessage.TYPE_RENAME_REQUEST ->
                FileExplorerMessage.RenameRequest(requestId, readUtf8(input), readUtf8(input))
            FileExplorerMessage.TYPE_OPERATION_RESULT ->
                FileExplorerMessage.OperationResult(requestId, input.readBoolean(), readNullableUtf8(input))
            FileExplorerMessage.TYPE_DOWNLOAD_REQUEST ->
                FileExplorerMessage.DownloadRequest(requestId, readUtf8(input))
            FileExplorerMessage.TYPE_DOWNLOAD_START ->
                FileExplorerMessage.DownloadStart(
                    requestId,
                    input.readBoolean(),
                    readUtf8(input),
                    input.readLong(),
                    readNullableUtf8(input),
                )
            FileExplorerMessage.TYPE_DOWNLOAD_CHUNK ->
                FileExplorerMessage.DownloadChunk(
                    requestId,
                    input.readInt(),
                    input.readBoolean(),
                    readLengthPrefixedBytes(input),
                )
            FileExplorerMessage.TYPE_ERROR ->
                FileExplorerMessage.Error(requestId, readUtf8(input))
            else -> throw IllegalArgumentException("Unknown file explorer message type: $type")
        }
    }

    private fun writeEntries(out: DataOutputStream, entries: List<RemoteFileEntry>) {
        out.writeShort(entries.size)
        for (entry in entries) {
            writeUtf8(out, entry.name)
            writeUtf8(out, entry.path)
            out.writeBoolean(entry.isDirectory)
            out.writeLong(entry.sizeBytes)
            out.writeLong(entry.lastModifiedEpochMs)
        }
    }

    private fun readEntries(input: DataInputStream): List<RemoteFileEntry> {
        val count = input.readUnsignedShort()
        return (0 until count).map {
            RemoteFileEntry(
                name = readUtf8(input),
                path = readUtf8(input),
                isDirectory = input.readBoolean(),
                sizeBytes = input.readLong(),
                lastModifiedEpochMs = input.readLong(),
            )
        }
    }

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        require(bytes.size <= 65535) { "String field too long: ${bytes.size} bytes" }
        out.writeShort(bytes.size)
        out.write(bytes)
    }

    private fun readUtf8(input: DataInputStream): String {
        val length = input.readUnsignedShort()
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun writeNullableUtf8(out: DataOutputStream, value: String?) {
        out.writeBoolean(value != null)
        if (value != null) writeUtf8(out, value)
    }

    private fun readNullableUtf8(input: DataInputStream): String? =
        if (input.readBoolean()) readUtf8(input) else null

    private fun writeLengthPrefixedBytes(out: DataOutputStream, value: ByteArray) {
        require(value.size <= FileExplorerMessage.DOWNLOAD_CHUNK_SIZE_BYTES) {
            "Chunk too large: ${value.size} bytes (max ${FileExplorerMessage.DOWNLOAD_CHUNK_SIZE_BYTES})"
        }
        out.writeInt(value.size)
        out.write(value)
    }

    private fun readLengthPrefixedBytes(input: DataInputStream): ByteArray {
        val length = input.readInt()
        require(length in 0..FileExplorerMessage.DOWNLOAD_CHUNK_SIZE_BYTES) { "Peer sent an invalid chunk length: $length" }
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return bytes
    }
}
