package com.superdevice.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Shared Audio: Route phone audio to a paired device over Bluetooth or Wi-Fi.
 *
 * Scaffold only. Swap the hardcoded [UiState] for state coming from a
 * repository in core:network / core:database once this feature is built
 * out.
 */
data class AudioUiState(
    val statusLine: String = "Scaffold only — feature not yet implemented",
)

@HiltViewModel
class AudioViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(AudioUiState())
    val uiState: StateFlow<AudioUiState> = _uiState.asStateFlow()
}
