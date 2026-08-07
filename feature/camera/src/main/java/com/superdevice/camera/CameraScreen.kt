package com.superdevice.camera

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun CameraRoute(
    onBack: () -> Unit,
    viewModel: CameraViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    CameraScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun CameraScreen(
    uiState: CameraUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Shared Camera",
        icon = Icons.Filled.CameraAlt,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
