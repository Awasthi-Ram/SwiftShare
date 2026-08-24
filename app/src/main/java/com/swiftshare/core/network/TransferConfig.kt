package com.swiftshare.core.network

/**
 * TurboTransfer Protocol (TTP) Configuration
 * All tuning constants for maximum transfer speed.
 */
object TransferConfig {
    // ─── Connection ─────────────────────────────────────────────
    /** Always attempt 5GHz Wi-Fi Direct first for max bandwidth */
    const val FORCE_5GHZ = true

    /** Number of concurrent TCP streams for parallel file transfer */
    const val PARALLEL_STREAMS = 4

    /** TCP send buffer size (256KB) — matches high-bandwidth Wi-Fi Direct */
    const val SOCKET_SEND_BUFFER = 256 * 1024

    /** TCP receive buffer size (256KB) */
    const val SOCKET_RECV_BUFFER = 256 * 1024

    /** Disable Nagle's algorithm — send immediately, don't wait to batch small packets */
    const val TCP_NODELAY = true

    /** Port range for file transfer server sockets */
    const val BASE_PORT = 42420
    const val DISCOVERY_PORT = 42419

    // ─── Transfer ───────────────────────────────────────────────
    /** Bytes per FileChannel.transferTo() call for zero-copy transfer */
    const val ZERO_COPY_WINDOW = 8L * 1024 * 1024  // 8MB

    /** DirectByteBuffer size for encrypted transfers (off-heap, no GC) */
    const val DIRECT_BUFFER_SIZE = 2 * 1024 * 1024  // 2MB

    /** Files smaller than this get batched into a single stream */
    const val SMALL_FILE_THRESHOLD = 10L * 1024 * 1024  // 10MB

    /** Minimum file size to enable parallel multi-stream transfer */
    const val MIN_PARALLEL_SIZE = 10L * 1024 * 1024  // 10MB

    // ─── Adaptive Chunking ──────────────────────────────────────
    /** Starting chunk size before speed measurement */
    const val INITIAL_CHUNK_SIZE = 1L * 1024 * 1024  // 1MB

    /** Maximum chunk size for high-speed connections */
    const val MAX_CHUNK_SIZE = 4L * 1024 * 1024  // 4MB

    /** Minimum chunk size for slow/lossy connections */
    const val MIN_CHUNK_SIZE = 256L * 1024  // 256KB

    // ─── Resume ─────────────────────────────────────────────────
    /** Save transfer progress checkpoint every N bytes */
    const val CHECKPOINT_INTERVAL = 5L * 1024 * 1024  // 5MB

    /** Maximum auto-retry attempts on connection drop */
    const val MAX_RETRY_ATTEMPTS = 3

    /** Delay between retry attempts (ms) */
    const val RETRY_DELAY_MS = 1000L

    // ─── Encryption ─────────────────────────────────────────────
    const val ENCRYPTION_ALGO = "AES/GCM/NoPadding"
    const val KEY_SIZE_BITS = 256
    const val GCM_IV_SIZE = 12    // 96-bit IV (GCM standard)
    const val GCM_TAG_BITS = 128  // 128-bit authentication tag

    // ─── Protocol ───────────────────────────────────────────────
    /** Magic bytes to identify SwiftShare protocol packets */
    val PROTOCOL_MAGIC = byteArrayOf(0x53, 0x53, 0x54, 0x50)  // "SSTP"

    /** Protocol version */
    const val PROTOCOL_VERSION: Byte = 1

    /** Maximum filename length in bytes */
    const val MAX_FILENAME_LENGTH = 512

    /** Header size per batched file: name(512) + size(8) + checksum(32) + mime(64) */
    const val BATCH_HEADER_SIZE = 616

    // ─── Speed Thresholds (MB/s) ────────────────────────────────
    const val SPEED_ULTRA = 80.0
    const val SPEED_FAST = 40.0
    const val SPEED_MEDIUM = 10.0
}
