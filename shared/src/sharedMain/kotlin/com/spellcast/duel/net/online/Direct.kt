package com.spellcast.duel.net.online

import android.os.SystemClock
import com.spellcast.duel.net.NetLog
import com.spellcast.duel.net.ReliableLink

/**
 * A connection straight between two devices (WebRTC data channels), made by the platform: an
 * ordered channel that loses nothing, and a fast one that never waits for what was lost.
 */
internal interface Rtc {
    /** What the other side said through the room (see [Listener.signal]). */
    fun signal(text: String)
    /** Sends on the fast or on the ordered channel; what cannot go out at once is dropped from the fast one. */
    fun send(data: ByteArray, fast: Boolean)
    fun close()

    /** Everything arrives on the main thread. */
    interface Listener {
        /** For the other side: connection details, to pass on through the room. */
        fun signal(text: String)
        fun opened()
        fun bytes(b: ByteArray)
        fun closed(why: String)
    }
}

internal object Rtcs {
    /** Public servers that only tell a device its own address on the internet; the game never passes through them. */
    val STUN = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun.cloudflare.com:3478",
        "stun:global.stun.twilio.com:3478",
        "stun:stun.nextcloud.com:443",
    )
    /** Null where the device cannot do it. Tests replace it. */
    var open: (offers: Boolean, Rtc.Listener) -> Rtc? = ::openRtc
}

/**
 * Tries to give one pair of devices a direct connection, and to give it back after it broke. The
 * two agree on it by sealed messages through the room ([signal]); one of them [offers]. Until it is
 * up, and whenever it is not, the game goes through a broker.
 */
internal class Direct(private val offers: Boolean, signal: (ByteArray) -> Unit, private val onBytes: (ByteArray) -> Unit, private val onChange: () -> Unit) {
    private fun now() = SystemClock.elapsedRealtime()
    private val talk = ReliableLink(sendRaw = signal, deliver = ::heard, clock = ::now)
    private var rtc: Rtc? = null
    /** Which try this is; what belongs to an older one is ignored. */
    private var attempt = 0
    private var since = 0L
    private var nextTry = 0L
    private var fails = 0
    private var ended = false

    var open = false
        private set
    /** Being set up right now. */
    val trying get() = rtc != null && !open
    /** At least one try ended without a connection. */
    val failed get() = fails > 0

    fun start() { if (offers && attempt == 0) begin(1) }

    fun send(data: ByteArray, fast: Boolean) { rtc?.send(data, fast) }

    fun signalled(b: ByteArray) { if (!ended) talk.receive(b) }

    /** The connection stopped answering (another network, a phone that slept): a new one. */
    fun again() {
        if (!offers || !open) return
        NetLog.log("direct", "silent, trying again")
        begin(attempt + 1)
    }

    private fun begin(n: Int) {
        drop()
        attempt = n
        since = now()
        nextTry = 0L
        rtc = Rtcs.open(offers, object : Rtc.Listener {
            private val current get() = attempt == n && !ended
            override fun signal(text: String) { if (current) talk.send(byteArrayOf((n shr 8).toByte(), n.toByte()) + text.encodeToByteArray()) }
            override fun opened() {
                if (!current || open) return
                open = true; fails = 0
                NetLog.log("direct", "open after ${now() - since} ms (try $n)")
                onChange()
            }
            override fun bytes(b: ByteArray) { if (current) onBytes(b) }
            override fun closed(why: String) { if (current) lost(why) }
        })
        if (rtc == null) { NetLog.log("direct", "not possible on this device"); nextTry = Long.MAX_VALUE }
        onChange()
    }

    private fun heard(b: ByteArray) {
        if (ended || b.size < 3) return
        val n = ((b[0].toInt() and 255) shl 8) or (b[1].toInt() and 255)
        if (n > attempt && !offers) begin(n)
        if (n == attempt) rtc?.signal(b.decodeToString(2, b.size))
    }

    private fun lost(why: String) {
        NetLog.log("direct", "${if (open) "lost" else "failed"} after ${now() - since} ms: $why")
        val was = open
        drop()
        // A connection that worked is worth another try at once; one that never did, later and later.
        if (!was) fails++
        nextTry = now() + if (was) 500L else RETRY_MS[(fails - 1).coerceIn(0, RETRY_MS.size - 1)]
        onChange()
    }

    private fun drop() { val r = rtc; rtc = null; open = false; r?.close() }

    fun tick() {
        if (ended) return
        talk.tick()
        val t = now()
        if (trying && t - since > GIVE_UP_MS) lost("no way through")
        if (offers && rtc == null && nextTry in 1..t) begin(attempt + 1)
    }

    fun close() { ended = true; drop() }

    companion object {
        /** Some networks let no direct connection through; the broker carries the game meanwhile. */
        const val GIVE_UP_MS = 8000L
        private val RETRY_MS = longArrayOf(15_000, 30_000, 60_000)
    }
}
