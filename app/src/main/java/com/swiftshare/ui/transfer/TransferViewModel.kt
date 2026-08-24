package com.swiftshare.ui.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.swiftshare.core.model.TransferStatus
import com.swiftshare.feature_transfer.data.TransferEngine
import kotlinx.coroutines.flow.StateFlow

class TransferViewModel(
    private val transferEngine: TransferEngine
) : ViewModel() {

    val transferStatus: StateFlow<TransferStatus> = transferEngine.transferStatus

    fun cancelTransfer() {
        transferEngine.cancelTransfer()
    }

    class Factory(
        private val transferEngine: TransferEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransferViewModel(transferEngine) as T
        }
    }
}
