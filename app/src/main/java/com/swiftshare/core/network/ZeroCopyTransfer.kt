package com.swiftshare.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.net.InetSocketAddress
import java.net.StandardSocketOptions
import java.nio.channels.SocketChannel
import kotlin.math.min

/**
 * Zero-Copy File Transfer Engine
 *
 * Uses FileChannel.transferTo() which triggers the Linux kernel's sendfile()
 * syscall. Data goes directly from disk → kernel → network socket without
 * ever entering Java heap memory.
 *
 * This eliminates 2 unnecessary memory copies vs standard InputStream/OutputStream,
 * giving ~30-50% speed improvement.
 */
class ZeroCopyTransfer {

    /**
     * Send a file using zero-copy kernel transfer.
     *
     * @param file The file to send
     * @param host Target device IP address
     * @param port Target device port
     * @param startPosition Resume position (0 for new transfer)
     * @param onProgress Callback with (bytesSent, totalBytes)
     * @return Total bytes transferred
     */
    suspend fun sendFile(
        file: File,
        host: String,
        port: Int,
        startPosition: Long = 0,
        onProgress: suspend (bytesSent: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Long = withContext(Dispatchers.IO) {
        val socketChannel = SocketChannel.open().apply {
            setOption(StandardSocketOptions.SO_SNDBUF, TransferConfig.SOCKET_SEND_BUFFER)
            setOption(StandardSocketOptions.TCP_NODELAY, TransferConfig.TCP_NODELAY)
            connect(InetSocketAddress(host, port))
        }

        val fileChannel = FileInputStream(file).channel
        val fileSize = fileChannel.size()
        var position = startPosition
        var totalTransferred = 0L

        try {
            while (position < fileSize) {
                val remaining = fileSize - position
                val windowSize = min(TransferConfig.ZERO_COPY_WINDOW, remaining)

                // Zero-copy: FileChannel → Kernel sendfile() → Socket
                // Data never enters Java heap!
                val transferred = fileChannel.transferTo(position, windowSize, socketChannel)

                if (transferred > 0) {
                    position += transferred
                    totalTransferred += transferred
                    onProgress(position, fileSize)
                } else if (transferred == 0L && position < fileSize) {
                    // Socket buffer is full, yield briefly
                    kotlinx.coroutines.yield()
                }
            }
        } finally {
            fileChannel.close()
            socketChannel.close()
        }

        totalTransferred
    }

    /**
     * Receive a file using NIO channel transfer.
     *
     * @param outputFile File to write received data to
     * @param socketChannel Connected socket channel
     * @param expectedSize Expected file size in bytes
     * @param startPosition Resume position (0 for new transfer)
     * @param onProgress Callback with (bytesReceived, totalBytes)
     * @return Total bytes received
     */
    suspend fun receiveFile(
        outputFile: File,
        socketChannel: SocketChannel,
        expectedSize: Long,
        startPosition: Long = 0,
        onProgress: suspend (bytesReceived: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Long = withContext(Dispatchers.IO) {
        val fileChannel = java.io.RandomAccessFile(outputFile, "rw").channel
        fileChannel.position(startPosition)

        var totalReceived = startPosition
        val buffer = java.nio.ByteBuffer.allocateDirect(TransferConfig.DIRECT_BUFFER_SIZE)

        try {
            while (totalReceived < expectedSize) {
                buffer.clear()
                val remaining = expectedSize - totalReceived
                if (remaining < buffer.capacity()) {
                    buffer.limit(remaining.toInt())
                }

                val bytesRead = socketChannel.read(buffer)
                if (bytesRead == -1) break  // Connection closed

                if (bytesRead > 0) {
                    buffer.flip()
                    while (buffer.hasRemaining()) {
                        fileChannel.write(buffer)
                    }
                    totalReceived += bytesRead
                    onProgress(totalReceived, expectedSize)
                }
            }
        } finally {
            fileChannel.close()
        }

        totalReceived
    }
}
