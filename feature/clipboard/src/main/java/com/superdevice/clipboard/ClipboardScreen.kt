package com.superdevice.clipboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun ClipboardRoute(
    onBack: () -> Unit,
    viewModel: ClipboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    ClipboardScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun ClipboardScreen(
    uiState: ClipboardUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Clipboard Sync",
        icon = Icons.Filled.ContentPaste,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
