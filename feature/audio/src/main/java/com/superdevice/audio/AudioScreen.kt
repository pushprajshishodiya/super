package com.superdevice.audio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun AudioRoute(
    onBack: () -> Unit,
    viewModel: AudioViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    AudioScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun AudioScreen(
    uiState: AudioUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Shared Audio",
        icon = Icons.Filled.VolumeUp,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
