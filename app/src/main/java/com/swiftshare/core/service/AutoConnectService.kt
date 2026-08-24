package com.swiftshare.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.swiftshare.MainActivity
import com.swiftshare.SwiftShareApp
import com.swiftshare.feature_discovery.domain.DeviceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AutoConnectService : Service() {

    companion object {
        const val CHANNEL_ID = "swiftshare_autoconnect"
        const val NOTIFICATION_ID = 2002
        private const val TAG = "AutoConnectService"
    }

    private lateinit var deviceRepository: DeviceRepository
    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())

    override fun onCreate() {
        super.onCreate()
        deviceRepository = (application as SwiftShareApp).container.deviceRepository
        createNotificationChannel()
        startMonitoringTrustedDevices()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification("Monitoring nearby trusted devices...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    private fun startMonitoringTrustedDevices() {
        deviceRepository.startDiscovery("SwiftSharePhone", "My Phone")

        serviceScope.launch {
            deviceRepository.nearbyDevices.collectLatest { devices ->
                val nearbyTrusted = devices.firstOrNull { it.isTrusted && it.autoConnectEnabled }
                if (nearbyTrusted != null) {
                    Log.d(TAG, "Trusted device '${nearbyTrusted.name}' in range! Initiating auto-handshake...")
                    deviceRepository.connectToDevice(nearbyTrusted) { success ->
                        if (success) {
                            showConnectedNotification(nearbyTrusted.name)
                        }
                    }
                }
            }
        }
    }

    private fun showConnectedNotification(deviceName: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = buildNotification("⚡ Auto-connected to $deviceName! Ready for instant transfer.")
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SwiftShare Auto-Connect")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Auto-Connect Proximity",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        deviceRepository.stopDiscovery()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
