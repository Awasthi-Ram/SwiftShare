package com.swiftshare.core.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.swiftshare.core.model.TrustedDevice
import kotlinx.coroutines.flow.Flow

@Dao
interface TrustedDeviceDao {

    @Query("SELECT * FROM trusted_devices ORDER BY slotNumber ASC")
    fun getAllTrustedDevices(): Flow<List<TrustedDevice>>

    @Query("SELECT * FROM trusted_devices WHERE id = :id LIMIT 1")
    suspend fun getDeviceById(id: String): TrustedDevice?

    @Query("SELECT * FROM trusted_devices WHERE fingerprint = :fingerprint LIMIT 1")
    suspend fun getDeviceByFingerprint(fingerprint: String): TrustedDevice?

    @Query("SELECT COUNT(*) FROM trusted_devices")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(device: TrustedDevice)

    @Update
    suspend fun update(device: TrustedDevice)

    @Delete
    suspend fun delete(device: TrustedDevice)

    @Query("DELETE FROM trusted_devices WHERE id = :id")
    suspend fun deleteById(id: String)
}
