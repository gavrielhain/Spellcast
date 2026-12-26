package com.spellcast.duel.fx

import android.content.Context

private fun jsListen(f: (Double, Double) -> Unit): Unit = js("{ window.addEventListener('deviceorientation', function (e) { if (e.gamma !== null && e.beta !== null) f(e.gamma, e.beta); }); }")
private fun jsAsk(): Unit = js("{ var d = window.DeviceOrientationEvent; if (d && d.requestPermission) d.requestPermission().catch(function () {}); }")

/** The phone's tilt in a browser (see the Android one). Computers simply never report any. */
object Tilt {
    var x = 0f; private set
    var y = 0f; private set
    private var restX = 0f
    private var restY = 0f
    private var fresh = true
    private var listening = false
    private var holders = 0

    var enabled = true
        set(v) { field = v; if (!v) { x = 0f; y = 0f; fresh = true } }

    fun init(@Suppress("UNUSED_PARAMETER") context: Context) {
        if (listening) return
        listening = true
        jsListen { gamma, beta ->
            if (enabled && holders > 0) {
                val ax = (gamma / 60.0).toFloat(); val ay = (beta / 60.0).toFloat()
                if (fresh) { fresh = false; restX = ax; restY = ay }
                restX += (ax - restX) * 0.004f; restY += (ay - restY) * 0.004f
                x += (((ax - restX) * 2.4f).coerceIn(-1f, 1f) - x) * 0.1f
                y += (((ay - restY) * 2.4f).coerceIn(-1f, 1f) - y) * 0.1f
            }
        }
    }
    fun hold() { holders++ }
    fun drop() { holders = (holders - 1).coerceAtLeast(0) }
    fun awake(@Suppress("UNUSED_PARAMETER") on: Boolean) = Unit
    /** iPhones let a page feel the tilt only after the player allows it, from a tap. */
    fun ask() = jsAsk()
}
