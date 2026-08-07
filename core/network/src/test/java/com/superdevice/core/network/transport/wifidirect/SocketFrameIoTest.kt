package com.superdevice.core.network.transport.wifidirect

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.EOFException
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

class SocketFrameIoTest {

    @Test
    fun `writeFrame then readFrame round-trips over a real TCP loopback socket`() {
        withLoopbackSocketPair { serverSocket, clientSocket ->
            val payload = "hello from the other device".toByteArray()

            SocketFrameIo.writeFrame(clientSocket.getOutputStream(), payload)
            val received = SocketFrameIo.readFrame(serverSocket.getInputStream())

            assertArrayEquals(payload, received)
        }
    }

    @Test
    fun `handles a payload larger than typical TCP buffer sizes`() {
        withLoopbackSocketPair { serverSocket, clientSocket ->
            // Larger than the default OS socket buffer on most platforms,
            // so this reliably exercises readFrame's short-read handling
            // rather than getting lucky with a single read() call.
            val payload = ByteArray(512 * 1024) { (it % 251).toByte() }

            SocketFrameIo.writeFrame(clientSocket.getOutputStream(), payload)
            val received = SocketFrameIo.readFrame(serverSocket.getInputStream())

            assertArrayEquals(payload, received)
        }
    }

    @Test
    fun `writes and reads multiple frames back to back without corruption`() {
        withLoopbackSocketPair { serverSocket, clientSocket ->
            val frames = listOf("first", "second", "a slightly longer third frame").map { it.toByteArray() }

            val out = clientSocket.getOutputStream()
            frames.forEach { SocketFrameIo.writeFrame(out, it) }

            val input = serverSocket.getInputStream()
            frames.forEach { expected ->
                assertArrayEquals(expected, SocketFrameIo.readFrame(input))
            }
        }
    }

    @Test
    fun `readFrame throws EOFException if the peer closes mid-frame`() {
        withLoopbackSocketPair { serverSocket, clientSocket ->
            // Write a header claiming 100 bytes are coming, then close without sending them.
            clientSocket.getOutputStream().write(byteArrayOf(0, 0, 0, 100))
            clientSocket.getOutputStream().flush()
            clientSocket.close()

            assertThrows(EOFException::class.java) {
                SocketFrameIo.readFrame(serverSocket.getInputStream())
            }
        }
    }

    @Test
    fun `writeFrame rejects a payload larger than the max frame size`() {
        val oversized = ByteArray(SocketFrameIo.MAX_FRAME_SIZE_BYTES + 1)
        assertThrows(IllegalArgumentException::class.java) {
            SocketFrameIo.writeFrame(java.io.ByteArrayOutputStream(), oversized)
        }
    }

    /** Opens a real loopback TCP connection so tests exercise actual socket read semantics, not just in-memory streams. */
    private fun withLoopbackSocketPair(block: (server: Socket, client: Socket) -> Unit) {
        val executor = Executors.newSingleThreadExecutor()
        ServerSocket(0).use { serverSocket ->
            val acceptFuture = executor.submit<Socket> { serverSocket.accept() }
            Socket("127.0.0.1", serverSocket.localPort).use { clientSocket ->
                acceptFuture.get().use { acceptedSocket ->
                    block(acceptedSocket, clientSocket)
                }
            }
        }
        executor.shutdown()
    }
}
