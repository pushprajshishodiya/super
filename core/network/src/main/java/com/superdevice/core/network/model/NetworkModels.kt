package com.superdevice.core.network.model

/** A device found via BLE/Wi-Fi Direct/mDNS discovery, not yet paired. */
data class DiscoveredPeer(
    val deviceId: String,
    val displayName: String,
    val transport: TransportType,
    val signalStrengthDbm: Int? = null,
    val isAlreadyTrusted: Boolean = false,
)

enum class TransportType {
    BLUETOOTH_LE,
    WIFI_DIRECT,
    LAN_MDNS,
    NEARBY_CONNECTIONS,
}

sealed interface ConnectionState {
    data object Idle : ConnectionState
    data object Discovering : ConnectionState
    data class Connecting(val peer: DiscoveredPeer) : ConnectionState
    data class Connected(val peer: DiscoveredPeer, val sessionId: String) : ConnectionState
    data class Failed(val peer: DiscoveredPeer?, val reason: String) : ConnectionState
    data object Disconnected : ConnectionState
}
