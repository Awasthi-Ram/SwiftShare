package com.swiftshare.core.network

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

enum class PacketType(val code: Byte) {
    HANDSHAKE_REQUEST(0x01),
    HANDSHAKE_RESPONSE(0x02),
    TRANSFER_MANIFEST(0x03),
    MANIFEST_ACK(0x04),
    FILE_HEADER(0x05),
    CHUNK_ACK(0x06),
    TRANSFER_COMPLETE(0x07),
    TRANSFER_CANCEL(0x08),
    RESUME_REQUEST(0x09),
    RESUME_RESPONSE(0x0A),
    PING(0x0B),
    PONG(0x0C);

    companion object {
        fun fromCode(code: Byte): PacketType = entries.firstOrNull { it.code == code } ?: PING
    }
}

/**
 * Binary Wire Protocol Frame:
 * [4-byte MAGIC "SSTP"] [1-byte VERSION] [1-byte PACKET_TYPE] [4-byte PAYLOAD_LENGTH] [PAYLOAD_BYTES]
 */
object TransferProtocol {

    @PublishedApi
    internal val json = Json { ignoreUnknownKeys = true }

    fun writeFrame(out: OutputStream, type: PacketType, payload: ByteArray) {
        val header = ByteBuffer.allocate(10)
        header.put(TransferConfig.PROTOCOL_MAGIC)
        header.put(TransferConfig.PROTOCOL_VERSION)
        header.put(type.code)
        header.putInt(payload.size)

        out.write(header.array())
        if (payload.isNotEmpty()) {
            out.write(payload)
        }
        out.flush()
    }

    fun readFrame(input: InputStream): Pair<PacketType, ByteArray>? {
        val magicBuffer = ByteArray(4)
        var read = 0
        while (read < 4) {
            val r = input.read(magicBuffer, read, 4 - read)
            if (r == -1) return null
            read += r
        }

        if (!magicBuffer.contentEquals(TransferConfig.PROTOCOL_MAGIC)) {
            return null
        }

        val version = input.read()
        if (version == -1) return null

        val typeCode = input.read()
        if (typeCode == -1) return null
        val type = PacketType.fromCode(typeCode.toByte())

        val lengthBytes = ByteArray(4)
        read = 0
        while (read < 4) {
            val r = input.read(lengthBytes, read, 4 - read)
            if (r == -1) return null
            read += r
        }
        val length = ByteBuffer.wrap(lengthBytes).int

        val payload = ByteArray(length)
        read = 0
        while (read < length) {
            val r = input.read(payload, read, length - read)
            if (r == -1) return null
            read += r
        }

        return type to payload
    }

    inline fun <reified T> serializeJson(obj: T): ByteArray {
        return json.encodeToString(obj).toByteArray(StandardCharsets.UTF_8)
    }

    inline fun <reified T> deserializeJson(bytes: ByteArray): T {
        val str = String(bytes, StandardCharsets.UTF_8)
        return json.decodeFromString<T>(str)
    }
}
