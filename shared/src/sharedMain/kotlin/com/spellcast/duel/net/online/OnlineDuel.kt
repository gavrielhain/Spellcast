package com.spellcast.duel.net.online

import com.spellcast.duel.R
import com.spellcast.duel.net.DuelLink
import com.spellcast.duel.net.Endpoint
import com.spellcast.duel.net.LinkState
import com.spellcast.duel.net.NetMsg
import com.spellcast.duel.net.NetWay
import com.spellcast.duel.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A duel over the internet: the one who opens the arena gets a room code, the friend types it.
 * The same code and the same rules as the duel between two phones; only the bytes travel
 * differently (sealed, see [Seal]).
 */
internal class OnlineDuel : DuelLink() {
    private var hostRoom: OnlineHost? = null
    private var guestRoom: OnlineGuest? = null
    private val myId = Seal.random(8)
    /** Host: who may come (back) in while a duel runs; null = anyone. */
    private var guest: String? = null

    private val _code = MutableStateFlow("")
    /** The code of the room: made when hosting, typed when joining. */
    val code: StateFlow<String> = _code
    private val _ready = MutableStateFlow(false)
    /** The meeting place is open (the code works now). */
    val ready: StateFlow<Boolean> = _ready
    private val _trouble = MutableStateFlow(false)
    /** No broker can be reached: probably no internet. */
    val trouble: StateFlow<Boolean> = _trouble

    // The internet can be slower than two phones side by side, and public brokers restart at times.
    override val heartbeatMs: Long get() = 12_000L
    override val reconnectWindowMs: Long get() = 45_000L

    /** Opens an arena with a new code. */
    fun open(hello: NetMsg.Hello) {
        pending = Seal.newCode()
        host(hello)
    }

    /** Goes to the arena with [typed] as its code. */
    fun enter(hello: NetMsg.Hello, typed: String) {
        pending = Seal.clean(typed)
        join(hello)
    }
    private var pending = ""

    private val events = object : OnlineEvents {
        override fun ready() { _ready.value = true }
        override fun up(peer: String, name: String) {
            if (isHost) guest = peer
            linkUp(peer, name)
        }
        override fun bytes(peer: String, data: ByteArray) { if (peer == endpointId) onBytes(data) }
        override fun gone(peer: String, left: Boolean) {
            if (!isHost) guestRoom = null
            if (endpointId == peer) linkDown(peer)
            // The host never answered: keep looking (the friend may open the arena in a moment).
            else if (!isHost && _state.value is LinkState.Discovering) findArena()
        }
        override fun full() {
            guestRoom = null
            setState(LinkState.Failed(tr(R.string.online_full)))
        }
        override fun trouble(on: Boolean) { _trouble.value = on }
        override fun way(peer: String, way: NetWay) { if (peer == endpointId) _way.value = way }
    }

    override fun openArena() {
        if (_code.value.isEmpty()) _code.value = pending
        if (hostRoom == null) {
            hostRoom = OnlineHost(_code.value, myName, events, admit = { id -> endpointId.let { it == null || it == id } && guest.let { it == null || it == id } }).also { it.open() }
        }
        setState(LinkState.Advertising)
    }

    override fun findArena() {
        if (_code.value.isEmpty()) _code.value = pending
        guestRoom?.close()
        guestRoom = OnlineGuest(_code.value, myName, myId, events).also { it.open() }
        setState(LinkState.Discovering)
    }

    override fun stopSearch() = Unit

    /** The host's room stays open, so the same guest can come back to it. */
    override fun closeLinks() {
        endpointId?.let { hostRoom?.drop(it) }
        guestRoom?.close()
        guestRoom = null
    }

    override fun stop() {
        super.stop()
        hostRoom?.close()
        hostRoom = null
        guest = null
        _code.value = ""
        _ready.value = false
        _trouble.value = false
    }

    override fun transmit(bytes: ByteArray) {
        if (isHost) endpointId?.let { hostRoom?.send(it, bytes) } else guestRoom?.send(bytes)
    }

    override fun transmitFast(bytes: ByteArray) {
        if (isHost) endpointId?.let { hostRoom?.sendFast(it, bytes) } else guestRoom?.sendFast(bytes)
    }

    // The code is what connects: there is no list to pick from and nothing more to confirm.
    override fun connectTo(endpoint: Endpoint) = Unit
    override fun acceptAuth() = Unit
    override fun rejectAuth() = Unit
}
