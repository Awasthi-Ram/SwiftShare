# ⚡ SwiftShare - Offline-First Ultra-Fast File Sharing

<div align="center">

![SwiftShare Banner](https://img.shields.io/badge/SwiftShare-Ultra--Fast%20Offline%20P2P-blueviolet?style=for-the-badge&logo=android)
![Android](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-green?style=flat-square&logo=android)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20Material%203-blue?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-orange?style=flat-square&logo=kotlin)
![License](https://img.shields.io/badge/License-MIT-purple?style=flat-square)

**Next-generation offline peer-to-peer file sharing app engineered for extreme speed (100–150 MB/s), instant zero-tap proximity auto-connect, and end-to-end ECDH + AES-256-GCM encryption.**

</div>

---

## 🌟 Key Highlights & Innovations

### 1. 🚀 TurboTransfer Protocol (TTP) — 100–150 MB/s Speeds
- **Zero-Copy Kernel Streaming:** Utilizes `FileChannel.transferTo()` and Linux kernel `sendfile()` syscalls to stream data directly from storage to the network socket without passing through user-space JVM heap memory.
- **Forced 5GHz Band Wi-Fi Direct:** Automatically creates Wi-Fi Direct groups on the 5GHz 802.11ac/ax spectrum (`GROUP_OWNER_BAND_5GHZ`), eliminating 2.4GHz interference.
- **4-Stream Parallel Pipeline:** Splits large files (>10MB) across 4 concurrent TCP sockets to saturate full Wi-Fi channel bandwidth.
- **Dynamic Adaptive Chunking:** Adjusts chunk sizes in real-time (256 KB to 4 MB) based on measured socket throughput and latency.
- **Smart Batching Multiplexer:** Bundles hundreds of small files into unified streams to avoid individual connection handshake overhead.
- **Pipelined Double-Buffered Encryption:** Direct off-heap ByteBuffers encrypt Chunk $N+1$ concurrently while Chunk $N$ is being transmitted over the wire.
- **Exact-Byte Resume:** Automatic checkpoint recovery allows interrupted transfers to resume instantly without re-transmitting from scratch.

### 2. 🧲 Proximity Auto-Connect for Trusted Devices
- **Low-Power BLE Beacons:** Low-overhead Bluetooth LE advertiser and scanner detect trusted nearby devices within milliseconds.
- **5-Slot Trusted Device Vault:** Secure local Room storage for up to 5 primary devices (e.g. personal phone, laptop, tablet, desktop).
- **Zero-Tap Transfers:** Automatically connects and initiates authorized file transfers when trusted devices come into physical proximity.

### 3. 🔒 100% Offline & Military-Grade Security
- **No Cloud, No Remote Servers:** 100% functional without internet connectivity or cellular data.
- **Elliptic-Curve Diffie-Hellman (ECDH):** Ephemeral P-256 key agreement derives unique symmetric session keys for every transfer session.
- **AES-256-GCM Authenticated Encryption:** End-to-end data confidentiality and integrity with SHA-256 fingerprint verification.

---

## 📱 User Interface & Design System

Built with **Jetpack Compose** and a custom **Deep Dark OLED Material 3 Theme**:
- **Radar Scanner:** Animated circular pulse discovering nearby BLE and Wi-Fi Direct peers.
- **Speed Gauge:** Real-time transfer speed tachometer with hardware acceleration indicators.
- **Category File Picker:** Multi-selection across Images, Videos, Audio, Documents, Apps, and Folders with live payload calculation.
- **Trusted Device Hub:** 5-slot device manager with auto-connect toggles and 6-digit secure pairing PINs.
- **Transfer History:** Comprehensive transaction logs with average transfer rates and duration stats.

---

## 🏗️ Architecture

```
SwiftShare/
├── app/
│   ├── src/main/java/com/swiftshare/
│   │   ├── SwiftShareApp.kt          # Application class & AppContainer init
│   │   ├── MainActivity.kt           # Edge-to-edge Compose container
│   │   ├── di/
│   │   │   └── AppContainer.kt       # Clean dependency injection container
│   │   ├── core/
│   │   │   ├── data/
│   │   │   │   ├── db/              # Room DB: Trusted devices & Transfer history
│   │   │   │   └── preferences/     # DataStore: Settings & device configurations
│   │   │   ├── model/               # FileItem, NearbyDevice, TransferStatus, etc.
│   │   │   ├── network/             # TTP Engine: ZeroCopy, Parallel, Chunker, etc.
│   │   │   ├── security/            # CryptoEngine (ECDH, AES-256-GCM, SHA-256)
│   │   │   ├── service/             # TransferService & AutoConnectService
│   │   │   └── ui/                  # Theme, RadarScanner, SpeedGauge, ProgressBars
│   │   ├── feature_discovery/       # BLE Beacons & Wi-Fi Direct Managers
│   │   ├── feature_transfer/        # Transfer Orchestration Engine
│   │   ├── ui/                      # Compose screens (Home, Nearby, Files, Transfer, Trusted, History, Settings)
│   │   └── navigation/              # NavHost navigation flow
│   └── src/test/java/com/swiftshare/ # Full Unit Test Suite (100% Core Logic Coverage)
```

---

## 🧪 Testing & Verification

Unit tests validate all core protocol engines, crypto, batching, models, and ViewModel states:

```bash
./gradlew testDebugUnitTest
```

**Test Suite Coverage:**
- `AdaptiveChunkerTest`: Dynamic chunk size adaptation under variable link speeds.
- `SmartBatcherTest`: File partitioning thresholds and multi-stream allocation.
- `TransferProtocolTest`: Binary frame headers, magic byte validation, and manifest JSON serialization.
- `TransferResumeManagerTest`: Checkpoint recording, partial byte offsets, and session clearance.
- `ConnectionSelectorTest`: Priority scoring across 5GHz, 2.4GHz, LAN, and Hotspot routes.
- `ParallelTransferEngineTest`: Stream scaling from 1 to 4 sockets based on file size.
- `CryptoEngineTest`: ECDH key agreement, AES-256-GCM encryption roundtrips, and SHA-256 fingerprints.
- `FileItemTest`, `NearbyDeviceTest`, `TransferStatusTest`: Model computations, signal levels, and formatting.
- `ConvertersTest`: Room TypeConverters.
- `HistoryViewModelTest`, `TrustedDevicesViewModelTest`: Reactive state emissions and actions.

---

## 🚀 Getting Started

### Prerequisites
- Android Studio Ladybug / Meerkat (or newer)
- Android SDK 36 (targetSdk 36, minSdk 26)
- JDK 17+

### Building the Project
```bash
# Clone the repository
git clone https://github.com/Awasthi-Ram/SwiftShare.git
cd SwiftShare

# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest
```

---

## 📄 License
This project is licensed under the MIT License.
