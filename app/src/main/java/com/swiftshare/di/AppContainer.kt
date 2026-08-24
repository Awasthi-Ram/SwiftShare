package com.swiftshare.di

import android.content.Context
import androidx.room.Room
import com.swiftshare.core.data.db.SwiftShareDatabase
import com.swiftshare.core.data.db.TransferHistoryDao
import com.swiftshare.core.data.db.TrustedDeviceDao
import com.swiftshare.core.data.preferences.AppPreferences
import com.swiftshare.core.network.ConnectionSelector
import com.swiftshare.core.network.ParallelTransferEngine
import com.swiftshare.core.network.PipelinedEncryption
import com.swiftshare.core.network.SmartBatcher
import com.swiftshare.core.network.TransferResumeManager
import com.swiftshare.core.network.ZeroCopyTransfer
import com.swiftshare.core.security.CryptoEngine
import com.swiftshare.feature_discovery.data.BleAdvertiser
import com.swiftshare.feature_discovery.data.BleScanner
import com.swiftshare.feature_discovery.data.WifiDirectManager
import com.swiftshare.feature_discovery.domain.DeviceRepository
import com.swiftshare.feature_transfer.data.TransferEngine

/**
 * AppContainer provides manual dependency injection without annotation-processing
 * plugin overhead. This is 100% compatible with AGP 9.0+, fast to compile, and robust.
 */
class AppContainer(private val context: Context) {

    val database: SwiftShareDatabase by lazy {
        Room.databaseBuilder(
            context,
            SwiftShareDatabase::class.java,
            "swiftshare_db"
        ).fallbackToDestructiveMigration().build()
    }

    val trustedDeviceDao: TrustedDeviceDao by lazy { database.trustedDeviceDao() }
    val transferHistoryDao: TransferHistoryDao by lazy { database.transferHistoryDao() }

    val appPreferences: AppPreferences by lazy { AppPreferences(context) }

    val cryptoEngine: CryptoEngine by lazy { CryptoEngine() }
    val zeroCopyTransfer: ZeroCopyTransfer by lazy { ZeroCopyTransfer() }
    val parallelTransferEngine: ParallelTransferEngine by lazy { ParallelTransferEngine(zeroCopyTransfer) }
    val pipelinedEncryption: PipelinedEncryption by lazy { PipelinedEncryption(cryptoEngine) }
    val smartBatcher: SmartBatcher by lazy { SmartBatcher() }
    val transferResumeManager: TransferResumeManager by lazy { TransferResumeManager() }
    val connectionSelector: ConnectionSelector by lazy { ConnectionSelector() }

    val bleAdvertiser: BleAdvertiser by lazy { BleAdvertiser(context) }
    val bleScanner: BleScanner by lazy { BleScanner(context) }
    val wifiDirectManager: WifiDirectManager by lazy { WifiDirectManager(context) }

    val deviceRepository: DeviceRepository by lazy {
        DeviceRepository(
            bleScanner = bleScanner,
            bleAdvertiser = bleAdvertiser,
            wifiDirectManager = wifiDirectManager,
            trustedDeviceDao = trustedDeviceDao
        )
    }

    val transferEngine: TransferEngine by lazy {
        TransferEngine(
            context = context,
            zeroCopyTransfer = zeroCopyTransfer,
            parallelTransferEngine = parallelTransferEngine,
            pipelinedEncryption = pipelinedEncryption,
            cryptoEngine = cryptoEngine,
            smartBatcher = smartBatcher,
            historyDao = transferHistoryDao
        )
    }
}
