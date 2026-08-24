package com.swiftshare.core.network

import com.swiftshare.core.model.FileItem

/**
 * Transfer Plan produced by SmartBatcher
 */
data class TransferPlan(
    val parallelFiles: List<FileItem>,
    val batchedFiles: List<FileItem>,
    val totalPayloadBytes: Long,
    val estimatedStreamCount: Int
)

/**
 * Smart Batching Planner
 *
 * Separates files into two strategies:
 * 1. Large files (>10MB): Transferred via multi-stream zero-copy parallel channels.
 * 2. Small files (<=10MB): Batched into a continuous multiplexed stream with binary headers.
 *
 * This prevents the massive overhead of TCP handshakes and connection teardowns
 * when sending hundreds of small photos or audio tracks.
 */
class SmartBatcher {

    fun plan(files: List<FileItem>): TransferPlan {
        val parallelFiles = mutableListOf<FileItem>()
        val batchedFiles = mutableListOf<FileItem>()

        var totalSize = 0L

        for (file in files) {
            totalSize += file.size
            if (file.size > TransferConfig.SMALL_FILE_THRESHOLD && !file.isFolder) {
                parallelFiles.add(file)
            } else {
                batchedFiles.add(file)
            }
        }

        // Estimate streams needed: If we have large files, use up to PARALLEL_STREAMS
        val streamCount = when {
            parallelFiles.isNotEmpty() -> TransferConfig.PARALLEL_STREAMS
            batchedFiles.size > 20 -> 2 // dual stream for batching if many items
            else -> 1
        }

        return TransferPlan(
            parallelFiles = parallelFiles,
            batchedFiles = batchedFiles,
            totalPayloadBytes = totalSize,
            estimatedStreamCount = streamCount
        )
    }
}
