# Security Review Checklist

Use this before any release build. Items are grouped by the security
requirements in the original spec. None of these are automatically
enforced by the scaffold yet — treat this as a manual sign-off list.

## Transport & pairing

- [ ] Pairing handshake (QR / BLE / Wi-Fi Direct / LAN) performs mutual
      device authentication before any payload is exchanged, not just a
      one-way trust decision.
- [ ] Every session derives a fresh symmetric key (do not reuse the
      long-term device-identity key from `KeystoreKeyProvider` for bulk
      data — use it only to authenticate a per-session key exchange).
- [ ] TLS 1.3 is enforced on any socket/WebSocket transport; reject
      fallback to older TLS versions.
- [ ] Certificate pinning is configured for any fixed-endpoint traffic
      (e.g. a relay/signaling server, if one is added later for
      NAT traversal).
- [ ] `AesGcmCipher` IVs are never reused with the same key (current
      implementation generates a fresh random 12-byte IV per call — verify
      this holds after any refactor).

## Key storage

- [ ] Long-lived keys only ever live in the Android Keystore
      (`KeystoreKeyProvider`), never serialized to app storage in raw form.
- [ ] `SecurePreferences` (EncryptedSharedPreferences) is used for tokens/
      metadata, not for key material itself.
- [ ] `USE_BIOMETRIC` gating (`requireBiometric = true` in
      `getOrCreateSecretKey`) is applied to the device-identity key, so a
      stolen unlocked phone can't silently impersonate the paired device.
- [ ] `data_extraction_rules.xml` exclusions are still accurate after any
      new Room tables / DataStore files / Keystore aliases are added.

## Permissions

- [ ] Every permission in `AndroidManifest.xml` is requested at runtime
      with an in-app rationale screen, not just declared.
- [ ] Features degrade gracefully (not crash) when a permission is denied
      — verify for each of the 18 feature modules once implemented.
- [ ] `READ_SMS` / `SEND_SMS` usage complies with Play Store's
      default-SMS-handler policy before submission; this is one of the
      more heavily scrutinized permission groups.
- [ ] `BLUETOOTH_SCAN` / `NEARBY_WIFI_DEVICES` are declared with
      `neverForLocation` only if the app genuinely never derives location
      from scan results — audit this once presence detection is built.

## Data at rest / in transit

- [ ] File transfer and clipboard payloads are encrypted before leaving
      the device (AES-256/GCM via `AesGcmCipher`), not just relying on
      transport-layer TLS.
- [ ] Clipboard/notification/SMS history caches (once implemented) have a
      retention/cleanup policy — don't accumulate sensitive data
      indefinitely in Room.
- [ ] `allowBackup="false"` remains set unless a deliberate, reviewed
      backup strategy is added.

## Attack surface

- [ ] `NotificationListenerService` and any exported service/broadcast
      receiver validate the calling package/signature before acting on
      remote commands (e.g. "dismiss notification", "reply").
- [ ] Remote-control input events are only accepted from an
      already-authenticated, already-paired session — never from an
      unauthenticated discovery-phase connection.
- [ ] No component is exported (`android:exported="true"`) unless it must
      be (currently only `MainActivity` is).
- [ ] Dependency versions (Compose BOM, Hilt, Room, Nearby Connections,
      and the WebRTC library once added) are kept current; run
      `./gradlew dependencyCheckAnalyze` or an equivalent SCA tool before
      release.

## Before shipping

- [ ] Threat model reviewed for the specific case of one paired device
      being lost/stolen while still "trusted" — is there a remote-revoke
      path?
- [ ] Penetration test or at least a manual MITM test against the pairing
      handshake and file-transfer channel.
- [ ] ProGuard/R8 rules reviewed so cryptographic classes aren't stripped
      or renamed in a way that breaks Keystore lookups on release builds.
