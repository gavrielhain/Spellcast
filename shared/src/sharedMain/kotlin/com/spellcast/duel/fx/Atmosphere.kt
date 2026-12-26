package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.game.GraphicsQuality
import kotlin.math.sin

/**
 * Light over the arena: the opponent's own key light, a fill light from the player's side and a vignette
 * (the scenery itself is on fx/scenery/Stage).
 */
class Atmosphere {
    private val add = FxAssets.additive()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var vignette: Shader? = null
    private var vw = 0
    private var vh = 0

    /** Behind the fighters, over the arena. [foeColor] null = no single opponent to light. */
    fun drawBack(
        c: Canvas, w: Int, h: Int, dp: Float, time: Float, quality: GraphicsQuality, camera: Boolean,
        foeX: Float, foeY: Float, foeColor: Int?, meY: Float, meColor: Int,
    ) {
        val k = (if (camera) 0.5f else 1f) * when (quality) { GraphicsQuality.LOW -> 0.6f; GraphicsQuality.MEDIUM -> 0.85f; GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> 1f }
        // Key light: the opponent glows on its part of the arena.
        if (foeColor != null) {
            val pulse = 0.85f + 0.15f * sin(time * 1.3f)
            glow(c, foeX, foeY + 40f * dp, 280f * dp, foeColor, 0.19f * k * pulse)
        }
        // Fill light from the player's side, low on the screen.
        glow(c, w / 2f, meY + 60f * dp, w * 0.75f, meColor, 0.1f * k)
    }

    /** In front of the fighters: the vignette. */
    fun drawFront(c: Canvas, w: Int, h: Int, camera: Boolean) {
        // Vignette: the corners fall into shadow and draw the eye to the middle.
        if (vignette == null || vw != w || vh != h) {
            vw = w; vh = h
            val r = kotlin.math.hypot(w / 2f, h / 2f)
            vignette = RadialGradient(
                w / 2f, h * 0.46f, r, intArrayOf(0, 0, 0x40000000, 0x90000000.toInt()), floatArrayOf(0f, 0.55f, 0.85f, 1f), Shader.TileMode.CLAMP,
            )
        }
        paint.shader = vignette
        paint.alpha = if (camera) 140 else 255
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.alpha = 255
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) {
        add.color = ParticleSystem.withAlpha(color, a.coerceIn(0f, 1f))
        rect.set(x - r, y - r, x + r, y + r)
        c.drawBitmap(FxAssets.glow, null, rect, add)
    }
}
