package com.swiftshare.core.network

import com.swiftshare.core.model.ConnectionType
import com.swiftshare.core.model.NearbyDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionSelectorTest {

    private val selector = ConnectionSelector()

    @Test
    fun testSelectWifiDirect5GhzWhenAvailable() {
        val device = NearbyDevice(
            id = "dev-1",
            name = "Phone A",
            connectionType = ConnectionType.WIFI_DIRECT_5GHZ
        )

        val candidate = selector.selectOptimalPath(device, isWifiDirectAvailable = true)
        assertEquals(ConnectionType.WIFI_DIRECT_5GHZ, candidate.type)
        assertEquals(100, candidate.priorityScore)
        assertTrue(candidate.isDirectP2P)
        assertEquals(120.0, candidate.estimatedSpeedMBps, 0.01)
    }

    @Test
    fun testSelectWifiDirect2GhzWhen5GhzUnavailable() {
        val device = NearbyDevice(
            id = "dev-2",
            name = "Phone B",
            connectionType = ConnectionType.WIFI_DIRECT_2GHZ
        )

        val candidate = selector.selectOptimalPath(device, isWifiDirectAvailable = true)
        assertEquals(ConnectionType.WIFI_DIRECT_2GHZ, candidate.type)
        assertEquals(80, candidate.priorityScore)
        assertTrue(candidate.isDirectP2P)
    }

    @Test
    fun testSelectLanWhenDirectP2PUnavailable() {
        val device = NearbyDevice(
            id = "dev-3",
            name = "Desktop PC",
            ipAddress = "192.168.1.50",
            connectionType = ConnectionType.WIFI_LAN
        )

        val candidate = selector.selectOptimalPath(device, isWifiDirectAvailable = false)
        assertEquals(ConnectionType.WIFI_LAN, candidate.type)
        assertEquals(60, candidate.priorityScore)
    }

    @Test
    fun testFallbackToHotspotWhenNoOtherPaths() {
        val device = NearbyDevice(
            id = "dev-4",
            name = "Unknown Peer",
            connectionType = ConnectionType.BLE_DISCOVERED
        )

        val candidate = selector.selectOptimalPath(device, isWifiDirectAvailable = false)
        assertEquals(ConnectionType.HOTSPOT, candidate.type)
        assertEquals(40, candidate.priorityScore)
    }
}
