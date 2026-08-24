package com.swiftshare.feature_discovery.data

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import com.swiftshare.core.model.ConnectionType
import com.swiftshare.core.model.DeviceType
import com.swiftshare.core.model.NearbyDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * BLE Beacon Scanner
 *
 * Continuously listens for nearby SwiftShare beacons and emits live discovered devices.
 */
class BleScanner(
    private val context: Context
) {
    companion object {
        private const val TAG = "BleScanner"
    }

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private var scanner: BluetoothLeScanner? = null
    private var isScanning = false

    private val discoveredDevicesMap = ConcurrentHashMap<String, NearbyDevice>()
    private val _discoveredDevices = MutableStateFlow<List<NearbyDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<NearbyDevice>> = _discoveredDevices.asStateFlow()

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result ?: return
            val device = result.device
            val rssi = result.rssi
            val record = result.scanRecord

            val rawName = try { device.name } catch (e: SecurityException) { null }
            val name = record?.deviceName ?: rawName ?: "Nearby Device"

            val nearbyDevice = NearbyDevice(
                id = device.address,
                name = name,
                deviceType = DeviceType.ANDROID_PHONE,
                connectionType = ConnectionType.BLE_DISCOVERED,
                signalStrengthRssi = rssi,
                lastSeenTimestamp = System.currentTimeMillis()
            )

            discoveredDevicesMap[device.address] = nearbyDevice
            _discoveredDevices.value = discoveredDevicesMap.values.toList()
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "BLE scan failed: $errorCode")
            isScanning = false
        }
    }

    fun startScanning() {
        if (isScanning) return
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) return

        scanner = bluetoothAdapter.bluetoothLeScanner
        if (scanner == null) return

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BleAdvertiser.SWIFTSHARE_SERVICE_UUID))
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner?.startScan(listOf(filter), settings, scanCallback)
            isScanning = true
            Log.d(TAG, "BLE scan started")
        } catch (e: SecurityException) {
            Log.e(TAG, "Missing Bluetooth permissions for scan: ${e.message}")
        }
    }

    fun stopScanning() {
        if (!isScanning) return
        try {
            scanner?.stopScan(scanCallback)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException stopping scan: ${e.message}")
        } finally {
            isScanning = false
        }
    }

    fun clearDevices() {
        discoveredDevicesMap.clear()
        _discoveredDevices.value = emptyList()
    }
}
