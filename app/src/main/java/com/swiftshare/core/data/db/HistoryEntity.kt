package com.swiftshare.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.swiftshare.core.model.TransferDirection
import com.swiftshare.core.model.TransferState

@Entity(tableName = "transfer_history")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val peerName: String,
    val peerDeviceType: String,
    val direction: TransferDirection,
    val fileCount: Int,
    val totalSizeBytes: Long,
    val averageSpeedMBps: Double,
    val durationSeconds: Long,
    val status: TransferState,
    val timestamp: Long = System.currentTimeMillis(),
    val sampleFileName: String = ""
)
