package com.swiftshare.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swiftshare.core.data.db.HistoryEntity
import com.swiftshare.core.data.db.TransferHistoryDao
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val historyDao: TransferHistoryDao
) : ViewModel() {

    val history: StateFlow<List<HistoryEntity>> = historyDao.getAllHistory().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun clearAll() {
        viewModelScope.launch {
            historyDao.clearAll()
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            historyDao.deleteById(id)
        }
    }

    class Factory(
        private val historyDao: TransferHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(historyDao) as T
        }
    }
}
