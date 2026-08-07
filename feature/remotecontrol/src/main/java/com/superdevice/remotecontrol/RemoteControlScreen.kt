package com.superdevice.remotecontrol

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun RemoteControlRoute(
    onBack: () -> Unit,
    viewModel: RemoteControlViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    RemoteControlScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun RemoteControlScreen(
    uiState: RemoteControlUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Remote Control",
        icon = Icons.Filled.SettingsRemote,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
