package com.superdevice.calling

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Cross-Device Calling: Call notifications, accept/reject, contact + call-history sync.
 *
 * Scaffold only. Swap the hardcoded [UiState] for state coming from a
 * repository in core:network / core:database once this feature is built
 * out.
 */
data class CallingUiState(
    val statusLine: String = "Scaffold only — feature not yet implemented",
)

@HiltViewModel
class CallingViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(CallingUiState())
    val uiState: StateFlow<CallingUiState> = _uiState.asStateFlow()
}
