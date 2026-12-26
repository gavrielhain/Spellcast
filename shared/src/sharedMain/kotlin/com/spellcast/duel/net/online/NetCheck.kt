package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.spellcast.duel.net.NetLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Looks at this device's connection before a battle, with nothing but the internet: whether there
 * is any, how quick the nearest meeting server is, and whether direct connections are likely to work.
 */
internal class NetCheck {
    /** Null = still looking. [ping]: a round trip through [server]. */
    data class Result(val internet: Boolean? = null, val server: Boolean? = null, val direct: Boolean? = null, val ping: Int = -1, val name: String = "", val done: Boolean = false)

    private val _result = MutableStateFlow(Result())
    val result: StateFlow<Result> = _result

    private val main = Handler(Looper.getMainLooper())
    private val topic = "spellcast/v1/check/" + Seal.hex(Seal.random(8))
    private val began = SystemClock.elapsedRealtime()
    private val sent = HashMap<String, Long>()
    private val best = HashMap<Int, Int>()
    private var closed = false
    private var rounds = 0
    /** Our address as different servers see it: by local port, the ports outside. */
    private val outside = HashMap<String, HashSet<String>>()
    private var rtc: Rtc? = null
    private var net: BrokerNet? = null

    fun start() {
        net = BrokerNet(topic, onMessage = ::echo, onChange = {}).also { it.start() }
        rtc = Rtcs.open(true, object : Rtc.Listener {
            override fun signal(text: String) { main.post { address(text) } }
            override fun opened() = Unit
            override fun bytes(b: ByteArray) = Unit
            override fun closed(why: String) = Unit
        })
        if (rtc == null) _result.value = _result.value.copy(direct = false)
        main.postDelayed(tick, TICK_MS)
    }

    private val tick = object : Runnable {
        override fun run() {
            if (closed) return
            val n = net ?: return
            for (i in Brokers.list.indices) if (n.isUp(i)) {
                val id = Seal.random(8)
                sent[Seal.hex(id)] = SystemClock.elapsedRealtime()
                n.publish(topic, byteArrayOf(i.toByte()) + id, i)
                rounds++
            }
            val t = SystemClock.elapsedRealtime() - began
            val r = _result.value
            if (t > ENOUGH_MS && best.size >= Brokers.list.size && r.direct != null || t > LONGEST_MS) {
                _result.value = r.copy(internet = r.internet == true, server = r.server == true, direct = r.direct == true, done = true)
                NetLog.log("check", _result.value.let { "internet ${it.internet} server ${it.name} ${it.ping} ms direct ${it.direct}" })
                close()
            } else main.postDelayed(this, TICK_MS)
        }
    }

    private fun echo(broker: Int, data: ByteArray) {
        if (closed || data.size != 9 || data[0].toInt() != broker) return
        val ms = (SystemClock.elapsedRealtime() - (sent.remove(Seal.hex(data.copyOfRange(1, 9))) ?: return)).toInt()
        best[broker] = minOf(best[broker] ?: ms, ms)
        val (i, ping) = best.minBy { it.value }
        _result.value = _result.value.copy(internet = true, server = true, ping = ping, name = Brokers.list.getOrNull(i)?.name.orEmpty())
    }

    /** A network that shows every server another door lets nobody else in either. */
    private fun address(signal: String) {
        if (closed || !signal.startsWith("c\n")) return
        val c = signal.substringAfterLast('\n').split(' ')
        val kind = c.getOrNull(c.indexOf("typ") + 1)
        if (c.size < 8 || kind != "srflx") return
        val ports = outside.getOrPut(c.getOrNull(c.indexOf("rport") + 1).orEmpty() + (if (':' in c[4]) "v6" else "v4")) { HashSet() }
        ports.add(c[5])
        _result.value = _result.value.copy(internet = true, direct = outside.values.any { it.size == 1 })
    }

    fun close() {
        if (closed) return
        closed = true
        main.removeCallbacks(tick)
        net?.close()
        rtc?.close()
    }

    private companion object {
        const val TICK_MS = 500L
        const val ENOUGH_MS = 3000L
        const val LONGEST_MS = 8000L
    }
}
