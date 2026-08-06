package com.superdevice.clipboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Clipboard Sync: Instant text/image/URL clipboard sync with history.
 *
 * Scaffold only. Swap the hardcoded [UiState] for state coming from a
 * repository in core:network / core:database once this feature is built
 * out.
 */
data class ClipboardUiState(
    val statusLine: String = "Scaffold only — feature not yet implemented",
)

@HiltViewModel
class ClipboardViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ClipboardUiState())
    val uiState: StateFlow<ClipboardUiState> = _uiState.asStateFlow()
}
