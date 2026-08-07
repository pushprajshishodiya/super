package com.superdevice.screenmirroring

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun ScreenMirroringRoute(
    onBack: () -> Unit,
    viewModel: ScreenMirroringViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    ScreenMirroringScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun ScreenMirroringScreen(
    uiState: ScreenMirroringUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Screen Mirroring",
        icon = Icons.Filled.ScreenShare,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
