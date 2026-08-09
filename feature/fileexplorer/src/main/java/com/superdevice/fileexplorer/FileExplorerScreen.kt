package com.superdevice.fileexplorer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.fileexplorer.data.RemoteFileEntry
import java.text.CharacterIterator
import java.text.StringCharacterIterator
import kotlin.math.abs

@Composable
fun FileExplorerRoute(
    onBack: () -> Unit,
    viewModel: FileExplorerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    FileExplorerScreen(uiState = uiState, onBack = onBack, viewModel = viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileExplorerScreen(
    uiState: FileExplorerUiState,
    onBack: () -> Unit,
    viewModel: FileExplorerViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissStatusMessage()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("File Explorer") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SharedFolderCard(
                sharedFolderName = uiState.sharedFolderName,
                onPickFolder = viewModel::onFolderPicked,
                onStopSharing = viewModel::stopSharing,
            )

            if (!uiState.isConnectedToPeer) {
                NotConnectedMessage()
            } else {
                BrowsingSection(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SharedFolderCard(
    sharedFolderName: String?,
    onPickFolder: (Uri) -> Unit,
    onStopSharing: () -> Unit,
) {
    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> uri?.let(onPickFolder) }

    Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("My Shared Folder", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.padding(top = 4.dp))
            if (sharedFolderName == null) {
                Text(
                    "Choose a folder to let paired devices browse it. Only that folder (not your whole storage) becomes visible to them.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Button(onClick = { pickerLauncher.launch(null) }) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Choose folder to share")
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Folder, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Sharing: $sharedFolderName",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.padding(top = 8.dp))
                OutlinedButton(onClick = onStopSharing) {
                    Icon(Icons.Filled.FolderOff, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Stop sharing")
                }
            }
        }
    }
}

@Composable
private fun NotConnectedMessage() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Not connected to a paired device", style = MaterialTheme.typography.titleMedium)
        Text(
            "Connect over Wi-Fi Direct with a paired device to browse its shared folder.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun BrowsingSection(uiState: FileExplorerUiState, viewModel: FileExplorerViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        BreadcrumbRow(
            segments = uiState.currentPathSegments,
            onRootClick = { viewModel.navigateToBreadcrumb(-1) },
            onSegmentClick = viewModel::navigateToBreadcrumb,
            onRefresh = viewModel::refresh,
        )

        if (uiState.isLoadingDirectory) {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.padding(top = 48.dp))
                CircularProgressIndicator()
            }
        } else if (uiState.entries.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.padding(top = 24.dp))
                Text(
                    if (uiState.currentPathSegments.isEmpty()) {
                        "This folder is empty, or the other device hasn't shared one yet."
                    } else {
                        "This folder is empty."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(uiState.entries, key = { it.path }) { entry ->
                    FileEntryRow(
                        entry = entry,
                        onOpen = { viewModel.openEntry(entry) },
                        onDelete = { viewModel.deleteEntry(entry) },
                        onRename = { newName -> viewModel.renameEntry(entry, newName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbRow(
    segments: List<String>,
    onRootClick: () -> Unit,
    onSegmentClick: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onRootClick) { Text("Root") }
        segments.forEachIndexed { index, segment ->
            Text("/", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { onSegmentClick(index) }) { Text(segment) }
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onRefresh) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun FileEntryRow(
    entry: RemoteFileEntry,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onRename: (String) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ListItem(
        modifier = Modifier.combinedClickable(onClick = onOpen, onLongClick = { showMenu = true }),
        headlineContent = { Text(entry.name) },
        supportingContent = {
            Text(if (entry.isDirectory) "Folder" else formatFileSize(entry.sizeBytes))
        },
        leadingContent = {
            Icon(if (entry.isDirectory) Icons.Filled.Folder else Icons.Filled.Description, contentDescription = null)
        },
        trailingContent = {
            Column {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = null) },
                        onClick = { showMenu = false; showRenameDialog = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                        onClick = { showMenu = false; showDeleteConfirm = true },
                    )
                }
            }
        },
    )

    if (showRenameDialog) {
        RenameDialog(
            currentName = entry.name,
            onConfirm = { newName -> showRenameDialog = false; onRename(newName) },
            onDismiss = { showRenameDialog = false },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${entry.name}?") },
            text = { Text("This deletes it from the other device. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun RenameDialog(currentName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename") },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) { Text("Rename") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun formatFileSize(bytes: Long): String {
    if (abs(bytes) < 1024) return "$bytes B"
    val iterator: CharacterIterator = StringCharacterIterator("KMGTPE")
    var value = bytes
    while (abs(value) >= 1024 * 1024) {
        value /= 1024
        iterator.next()
    }
    return String.format("%.1f %cB", value / 1024.0, iterator.current())
}
