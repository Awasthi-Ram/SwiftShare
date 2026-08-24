package com.swiftshare.core.network

import com.swiftshare.core.model.ManifestFileEntry
import com.swiftshare.core.model.TransferManifest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class TransferProtocolTest {

    @Test
    fun testWriteAndReadFrameRoundtrip() {
        val payload = "Hello SwiftShare TurboTransfer!".toByteArray()
        val out = ByteArrayOutputStream()

        TransferProtocol.writeFrame(out, PacketType.HANDSHAKE_REQUEST, payload)

        val input = ByteArrayInputStream(out.toByteArray())
        val result = TransferProtocol.readFrame(input)

        assertNotNull(result)
        assertEquals(PacketType.HANDSHAKE_REQUEST, result?.first)
        assertArrayEquals(payload, result?.second)
    }

    @Test
    fun testEmptyPayloadFrame() {
        val out = ByteArrayOutputStream()
        TransferProtocol.writeFrame(out, PacketType.PING, byteArrayOf())

        val input = ByteArrayInputStream(out.toByteArray())
        val result = TransferProtocol.readFrame(input)

        assertNotNull(result)
        assertEquals(PacketType.PING, result?.first)
        assertEquals(0, result?.second?.size)
    }

    @Test
    fun testInvalidMagicReturnsNull() {
        val corruptedBytes = byteArrayOf(0x00, 0x00, 0x00, 0x00, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00)
        val input = ByteArrayInputStream(corruptedBytes)
        val result = TransferProtocol.readFrame(input)

        assertNull(result)
    }

    @Test
    fun testJsonSerializationOfManifest() {
        val manifest = TransferManifest(
            sessionId = "sess-1234",
            senderDeviceName = "Pixel 9 Pro",
            senderDeviceId = "dev-999",
            totalFiles = 2,
            totalSizeBytes = 1048576,
            files = listOf(
                ManifestFileEntry(id = "f1", name = "photo.jpg", size = 524288),
                ManifestFileEntry(id = "f2", name = "video.mp4", size = 524288)
            )
        )

        val serialized = TransferProtocol.serializeJson(manifest)
        val deserialized = TransferProtocol.deserializeJson<TransferManifest>(serialized)

        assertEquals(manifest.sessionId, deserialized.sessionId)
        assertEquals(manifest.senderDeviceName, deserialized.senderDeviceName)
        assertEquals(manifest.totalFiles, deserialized.totalFiles)
        assertEquals(manifest.files.size, deserialized.files.size)
        assertEquals("photo.jpg", deserialized.files[0].name)
    }

    @Test
    fun testPacketTypeFromCode() {
        assertEquals(PacketType.HANDSHAKE_REQUEST, PacketType.fromCode(0x01))
        assertEquals(PacketType.TRANSFER_MANIFEST, PacketType.fromCode(0x03))
        assertEquals(PacketType.TRANSFER_COMPLETE, PacketType.fromCode(0x07))
        assertEquals(PacketType.PING, PacketType.fromCode(0xFF.toByte())) // fallback
    }
}
