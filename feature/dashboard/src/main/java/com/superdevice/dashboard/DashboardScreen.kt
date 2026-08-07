package com.superdevice.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    DashboardScreen(uiState = uiState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardScreen(uiState: DashboardUiState) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Dashboard") }) },
    ) { padding: PaddingValues ->
        if (uiState.devices.isEmpty()) {
            EmptyDashboard(uiState.statusLine, Modifier.padding(padding))
        } else {
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                items(uiState.devices) { device ->
                    Card(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        ListItem(
                            headlineContent = { Text(device.displayName) },
                            supportingContent = {
                                Text(
                                    if (device.lastConnectedEpochMs != null) {
                                        "Last connected: ${device.lastConnectedEpochMs}"
                                    } else {
                                        "Never connected"
                                    },
                                )
                            },
                            leadingContent = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDashboard(statusLine: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Devices, contentDescription = null)
        Text("No paired devices yet", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
        Text(statusLine, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        Text(
            "Pair a device from the Device Pairing screen to see it here.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
