package com.spellcast.duel.audio

import android.content.Context

private fun jsVibrate(pattern: String): Unit = js("{ if (navigator.vibrate) try { navigator.vibrate(JSON.parse(pattern)); } catch (e) {} }")

/** The phone's vibration through the browser, where it has it (no strengths, only times). */
internal object Vibration {
    fun init(context: Context) = Unit

    fun play(timings: LongArray, amps: IntArray) {
        // The browser's pattern starts with a buzz, Android's with a pause: a leading pause is dropped.
        val from = if (timings.isNotEmpty() && timings[0] == 0L) 1 else return
        // Times whose strength is zero are pauses; neighbors of one kind are joined.
        val out = ArrayList<Long>()
        var on = true
        for (i in from until timings.size) {
            val buzz = amps[i] > 0
            if (out.isEmpty() || buzz != on) out.add(timings[i]) else out[out.size - 1] += timings[i]
            on = buzz
        }
        if (out.isNotEmpty()) jsVibrate(out.joinToString(",", "[", "]"))
    }
}
