package com.superdevice.gallery

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun GalleryRoute(
    onBack: () -> Unit,
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    GalleryScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun GalleryScreen(
    uiState: GalleryUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Shared Gallery",
        icon = Icons.Filled.PhotoLibrary,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
