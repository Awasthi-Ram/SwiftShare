package com.swiftshare.core.model

enum class DeviceType {
    ANDROID_PHONE,
    ANDROID_TABLET,
    WINDOWS_PC,
    MAC_OS,
    LINUX_PC,
    IOS_DEVICE,
    UNKNOWN
}

enum class ConnectionType(val displayName: String) {
    WIFI_DIRECT_5GHZ("Wi-Fi Direct (5 GHz) ⚡"),
    WIFI_DIRECT_2GHZ("Wi-Fi Direct (2.4 GHz)"),
    WIFI_LAN("Local Wi-Fi Network"),
    HOTSPOT("Direct Hotspot"),
    BLE_DISCOVERED("BLE Nearby")
}

data class NearbyDevice(
    val id: String,
    val name: String,
    val ipAddress: String = "",
    val port: Int = 42420,
    val deviceType: DeviceType = DeviceType.ANDROID_PHONE,
    val connectionType: ConnectionType = ConnectionType.WIFI_DIRECT_5GHZ,
    val isTrusted: Boolean = false,
    val autoConnectEnabled: Boolean = false,
    val signalStrengthRssi: Int = -50,
    val publicKeyFingerprint: String = "",
    val lastSeenTimestamp: Long = System.currentTimeMillis()
) {
    val signalLevel: Int
        get() = when {
            signalStrengthRssi >= -55 -> 4 // Strongest
            signalStrengthRssi >= -68 -> 3
            signalStrengthRssi >= -80 -> 2
            else -> 1 // Weakest
        }
}
