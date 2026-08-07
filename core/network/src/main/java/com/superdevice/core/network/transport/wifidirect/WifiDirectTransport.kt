package com.superdevice.core.network.transport.wifidirect

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.superdevice.core.common.di.ApplicationScope
import com.superdevice.core.network.model.ConnectionState
import com.superdevice.core.network.model.DiscoveredPeer
import com.superdevice.core.network.model.TransportType
import com.superdevice.core.network.transport.PeerTransport
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.TimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Real [PeerTransport] implementation backed by Android's `WifiP2pManager`
 * for discovery/connection setup, and a plain length-prefixed TCP socket
 * (see [SocketFrameIo]) for the actual data path once a Wi-Fi Direct
 * group is formed.
 *
 * ## Why a raw socket instead of WebRTC here
 * Wi-Fi Direct already gives two devices a private, ad-hoc IP link once
 * a group forms (one device becomes the group owner / gateway, typically
 * at 192.168.49.1). A TCP socket over that link is simpler and lower
 * overhead than standing up an ICE/DTLS/SRTP stack for traffic that
 * never needs to traverse NAT in the first place. WebRTC still has a
 * place in this app -- screen mirroring wants its adaptive bitrate video
 * codec pipeline -- but that's a separate data channel layered on top of
 * (or alongside) this same Wi-Fi Direct link, not a replacement for it.
 *
 * ## Threading / lifecycle
 * `WifiP2pManager` callbacks arrive on whatever looper `initialize()` was
 * given (here, the main looper, which the API requires). Socket I/O
 * itself runs on [applicationScope] with [Dispatchers.IO]. This class is
 * a Hilt `@Singleton` and is not designed to be torn down mid-process --
 * call [disconnect] to end a session, not to dispose the object.
 *
 * ## Known gaps (see core/network/README.md)
 * - No encryption is layered on the socket yet. The pairing handshake in
 *   `core:security` already derives a per-peer session key -- wiring
 *   `AesGcmCipher` around every frame here is the next step before this
 *   carries anything sensitive (clipboard contents, file bytes).
 * - No reconnect/retry logic if the P2P group drops mid-transfer.
 * - Only one concurrent peer connection is supported (one socket, one
 *   group). Multi-device fan-out would need one instance/group per peer.
 */
@Singleton
class WifiDirectTransport @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : PeerTransport {

    override val transportName: String = "Wi-Fi Direct"

    private val manager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private val channel: WifiP2pManager.Channel? =
        manager?.initialize(context, context.mainLooper, null)

    private val discoveredPeersFlow = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    private val connectionStateFlow = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    private val incomingFramesFlow = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)

    /** Keyed by MAC address (what `DiscoveredPeer.deviceId` is set to for this transport) -- needed because `connect()` requires the full `WifiP2pDevice`, not just its address. */
    private var lastKnownDevices: Map<String, WifiP2pDevice> = emptyMap()
    private var connectingToPeer: DiscoveredPeer? = null
    private var pendingConnection: CompletableDeferred<Result<Unit>>? = null

    private var clientSocket: Socket? = null
    private var serverSocket: ServerSocket? = null
    private var readLoopJob: Job? = null
    private val writeMutex = Mutex()
    private var receiverRegistered = false

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> refreshPeerList()
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> handleConnectionChanged()
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> handleStateChanged(intent)
            }
        }
    }

    override fun observeDiscoveredPeers(): Flow<List<DiscoveredPeer>> = discoveredPeersFlow.asStateFlow()

    override fun observeConnectionState(): Flow<ConnectionState> = connectionStateFlow.asStateFlow()

    override fun receive(): Flow<ByteArray> = incomingFramesFlow.asSharedFlow()

    override suspend fun startDiscovery() {
        val manager = manager
        val channel = channel
        if (manager == null || channel == null) {
            connectionStateFlow.value = ConnectionState.Failed(null, "Wi-Fi Direct is not supported on this device")
            return
        }
        if (!hasRequiredPermissions()) {
            connectionStateFlow.value = ConnectionState.Failed(null, "Missing Wi-Fi Direct discovery permission")
            return
        }

        ensureReceiverRegistered()
        connectionStateFlow.value = ConnectionState.Discovering

        val accepted = suspendCancellableCoroutine<Boolean> { cont ->
            manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onFailure(reasonCode: Int) {
                    if (cont.isActive) cont.resume(false)
                }
            })
        }

        if (!accepted) {
            connectionStateFlow.value = ConnectionState.Failed(null, "System rejected the discovery request")
        }
        // Peer results arrive asynchronously via WIFI_P2P_PEERS_CHANGED_ACTION -> refreshPeerList().
    }

    override suspend fun stopDiscovery() {
        channel?.let { manager?.stopPeerDiscovery(it, null) }
        if (connectionStateFlow.value is ConnectionState.Discovering) {
            connectionStateFlow.value = ConnectionState.Idle
        }
    }

    override suspend fun connect(peer: DiscoveredPeer): Result<Unit> {
        val manager = manager
        val channel = channel
        if (manager == null || channel == null) {
            return Result.failure(IllegalStateException("Wi-Fi Direct is not supported on this device"))
        }
        if (!hasRequiredPermissions()) {
            connectionStateFlow.value = ConnectionState.Failed(peer, "Missing Wi-Fi Direct permission")
            return Result.failure(SecurityException("Missing Wi-Fi Direct permission"))
        }
        val device = lastKnownDevices[peer.deviceId]
            ?: return Result.failure(IllegalStateException("Peer not seen in the most recent discovery — call startDiscovery() again"))

        connectionStateFlow.value = ConnectionState.Connecting(peer)
        connectingToPeer = peer

        val config = WifiP2pConfig().apply { deviceAddress = device.deviceAddress }
        val requestAccepted = suspendCancellableCoroutine<Boolean> { cont ->
            manager.connect(channel, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onFailure(reasonCode: Int) {
                    if (cont.isActive) cont.resume(false)
                }
            })
        }

        if (!requestAccepted) {
            connectionStateFlow.value = ConnectionState.Failed(peer, "System rejected the connection request")
            return Result.failure(IOException("WifiP2pManager.connect() request was rejected"))
        }

        // The system now negotiates the actual P2P group asynchronously; we
        // find out it's ready via WIFI_P2P_CONNECTION_CHANGED_ACTION, handled
        // in handleConnectionChanged() below, which completes this deferred.
        val deferred = CompletableDeferred<Result<Unit>>()
        pendingConnection = deferred

        val result = withTimeoutOrNull(CONNECTION_TIMEOUT_MS) { deferred.await() }
        if (result == null) {
            pendingConnection = null
            connectionStateFlow.value = ConnectionState.Failed(peer, "Timed out waiting for the Wi-Fi Direct group to form")
            return Result.failure(TimeoutException("Timed out waiting for Wi-Fi Direct connection"))
        }
        return result
    }

    override suspend fun disconnect() {
        readLoopJob?.cancel()
        readLoopJob = null
        runCatching { clientSocket?.close() }
        runCatching { serverSocket?.close() }
        clientSocket = null
        serverSocket = null

        channel?.let { manager?.removeGroup(it, null) }
        connectionStateFlow.value = ConnectionState.Disconnected
        connectingToPeer = null
    }

    override suspend fun send(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        val socket = clientSocket
            ?: return@withContext Result.failure(IllegalStateException("Not connected"))
        writeMutex.withLock {
            runCatching {
                SocketFrameIo.writeFrame(socket.getOutputStream(), bytes)
            }
        }
    }

    // ---- Broadcast-driven internals ----

    private fun ensureReceiverRegistered() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(context, broadcastReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    private fun handleStateChanged(intent: Intent) {
        val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
        if (state == WifiP2pManager.WIFI_P2P_STATE_DISABLED) {
            connectionStateFlow.value = ConnectionState.Failed(null, "Wi-Fi is turned off")
        }
    }

    private fun refreshPeerList() {
        val manager = manager ?: return
        val channel = channel ?: return
        if (!hasRequiredPermissions()) return

        manager.requestPeers(channel) { peerList ->
            lastKnownDevices = peerList.deviceList.associateBy { it.deviceAddress }
            discoveredPeersFlow.value = peerList.deviceList.map { device ->
                DiscoveredPeer(
                    deviceId = device.deviceAddress,
                    displayName = device.deviceName,
                    transport = TransportType.WIFI_DIRECT,
                    // Wi-Fi Direct doesn't expose RSSI per-peer through this API.
                    signalStrengthDbm = null,
                    // Trust status is a core:database concern this module
                    // deliberately doesn't depend on -- the feature layer
                    // (e.g. feature:pairing / a future feature:filetransfer)
                    // should cross-reference deviceId against TrustedDeviceDao.
                    isAlreadyTrusted = false,
                )
            }
        }
    }

    private fun handleConnectionChanged() {
        val manager = manager ?: return
        val channel = channel ?: return

        manager.requestConnectionInfo(channel) { info: WifiP2pInfo ->
            if (!info.groupFormed) {
                connectionStateFlow.value = ConnectionState.Disconnected
                return@requestConnectionInfo
            }

            applicationScope.launch(Dispatchers.IO) {
                val peer = connectingToPeer
                val result = runCatching { establishSocket(info) }
                if (result.isSuccess) {
                    startReadLoop()
                    connectionStateFlow.value = ConnectionState.Connected(
                        peer ?: DiscoveredPeer("unknown", info.groupOwnerAddress?.hostAddress ?: "peer", TransportType.WIFI_DIRECT),
                        sessionId = UUID.randomUUID().toString(),
                    )
                } else {
                    val error = result.exceptionOrNull()
                    connectionStateFlow.value = ConnectionState.Failed(peer, error?.message ?: "Failed to open the Wi-Fi Direct socket")
                }
                pendingConnection?.complete(result.map {})
                pendingConnection = null
            }
        }
    }

    /** Runs on Dispatchers.IO -- both branches (ServerSocket.accept / Socket.connect) block. */
    private fun establishSocket(info: WifiP2pInfo) {
        if (info.isGroupOwner) {
            val server = ServerSocket(SOCKET_PORT)
            serverSocket = server
            clientSocket = server.accept() // blocks until the peer connects in
        } else {
            val address = info.groupOwnerAddress
                ?: throw IOException("Wi-Fi Direct group formed but no group owner address was provided")
            val socket = Socket()
            socket.connect(InetSocketAddress(address, SOCKET_PORT), SOCKET_CONNECT_TIMEOUT_MS)
            clientSocket = socket
        }
    }

    private fun startReadLoop() {
        readLoopJob?.cancel()
        readLoopJob = applicationScope.launch(Dispatchers.IO) {
            val socket = clientSocket ?: return@launch
            try {
                val input = socket.getInputStream()
                while (isActive) {
                    val frame = SocketFrameIo.readFrame(input)
                    incomingFramesFlow.emit(frame)
                }
            } catch (e: IOException) {
                connectionStateFlow.value = ConnectionState.Disconnected
            }
        }
    }

    private fun hasRequiredPermissions(): Boolean {
        val hasNearbyWifiDevices = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Not required pre-API 33.
        }
        val hasFineLocation = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Superseded by NEARBY_WIFI_DEVICES on API 31+.
        }
        return hasNearbyWifiDevices && hasFineLocation
    }

    private companion object {
        /** Arbitrary fixed port for the app's own socket on top of the P2P link; doesn't need to be a well-known port since it's a private ad-hoc network. */
        const val SOCKET_PORT = 8988
        const val SOCKET_CONNECT_TIMEOUT_MS = 15_000
        const val CONNECTION_TIMEOUT_MS = 30_000L
    }
}
