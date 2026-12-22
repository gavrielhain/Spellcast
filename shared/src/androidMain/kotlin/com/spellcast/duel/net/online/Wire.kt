package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.LinkedBlockingQueue
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.concurrent.thread

internal fun openWire(broker: Broker, listener: Wire.Listener): Wire = SocketWire(URI(broker.url), listener)

/**
 * A small WebSocket client (RFC 6455, binary messages only) on Android's own TLS sockets: the
 * game talks to the brokers exactly as a browser does, without another library in the app.
 */
internal class SocketWire(private val uri: URI, private val listener: Wire.Listener) : Wire {
    private val main = Handler(Looper.getMainLooper())
    /** What waits to be written; an empty one ends the writer. */
    private val out = LinkedBlockingQueue<ByteArray>()
    @Volatile private var socket: Socket? = null
    @Volatile private var done = false

    init { thread(name = "wire-in", isDaemon = true) { run() } }

    private fun run() {
        try {
            val secure = uri.scheme == "wss"
            val port = if (uri.port > 0) uri.port else if (secure) 443 else 80
            val plain = Socket()
            socket = plain
            plain.connect(InetSocketAddress(uri.host, port), TIMEOUT_MS)
            plain.soTimeout = TIMEOUT_MS
            val s = if (!secure) plain else ((SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(plain, uri.host, port, true) as SSLSocket).also {
                // Without this the certificate's name would not be compared with the address.
                it.sslParameters = it.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
                it.startHandshake()
            }
            socket = s
            s.tcpNoDelay = true
            val input = s.getInputStream().buffered()
            greet(s, input)
            s.soTimeout = 0
            thread(name = "wire-out", isDaemon = true) { write(s) }
            main.post { if (!done) listener.opened() }
            read(DataInputStream(input))
            end("closed")
        } catch (e: Exception) {
            end(e.javaClass.simpleName)
        }
    }

    private fun greet(s: Socket, input: InputStream) {
        val key = Base64.getEncoder().encodeToString(Seal.random(16))
        val path = uri.rawPath.ifEmpty { "/" }
        s.getOutputStream().run {
            write(("GET $path HTTP/1.1\r\nHost: ${uri.host}${if (uri.port > 0) ":${uri.port}" else ""}\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n" +
                "Sec-WebSocket-Key: $key\r\nSec-WebSocket-Version: 13\r\nSec-WebSocket-Protocol: mqtt\r\n\r\n").toByteArray())
            flush()
        }
        val status = line(input)
        if (status.split(' ').getOrNull(1) != "101") throw IOException("refused")
        val expected = Base64.getEncoder().encodeToString(
            MessageDigest.getInstance("SHA-1").digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").toByteArray())
        )
        var ok = false
        for (i in 0 until 100) {
            val l = line(input)
            if (l.isEmpty()) { if (ok) return else break }
            if (l.substringBefore(':').trim().equals("Sec-WebSocket-Accept", true) && l.substringAfter(':').trim() == expected) ok = true
        }
        throw IOException("not a websocket")
    }

    private fun line(input: InputStream): String {
        val b = StringBuilder()
        while (true) {
            val c = input.read()
            if (c < 0) throw IOException("ended")
            if (c == '\n'.code) return b.toString().trimEnd('\r')
            if (b.length > 8000) throw IOException("too long")
            b.append(c.toChar())
        }
    }

    private fun read(i: DataInputStream) {
        while (!done) {
            val head = i.readUnsignedByte()
            val second = i.readUnsignedByte()
            var len = (second and 0x7F).toLong()
            if (len == 126L) len = i.readUnsignedShort().toLong() else if (len == 127L) len = i.readLong()
            if (len !in 0..MAX_FRAME || second and 0x80 != 0) throw IOException("bad frame")
            val data = ByteArray(len.toInt()).also { i.readFully(it) }
            when (head and 0x0F) {
                // MQTT is a stream: the pieces of a message can be handed over as they come.
                0, 1, 2 -> main.post { if (!done) listener.bytes(data) }
                8 -> return
                9 -> out.add(frame(10, data))
            }
        }
    }

    private fun write(s: Socket) {
        try {
            val o = s.getOutputStream()
            while (true) {
                val b = out.take()
                if (b.isEmpty()) break
                o.write(b)
                o.flush()
            }
        } catch (e: Exception) {
            end("write")
        }
        runCatching { s.close() }
    }

    /** Everything a client sends must be masked. */
    private fun frame(kind: Int, data: ByteArray): ByteArray {
        val n = data.size
        val head = when {
            n < 126 -> byteArrayOf((0x80 or kind).toByte(), (0x80 or n).toByte())
            n < 65536 -> byteArrayOf((0x80 or kind).toByte(), (0x80 or 126).toByte(), (n shr 8).toByte(), n.toByte())
            else -> byteArrayOf((0x80 or kind).toByte(), (0x80 or 127).toByte(), 0, 0, 0, 0, (n shr 24).toByte(), (n shr 16).toByte(), (n shr 8).toByte(), n.toByte())
        }
        val mask = Seal.random(4)
        return head + mask + ByteArray(n) { (data[it].toInt() xor mask[it and 3].toInt()).toByte() }
    }

    private fun end(why: String) {
        if (done) return
        done = true
        out.add(ByteArray(0))
        runCatching { socket?.close() }
        main.post { listener.closed(why) }
    }

    override fun send(bytes: ByteArray) { if (!done) out.add(frame(2, bytes)) }

    /** What was sent before goes out first; the socket closes after it. */
    override fun close() {
        if (done) return
        done = true
        out.add(frame(8, ByteArray(0)))
        out.add(ByteArray(0))
        // Not connected yet: nothing is waiting to go out.
        if (socket?.isConnected != true) runCatching { socket?.close() }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
        const val MAX_FRAME = 1024 * 1024L
    }
}
