package com.superdevice.notifications

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun NotificationsRoute(
    onBack: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    NotificationsScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun NotificationsScreen(
    uiState: NotificationsUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "Notifications",
        icon = Icons.Filled.Notifications,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
