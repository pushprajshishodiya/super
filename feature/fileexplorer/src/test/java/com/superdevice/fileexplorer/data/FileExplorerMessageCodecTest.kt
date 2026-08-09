package com.superdevice.fileexplorer.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileExplorerMessageCodecTest {

    private fun roundTrip(message: FileExplorerMessage): FileExplorerMessage =
        FileExplorerMessageCodec.decode(FileExplorerMessageCodec.encode(message))

    @Test
    fun `ListDirectoryRequest round-trips`() {
        val original = FileExplorerMessage.ListDirectoryRequest("req-1", "Photos/2024")
        val decoded = roundTrip(original) as FileExplorerMessage.ListDirectoryRequest
        assertEquals(original.requestId, decoded.requestId)
        assertEquals(original.path, decoded.path)
    }

    @Test
    fun `ListDirectoryRequest round-trips with empty path (root)`() {
        val original = FileExplorerMessage.ListDirectoryRequest("req-1", "")
        val decoded = roundTrip(original) as FileExplorerMessage.ListDirectoryRequest
        assertEquals("", decoded.path)
    }

    @Test
    fun `ListDirectoryResponse round-trips with multiple entries`() {
        val entries = listOf(
            RemoteFileEntry("Photos", "Photos", isDirectory = true, sizeBytes = 0, lastModifiedEpochMs = 1000L),
            RemoteFileEntry("notes.txt", "notes.txt", isDirectory = false, sizeBytes = 4096L, lastModifiedEpochMs = 2000L),
        )
        val original = FileExplorerMessage.ListDirectoryResponse("req-2", entries)
        val decoded = roundTrip(original) as FileExplorerMessage.ListDirectoryResponse

        assertEquals(2, decoded.entries.size)
        assertEquals(entries[0], decoded.entries[0])
        assertEquals(entries[1], decoded.entries[1])
    }

    @Test
    fun `ListDirectoryResponse round-trips with zero entries (empty folder)`() {
        val original = FileExplorerMessage.ListDirectoryResponse("req-3", emptyList())
        val decoded = roundTrip(original) as FileExplorerMessage.ListDirectoryResponse
        assertEquals(0, decoded.entries.size)
    }

    @Test
    fun `DeleteRequest and RenameRequest round-trip`() {
        val delete = FileExplorerMessage.DeleteRequest("req-4", "old-file.txt")
        val decodedDelete = roundTrip(delete) as FileExplorerMessage.DeleteRequest
        assertEquals(delete.path, decodedDelete.path)

        val rename = FileExplorerMessage.RenameRequest("req-5", "old.txt", "new.txt")
        val decodedRename = roundTrip(rename) as FileExplorerMessage.RenameRequest
        assertEquals(rename.path, decodedRename.path)
        assertEquals(rename.newName, decodedRename.newName)
    }

    @Test
    fun `OperationResult round-trips success with no error message`() {
        val original = FileExplorerMessage.OperationResult("req-6", success = true, errorMessage = null)
        val decoded = roundTrip(original) as FileExplorerMessage.OperationResult
        assertEquals(true, decoded.success)
        assertNull(decoded.errorMessage)
    }

    @Test
    fun `OperationResult round-trips failure with an error message`() {
        val original = FileExplorerMessage.OperationResult("req-7", success = false, errorMessage = "Permission denied")
        val decoded = roundTrip(original) as FileExplorerMessage.OperationResult
        assertEquals(false, decoded.success)
        assertEquals("Permission denied", decoded.errorMessage)
    }

    @Test
    fun `DownloadStart round-trips`() {
        val original = FileExplorerMessage.DownloadStart("req-8", success = true, fileName = "vacation.jpg", totalBytes = 123_456L, errorMessage = null)
        val decoded = roundTrip(original) as FileExplorerMessage.DownloadStart
        assertEquals(original.fileName, decoded.fileName)
        assertEquals(original.totalBytes, decoded.totalBytes)
    }

    @Test
    fun `DownloadChunk round-trips binary content exactly`() {
        val chunkBytes = ByteArray(1024) { (it % 251).toByte() }
        val original = FileExplorerMessage.DownloadChunk("req-9", sequenceNumber = 3, isLast = false, bytes = chunkBytes)
        val decoded = roundTrip(original) as FileExplorerMessage.DownloadChunk

        assertEquals(3, decoded.sequenceNumber)
        assertEquals(false, decoded.isLast)
        assertArrayEquals(chunkBytes, decoded.bytes)
    }

    @Test
    fun `Error message round-trips`() {
        val original = FileExplorerMessage.Error("req-10", "No folder is currently shared")
        val decoded = roundTrip(original) as FileExplorerMessage.Error
        assertEquals(original.message, decoded.message)
    }

    @Test
    fun `requestId is preserved across every message type`() {
        val messages = listOf(
            FileExplorerMessage.ListDirectoryRequest("id-a", ""),
            FileExplorerMessage.DeleteRequest("id-b", "x"),
            FileExplorerMessage.RenameRequest("id-c", "x", "y"),
            FileExplorerMessage.DownloadRequest("id-d", "x"),
            FileExplorerMessage.Error("id-e", "boom"),
        )
        messages.forEach { original ->
            assertEquals(original.requestId, roundTrip(original).requestId)
        }
    }
}
