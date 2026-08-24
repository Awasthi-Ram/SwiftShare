package com.swiftshare.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * TrustedDevice Entity for Room Database (Max 5 Slots for Auto-Connect)
 */
@Entity(tableName = "trusted_devices")
data class TrustedDevice(
    @PrimaryKey val id: String,
    val name: String,
    val deviceType: DeviceType,
    val publicKeyString: String,
    val fingerprint: String,
    val autoConnectEnabled: Boolean = true,
    val slotNumber: Int = 1, // 1 to 5
    val pairedAt: Long = System.currentTimeMillis(),
    val lastConnectedAt: Long = System.currentTimeMillis()
)
