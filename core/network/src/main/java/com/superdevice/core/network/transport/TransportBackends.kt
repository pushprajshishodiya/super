package com.superdevice.core.network.transport

import javax.inject.Inject

/** Backs BLE peer discovery + the "Nearby Presence Detection" feature. */
class BluetoothLeTransport @Inject constructor() : StubPeerTransport("Bluetooth LE") {
    // TODO: BluetoothLeScanner for discovery, GATT server/client for
    // pairing handshake + low-bandwidth signaling (e.g. clipboard pings).
}

/** Backs high-throughput local transfer: file transfer, screen mirroring. */
class WifiDirectTransport @Inject constructor() : StubPeerTransport("Wi-Fi Direct") {
    // TODO: WifiP2pManager for discovery + group formation, then a raw
    // socket (or WebRTC data channel over the P2P link) for the payload.
}

/** Backs LAN discovery for devices already on the same trusted Wi-Fi network. */
class LanMdnsTransport @Inject constructor() : StubPeerTransport("LAN (mDNS)") {
    // TODO: NsdManager service registration/discovery (_superdevice._tcp).
}

/** Cross-platform fallback discovery/transport via Google Play services. */
class NearbyConnectionsTransport @Inject constructor() : StubPeerTransport("Nearby Connections") {
    // TODO: com.google.android.gms.nearby.connection.ConnectionsClient,
    // useful as a fallback when Wi-Fi Direct/BLE aren't cooperating across
    // OEM skins (Realme UI / ColorOS / One UI have historically diverged
    // in Wi-Fi Direct reliability).
}
