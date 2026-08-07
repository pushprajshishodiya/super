package com.superdevice.core.security.pairing

import java.security.PublicKey

/**
 * Abstraction over "sign with this device's long-term identity key" so
 * [PairingSession] depends on a plain interface rather than
 * [com.superdevice.core.security.crypto.DeviceIdentityKeyManager]
 * directly. The production binding is Keystore-backed (see
 * `KeystoreIdentitySigner` in the `di` package); tests use a
 * software-only fake since `AndroidKeyStore` isn't available on a plain
 * JVM unit test.
 */
interface IdentitySigner {
    fun publicKey(): PublicKey
    fun sign(data: ByteArray): ByteArray
    fun verify(data: ByteArray, signature: ByteArray, signerPublicKey: PublicKey): Boolean
}
