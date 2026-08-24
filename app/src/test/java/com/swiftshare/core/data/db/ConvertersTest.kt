package com.swiftshare.core.data.db

import com.swiftshare.core.model.DeviceType
import com.swiftshare.core.model.TransferDirection
import com.swiftshare.core.model.TransferState
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun testDeviceTypeConversion() {
        DeviceType.entries.forEach { type ->
            val str = converters.fromDeviceType(type)
            val back = converters.toDeviceType(str)
            assertEquals(type, back)
        }
    }

    @Test
    fun testTransferDirectionConversion() {
        TransferDirection.entries.forEach { dir ->
            val str = converters.fromDirection(dir)
            val back = converters.toDirection(str)
            assertEquals(dir, back)
        }
    }

    @Test
    fun testTransferStateConversion() {
        TransferState.entries.forEach { state ->
            val str = converters.fromTransferState(state)
            val back = converters.toTransferState(str)
            assertEquals(state, back)
        }
    }
}
