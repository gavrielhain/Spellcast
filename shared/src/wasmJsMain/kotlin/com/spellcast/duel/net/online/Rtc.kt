package com.spellcast.duel.net.online

import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.khronos.webgl.toInt8Array

// The browser's own WebRTC; the few lines around it are scRtc in page.js.
private fun jsRtc(offers: Boolean, stun: String, signal: (String) -> Unit, opened: () -> Unit, bytes: (Int8Array) -> Unit, closed: (String) -> Unit): JsAny? =
    js("(window.scRtc ? window.scRtc(offers, stun, signal, opened, bytes, closed) : null)")
private fun jsSignal(r: JsAny, text: String): Unit = js("r.signal(text)")
private fun jsSend(r: JsAny, b: Int8Array, fast: Boolean): Unit = js("r.send(b, fast)")
private fun jsClose(r: JsAny): Unit = js("r.close()")

internal fun openRtc(offers: Boolean, listener: Rtc.Listener): Rtc? {
    val r = jsRtc(offers, Rtcs.STUN.joinToString(" "), { listener.signal(it) }, { listener.opened() }, { listener.bytes(it.toByteArray()) }, { listener.closed(it) }) ?: return null
    return object : Rtc {
        override fun signal(text: String) = jsSignal(r, text)
        override fun send(data: ByteArray, fast: Boolean) = jsSend(r, data.toInt8Array(), fast)
        override fun close() = jsClose(r)
    }
}
