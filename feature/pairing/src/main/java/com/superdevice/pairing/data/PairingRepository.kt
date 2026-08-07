package com.superdevice.pairing.data

import android.os.Build
import com.superdevice.core.database.dao.TrustedDeviceDao
import com.superdevice.core.database.entity.TrustedDeviceEntity
import com.superdevice.core.security.crypto.OwnDeviceIdProvider
import com.superdevice.core.security.crypto.fingerprint
import com.superdevice.core.security.pairing.IdentitySigner
import com.superdevice.core.security.pairing.PairingHandshakeResult
import com.superdevice.core.security.pairing.PairingMessage
import com.superdevice.core.security.pairing.PairingMessageCodec
import com.superdevice.core.security.pairing.PairingRole
import com.superdevice.core.security.pairing.PairingSession
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Orchestrates one pairing attempt: wraps [PairingSession] (the pure
 * crypto state machine, see `core:security`) with the QR-code
 * serialization and Room persistence a UI actually needs.
 *
 * DESIGN NOTE on the Confirm step: [PairingSession] supports a full
 * signed Confirm/verifyConfirm exchange (see its KDoc), which is what
 * the real transport (`core:network`'s `WifiDirectTransport`, now
 * implemented -- see `core/network/README.md` -- but not yet wired into
 * this flow) should run automatically once devices are actually
 * connected -- proving each side still holds its identity private key
 * for *this* session, not just at Init/Response time.
 *
 * This QR-only flow intentionally does NOT ask the user to scan a third
 * QR code for that signature exchange. By the time both screens show a
 * matching SAS (see [confirmAndPersist]), a human has already verified
 * out-of-band that no MITM substituted either side's ephemeral key --
 * that's the property the Confirm signature exists to protect once a
 * live channel replaces manual QR scanning. Persisting on SAS match
 * alone is a deliberate, documented scope reduction for the
 * interactive-QR case, not an oversight.
 */
@Singleton
class PairingRepository @Inject constructor(
    private val identitySigner: IdentitySigner,
    private val ownDeviceIdProvider: OwnDeviceIdProvider,
    private val trustedDeviceDao: TrustedDeviceDao,
) {
    private var activeSession: PairingSession? = null

    private fun ownDisplayName(): String = Build.MODEL ?: "This device"

    /** Step 1 (device showing the first QR): returns the bytes to render as a QR bitmap. */
    fun beginAsInitiator(): ByteArray {
        val session = PairingSession(
            signer = identitySigner,
            role = PairingRole.INITIATOR,
            ownDeviceId = ownDeviceIdProvider.getOrCreateDeviceId(),
            ownDisplayName = ownDisplayName(),
        )
        activeSession = session
        return PairingMessageCodec.encode(session.buildInitMessage())
    }

    /**
     * Step 2 (device scanning the first QR): decodes it, runs the ECDH
     * agreement, and returns the bytes for the second QR this device
     * must show back, plus the handshake result (including the SAS to
     * display for user confirmation).
     */
    fun beginAsResponder(scannedInitiatorQrBytes: ByteArray): Pair<ByteArray, PairingHandshakeResult> {
        val initMessage = PairingMessageCodec.decode(scannedInitiatorQrBytes) as? PairingMessage.Init
            ?: throw PairingException("Scanned code is not a valid Super Device pairing QR")

        val session = PairingSession(
            signer = identitySigner,
            role = PairingRole.RESPONDER,
            ownDeviceId = ownDeviceIdProvider.getOrCreateDeviceId(),
            ownDisplayName = ownDisplayName(),
        )
        activeSession = session

        val (response, result) = session.processInitAndBuildResponse(initMessage)
        return PairingMessageCodec.encode(response) to result
    }

    /**
     * Step 3 (original initiator, scanning the second QR shown back by
     * the responder): completes the initiator's side of the ECDH
     * agreement and returns the same handshake result (same session key
     * and SAS the responder computed in step 2).
     */
    fun completeAsInitiator(scannedResponderQrBytes: ByteArray): PairingHandshakeResult {
        val session = activeSession as? PairingSession
            ?: throw PairingException("No pairing session in progress")
        val responseMessage = PairingMessageCodec.decode(scannedResponderQrBytes) as? PairingMessage.Response
            ?: throw PairingException("Scanned code is not a valid Super Device pairing response")
        return session.processResponse(responseMessage)
    }

    /** Called once the user has visually confirmed the SAS matches on both screens. Persists the peer as trusted. */
    suspend fun confirmAndPersist(result: PairingHandshakeResult) {
        trustedDeviceDao.upsert(
            TrustedDeviceEntity(
                deviceId = result.peerDeviceId,
                displayName = result.peerDisplayName,
                publicKeyFingerprint = result.peerIdentityPublicKey.fingerprint(),
                pairedAtEpochMs = System.currentTimeMillis(),
                lastConnectedEpochMs = System.currentTimeMillis(),
                autoReconnect = true,
            ),
        )
        activeSession = null
    }

    fun cancel() {
        activeSession = null
    }
}

class PairingException(message: String) : Exception(message)
