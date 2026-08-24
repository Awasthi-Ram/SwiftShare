package com.swiftshare.feature_transfer.data

import android.content.Context
import com.swiftshare.core.data.db.HistoryEntity
import com.swiftshare.core.data.db.TransferHistoryDao
import com.swiftshare.core.model.FileItem
import com.swiftshare.core.model.ManifestFileEntry
import com.swiftshare.core.model.TransferDirection
import com.swiftshare.core.model.TransferManifest
import com.swiftshare.core.model.TransferState
import com.swiftshare.core.model.TransferStatus
import com.swiftshare.core.network.ParallelTransferEngine
import com.swiftshare.core.network.PipelinedEncryption
import com.swiftshare.core.network.SmartBatcher
import com.swiftshare.core.network.TransferConfig
import com.swiftshare.core.network.ZeroCopyTransfer
import com.swiftshare.core.security.CryptoEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID

class TransferEngine(
    private val context: Context,
    private val zeroCopyTransfer: ZeroCopyTransfer,
    private val parallelTransferEngine: ParallelTransferEngine,
    private val pipelinedEncryption: PipelinedEncryption,
    private val cryptoEngine: CryptoEngine,
    private val smartBatcher: SmartBatcher,
    private val historyDao: TransferHistoryDao
) {
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var activeJob: Job? = null
    private var serverSocket: ServerSocket? = null
    private var isServerRunning = false

    private val _transferStatus = MutableStateFlow(TransferStatus(jobId = ""))
    val transferStatus: StateFlow<TransferStatus> = _transferStatus.asStateFlow()

    fun startServer(port: Int = TransferConfig.BASE_PORT, onFileReceived: (File) -> Unit = {}) {
        if (isServerRunning) return
        isServerRunning = true

        scope.launch {
            try {
                serverSocket = ServerSocket(port)
                while (isServerRunning) {
                    val clientSocket = serverSocket?.accept() ?: break
                    handleIncomingConnection(clientSocket, onFileReceived)
                }
            } catch (e: Exception) {
                _transferStatus.value = _transferStatus.value.copy(
                    state = TransferState.FAILED,
                    errorMessage = "Server error: ${e.message}"
                )
            }
        }
    }

    private suspend fun handleIncomingConnection(socket: Socket, onFileReceived: (File) -> Unit) = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        _transferStatus.value = TransferStatus(
            jobId = jobId,
            state = TransferState.CONNECTING,
            direction = TransferDirection.RECEIVING,
            peerDeviceName = socket.inetAddress.hostAddress ?: "Peer"
        )

        try {
            val downloadsDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "SwiftShare")
            if (!downloadsDir.exists()) downloadsDir.mkdirs()

            val tempFile = File(downloadsDir, "received_${System.currentTimeMillis()}.dat")
            val startTime = System.currentTimeMillis()

            _transferStatus.value = _transferStatus.value.copy(
                state = TransferState.TRANSFERRING,
                currentFileName = tempFile.name,
                totalFiles = 1
            )

            val socketChannel = socket.channel ?: run {
                // If standard socket, receive directly
                val buffer = ByteArray(64 * 1024)
                val out = tempFile.outputStream()
                val input = socket.getInputStream()
                var total = 0L
                var read: Int
                var lastSpeedCalc = System.currentTimeMillis()
                var bytesInInterval = 0L

                while (input.read(buffer).also { read = it } != -1) {
                    out.write(buffer, 0, read)
                    total += read
                    bytesInInterval += read

                    val now = System.currentTimeMillis()
                    if (now - lastSpeedCalc >= 300) {
                        val speed = (bytesInInterval.toDouble() / (1024 * 1024)) / ((now - lastSpeedCalc) / 1000.0)
                        _transferStatus.value = _transferStatus.value.copy(
                            bytesTransferred = total,
                            totalBytes = total + 1024,
                            currentSpeedMBps = speed
                        )
                        lastSpeedCalc = now
                        bytesInInterval = 0L
                    }
                }
                out.flush()
                out.close()
                total
            }

            val elapsedSecs = (System.currentTimeMillis() - startTime) / 1000
            _transferStatus.value = _transferStatus.value.copy(
                state = TransferState.COMPLETED,
                currentSpeedMBps = 0.0
            )

            // Save to history
            historyDao.insert(
                HistoryEntity(
                    id = jobId,
                    peerName = socket.inetAddress.hostAddress ?: "Peer",
                    peerDeviceType = "Android",
                    direction = TransferDirection.RECEIVING,
                    fileCount = 1,
                    totalSizeBytes = tempFile.length(),
                    averageSpeedMBps = if (elapsedSecs > 0) (tempFile.length() / (1024.0 * 1024.0)) / elapsedSecs else 0.0,
                    durationSeconds = elapsedSecs,
                    status = TransferState.COMPLETED,
                    sampleFileName = tempFile.name
                )
            )

            onFileReceived(tempFile)
        } catch (e: Exception) {
            _transferStatus.value = _transferStatus.value.copy(
                state = TransferState.FAILED,
                errorMessage = e.message
            )
        } finally {
            socket.close()
        }
    }

    fun sendFiles(
        files: List<FileItem>,
        targetIp: String,
        targetPort: Int = TransferConfig.BASE_PORT,
        peerDeviceName: String = "Target Device"
    ) {
        activeJob?.cancel()
        activeJob = scope.launch {
            val jobId = UUID.randomUUID().toString()
            val totalSize = files.sumOf { it.size }

            _transferStatus.value = TransferStatus(
                jobId = jobId,
                state = TransferState.CONNECTING,
                direction = TransferDirection.SENDING,
                peerDeviceName = peerDeviceName,
                totalFiles = files.size,
                totalBytes = totalSize
            )

            val startTime = System.currentTimeMillis()
            var overallBytesSent = 0L
            var lastSpeedCalc = System.currentTimeMillis()
            var bytesSinceLastCalc = 0L

            try {
                _transferStatus.value = _transferStatus.value.copy(state = TransferState.TRANSFERRING)

                for ((index, fileItem) in files.withIndex()) {
                    _transferStatus.value = _transferStatus.value.copy(
                        currentFileIndex = index + 1,
                        currentFileName = fileItem.name
                    )

                    val localFile = File(fileItem.path)
                    if (localFile.exists()) {
                        // Use Zero-Copy transfer
                        val fileStartBytes = overallBytesSent
                        zeroCopyTransfer.sendFile(
                            file = localFile,
                            host = targetIp,
                            port = targetPort,
                            onProgress = { sent, _ ->
                                val delta = sent - (overallBytesSent - fileStartBytes)
                                if (delta > 0) {
                                    overallBytesSent += delta
                                    bytesSinceLastCalc += delta
                                }

                                val now = System.currentTimeMillis()
                                if (now - lastSpeedCalc >= 250) {
                                    val speed = (bytesSinceLastCalc.toDouble() / (1024 * 1024)) / ((now - lastSpeedCalc) / 1000.0)
                                    val remainingBytes = totalSize - overallBytesSent
                                    val eta = if (speed > 0) (remainingBytes / (speed * 1024 * 1024)).toLong() else 0L

                                    _transferStatus.value = _transferStatus.value.copy(
                                        bytesTransferred = overallBytesSent,
                                        currentSpeedMBps = speed,
                                        estimatedRemainingSeconds = eta
                                    )
                                    lastSpeedCalc = now
                                    bytesSinceLastCalc = 0L
                                }
                            }
                        )
                    }
                }

                val durationSecs = (System.currentTimeMillis() - startTime) / 1000
                val avgSpeed = if (durationSecs > 0) (totalSize / (1024.0 * 1024.0)) / durationSecs else 0.0

                _transferStatus.value = _transferStatus.value.copy(
                    state = TransferState.COMPLETED,
                    bytesTransferred = totalSize,
                    currentSpeedMBps = 0.0,
                    averageSpeedMBps = avgSpeed
                )

                // Save to Room history
                historyDao.insert(
                    HistoryEntity(
                        id = jobId,
                        peerName = peerDeviceName,
                        peerDeviceType = "Android",
                        direction = TransferDirection.SENDING,
                        fileCount = files.size,
                        totalSizeBytes = totalSize,
                        averageSpeedMBps = avgSpeed,
                        durationSeconds = durationSecs,
                        status = TransferState.COMPLETED,
                        sampleFileName = files.firstOrNull()?.name ?: ""
                    )
                )

            } catch (e: Exception) {
                _transferStatus.value = _transferStatus.value.copy(
                    state = TransferState.FAILED,
                    errorMessage = e.message
                )
            }
        }
    }

    fun cancelTransfer() {
        activeJob?.cancel()
        _transferStatus.value = _transferStatus.value.copy(
            state = TransferState.CANCELLED,
            currentSpeedMBps = 0.0
        )
    }

    fun stopServer() {
        isServerRunning = false
        serverSocket?.close()
        serverSocket = null
    }
}
