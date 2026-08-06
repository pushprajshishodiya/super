package com.superdevice.pairing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun PairingRoute(
    onBack: () -> Unit,
    viewModel: PairingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    PairingScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun PairingScreen(
    uiState: PairingUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Device Pairing",
        icon = Icons.Filled.Link,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
