package com.superdevice.pairing

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.superdevice.pairing.qr.CameraQrScanner
import com.superdevice.pairing.qr.QrCode

@Composable
fun PairingRoute(
    onBack: () -> Unit,
    viewModel: PairingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    PairingScreen(uiState = uiState, onBack = onBack, viewModel = viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PairingScreen(
    uiState: PairingUiState,
    onBack: () -> Unit,
    viewModel: PairingViewModel,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Device Pairing") }) },
    ) { padding: PaddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (uiState) {
                is PairingUiState.RoleSelection -> RoleSelectionContent(
                    onShowQr = viewModel::selectShowQr,
                    onScanQr = viewModel::selectScanQr,
                )

                is PairingUiState.ShowingInitiatorQr -> ShowQrContent(
                    payload = uiState.qrBitmapPayload,
                    instructions = "Show this code to the other device. Once they've scanned it, tap Continue and scan the code they show back.",
                    onContinue = viewModel::startScanningResponderQr,
                )

                is PairingUiState.ScanningAsInitiatorStepTwo, is PairingUiState.ScanningAsResponder ->
                    ScanQrContent(onQrCodeDetected = viewModel::onQrCodeScanned)

                is PairingUiState.ShowingResponderQrWithSas -> ShowResponderQrWithSasContent(
                    payload = uiState.qrBitmapPayload,
                    sasCode = uiState.result.sasCode,
                    peerDisplayName = uiState.result.peerDisplayName,
                    onCodesMatch = { viewModel.confirmSasAsResponder(uiState.result, uiState.qrBitmapPayload) },
                    onCodesDontMatch = viewModel::rejectSasMismatch,
                )

                is PairingUiState.AwaitingSasConfirmation -> SasConfirmationContent(
                    sasCode = uiState.result.sasCode,
                    peerDisplayName = uiState.result.peerDisplayName,
                    onCodesMatch = { viewModel.confirmSasAsInitiator(uiState.result) },
                    onCodesDontMatch = viewModel::rejectSasMismatch,
                )

                is PairingUiState.ResponderConfirmedKeepQrVisible -> ResponderConfirmedKeepQrVisibleContent(
                    payload = uiState.qrBitmapPayload,
                    peerDisplayName = uiState.peerDisplayName,
                    onDone = { viewModel.finishAsResponder(uiState.peerDisplayName) },
                )

                is PairingUiState.Paired -> PairedContent(
                    peerDisplayName = uiState.peerDisplayName,
                    onDone = onBack,
                )

                is PairingUiState.Error -> ErrorContent(
                    message = uiState.message,
                    onRetry = viewModel::reset,
                )
            }
        }
    }
}

@Composable
private fun RoleSelectionContent(onShowQr: () -> Unit, onScanQr: () -> Unit) {
    Spacer(Modifier.height(32.dp))
    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.height(48.dp))
    Text("Pair a Device", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
    Text(
        "Both phones need the app open to this screen. One shows a QR code, the other scans it.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
    )
    Button(onClick = onShowQr, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.QrCode, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Show my code")
    }
    Spacer(Modifier.height(12.dp))
    OutlinedButton(onClick = onScanQr, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Scan their code")
    }
}

@Composable
private fun ShowQrContent(payload: ByteArray, instructions: String, onContinue: () -> Unit) {
    val bitmap = remember(payload) { QrCode.encodeToBitmap(payload) }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Pairing QR code",
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(vertical = 16.dp),
    )
    Text(instructions, style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(24.dp))
    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
        Text("Continue — scan their code")
    }
}

@Composable
private fun ShowResponderQrWithSasContent(
    payload: ByteArray,
    sasCode: String,
    peerDisplayName: String,
    onCodesMatch: () -> Unit,
    onCodesDontMatch: () -> Unit,
) {
    val bitmap = remember(payload) { QrCode.encodeToBitmap(payload) }
    Text("Show this code to $peerDisplayName", style = MaterialTheme.typography.titleMedium)
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Pairing response QR code",
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(vertical = 16.dp),
    )
    SasCodeCard(sasCode)
    Spacer(Modifier.height(16.dp))
    Text(
        "Once their screen shows the same code above, confirm below. This code will stay visible afterward so they can finish scanning it.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Spacer(Modifier.height(16.dp))
    SasConfirmationButtons(onCodesMatch, onCodesDontMatch)
}

@Composable
private fun SasConfirmationContent(
    sasCode: String,
    peerDisplayName: String,
    onCodesMatch: () -> Unit,
    onCodesDontMatch: () -> Unit,
) {
    Text("Confirm with $peerDisplayName", style = MaterialTheme.typography.titleMedium)
    Text(
        "Check that both screens show this exact code before continuing.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
    )
    SasCodeCard(sasCode)
    Spacer(Modifier.height(24.dp))
    SasConfirmationButtons(onCodesMatch, onCodesDontMatch)
}

@Composable
private fun SasCodeCard(sasCode: String) {
    Text(
        sasCode,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize * 1.5),
    )
}

@Composable
private fun SasConfirmationButtons(onCodesMatch: () -> Unit, onCodesDontMatch: () -> Unit) {
    var showMismatchDialog by remember { mutableStateOf(false) }

    Button(onClick = onCodesMatch, modifier = Modifier.fillMaxWidth()) {
        Text("Codes match — pair devices")
    }
    Spacer(Modifier.height(8.dp))
    TextButton(onClick = { showMismatchDialog = true }, modifier = Modifier.fillMaxWidth()) {
        Text("Codes don't match")
    }

    if (showMismatchDialog) {
        AlertDialog(
            onDismissRequest = { showMismatchDialog = false },
            title = { Text("Cancel pairing?") },
            text = { Text("If the codes genuinely don't match, don't pair — this can indicate another device interfered with the connection.") },
            confirmButton = {
                TextButton(onClick = { showMismatchDialog = false; onCodesDontMatch() }) {
                    Text("Cancel pairing")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMismatchDialog = false }) { Text("Go back") }
            },
        )
    }
}

@Composable
private fun ScanQrContent(onQrCodeDetected: (String) -> Unit) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCameraPermission = granted }

    if (hasCameraPermission) {
        CameraQrScanner(
            onQrCodeDetected = onQrCodeDetected,
            modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f),
        )
        Text(
            "Point the camera at the other device's code",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
    } else {
        Text(
            "Camera access is needed to scan a pairing code.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
            Text("Grant camera access")
        }
    }
}

@Composable
private fun ResponderConfirmedKeepQrVisibleContent(payload: ByteArray, peerDisplayName: String, onDone: () -> Unit) {
    val bitmap = remember(payload) { QrCode.encodeToBitmap(payload) }
    Text("Saved on this device", style = MaterialTheme.typography.titleLarge)
    Text(
        "Keep this code visible until $peerDisplayName finishes scanning it on their screen. " +
            "Only tap Done once they've confirmed pairing on their device too.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
    )
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Pairing response QR code",
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(bottom = 24.dp),
    )
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
        Text("Done — they've scanned it")
    }
}

@Composable
private fun PairedContent(peerDisplayName: String, onDone: () -> Unit) {
    Spacer(Modifier.height(48.dp))
    Text("Paired with $peerDisplayName", style = MaterialTheme.typography.titleLarge)
    Text(
        "You can now use this device from the Dashboard.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
    )
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
        Text("Done")
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Spacer(Modifier.height(48.dp))
    Text("Pairing failed", style = MaterialTheme.typography.titleLarge)
    Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp, bottom = 32.dp))
    Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
        Text("Try again")
    }
}
