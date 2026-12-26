package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlin.random.Random

/**
 * The internet, as far as the game can tell, in memory and on the game's own clock: brokers at a
 * distance, reached over TCP. A lost packet is sent again after a wait, and everything behind it on
 * the same connection waits too (that is what TCP does).
 */
internal class SimNet(seed: Int = 7) {
    private val rnd = Random(seed)
    private val main = Handler(Looper.getMainLooper())
    private fun now() = SystemClock.elapsedRealtime()

    /** One way between two players through a broker is twice this. */
    class Leg(var ms: Int, var jitter: Int = 0, var lossPct: Int = 0)

    inner class SimBroker(val name: String, val leg: Leg) {
        inner class Line(val listener: Wire.Listener) {
            var topic = ""; var open = true
            private var upAt = 0L; private var downAt = 0L
            fun up(size: Int, act: () -> Unit) { upAt = plan(upAt, size); main.postAtTime({ if (open) act() }, upAt) }
            fun down(b: ByteArray) { downAt = plan(downAt, b.size); main.postAtTime({ if (open) listener.bytes(b) }, downAt) }
            private fun plan(last: Long, size: Int): Long {
                var t = now() + leg.ms + (if (leg.jitter > 0) rnd.nextInt(leg.jitter + 1) else 0)
                while (rnd.nextInt(100) < leg.lossPct) t += maxOf(200, 4 * leg.ms)
                return maxOf(t, last)
            }
        }
        val lines = ArrayList<Line>()
        var down = false
        var messages = 0; var bytes = 0
        val sizes = ArrayList<Int>()

        fun open(l: Wire.Listener): Wire {
            val line = Line(l)
            // TCP and TLS shake hands first: three round trips.
            if (down) main.postDelayed({ l.closed("down") }, 50) else { lines.add(line); main.postDelayed({ if (line.open) l.opened() }, 6L * leg.ms) }
            return object : Wire {
                override fun send(bytes: ByteArray) { line.up(bytes.size) { take(line, bytes) } }
                override fun close() { main.postDelayed({ line.open = false; lines.remove(line) }, 2L * leg.ms + 1) }
            }
        }

        private fun take(line: Line, b: ByteArray) {
            var i = 1; var shift = 0; var len = 0
            while (true) { val d = b[i++].toInt(); len = len or ((d and 127) shl shift); shift += 7; if (d and 128 == 0) break }
            fun text(at: Int): String { val n = (b[at].toInt() and 255 shl 8) or (b[at + 1].toInt() and 255); return b.decodeToString(at + 2, at + 2 + n) }
            when ((b[0].toInt() and 255) shr 4) {
                1 -> line.down(byteArrayOf(0x20, 2, 0, 0))
                8 -> { line.topic = text(i + 2); line.down(byteArrayOf(0x90.toByte(), 3, b[i], b[i + 1], 0)) }
                12 -> line.down(byteArrayOf(0xD0.toByte(), 0))
                3 -> {
                    messages++; bytes += b.size; sizes.add(b.size)
                    val t = text(i)
                    for (l in lines.toList()) if (l.topic == t) l.down(b)
                }
            }
        }

        fun cut() { for (l in lines.toList()) { l.open = false; lines.remove(l); l.listener.closed("cut") } }
    }

    /**
     * The way straight from one device to the other; null = the networks let none through. Its fast
     * channel loses packets and mixes their order, the ordered one sends them again and waits.
     */
    var direct: Leg? = null
    /** Everything on the direct way disappears (without either side being told). */
    var directCut = false
    var directMessages = 0
    private val rtcs = ArrayList<SimRtc>()

    private inner class SimRtc(private val offers: Boolean, private val listener: Rtc.Listener) : Rtc {
        private var other: SimRtc? = null
        private var done = false
        private var orderedAt = 0L
        private val id = rtcs.size
        init { rtcs.add(this); if (offers) main.postDelayed({ if (!done) listener.signal("o\n$id") }, 5) }

        override fun signal(text: String) {
            val leg = direct ?: return
            other = rtcs[text.substringAfter('\n').toInt()]
            if (!offers) listener.signal("a\n$id")
            // Finding the way and agreeing on keys: a few round trips.
            main.postDelayed({ if (!done && !directCut) listener.opened() }, 8L * leg.ms)
        }

        override fun send(data: ByteArray, fast: Boolean) {
            val leg = direct ?: return
            if (done || directCut) return
            directMessages++
            var t = now() + leg.ms + (if (leg.jitter > 0) rnd.nextInt(leg.jitter + 1) else 0)
            if (fast) { if (rnd.nextInt(100) < leg.lossPct) return }
            else { while (rnd.nextInt(100) < leg.lossPct) t += maxOf(200, 3 * leg.ms); t = maxOf(t, orderedAt); orderedAt = t }
            main.postAtTime({ other?.let { if (!it.done && !directCut) it.listener.bytes(data) } }, t)
        }

        override fun close() { done = true }
    }

    val brokers = ArrayList<SimBroker>()
    fun broker(name: String, leg: Leg) = SimBroker(name, leg).also { brokers.add(it) }

    /** The game uses these brokers until [Brokers] is put back. */
    fun install() {
        Brokers.list = brokers.map { Broker(it.name, "wss://${it.name}") }
        Brokers.open = { b, l -> brokers.first { it.name == b.name }.open(l) }
        Rtcs.open = { offers, l -> SimRtc(offers, l) }
    }

    companion object {
        fun uninstall() { Brokers.list = Brokers.PUBLIC; Brokers.open = ::openWire; Rtcs.open = ::openRtc }
    }
}
