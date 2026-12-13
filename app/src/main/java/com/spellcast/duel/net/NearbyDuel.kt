package com.spellcast.duel.net

import com.spellcast.duel.R
import com.spellcast.duel.tr
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Endpoint(val id: String, val name: String)

sealed class LinkState {
    object Idle : LinkState()
    object Advertising : LinkState()
    object Discovering : LinkState()
    data class Authenticating(val endpointId: String, val peerName: String, val digits: String, val accepted: Boolean) : LinkState()
    data class Connected(val endpointId: String, val peerName: String) : LinkState()
    data class Disconnected(val peerName: String) : LinkState()
    data class Failed(val message: String) : LinkState()
}

/**
 * Local duels over Google Nearby Connections (Bluetooth + Wi-Fi, no internet),
 * Strategy.P2P_POINT_TO_POINT. All callbacks arrive on the main thread.
 */
class NearbyDuel(context: Context) {
    private val app = context.applicationContext
    private val client: ConnectionsClient = Nearby.getConnectionsClient(app)
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<LinkState>(LinkState.Idle)
    val state: StateFlow<LinkState> = _state
    private val _endpoints = MutableStateFlow<List<Endpoint>>(emptyList())
    val endpoints: StateFlow<List<Endpoint>> = _endpoints
    private val _peer = MutableStateFlow<NetMsg.Hello?>(null)
    val peer: StateFlow<NetMsg.Hello?> = _peer
    /** Increments every time a duel (re)starts; the UI navigates / resets on change. */
    private val _starts = MutableStateFlow(0)
    val starts: StateFlow<Int> = _starts
    /** The arena of the duel: the host's choice, sent before every Start (-1 = not known yet). */
    private val _arena = MutableStateFlow(-1)
    val arena: StateFlow<Int> = _arena
    /** Host only: the arena to send (set from the host's profile). */
    @Volatile var hostArena = 0
    private val _rttMs = MutableStateFlow(-1)
    val rttMs: StateFlow<Int> = _rttMs

    var isHost = false
        private set
    private var myName = ""
    private var myHello: NetMsg.Hello? = null
    /** This phone's hello (the one sent to the peer). */
    val localHello: NetMsg.Hello? get() = myHello

    /** Whether spell upgrades count in this duel (see [NetMsg.upgradesCount]). */
    val upgradesCount: Boolean
        get() = if (isHost) NetMsg.upgradesCount(myHello, _peer.value) else NetMsg.upgradesCount(_peer.value, myHello)
    private var endpointId: String? = null
    private var lastPeerName: String? = null
    private var reconnecting = false
    private var sentHello = false

    /** Messages for the running duel (main thread). */
    var listener: ((NetMsg) -> Unit)? = null

    // Clock sync (NTP style): offset = remote clock - local clock.
    private var clockOffset = 0L
    private val samples = ArrayDeque<Pair<Long, Long>>() // (rtt, offset)

    private val pingTask = object : Runnable {
        override fun run() {
            if (_state.value is LinkState.Connected) {
                send(NetMsg.Ping(now()))
                main.postDelayed(this, 1000)
            }
        }
    }

    fun now(): Long = SystemClock.elapsedRealtime()

    /** Seconds since the remote peer cast at [remoteTime] (its own clock). */
    fun elapsedSince(remoteTime: Long): Float {
        val local = remoteTime - clockOffset
        val ms = if (samples.isEmpty()) (_rttMs.value.coerceAtLeast(0) / 2).toLong() else now() - local
        return (ms / 1000f).coerceIn(0f, 0.4f)
    }

    val oneWaySeconds: Float get() = (_rttMs.value.coerceAtLeast(0) / 2000f).coerceIn(0f, 0.4f)

    // ------------------------------------------------------------------
    // Lobby
    // ------------------------------------------------------------------

    fun host(hello: NetMsg.Hello) {
        stop()
        isHost = true
        myName = hello.name
        myHello = hello
        startAdvertising()
    }

    fun join(hello: NetMsg.Hello) {
        stop()
        isHost = false
        myName = hello.name
        myHello = hello
        startDiscovery()
    }

    private fun startAdvertising() {
        val options = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        _state.value = LinkState.Advertising
        client.startAdvertising(myName, SERVICE_ID, lifecycle, options)
            .addOnFailureListener { e -> _state.value = LinkState.Failed(describe(e)) }
    }

    private fun startDiscovery() {
        _endpoints.value = emptyList()
        val options = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()
        _state.value = LinkState.Discovering
        client.startDiscovery(SERVICE_ID, discovery, options)
            .addOnFailureListener { e -> _state.value = LinkState.Failed(describe(e)) }
    }

    fun connectTo(endpoint: Endpoint) {
        client.requestConnection(myName, endpoint.id, lifecycle)
            .addOnFailureListener { e ->
                if (_state.value !is LinkState.Connected) _state.value = LinkState.Failed(describe(e))
            }
    }

    fun acceptAuth() {
        val s = _state.value as? LinkState.Authenticating ?: return
        client.acceptConnection(s.endpointId, payloads)
        _state.value = s.copy(accepted = true)
    }

    fun rejectAuth() {
        val s = _state.value as? LinkState.Authenticating ?: return
        client.rejectConnection(s.endpointId)
        if (isHost) _state.value = LinkState.Advertising else startDiscovery()
    }

    /** Try to get the same two wizards back together after a drop. */
    fun reconnect() {
        val peerName = lastPeerName ?: return
        reconnecting = true
        client.stopAllEndpoints()
        client.stopAdvertising()
        client.stopDiscovery()
        endpointId = null
        if (isHost) startAdvertising() else startDiscovery()
        lastPeerName = peerName
    }

    fun stop() {
        main.removeCallbacks(pingTask)
        try {
            if (_state.value is LinkState.Connected) send(NetMsg.Leave)
            client.stopAdvertising()
            client.stopDiscovery()
            client.stopAllEndpoints()
        } catch (_: Throwable) {
        }
        endpointId = null
        reconnecting = false
        sentHello = false
        _peer.value = null
        _endpoints.value = emptyList()
        _rttMs.value = -1
        _arena.value = -1
        samples.clear()
        _state.value = LinkState.Idle
    }

    fun send(msg: NetMsg) {
        val id = endpointId ?: return
        try {
            client.sendPayload(id, Payload.fromBytes(msg.encode()))
        } catch (_: Throwable) {
        }
    }

    /** Host only: start (or restart) the duel on both phones. */
    fun startDuel() {
        if (!isHost) return
        _arena.value = hostArena
        send(NetMsg.ArenaPick(hostArena))
        send(NetMsg.Start)
        _starts.value = _starts.value + 1
    }

    // ------------------------------------------------------------------
    // Callbacks
    // ------------------------------------------------------------------

    private val discovery = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(id: String, info: DiscoveredEndpointInfo) {
            val ep = Endpoint(id, info.endpointName)
            _endpoints.value = _endpoints.value.filter { it.id != id } + ep
            if (reconnecting && info.endpointName == lastPeerName) connectTo(ep)
        }

        override fun onEndpointLost(id: String) {
            _endpoints.value = _endpoints.value.filter { it.id != id }
        }
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(id: String, info: ConnectionInfo) {
            if (reconnecting && info.endpointName == lastPeerName) {
                // Same opponent coming back: no need to confirm the code again.
                client.acceptConnection(id, payloads)
                _state.value = LinkState.Authenticating(id, info.endpointName, info.authenticationDigits, accepted = true)
                return
            }
            _state.value = LinkState.Authenticating(id, info.endpointName, info.authenticationDigits, accepted = false)
        }

        override fun onConnectionResult(id: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                val name = (_state.value as? LinkState.Authenticating)?.peerName ?: lastPeerName ?: "?"
                endpointId = id
                lastPeerName = name
                reconnecting = false
                client.stopAdvertising()
                client.stopDiscovery()
                _state.value = LinkState.Connected(id, name)
                sentHello = true
                myHello?.let { send(it) }
                main.removeCallbacks(pingTask)
                main.post(pingTask)
            } else {
                // Rejected or failed: go back to looking.
                if (isHost) startAdvertising() else startDiscovery()
            }
        }

        override fun onDisconnected(id: String) {
            if (id != endpointId) return
            endpointId = null
            main.removeCallbacks(pingTask)
            _state.value = LinkState.Disconnected(lastPeerName ?: "")
        }
    }

    private val payloads = object : PayloadCallback() {
        override fun onPayloadReceived(id: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val msg = NetMsg.decode(payload.asBytes() ?: return) ?: return
            when (msg) {
                is NetMsg.Ping -> send(NetMsg.Pong(msg.t0, now()))
                is NetMsg.Pong -> onPong(msg)
                is NetMsg.Hello -> {
                    _peer.value = msg
                    if (!sentHello) { sentHello = true; myHello?.let { send(it) } }
                    // Host starts the duel as soon as both sides know each other.
                    if (isHost) main.postDelayed({ if (_state.value is LinkState.Connected) startDuel() }, 600)
                }
                is NetMsg.Start -> _starts.value = _starts.value + 1
                is NetMsg.ArenaPick -> _arena.value = msg.arena
                is NetMsg.Leave -> {
                    endpointId = null
                    main.removeCallbacks(pingTask)
                    _state.value = LinkState.Disconnected(lastPeerName ?: "")
                    listener?.invoke(msg)
                }
                else -> listener?.invoke(msg)
            }
        }

        override fun onPayloadTransferUpdate(id: String, update: PayloadTransferUpdate) = Unit
    }

    private fun onPong(p: NetMsg.Pong) {
        val t3 = now()
        val rtt = t3 - p.t0
        val offset = p.t1 - (p.t0 + t3) / 2
        samples.addLast(rtt to offset)
        while (samples.size > 10) samples.removeFirst()
        // The sample with the smallest round trip gives the most reliable offset.
        val best = samples.minByOrNull { it.first } ?: return
        clockOffset = best.second
        _rttMs.value = samples.map { it.first }.average().toInt()
    }

    private fun describe(e: Exception): String {
        val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
        return when (code) {
            ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING, ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING ->
                tr(R.string.nearbyduel_already_searching_try_again_in_a_mom)
            ConnectionsStatusCodes.MISSING_PERMISSION_ACCESS_FINE_LOCATION, ConnectionsStatusCodes.MISSING_PERMISSION_BLUETOOTH_SCAN,
            ConnectionsStatusCodes.MISSING_PERMISSION_BLUETOOTH_ADVERTISE, ConnectionsStatusCodes.MISSING_PERMISSION_BLUETOOTH_CONNECT,
            ConnectionsStatusCodes.MISSING_PERMISSION_NEARBY_WIFI_DEVICES ->
                tr(R.string.nearbyduel_a_permission_is_missing_allow_the_pe)
            ConnectionsStatusCodes.STATUS_BLUETOOTH_ERROR -> tr(R.string.nearbyduel_bluetooth_error_make_sure_bluetooth)
            ConnectionsStatusCodes.STATUS_RADIO_ERROR -> tr(R.string.nearbyduel_bluetooth_or_wi_fi_is_off_turn_them)
            else -> tr(R.string.nearbyduel_connection_failed_x_make_sure_blueto, code ?: e.javaClass.simpleName)
        }
    }

    companion object {
        const val SERVICE_ID = "com.spellcast.duel.arena"
        val STRATEGY: Strategy = Strategy.P2P_POINT_TO_POINT
        const val PROTOCOL_VERSION = 6
    }
}
