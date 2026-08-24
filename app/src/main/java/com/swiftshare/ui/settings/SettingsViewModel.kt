package com.swiftshare.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swiftshare.core.data.preferences.AppPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appPreferences: AppPreferences
) : ViewModel() {

    val deviceName: StateFlow<String> = appPreferences.deviceName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "My Phone"
    )

    val force5Ghz: StateFlow<Boolean> = appPreferences.force5Ghz.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )

    val parallelStreams: StateFlow<Int> = appPreferences.parallelStreams.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 4
    )

    val autoAcceptTrusted: StateFlow<Boolean> = appPreferences.autoAcceptTrusted.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )

    val savePath: StateFlow<String> = appPreferences.savePath.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "Download/SwiftShare"
    )

    fun updateDeviceName(name: String) {
        viewModelScope.launch { appPreferences.setDeviceName(name) }
    }

    fun setForce5Ghz(force: Boolean) {
        viewModelScope.launch { appPreferences.setForce5Ghz(force) }
    }

    fun setParallelStreams(count: Int) {
        viewModelScope.launch { appPreferences.setParallelStreams(count) }
    }

    fun setAutoAcceptTrusted(auto: Boolean) {
        viewModelScope.launch { appPreferences.setAutoAcceptTrusted(auto) }
    }

    class Factory(
        private val appPreferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(appPreferences) as T
        }
    }
}
