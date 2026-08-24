package com.swiftshare.core.network

import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class TransferCheckpoint(
    val sessionId: String,
    val fileId: String,
    val targetFileName: String,
    val totalSize: Long,
    var bytesReceived: Long = 0L,
    val tempFilePath: String,
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * Manages transfer state checkpoints for seamless resumption on network drop.
 */
class TransferResumeManager {

    private val checkpoints = ConcurrentHashMap<String, TransferCheckpoint>()

    fun recordCheckpoint(
        sessionId: String,
        fileId: String,
        targetFileName: String,
        totalSize: Long,
        bytesReceived: Long,
        tempFilePath: String
    ) {
        val key = "$sessionId:$fileId"
        checkpoints[key] = TransferCheckpoint(
            sessionId = sessionId,
            fileId = fileId,
            targetFileName = targetFileName,
            totalSize = totalSize,
            bytesReceived = bytesReceived,
            tempFilePath = tempFilePath
        )
    }

    fun getResumeOffset(sessionId: String, fileId: String): Long {
        val key = "$sessionId:$fileId"
        val checkpoint = checkpoints[key] ?: return 0L
        val tempFile = File(checkpoint.tempFilePath)
        return if (tempFile.exists()) tempFile.length() else 0L
    }

    fun clearSession(sessionId: String) {
        checkpoints.keys.filter { it.startsWith("$sessionId:") }.forEach { checkpoints.remove(it) }
    }
}
