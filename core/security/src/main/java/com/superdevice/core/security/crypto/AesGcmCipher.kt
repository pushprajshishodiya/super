package com.superdevice.core.security.crypto

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

data class EncryptedPayload(val ciphertext: ByteArray, val iv: ByteArray)

/**
 * AES-256/GCM encrypt/decrypt used for every over-the-wire payload once a
 * WebRTC/WebSocket session's ephemeral key has been derived (clipboard
 * items, file-transfer chunks, remote-control events, etc.). TLS 1.3
 * secures the transport itself; this adds an application-layer layer so
 * payloads are never in plaintext even if TLS were terminated somewhere
 * unexpected (e.g. a debugging proxy on a rooted peer).
 */
@Singleton
class AesGcmCipher @Inject constructor() {

    fun encrypt(plaintext: ByteArray, key: SecretKey): EncryptedPayload {
        val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return EncryptedPayload(cipher.doFinal(plaintext), iv)
    }

    fun decrypt(payload: EncryptedPayload, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, payload.iv))
        return cipher.doFinal(payload.ciphertext)
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH_BYTES = 12
        const val GCM_TAG_LENGTH_BITS = 128
    }
}
