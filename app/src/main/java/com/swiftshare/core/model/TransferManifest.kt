package com.swiftshare.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ManifestFileEntry(
    val id: String,
    val name: String,
    val relativePath: String = "",
    val size: Long,
    val mimeType: String = "application/octet-stream",
    val checksumSha256: String = "",
    val isFolder: Boolean = false
)

@Serializable
data class TransferManifest(
    val sessionId: String,
    val senderDeviceName: String,
    val senderDeviceId: String,
    val totalFiles: Int,
    val totalSizeBytes: Long,
    val files: List<ManifestFileEntry>,
    val timestamp: Long = System.currentTimeMillis(),
    val isEncrypted: Boolean = true,
    val protocolVersion: Byte = 1
)
