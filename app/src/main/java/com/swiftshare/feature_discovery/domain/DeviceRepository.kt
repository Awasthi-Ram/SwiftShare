package com.swiftshare.feature_discovery.domain

import com.swiftshare.core.data.db.TrustedDeviceDao
import com.swiftshare.core.model.NearbyDevice
import com.swiftshare.core.model.TrustedDevice
import com.swiftshare.feature_discovery.data.BleAdvertiser
import com.swiftshare.feature_discovery.data.BleScanner
import com.swiftshare.feature_discovery.data.WifiDirectManager
import com.swiftshare.feature_discovery.data.WifiDirectState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

class DeviceRepository(
    private val bleScanner: BleScanner,
    private val bleAdvertiser: BleAdvertiser,
    private val wifiDirectManager: WifiDirectManager,
    private val trustedDeviceDao: TrustedDeviceDao
) {
    val wifiDirectState: StateFlow<WifiDirectState> = wifiDirectManager.connectionState

    val trustedDevices: Flow<List<TrustedDevice>> = trustedDeviceDao.getAllTrustedDevices()

    /**
     * Combines BLE and Wi-Fi Direct peer streams into a single deduplicated device list
     * with trusted badge integration.
     */
    val nearbyDevices: Flow<List<NearbyDevice>> = combine(
        bleScanner.discoveredDevices,
        wifiDirectManager.discoveredPeers,
        trustedDeviceDao.getAllTrustedDevices()
    ) { bleList, wifiList, trustedList ->
        val trustedMap = trustedList.associateBy { it.id }
        val mergedMap = mutableMapOf<String, NearbyDevice>()

        // Add Wi-Fi Direct devices (priority for P2P connection)
        wifiList.forEach { dev ->
            val isTrusted = trustedMap.containsKey(dev.id)
            mergedMap[dev.id] = dev.copy(
                isTrusted = isTrusted,
                autoConnectEnabled = isTrusted && (trustedMap[dev.id]?.autoConnectEnabled ?: false)
            )
        }

        // Add BLE devices if not already present from Wi-Fi Direct
        bleList.forEach { dev ->
            if (!mergedMap.containsKey(dev.id)) {
                val isTrusted = trustedMap.containsKey(dev.id)
                mergedMap[dev.id] = dev.copy(
                    isTrusted = isTrusted,
                    autoConnectEnabled = isTrusted && (trustedMap[dev.id]?.autoConnectEnabled ?: false)
                )
            }
        }

        mergedMap.values.toList()
    }

    fun startDiscovery(myDeviceId: String, myDeviceName: String) {
        bleAdvertiser.startAdvertising(myDeviceId, myDeviceName)
        bleScanner.startScanning()
        wifiDirectManager.startDiscovery()
    }

    fun stopDiscovery() {
        bleAdvertiser.stopAdvertising()
        bleScanner.stopScanning()
        wifiDirectManager.stopDiscovery()
    }

    fun connectToDevice(device: NearbyDevice, onResult: (Boolean) -> Unit) {
        wifiDirectManager.connectToPeer(device.id, onResult)
    }

    suspend fun addTrustedDevice(device: TrustedDevice): Boolean {
        val count = trustedDeviceDao.getCount()
        if (count >= 5) return false // Enforce max 5 slots
        trustedDeviceDao.insertOrUpdate(device)
        return true
    }

    suspend fun removeTrustedDevice(deviceId: String) {
        trustedDeviceDao.deleteById(deviceId)
    }

    suspend fun updateAutoConnect(device: TrustedDevice, enabled: Boolean) {
        trustedDeviceDao.update(device.copy(autoConnectEnabled = enabled))
    }
}
