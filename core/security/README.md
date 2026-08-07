# core:security

Cryptographic primitives and the device-pairing handshake protocol. This
module has no Android UI and (aside from `DeviceIdentityKeyManager` and
`SecurePreferences`, which need the real Android Keystore) is unit
tested on a plain JVM.

## Pairing protocol

**Goal:** let two phones that have never met agree on a shared secret,
with a defense against an active man-in-the-middle (MITM) despite having
no prior trust relationship or third-party server to vouch for either
side.

**Design:** ephemeral ECDH (P-256) key agreement, authenticated by a
Short Authentication String (SAS) the user visually compares on both
screens before either side is trusted. This is the same pattern used by:

- Bluetooth Secure Simple Pairing's "Numeric Comparison" mode
- ZRTP (secure VoIP) short authentication strings
- Signal's "safety number" verification

Why this works: unauthenticated ECDH always succeeds in agreeing on *a*
shared secret, even if an attacker sits in the middle and runs two
separate key exchanges (one with each victim). What the attacker
*cannot* do is make both of those independent exchanges derive the same
session key -- so the SAS computed on each end diverges, and a human
comparing the two codes catches the attack. `PairingSessionTest`'s
`an active MITM relay produces mismatched SAS codes on each victim's
screen` test simulates exactly this and asserts the codes differ.

### Message flow

```
INITIATOR (shows QR1)                    RESPONDER (scans QR1)
  generate ephemeral keypair                
  Init { deviceId, displayName,     -->   receive Init
         ephemeralPubKey,                 generate own ephemeral keypair
         identityPubKey, nonce }          ECDH agree -> shared secret
                                           HKDF -> session key
                                           compute SAS
                                     <--   Response { ... } (shown as QR2)
  receive Response (scans QR2)
  ECDH agree -> shared secret
  HKDF -> session key (same as responder's)
  compute SAS (same as responder's)

  ---- both screens now show the SAS; user visually compares ----

  [optional, for a live transport] Confirm { signature }  -->
                                     <--  Confirm { signature }
  each side verifies the other's Confirm against the identityPubKey
  received in Init/Response
```

`feature:pairing`'s current QR-only implementation stops at the SAS
comparison -- see `PairingRepository`'s KDoc for why that's a deliberate
scope decision, not a shortcut. The Confirm signature exchange is fully
implemented and unit tested (`PairingSessionTest`) and is meant to run
automatically once a live transport (`core:network`'s `WifiDirectTransport`,
still a stub) replaces the second manual QR scan for reconnection flows.

### Key hierarchy

- **Identity key** (`DeviceIdentityKeyManager`): one per device install,
  EC/P-256, generated and held in the Android Keystore, never exported.
  Used only to *sign*, proving "the same private key that agreed to
  session A also agreed to session B" across reconnects. This is what
  `TrustedDeviceEntity.publicKeyFingerprint` pins.
- **Ephemeral key** (`EphemeralKeyExchange`): fresh EC/P-256 keypair
  generated per pairing attempt, software-only (not Keystore-backed --
  see that class's KDoc for why), discarded immediately after the
  session key is derived.
- **Session key** (`Hkdf.deriveKey`): 32 bytes derived from the ECDH
  shared secret via HKDF-SHA256, salted with both sides' nonces. Never
  the raw ECDH output -- raw ECDH output is not uniformly random and
  must never be used directly as a symmetric key.

### Files

| File | Purpose |
|---|---|
| `crypto/EphemeralKeyExchange.kt` | EC/P-256 keypair generation + ECDH agreement |
| `crypto/Hkdf.kt` | RFC 5869 HKDF-SHA256 (tested against the RFC's official test vectors) |
| `crypto/ShortAuthenticationString.kt` | Derives the 6-digit SAS; also the `PublicKey.fingerprint()` extension |
| `crypto/DeviceIdentityKeyManager.kt` | Keystore-backed long-term signing key |
| `crypto/KeystoreKeyProvider.kt` | Keystore-backed AES-256 keys (for payload encryption, separate from the pairing identity key) |
| `crypto/AesGcmCipher.kt` | AES/256-GCM encrypt/decrypt for payloads once a session key exists |
| `crypto/SecurePreferences.kt` | `EncryptedSharedPreferences` wrapper for small secrets/tokens |
| `crypto/OwnDeviceIdProvider.kt` | This install's random UUID device id |
| `pairing/PairingMessages.kt` | Wire format (binary, not JSON -- see its KDoc) + codec |
| `pairing/PairingSession.kt` | The state machine described above |
| `pairing/IdentitySigner.kt` | Interface `PairingSession` depends on instead of the Keystore directly, for testability |
| `di/KeystoreIdentitySigner.kt`, `di/SecurityModule.kt` | Production Hilt binding of `IdentitySigner` to the Keystore |

### What's still a TODO here

- `PairingSession`'s Confirm step isn't invoked anywhere yet outside
  tests -- wire it into whichever feature handles live reconnects once
  `core:network` has a real transport.
- No key-revocation/rotation story yet for a "forgotten" device's
  identity key being reused if the device is later re-paired.
- `DatabaseModule.provideAppDatabase()` (in `core:database`) doesn't yet
  encrypt the database file itself (e.g. via SQLCipher) -- see the TODO
  there. The pairing/session key material here doesn't touch Room at
  all, but other features' data will.
