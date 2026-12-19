package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.GraphicsQuality
import kotlin.math.max
import kotlin.math.sin

/**
 * Light and depth over the arena: the opponent's own key light, a fill light from the player's side,
 * slow shafts of light from above, a vignette, and big out-of-focus motes in front of everything that
 * drift with a stronger parallax than the arena. Each part scales with the graphics quality.
 */
class Atmosphere {
    private val add = FxAssets.additive()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val path = android.graphics.Path()
    private var vignette: Shader? = null
    private var vw = 0
    private var vh = 0

    private val n = 9
    private val bx = FloatArray(n) { (it * 0.37f + 0.11f) % 1f }
    private val by = FloatArray(n) { (it * 0.61f + 0.23f) % 1f }
    private val bs = FloatArray(n) { 0.6f + (it * 0.53f % 1f) * 0.9f }
    private val bp = FloatArray(n) { it * 1.7f }

    private fun ray(arena: Arena): Int = when (arena) {
        Arena.TOWER, Arena.LIBRARY -> 0xFFFFE2A8.toInt()
        Arena.VOLCANO -> 0xFFFF9A50.toInt()
        Arena.CAVE -> 0xFF9AE8FF.toInt()
        Arena.SKY -> 0xFFFFFFFF.toInt()
    }

    private fun mote(arena: Arena): Int = when (arena) {
        Arena.TOWER, Arena.LIBRARY -> 0xFFFFD08A.toInt()
        Arena.VOLCANO -> 0xFFFF7A3A.toInt()
        Arena.CAVE -> 0xFF8AE0FF.toInt()
        Arena.SKY -> 0xFFE8F4FF.toInt()
    }

    /** Behind the fighters, over the arena. [foeColor] null = no single opponent to light. */
    fun drawBack(
        c: Canvas, w: Int, h: Int, dp: Float, time: Float, arena: Arena, quality: GraphicsQuality, camera: Boolean,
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
        // Shafts of light from above, swaying slowly.
        if (quality >= GraphicsQuality.HIGH && !camera) {
            val col = ray(arena)
            for (i in 0 until 4) {
                val x = w * (0.12f + i * 0.26f) + sin(time * 0.21f + i * 1.9f) * 30f * dp
                val a = 0.055f + 0.03f * sin(time * 0.37f + i * 2.3f)
                val wTop = 26f * dp
                val wBot = 110f * dp
                val len = h * 0.7f
                paint.shader = LinearGradient(0f, 0f, 0f, len, ParticleSystem.withAlpha(col, max(0f, a)), 0, Shader.TileMode.CLAMP)
                path.rewind()
                path.moveTo(x - wTop, 0f)
                path.lineTo(x + wTop, 0f)
                path.lineTo(x + wBot + 0.25f * len, len)
                path.lineTo(x - wBot + 0.25f * len, len)
                path.close()
                c.drawPath(path, paint)
                paint.shader = null
            }
        }
    }

    /** In front of the fighters: out-of-focus motes and the vignette. [parallax] is the arena's, -1..1. */
    fun drawFront(c: Canvas, w: Int, h: Int, dp: Float, time: Float, arena: Arena, quality: GraphicsQuality, camera: Boolean, parallax: Float) {
        val count = when (quality) { GraphicsQuality.LOW -> 0; GraphicsQuality.MEDIUM -> 4; GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> n }
        val col = mote(arena)
        for (i in 0 until count) {
            // Each drifts up slowly and wraps; nearer ones (bigger) move more with the parallax.
            val y = ((by[i] - time * 0.012f * bs[i]) % 1f + 1f) % 1f
            val x = ((bx[i] + sin(time * 0.15f + bp[i]) * 0.03f - parallax * 0.09f * bs[i]) % 1f + 1f) % 1f
            val r = (34f + 40f * bs[i]) * dp
            val a = (0.05f + 0.04f * sin(time * 0.8f + bp[i])) * (if (camera) 0.5f else 1f)
            glow(c, x * w, y * h, r, col, max(0f, a))
        }
        // Vignette: the corners fall into shadow and draw the eye to the middle.
        if (vignette == null || vw != w || vh != h) {
            vw = w; vh = h
            val r = kotlin.math.hypot(w / 2f, h / 2f)
            vignette = RadialGradient(
                w / 2f, h * 0.46f, r, intArrayOf(0, 0, 0x66000000, 0xB0000000.toInt()), floatArrayOf(0f, 0.55f, 0.85f, 1f), Shader.TileMode.CLAMP,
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
