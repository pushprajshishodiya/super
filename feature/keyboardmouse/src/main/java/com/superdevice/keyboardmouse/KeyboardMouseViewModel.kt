package com.superdevice.keyboardmouse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Keyboard & Mouse: Share a connected keyboard/mouse across paired devices.
 *
 * Scaffold only. Swap the hardcoded [UiState] for state coming from a
 * repository in core:network / core:database once this feature is built
 * out.
 */
data class KeyboardMouseUiState(
    val statusLine: String = "Scaffold only — feature not yet implemented",
)

@HiltViewModel
class KeyboardMouseViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(KeyboardMouseUiState())
    val uiState: StateFlow<KeyboardMouseUiState> = _uiState.asStateFlow()
}
