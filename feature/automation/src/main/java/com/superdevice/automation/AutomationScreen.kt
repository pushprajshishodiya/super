package com.superdevice.automation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun AutomationRoute(
    onBack: () -> Unit,
    viewModel: AutomationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    AutomationScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun AutomationScreen(
    uiState: AutomationUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Automation",
        icon = Icons.Filled.AutoAwesome,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
