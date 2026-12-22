package com.spellcast.duel.fx

import android.graphics.Canvas
import android.view.MotionEvent

/** Runs and draws a [Scene] every browser frame (see GameSurface): the phone's GameView without Android. */
class GameView {
    var scene: Scene? = null
    /** Called once if the scene keeps failing: the game stops it and the screen offers a way out. */
    var onBroken: ((entry: String) -> Unit)? = null
    var brokenEntry: String? = null
        private set
    var broken = false
        private set
    /** Smoothed frames per second. */
    var fps = 60f
        private set
    private var failures = 0
    private var last = 0L
    private var lastDrawNs = 0L

    private inline fun guard(what: String, block: () -> Unit) {
        if (broken) return
        try {
            block()
            if (failures > 0) failures--
        } catch (e: Throwable) {
            com.spellcast.duel.diag.ErrorLog.recovered(what, e)
            failures += FAILURE_COST
            if (failures >= BROKEN_AT) {
                broken = true
                val entry = com.spellcast.duel.diag.ErrorLog.note("scene stopped", e)
                brokenEntry = entry
                onBroken?.invoke(entry)
            }
        }
    }

    fun begin() { last = 0L; com.spellcast.duel.diag.FrameLog.begin() }

    /** One step at time [now] (nanoseconds). */
    fun step(now: Long, width: Int, height: Int) {
        val dt = if (last == 0L) 1f / 60f else (now - last) / 1e9f
        last = now
        if (dt > 0f) fps += ((1f / dt.coerceAtLeast(0.001f)) - fps) * 0.05f
        val t0 = System.nanoTime()
        // A browser under load can fall below 20 frames a second: two steps keep the fight in real
        // time, neither longer than the longest one on a phone.
        val whole = dt.coerceIn(0.001f, 2 * LONGEST)
        val steps = if (whole > LONGEST) 2 else 1
        if (width > 0 && height > 0) repeat(steps) { guard("update") { scene?.update(whole / steps, width, height) } }
        com.spellcast.duel.diag.FrameLog.add(dt * 1000f, (System.nanoTime() - t0 + lastDrawNs) / 1e6f)
    }

    fun draw(canvas: Canvas, width: Int, height: Int) {
        val t0 = System.nanoTime()
        guard("draw") { scene?.draw(canvas, width, height) }
        lastDrawNs = System.nanoTime() - t0
    }

    fun touch(event: MotionEvent): Boolean {
        var used = false
        guard("touch") { used = scene?.onTouch(event) ?: false }
        return used
    }

    private companion object {
        const val FAILURE_COST = 10
        const val BROKEN_AT = 300
        const val LONGEST = 0.05f
    }
}
