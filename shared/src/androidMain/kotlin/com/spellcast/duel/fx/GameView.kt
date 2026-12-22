package com.spellcast.duel.fx

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View

/** Something that is simulated and drawn every frame inside a [GameView]. */
interface Scene {
    /** [dt] in seconds (real time, clamped). */
    fun update(dt: Float, width: Int, height: Int)
    fun draw(canvas: Canvas, width: Int, height: Int)
    fun onTouch(event: MotionEvent): Boolean = false
}

/**
 * A hardware-accelerated View driven by Choreographer at the display refresh rate.
 * All game simulation runs on the main thread, synchronized with drawing.
 */
class GameView(context: Context) : View(context), Choreographer.FrameCallback {
    var scene: Scene? = null
    private var lastFrameNs = 0L
    private var running = false

    /**
     * Called once if the scene keeps failing (an error every frame): the game stops the scene
     * and the screen offers a way out instead of the app closing. Single errors are logged and
     * the frame is skipped.
     */
    var onBroken: ((entry: String) -> Unit)? = null
    /** The log entry of the error that stopped the scene. */
    var brokenEntry: String? = null
        private set
    private var failures = 0
    var broken = false
        private set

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

    /** Smoothed frames per second, for the debug overlay. */
    var fps = 60f
        private set

    init {
        isClickable = true
        isFocusable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    // Robolectric fires Choreographer vsyncs instantly, so tests use a timed loop instead.
    private val underTest = android.os.Build.FINGERPRINT == "robolectric"
    private val testTick = object : Runnable {
        override fun run() {
            if (!running) return
            doFrame(android.os.SystemClock.uptimeMillis() * 1_000_000L)
        }
    }

    fun start() {
        if (running) return
        running = true
        lastFrameNs = 0L
        com.spellcast.duel.diag.FrameLog.begin()
        postNext()
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        removeCallbacks(testTick)
    }

    private fun postNext() {
        if (underTest) postDelayed(testTick, 16) else Choreographer.getInstance().postFrameCallback(this)
    }

    private var slowAcc = 0f
    /** How long the last draw took (for the frame log). */
    private var lastDrawNs = 0L

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastFrameNs == 0L) 1f / 60f else ((frameTimeNanos - lastFrameNs) / 1e9f)
        lastFrameNs = frameTimeNanos
        // The profile extras' weak-phone test: about 22 frames a second.
        if (com.spellcast.duel.diag.Extras.live.lowEnd && !underTest) {
            slowAcc += dt.coerceAtLeast(0f)
            if (slowAcc < SLOW_FRAME) { postNext(); return }
            val step = slowAcc
            slowAcc = 0f
            fps += ((1f / step.coerceAtLeast(0.001f)) - fps) * 0.05f
            if (width > 0 && height > 0) guard("update") { scene?.update(step.coerceIn(0.001f, 0.1f), width, height) }
            invalidate()
            postNext()
            return
        }
        val clamped = dt.coerceIn(0.001f, 0.05f)
        if (dt > 0f) fps += ((1f / dt.coerceAtLeast(0.001f)) - fps) * 0.05f
        val t0 = System.nanoTime()
        if (width > 0 && height > 0) guard("update") { scene?.update(clamped, width, height) }
        com.spellcast.duel.diag.FrameLog.add(dt * 1000f, (System.nanoTime() - t0 + lastDrawNs) / 1e6f)
        invalidate()
        postNext()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val t0 = System.nanoTime()
        guard("draw") { scene?.draw(canvas, width, height) }
        lastDrawNs = System.nanoTime() - t0
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        var used = false
        guard("touch") { used = scene?.onTouch(event) ?: false }
        return used
    }

    private companion object {
        const val SLOW_FRAME = 1f / 22f
        /** An error costs this much; a good frame takes one off. Errors on 30 frames in a row stop the scene. */
        const val FAILURE_COST = 10
        const val BROKEN_AT = 300
    }
}
