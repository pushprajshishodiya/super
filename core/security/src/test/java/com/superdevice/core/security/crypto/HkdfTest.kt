package com.superdevice.core.security.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Test

/** Test vectors are from RFC 5869 Appendix A (Test Case 1 and 2), which specify HKDF-SHA256. */
class HkdfTest {

    @Test
    fun `matches RFC 5869 test case 1 - basic`() {
        val ikm = "0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b".hexToBytes()
        val salt = "000102030405060708090a0b0c".hexToBytes()
        val info = "f0f1f2f3f4f5f6f7f8f9".hexToBytes()
        val expectedOkm = ("3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865")
            .hexToBytes()

        val okm = Hkdf.deriveKey(ikm, salt, info, length = 42)

        assertArrayEquals(expectedOkm, okm)
    }

    @Test
    fun `matches RFC 5869 test case 2 - longer inputs, longer output`() {
        val ikm = (
            "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f" +
                "202122232425262728292a2b2c2d2e2f303132333435363738393a3b3c3d3e3f" +
                "404142434445464748494a4b4c4d4e4f"
            ).hexToBytes()
        val salt = (
            "606162636465666768696a6b6c6d6e6f707172737475767778797a7b7c7d7e7f" +
                "808182838485868788898a8b8c8d8e8f909192939495969798999a9b9c9d9e9f" +
                "a0a1a2a3a4a5a6a7a8a9aaabacadaeaf"
            ).hexToBytes()
        val info = (
            "b0b1b2b3b4b5b6b7b8b9babbbcbdbebfc0c1c2c3c4c5c6c7c8c9cacbcccdcecf" +
                "d0d1d2d3d4d5d6d7d8d9dadbdcdddedfe0e1e2e3e4e5e6e7e8e9eaebecedeeef" +
                "f0f1f2f3f4f5f6f7f8f9fafbfcfdfeff"
            ).hexToBytes()
        val expectedOkm = (
            "b11e398dc80327a1c8e7f78c596a49344f012eda2d4efad8a050cc4c19afa97" +
                "c59045a99cac7827271cb41c65e590e09da3275600c2f09b8367793a9aca3db" +
                "71cc30c58179ec3e87c14c01d5c1f3434f1d87"
            ).hexToBytes()

        val okm = Hkdf.deriveKey(ikm, salt, info, length = 82)

        assertArrayEquals(expectedOkm, okm)
    }

    @Test
    fun `same inputs always derive the same output - determinism`() {
        val ikm = byteArrayOf(1, 2, 3, 4)
        val salt = byteArrayOf(5, 6, 7, 8)
        val info = "test".toByteArray()

        val first = Hkdf.deriveKey(ikm, salt, info, length = 32)
        val second = Hkdf.deriveKey(ikm, salt, info, length = 32)

        assertArrayEquals(first, second)
    }

    @Test
    fun `different info produces different output - domain separation`() {
        val ikm = byteArrayOf(1, 2, 3, 4)
        val salt = byteArrayOf(5, 6, 7, 8)

        val a = Hkdf.deriveKey(ikm, salt, "context-a".toByteArray(), length = 32)
        val b = Hkdf.deriveKey(ikm, salt, "context-b".toByteArray(), length = 32)

        assert(!a.contentEquals(b)) { "Different info strings must derive different keys" }
    }

    private fun String.hexToBytes(): ByteArray =
        chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
