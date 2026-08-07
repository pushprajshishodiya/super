package com.superdevice.core.security.crypto

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A random UUID generated once per app install and persisted in
 * [SecurePreferences]. This is the `deviceId` every pairing/transport
 * message identifies this device by -- deliberately not tied to any
 * hardware identifier (IMEI, Android ID, MAC address), since those are
 * either unavailable to apps on modern Android or privacy-sensitive in
 * ways a random UUID isn't.
 */
@Singleton
class OwnDeviceIdProvider @Inject constructor(
    private val securePreferences: SecurePreferences,
) {
    fun getOrCreateDeviceId(): String {
        securePreferences.getString(KEY_DEVICE_ID)?.let { return it }
        val newId = UUID.randomUUID().toString()
        securePreferences.putString(KEY_DEVICE_ID, newId)
        return newId
    }

    private companion object {
        const val KEY_DEVICE_ID = "own_device_id"
    }
}
