package com.spellcast.duel.net

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Endpoint(val id: String, val name: String)

sealed class LinkState {
    object Idle : LinkState()
    object Advertising : LinkState()
    object Discovering : LinkState()
    data class Authenticating(val endpointId: String, val peerName: String, val digits: String, val accepted: Boolean) : LinkState()
    data class Connected(val endpointId: String, val peerName: String) : LinkState()
    /** [left]: the other player exited on purpose (no point reconnecting). */
    data class Disconnected(val peerName: String, val left: Boolean = false) : LinkState()
    data class Failed(val message: String) : LinkState()
}

/**
 * A duel between two devices, whatever carries it (Nearby on a phone, the internet everywhere):
 * the hello, clock sync, the reliable channel, heartbeats, and coming back after a drop. A
 * subclass only finds the other side and moves bytes; it calls [linkUp], [linkFailed],
 * [linkDown] and [onBytes]. Everything runs on the main thread.
 */
abstract class DuelLink {
    protected val main = Handler(Looper.getMainLooper())

    // What carries the duel:
    /** Host: be found by others (or by the same guest again when [reconnecting]). */
    protected abstract fun openArena()
    /** Guest: look for the host (the same one again when [reconnecting]). */
    protected abstract fun findArena()
    /** Stops looking and being found; a running link stays. */
    protected abstract fun stopSearch()
    /** Closes every link. */
    protected abstract fun closeLinks()
    protected abstract fun transmit(bytes: ByteArray)
    /** The latest state of something: may be lost, never waits. */
    protected open fun transmitFast(bytes: ByteArray) = transmit(bytes)
    abstract fun connectTo(endpoint: Endpoint)
    abstract fun acceptAuth()
    abstract fun rejectAuth()
    /** How long a silent link counts as alive. */
    protected open val heartbeatMs: Long get() = HEARTBEAT_TIMEOUT_MS
    /** How long a dropped duel keeps trying to come back. */
    protected open val reconnectWindowMs: Long get() = RECONNECT_WINDOW_MS

    protected val _state = MutableStateFlow<LinkState>(LinkState.Idle)
    val state: StateFlow<LinkState> = _state
    protected val _endpoints = MutableStateFlow<List<Endpoint>>(emptyList())
    val endpoints: StateFlow<List<Endpoint>> = _endpoints
    private val _peer = MutableStateFlow<NetMsg.Hello?>(null)
    val peer: StateFlow<NetMsg.Hello?> = _peer
    /** Increments every time a duel (re)starts; the UI navigates / resets on change. */
    private val _starts = MutableStateFlow(0)
    val starts: StateFlow<Int> = _starts
    /** The running round, as messages carry it. */
    val round: Int get() = _starts.value and 0xFF
    /** The arena of the duel: the host's choice, sent before every Start (-1 = not known yet). */
    private val _arena = MutableStateFlow(-1)
    val arena: StateFlow<Int> = _arena
    /** Host only: the arena to send (set from the host's profile). */
    @Volatile var hostArena = 0
    private val _rttMs = MutableStateFlow(-1)
    val rttMs: StateFlow<Int> = _rttMs
    /** How the other side is reached over the internet, or null (side by side, or not known yet). */
    protected val _way = MutableStateFlow<NetWay?>(null)
    val way: StateFlow<NetWay?> = _way
    /** While an automatic reconnect runs: when it gives up ([now] ms); 0 when none runs. */
    private val _reconnectUntil = MutableStateFlow(0L)
    val reconnectUntil: StateFlow<Long> = _reconnectUntil
    /** Increments when a dropped duel is back on (the duel goes on where it was, it does not restart). */
    private val _resumes = MutableStateFlow(0)
    val resumes: StateFlow<Int> = _resumes
    /** Set by the duel screen while a duel runs: a drop then reconnects by itself and the duel resumes. */
    @Volatile var inDuel = false
    /** True from a drop in a duel until the link is back: the next hello resumes instead of starting over. */
    private var resumeDuel = false
    private var lastHeard = 0L
    private var stateSeq = 0
    private var lastState = -1
    /** Guest: when the host's countdown began, on the host's clock (0 = not told). */
    private var startAt = 0

    var isHost = false
        private set
    protected var myName = ""
        private set
    private var myHello: NetMsg.Hello? = null
    /** This phone's hello (the one sent to the peer). */
    val localHello: NetMsg.Hello? get() = myHello

    /** Whether spell upgrades count in this duel (see [NetMsg.upgradesCount]). */
    val upgradesCount: Boolean
        get() = if (isHost) NetMsg.upgradesCount(myHello, _peer.value) else NetMsg.upgradesCount(_peer.value, myHello)
    /** The other side's id while linked. */
    protected var endpointId: String? = null
        private set
    protected var lastPeerName: String? = null
        private set
    protected var reconnecting = false
        private set
    private var sentHello = false

    /** Messages for the running duel (main thread). */
    var listener: ((NetMsg) -> Unit)? = null

    // Clock sync (NTP style): offset = remote clock - local clock.
    private var clockOffset = 0L
    private val samples = ArrayDeque<Pair<Long, Long>>() // (rtt, offset)

    /** The reliable ordered channel for game messages (one per lobby session; it survives reconnects). */
    private var rel: ReliableLink? = null
    /** Whether the peer's version speaks [ReliableLink] (protocol 7+); older peers get plain messages. */
    private val peerReliable: Boolean get() = (_peer.value?.version ?: 0) >= 7

    private val relTask = object : Runnable {
        override fun run() {
            rel?.let { it.tick(); NetStats.queued(it.pending) }
            if (_state.value is LinkState.Connected) main.postDelayed(this, 80)
        }
    }

    private fun newLink() {
        rel = ReliableLink(sendRaw = ::sendRaw, deliver = { b -> NetMsg.decode(b)?.let { handle(it) } }, clock = ::now)
            .also { NetLog.log("rel", "new link epoch=${it.epoch}") }
    }

    private val pingTask = object : Runnable {
        override fun run() {
            if (_state.value is LinkState.Connected) {
                if (now() - lastHeard > heartbeatMs) {
                    // It can take a long time to notice a dead link: hang up and reconnect now.
                    NetLog.log("link", "heartbeat timeout (${now() - lastHeard} ms silent)")
                    runCatching { closeLinks() }
                    lost()
                    return
                }
                sendFast(NetMsg.Ping(now()))
                // Quickly at first: the clocks should agree before the duel starts.
                main.postDelayed(this, if (++pings < 10) 120 else 1000)
            }
        }
    }

    private var pings = 0

    fun now(): Long = SystemClock.elapsedRealtime()
    /** This moment for a message, on this phone's clock (see [elapsedSince]). */
    fun stamp(): Int = now().toInt()

    protected fun setState(s: LinkState) {
        if (s != _state.value) NetLog.log("state", s.toString())
        _state.value = s
    }

    /** Seconds since the remote peer cast at [remoteTime] (its own clock). */
    fun elapsedSince(remoteTime: Int): Float {
        if (samples.isEmpty()) return 0f
        // Whole milliseconds that wrap around together.
        val ms = now().toInt() - (remoteTime - clockOffset.toInt())
        return (ms / 1000f).coerceIn(0f, 5f)
    }

    /** Guest: how long ago the host's countdown began. */
    val startedAgo: Float get() = if (isHost || startAt == 0) 0f else elapsedSince(startAt).coerceAtMost(1f)

    // ------------------------------------------------------------------
    // Lobby
    // ------------------------------------------------------------------

    fun host(hello: NetMsg.Hello) {
        stop()
        NetLog.log("lobby", "host protocol=$PROTOCOL_VERSION build=${hello.appVersion}")
        newLink()
        isHost = true
        myName = hello.name
        myHello = hello
        openArena()
    }

    fun join(hello: NetMsg.Hello) {
        stop()
        NetLog.log("lobby", "join protocol=$PROTOCOL_VERSION build=${hello.appVersion}")
        newLink()
        isHost = false
        myName = hello.name
        myHello = hello
        findArena()
    }

    /** The link dropped (not a goodbye): in a duel, try to get it back for [reconnectWindowMs]. */
    private fun lost() {
        endpointId = null
        _way.value = null
        main.removeCallbacks(pingTask)
        main.removeCallbacks(relTask)
        setState(LinkState.Disconnected(lastPeerName ?: ""))
        if (inDuel && lastPeerName != null) autoReconnect()
    }

    /** Reconnects by itself, retrying every few seconds, and gives up after [reconnectWindowMs]. */
    fun autoReconnect() {
        if (lastPeerName == null) return
        resumeDuel = inDuel
        _reconnectUntil.value = now() + reconnectWindowMs
        NetLog.log("link", "auto reconnect for ${reconnectWindowMs / 1000} s")
        reconnect()
        main.removeCallbacks(retryTask)
        main.postDelayed(retryTask, RETRY_MS)
    }

    private val retryTask = object : Runnable {
        override fun run() {
            val until = _reconnectUntil.value
            if (until == 0L) return
            val st = _state.value
            if (st is LinkState.Connected) return
            if (now() >= until) {
                NetLog.log("link", "auto reconnect gave up")
                _reconnectUntil.value = 0L
                runCatching { stopSearch() }
                reconnecting = false
                setState(LinkState.Disconnected(lastPeerName ?: ""))
                return
            }
            // A failure (radio off, busy): start the search afresh; a search or handshake in progress is left alone.
            if (st is LinkState.Failed || st is LinkState.Disconnected) reconnect()
            main.postDelayed(this, RETRY_MS)
        }
    }

    /** Try to get the same two wizards back together after a drop. */
    fun reconnect() {
        val peerName = lastPeerName ?: return
        NetLog.log("link", "reconnect as ${if (isHost) "host" else "guest"}")
        reconnecting = true
        closeLinks()
        stopSearch()
        endpointId = null
        if (isHost) openArena() else findArena()
        lastPeerName = peerName
    }

    open fun stop() {
        main.removeCallbacks(pingTask)
        main.removeCallbacks(relTask)
        main.removeCallbacks(retryTask)
        _reconnectUntil.value = 0L
        resumeDuel = false
        inDuel = false
        lastState = -1
        startAt = 0
        try {
            if (_state.value is LinkState.Connected) send(NetMsg.Leave)
            stopSearch()
            closeLinks()
        } catch (_: Throwable) {
        }
        endpointId = null
        reconnecting = false
        sentHello = false
        _peer.value = null
        _endpoints.value = emptyList()
        _rttMs.value = -1
        _way.value = null
        _arena.value = -1
        samples.clear()
        setState(LinkState.Idle)
    }

    /**
     * Game messages go through the reliable channel (numbered, acked, resent, in order); the handshake,
     * clock pings and the goodbye travel plain, as do all messages to a peer on an older version.
     */
    fun send(msg: NetMsg) {
        val link = rel
        val plain = msg is NetMsg.Hello || msg is NetMsg.Ping || msg is NetMsg.Pong || msg is NetMsg.Leave
        if (link != null && !plain && peerReliable) link.send(msg.encode()) else sendRaw(msg.encode())
    }

    /** The latest of something that is sent again and again: may be lost, never waits. */
    fun sendFast(msg: NetMsg) = sendRaw(msg.encode(), fast = true)

    private fun sendRaw(bytes: ByteArray) = sendRaw(bytes, fast = false)

    private fun sendRaw(bytes: ByteArray, fast: Boolean) {
        if (endpointId == null) return
        com.spellcast.duel.diag.NetShaper.send {
            try {
                if (fast) transmitFast(bytes) else transmit(bytes)
            } catch (t: Throwable) {
                NetLog.log("error", "send: ${t::class.simpleName}")
            }
        }
    }

    /** This phone's own wizard (see [NetMsg.State]); null = not changed. */
    fun sendState(hp: Float?, impacts: Int, mana: Float?, over: Int) {
        stateSeq = (stateSeq + 1) and 0xFFFF
        sendFast(NetMsg.State(round, stateSeq, hp, impacts, mana, over))
    }

    /** Host only: start (or restart) the duel on both phones. */
    fun startDuel() {
        if (!isHost) return
        _arena.value = hostArena
        lastState = -1
        send(NetMsg.ArenaPick(hostArena))
        send(NetMsg.Start(stamp()))
        _starts.value = _starts.value + 1
    }

    // ------------------------------------------------------------------
    // From what carries the duel
    // ------------------------------------------------------------------

    /** Both sides agreed: the link to [name] is up. */
    protected fun linkUp(id: String, name: String) {
        endpointId = id
        lastPeerName = name
        reconnecting = false
        lastHeard = now()
        main.removeCallbacks(retryTask)
        _reconnectUntil.value = 0L
        stopSearch()
        setState(LinkState.Connected(id, name))
        sentHello = true
        myHello?.let { send(it) }
        pings = 0
        main.removeCallbacks(pingTask)
        main.post(pingTask)
        main.removeCallbacks(relTask)
        main.post(relTask)
    }

    /** Rejected or failed: go back to looking. */
    protected fun linkFailed(why: String) {
        NetLog.log("link", "connection result $why")
        if (isHost) openArena() else findArena()
    }

    /** The link to [id] is gone. */
    protected fun linkDown(id: String) {
        if (id != endpointId) return
        NetLog.log("link", "disconnected")
        lost()
    }

    protected fun onBytes(bytes: ByteArray) {
        lastHeard = now()
        if (rel?.receive(bytes) == true) return
        handle(NetMsg.decode(bytes) ?: return)
    }

    private fun handle(msg: NetMsg) {
        when (msg) {
            is NetMsg.Ping -> sendFast(NetMsg.Pong(msg.t0, now()))
            is NetMsg.Pong -> onPong(msg)
            is NetMsg.Hello -> {
                NetLog.log("hello", "peer protocol=${msg.version} build=${msg.appVersion} fair=${msg.fairPlay}")
                _peer.value = msg
                if (!sentHello) { sentHello = true; myHello?.let { send(it) } }
                // After a reconnect: whatever the other phone missed goes again now.
                rel?.resendAll()
                if (resumeDuel && peerReliable) {
                    // Back after a drop in a duel: carry on where it was.
                    resumeDuel = false
                    NetLog.log("link", "duel resumed")
                    _resumes.value = _resumes.value + 1
                } else if (isHost) {
                    // Host starts the duel as soon as both sides know each other.
                    main.postDelayed({ if (_state.value is LinkState.Connected) startDuel() }, 600)
                }
            }
            is NetMsg.Start -> { startAt = msg.at; lastState = -1; _starts.value = _starts.value + 1 }
            is NetMsg.State -> {
                // Only the newest of the running round counts.
                if (msg.round != round) return
                if (lastState >= 0 && ((msg.seq - lastState) and 0xFFFF).let { it == 0 || it > 0x7FFF }) return
                lastState = msg.seq
                listener?.invoke(msg)
            }
            is NetMsg.ArenaPick -> _arena.value = msg.arena
            is NetMsg.Leave -> {
                NetLog.log("link", "peer left")
                endpointId = null
                main.removeCallbacks(pingTask)
                main.removeCallbacks(retryTask)
                _reconnectUntil.value = 0L
                resumeDuel = false
                setState(LinkState.Disconnected(lastPeerName ?: "", left = true))
                listener?.invoke(msg)
            }
            else -> listener?.invoke(msg)
        }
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

    companion object {
        /** 8: each phone keeps its own wizard, shared clock, direct connections (both must have it). */
        const val PROTOCOL_VERSION = 8
        const val HEARTBEAT_TIMEOUT_MS = 5000L
        const val RECONNECT_WINDOW_MS = 15_000L
        const val RETRY_MS = 4000L
    }
}
