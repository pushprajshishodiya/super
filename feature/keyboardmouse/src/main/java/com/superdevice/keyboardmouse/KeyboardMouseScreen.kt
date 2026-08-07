package com.superdevice.keyboardmouse

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun KeyboardMouseRoute(
    onBack: () -> Unit,
    viewModel: KeyboardMouseViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    KeyboardMouseScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun KeyboardMouseScreen(
    uiState: KeyboardMouseUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Keyboard & Mouse",
        icon = Icons.Filled.Keyboard,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
