package com.superdevice.core.security.di

import com.superdevice.core.security.crypto.DeviceIdentityKeyManager
import com.superdevice.core.security.pairing.IdentitySigner
import java.security.PublicKey
import javax.inject.Inject
import javax.inject.Singleton

/** Adapts the Keystore-backed [DeviceIdentityKeyManager] to the plain [IdentitySigner] interface [com.superdevice.core.security.pairing.PairingSession] depends on. */
@Singleton
class KeystoreIdentitySigner @Inject constructor(
    private val keyManager: DeviceIdentityKeyManager,
) : IdentitySigner {
    override fun publicKey(): PublicKey = keyManager.getOrCreateIdentityPublicKey()
    override fun sign(data: ByteArray): ByteArray = keyManager.sign(data)
    override fun verify(data: ByteArray, signature: ByteArray, signerPublicKey: PublicKey): Boolean =
        keyManager.verify(data, signature, signerPublicKey)
}
