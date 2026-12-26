package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/** A free public meeting point, reached over a secure WebSocket (as browsers can). */
internal class Broker(val name: String, val url: String, val user: String? = null, val password: String? = null)

internal object Brokers {
    /**
     * All are used at once, so two players meet as long as one of them works for both. They only
     * pass on sealed bytes (see [Seal]); they cannot read or change anything.
     */
    val PUBLIC = listOf(
        Broker("emqx", "wss://broker.emqx.io:8084/mqtt"),
        Broker("hivemq", "wss://broker.hivemq.com:8884/mqtt"),
        // On the ordinary web port: some networks let nothing else through.
        Broker("shiftr", "wss://public.cloud.shiftr.io/", "public", "public"),
        Broker("mosquitto", "wss://test.mosquitto.org:8081/mqtt"),
    )
    /** Tests replace these. */
    var list: List<Broker> = PUBLIC
    var open: (Broker, Wire.Listener) -> Wire = ::openWire
}

/** One connection's bytes, made by the platform. Its callbacks arrive on the main thread. */
internal interface Wire {
    fun send(bytes: ByteArray)
    fun close()

    interface Listener {
        fun opened()
        fun bytes(b: ByteArray)
        fun closed(why: String)
    }
}

/**
 * Stays connected to every broker and listens to [topic] on each. A message goes out on the best
 * broker the other side was last heard on, or on all of them while that is not known.
 */
internal class BrokerNet(
    private val topic: String,
    private val onMessage: (broker: Int, data: ByteArray) -> Unit,
    private val onChange: () -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    private var closed = false
    private val lines = Brokers.list.mapIndexed { i, b -> Line(i, b) }

    /** At least one broker is ready. */
    val ready: Boolean get() = lines.any { it.up }
    /** Every broker failed at least once and none is ready. */
    val failing: Boolean get() = lines.none { it.up } && lines.all { it.fails > 0 }

    fun start() { lines.forEach { it.connect() }; main.postDelayed(tick, TICK_MS) }

    /** [broker] stopped passing messages on: finds out whether the line to it is dead, and makes a new one. */
    fun doubt(broker: Int) { lines.getOrNull(broker)?.doubt() }

    fun isUp(broker: Int) = lines.getOrNull(broker)?.up == true

    /** Sends on [broker], or on every ready one when it is -1 or down. */
    fun publish(to: String, data: ByteArray, broker: Int) {
        val bytes = Mqtt.publish(to, data)
        if (isUp(broker)) lines[broker].send(bytes) else lines.forEach { if (it.up) it.send(bytes) }
    }

    fun close() {
        if (closed) return
        closed = true
        main.removeCallbacks(tick)
        lines.forEach { it.close() }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (closed) return
            lines.forEach { it.tick() }
            main.postDelayed(this, TICK_MS)
        }
    }

    private inner class Line(val index: Int, val broker: Broker) : Wire.Listener {
        var up = false
            private set
        var fails = 0
            private set
        private var wire: Wire? = null
        private var reader = Mqtt.Reader()
        private var retryAt = 0L
        private var heard = 0L
        private var sent = 0L
        // Callbacks of a connection that was given up are ignored.
        private var life = 0

        private fun now() = SystemClock.elapsedRealtime()

        fun connect() {
            if (closed) return
            life++
            reader = Mqtt.Reader()
            heard = now(); sent = now()
            retryAt = 0L
            val mine = life
            wire = try {
                Brokers.open(broker, object : Wire.Listener {
                    override fun opened() { if (mine == life) this@Line.opened() }
                    override fun bytes(b: ByteArray) { if (mine == life) this@Line.bytes(b) }
                    override fun closed(why: String) { if (mine == life) this@Line.closed(why) }
                })
            } catch (e: Exception) {
                failed("open ${e.message}")
                null
            }
        }

        fun send(b: ByteArray) {
            sent = now()
            try { wire?.send(b) } catch (e: Exception) { failed("send") }
        }

        override fun opened() = send(Mqtt.connect("sc" + Seal.hex(Seal.random(8)), broker.user, broker.password))

        override fun bytes(b: ByteArray) {
            heard = now()
            val packets = try { reader.feed(b) } catch (e: IllegalStateException) { failed("not mqtt"); return }
            for (p in packets) when (p) {
                is Mqtt.Packet.Connected -> if (p.code == 0) send(Mqtt.subscribe(1, topic)) else failed("refused ${p.code}")
                is Mqtt.Packet.Subscribed -> if (p.ok) {
                    if (!up) { up = true; fails = 0; com.spellcast.duel.net.NetLog.log("online", "${broker.name} ready"); onChange() }
                } else failed("not allowed")
                is Mqtt.Packet.Message -> if (p.topic == topic) onMessage(index, p.data)
                Mqtt.Packet.Pong -> Unit
            }
        }

        override fun closed(why: String) = failed(why)

        private fun failed(why: String) {
            if (closed) return
            life++
            runCatching { wire?.close() }
            wire = null
            fails++
            doubted = 0L
            retryAt = now() + (if (up) 300L else RETRY_MS * fails.coerceAtMost(6))
            up = false
            com.spellcast.duel.net.NetLog.log("online", "${broker.name} down: $why")
            onChange()
        }

        fun tick() {
            val t = now()
            if (wire == null) { if (retryAt in 1..t) connect(); return }
            if (t - heard > (if (up) DEAD_MS else CONNECT_MS)) { failed("silent"); return }
            // Asked because of a doubt, and still nothing.
            if (up && doubted > 0 && heard < doubted && t - doubted > DOUBT_MS) { failed("no answer"); return }
            if (up && t - sent > PING_MS) send(Mqtt.ping())
            // Nothing heard for a while though we send: ask, so a dead line is noticed.
            else if (up && t - heard > PING_MS && t - pinged > PING_MS) { pinged = t; send(Mqtt.ping()) }
        }
        private var pinged = 0L
        private var doubted = 0L

        fun doubt() {
            if (!up || (doubted > 0 && now() - doubted < 2 * DOUBT_MS)) return
            doubted = now()
            send(Mqtt.ping())
        }

        fun close() {
            life++
            val w = wire ?: return
            wire = null
            up = false
            runCatching { w.send(Mqtt.disconnect()) }
            runCatching { w.close() }
        }
    }

    private companion object {
        const val TICK_MS = 500L
        const val RETRY_MS = 2000L
        const val PING_MS = 10_000L
        const val DEAD_MS = 25_000L
        const val DOUBT_MS = 3000L
        const val CONNECT_MS = 12_000L
    }
}
