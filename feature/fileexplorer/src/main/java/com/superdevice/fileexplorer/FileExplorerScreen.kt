package com.superdevice.fileexplorer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun FileExplorerRoute(
    onBack: () -> Unit,
    viewModel: FileExplorerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    FileExplorerScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun FileExplorerScreen(
    uiState: FileExplorerUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "File Explorer",
        icon = Icons.Filled.Folder,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
