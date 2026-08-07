package com.superdevice.core.security.pairing

import com.superdevice.core.security.crypto.EphemeralKeyExchange
import com.superdevice.core.security.crypto.Hkdf
import com.superdevice.core.security.crypto.ShortAuthenticationString
import java.security.KeyPair
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom

enum class PairingRole { INITIATOR, RESPONDER }

/** Everything the app needs once the handshake is cryptographically complete, before persisting to [com.superdevice.core.database.entity.TrustedDeviceEntity]. */
data class PairingHandshakeResult(
    val sessionKey: ByteArray,
    val sasCode: String,
    val peerDeviceId: String,
    val peerDisplayName: String,
    val peerIdentityPublicKey: PublicKey,
)

/**
 * Runs one side of the pairing handshake described in
 * `core/security/README.md`: ECDH key agreement, authenticated by a
 * short authentication string (SAS) the user visually compares on both
 * screens, followed by a signature binding each side's long-term
 * identity key to the session -- the same trust-on-first-use pattern SSH
 * host keys and Signal safety numbers use.
 *
 * One instance handles ONE handshake attempt. Discard it after
 * success/failure/abort; don't reuse.
 *
 * This class knows nothing about how bytes actually move between
 * devices -- the QR code, camera scan, and
 * [com.superdevice.core.network.transport.PeerTransport] send/receive
 * calls all live in `feature:pairing`. That separation is what makes the
 * protocol itself unit-testable without a camera, a second device, or a
 * working transport.
 */
class PairingSession(
    private val signer: IdentitySigner,
    private val role: PairingRole,
    private val ownDeviceId: String,
    private val ownDisplayName: String,
    private val random: SecureRandom = SecureRandom(),
) {
    private val ephemeralKeyPair: KeyPair = EphemeralKeyExchange.generateKeyPair()
    private val ownNonce: ByteArray = ByteArray(NONCE_LENGTH_BYTES).also { random.nextBytes(it) }

    /** INITIATOR, step 1: build the message to embed in the QR code shown on screen. */
    fun buildInitMessage(): PairingMessage.Init {
        check(role == PairingRole.INITIATOR) { "Only the initiator builds an Init message" }
        return PairingMessage.Init(
            deviceId = ownDeviceId,
            displayName = ownDisplayName,
            ephemeralPublicKey = EphemeralKeyExchange.encodePublicKey(ephemeralKeyPair.public),
            identityPublicKey = signer.publicKey().encoded,
            nonce = ownNonce,
        )
    }

    /** RESPONDER, step 2: given the scanned Init message, derive the shared session key/SAS and build the Response to send back over the transport. */
    fun processInitAndBuildResponse(init: PairingMessage.Init): Pair<PairingMessage.Response, PairingHandshakeResult> {
        check(role == PairingRole.RESPONDER) { "Only the responder processes an Init message" }

        val peerEphemeralPublicKey = EphemeralKeyExchange.decodePublicKey(init.ephemeralPublicKey)
        val sharedSecret = EphemeralKeyExchange.agree(ephemeralKeyPair, peerEphemeralPublicKey)
        val sessionKey = deriveSessionKey(sharedSecret, initiatorNonce = init.nonce, responderNonce = ownNonce)
        val sas = ShortAuthenticationString.compute(
            initiatorPublicKeyBytes = init.ephemeralPublicKey,
            responderPublicKeyBytes = EphemeralKeyExchange.encodePublicKey(ephemeralKeyPair.public),
            sessionKey = sessionKey,
        )

        val response = PairingMessage.Response(
            deviceId = ownDeviceId,
            displayName = ownDisplayName,
            ephemeralPublicKey = EphemeralKeyExchange.encodePublicKey(ephemeralKeyPair.public),
            identityPublicKey = signer.publicKey().encoded,
            nonce = ownNonce,
        )

        val result = PairingHandshakeResult(
            sessionKey = sessionKey,
            sasCode = sas,
            peerDeviceId = init.deviceId,
            peerDisplayName = init.displayName,
            peerIdentityPublicKey = EphemeralKeyExchange.decodePublicKey(init.identityPublicKey),
        )

        return response to result
    }

    /** INITIATOR, step 3: given the Response received back over the transport, derive the same shared session key/SAS. */
    fun processResponse(response: PairingMessage.Response): PairingHandshakeResult {
        check(role == PairingRole.INITIATOR) { "Only the initiator processes a Response message" }

        val peerEphemeralPublicKey = EphemeralKeyExchange.decodePublicKey(response.ephemeralPublicKey)
        val sharedSecret = EphemeralKeyExchange.agree(ephemeralKeyPair, peerEphemeralPublicKey)
        val sessionKey = deriveSessionKey(sharedSecret, initiatorNonce = ownNonce, responderNonce = response.nonce)
        val sas = ShortAuthenticationString.compute(
            initiatorPublicKeyBytes = EphemeralKeyExchange.encodePublicKey(ephemeralKeyPair.public),
            responderPublicKeyBytes = response.ephemeralPublicKey,
            sessionKey = sessionKey,
        )

        return PairingHandshakeResult(
            sessionKey = sessionKey,
            sasCode = sas,
            peerDeviceId = response.deviceId,
            peerDisplayName = response.displayName,
            peerIdentityPublicKey = EphemeralKeyExchange.decodePublicKey(response.identityPublicKey),
        )
    }

    /**
     * BOTH SIDES, step 4: call this only after the user has visually
     * confirmed [PairingHandshakeResult.sasCode] matches on both
     * screens. Signs a transcript binding this device's long-term
     * identity to the session, so the peer can be sure the identity key
     * they just received really controls the private key that agreed to
     * this specific session (not replayed from a different one).
     */
    fun buildConfirmMessage(result: PairingHandshakeResult): PairingMessage.Confirm {
        val transcript = buildTranscript(result.sessionKey, result.peerDeviceId)
        return PairingMessage.Confirm(signature = signer.sign(transcript))
    }

    /** BOTH SIDES, step 5: verify the peer's Confirm message against the identity key they presented in step 1/2. */
    fun verifyConfirm(confirm: PairingMessage.Confirm, result: PairingHandshakeResult): Boolean {
        val transcript = buildTranscript(result.sessionKey, ownDeviceId)
        return signer.verify(transcript, confirm.signature, result.peerIdentityPublicKey)
    }

    /** The transcript each side signs: session key + who it's addressed to, so a Confirm can't be replayed to a different peer or session. */
    private fun buildTranscript(sessionKey: ByteArray, addressedToDeviceId: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(sessionKey)
        digest.update(addressedToDeviceId.toByteArray(Charsets.UTF_8))
        return digest.digest()
    }

    private fun deriveSessionKey(sharedSecret: ByteArray, initiatorNonce: ByteArray, responderNonce: ByteArray): ByteArray =
        Hkdf.deriveKey(
            inputKeyMaterial = sharedSecret,
            salt = initiatorNonce + responderNonce,
            info = SESSION_KEY_INFO,
            length = 32, // AES-256
        )

    companion object {
        private const val NONCE_LENGTH_BYTES = 16
        private val SESSION_KEY_INFO = "superdevice-pairing-session-v1".toByteArray(Charsets.UTF_8)
    }
}
