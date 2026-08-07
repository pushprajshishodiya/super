package com.superdevice.core.security.crypto

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * HKDF-SHA256 per RFC 5869. Used to turn a raw ECDH shared secret (which
 * is *not* uniformly random and must never be used directly as a
 * symmetric key) into a proper session key, plus any additional keyed
 * material the pairing/session protocol needs, via the `info` parameter
 * for domain separation.
 */
object Hkdf {
    private const val HMAC_SHA256 = "HmacSHA256"
    private const val HASH_LEN = 32

    /** RFC 5869 Extract step: HMAC-Hash(salt, IKM). */
    fun extract(salt: ByteArray, inputKeyMaterial: ByteArray): ByteArray {
        val effectiveSalt = if (salt.isEmpty()) ByteArray(HASH_LEN) else salt
        val mac = Mac.getInstance(HMAC_SHA256)
        mac.init(SecretKeySpec(effectiveSalt, HMAC_SHA256))
        return mac.doFinal(inputKeyMaterial)
    }

    /** RFC 5869 Expand step: derives [length] bytes of output keying material. */
    fun expand(pseudoRandomKey: ByteArray, info: ByteArray, length: Int): ByteArray {
        require(length in 1..(255 * HASH_LEN)) { "length must be between 1 and 255*HashLen" }

        val mac = Mac.getInstance(HMAC_SHA256)
        mac.init(SecretKeySpec(pseudoRandomKey, HMAC_SHA256))

        val output = ByteArray(length)
        var previousBlock = ByteArray(0)
        var bytesWritten = 0
        var counter = 1

        while (bytesWritten < length) {
            mac.reset()
            mac.update(previousBlock)
            mac.update(info)
            mac.update(counter.toByte())
            val block = mac.doFinal()

            val bytesToCopy = minOf(block.size, length - bytesWritten)
            System.arraycopy(block, 0, output, bytesWritten, bytesToCopy)

            previousBlock = block
            bytesWritten += bytesToCopy
            counter++
        }

        return output
    }

    /** Convenience: extract then expand in one call. */
    fun deriveKey(inputKeyMaterial: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val prk = extract(salt, inputKeyMaterial)
        return expand(prk, info, length)
    }
}
