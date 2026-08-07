package com.superdevice.core.security.crypto

import java.security.MessageDigest
import java.security.PublicKey

/**
 * Derives a short, human-comparable code from the two ephemeral public
 * keys and the derived session key of a pairing handshake -- the same
 * "numeric comparison" idea Bluetooth Secure Simple Pairing and ZRTP use.
 *
 * Because it's a hash of both sides' actual key material, an
 * attacker running a man-in-the-middle attack (substituting their own
 * ephemeral key for one side's) ends up with a *different* SAS on each
 * victim's screen -- which the user is asked to visually compare and
 * reject if they don't match. This is what makes an otherwise
 * unauthenticated ECDH exchange safe for first-time pairing.
 */
object ShortAuthenticationString {

    /** Produces a 6-digit code, formatted as "123 456" for easy reading aloud. */
    fun compute(initiatorPublicKeyBytes: ByteArray, responderPublicKeyBytes: ByteArray, sessionKey: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(initiatorPublicKeyBytes)
        digest.update(responderPublicKeyBytes)
        digest.update(sessionKey)
        val hash = digest.digest()

        // Take the first 4 bytes as an unsigned int, reduce mod 1_000_000 for a 6-digit code.
        val value = ((hash[0].toLong() and 0xFF) shl 24) or
            ((hash[1].toLong() and 0xFF) shl 16) or
            ((hash[2].toLong() and 0xFF) shl 8) or
            (hash[3].toLong() and 0xFF)
        val code = (value % 1_000_000L).toString().padStart(6, '0')
        return "${code.substring(0, 3)} ${code.substring(3, 6)}"
    }
}

/** SHA-256 fingerprint of an identity public key, for pinning/display (e.g. "A1:B2:C3:..."). */
fun PublicKey.fingerprint(): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(encoded)
    return digest.joinToString(":") { "%02X".format(it) }
}
