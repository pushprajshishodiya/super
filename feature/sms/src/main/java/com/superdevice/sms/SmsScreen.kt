package com.superdevice.sms

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.core.designsystem.component.FeatureScaffold

@Composable
fun SmsRoute(
    onBack: () -> Unit,
    viewModel: SmsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    SmsScreen(uiState = uiState, onBack = onBack)
}

@Composable
private fun SmsScreen(
    uiState: SmsUiState,
    onBack: () -> Unit,
) {
    FeatureScaffold(
        title = "SMS Sync",
        icon = Icons.Filled.Sms,
        statusLine = uiState.statusLine,
        onBack = onBack,
    )
}
