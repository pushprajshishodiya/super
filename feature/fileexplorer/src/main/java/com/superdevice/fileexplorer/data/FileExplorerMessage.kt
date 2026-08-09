package com.superdevice.fileexplorer.data

/**
 * One entry in a remote directory listing. [path] is always relative to
 * the peer's shared root (e.g. "Photos/2024/vacation.jpg"), never an
 * absolute filesystem path -- the peer's actual filesystem layout is
 * never exposed, only whatever lives inside the folder they chose to
 * share (see `SafFileAccess`'s KDoc for why that's the only folder any
 * peer can ever reach).
 */
data class RemoteFileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedEpochMs: Long,
)

/**
 * Every message in the file-explorer protocol. This rides on top of an
 * already-connected [com.superdevice.core.network.transport.PeerTransport]
 * (in practice, `WifiDirectTransport`) -- this protocol has no discovery
 * or connection logic of its own.
 *
 * Every request carries a [requestId] so responses (and, for downloads,
 * a stream of chunk messages) can be matched back to the call that sent
 * them even though a single transport connection carries the traffic
 * for both directions of browsing at once (either peer can be browsing
 * the other's shared folder, or both, over the same link).
 */
sealed class FileExplorerMessage {
    abstract val requestId: String
    abstract val type: Byte

    data class ListDirectoryRequest(override val requestId: String, val path: String) : FileExplorerMessage() {
        override val type = TYPE_LIST_REQUEST
    }

    data class ListDirectoryResponse(override val requestId: String, val entries: List<RemoteFileEntry>) : FileExplorerMessage() {
        override val type = TYPE_LIST_RESPONSE
    }

    data class DeleteRequest(override val requestId: String, val path: String) : FileExplorerMessage() {
        override val type = TYPE_DELETE_REQUEST
    }

    data class RenameRequest(override val requestId: String, val path: String, val newName: String) : FileExplorerMessage() {
        override val type = TYPE_RENAME_REQUEST
    }

    /** Sent in response to both Delete and Rename requests -- both are just "did it work" operations. */
    data class OperationResult(override val requestId: String, val success: Boolean, val errorMessage: String?) : FileExplorerMessage() {
        override val type = TYPE_OPERATION_RESULT
    }

    data class DownloadRequest(override val requestId: String, val path: String) : FileExplorerMessage() {
        override val type = TYPE_DOWNLOAD_REQUEST
    }

    /** Announces the transfer is starting (or failing before it starts); actual bytes follow as [DownloadChunk] messages. */
    data class DownloadStart(override val requestId: String, val success: Boolean, val fileName: String, val totalBytes: Long, val errorMessage: String?) : FileExplorerMessage() {
        override val type = TYPE_DOWNLOAD_START
    }

    data class DownloadChunk(override val requestId: String, val sequenceNumber: Int, val isLast: Boolean, val bytes: ByteArray) : FileExplorerMessage() {
        override val type = TYPE_DOWNLOAD_CHUNK
    }

    /** Generic failure for a request that doesn't fit OperationResult/DownloadStart (e.g. peer has nothing shared at all). */
    data class Error(override val requestId: String, val message: String) : FileExplorerMessage() {
        override val type = TYPE_ERROR
    }

    companion object {
        const val TYPE_LIST_REQUEST: Byte = 0x10
        const val TYPE_LIST_RESPONSE: Byte = 0x11
        const val TYPE_DELETE_REQUEST: Byte = 0x12
        const val TYPE_RENAME_REQUEST: Byte = 0x13
        const val TYPE_OPERATION_RESULT: Byte = 0x14
        const val TYPE_DOWNLOAD_REQUEST: Byte = 0x15
        const val TYPE_DOWNLOAD_START: Byte = 0x16
        const val TYPE_DOWNLOAD_CHUNK: Byte = 0x17
        const val TYPE_ERROR: Byte = 0x18

        /** Chunk size for download transfers. Small enough to stay well under PeerTransport's per-frame limits with room for other traffic interleaved on the same connection. */
        const val DOWNLOAD_CHUNK_SIZE_BYTES = 32 * 1024
    }
}
