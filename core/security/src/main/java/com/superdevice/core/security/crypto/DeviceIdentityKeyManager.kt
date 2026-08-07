package com.superdevice.core.security.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import javax.inject.Inject
import javax.inject.Singleton

/**
 * This device's long-term identity: a hardware-backed EC/P-256 signing
 * keypair generated once and kept in the Android Keystore forever (never
 * exported). Its public key is what gets shown/scanned during pairing and
 * is what `TrustedDeviceEntity.publicKeyFingerprint` pins for a peer.
 *
 * Trust model is trust-on-first-use, the same as SSH host keys or
 * Signal's safety numbers: the very first pairing has no prior secret to
 * authenticate against, so [PairingSession]'s short authentication string
 * (human-verified out of band) is what prevents a MITM on that first
 * exchange. Every pairing after that can additionally check the peer's
 * identity public key against what's already pinned in Room.
 */
@Singleton
class DeviceIdentityKeyManager @Inject constructor() {

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    /** This device's stable identity public key, generating the keypair on first call. */
    fun getOrCreateIdentityPublicKey(): PublicKey {
        ensureKeyExists()
        return keyStore.getCertificate(ALIAS_IDENTITY).publicKey
    }

    /** Signs [data] with this device's private identity key. The private key never leaves the Keystore. */
    fun sign(data: ByteArray): ByteArray {
        ensureKeyExists()
        val privateKey = keyStore.getKey(ALIAS_IDENTITY, null) as PrivateKey
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
        signature.initSign(privateKey)
        signature.update(data)
        return signature.sign()
    }

    /** Verifies a signature produced by a peer's [sign] call, using their identity public key. */
    fun verify(data: ByteArray, signatureBytes: ByteArray, signerPublicKey: PublicKey): Boolean {
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
        signature.initVerify(signerPublicKey)
        signature.update(data)
        return try {
            signature.verify(signatureBytes)
        } catch (e: java.security.SignatureException) {
            false
        }
    }

    private fun ensureKeyExists() {
        if (keyStore.containsAlias(ALIAS_IDENTITY)) return

        val keyPairGenerator = java.security.KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            ALIAS_IDENTITY,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
        )
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setAlgorithmParameterSpec(java.security.spec.ECGenParameterSpec("secp256r1"))
            .build()
        keyPairGenerator.initialize(spec)
        keyPairGenerator.generateKeyPair()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val ALIAS_IDENTITY = "superdevice_identity_signing_key"
        private const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    }
}
