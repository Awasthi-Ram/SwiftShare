package com.swiftshare.core.model

enum class TransferDirection {
    SENDING,
    RECEIVING
}

enum class TransferState {
    IDLE,
    CONNECTING,
    HANDSHAKING,
    TRANSFERRING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class TransferStatus(
    val jobId: String,
    val state: TransferState = TransferState.IDLE,
    val direction: TransferDirection = TransferDirection.SENDING,
    val peerDeviceName: String = "",
    val totalFiles: Int = 0,
    val currentFileIndex: Int = 0,
    val currentFileName: String = "",
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val currentSpeedMBps: Double = 0.0,
    val averageSpeedMBps: Double = 0.0,
    val estimatedRemainingSeconds: Long = 0L,
    val activeStreams: Int = 1,
    val isEncrypted: Boolean = true,
    val isZeroCopy: Boolean = true,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (totalBytes > 0) (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val progressPercent: Int
        get() = (progressFraction * 100).toInt()

    fun getFormattedSpeed(): String = "%.1f MB/s".format(currentSpeedMBps)

    fun getFormattedEta(): String {
        if (estimatedRemainingSeconds <= 0) return "--"
        val mins = estimatedRemainingSeconds / 60
        val secs = estimatedRemainingSeconds % 60
        return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    }

    fun getFormattedProgressBytes(): String {
        fun format(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB")
            val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
            val formatted = "%.1f".format(bytes / Math.pow(1024.0, digitGroups.toDouble()))
            return "$formatted ${units[digitGroups]}"
        }
        return "${format(bytesTransferred)} / ${format(totalBytes)}"
    }
}
