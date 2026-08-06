package com.superdevice.core.network.transport

import com.superdevice.core.network.model.ConnectionState
import com.superdevice.core.network.model.DiscoveredPeer
import kotlinx.coroutines.flow.Flow

/**
 * Common contract for every discovery/transport backend (BLE, Wi-Fi Direct,
 * LAN mDNS, Nearby Connections). Feature modules (pairing, file transfer,
 * screen mirroring, ...) talk to this interface, never to a concrete
 * transport, so swapping BLE for Nearby Connections later doesn't ripple
 * outward.
 *
 * All methods are safe to call even when the underlying radio/permission
 * isn't available: implementations should emit ConnectionState.Failed with
 * a clear reason rather than throwing, so features can render a graceful
 * "unavailable on this device" state per the compliance requirements.
 */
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
