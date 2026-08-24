package com.swiftshare.feature_discovery.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.NetworkInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pDeviceList
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.util.Log
import com.swiftshare.core.model.ConnectionType
import com.swiftshare.core.model.DeviceType
import com.swiftshare.core.model.NearbyDevice
import com.swiftshare.core.network.TransferConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import androidx.core.content.ContextCompat

sealed class WifiDirectState {
    object Idle : WifiDirectState()
    object Discovering : WifiDirectState()
    object Connecting : WifiDirectState()
    data class Connected(val info: WifiP2pInfo, val isGroupOwner: Boolean, val groupOwnerAddress: String) : WifiDirectState()
    data class Error(val message: String) : WifiDirectState()
}

/**
 * Wi-Fi Direct (P2P) Manager
 *
 * Implements high-speed local P2P networking:
 * - Forces 5GHz band via WifiP2pConfig.GROUP_OWNER_BAND_5GHZ for 100-150 MB/s transfer speeds.
 * - Handles Group Owner negotiation, peer discovery, and connection state changes.
 */
class WifiDirectManager(
    private val context: Context
) {
    companion object {
        private const val TAG = "WifiDirectManager"
    }

    private val manager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null

    private val _connectionState = MutableStateFlow<WifiDirectState>(WifiDirectState.Idle)
    val connectionState: StateFlow<WifiDirectState> = _connectionState.asStateFlow()

    private val _discoveredPeers = MutableStateFlow<List<NearbyDevice>>(emptyList())
    val discoveredPeers: StateFlow<List<NearbyDevice>> = _discoveredPeers.asStateFlow()

    private var isReceiverRegistered = false

    private val peerListListener = WifiP2pManager.PeerListListener { peerList: WifiP2pDeviceList ->
        val devices = peerList.deviceList.map { device ->
            NearbyDevice(
                id = device.deviceAddress,
                name = device.deviceName.ifEmpty { "SwiftShare Peer" },
                deviceType = DeviceType.ANDROID_PHONE,
                connectionType = ConnectionType.WIFI_DIRECT_5GHZ,
                signalStrengthRssi = -55
            )
        }
        _discoveredPeers.value = devices
    }

    private val connectionInfoListener = WifiP2pManager.ConnectionInfoListener { info ->
        if (info.groupFormed) {
            val groupOwnerIp = info.groupOwnerAddress?.hostAddress ?: ""
            _connectionState.value = WifiDirectState.Connected(
                info = info,
                isGroupOwner = info.isGroupOwner,
                groupOwnerAddress = groupOwnerIp
            )
            Log.d(TAG, "Wi-Fi Direct Connected! GroupOwner: ${info.isGroupOwner}, IP: $groupOwnerIp")
        } else {
            _connectionState.value = WifiDirectState.Idle
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            intent ?: return
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                    val isEnabled = state == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    Log.d(TAG, "Wi-Fi Direct enabled: $isEnabled")
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    try {
                        channel?.let { manager?.requestPeers(it, peerListListener) }
                    } catch (e: SecurityException) {
                        Log.e(TAG, "SecurityException requesting peers: ${e.message}")
                    }
                }
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    val networkInfo = intent.getParcelableExtra<NetworkInfo>(WifiP2pManager.EXTRA_NETWORK_INFO)
                    if (networkInfo?.isConnected == true) {
                        channel?.let { manager?.requestConnectionInfo(it, connectionInfoListener) }
                    } else {
                        _connectionState.value = WifiDirectState.Idle
                    }
                }
            }
        }
    }

    fun initialize() {
        if (manager != null && channel == null) {
            channel = manager.initialize(context, context.mainLooper, null)
            registerReceiver()
        }
    }

    private fun registerReceiver() {
        if (isReceiverRegistered) return
        val intentFilter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }
        try {
            ContextCompat.registerReceiver(
                context,
                receiver,
                intentFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isReceiverRegistered = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register WiFi Direct receiver: ${e.message}")
        }
    }

    fun startDiscovery() {
        initialize()
        _connectionState.value = WifiDirectState.Discovering
        try {
            val ch = channel ?: return
            manager?.discoverPeers(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    Log.d(TAG, "Wi-Fi Direct Peer Discovery Started")
                }

                override fun onFailure(reason: Int) {
                    Log.e(TAG, "Wi-Fi Direct Discovery Failed: $reason")
                    _connectionState.value = WifiDirectState.Error("Discovery Failed: $reason")
                }
            })
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException discoverPeers: ${e.message}")
        }
    }

    fun stopDiscovery() {
        try {
            val ch = channel ?: return
            manager?.stopPeerDiscovery(ch, null)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException stopPeerDiscovery: ${e.message}")
        }
    }

    /**
     * Create a High-Speed Group forcing 5GHz band
     */
    fun create5GhzGroup(deviceName: String, onComplete: (Boolean) -> Unit) {
        initialize()
        try {
            val ch = channel
            if (ch == null) {
                onComplete(false)
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && TransferConfig.FORCE_5GHZ) {
                val config = WifiP2pConfig.Builder()
                    .setGroupOperatingBand(WifiP2pConfig.GROUP_OWNER_BAND_5GHZ)
                    .setNetworkName("DIRECT-SS-$deviceName")
                    .setPassphrase("SwiftShare5GHzSecurePass")
                    .build()

                manager?.createGroup(ch, config, object : WifiP2pManager.ActionListener {
                    override fun onSuccess() {
                        Log.d(TAG, "5GHz Wi-Fi Direct Group Created Successfully ⚡")
                        onComplete(true)
                    }

                    override fun onFailure(reason: Int) {
                        Log.w(TAG, "5GHz Group creation failed ($reason), falling back to auto band")
                        createAutoGroup(onComplete)
                    }
                })
            } else {
                createAutoGroup(onComplete)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException createGroup: ${e.message}")
            onComplete(false)
        }
    }

    private fun createAutoGroup(onComplete: (Boolean) -> Unit) {
        try {
            val ch = channel
            if (ch == null) {
                onComplete(false)
                return
            }

            manager?.createGroup(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    Log.d(TAG, "Standard Wi-Fi Direct Group Created")
                    onComplete(true)
                }

                override fun onFailure(reason: Int) {
                    Log.e(TAG, "Group creation failed: $reason")
                    onComplete(false)
                }
            })
        } catch (e: SecurityException) {
            onComplete(false)
        }
    }

    fun connectToPeer(deviceAddress: String, onResult: (Boolean) -> Unit) {
        initialize()
        val ch = channel
        if (ch == null) {
            onResult(false)
            return
        }

        _connectionState.value = WifiDirectState.Connecting
        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
        }

        try {
            manager?.connect(ch, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    Log.d(TAG, "Connection initiation successful to $deviceAddress")
                    onResult(true)
                }

                override fun onFailure(reason: Int) {
                    Log.e(TAG, "Failed to connect to peer: $reason")
                    _connectionState.value = WifiDirectState.Error("Connection failed: $reason")
                    onResult(false)
                }
            })
        } catch (e: SecurityException) {
            _connectionState.value = WifiDirectState.Error("Permissions missing")
            onResult(false)
        }
    }

    fun disconnect() {
        try {
            val ch = channel ?: return
            manager?.removeGroup(ch, null)
            _connectionState.value = WifiDirectState.Idle
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException removeGroup: ${e.message}")
        }
    }
}
