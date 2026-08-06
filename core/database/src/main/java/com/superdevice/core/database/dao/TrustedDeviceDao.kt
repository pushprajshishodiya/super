package com.superdevice.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.superdevice.core.database.entity.TrustedDeviceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrustedDeviceDao {

    @Query("SELECT * FROM trusted_devices ORDER BY last_connected_epoch_ms DESC")
    fun observeAll(): Flow<List<TrustedDeviceEntity>>

    @Query("SELECT * FROM trusted_devices WHERE device_id = :deviceId LIMIT 1")
    suspend fun getById(deviceId: String): TrustedDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: TrustedDeviceEntity)

    @Update
    suspend fun update(device: TrustedDeviceEntity)

    @Delete
    suspend fun delete(device: TrustedDeviceEntity)

    @Query("DELETE FROM trusted_devices WHERE device_id = :deviceId")
    suspend fun deleteById(deviceId: String)
}
