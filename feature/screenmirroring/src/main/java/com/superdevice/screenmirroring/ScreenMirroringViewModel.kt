package com.superdevice.screenmirroring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Screen Mirroring: Low-latency MediaProjection-based screen streaming.
 *
 * Scaffold only. Swap the hardcoded [UiState] for state coming from a
 * repository in core:network / core:database once this feature is built
 * out.
 */
data class ScreenMirroringUiState(
    val statusLine: String = "Scaffold only — feature not yet implemented",
)

@HiltViewModel
class ScreenMirroringViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ScreenMirroringUiState())
    val uiState: StateFlow<ScreenMirroringUiState> = _uiState.asStateFlow()
}
