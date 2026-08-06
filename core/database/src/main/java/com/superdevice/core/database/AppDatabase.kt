package com.superdevice.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.superdevice.core.database.dao.TrustedDeviceDao
import com.superdevice.core.database.entity.TrustedDeviceEntity

/**
 * Single Room database shared by every feature module. As features are
 * built out (clipboard history, file-transfer log, SMS cache, etc.) their
 * entities/DAOs get added here behind a migration, rather than each
 * feature standing up its own database file.
 */
@Database(
    entities = [
        TrustedDeviceEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trustedDeviceDao(): TrustedDeviceDao
}
