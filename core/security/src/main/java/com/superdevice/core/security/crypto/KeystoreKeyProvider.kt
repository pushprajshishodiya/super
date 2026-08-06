package com.superdevice.core.security.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Generates and retrieves AES-256 keys that never leave the hardware-backed
 * (StrongBox, where available) Android Keystore. This is the "zero-knowledge
 * key storage" building block: the app process never sees raw key bytes,
 * only a handle to operate the key via the Keystore provider.
 */
@Singleton
class KeystoreKeyProvider @Inject constructor() {

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    /**
     * Returns the existing key for [alias], generating a new hardware-backed
     * AES-256/GCM key on first use. [requireBiometric] gates the key so it
     * can only be unlocked after a successful biometric prompt — used for
     * the trusted-device pairing key, not for high-frequency traffic keys
     * like the per-session clipboard/file-transfer key.
     */
    fun getOrCreateSecretKey(alias: String, requireBiometric: Boolean = false): SecretKey {
        keyStore.getKey(alias, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val specBuilder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(requireBiometric)

        if (requireBiometric) {
            specBuilder.setInvalidatedByBiometricEnrollment(true)
        }

        keyGenerator.init(specBuilder.build())
        return keyGenerator.generateKey()
    }

    fun deleteKey(alias: String) {
        if (keyStore.containsAlias(alias)) keyStore.deleteEntry(alias)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"

        /** Long-lived key that identifies this device across all pairings. */
        const val ALIAS_DEVICE_IDENTITY = "superdevice_identity_key"
    }
}
