package com.swiftshare.core.network

import com.swiftshare.core.model.ConnectionType
import com.swiftshare.core.model.NearbyDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ConnectionCandidate(
    val type: ConnectionType,
    val estimatedSpeedMBps: Double,
    val isDirectP2P: Boolean,
    val priorityScore: Int
)

/**
 * Intelligent Connection Selector
 *
 * Chooses the optimal transport channel based on link availability and speed benchmarks:
 * Priority 1: Wi-Fi Direct 5GHz (~100-150 MB/s, zero router interference)
 * Priority 2: Wi-Fi Direct 2.4GHz (~25-45 MB/s)
 * Priority 3: Local Wi-Fi Network LAN (~30-80 MB/s, depending on AP load)
 * Priority 4: Direct Mobile Hotspot fallback (~20-40 MB/s)
 */
class ConnectionSelector {

    fun selectOptimalPath(device: NearbyDevice, isWifiDirectAvailable: Boolean): ConnectionCandidate {
        return when {
            isWifiDirectAvailable && device.connectionType == ConnectionType.WIFI_DIRECT_5GHZ -> {
                ConnectionCandidate(
                    type = ConnectionType.WIFI_DIRECT_5GHZ,
                    estimatedSpeedMBps = 120.0,
                    isDirectP2P = true,
                    priorityScore = 100
                )
            }
            isWifiDirectAvailable && device.connectionType == ConnectionType.WIFI_DIRECT_2GHZ -> {
                ConnectionCandidate(
                    type = ConnectionType.WIFI_DIRECT_2GHZ,
                    estimatedSpeedMBps = 45.0,
                    isDirectP2P = true,
                    priorityScore = 80
                )
            }
            device.ipAddress.isNotEmpty() && device.connectionType == ConnectionType.WIFI_LAN -> {
                ConnectionCandidate(
                    type = ConnectionType.WIFI_LAN,
                    estimatedSpeedMBps = 60.0,
                    isDirectP2P = false,
                    priorityScore = 60
                )
            }
            else -> {
                ConnectionCandidate(
                    type = ConnectionType.HOTSPOT,
                    estimatedSpeedMBps = 35.0,
                    isDirectP2P = true,
                    priorityScore = 40
                )
            }
        }
    }
}
