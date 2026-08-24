package com.swiftshare.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyDeviceTest {

    @Test
    fun testSignalLevelFromRssi() {
        val devStrong = NearbyDevice(id = "1", name = "A", signalStrengthRssi = -45)
        assertEquals(4, devStrong.signalLevel)

        val devGood = NearbyDevice(id = "2", name = "B", signalStrengthRssi = -60)
        assertEquals(3, devGood.signalLevel)

        val devFair = NearbyDevice(id = "3", name = "C", signalStrengthRssi = -75)
        assertEquals(2, devFair.signalLevel)

        val devWeak = NearbyDevice(id = "4", name = "D", signalStrengthRssi = -90)
        assertEquals(1, devWeak.signalLevel)
    }

    @Test
    fun testDeviceTypes() {
        val phone = NearbyDevice(id = "1", name = "Phone", deviceType = DeviceType.ANDROID_PHONE)
        val tablet = NearbyDevice(id = "2", name = "Tablet", deviceType = DeviceType.ANDROID_TABLET)
        val pc = NearbyDevice(id = "3", name = "PC", deviceType = DeviceType.WINDOWS_PC)
        val mac = NearbyDevice(id = "4", name = "Mac", deviceType = DeviceType.MAC_OS)
        val ios = NearbyDevice(id = "5", name = "iPhone", deviceType = DeviceType.IOS_DEVICE)
        val linux = NearbyDevice(id = "6", name = "Linux", deviceType = DeviceType.LINUX_PC)
        val unknown = NearbyDevice(id = "7", name = "Other", deviceType = DeviceType.UNKNOWN)

        assertEquals(DeviceType.ANDROID_PHONE, phone.deviceType)
        assertEquals(DeviceType.ANDROID_TABLET, tablet.deviceType)
        assertEquals(DeviceType.WINDOWS_PC, pc.deviceType)
        assertEquals(DeviceType.MAC_OS, mac.deviceType)
        assertEquals(DeviceType.IOS_DEVICE, ios.deviceType)
        assertEquals(DeviceType.LINUX_PC, linux.deviceType)
        assertEquals(DeviceType.UNKNOWN, unknown.deviceType)
    }

    @Test
    fun testConnectionTypes() {
        val c1 = ConnectionType.WIFI_DIRECT_5GHZ
        val c2 = ConnectionType.WIFI_DIRECT_2GHZ
        val c3 = ConnectionType.WIFI_LAN
        val c4 = ConnectionType.HOTSPOT
        val c5 = ConnectionType.BLE_DISCOVERED

        assertEquals("Wi-Fi Direct (5 GHz) ⚡", c1.displayName)
        assertEquals("Wi-Fi Direct (2.4 GHz)", c2.displayName)
        assertEquals("Local Wi-Fi Network", c3.displayName)
        assertEquals("Direct Hotspot", c4.displayName)
        assertEquals("BLE Nearby", c5.displayName)
    }

    @Test
    fun testTrustedDeviceDefaults() {
        val dev = NearbyDevice(
            id = "dev-100",
            name = "My Tablet",
            isTrusted = true,
            autoConnectEnabled = true
        )

        assertTrue(dev.isTrusted)
        assertTrue(dev.autoConnectEnabled)
    }
}
