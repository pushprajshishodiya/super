package com.superdevice.core.security.crypto

import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.KeyAgreement

/**
 * Generates a fresh, software-backed (not Keystore-resident) EC/P-256
 * keypair for a single pairing session and performs ECDH agreement.
 *
 * This is deliberately NOT Keystore-backed: it's ephemeral, used once,
 * and discarded the moment the session key is derived, so there's no
 * benefit to hardware backing and real benefit to being able to hold the
 * raw private key in memory just long enough to run the agreement. The
 * long-term device identity key (see [DeviceIdentityKeyManager]) is the
 * one that lives in the Keystore.
 */
object EphemeralKeyExchange {
    private const val CURVE = "secp256r1" // NIST P-256
    private const val ALGORITHM_EC = "EC"
    private const val ALGORITHM_ECDH = "ECDH"

    fun generateKeyPair(): KeyPair {
        val generator = KeyPairGenerator.getInstance(ALGORITHM_EC)
        generator.initialize(ECGenParameterSpec(CURVE))
        return generator.generateKeyPair()
    }

    /** Encodes a public key as X.509/SPKI bytes for transmission in a pairing message. */
    fun encodePublicKey(publicKey: PublicKey): ByteArray = publicKey.encoded

    fun decodePublicKey(encoded: ByteArray): PublicKey {
        val factory = KeyFactory.getInstance(ALGORITHM_EC)
        return factory.generatePublic(X509EncodedKeySpec(encoded))
    }

    /**
     * Computes the raw ECDH shared secret. This is NOT a usable key on
     * its own -- always run it through [Hkdf] before using it to encrypt
     * anything.
     */
    fun agree(ourPrivateKey: KeyPair, theirPublicKey: PublicKey): ByteArray {
        val keyAgreement = KeyAgreement.getInstance(ALGORITHM_ECDH)
        keyAgreement.init(ourPrivateKey.private)
        keyAgreement.doPhase(theirPublicKey, true)
        return keyAgreement.generateSecret()
    }
}
