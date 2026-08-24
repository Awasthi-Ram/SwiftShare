package com.swiftshare.core.network

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AdaptiveChunkerTest {

    private lateinit var chunker: AdaptiveChunker

    @Before
    fun setUp() {
        chunker = AdaptiveChunker()
    }

    @Test
    fun testInitialChunkSize() {
        assertEquals(TransferConfig.INITIAL_CHUNK_SIZE, chunker.getCurrentChunkSize())
    }

    @Test
    fun testResetRestoresInitialChunkSize() {
        chunker.recordAndAdapt(100L * 1024 * 1024)
        chunker.reset()
        assertEquals(TransferConfig.INITIAL_CHUNK_SIZE, chunker.getCurrentChunkSize())
    }

    @Test
    fun testSubThresholdIntervalRetainsChunkSize() {
        // Without waiting 500ms, chunk size should remain unchanged
        val chunk = chunker.recordAndAdapt(500 * 1024)
        assertEquals(TransferConfig.INITIAL_CHUNK_SIZE, chunk)
    }
}
