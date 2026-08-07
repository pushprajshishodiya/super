package com.superdevice.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.superdevice.core.security.pairing.PairingHandshakeResult
import com.superdevice.pairing.data.PairingException
import com.superdevice.pairing.data.PairingRepository
import com.superdevice.pairing.qr.QrCode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Drives the two-QR-code pairing flow described in
 * `PairingRepository`'s KDoc:
 *
 *   INITIATOR: show QR1 -> scan QR2 -> compare SAS -> confirm
 *   RESPONDER: scan QR1 -> show QR2 (with SAS already known) -> compare SAS -> confirm
 *
 * All the actual cryptography lives in `core:security`'s `PairingSession`
 * (unit tested independently); this ViewModel is just the state machine
 * for which screen to show and when.
 */
sealed interface PairingUiState {
    data object RoleSelection : PairingUiState
    data class ShowingInitiatorQr(val qrBitmapPayload: ByteArray) : PairingUiState
    data object ScanningAsInitiatorStepTwo : PairingUiState
    data object ScanningAsResponder : PairingUiState
    data class ShowingResponderQrWithSas(val qrBitmapPayload: ByteArray, val result: PairingHandshakeResult) : PairingUiState
    data class AwaitingSasConfirmation(val result: PairingHandshakeResult) : PairingUiState
    data class Paired(val peerDisplayName: String) : PairingUiState
    data class Error(val message: String) : PairingUiState
}

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val repository: PairingRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<PairingUiState>(PairingUiState.RoleSelection)
    val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

    fun selectShowQr() {
        runCatching { repository.beginAsInitiator() }
            .onSuccess { payload -> _uiState.value = PairingUiState.ShowingInitiatorQr(payload) }
            .onFailure { reportError(it) }
    }

    /** Initiator taps this once they believe the responder has scanned QR1, to scan QR2 back. */
    fun startScanningResponderQr() {
        _uiState.value = PairingUiState.ScanningAsInitiatorStepTwo
    }

    fun selectScanQr() {
        _uiState.value = PairingUiState.ScanningAsResponder
    }

    /** Called from the camera analyzer callback with the decoded QR text, regardless of which step we're on. */
    fun onQrCodeScanned(rawText: String) {
        val state = _uiState.value
        val payload = runCatching { QrCode.decodeFromText(rawText) }
            .getOrElse {
                reportError(PairingException("Scanned code isn't a valid Super Device pairing QR"))
                return
            }

        when (state) {
            is PairingUiState.ScanningAsInitiatorStepTwo -> {
                runCatching { repository.completeAsInitiator(payload) }
                    .onSuccess { result -> _uiState.value = PairingUiState.AwaitingSasConfirmation(result) }
                    .onFailure { reportError(it) }
            }
            is PairingUiState.ScanningAsResponder -> {
                runCatching { repository.beginAsResponder(payload) }
                    .onSuccess { (responseQrPayload, result) ->
                        _uiState.value = PairingUiState.ShowingResponderQrWithSas(responseQrPayload, result)
                    }
                    .onFailure { reportError(it) }
            }
            else -> Unit // Ignore stray scans outside an active scanning step.
        }
    }

    /** Responder taps this after showing their SAS/QR2, once they've visually compared it and it matches. */
    fun confirmSasFromResponderScreen(result: PairingHandshakeResult) = confirmSas(result)

    fun confirmSas(result: PairingHandshakeResult) {
        viewModelScope.launch {
            repository.confirmAndPersist(result)
            _uiState.value = PairingUiState.Paired(result.peerDisplayName)
        }
    }

    fun rejectSasMismatch() {
        repository.cancel()
        _uiState.value = PairingUiState.Error(
            "Pairing cancelled: the codes on the two screens did not match. " +
                "This can happen if a third device tried to intercept the pairing " +
                "-- try again somewhere with fewer nearby devices.",
        )
    }

    fun reset() {
        repository.cancel()
        _uiState.value = PairingUiState.RoleSelection
    }

    private fun reportError(throwable: Throwable) {
        repository.cancel()
        _uiState.value = PairingUiState.Error(throwable.message ?: "Pairing failed")
    }
}
