package com.swiftshare.ui

import com.swiftshare.core.data.db.HistoryEntity
import com.swiftshare.core.data.db.TransferHistoryDao
import com.swiftshare.core.data.db.TrustedDeviceDao
import com.swiftshare.core.model.TrustedDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class FakeTransferHistoryDao : TransferHistoryDao {
    private val historyMap = mutableMapOf<String, HistoryEntity>()
    private val _historyFlow = MutableStateFlow<List<HistoryEntity>>(emptyList())

    override fun getAllHistory(): Flow<List<HistoryEntity>> = _historyFlow.asStateFlow()

    override fun getRecentHistory(limit: Int): Flow<List<HistoryEntity>> =
        _historyFlow.map { list -> list.take(limit) }

    override fun getTotalBytesShared(): Flow<Long?> =
        _historyFlow.map { list -> list.sumOf { it.totalSizeBytes } }

    override fun getTotalTransferCount(): Flow<Int> =
        _historyFlow.map { list -> list.size }

    override suspend fun insert(history: HistoryEntity) {
        historyMap[history.id] = history
        _historyFlow.value = historyMap.values.toList()
    }

    override suspend fun deleteById(id: String) {
        historyMap.remove(id)
        _historyFlow.value = historyMap.values.toList()
    }

    override suspend fun clearAll() {
        historyMap.clear()
        _historyFlow.value = emptyList()
    }
}

class FakeTrustedDeviceDao : TrustedDeviceDao {
    private val devicesMap = mutableMapOf<String, TrustedDevice>()
    private val _devicesFlow = MutableStateFlow<List<TrustedDevice>>(emptyList())

    override fun getAllTrustedDevices(): Flow<List<TrustedDevice>> = _devicesFlow.asStateFlow()

    override suspend fun getDeviceById(id: String): TrustedDevice? = devicesMap[id]

    override suspend fun getDeviceByFingerprint(fingerprint: String): TrustedDevice? =
        devicesMap.values.firstOrNull { it.fingerprint == fingerprint }

    override suspend fun getCount(): Int = devicesMap.size

    override suspend fun insertOrUpdate(device: TrustedDevice) {
        devicesMap[device.id] = device
        _devicesFlow.value = devicesMap.values.toList()
    }

    override suspend fun update(device: TrustedDevice) {
        devicesMap[device.id] = device
        _devicesFlow.value = devicesMap.values.toList()
    }

    override suspend fun delete(device: TrustedDevice) {
        devicesMap.remove(device.id)
        _devicesFlow.value = devicesMap.values.toList()
    }

    override suspend fun deleteById(id: String) {
        devicesMap.remove(id)
        _devicesFlow.value = devicesMap.values.toList()
    }
}
