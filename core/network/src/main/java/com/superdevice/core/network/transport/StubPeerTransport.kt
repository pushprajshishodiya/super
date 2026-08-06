package com.superdevice.core.network.transport

import com.superdevice.core.network.model.ConnectionState
import com.superdevice.core.network.model.DiscoveredPeer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Scaffold base for a [PeerTransport]. Real radio/API integration
 * (BluetoothLeScanner, WifiP2pManager, NsdManager, Nearby Connections
 * client, ...) is intentionally left as TODOs — this establishes the
 * shape every backend follows and lets the UI layer be built and
 * previewed against realistic state flows before the radios are wired in.
 */
abstract class StubPeerTransport(override val transportName: String) : PeerTransport {

    protected val discoveredPeersFlow = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    protected val connectionStateFlow = MutableStateFlow<ConnectionState>(ConnectionState.Idle)

    override fun observeDiscoveredPeers(): Flow<List<DiscoveredPeer>> = discoveredPeersFlow.asStateFlow()

    override fun observeConnectionState(): Flow<ConnectionState> = connectionStateFlow.asStateFlow()

    override suspend fun startDiscovery() {
        connectionStateFlow.value = ConnectionState.Discovering
        // TODO: start the platform-specific scan/discovery API for this transport.
    }

    override suspend fun stopDiscovery() {
        connectionStateFlow.value = ConnectionState.Idle
        // TODO: stop the platform-specific scan/discovery API for this transport.
    }

    override suspend fun connect(peer: DiscoveredPeer): Result<Unit> {
        connectionStateFlow.value = ConnectionState.Connecting(peer)
        // TODO: perform the real handshake, then derive a session key via
        // core:security's AesGcmCipher before flipping to Connected.
        connectionStateFlow.value = ConnectionState.Failed(
            peer,
            "$transportName transport not yet implemented",
        )
        return Result.failure(NotImplementedError("$transportName.connect() not yet implemented"))
    }

    override suspend fun disconnect() {
        connectionStateFlow.value = ConnectionState.Disconnected
    }

    override suspend fun send(bytes: ByteArray): Result<Unit> =
        Result.failure(NotImplementedError("$transportName.send() not yet implemented"))

    override fun receive(): Flow<ByteArray> = emptyFlow()
}
