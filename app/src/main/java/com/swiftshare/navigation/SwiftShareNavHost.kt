package com.swiftshare.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swiftshare.di.AppContainer
import com.swiftshare.ui.files.FilePickerScreen
import com.swiftshare.ui.files.FilePickerViewModel
import com.swiftshare.ui.history.HistoryScreen
import com.swiftshare.ui.history.HistoryViewModel
import com.swiftshare.ui.home.HomeScreen
import com.swiftshare.ui.home.HomeViewModel
import com.swiftshare.ui.nearby.NearbyDevicesScreen
import com.swiftshare.ui.nearby.NearbyViewModel
import com.swiftshare.ui.settings.SettingsScreen
import com.swiftshare.ui.settings.SettingsViewModel
import com.swiftshare.ui.transfer.TransferProgressScreen
import com.swiftshare.ui.transfer.TransferViewModel
import com.swiftshare.ui.trusted.TrustedDevicesScreen
import com.swiftshare.ui.trusted.TrustedDevicesViewModel

sealed class Screen {
    object Home : Screen()
    object FilePicker : Screen()
    object Nearby : Screen()
    object Transfer : Screen()
    object Trusted : Screen()
    object History : Screen()
    object Settings : Screen()
}

@Composable
fun SwiftShareNavHost(container: AppContainer) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }

    when (currentScreen) {
        is Screen.Home -> {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(
                    container.deviceRepository,
                    container.transferEngine,
                    container.transferHistoryDao,
                    container.appPreferences
                )
            )
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToSend = { currentScreen = Screen.FilePicker },
                onNavigateToReceive = { currentScreen = Screen.Nearby },
                onNavigateToNearby = { currentScreen = Screen.Nearby },
                onNavigateToTrusted = { currentScreen = Screen.Trusted },
                onNavigateToHistory = { currentScreen = Screen.History },
                onNavigateToSettings = { currentScreen = Screen.Settings },
                onNavigateToTransfer = { currentScreen = Screen.Transfer }
            )
        }
        is Screen.FilePicker -> {
            val filePickerViewModel: FilePickerViewModel = viewModel(
                factory = FilePickerViewModel.Factory(context, container.transferEngine)
            )
            FilePickerScreen(
                viewModel = filePickerViewModel,
                onNavigateBack = { currentScreen = Screen.Home },
                onStartTransfer = { currentScreen = Screen.Transfer }
            )
        }
        is Screen.Nearby -> {
            val nearbyViewModel: NearbyViewModel = viewModel(
                factory = NearbyViewModel.Factory(container.deviceRepository)
            )
            NearbyDevicesScreen(
                viewModel = nearbyViewModel,
                onNavigateBack = { currentScreen = Screen.Home },
                onDeviceSelected = { currentScreen = Screen.FilePicker }
            )
        }
        is Screen.Transfer -> {
            val transferViewModel: TransferViewModel = viewModel(
                factory = TransferViewModel.Factory(container.transferEngine)
            )
            TransferProgressScreen(
                viewModel = transferViewModel,
                onNavigateHome = { currentScreen = Screen.Home }
            )
        }
        is Screen.Trusted -> {
            val trustedViewModel: TrustedDevicesViewModel = viewModel(
                factory = TrustedDevicesViewModel.Factory(
                    container.deviceRepository,
                    container.cryptoEngine
                )
            )
            TrustedDevicesScreen(
                viewModel = trustedViewModel,
                onNavigateBack = { currentScreen = Screen.Home }
            )
        }
        is Screen.History -> {
            val historyViewModel: HistoryViewModel = viewModel(
                factory = HistoryViewModel.Factory(container.transferHistoryDao)
            )
            HistoryScreen(
                viewModel = historyViewModel,
                onNavigateBack = { currentScreen = Screen.Home }
            )
        }
        is Screen.Settings -> {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(container.appPreferences)
            )
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { currentScreen = Screen.Home }
            )
        }
    }
}
