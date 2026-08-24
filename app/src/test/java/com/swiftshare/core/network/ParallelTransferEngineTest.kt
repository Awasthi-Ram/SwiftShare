package com.swiftshare.core.network

import org.junit.Assert.assertEquals
import org.junit.Test

class ParallelTransferEngineTest {

    private val engine = ParallelTransferEngine()

    @Test
    fun testStreamCountForSmallFilesUnder10MB() {
        assertEquals(1, engine.getOptimalStreamCount(5L * 1024 * 1024))
    }

    @Test
    fun testStreamCountForMediumFiles10To100MB() {
        assertEquals(2, engine.getOptimalStreamCount(50L * 1024 * 1024))
    }

    @Test
    fun testStreamCountForLargeFiles100MBTo1GB() {
        assertEquals(4, engine.getOptimalStreamCount(500L * 1024 * 1024))
    }

    @Test
    fun testStreamCountForHugeFilesOver1GB() {
        assertEquals(TransferConfig.PARALLEL_STREAMS, engine.getOptimalStreamCount(2L * 1024 * 1024 * 1024))
    }
}
