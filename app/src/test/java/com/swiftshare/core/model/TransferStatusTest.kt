package com.swiftshare.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferStatusTest {

    @Test
    fun testProgressFractionAndPercent() {
        val status = TransferStatus(
            jobId = "job-1",
            bytesTransferred = 50L * 1024 * 1024,
            totalBytes = 100L * 1024 * 1024
        )

        assertEquals(0.5f, status.progressFraction, 0.001f)
        assertEquals(50, status.progressPercent)
    }

    @Test
    fun testProgressFractionZeroTotalBytes() {
        val status = TransferStatus(
            jobId = "job-2",
            bytesTransferred = 0,
            totalBytes = 0
        )

        assertEquals(0.0f, status.progressFraction, 0.001f)
        assertEquals(0, status.progressPercent)
    }

    @Test
    fun testSpeedFormatting() {
        val speedKB = TransferStatus(jobId = "1", currentSpeedMBps = 0.5)
        assertEquals("0.5 MB/s", speedKB.getFormattedSpeed())

        val speedMB = TransferStatus(jobId = "2", currentSpeedMBps = 125.4)
        assertEquals("125.4 MB/s", speedMB.getFormattedSpeed())
    }

    @Test
    fun testEtaFormatting() {
        val etaSecs = TransferStatus(jobId = "1", estimatedRemainingSeconds = 45)
        assertEquals("45s", etaSecs.getFormattedEta())

        val etaMins = TransferStatus(jobId = "2", estimatedRemainingSeconds = 130)
        assertEquals("2m 10s", etaMins.getFormattedEta())

        val etaZero = TransferStatus(jobId = "3", estimatedRemainingSeconds = 0)
        assertEquals("--", etaZero.getFormattedEta())
    }

    @Test
    fun testFormattedProgress() {
        val status = TransferStatus(
            jobId = "1",
            bytesTransferred = 25L * 1024 * 1024,
            totalBytes = 100L * 1024 * 1024
        )

        assertEquals("25.0 MB / 100.0 MB", status.getFormattedProgressBytes())
    }
}
