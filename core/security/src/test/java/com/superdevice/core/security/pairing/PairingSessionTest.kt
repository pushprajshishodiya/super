package com.superdevice.core.security.pairing

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingSessionTest {

    @Test
    fun `full handshake produces matching session keys and SAS on both sides`() {
        val alice = PairingSession(FakeIdentitySigner(), PairingRole.INITIATOR, "alice-device", "Alice's Pixel")
        val bob = PairingSession(FakeIdentitySigner(), PairingRole.RESPONDER, "bob-device", "Bob's Galaxy")

        // 1. Alice's phone renders this as a QR code.
        val initMessage = alice.buildInitMessage()

        // 2. Bob scans it (simulated here by round-tripping through the wire codec).
        val initOverTheWire = PairingMessageCodec.decode(PairingMessageCodec.encode(initMessage))
        val (responseMessage, bobResult) = bob.processInitAndBuildResponse(initOverTheWire as PairingMessage.Init)

        // 3. Bob's Response travels back to Alice over whatever transport connected them.
        val responseOverTheWire = PairingMessageCodec.decode(PairingMessageCodec.encode(responseMessage))
        val aliceResult = alice.processResponse(responseOverTheWire as PairingMessage.Response)

        // Both sides must derive the identical session key and SAS.
        assertArrayEquals(aliceResult.sessionKey, bobResult.sessionKey)
        assertEquals(aliceResult.sasCode, bobResult.sasCode)
        assertEquals(6 + 1, aliceResult.sasCode.length) // "123 456"

        // Each side correctly identifies the other.
        assertEquals("bob-device", aliceResult.peerDeviceId)
        assertEquals("alice-device", bobResult.peerDeviceId)

        // 4. User visually confirms the SAS matches on both screens; both sides sign and exchange Confirm.
        val aliceConfirm = alice.buildConfirmMessage(aliceResult)
        val bobConfirm = bob.buildConfirmMessage(bobResult)

        assertTrue("Bob must accept Alice's confirm signature", bob.verifyConfirm(aliceConfirm, bobResult))
        assertTrue("Alice must accept Bob's confirm signature", alice.verifyConfirm(bobConfirm, aliceResult))
    }

    @Test
    fun `session key is 32 bytes suitable for AES-256`() {
        val alice = PairingSession(FakeIdentitySigner(), PairingRole.INITIATOR, "alice", "Alice")
        val bob = PairingSession(FakeIdentitySigner(), PairingRole.RESPONDER, "bob", "Bob")

        val init = alice.buildInitMessage()
        val (response, bobResult) = bob.processInitAndBuildResponse(init)
        val aliceResult = alice.processResponse(response)

        assertEquals(32, aliceResult.sessionKey.size)
        assertEquals(32, bobResult.sessionKey.size)
    }

    @Test
    fun `an active MITM relay produces mismatched SAS codes on each victim's screen`() {
        // Mallory can't read or forge either side's ECDH private key, but she
        // CAN sit in the middle of the discovery/transport layer and run two
        // independent handshakes: one pretending to be "Bob" (to Alice), one
        // pretending to be "Alice" (to Bob). This is exactly the attack an
        // unauthenticated ECDH exchange is vulnerable to on its own -- the SAS
        // step is what catches it, because Mallory cannot make both relayed
        // handshakes derive the same session key without breaking ECDH.
        val alice = PairingSession(FakeIdentitySigner(), PairingRole.INITIATOR, "alice-device", "Alice's Pixel")
        val bob = PairingSession(FakeIdentitySigner(), PairingRole.RESPONDER, "bob-device", "Bob's Galaxy")
        val malloryFacingAlice = PairingSession(FakeIdentitySigner(), PairingRole.RESPONDER, "bob-device", "Bob's Galaxy")
        val malloryFacingBob = PairingSession(FakeIdentitySigner(), PairingRole.INITIATOR, "alice-device", "Alice's Pixel")

        // Alice thinks she's pairing with Bob, but Mallory intercepts and answers instead.
        val aliceInit = alice.buildInitMessage()
        val (mitmResponseToAlice, malloryResultA) = malloryFacingAlice.processInitAndBuildResponse(aliceInit)
        val aliceResult = alice.processResponse(mitmResponseToAlice)

        // Bob thinks he's pairing with Alice, but he's really talking to Mallory's second identity.
        val malloryInitToBob = malloryFacingBob.buildInitMessage()
        val (bobResponse, bobResult) = bob.processInitAndBuildResponse(malloryInitToBob)
        val malloryResultB = malloryFacingBob.processResponse(bobResponse)

        // Both legs succeed cryptographically on their own -- ECDH always agrees
        // on *a* shared secret. What must NOT happen is Alice's and Bob's SAS
        // codes matching, because that's the only thing a human checks.
        assertNotEquals(
            "A relayed MITM must not be able to produce the same SAS on both victims' screens",
            aliceResult.sasCode,
            bobResult.sasCode,
        )

        // (Mallory's own two sessions are internally consistent with herself --
        // this just confirms the asymmetry is coming from the relay, not a bug.)
        assertEquals(malloryResultA.sasCode, aliceResult.sasCode)
        assertEquals(malloryResultB.sasCode, bobResult.sasCode)
    }

    @Test
    fun `verifyConfirm rejects a signature from the wrong identity key`() {
        val alice = PairingSession(FakeIdentitySigner(), PairingRole.INITIATOR, "alice", "Alice")
        val bob = PairingSession(FakeIdentitySigner(), PairingRole.RESPONDER, "bob", "Bob")

        val init = alice.buildInitMessage()
        val (response, bobResult) = bob.processInitAndBuildResponse(init)
        val aliceResult = alice.processResponse(response)

        // An attacker who doesn't hold Alice's real identity private key
        // tries to forge a Confirm on her behalf.
        val forgedSigner = FakeIdentitySigner()
        val forgedConfirm = PairingMessage.Confirm(signature = forgedSigner.sign(ByteArray(32)))

        assertFalse(bob.verifyConfirm(forgedConfirm, bobResult))
        // Sanity: the real one still works.
        assertTrue(bob.verifyConfirm(alice.buildConfirmMessage(aliceResult), bobResult))
    }

    @Test
    fun `codec round-trips every message type`() {
        val init = PairingMessage.Init("dev-1", "Phone A", byteArrayOf(1, 2, 3), byteArrayOf(4, 5, 6), byteArrayOf(7, 8))
        val decodedInit = PairingMessageCodec.decode(PairingMessageCodec.encode(init)) as PairingMessage.Init
        assertEquals(init.deviceId, decodedInit.deviceId)
        assertEquals(init.displayName, decodedInit.displayName)
        assertArrayEquals(init.ephemeralPublicKey, decodedInit.ephemeralPublicKey)
        assertArrayEquals(init.identityPublicKey, decodedInit.identityPublicKey)
        assertArrayEquals(init.nonce, decodedInit.nonce)

        val confirm = PairingMessage.Confirm(byteArrayOf(9, 9, 9))
        val decodedConfirm = PairingMessageCodec.decode(PairingMessageCodec.encode(confirm)) as PairingMessage.Confirm
        assertArrayEquals(confirm.signature, decodedConfirm.signature)

        val abort = PairingMessage.Abort("SAS mismatch")
        val decodedAbort = PairingMessageCodec.decode(PairingMessageCodec.encode(abort)) as PairingMessage.Abort
        assertEquals(abort.reason, decodedAbort.reason)
    }
}
