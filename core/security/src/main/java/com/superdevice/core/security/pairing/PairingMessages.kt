package com.superdevice.core.security.pairing

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Wire format for the pairing handshake. Deliberately a compact binary
 * framing (not JSON) for two reasons: it keeps the QR-code payload small
 * (P-256 SPKI keys are ~91 bytes; a JSON envelope would push a QR into a
 * denser, harder-to-scan version for no benefit), and it avoids any
 * dependency on `org.json`/Android framework classes, which keeps this
 * whole package testable on a plain JVM with `./gradlew testDebugUnitTest`
 * rather than requiring an emulator or Robolectric.
 */
sealed class PairingMessage {

    abstract val type: Byte

    /** Sent by the initiator, embedded in the QR code shown on their screen. */
    data class Init(
        val deviceId: String,
        val displayName: String,
        val ephemeralPublicKey: ByteArray,
        val identityPublicKey: ByteArray,
        val nonce: ByteArray,
    ) : PairingMessage() {
        override val type = TYPE_INIT
    }

    /** Sent by the responder after scanning the QR, over whichever transport connected them. */
    data class Response(
        val deviceId: String,
        val displayName: String,
        val ephemeralPublicKey: ByteArray,
        val identityPublicKey: ByteArray,
        val nonce: ByteArray,
    ) : PairingMessage() {
        override val type = TYPE_RESPONSE
    }

    /** Sent by both sides once the user has visually confirmed the SAS matches. */
    data class Confirm(
        val signature: ByteArray,
    ) : PairingMessage() {
        override val type = TYPE_CONFIRM
    }

    /** Sent if either side cancels (SAS mismatch, user declined, timeout). */
    data class Abort(
        val reason: String,
    ) : PairingMessage() {
        override val type = TYPE_ABORT
    }

    companion object {
        const val TYPE_INIT: Byte = 0x01
        const val TYPE_RESPONSE: Byte = 0x02
        const val TYPE_CONFIRM: Byte = 0x03
        const val TYPE_ABORT: Byte = 0x04
    }
}

/** Encodes/decodes [PairingMessage]s to/from the bytes that go over a [com.superdevice.core.network.transport.PeerTransport] or into a QR bitmap. */
object PairingMessageCodec {

    fun encode(message: PairingMessage): ByteArray {
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(bytes)
        out.writeByte(message.type.toInt())
        when (message) {
            is PairingMessage.Init -> writeHandshakeParty(out, message.deviceId, message.displayName, message.ephemeralPublicKey, message.identityPublicKey, message.nonce)
            is PairingMessage.Response -> writeHandshakeParty(out, message.deviceId, message.displayName, message.ephemeralPublicKey, message.identityPublicKey, message.nonce)
            is PairingMessage.Confirm -> writeLengthPrefixed(out, message.signature)
            is PairingMessage.Abort -> writeUtf8(out, message.reason)
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): PairingMessage {
        val input = DataInputStream(ByteArrayInputStream(bytes))
        return when (val type = input.readByte()) {
            PairingMessage.TYPE_INIT -> {
                val party = readHandshakeParty(input)
                PairingMessage.Init(party.deviceId, party.displayName, party.ephemeralPublicKey, party.identityPublicKey, party.nonce)
            }
            PairingMessage.TYPE_RESPONSE -> {
                val party = readHandshakeParty(input)
                PairingMessage.Response(party.deviceId, party.displayName, party.ephemeralPublicKey, party.identityPublicKey, party.nonce)
            }
            PairingMessage.TYPE_CONFIRM -> PairingMessage.Confirm(readLengthPrefixed(input))
            PairingMessage.TYPE_ABORT -> PairingMessage.Abort(readUtf8(input))
            else -> throw IllegalArgumentException("Unknown pairing message type: $type")
        }
    }

    private data class HandshakeParty(
        val deviceId: String,
        val displayName: String,
        val ephemeralPublicKey: ByteArray,
        val identityPublicKey: ByteArray,
        val nonce: ByteArray,
    )

    private fun writeHandshakeParty(
        out: DataOutputStream,
        deviceId: String,
        displayName: String,
        ephemeralPublicKey: ByteArray,
        identityPublicKey: ByteArray,
        nonce: ByteArray,
    ) {
        writeUtf8(out, deviceId)
        writeUtf8(out, displayName)
        writeLengthPrefixed(out, ephemeralPublicKey)
        writeLengthPrefixed(out, identityPublicKey)
        writeLengthPrefixed(out, nonce)
    }

    private fun readHandshakeParty(input: DataInputStream): HandshakeParty = HandshakeParty(
        deviceId = readUtf8(input),
        displayName = readUtf8(input),
        ephemeralPublicKey = readLengthPrefixed(input),
        identityPublicKey = readLengthPrefixed(input),
        nonce = readLengthPrefixed(input),
    )

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        require(bytes.size <= 255) { "String field too long: ${bytes.size} bytes" }
        out.writeByte(bytes.size)
        out.write(bytes)
    }

    private fun readUtf8(input: DataInputStream): String {
        val length = input.readUnsignedByte()
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun writeLengthPrefixed(out: DataOutputStream, value: ByteArray) {
        require(value.size <= 65535) { "Byte field too long: ${value.size} bytes" }
        out.writeShort(value.size)
        out.write(value)
    }

    private fun readLengthPrefixed(input: DataInputStream): ByteArray {
        val length = input.readUnsignedShort()
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return bytes
    }
}
