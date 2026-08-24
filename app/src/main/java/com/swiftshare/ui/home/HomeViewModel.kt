package com.swiftshare.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swiftshare.core.data.db.HistoryEntity
import com.swiftshare.core.data.db.TransferHistoryDao
import com.swiftshare.core.data.preferences.AppPreferences
import com.swiftshare.core.model.NearbyDevice
import com.swiftshare.core.model.TransferStatus
import com.swiftshare.core.model.TrustedDevice
import com.swiftshare.feature_discovery.domain.DeviceRepository
import com.swiftshare.feature_transfer.data.TransferEngine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val deviceRepository: DeviceRepository,
    private val transferEngine: TransferEngine,
    private val historyDao: TransferHistoryDao,
    private val appPreferences: AppPreferences
) : ViewModel() {

    val deviceName: StateFlow<String> = appPreferences.deviceName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "My Phone"
    )

    val trustedDevices: StateFlow<List<TrustedDevice>> = deviceRepository.trustedDevices.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val nearbyDevices: StateFlow<List<NearbyDevice>> = deviceRepository.nearbyDevices.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recentTransfers: StateFlow<List<HistoryEntity>> = historyDao.getRecentHistory(5).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val activeTransferStatus: StateFlow<TransferStatus> = transferEngine.transferStatus

    init {
        startProximityDiscovery()
        transferEngine.startServer()
    }

    fun startProximityDiscovery() {
        viewModelScope.launch {
            appPreferences.deviceName.collect { name ->
                deviceRepository.startDiscovery("SwiftShare-ID", name)
            }
        }
    }

    fun connectToDevice(device: NearbyDevice, onConnected: () -> Unit) {
        deviceRepository.connectToDevice(device) { success ->
            if (success) onConnected()
        }
    }

    class Factory(
        private val deviceRepository: DeviceRepository,
        private val transferEngine: TransferEngine,
        private val historyDao: TransferHistoryDao,
        private val appPreferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(deviceRepository, transferEngine, historyDao, appPreferences) as T
        }
    }
}
