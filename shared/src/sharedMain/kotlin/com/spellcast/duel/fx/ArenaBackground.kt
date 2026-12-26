package com.spellcast.duel.fx

import android.graphics.Canvas
import com.spellcast.duel.fx.scenery.Place
import com.spellcast.duel.fx.scenery.Stage
import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Element
import com.spellcast.duel.game.GraphicsQuality

/**
 * The scenery behind a fight. It shows the [Place] of the [arena] (or the campaign world given with
 * [show]) on a [Stage]: painted depth layers that slide against each other, with everything alive between them.
 */
class ArenaBackground {
    val stage = Stage()
    var arena: Arena = Arena.TOWER
        set(v) { field = v; if (!world) stage.place = Place.of(v) }
    private var world = false

    /** A campaign world in a boss's version (or, with [mega], the mega boss's own). */
    fun show(place: Place, mega: Boolean, accent: Int) { world = true; stage.place = place; stage.boss(true, mega, accent) }

    var quality: GraphicsQuality by stage::quality
    /** Over the camera feed: the scenery frames the picture. */
    var camera: Boolean by stage::camera
    /** 0..1: how busy the spell effects are right now. */
    var load: Float by stage::load
    /** -1..1: where the player's hand is; the layers slide a little against it. */
    var parallaxTarget: Float by stage::lean

    /** A shockwave warping the arena, in screen coordinates (set every frame; amp 0 = none). */
    var waveX: Float by stage::waveX
    var waveY: Float by stage::waveY
    var waveR: Float by stage::waveR
    var waveAmp: Float by stage::waveAmp

    /** Number of live background particles (tests and the debug overlay). */
    val moteCount get() = stage.moteCount
    fun parallaxNow() = stage.view

    /** True once after the ground rumbles (the scene shakes the screen and plays the sound). */
    fun takeRumble() = stage.takeRumble()

    fun onImpact(x: Float, y: Float, color: Int, strength: Float, element: Element? = null, floorY: Float = 0f) = stage.onImpact(x, y, color, strength, element, floorY)
    fun update(dt: Float) = stage.update(dt)
    /** Everything behind the fighters; [drawFront] comes after them. */
    fun draw(canvas: Canvas, width: Int, height: Int) = stage.draw(canvas, width, height)
    fun drawFront(canvas: Canvas) = stage.drawFront(canvas)
    /** Frees the painted layers (when the fight's screen closes). */
    fun release() { stage.closed = true; stage.release() }
    fun open() { stage.closed = false }
}
