package com.spellcast.duel.fx

import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * A real two-pass bloom on the GPU: the glowing things of a frame (spells, particles, rings,
 * bolts) are recorded a second time at a quarter of the resolution, blurred twice (a tight
 * glow and a wide halo) and added back over the picture. Needs Android 12 (RenderEffect) and a
 * hardware canvas; elsewhere [begin] returns null and the cheaper radial-gradient bloom of
 * [ScreenFx] is all there is.
 */
class Bloom {
    private val impl: Any? = if (Build.VERSION.SDK_INT >= 31) Impl() else null

    /** How strong the halo is (0 = off). The quality setting turns it off on LOW. */
    var strength = 1f

    /**
     * Starts recording the glowing layer of a [w] x [h] frame drawn on [canvas]. Returns the
     * canvas to draw it into (already scaled), or null when bloom is not available.
     */
    fun begin(canvas: Canvas, w: Int, h: Int): Canvas? {
        if (strength <= 0f || impl == null || !canvas.isHardwareAccelerated || w <= 0 || h <= 0) return null
        return (impl as Impl).begin(w, h)
    }

    /** Ends the recording and adds the blurred glow over [canvas]. */
    fun end(canvas: Canvas, w: Int, h: Int) {
        if (impl == null) return
        (impl as Impl).end(canvas, w, h, strength)
    }

    @RequiresApi(31)
    private class Impl {
        private val src = RenderNode("bloom-src")
        private val tight = RenderNode("bloom-tight")
        private val wide = RenderNode("bloom-wide")
        private val add = Paint().apply { blendMode = BlendMode.PLUS }
        private var lastW = -1
        private var lastH = -1

        fun begin(w: Int, h: Int): Canvas {
            val sw = (w / SCALE).coerceAtLeast(1)
            val sh = (h / SCALE).coerceAtLeast(1)
            if (sw != lastW || sh != lastH) {
                lastW = sw; lastH = sh
                src.setPosition(0, 0, sw, sh)
                tight.setPosition(0, 0, sw, sh)
                wide.setPosition(0, 0, sw, sh)
                tight.setRenderEffect(RenderEffect.createBlurEffect(TIGHT, TIGHT, Shader.TileMode.DECAL))
                wide.setRenderEffect(RenderEffect.createBlurEffect(WIDE, WIDE, Shader.TileMode.DECAL))
            }
            val c = src.beginRecording(sw, sh)
            c.scale(1f / SCALE, 1f / SCALE)
            return c
        }

        fun end(canvas: Canvas, w: Int, h: Int, strength: Float) {
            src.endRecording()
            for (n in arrayOf(tight, wide)) {
                val c = n.beginRecording(lastW, lastH)
                c.drawRenderNode(src)
                n.endRecording()
            }
            add.alpha = (255 * (0.55f * strength).coerceIn(0f, 1f)).toInt()
            tight.setUseCompositingLayer(true, add)
            val addWide = Paint().apply { blendMode = BlendMode.PLUS; alpha = (255 * (0.4f * strength).coerceIn(0f, 1f)).toInt() }
            wide.setUseCompositingLayer(true, addWide)
            canvas.save()
            canvas.scale(SCALE.toFloat(), SCALE.toFloat())
            canvas.drawRenderNode(wide)
            canvas.drawRenderNode(tight)
            canvas.restore()
        }
    }

    companion object {
        /** The glow layer is a quarter of the screen's width and height. */
        const val SCALE = 4
        /** Blur radii in glow-layer pixels (x4 on screen). */
        const val TIGHT = 3f
        const val WIDE = 12f
    }
}
