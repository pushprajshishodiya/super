package com.superdevice.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A device this phone has completed pairing with. `publicKeyFingerprint`
 * lets the pairing/security layer verify the peer on every reconnect
 * without re-running the full QR/Bluetooth handshake.
 */
@Entity(tableName = "trusted_devices")
data class TrustedDeviceEntity(
    @PrimaryKey
    @ColumnInfo(name = "device_id")
    val deviceId: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "public_key_fingerprint")
    val publicKeyFingerprint: String,
    @ColumnInfo(name = "paired_at_epoch_ms")
    val pairedAtEpochMs: Long,
    @ColumnInfo(name = "last_connected_epoch_ms")
    val lastConnectedEpochMs: Long?,
    @ColumnInfo(name = "auto_reconnect")
    val autoReconnect: Boolean = true,
)
