package com.superdevice.core.security.pairing

import java.security.KeyPairGenerator
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

/**
 * Software-only [IdentitySigner] for unit tests. Production uses
 * `KeystoreIdentitySigner`, which needs a real Android Keystore and so
 * can't run in a plain JVM `test` source set -- this fake uses the exact
 * same algorithm (EC/P-256, SHA256withECDSA) so the protocol logic being
 * tested is identical to production, just with the private key held in
 * memory instead of hardware.
 */
class FakeIdentitySigner : IdentitySigner {

    private val keyPair = KeyPairGenerator.getInstance("EC").apply {
        initialize(ECGenParameterSpec("secp256r1"))
    }.generateKeyPair()

    override fun publicKey(): PublicKey = keyPair.public

    override fun sign(data: ByteArray): ByteArray {
        val signature = Signature.getInstance("SHA256withECDSA")
        signature.initSign(keyPair.private)
        signature.update(data)
        return signature.sign()
    }

    override fun verify(data: ByteArray, signature: ByteArray, signerPublicKey: PublicKey): Boolean {
        val verifier = Signature.getInstance("SHA256withECDSA")
        verifier.initVerify(signerPublicKey)
        verifier.update(data)
        return try {
            verifier.verify(signature)
        } catch (e: java.security.SignatureException) {
            false
        }
    }
}
