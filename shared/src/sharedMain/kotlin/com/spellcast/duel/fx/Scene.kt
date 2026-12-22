package com.spellcast.duel.fx

import android.graphics.Canvas
import android.view.MotionEvent

/** Something that is simulated and drawn every frame inside a [GameView]. */
interface Scene {
    /** [dt] in seconds (real time, clamped). */
    fun update(dt: Float, width: Int, height: Int)
    fun draw(canvas: Canvas, width: Int, height: Int)
    fun onTouch(event: MotionEvent): Boolean = false
}
