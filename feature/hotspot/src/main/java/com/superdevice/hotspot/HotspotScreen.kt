package com.superdevice.hotspot

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun HotspotRoute(
    onBack: () -> Unit,
    viewModel: HotspotViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    HotspotScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun HotspotScreen(
    uiState: HotspotUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Shared Hotspot",
        icon = Icons.Filled.Wifi,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
