package com.spellcast.duel.input

import android.os.SystemClock

/**
 * Turns one hand into pen strokes for one [CastInput] slot: maps camera coordinates to the
 * screen (FILL_CENTER crop), smooths the fingertip with its own One Euro filters and detects
 * pinches with hysteresis.
 */
class HandPen(private val input: CastInput, val slot: Int) {
    private val fx = OneEuroFilter()
    private val fy = OneEuroFilter()
    private var pinched = false
    private var releaseFrames = 0
    var lastX = 0f
        private set
    var lastY = 0f
        private set
    var lastSeenMs = 0L
        private set

    val drawing: Boolean get() = pinched

    fun update(obs: HandObs?, frame: HandFrame, viewW: Int, viewH: Int) {
        if (obs == null) {
            lost()
            return
        }
        lastSeenMs = SystemClock.uptimeMillis()
        // FILL_CENTER: scale the image to cover the view, crop the overflow equally.
        val scale = maxOf(viewW.toFloat() / frame.imageW, viewH.toFloat() / frame.imageH)
        val offX = (frame.imageW * scale - viewW) / 2f
        val offY = (frame.imageH * scale - viewH) / 2f
        val sx = obs.tipX * frame.imageW * scale - offX
        val sy = obs.tipY * frame.imageH * scale - offY
        val t = frame.timeMs / 1000.0
        val x = fx.filter(sx, t)
        val y = fy.filter(sy, t)
        lastX = x; lastY = y
        val cursor = input.cursor(slot)
        cursor.visible = true
        cursor.x = x
        cursor.y = y

        if (!pinched) {
            if (obs.pinch < PINCH_DOWN) {
                pinched = true
                releaseFrames = 0
                cursor.pinching = true
                input.begin(slot, x, y, InputSource.AIR)
            }
        } else {
            if (obs.pinch > PINCH_UP) {
                releaseFrames++
                if (releaseFrames >= 2) {
                    pinched = false
                    cursor.pinching = false
                    input.end(slot)
                    return
                }
            } else {
                releaseFrames = 0
            }
            input.move(slot, x, y)
        }
    }

    /** The hand left the frame: finish its stroke. */
    fun lost() {
        input.cursor(slot).visible = false
        if (pinched) { pinched = false; input.cursor(slot).pinching = false; input.end(slot) }
        fx.reset(); fy.reset()
    }

    fun reset() {
        if (pinched) input.cancel(slot)
        pinched = false
        val c = input.cursor(slot)
        c.pinching = false
        c.visible = false
        fx.reset(); fy.reset()
    }

    companion object {
        const val PINCH_DOWN = 0.28f
        const val PINCH_UP = 0.42f
    }
}

/**
 * Routes up to two tracked hands to two pens: slot [CastInput.LEFT] for the user's left hand
 * and [CastInput.RIGHT] for the right hand. A hand that is mid-stroke keeps its slot even if
 * MediaPipe briefly flips its handedness label.
 */
class TwoHandPen(input: CastInput) {
    private val pens = arrayOf(HandPen(input, CastInput.LEFT), HandPen(input, CastInput.RIGHT))
    private var lastTime = -1L

    /** True when a hand was seen in the last 0.6 s. */
    val handRecentlyVisible: Boolean
        get() = pens.any { SystemClock.uptimeMillis() - it.lastSeenMs < 600 }

    fun update(frame: HandFrame?, viewW: Int, viewH: Int) {
        if (frame == null || frame.timeMs == lastTime) return
        lastTime = frame.timeMs
        val hands = frame.hands
        var left: HandObs? = hands.firstOrNull { it.left }
        var right: HandObs? = hands.firstOrNull { !it.left }
        if (hands.size == 1) {
            // Keep continuity: one hand that is close to the other pen's stroke stays with it.
            val h = hands[0]
            val mine = if (h.left) pens[0] else pens[1]
            val other = if (h.left) pens[1] else pens[0]
            if (!mine.drawing && other.drawing) {
                val scale = maxOf(viewW.toFloat() / frame.imageW, viewH.toFloat() / frame.imageH)
                val sx = h.tipX * frame.imageW * scale - (frame.imageW * scale - viewW) / 2f
                val sy = h.tipY * frame.imageH * scale - (frame.imageH * scale - viewH) / 2f
                if (kotlin.math.hypot(sx - other.lastX, sy - other.lastY) < viewW * 0.18f) {
                    if (h.left) { left = null; right = h } else { right = null; left = h }
                }
            }
        }
        pens[0].update(left, frame, viewW, viewH)
        pens[1].update(right, frame, viewW, viewH)
    }

    fun reset() { pens.forEach { it.reset() } }
}
