package com.superdevice.calling

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun CallingRoute(
    onBack: () -> Unit,
    viewModel: CallingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    CallingScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun CallingScreen(
    uiState: CallingUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Cross-Device Calling",
        icon = Icons.Filled.Call,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
