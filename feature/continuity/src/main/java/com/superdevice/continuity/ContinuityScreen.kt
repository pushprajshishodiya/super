package com.superdevice.continuity

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun ContinuityRoute(
    onBack: () -> Unit,
    viewModel: ContinuityViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    ContinuityScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun ContinuityScreen(
    uiState: ContinuityUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "App Continuity",
        icon = Icons.Filled.SyncAlt,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
