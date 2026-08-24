package com.swiftshare.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.swiftshare.core.model.DeviceType
import com.swiftshare.core.model.TransferDirection
import com.swiftshare.core.model.TransferState
import com.swiftshare.core.model.TrustedDevice

class Converters {
    @TypeConverter
    fun fromDeviceType(value: DeviceType): String = value.name

    @TypeConverter
    fun toDeviceType(value: String): DeviceType = runCatching { DeviceType.valueOf(value) }.getOrDefault(DeviceType.UNKNOWN)

    @TypeConverter
    fun fromDirection(value: TransferDirection): String = value.name

    @TypeConverter
    fun toDirection(value: String): TransferDirection = runCatching { TransferDirection.valueOf(value) }.getOrDefault(TransferDirection.SENDING)

    @TypeConverter
    fun fromTransferState(value: TransferState): String = value.name

    @TypeConverter
    fun toTransferState(value: String): TransferState = runCatching { TransferState.valueOf(value) }.getOrDefault(TransferState.COMPLETED)
}

@Database(
    entities = [
        TrustedDevice::class,
        HistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SwiftShareDatabase : RoomDatabase() {
    abstract fun trustedDeviceDao(): TrustedDeviceDao
    abstract fun transferHistoryDao(): TransferHistoryDao
}
