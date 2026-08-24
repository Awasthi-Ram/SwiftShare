package com.swiftshare.feature_discovery.data

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * BLE Beacon Advertiser
 *
 * Broadcasts a low-energy proximity beacon with SwiftShare's Service UUID and device ID.
 * Nearby SwiftShare devices can detect proximity in milliseconds without waking high-power Wi-Fi radios.
 */
class BleAdvertiser(
    private val context: Context
) {
    companion object {
        val SWIFTSHARE_SERVICE_UUID: UUID = UUID.fromString("00005353-0000-1000-8000-00805F9B34FB") // "SS"
        private const val TAG = "BleAdvertiser"
    }

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private var advertiser: BluetoothLeAdvertiser? = null
    private var isAdvertising = false

    private val callback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            isAdvertising = true
            Log.d(TAG, "BLE advertising started successfully")
        }

        override fun onStartFailure(errorCode: Int) {
            isAdvertising = false
            Log.e(TAG, "BLE advertising failed with error: $errorCode")
        }
    }

    fun startAdvertising(deviceId: String, deviceName: String) {
        if (isAdvertising) return
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) return

        advertiser = bluetoothAdapter.bluetoothLeAdvertiser
        if (advertiser == null) return

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(false)
            .build()

        // Service data contains deviceId truncated to 8 bytes for beacon payload
        val idBytes = deviceId.take(8).toByteArray(StandardCharsets.UTF_8)

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .addServiceUuid(ParcelUuid(SWIFTSHARE_SERVICE_UUID))
            .addServiceData(ParcelUuid(SWIFTSHARE_SERVICE_UUID), idBytes)
            .build()

        try {
            advertiser?.startAdvertising(settings, data, callback)
        } catch (e: SecurityException) {
            Log.e(TAG, "Missing Bluetooth permissions: ${e.message}")
        }
    }

    fun stopAdvertising() {
        if (!isAdvertising) return
        try {
            advertiser?.stopAdvertising(callback)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException stopping BLE: ${e.message}")
        } finally {
            isAdvertising = false
        }
    }
}
