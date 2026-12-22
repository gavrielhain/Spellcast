package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.spellcast.duel.net.NetLog

/** What happens in an online room. Everything arrives on the main thread. */
internal interface OnlineEvents {
    /** The meeting place is open: friends can come in. */
    fun ready() {}
    /** The way to [peer] is open and proven (both have the same keys). */
    fun up(peer: String, name: String)
    fun bytes(peer: String, data: ByteArray)
    /** [peer] is gone: it said goodbye ([left]), or was silent for too long. */
    fun gone(peer: String, left: Boolean)
    /** Guest: the host turned us away. */
    fun full() {}
    /** No broker answers (true), or one does again (false). */
    fun trouble(on: Boolean) {}
}

/** One other device in the room, once both sides made their keys. */
internal class Peer(val id: String, val name: String, val topic: String, keyOut: ByteArray, keyIn: ByteArray) {
    val out = Seal.Out(keyOut)
    val into = Seal.In(keyIn)
    var broker = -1
    var heard = SystemClock.elapsedRealtime()
    var sent = 0L
    var up = false
}

private const val HELLO = 1
private const val WELCOME = 2
private const val DATA = 3
private const val BUSY = 4

// The first byte inside a sealed message.
private const val ALIVE = 0
private const val GAME = 1
private const val BYE = 2

private const val ID_BYTES = 8
private const val NONCE_BYTES = 16
private const val ALIVE_MS = 2000L
/** Public brokers sometimes hold messages for a few seconds. */
internal const val SILENT_MS = 12_000L
private const val QUIET_MS = 4000L

/** What host and guest share: sending, receiving, and noticing when the other side is gone. */
internal abstract class OnlineRoom(val code: String, protected val events: OnlineEvents) {
    protected val main = Handler(Looper.getMainLooper())
    protected var room: Seal.Room? = null
    protected var net: BrokerNet? = null
    protected var closed = false
    private var troubled = false

    protected fun now() = SystemClock.elapsedRealtime()

    fun open() {
        Seal.room(code) { r ->
            if (closed) return@room
            room = r
            net = BrokerNet(topic(r), onMessage = { b, d -> if (!closed && d.isNotEmpty()) message(r, b, d) }, onChange = { changed() }).also { it.start() }
        }
        main.postDelayed(tick, 500)
    }

    private fun changed() {
        val n = net ?: return
        if (closed) return
        if (n.failing != troubled) { troubled = n.failing; events.trouble(troubled) }
        if (n.ready) connected()
    }

    protected abstract fun topic(r: Seal.Room): String
    protected abstract fun connected()
    protected abstract fun message(r: Seal.Room, broker: Int, data: ByteArray)
    protected abstract fun tick()

    private val tick = object : Runnable {
        override fun run() {
            if (closed) return
            tick()
            main.postDelayed(this, 500)
        }
    }

    protected fun transmit(p: Peer, kind: Int, data: ByteArray = ByteArray(0)) {
        p.sent = now()
        // The best broker is where the other side was last heard; once it grows quiet, all of them.
        val broker = if (now() - p.heard > QUIET_MS) -1 else p.broker
        // The host tells guests apart by their id at the start of the message.
        p.out.seal(byteArrayOf(DATA.toByte()) + head(), byteArrayOf(kind.toByte()) + data) { net?.publish(p.topic, it, broker) }
    }

    /** What stands (unsealed but checked) before each message we send. */
    protected abstract fun head(): ByteArray

    protected fun received(p: Peer, broker: Int, headSize: Int, data: ByteArray) {
        p.into.open(headSize, data) { plain ->
            if (closed || plain.isEmpty() || !alive(p)) return@open
            p.heard = now()
            p.broker = broker
            if (!p.up) { p.up = true; transmit(p, ALIVE); events.up(p.id, p.name) }
            // The news above may have ended the room.
            if (closed || !alive(p)) return@open
            when (plain[0].toInt()) {
                GAME -> events.bytes(p.id, plain.copyOfRange(1, plain.size))
                BYE -> { forget(p); events.gone(p.id, left = true) }
            }
        }
    }

    /** Whether [p] is still the one in the room (it may have been replaced while a message was opened). */
    protected abstract fun alive(p: Peer): Boolean
    protected abstract fun forget(p: Peer)

    /** Keeps the way open and notices silence; false when [p] is gone. */
    protected fun care(p: Peer): Boolean {
        if (now() - p.heard > SILENT_MS) {
            forget(p)
            NetLog.log("online", "peer silent")
            // A host that answered the hello but was never heard again is as gone as one that was.
            if (p.up || this is OnlineGuest) events.gone(p.id, left = false)
            return false
        }
        if (now() - p.sent > ALIVE_MS) transmit(p, ALIVE)
        return true
    }

    protected fun bye(p: Peer) = transmit(p, BYE)

    open fun close() {
        if (closed) return
        closed = true
        main.removeCallbacks(tick)
        // A moment for the goodbyes to go out.
        val n = net
        main.postDelayed({ n?.close() }, 600)
    }
}

/** The device that opened the room. [admit] says whether a newcomer (its id) may come in now. */
internal class OnlineHost(code: String, private val name: String, events: OnlineEvents, private val admit: (String) -> Boolean) : OnlineRoom(code, events) {
    private class Guest(val ref: Peer, val nonce: String, val welcome: ByteArray)
    private val guests = HashMap<String, Guest>()
    /** Greetings being answered: the same one arrives through every broker. */
    private val greeting = HashSet<String>()
    private var told = false

    override fun topic(r: Seal.Room) = r.hostTopic
    override fun connected() { if (!told) { told = true; events.ready() } }
    override fun head() = ByteArray(0)
    override fun alive(p: Peer) = guests[p.id]?.ref === p
    override fun forget(p: Peer) { if (alive(p)) guests.remove(p.id) }

    override fun message(r: Seal.Room, broker: Int, data: ByteArray) {
        when (data[0].toInt()) {
            HELLO -> Seal.openHello(r, data, ByteArray(0)) { p -> if (p != null && !closed) hello(r, broker, p) }
            DATA -> {
                if (data.size < 1 + ID_BYTES) return
                val g = guests[Seal.hex(data.copyOfRange(1, 1 + ID_BYTES))] ?: return
                received(g.ref, broker, 1 + ID_BYTES, data)
            }
        }
    }

    /** [p]: the guest's id, its nonce, its one-time public key and its name. */
    private fun hello(r: Seal.Room, broker: Int, p: ByteArray) {
        val pubAt = ID_BYTES + NONCE_BYTES
        if (p.size < pubAt + Crypto.PUBLIC_BYTES) return
        val id = Seal.hex(p.copyOf(ID_BYTES))
        val gNonce = p.copyOfRange(ID_BYTES, pubAt)
        val gPub = p.copyOfRange(pubAt, pubAt + Crypto.PUBLIC_BYTES)
        val gName = p.decodeToString(pubAt + Crypto.PUBLIC_BYTES, p.size).take(24)
        val about = p.copyOf(pubAt)
        val key = id + Seal.hex(gNonce)
        val topic = r.guestTopic(id)
        guests[id]?.let { if (it.nonce == key) { net?.publish(topic, it.welcome, broker); return } }
        if (key in greeting) return
        if (!admit(id)) {
            Seal.sealHello(r, BUSY, about, byteArrayOf(0)) { net?.publish(topic, it, broker) }
            return
        }
        if (greeting.size > 64) greeting.clear()
        greeting.add(key)
        Crypto.newPair { pair ->
            val hNonce = Seal.random(NONCE_BYTES)
            Seal.sessionKeys(pair, gPub, r, gPub, pair.public, gNonce, hNonce, failed = { greeting.remove(key) }, done = { toHost, toGuest ->
                Seal.sealHello(r, WELCOME, about, hNonce + pair.public + name.encodeToByteArray()) { w ->
                    greeting.remove(key)
                    if (closed || !admit(id)) return@sealHello
                    // The same device coming back (after a drop) takes its old place.
                    val before = guests.remove(id)
                    if (before != null && before.ref.up) events.gone(id, left = false)
                    if (closed) return@sealHello
                    guests[id] = Guest(Peer(id, gName, topic, toGuest, toHost).also { it.broker = broker }, key, w)
                    net?.publish(topic, w, broker)
                }
            })
        }
    }

    fun send(id: String, data: ByteArray) { guests[id]?.let { if (it.ref.up) transmit(it.ref, GAME, data) } }
    fun drop(id: String) { guests[id]?.let { bye(it.ref); guests.remove(id) } }
    /** Forgets everyone without a word (they will come back by themselves). */
    fun forgetAll() = guests.clear()

    override fun tick() { for (g in guests.values.toList()) care(g.ref) }

    override fun close() {
        if (!closed) guests.values.forEach { bye(it.ref) }
        super.close()
    }
}

/** A device that came with a code. [id] stays the same when it comes back after a drop. */
internal class OnlineGuest(code: String, private val name: String, private val id: ByteArray, events: OnlineEvents) : OnlineRoom(code, events) {
    private val nonce = Seal.random(NONCE_BYTES)
    private var pair: Crypto.Pair? = null
    private var hello: ByteArray? = null
    private var host: Peer? = null
    private var making = false
    private var lastHello = 0L

    override fun topic(r: Seal.Room) = r.guestTopic(Seal.hex(id))
    override fun head() = id
    override fun alive(p: Peer) = host === p
    override fun forget(p: Peer) { if (host === p) { host = null; super.close() } }

    override fun connected() {
        if (making || host != null) { greet(); return }
        making = true
        val r = room ?: return
        Crypto.newPair { p ->
            pair = p
            Seal.sealHello(r, HELLO, ByteArray(0), id + nonce + p.public + name.encodeToByteArray()) { hello = it; greet() }
        }
    }

    /** Says hello on every broker, again and again until the host answers. */
    private fun greet() {
        val h = hello ?: return
        if (closed || host != null) return
        lastHello = now()
        net?.publish(room!!.hostTopic, h, -1)
    }

    override fun message(r: Seal.Room, broker: Int, data: ByteArray) {
        val about = id + nonce
        when (data[0].toInt()) {
            WELCOME -> Seal.openHello(r, data, about) { p -> if (p != null) welcome(r, broker, p) }
            BUSY -> Seal.openHello(r, data, about) { p -> if (p != null && host == null && !closed) { super.close(); events.full() } }
            DATA -> host?.let { received(it, broker, 1, data) }
        }
    }

    private fun welcome(r: Seal.Room, broker: Int, p: ByteArray) {
        val mine = pair ?: return
        if (closed || host != null || p.size < NONCE_BYTES + Crypto.PUBLIC_BYTES) return
        val hNonce = p.copyOf(NONCE_BYTES)
        val hPub = p.copyOfRange(NONCE_BYTES, NONCE_BYTES + Crypto.PUBLIC_BYTES)
        val hName = p.decodeToString(NONCE_BYTES + Crypto.PUBLIC_BYTES, p.size).take(24)
        Seal.sessionKeys(mine, hPub, r, mine.public, hPub, nonce, hNonce, failed = {}, done = { toHost, toGuest ->
            if (closed || host != null) return@sessionKeys
            val h = Peer("host", hName, r.hostTopic, toHost, toGuest).also { it.broker = broker }
            host = h
            // Proves to the host that the keys match; its answer proves the same to us.
            transmit(h, ALIVE)
        })
    }

    fun send(data: ByteArray) { host?.let { if (it.up) transmit(it, GAME, data) } }

    override fun tick() {
        val h = host
        if (h != null) care(h) else if (hello != null && now() - lastHello > 1500) greet()
    }

    override fun close() {
        if (!closed) host?.let { bye(it) }
        super.close()
    }
}
