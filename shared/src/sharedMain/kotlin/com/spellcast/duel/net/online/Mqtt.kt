package com.spellcast.duel.net.online

/**
 * The little of MQTT 3.1.1 the game needs (connect, subscribe, publish at QoS 0, ping), as bytes
 * in and bytes out. It never touches the network itself, so tests can run it without one.
 */
internal object Mqtt {
    const val KEEP_ALIVE_S = 30

    sealed class Packet {
        /** The broker's answer to connect: 0 is welcome. */
        class Connected(val code: Int) : Packet()
        class Subscribed(val ok: Boolean) : Packet()
        class Message(val topic: String, val data: ByteArray) : Packet()
        object Pong : Packet()
    }

    fun connect(clientId: String, user: String? = null, password: String? = null): ByteArray {
        val flags = 0x02 or (if (user != null) 0x80 else 0) or (if (password != null) 0x40 else 0)
        var body = text("MQTT") + byteArrayOf(4, flags.toByte(), 0, KEEP_ALIVE_S.toByte()) + text(clientId)
        if (user != null) body += text(user)
        if (password != null) body += text(password)
        return packet(0x10, body)
    }

    fun subscribe(id: Int, topic: String) = packet(0x82, byteArrayOf((id shr 8).toByte(), id.toByte()) + text(topic) + byteArrayOf(0))
    fun publish(topic: String, data: ByteArray) = packet(0x30, text(topic) + data)
    fun ping() = byteArrayOf(0xC0.toByte(), 0)
    fun disconnect() = byteArrayOf(0xE0.toByte(), 0)

    private fun text(s: String): ByteArray {
        val b = s.encodeToByteArray()
        return byteArrayOf((b.size shr 8).toByte(), b.size.toByte()) + b
    }

    private fun packet(head: Int, body: ByteArray): ByteArray {
        val len = ArrayList<Byte>()
        var n = body.size
        do {
            var d = n and 0x7F
            n = n shr 7
            if (n > 0) d = d or 0x80
            len.add(d.toByte())
        } while (n > 0)
        return byteArrayOf(head.toByte()) + len.toByteArray() + body
    }

    /** Cuts the incoming bytes into packets: one chunk may hold several, or a piece of one. */
    class Reader(private val maxPacket: Int = 64 * 1024) {
        private var buf = ByteArray(0)

        /** Throws [IllegalStateException] when the other side does not speak MQTT (or sends too much). */
        fun feed(chunk: ByteArray): List<Packet> {
            buf += chunk
            val out = ArrayList<Packet>()
            while (true) {
                var len = 0
                var i = 1
                while (true) {
                    if (i >= buf.size) return out
                    check(i <= 4) { "bad length" }
                    val d = buf[i].toInt()
                    len = len or ((d and 0x7F) shl (7 * (i - 1)))
                    i++
                    if (d and 0x80 == 0) break
                }
                check(len <= maxPacket) { "too long" }
                if (buf.size < i + len) return out
                val head = buf[0].toInt() and 0xFF
                val body = buf.copyOfRange(i, i + len)
                buf = buf.copyOfRange(i + len, buf.size)
                parse(head, body)?.let { out.add(it) }
            }
        }

        private fun parse(head: Int, b: ByteArray): Packet? = when (head shr 4) {
            2 -> { check(b.size >= 2); Packet.Connected(b[1].toInt() and 0xFF) }
            3 -> {
                check(b.size >= 2)
                val n = ((b[0].toInt() and 0xFF) shl 8) or (b[1].toInt() and 0xFF)
                val from = 2 + n + (if (head and 0x06 != 0) 2 else 0)
                check(from <= b.size)
                Packet.Message(b.decodeToString(2, 2 + n), b.copyOfRange(from, b.size))
            }
            9 -> { check(b.size >= 3); Packet.Subscribed(b[2].toInt() and 0x80 == 0) }
            13 -> Packet.Pong
            else -> null
        }
    }
}
