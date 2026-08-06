package com.superdevice.continuity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * App Continuity: Continue reading, editing, browsing, and playback across devices.
 *
 * Scaffold only. Swap the hardcoded [UiState] for state coming from a
 * repository in core:network / core:database once this feature is built
 * out.
 */
data class ContinuityUiState(
    val statusLine: String = "Scaffold only — feature not yet implemented",
)

@HiltViewModel
class ContinuityViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ContinuityUiState())
    val uiState: StateFlow<ContinuityUiState> = _uiState.asStateFlow()
}
