package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.spellcast.duel.net.NetLog
import com.spellcast.duel.net.NetStats
import com.spellcast.duel.net.NetWay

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
    /** How [peer] is reached now, a few times a second. */
    fun way(peer: String, way: NetWay) {}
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
    /** It speaks of ways too (an older version of the game does not). */
    var modern = false
    val ways = Ways()
    var direct: Direct? = null
    /** What was last said about the way to it. */
    var told: NetWay? = null
}

/** One path to the other device: how long a round trip takes, and when it last worked. */
internal class Path {
    var ping = -1f
        private set
    var asked = 0L
    var answered = 0L
        private set
    /** Since when a question waits for an answer (0 = none does). */
    private var waiting = 0L

    fun ask(now: Long) { asked = now; if (waiting == 0L) waiting = now }
    fun answer(now: Long, ms: Float) {
        ping = if (ping < 0f || now - answered > 8000) ms else ping + (ms - ping) * 0.25f
        answered = now
        waiting = 0L
    }
    fun reset() { ping = -1f; asked = 0L; answered = 0L; waiting = 0L }
    /** How long the path owes an answer. */
    fun late(now: Long) = if (waiting == 0L) 0L else now - waiting
    fun works(now: Long, within: Long) = answered > 0 && (waiting == 0L || late(now) < within)
}

/** Every path to one device, and which one carries the game: the direct one, or else the quickest broker. */
internal class Ways {
    val direct = Path()
    private val brokers = HashMap<Int, Path>()
    fun broker(i: Int) = brokers.getOrPut(i) { Path() }
    private var chosen = -1

    fun directWorks(now: Long) = direct.works(now, DIRECT_LATE_MS)

    /** The broker with the shortest round trip between the two (a clear gain is needed to move). */
    fun best(now: Long, isUp: (Int) -> Boolean): Int {
        var best = -1
        for ((i, p) in brokers) if (isUp(i) && p.works(now, BROKER_LATE_MS) && (best < 0 || p.ping < broker(best).ping)) best = i
        val c = chosen
        if (best >= 0 && c >= 0 && c != best && isUp(c) && broker(c).works(now, BROKER_LATE_MS) && broker(c).ping < broker(best).ping * 1.25f + 10f) best = c
        chosen = best
        return best
    }

    companion object {
        const val DIRECT_LATE_MS = 1200L
        const val BROKER_LATE_MS = 2500L
    }
}

private const val HELLO = 1
private const val WELCOME = 2
private const val DATA = 3
private const val BUSY = 4

// The first byte inside a sealed message.
private const val ALIVE = 0
private const val GAME = 1
private const val BYE = 2
// Since protocol 8 (older versions ignore them): measuring each path, and arranging a direct one.
private const val ASK = 3
private const val ANSWER = 4
private const val SIGNAL = 5

private const val ID_BYTES = 8
private const val NONCE_BYTES = 16
private const val ALIVE_MS = 2000L
/** Public brokers sometimes hold messages for a few seconds. */
internal const val SILENT_MS = 12_000L
private const val QUIET_MS = 2500L
/** The path number of a direct connection (brokers count from 0). */
private const val DIRECT = 100
private const val TICK_MS = 100L
/** Nothing at all heard for this long: the battle waits. */
internal const val STALL_MS = 2500L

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
        main.postDelayed(tick, TICK_MS)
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
            main.postDelayed(this, TICK_MS)
        }
    }

    protected fun transmit(p: Peer, kind: Int, data: ByteArray = ByteArray(0)) {
        p.sent = now()
        // The same sealed message may take several paths: only the first copy to arrive counts.
        seal(p, kind, data) { m ->
            val t = now()
            val direct = p.direct?.takeIf { it.open && p.ways.directWorks(t) }
            direct?.send(m, fast = false)
            // A copy that waits for nothing: it is there first unless it is lost.
            if (direct != null && m.size < 1000) direct.send(m, fast = true)
            if (direct == null || p.ways.direct.late(t) > maxOf(250f, p.ways.direct.ping * 4f)) net?.publish(p.topic, m, server(p))
            NetStats.sent(m.size, false)
        }
    }

    private fun seal(p: Peer, kind: Int, data: ByteArray, done: (ByteArray) -> Unit) =
        // The host tells guests apart by their id at the start of the message.
        p.out.seal(byteArrayOf(DATA.toByte()) + head(), byteArrayOf(kind.toByte()) + data, done)

    /** The quickest broker for these two; before that is known the one last heard on; once all is quiet, every one (-1). */
    private fun server(p: Peer): Int {
        if (now() - p.heard > QUIET_MS) return -1
        val best = p.ways.best(now()) { net?.isUp(it) == true }
        return if (best >= 0) best else p.broker
    }

    /** The latest state of something: worth sending only if it can go out right now. */
    protected fun transmitFast(p: Peer, data: ByteArray) {
        val t = now()
        val direct = p.direct?.takeIf { it.open && p.ways.directWorks(t) }
        val broker = if (direct == null) server(p) else -1
        if (direct == null && (broker < 0 || p.ways.broker(broker).let { it.late(t) > maxOf(500f, it.ping * 3f) })) { NetStats.dropped(); return }
        p.sent = t
        seal(p, GAME, data) { m ->
            if (direct != null) direct.send(m, fast = true) else net?.publish(p.topic, m, broker)
            NetStats.sent(m.size, true)
        }
    }

    /** Measures every path to [p], and sets up a direct one. */
    private fun paths(p: Peer) {
        val t = now()
        val n = net ?: return
        val direct = p.ways.directWorks(t) && p.direct?.open == true
        val carrying = if (direct) -1 else p.ways.best(t) { n.isUp(it) }
        for (i in Brokers.list.indices) if (n.isUp(i)) {
            val path = p.ways.broker(i)
            val every = if (path.ping < 0) 700L else if (i == carrying) 1000L else if (direct) 8000L else 3000L
            if (t - path.asked >= every) { path.ask(t); probe(p, ASK, i, t.toInt()) { n.publish(p.topic, it, i) } }
            // A line that stopped answering is looked at (see BrokerNet): other networks, a phone that slept.
            if (path.late(t) > 3000) n.doubt(i)
        }
        val d = p.direct
        if (d != null) {
            d.tick()
            if (d.open) {
                val path = p.ways.direct
                if (t - path.asked >= 300) { path.ask(t); probe(p, ASK, DIRECT, t.toInt()) { d.send(it, fast = true) } }
                if (path.late(t) > 2500) { path.reset(); d.again() }
            }
        }
        val way = way(p)
        NetStats.tick(t, way)
        if (way != p.told) { p.told = way; events.way(p.id, way) }
    }

    private fun way(p: Peer): NetWay {
        val t = now()
        val quiet = t - p.heard > STALL_MS
        val d = p.direct
        if (d != null && d.open && p.ways.directWorks(t)) return NetWay(true, p.ways.direct.ping.toInt(), stalled = quiet)
        val b = p.ways.best(t) { net?.isUp(it) == true }
        val i = if (b >= 0) b else p.broker
        return NetWay(false, if (b >= 0) p.ways.broker(b).ping.toInt() else -1, Brokers.list.getOrNull(i)?.name ?: "", trying = d == null || d.trying || !d.failed, stalled = quiet)
    }

    private fun probe(p: Peer, kind: Int, path: Int, stamp: Int, send: (ByteArray) -> Unit) =
        seal(p, kind, byteArrayOf(path.toByte(), (stamp shr 24).toByte(), (stamp shr 16).toByte(), (stamp shr 8).toByte(), stamp.toByte()), send)

    private fun probed(p: Peer, kind: Int, d: ByteArray) {
        if (d.size < 6) return
        val path = d[1].toInt()
        val stamp = (d[2].toInt() and 255 shl 24) or (d[3].toInt() and 255 shl 16) or (d[4].toInt() and 255 shl 8) or (d[5].toInt() and 255)
        if (path != DIRECT && path !in Brokers.list.indices) return
        if (kind == ASK) {
            // Back the way it came.
            probe(p, ANSWER, path, stamp) { m -> if (path == DIRECT) p.direct?.send(m, fast = true) else if (net?.isUp(path) == true) net?.publish(p.topic, m, path) }
            return
        }
        val ms = now().toInt() - stamp
        if (ms !in 0..60_000) return
        (if (path == DIRECT) p.ways.direct else p.ways.broker(path)).answer(now(), ms.toFloat())
        val carries = if (p.ways.directWorks(now())) DIRECT else p.ways.best(now()) { net?.isUp(it) == true }
        if (path == carries) NetStats.trip(ms)
    }

    /** The other side knows about direct connections too: arrange one. */
    private fun meetDirectly(p: Peer) {
        if (p.direct != null) return
        p.direct = Direct(
            offers = this is OnlineGuest,
            signal = { b -> seal(p, SIGNAL, b) { m -> net?.publish(p.topic, m, server(p)) } },
            onBytes = { b -> if (!closed && b.isNotEmpty()) direct(p, b) },
            onChange = {
                if (p.direct?.open == true) { p.ways.direct.reset(); p.ways.direct.ask(now()); probe(p, ASK, DIRECT, now().toInt()) { p.direct?.send(it, fast = true) } }
            },
        ).also { it.start() }
    }

    /** A sealed message that came straight from [p]. */
    protected abstract fun direct(p: Peer, data: ByteArray)

    protected fun end(p: Peer) { p.direct?.close(); p.direct = null }

    /** What stands (unsealed but checked) before each message we send. */
    protected abstract fun head(): ByteArray

    protected fun received(p: Peer, broker: Int, headSize: Int, data: ByteArray) {
        p.into.open(headSize, data) { plain ->
            if (closed || plain.isEmpty() || !alive(p)) return@open
            p.heard = now()
            if (broker != DIRECT) p.broker = broker
            NetStats.received()
            if (!p.up) { p.up = true; transmit(p, ALIVE); events.up(p.id, p.name) }
            // The news above may have ended the room.
            if (closed || !alive(p)) return@open
            when (plain[0].toInt()) {
                GAME -> events.bytes(p.id, plain.copyOfRange(1, plain.size))
                BYE -> { forget(p); events.gone(p.id, left = true) }
                ASK, ANSWER -> {
                    if (!p.modern) { p.modern = true; meetDirectly(p) }
                    probed(p, plain[0].toInt(), plain)
                }
                SIGNAL -> { if (!p.modern) { p.modern = true; meetDirectly(p) }; p.direct?.signalled(plain.copyOfRange(1, plain.size)) }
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
        if (p.up) paths(p)
        return true
    }

    protected fun bye(p: Peer) { transmit(p, BYE); val d = p.direct; p.direct = null; main.postDelayed({ d?.close() }, 500) }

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
    override fun forget(p: Peer) { if (alive(p)) guests.remove(p.id); end(p) }
    override fun direct(p: Peer, data: ByteArray) { if (data[0].toInt() == DATA) received(p, DIRECT, 1 + ID_BYTES, data) }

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
                    before?.let { end(it.ref) }
                    if (before != null && before.ref.up) events.gone(id, left = false)
                    if (closed) return@sealHello
                    guests[id] = Guest(Peer(id, gName, topic, toGuest, toHost).also { it.broker = broker }, key, w)
                    net?.publish(topic, w, broker)
                }
            })
        }
    }

    fun send(id: String, data: ByteArray) { guests[id]?.let { if (it.ref.up) transmit(it.ref, GAME, data) } }
    fun sendFast(id: String, data: ByteArray) { guests[id]?.let { if (it.ref.up) transmitFast(it.ref, data) } }
    fun drop(id: String) { guests[id]?.let { bye(it.ref); guests.remove(id) } }
    /** Forgets everyone without a word (they will come back by themselves). */
    fun forgetAll() { guests.values.forEach { end(it.ref) }; guests.clear() }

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
    override fun forget(p: Peer) { if (host === p) { host = null; end(p); super.close() } }
    override fun direct(p: Peer, data: ByteArray) { if (data[0].toInt() == DATA) received(p, DIRECT, 1, data) }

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
    fun sendFast(data: ByteArray) { host?.let { if (it.up) transmitFast(it, data) } }

    override fun tick() {
        val h = host
        if (h != null) care(h) else if (hello != null && now() - lastHello > 1500) greet()
    }

    override fun close() {
        if (!closed) host?.let { bye(it) }
        super.close()
    }
}
