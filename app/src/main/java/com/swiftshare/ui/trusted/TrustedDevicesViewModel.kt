package com.swiftshare.ui.trusted

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swiftshare.core.model.DeviceType
import com.swiftshare.core.model.TrustedDevice
import com.swiftshare.core.security.CryptoEngine
import com.swiftshare.feature_discovery.domain.DeviceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class TrustedDevicesViewModel(
    private val deviceRepository: DeviceRepository,
    private val cryptoEngine: CryptoEngine
) : ViewModel() {

    val trustedDevices: StateFlow<List<TrustedDevice>> = deviceRepository.trustedDevices.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun addDevice(name: String, type: DeviceType, autoConnect: Boolean) {
        viewModelScope.launch {
            val keyPair = cryptoEngine.generateEphemeralKeyPair()
            val fingerprint = cryptoEngine.computeFingerprint(keyPair.public.encoded)
            val currentCount = trustedDevices.value.size
            if (currentCount < 5) {
                deviceRepository.addTrustedDevice(
                    TrustedDevice(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        deviceType = type,
                        publicKeyString = keyPair.public.encoded.joinToString("") { "%02x".format(it) },
                        fingerprint = fingerprint,
                        autoConnectEnabled = autoConnect,
                        slotNumber = currentCount + 1
                    )
                )
            }
        }
    }

    fun removeDevice(deviceId: String) {
        viewModelScope.launch {
            deviceRepository.removeTrustedDevice(deviceId)
        }
    }

    fun toggleAutoConnect(device: TrustedDevice, enabled: Boolean) {
        viewModelScope.launch {
            deviceRepository.updateAutoConnect(device, enabled)
        }
    }

    fun generatePairingCode(): String {
        return "%06d".format(Random.nextInt(100000, 999999))
    }

    class Factory(
        private val deviceRepository: DeviceRepository,
        private val cryptoEngine: CryptoEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrustedDevicesViewModel(deviceRepository, cryptoEngine) as T
        }
    }
}
