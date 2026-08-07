package com.superdevice.core.network.transport.wifidirect

import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

/**
 * TCP is a byte stream, not a message stream -- without framing,
 * `read()` can return a chunk boundary that lands in the middle of one
 * logical `send()` call. This wraps every payload with a 4-byte
 * big-endian length prefix so [readFrame] always returns exactly what a
 * peer's [writeFrame] call sent, once TLS is layered on this later on.
 *
 * Kept as free functions over [InputStream]/[OutputStream] (not tied to
 * [java.net.Socket]) so it's testable with plain in-memory streams
 * without opening a real socket.
 */
object SocketFrameIo {

    /** 16 MiB. Generous for clipboard/control messages; file-transfer chunks should be sized under this by the caller. */
    const val MAX_FRAME_SIZE_BYTES = 16 * 1024 * 1024

    fun writeFrame(out: OutputStream, payload: ByteArray) {
        require(payload.size <= MAX_FRAME_SIZE_BYTES) { "Frame too large: ${payload.size} bytes" }
        val header = byteArrayOf(
            (payload.size ushr 24).toByte(),
            (payload.size ushr 16).toByte(),
            (payload.size ushr 8).toByte(),
            payload.size.toByte(),
        )
        out.write(header)
        out.write(payload)
        out.flush()
    }

    /** Blocks until a full frame is available. Throws [EOFException] if the stream closes mid-frame (including before any header bytes arrive). */
    fun readFrame(input: InputStream): ByteArray {
        val header = input.readNBytesCompat(4)
        val length = ((header[0].toInt() and 0xFF) shl 24) or
            ((header[1].toInt() and 0xFF) shl 16) or
            ((header[2].toInt() and 0xFF) shl 8) or
            (header[3].toInt() and 0xFF)

        require(length in 0..MAX_FRAME_SIZE_BYTES) { "Peer sent an invalid frame length: $length" }
        return input.readNBytesCompat(length)
    }

    /**
     * [InputStream.readNBytes] with a fixed size isn't guaranteed to fill
     * the buffer in one call pre-API 33 semantics across all stream
     * implementations (Socket streams in particular may return short
     * reads) -- this loops until [count] bytes are read or the stream
     * is exhausted.
     */
    private fun InputStream.readNBytesCompat(count: Int): ByteArray {
        val buffer = ByteArray(count)
        var totalRead = 0
        while (totalRead < count) {
            val read = read(buffer, totalRead, count - totalRead)
            if (read == -1) throw EOFException("Stream closed after $totalRead of $count bytes")
            totalRead += read
        }
        return buffer
    }
}
