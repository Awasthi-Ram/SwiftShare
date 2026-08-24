package com.swiftshare.ui.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swiftshare.core.model.NearbyDevice
import com.swiftshare.feature_discovery.domain.DeviceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class NearbyViewModel(
    private val deviceRepository: DeviceRepository
) : ViewModel() {

    val nearbyDevices: StateFlow<List<NearbyDevice>> = deviceRepository.nearbyDevices.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun startScanning() {
        deviceRepository.startDiscovery("SwiftSharePhone", "My Phone")
    }

    fun stopScanning() {
        deviceRepository.stopDiscovery()
    }

    fun connectToDevice(device: NearbyDevice, onResult: (Boolean) -> Unit) {
        deviceRepository.connectToDevice(device, onResult)
    }

    class Factory(
        private val deviceRepository: DeviceRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NearbyViewModel(deviceRepository) as T
        }
    }
}
