package com.spellcast.duel.fx

import android.graphics.Canvas
import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect

/**
 * The phone's two-pass bloom on Skia: the glowing things of a frame are recorded a second time at
 * a quarter of the size, blurred twice (a tight glow and a wide halo) and added over the picture.
 */
class Bloom {
    /** How strong the halo is (0 = off). The quality setting turns it off on LOW. */
    var strength = 1f
    private val recorder = PictureRecorder()

    fun begin(canvas: Canvas, w: Int, h: Int): Canvas? {
        if (strength <= 0f || !canvas.isHardwareAccelerated || w <= 0 || h <= 0) return null
        val c = recorder.beginRecording(Rect.makeWH(w.toFloat() / SCALE, h.toFloat() / SCALE))
        c.scale(1f / SCALE, 1f / SCALE)
        return Canvas(c)
    }

    fun end(canvas: Canvas, w: Int, h: Int) {
        val pic = recorder.finishRecordingAsPicture()
        val area = Rect.makeWH(w.toFloat() / SCALE, h.toFloat() / SCALE)
        val sk = canvas.sk
        sk.save()
        sk.scale(SCALE.toFloat(), SCALE.toFloat())
        wide.alpha = (255 * (0.4f * strength).coerceIn(0f, 1f)).toInt()
        tight.alpha = (255 * (0.55f * strength).coerceIn(0f, 1f)).toInt()
        for (p in arrayOf(wide, tight)) {
            sk.saveLayer(area, p)
            sk.drawPicture(pic)
            sk.restore()
        }
        sk.restore()
        pic.close()
    }

    private val tight = glow(TIGHT)
    private val wide = glow(WIDE)
    private fun glow(radius: Float): Paint {
        val sigma = android.graphics.Paint.sigma(radius)
        return Paint().also { it.blendMode = BlendMode.PLUS; it.imageFilter = ImageFilter.makeBlur(sigma, sigma, FilterTileMode.DECAL) }
    }

    companion object {
        const val SCALE = 4
        const val TIGHT = 3f
        const val WIDE = 12f
    }
}
