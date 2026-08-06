# core:network

Defines the transport-agnostic contract (`PeerTransport`) that every
discovery/connection backend implements: Bluetooth LE, Wi-Fi Direct, LAN
mDNS, and Nearby Connections. Feature modules depend only on this
interface via Hilt qualifiers, never on a concrete backend.

## What's real vs. stubbed right now

- **Real**: the interface shape, the Hilt bindings, the `ConnectionState`/
  `DiscoveredPeer` models, qualifiers for selecting a specific transport.
- **Stubbed (TODO)**: the actual radio calls inside each `*Transport`
  class in `transport/TransportBackends.kt`. Each currently emits
  `ConnectionState.Discovering` then a `Failed("not yet implemented")`
  state so UI built against this module renders correctly without a real
  connection.
- **Not yet added**: a WebRTC peer connection dependency. Screen mirroring
  and remote control will need a `PeerConnectionFactory`-based data/video
  channel layered on top of whichever `PeerTransport` is used for
  signaling. Recommend `io.github.webrtc-sdk:android` — add it here once
  that feature is implemented for real, rather than pinning an unused
  native dependency into every build now.

## Next implementation steps (suggested order)

1. `WifiDirectTransport` — highest payoff, backs file transfer + screen
   mirroring + shared camera.
2. `BluetoothLeTransport` — backs pairing discovery + presence detection.
3. `LanMdnsTransport` — backs same-Wi-Fi discovery, useful as a pairing
   fallback when BLE/Wi-Fi Direct are flaky on a given OEM skin.
4. `NearbyConnectionsTransport` — last resort fallback.
