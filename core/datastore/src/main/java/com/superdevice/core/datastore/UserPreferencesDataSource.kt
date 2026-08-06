package com.superdevice.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Non-sensitive, per-device app settings (UI + automation toggles). Actual
 * secrets (key material, pairing tokens) live in core:security's
 * EncryptedSharedPreferences-backed store, never here.
 */
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect_enabled")
        val CLIPBOARD_AUTO_SYNC = booleanPreferencesKey("clipboard_auto_sync_enabled")
        val NOTIFICATION_MIRROR_APPS = stringSetPreferencesKey("notification_mirror_app_filter")
    }

    val dynamicColorEnabled: Flow<Boolean> =
        dataStore.data.map { it[Keys.DYNAMIC_COLOR] ?: true }

    val autoReconnectEnabled: Flow<Boolean> =
        dataStore.data.map { it[Keys.AUTO_RECONNECT] ?: true }

    val clipboardAutoSyncEnabled: Flow<Boolean> =
        dataStore.data.map { it[Keys.CLIPBOARD_AUTO_SYNC] ?: true }

    val notificationMirrorAppFilter: Flow<Set<String>> =
        dataStore.data.map { it[Keys.NOTIFICATION_MIRROR_APPS] ?: emptySet() }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAutoReconnectEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setClipboardAutoSyncEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CLIPBOARD_AUTO_SYNC] = enabled }
    }

    suspend fun setNotificationMirrorAppFilter(packageNames: Set<String>) {
        dataStore.edit { it[Keys.NOTIFICATION_MIRROR_APPS] = packageNames }
    }
}
