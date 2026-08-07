package com.superdevice.presence

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun PresenceRoute(
    onBack: () -> Unit,
    viewModel: PresenceViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    PresenceScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun PresenceScreen(
    uiState: PresenceUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Nearby Presence",
        icon = Icons.Filled.NearMe,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
