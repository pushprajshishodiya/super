package com.superdevice.filetransfer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun FileTransferRoute(
    onBack: () -> Unit,
    viewModel: FileTransferViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    FileTransferScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun FileTransferScreen(
    uiState: FileTransferUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "File Transfer",
        icon = Icons.Filled.SwapHoriz,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
