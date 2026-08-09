package com.superdevice.fileexplorer.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists which SAF tree (if any) this device is currently sharing.
 * Plain SharedPreferences rather than DataStore -- a single non-sensitive
 * URI string doesn't need more than that, and keeps this feature module
 * from taking on a core:datastore dependency for one value.
 */
@Singleton
class SharedFolderPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _sharedTreeUri = MutableStateFlow(loadPersistedUri())
    val sharedTreeUri: StateFlow<Uri?> = _sharedTreeUri.asStateFlow()

    /**
     * Call after the user picks a folder via
     * `ActivityResultContracts.OpenDocumentTree`. Takes a *persistable*
     * permission grant (survives reboots) and releases any previous
     * grant -- only one folder can be shared at a time (see
     * `SafFileAccess`'s KDoc).
     */
    fun setSharedTree(uri: Uri) {
        _sharedTreeUri.value?.let { previous ->
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    previous,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }

        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        prefs.edit().putString(KEY_TREE_URI, uri.toString()).apply()
        _sharedTreeUri.value = uri
    }

    fun clearSharedTree() {
        _sharedTreeUri.value?.let { uri ->
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        prefs.edit().remove(KEY_TREE_URI).apply()
        _sharedTreeUri.value = null
    }

    private fun loadPersistedUri(): Uri? =
        prefs.getString(KEY_TREE_URI, null)?.let { Uri.parse(it) }

    private companion object {
        const val PREFS_NAME = "fileexplorer_shared_folder"
        const val KEY_TREE_URI = "tree_uri"
    }
}
