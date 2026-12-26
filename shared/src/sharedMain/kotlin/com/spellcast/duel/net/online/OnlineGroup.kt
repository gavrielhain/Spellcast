package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.spellcast.duel.R
import com.spellcast.duel.net.GroupLink
import com.spellcast.duel.net.GroupMember
import com.spellcast.duel.net.GroupMsg
import com.spellcast.duel.net.GroupRoom
import com.spellcast.duel.net.GroupSession
import com.spellcast.duel.net.ReliableLink
import com.spellcast.duel.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Group battles (up to 4 wizards, and spectators) over the internet, by room code. */
internal class OnlineGroup : GroupLink() {
    private val main = Handler(Looper.getMainLooper())
    private var hostRoom: OnlineHost? = null
    private var guestRoom: OnlineGuest? = null
    private var join: GroupMsg.Join? = null
    private val myId = Seal.random(8)

    /** One guest (or, on a guest, the host). [member]: its place in the room, once it has one. */
    private class Way(val rel: ReliableLink) { var member = -1; var leaving = false }
    private val links = HashMap<String, Way>()

    private val _trouble = MutableStateFlow(false)
    /** No broker can be reached: probably no internet. */
    val trouble: StateFlow<Boolean> = _trouble

    override fun host(me: GroupMember): GroupSession {
        stop()
        val code = Seal.newCode(group = true)
        val s = GroupSession.host(me, code = code, transport = this)
        _session.value = s
        _state.value = State.Hosting
        hostRoom = OnlineHost(code, me.name, events, admit = { links.size < MAX_WAYS || it in links }).also { it.open() }
        tickLater()
        return s
    }

    /** There is no list of rooms on the internet: the player types the code ([enter]). */
    override fun search(j: GroupMsg.Join) {
        stop()
        join = j
        _state.value = State.Searching
    }

    fun enter(typed: String) = connect(Seal.clean(typed).let { GroupRoom(it, it, "") })

    override fun connect(room: GroupRoom) {
        guestRoom?.close()
        _state.value = State.Connecting(room)
        guestRoom = OnlineGuest(room.code, join?.name ?: "?", myId, events).also { it.open() }
        tickLater()
    }

    override fun stop() {
        hostRoom?.close(); hostRoom = null
        guestRoom?.close(); guestRoom = null
        main.removeCallbacks(tick)
        links.clear()
        _ways.value = emptyMap()
        _trouble.value = false
        _state.value = State.Idle
        val s = _session.value
        _session.value = null
        if (s != null && s.transport === this) s.transport = null
    }

    override fun close() = stop()

    override fun sendTo(member: Int, bytes: ByteArray) { links.values.firstOrNull { it.member == member }?.let { send(it, bytes) } ?: joining?.let { send(it, bytes) } }
    override fun sendAll(bytes: ByteArray) { for (w in links.values.toList()) if (w.member >= 0) send(w, bytes) }
    override fun sendHost(bytes: ByteArray) { links[HOST]?.let { send(it, bytes) } }
    override fun sendToFast(member: Int, bytes: ByteArray) {
        val id = links.entries.firstOrNull { it.value.member == member }?.key ?: return
        com.spellcast.duel.diag.NetShaper.send { hostRoom?.sendFast(id, bytes) }
    }
    override fun sendHostFast(bytes: ByteArray) { com.spellcast.duel.diag.NetShaper.send { guestRoom?.sendFast(bytes) } }
    /** Host: whose Join is being handled (its welcome goes there). */
    private var joining: Way? = null

    private fun send(w: Way, bytes: ByteArray) = com.spellcast.duel.diag.NetShaper.send { w.rel.send(bytes) }

    override fun drop(member: Int) {
        val e = links.entries.firstOrNull { it.value.member == member } ?: return
        letGo(e.key, e.value)
    }

    /** Ends the link to a guest once what was just sent has had time to arrive. */
    private fun letGo(id: String, w: Way) {
        w.member = -1
        w.leaving = true
        main.postDelayed({ if (links[id] === w) { links.remove(id); hostRoom?.drop(id) } }, 800)
    }

    private val events = object : OnlineEvents {
        override fun up(peer: String, name: String) {
            val w = Way(ReliableLink(
                sendRaw = { b -> hostRoom?.send(peer, b) ?: guestRoom?.send(b) },
                deliver = { b -> fromPeer(peer, b) },
                clock = { SystemClock.elapsedRealtime() },
            ))
            links[peer] = w
            if (hostRoom != null) return
            val room = (_state.value as? State.Connecting)?.room ?: return
            _state.value = State.Joined(room.copy(hostName = name))
            GroupSession.guest(join ?: return, this@OnlineGroup).also { _session.value = it; it.hello() }
        }

        override fun bytes(peer: String, data: ByteArray) { if (links[peer]?.rel?.receive(data) == false) fromPeer(peer, data) }

        override fun gone(peer: String, left: Boolean) {
            val w = links.remove(peer)
            _ways.value = _ways.value - (if (hostRoom == null) 0 else w?.member ?: -1)
            if (hostRoom != null) {
                if (w != null && w.member >= 0) _session.value?.guestLost(w.member)
                return
            }
            guestRoom = null
            _session.value?.hostGone()
            _state.value = State.Lost(tr(R.string.nearbygroup_lost_contact_with_the_host))
        }

        override fun full() {
            guestRoom = null
            _state.value = State.Lost(tr(R.string.online_full))
        }

        override fun trouble(on: Boolean) { _trouble.value = on }
        override fun way(peer: String, way: com.spellcast.duel.net.NetWay) {
            val m = if (hostRoom == null) 0 else links[peer]?.member ?: return
            if (m >= 0) _ways.value = _ways.value + (m to way)
        }
    }

    private fun fromPeer(peer: String, bytes: ByteArray) {
        val s = _session.value ?: return
        val w = links[peer] ?: return
        if (hostRoom == null) { s.fromHost(bytes); return }
        if (w.member >= 0) { s.fromGuest(w.member, bytes); return }
        if (w.leaving) return
        // A new guest's first message is its Join.
        joining = w
        val mid = s.guestJoined(bytes) { refusal -> send(w, refusal) }
        joining = null
        if (mid >= 0) {
            w.member = mid
            // It missed the room as it was: send it now.
            s.host?.let { send(w, it.roster().encode()) }
        } else letGo(peer, w)
    }

    private val tick = object : Runnable {
        override fun run() {
            for (w in links.values.toList()) { w.rel.tick(); com.spellcast.duel.net.NetStats.queued(w.rel.pending) }
            main.postDelayed(this, 80)
        }
    }

    private fun tickLater() { main.removeCallbacks(tick); main.postDelayed(tick, 80) }

    private companion object {
        const val HOST = "host"
        /** Players and spectators together. */
        const val MAX_WAYS = 11
    }
}
