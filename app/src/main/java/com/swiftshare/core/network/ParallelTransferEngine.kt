package com.swiftshare.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.net.InetSocketAddress
import java.net.StandardSocketOptions
import java.nio.channels.SocketChannel
import java.util.concurrent.atomic.AtomicLongArray
import kotlin.math.min

/**
 * Parallel Multi-Stream Transfer Engine
 *
 * Splits large files across multiple concurrent TCP connections to saturate
 * the Wi-Fi Direct bandwidth. A single TCP stream typically can't fill the
 * full pipe — 4 parallel streams can achieve ~3-4x throughput.
 *
 * Example: 100MB file with 4 streams
 *   Stream 1: bytes   0 - 24MB  ─┐
 *   Stream 2: bytes  25 - 49MB  ─┼─ All transferring simultaneously
 *   Stream 3: bytes  50 - 74MB  ─┤
 *   Stream 4: bytes  75 - 100MB ─┘
 */
class ParallelTransferEngine(
    private val zeroCopyTransfer: ZeroCopyTransfer = ZeroCopyTransfer()
) {
    /**
     * Determine optimal stream count based on file size.
     */
    fun getOptimalStreamCount(fileSize: Long): Int {
        return when {
            fileSize < TransferConfig.MIN_PARALLEL_SIZE -> 1
            fileSize < 100L * 1024 * 1024 -> 2   // 10-100MB: 2 streams
            fileSize < 1024L * 1024 * 1024 -> 4   // 100MB-1GB: 4 streams
            else -> TransferConfig.PARALLEL_STREAMS // >1GB: configured max
        }
    }

    /**
     * Send a file using parallel TCP streams for maximum throughput.
     *
     * @param file The file to send
     * @param host Target device IP address
     * @param basePorts List of ports, one per stream
     * @param onProgress Callback with (totalBytesSent, totalFileSize)
     */
    suspend fun sendFileParallel(
        file: File,
        host: String,
        basePorts: List<Int>,
        onProgress: suspend (totalSent: Long, totalSize: Long) -> Unit = { _, _ -> }
    ) = coroutineScope {
        val fileSize = file.length()
        val streamCount = basePorts.size
        val progress = AtomicLongArray(streamCount)

        // Calculate byte ranges for each stream
        val chunkSize = fileSize / streamCount
        val ranges = (0 until streamCount).map { i ->
            val start = i * chunkSize
            val end = if (i == streamCount - 1) fileSize else (i + 1) * chunkSize
            start to end
        }

        // Launch all streams concurrently
        val jobs = ranges.mapIndexed { index, (startByte, endByte) ->
            async(Dispatchers.IO) {
                val socketChannel = SocketChannel.open().apply {
                    setOption(StandardSocketOptions.SO_SNDBUF, TransferConfig.SOCKET_SEND_BUFFER)
                    setOption(StandardSocketOptions.TCP_NODELAY, TransferConfig.TCP_NODELAY)
                    connect(InetSocketAddress(host, basePorts[index]))
                }

                val fileChannel = FileInputStream(file).channel
                var position = startByte
                val rangeSize = endByte - startByte

                try {
                    while (position < endByte) {
                        val remaining = endByte - position
                        val windowSize = min(TransferConfig.ZERO_COPY_WINDOW, remaining)

                        val transferred = fileChannel.transferTo(position, windowSize, socketChannel)

                        if (transferred > 0) {
                            position += transferred
                            progress.set(index, position - startByte)

                            // Aggregate progress from all streams
                            val totalSent = (0 until streamCount).sumOf { progress.get(it) }
                            onProgress(totalSent, fileSize)
                        } else if (transferred == 0L && position < endByte) {
                            kotlinx.coroutines.yield()
                        }
                    }
                } finally {
                    fileChannel.close()
                    socketChannel.close()
                }
            }
        }

        jobs.awaitAll()
    }
}
