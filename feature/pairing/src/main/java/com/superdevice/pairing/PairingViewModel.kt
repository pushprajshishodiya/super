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
    /**
     * Responder has confirmed and their side is already persisted, but the
     * initiator may not have scanned this QR yet. Keeps the QR bitmap on
     * screen and requires an explicit tap to leave -- fixes a real bug
     * where the responder confirming immediately navigated away, making
     * their QR vanish before the initiator got a chance to scan it, so
     * only the responder's side ever ended up paired.
     */
    data class ResponderConfirmedKeepQrVisible(val qrBitmapPayload: ByteArray, val peerDisplayName: String) : PairingUiState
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

    /**
     * Responder taps this after comparing the SAS. Persists immediately, but
     * deliberately does NOT navigate away -- see [PairingUiState.ResponderConfirmedKeepQrVisible]'s
     * KDoc. The responder must tap "Done" themselves once the initiator has
     * had a chance to scan this QR.
     */
    fun confirmSasAsResponder(result: PairingHandshakeResult, qrBitmapPayload: ByteArray) {
        viewModelScope.launch {
            repository.confirmAndPersist(result)
            _uiState.value = PairingUiState.ResponderConfirmedKeepQrVisible(qrBitmapPayload, result.peerDisplayName)
        }
    }

    /** Initiator taps this after comparing the SAS. No QR is on screen at this point, so it's safe to navigate straight to Paired. */
    fun confirmSasAsInitiator(result: PairingHandshakeResult) {
        viewModelScope.launch {
            repository.confirmAndPersist(result)
            _uiState.value = PairingUiState.Paired(result.peerDisplayName)
        }
    }

    /** Responder taps this once they're confident the initiator has scanned the QR (or is giving up waiting). */
    fun finishAsResponder(peerDisplayName: String) {
        _uiState.value = PairingUiState.Paired(peerDisplayName)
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
