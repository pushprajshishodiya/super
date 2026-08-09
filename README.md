# Super Device Ecosystem — Project Scaffold

A modular Android Studio project (Kotlin, Jetpack Compose, Hilt, Room,
Clean Architecture / MVVM) implementing the app-shell for a cross-device
ecosystem app in the spirit of Huawei Super Device: secure pairing,
clipboard sync, file transfer, screen mirroring, remote control,
notification/SMS sync, shared gallery/camera/audio, and automation
rules — built only on public Android SDKs, no root, no bypassed security
restrictions.

**This is scaffolding, not a finished app.** Every screen renders, the DI
graph wires up end to end, and the module boundaries are the ones the real
implementation should use — but the actual radio/streaming code (Wi-Fi
Direct, BLE, WebRTC, MediaProjection, NotificationListenerService, etc.)
is left as clearly marked TODOs. See "What's real vs. stubbed" below
before you start building on this.

## Opening the project

1. Install Android Studio (Koala/2024.1 or newer) with SDK 34 and JDK 17.
2. Open this folder as an existing project.
3. Copy local.properties.example to local.properties and set sdk.dir
   to your local Android SDK path (Android Studio will usually do this
   automatically on first open).
4. Gradle wrapper: gradlew and gradlew.bat are included. The one piece
   not included is gradle/wrapper/gradle-wrapper.jar itself (a small
   compiled binary — this repo was assembled without a JDK compiler or
   network access available to produce or fetch it). Fix this with ONE of:
   - Run `./scripts/fetch-gradle-wrapper.sh` from the project root (downloads
     the jar and verifies it's valid before finishing) — simplest option, OR
   - Open the project in Android Studio and let it regenerate the
     wrapper on first sync (it detects the missing jar automatically), OR
   - If you have Gradle installed locally: `gradle wrapper --gradle-version 8.7`
     from the project root, OR
   - Download gradle-wrapper.jar matching Gradle 8.7 from
     https://github.com/gradle/gradle/raw/v8.7.0/gradle/wrapper/gradle-wrapper.jar
     and place it at gradle/wrapper/gradle-wrapper.jar.
   Until one of these is done, `./gradlew` will fail with a
   ClassNotFoundException for org.gradle.wrapper.GradleWrapperMain —
   that's this missing jar, not a project misconfiguration. CI
   (`.github/workflows/android-ci.yml`) already runs the fetch script
   automatically, so this only matters for local builds.
5. Sync Gradle. First sync will take a while — 6 core modules + 18 feature
   modules + the app module.
6. Run the app configuration on a device/emulator running Android 11+
   (minSdk = 30).

## Module map

    app/                      -- Application class, MainActivity, NavHost, drawer shell
    core/
      common/                 -- FeatureApi/TopLevelDestination nav contract, SuperResult, DispatcherProvider
      designsystem/           -- Material 3 theme (dynamic color + dark mode), shared FeatureScaffold composable
      database/               -- Room: AppDatabase, TrustedDeviceEntity/Dao
      datastore/              -- Jetpack DataStore: non-sensitive app preferences
      security/               -- Android Keystore AES-256 key provider, AES/GCM cipher, EncryptedSharedPreferences wrapper
      network/                -- PeerTransport contract + 4 backend stubs (BLE / Wi-Fi Direct / LAN mDNS / Nearby Connections)
    feature/
      pairing/ dashboard/ clipboard/ filetransfer/ notifications/
      screenmirroring/ remotecontrol/ gallery/ fileexplorer/ continuity/
      audio/ calling/ sms/ camera/ keyboardmouse/ presence/ automation/ hotspot/

Each feature module exposes exactly one public object, `<Name>Feature`,
implementing FeatureApi from core:common. The :app module is the
only module that depends on all 18 feature modules — it fans them into one
TopLevelDestination list (app/.../navigation/AppDestinations.kt) and
one NavHost (app/.../navigation/SuperDeviceNavHost.kt). Adding a new
feature means adding one module + two lines in those two files; nothing
else in :app changes.

Each feature module internally follows the same four-file shape:
`<Name>Feature.kt` (public API + destination), `<Name>Navigation.kt` (nav
graph entry), `<Name>Screen.kt` (Compose UI), `<Name>ViewModel.kt` (Hilt
ViewModel + UI state). feature:dashboard is the one exception — its
ViewModel is wired to the real TrustedDeviceDao from core:database
instead of a hardcoded placeholder, to prove the DI chain works end to
end (Room -> Hilt -> ViewModel -> Compose).

## What's real vs. stubbed

- Gradle multi-module structure, version catalog, DI graph: Real
- Compose navigation (drawer + NavHost across 18 features): Real
- Material 3 theme, dynamic color, dark mode: Real
- Room database + Hilt-provided DAO, wired into Dashboard: Real
- DataStore preferences (non-sensitive settings): Real
- Android Keystore AES-256 key generation + AES/GCM cipher: Real (payload encryption primitives, ready for use once a transport exists)
- **Device pairing handshake (`core:security` + `feature:pairing`): Real.** Ephemeral ECDH (P-256) key agreement authenticated by a human-verified short authentication string (SAS) — the same pattern as Bluetooth Secure Simple Pairing / ZRTP / Signal safety numbers. Works end-to-end today via two QR-code scans, with no dependency on Wi-Fi Direct/BLE being implemented yet. See `core/security/README.md` for the full protocol writeup and `PairingSessionTest` for tests that simulate a complete handshake *and* an active MITM relay attack being detected.
- EncryptedSharedPreferences for pairing secrets: Real
- **Wi-Fi Direct transport (`core:network`'s `WifiDirectTransport`): Real.** `WifiP2pManager`-based discovery/connection + a length-prefixed TCP socket for the data path. See `core/network/README.md`. Not yet encrypted (the pairing session key isn't wired onto the socket yet) and not yet wired into any feature — `feature:filetransfer`/`feature:clipboard` are the natural next consumers.
- PeerTransport interface + Hilt bindings for BLE/LAN/Nearby: Interface + DI real; radio calls are TODO stubs (see core/network/README.md).
- WebRTC (screen mirroring, remote control, shared camera transport): Not yet added as a dependency — see core/network/README.md for the recommended library and where it plugs in
- MediaProjection capture, NotificationListenerService, SMS/Call providers: Manifest entries + permissions declared; service bodies are TODO
- **feature:fileexplorer: Real.** Request/response protocol over `PeerTransport` (list/delete/rename/download), Storage Access Framework for local folder access (the only sanctioned way to browse a user-chosen folder on modern Android -- see `feature/fileexplorer/data/SafFileAccess.kt`'s KDoc), a message-pump repository handling both serving and browsing roles over one connection, and a full breadcrumb browsing UI. Requires an active Wi-Fi Direct connection (same encryption gap as the rest of `core:network`). Codec covered by `FileExplorerMessageCodecTest`.
- feature:pairing: Real (see above). All other 15 feature screens: Render via the shared FeatureScaffold placeholder; ViewModels expose a statusLine UI state ready to be replaced with real state
- Unit tests: `core:common` (SuperResult) and `core:security` (HKDF against RFC 5869 vectors, full pairing handshake simulation, MITM detection). UI tests, broader coverage: not yet added

## Compliance notes baked into the scaffold

- Every sensitive permission (READ_SMS, READ_CALL_LOG, BLUETOOTH_SCAN,
  etc.) is declared in the manifest with a comment tying it to the feature
  that needs it — the app should request each at runtime with an
  in-app rationale, not just declare it.
- data_extraction_rules.xml excludes the database, shared prefs, and
  keystore files from cloud backup / device-to-device transfer, per the
  "zero-knowledge key storage" goal.
- Remote input control, remote call answering, and arbitrary app-state
  continuity are called out in code comments (core/network/README.md,
  the original spec) as things Android does not provide general public
  APIs for — the real implementation should fail gracefully to
  screen-sharing / manual interaction rather than claim full support.

## Suggested build order for the real implementation

1. ~~core:security handshake (device identity key exchange) +
   feature:pairing QR flow~~ — **done.** See `core/security/README.md`.
2. ~~core:network's WifiDirectTransport~~ — **done.** See
   `core/network/README.md`. Still needs encryption wired on before it
   carries real user data, and isn't consumed by any feature yet.
3. feature:clipboard and feature:filetransfer — good first "real"
   features since they don't need a video/audio pipeline.
4. WebRTC integration for feature:screenmirroring,
   feature:remotecontrol, feature:camera.
5. The remaining sync features (notifications, SMS, calling, audio,
   gallery, file explorer, continuity, automation, hotspot,
   keyboard/mouse, presence) — each is largely independent once the
   transport + pairing layers exist.

Not yet added, and worth doing before shipping: unit tests per module,
Compose UI tests for each screen, a CI workflow (GitHub Actions or
Gradle Play Publisher), and a security review pass once the real crypto
handshake and transports are in place.
