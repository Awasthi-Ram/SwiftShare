package com.swiftshare.core.network

import com.swiftshare.core.security.CryptoEngine
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.channels.SocketChannel
import javax.crypto.SecretKey
import kotlin.math.min

/**
 * Pipelined Encrypted Transfer
 *
 * Implements double-buffered asynchronous encryption:
 * While SocketChannel transmits encrypted chunk N, CPU encrypts chunk N+1 in parallel.
 * Utilizes DirectByteBuffer off-heap memory to avoid Garbage Collection stalls.
 */
class PipelinedEncryption(
    private val cryptoEngine: CryptoEngine = CryptoEngine()
) {

    suspend fun sendEncryptedFile(
        file: File,
        socketChannel: SocketChannel,
        sessionKey: SecretKey,
        startPosition: Long = 0L,
        onProgress: suspend (bytesSent: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Long = withContext(Dispatchers.IO) {
        val fileChannel = FileInputStream(file).channel
        val totalFileSize = fileChannel.size()

        if (startPosition > 0) {
            fileChannel.position(startPosition)
        }

        val rawBufferA = ByteBuffer.allocateDirect(TransferConfig.DIRECT_BUFFER_SIZE)
        val rawBufferB = ByteBuffer.allocateDirect(TransferConfig.DIRECT_BUFFER_SIZE)

        val encBufferA = ByteBuffer.allocateDirect(TransferConfig.DIRECT_BUFFER_SIZE + 16 + 12)
        val encBufferB = ByteBuffer.allocateDirect(TransferConfig.DIRECT_BUFFER_SIZE + 16 + 12)

        var activeRaw = rawBufferA
        var shadowRaw = rawBufferB
        var activeEnc = encBufferA
        var shadowEnc = encBufferB

        var totalSent = startPosition
        var pendingSocketWrite: Deferred<Int>? = null

        coroutineScope {
            while (fileChannel.position() < totalFileSize) {
                activeRaw.clear()
                activeEnc.clear()

                val bytesReadFromFile = fileChannel.read(activeRaw)
                if (bytesReadFromFile <= 0) break

                activeRaw.flip()

                // Generate per-chunk IV
                val iv = cryptoEngine.generateRandomIV()

                // Encrypt current chunk into activeEnc
                val plainBytes = ByteArray(bytesReadFromFile)
                activeRaw.get(plainBytes)
                val cipherBytes = cryptoEngine.encrypt(plainBytes, sessionKey, iv)

                // Structure frame: [4-byte length][12-byte IV][Ciphertext + 16-byte GCM Tag]
                activeEnc.putInt(cipherBytes.size + iv.size)
                activeEnc.put(iv)
                activeEnc.put(cipherBytes)
                activeEnc.flip()

                // Await previous socket write if in progress
                val lastSentBytes = pendingSocketWrite?.await() ?: 0
                totalSent += bytesReadFromFile
                onProgress(totalSent, totalFileSize)

                // Swap buffers
                val tempRaw = activeRaw
                activeRaw = shadowRaw
                shadowRaw = tempRaw

                val tempEnc = activeEnc
                activeEnc = shadowEnc
                shadowEnc = tempEnc

                // Dispatch socket write for shadowEnc in background IO thread
                val sendBuffer = shadowEnc.duplicate()
                pendingSocketWrite = async(Dispatchers.IO) {
                    var written = 0
                    while (sendBuffer.hasRemaining()) {
                        written += socketChannel.write(sendBuffer)
                    }
                    written
                }
            }

            // Await final remaining write
            pendingSocketWrite?.await()
        }

        fileChannel.close()
        totalSent
    }

    suspend fun receiveEncryptedFile(
        outputFile: File,
        socketChannel: SocketChannel,
        sessionKey: SecretKey,
        expectedPlainSize: Long,
        startPosition: Long = 0L,
        onProgress: suspend (bytesReceived: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Long = withContext(Dispatchers.IO) {
        val fileChannel = java.io.RandomAccessFile(outputFile, "rw").channel
        fileChannel.position(startPosition)

        var totalDecryptedBytes = startPosition
        val lengthBuffer = ByteBuffer.allocate(4)

        try {
            while (totalDecryptedBytes < expectedPlainSize) {
                lengthBuffer.clear()
                while (lengthBuffer.hasRemaining()) {
                    if (socketChannel.read(lengthBuffer) == -1) break
                }
                lengthBuffer.flip()
                if (lengthBuffer.remaining() < 4) break

                val frameLength = lengthBuffer.int
                val frameBuffer = ByteBuffer.allocate(frameLength)

                while (frameBuffer.hasRemaining()) {
                    if (socketChannel.read(frameBuffer) == -1) break
                }
                frameBuffer.flip()

                val iv = ByteArray(12)
                frameBuffer.get(iv)

                val cipherBytes = ByteArray(frameBuffer.remaining())
                frameBuffer.get(cipherBytes)

                val plainBytes = cryptoEngine.decrypt(cipherBytes, sessionKey, iv)
                fileChannel.write(ByteBuffer.wrap(plainBytes))

                totalDecryptedBytes += plainBytes.size
                onProgress(totalDecryptedBytes, expectedPlainSize)
            }
        } finally {
            fileChannel.close()
        }

        totalDecryptedBytes
    }
}
