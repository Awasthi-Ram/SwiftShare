package com.swiftshare.core.network

import kotlin.math.max
import kotlin.math.min

/**
 * Dynamic Adaptive Chunk Size Calculator
 *
 * Monitors real-time transfer throughput and adjusts chunk sizes on the fly:
 * - High throughput link (>80 MB/s): 4MB chunks (minimizes syscalls and header overhead)
 * - Medium throughput link (40-80 MB/s): 2MB chunks
 * - Low throughput link (10-40 MB/s): 1MB chunks
 * - Poor/Congested link (<10 MB/s): 256KB chunks (faster error recovery and fine-grained resume)
 */
class AdaptiveChunker {

    private var currentChunkSize: Long = TransferConfig.INITIAL_CHUNK_SIZE
    private var lastMeasurementTime: Long = System.currentTimeMillis()
    private var bytesSinceLastMeasurement: Long = 0L

    /**
     * Records transferred bytes and updates chunk sizing if interval threshold is reached.
     *
     * @param bytesTransferred Number of bytes sent/received in the latest operation
     * @return The updated optimal chunk size in bytes
     */
    fun recordAndAdapt(bytesTransferred: Long): Long {
        bytesSinceLastMeasurement += bytesTransferred
        val now = System.currentTimeMillis()
        val elapsedMs = now - lastMeasurementTime

        // Recalculate every 500ms
        if (elapsedMs >= 500) {
            val speedMBps = (bytesSinceLastMeasurement.toDouble() / (1024 * 1024)) / (elapsedMs / 1000.0)

            currentChunkSize = when {
                speedMBps >= TransferConfig.SPEED_ULTRA -> TransferConfig.MAX_CHUNK_SIZE
                speedMBps >= TransferConfig.SPEED_FAST -> 2L * 1024 * 1024
                speedMBps >= TransferConfig.SPEED_MEDIUM -> 1L * 1024 * 1024
                else -> TransferConfig.MIN_CHUNK_SIZE
            }

            lastMeasurementTime = now
            bytesSinceLastMeasurement = 0L
        }

        return currentChunkSize
    }

    fun getCurrentChunkSize(): Long = currentChunkSize

    fun reset() {
        currentChunkSize = TransferConfig.INITIAL_CHUNK_SIZE
        lastMeasurementTime = System.currentTimeMillis()
        bytesSinceLastMeasurement = 0L
    }
}
