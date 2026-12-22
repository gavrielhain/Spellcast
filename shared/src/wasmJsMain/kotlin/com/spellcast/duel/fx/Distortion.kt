package com.spellcast.duel.fx

import android.graphics.Canvas
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

/**
 * Heat haze and shockwave distortion on the GPU (graphics quality Ultra): the frame is
 * recorded once, then drawn through a small shader that bends it around hot spots (fire shots,
 * fresh explosions) and pushes it outwards along expanding shockwave rings.
 *
 * Anything that goes wrong (an old driver, a shader that will not compile) turns it off for good,
 * and the frame is simply drawn as is.
 */
class Distortion {
    private val impl: Impl? = runCatching { Impl() }.getOrNull()
    private var broken = false

    private val spots = FloatArray(MAX_SPOTS * 4)
    private val waves = FloatArray(MAX_WAVES * 4)
    private var nSpots = 0
    private var nWaves = 0

    /** Clears this frame's hot spots and waves. */
    fun reset() { nSpots = 0; nWaves = 0 }

    /** A hot spot at ([x], [y]) bending the picture within [radius] by up to [strength] pixels. */
    fun spot(x: Float, y: Float, radius: Float, strength: Float) {
        if (nSpots >= MAX_SPOTS || strength <= 0f) return
        val i = nSpots++ * 4
        spots[i] = x; spots[i + 1] = y; spots[i + 2] = radius; spots[i + 3] = strength
    }

    /** A shockwave ring of [radius] around ([x], [y]) pushing the picture out by up to [strength] pixels. */
    fun wave(x: Float, y: Float, radius: Float, strength: Float) {
        if (nWaves >= MAX_WAVES || strength <= 0f) return
        val i = nWaves++ * 4
        waves[i] = x; waves[i + 1] = y; waves[i + 2] = radius; waves[i + 3] = strength
    }

    val pending: Int get() = nSpots + nWaves

    /** True if this phone can bend the picture on [canvas]. */
    fun available(canvas: Canvas): Boolean = impl != null && !broken && canvas.isHardwareAccelerated

    /** Starts recording the frame when there is something to bend; null = draw straight to [canvas]. */
    fun begin(canvas: Canvas, w: Int, h: Int): Canvas? {
        if (pending == 0 || !available(canvas) || w <= 0 || h <= 0) return null
        return try {
            impl!!.begin(w, h)
        } catch (e: Throwable) {
            broken = true; null
        }
    }

    /** Ends the recording and draws it bent onto [canvas]. */
    fun end(canvas: Canvas, time: Float) {
        for (i in nSpots * 4 until spots.size) spots[i] = 0f
        for (i in nWaves * 4 until waves.size) waves[i] = 0f
        try {
            impl!!.end(canvas, spots, waves, time)
        } catch (e: Throwable) {
            broken = true
            com.spellcast.duel.diag.ErrorLog.recovered("distortion", e)
        }
    }

    private class Impl {
        private val shader = RuntimeShaderBuilder(RuntimeEffect.makeForShader(DISTORTION_SHADER))
        private val recorder = PictureRecorder()
        private var area = Rect.makeWH(1f, 1f)
        private val paint = Paint()

        fun begin(w: Int, h: Int): Canvas {
            area = Rect.makeWH(w.toFloat(), h.toFloat())
            return Canvas(recorder.beginRecording(area))
        }

        fun end(canvas: Canvas, spots: FloatArray, waves: FloatArray, time: Float) {
            val pic = recorder.finishRecordingAsPicture()
            for (i in 0 until MAX_SPOTS) shader.uniform("s$i", spots[i * 4], spots[i * 4 + 1], spots[i * 4 + 2], spots[i * 4 + 3])
            for (i in 0 until MAX_WAVES) shader.uniform("w$i", waves[i * 4], waves[i * 4 + 1], waves[i * 4 + 2], waves[i * 4 + 3])
            shader.uniform("time", time % 100f)
            paint.imageFilter = ImageFilter.makeRuntimeShader(shader, "content", null)
            canvas.sk.saveLayer(area, paint)
            canvas.sk.drawPicture(pic)
            canvas.sk.restore()
            pic.close()
        }
    }

    companion object {
        const val MAX_SPOTS = 6
        const val MAX_WAVES = 3
        val SHADER: String get() = DISTORTION_SHADER
    }
}
