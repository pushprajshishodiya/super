# core:network

Defines the transport-agnostic contract (`PeerTransport`) that every
discovery/connection backend implements: Bluetooth LE, Wi-Fi Direct, LAN
mDNS, and Nearby Connections. Feature modules depend only on this
interface via Hilt qualifiers, never on a concrete backend.

## What's real vs. stubbed right now

- **Real: `WifiDirectTransport`** (`transport/wifidirect/`). Backed by
  Android's `WifiP2pManager` for discovery and group formation, plus a
  length-prefixed TCP socket (`SocketFrameIo`) for the actual data path
  once a group forms. See its class KDoc for the design rationale and
  known gaps (notably: no encryption layered on the socket yet -- the
  session key `core:security`'s pairing handshake derives isn't wired in
  here). `SocketFrameIoTest` exercises the framing over real loopback TCP
  sockets, including short-read and mid-frame-disconnect handling.
- **Real**: the interface shape, the Hilt bindings, the `ConnectionState`/
  `DiscoveredPeer` models, qualifiers for selecting a specific transport.
- **Stubbed (TODO)**: `BluetoothLeTransport`, `LanMdnsTransport`,
  `NearbyConnectionsTransport` in `transport/TransportBackends.kt`. Each
  currently emits `ConnectionState.Discovering` then a
  `Failed("not yet implemented")` state so UI built against this module
  renders correctly without a real connection.
- **Not yet added**: a WebRTC peer connection dependency. Screen mirroring
  and remote control will need a `PeerConnectionFactory`-based data/video
  channel -- likely layered on top of the Wi-Fi Direct link
  `WifiDirectTransport` already establishes, rather than routing through
  ICE/STUN for a connection that's already local. Recommend
  `io.github.webrtc-sdk:android` -- add it here once that feature is
  implemented for real, rather than pinning an unused native dependency
  into every build now.

## `WifiDirectTransport` implementation notes

- **Permissions**: checks `NEARBY_WIFI_DEVICES` (API 33+) or
  `ACCESS_FINE_LOCATION` (below API 31) before calling `discoverPeers`/
  `requestPeers`, and fails gracefully with `ConnectionState.Failed`
  rather than letting the system throw a `SecurityException`.
- **Discovery**: `WIFI_P2P_PEERS_CHANGED_ACTION` broadcasts drive
  `requestPeers()`; results map into `DiscoveredPeer.deviceId` = the
  peer's Wi-Fi Direct MAC address, which `connect()` later needs to look
  the `WifiP2pDevice` back up.
- **Connection**: `connect()` suspends until either the P2P group
  actually forms (via `WIFI_P2P_CONNECTION_CHANGED_ACTION` ->
  `requestConnectionInfo`) and a socket is opened, or a 30s timeout
  elapses. Group owner vs. client role determines `ServerSocket.accept()`
  vs. `Socket.connect()` on a fixed local port (8988).
- **Data path**: `send()`/`receive()` frame every payload with a 4-byte
  length prefix (`SocketFrameIo`) so TCP's byte-stream nature doesn't
  fragment or coalesce logical messages.
- **What's still missing before this should carry real user data**:
  encryption (wire `AesGcmCipher` + the pairing session key around every
  frame), reconnect/retry if the P2P link drops mid-transfer, and
  multi-peer support (currently one socket/group at a time).

## Next implementation steps (suggested order)

1. ~~`WifiDirectTransport`~~ -- **done**, see above.
2. Layer encryption onto `WifiDirectTransport`'s socket using the session
   key from a completed `core:security` pairing handshake.
3. `BluetoothLeTransport` -- backs pairing discovery + presence detection.
4. `LanMdnsTransport` -- backs same-Wi-Fi discovery, useful as a pairing
   fallback when BLE/Wi-Fi Direct are flaky on a given OEM skin.
5. `NearbyConnectionsTransport` -- last resort fallback.
