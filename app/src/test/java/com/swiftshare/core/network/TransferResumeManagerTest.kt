package com.swiftshare.core.network

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TransferResumeManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var resumeManager: TransferResumeManager

    @Before
    fun setUp() {
        resumeManager = TransferResumeManager()
    }

    @Test
    fun testResumeOffsetForNonExistentCheckpointReturnsZero() {
        val offset = resumeManager.getResumeOffset("non-existent-session", "file-1")
        assertEquals(0L, offset)
    }

    @Test
    fun testResumeOffsetForExistingFile() {
        val file = tempFolder.newFile("partial_transfer.dat")
        file.writeBytes(ByteArray(1024 * 500)) // 500KB written

        resumeManager.recordCheckpoint(
            sessionId = "sess-1",
            fileId = "f-101",
            targetFileName = "archive.zip",
            totalSize = 1024 * 1024,
            bytesReceived = 500 * 1024,
            tempFilePath = file.absolutePath
        )

        val resumeOffset = resumeManager.getResumeOffset("sess-1", "f-101")
        assertEquals(500L * 1024, resumeOffset)
    }

    @Test
    fun testClearSession() {
        val file = tempFolder.newFile("cleared_file.dat")
        file.writeBytes(ByteArray(100))

        resumeManager.recordCheckpoint(
            sessionId = "sess-2",
            fileId = "f-201",
            targetFileName = "test.txt",
            totalSize = 200,
            bytesReceived = 100,
            tempFilePath = file.absolutePath
        )

        resumeManager.clearSession("sess-2")
        val offset = resumeManager.getResumeOffset("sess-2", "f-201")
        assertEquals(0L, offset)
    }
}
