package com.superdevice.fileexplorer

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.superdevice.core.network.model.ConnectionState
import com.superdevice.fileexplorer.data.FileExplorerRepository
import com.superdevice.fileexplorer.data.RemoteFileEntry
import com.superdevice.fileexplorer.data.SafFileAccess
import com.superdevice.fileexplorer.data.SharedFolderPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FileExplorerUiState(
    /** Display name of the folder this device is sharing, or null if nothing is shared yet. */
    val sharedFolderName: String? = null,
    val isConnectedToPeer: Boolean = false,
    /** Path segments from the peer's shared root down to the current folder, e.g. ["Photos", "2024"]. Empty = at the root. */
    val currentPathSegments: List<String> = emptyList(),
    val entries: List<RemoteFileEntry> = emptyList(),
    val isLoadingDirectory: Boolean = false,
    val statusMessage: String? = null,
) {
    val currentPath: String get() = currentPathSegments.joinToString("/")
}

@HiltViewModel
class FileExplorerViewModel @Inject constructor(
    private val repository: FileExplorerRepository,
    private val sharedFolderPreferences: SharedFolderPreferences,
    private val safFileAccess: SafFileAccess,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FileExplorerUiState())
    val uiState: StateFlow<FileExplorerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sharedFolderPreferences.sharedTreeUri.collect { uri ->
                _uiState.update { it.copy(sharedFolderName = uri?.let(safFileAccess::displayNameForTree)) }
            }
        }
        viewModelScope.launch {
            repository.observeConnectionState().collect { state ->
                val connected = state is ConnectionState.Connected
                _uiState.update { it.copy(isConnectedToPeer = connected) }
                // A fresh connection means a fresh browsing session -- the previously
                // connected peer (if any) is who the old listing belonged to.
                if (connected && _uiState.value.entries.isEmpty() && _uiState.value.currentPathSegments.isEmpty()) {
                    loadDirectory(emptyList())
                }
            }
        }
    }

    fun onFolderPicked(uri: Uri) {
        sharedFolderPreferences.setSharedTree(uri)
        _uiState.update { it.copy(statusMessage = "Now sharing this folder with paired devices") }
    }

    fun stopSharing() {
        sharedFolderPreferences.clearSharedTree()
        _uiState.update { it.copy(statusMessage = "Stopped sharing") }
    }

    fun refresh() = loadDirectory(_uiState.value.currentPathSegments)

    fun openEntry(entry: RemoteFileEntry) {
        if (entry.isDirectory) {
            loadDirectory(_uiState.value.currentPathSegments + entry.name)
        } else {
            downloadFile(entry)
        }
    }

    fun navigateUp() {
        val segments = _uiState.value.currentPathSegments
        if (segments.isEmpty()) return
        loadDirectory(segments.dropLast(1))
    }

    fun navigateToBreadcrumb(index: Int) {
        // index -1 means root.
        val segments = _uiState.value.currentPathSegments
        loadDirectory(if (index < 0) emptyList() else segments.take(index + 1))
    }

    private fun loadDirectory(segments: List<String>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDirectory = true) }
            repository.listDirectory(segments.joinToString("/"))
                .onSuccess { entries ->
                    _uiState.update { it.copy(currentPathSegments = segments, entries = entries, isLoadingDirectory = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoadingDirectory = false, statusMessage = error.message ?: "Couldn't load that folder") }
                }
        }
    }

    fun downloadFile(entry: RemoteFileEntry) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Downloading ${entry.name}...") }
            repository.downloadFile(entry.path)
                .onSuccess { file -> _uiState.update { it.copy(statusMessage = "Saved ${file.name} to this device") } }
                .onFailure { error -> _uiState.update { it.copy(statusMessage = "Download failed: ${error.message}") } }
        }
    }

    fun deleteEntry(entry: RemoteFileEntry) {
        viewModelScope.launch {
            repository.deleteRemote(entry.path)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Deleted ${entry.name}") }
                    refresh()
                }
                .onFailure { error -> _uiState.update { it.copy(statusMessage = "Couldn't delete: ${error.message}") } }
        }
    }

    fun renameEntry(entry: RemoteFileEntry, newName: String) {
        if (newName.isBlank() || newName == entry.name) return
        viewModelScope.launch {
            repository.renameRemote(entry.path, newName)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Renamed to $newName") }
                    refresh()
                }
                .onFailure { error -> _uiState.update { it.copy(statusMessage = "Couldn't rename: ${error.message}") } }
        }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
