package com.spellcast.duel.net.online

import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.khronos.webgl.toInt8Array

private fun jsOpen(url: String, opened: () -> Unit, bytes: (Int8Array) -> Unit, closed: (Int) -> Unit): JsAny = js(
    """{
    var w = new WebSocket(url, 'mqtt');
    w.binaryType = 'arraybuffer';
    w.onopen = function () { opened(); };
    w.onmessage = function (e) { if (typeof e.data !== 'string') bytes(new Int8Array(e.data)); };
    w.onclose = function (e) { closed(e.code); };
    return w;
    }"""
)
private fun jsSend(w: JsAny, b: Int8Array): Unit = js("{ if (w.readyState === 1) w.send(b); }")
private fun jsClose(w: JsAny): Unit = js("w.close()")

internal fun openWire(broker: Broker, listener: Wire.Listener): Wire {
    val w = jsOpen(broker.url, { listener.opened() }, { listener.bytes(it.toByteArray()) }, { listener.closed("code $it") })
    return object : Wire {
        override fun send(bytes: ByteArray) = jsSend(w, bytes.toInt8Array())
        override fun close() = jsClose(w)
    }
}
