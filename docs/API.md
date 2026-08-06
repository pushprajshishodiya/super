# Developer / API Documentation

Covers the public contracts a new feature or contributor needs to know
about. For the module layout, see the top-level README.

## Adding a new feature module

1. Create `feature/<name>/` with the standard shape (copy an existing
   simple one, e.g. `feature/hotspot/`):
   - `build.gradle.kts` — depends on whichever `core:*` modules it needs
     plus Compose/Hilt/Navigation.
   - `<Name>Feature.kt` — a singleton object implementing
     `com.superdevice.core.common.navigation.FeatureApi`, exposing a
     `ROUTE` constant and a `TopLevelDestination`.
   - `<Name>Navigation.kt` — a `NavGraphBuilder.<name>Graph(navController)`
     extension registering the route.
   - `<Name>Screen.kt` / `<Name>ViewModel.kt` — the actual UI.
2. Add the module to `settings.gradle.kts`.
3. In `app/.../navigation/AppDestinations.kt`, add
   `<Name>Feature.destination` to `topLevelDestinations`.
4. In `app/.../navigation/SuperDeviceNavHost.kt`, add `<name>Graph(navController)`
   inside the `NavHost` block.

No other file in `:app` needs to change. This is enforced by convention,
not by a build check — consider adding a Gradle task or lint rule that
fails CI if a feature module exists without a matching entry in both
files, once the module count grows further.

## `core:common` — navigation contract

```kotlin
interface FeatureApi {
    val destination: TopLevelDestination
}

data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val requiredPermissions: List<String> = emptyList(),
)
```

`requiredPermissions` is metadata only right now — no code reads it yet.
The intended use: a shared "permission gate" composable in
`core:designsystem` that wraps a feature's screen and shows a rationale
+ system prompt before rendering the real content, driven by this list.
Not yet built.

## `core:common` — `SuperResult<T>`

Sealed result type (`Success` / `Error` / `Loading`) used instead of
throwing across module boundaries. Extension functions `onSuccess` /
`onError` are provided for chaining. Use this as the return type for any
repository or use-case function that can fail (pairing handshake, file
transfer, etc.).

## `core:database` — extending the schema

`AppDatabase` currently has one entity, `TrustedDeviceEntity`. To add a
table for a new feature (e.g. clipboard history):

1. Add the `@Entity` data class and a `@Dao` interface in
   `core:database`.
2. Add the entity to `AppDatabase`'s `entities = [...]` list and bump
   `version`.
3. Add a `Migration` in `DatabaseModule` (the scaffold currently uses
   `fallbackToDestructiveMigration()` — replace this before shipping,
   since it silently wipes user data on schema changes).
4. Expose the DAO via a new `@Provides` function in `DatabaseModule`.

## `core:network` — `PeerTransport`

```kotlin
interface PeerTransport {
    val transportName: String
    fun observeDiscoveredPeers(): Flow<List<DiscoveredPeer>>
    fun observeConnectionState(): Flow<ConnectionState>
    suspend fun startDiscovery()
    suspend fun stopDiscovery()
    suspend fun connect(peer: DiscoveredPeer): Result<Unit>
    suspend fun disconnect()
    suspend fun send(bytes: ByteArray): Result<Unit>
    fun receive(): Flow<ByteArray>
}
```

Four implementations are bound via Hilt qualifiers
(`@BluetoothLeTransportQualifier`, `@WifiDirectTransportQualifier`,
`@LanMdnsTransportQualifier`, `@NearbyConnectionsTransportQualifier`) so a
feature can inject exactly the transport it needs:

```kotlin
class PairingRepository @Inject constructor(
    @WifiDirectTransportQualifier private val transport: PeerTransport,
)
```

All four are currently `StubPeerTransport` subclasses — see
`core/network/README.md` for what's implemented vs. `TODO`.

## `core:security`

- `KeystoreKeyProvider.getOrCreateSecretKey(alias, requireBiometric)` —
  hardware-backed AES-256 key, never exposed as raw bytes to app code.
- `AesGcmCipher.encrypt(plaintext, key)` / `.decrypt(payload, key)` —
  AES/GCM with a fresh random IV per call.
- `SecurePreferences` — `EncryptedSharedPreferences` wrapper for small
  sensitive values (tokens, pairing metadata) that don't belong in the
  Keystore itself.

## `core:designsystem`

- `SuperDeviceTheme` — wrap any `@Composable` root in this. Uses dynamic
  color on API 31+, falls back to a fixed brand palette otherwise.
- `FeatureScaffold(title, icon, statusLine, onBack, content)` — the
  shared placeholder screen every feature currently uses. Once a feature
  is built out for real, stop using this and compose the screen directly
  (it's just scaffolding for the empty state, not meant to be a permanent
  UI primitive).
