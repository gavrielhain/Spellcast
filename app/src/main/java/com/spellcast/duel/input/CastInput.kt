package com.spellcast.duel.input

import android.graphics.Canvas
import android.view.MotionEvent
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.fx.EffectLayer
import com.spellcast.duel.fx.GlowStroke
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.recognition.Pt
import kotlin.math.hypot
import kotlin.random.Random

enum class InputSource { TOUCH, AIR }

/**
 * Collects one stroke at a time from touch or from the hand tracker, renders the glowing trail
 * and reports the finished stroke.
 */
class CastInput(private val onStroke: (List<Pt>, InputSource) -> Unit) {
    private val maxPts = 1024
    private val xs = FloatArray(maxPts)
    private val ys = FloatArray(maxPts)
    private var n = 0
    var drawing = false
        private set
    private var source = InputSource.TOUCH

    // The last stroke fading out after release.
    private val fadeXs = FloatArray(maxPts)
    private val fadeYs = FloatArray(maxPts)
    private var fadeN = 0
    private var fadeLife = 0f

    var touchEnabled = true
    var enabled = true

    // Hand cursor (screen px).
    var handVisible = false
    var handX = 0f
    var handY = 0f
    var handPinching = false

    private val glow = GlowStroke()
    private var sparkleTimer = 0f

    fun begin(x: Float, y: Float, src: InputSource) {
        if (!enabled) return
        drawing = true
        source = src
        n = 0
        add(x, y)
        SoundEngine.setPen(true)
        Haptics.penDown()
    }

    fun move(x: Float, y: Float) {
        if (!drawing) return
        if (n > 0 && hypot(x - xs[n - 1], y - ys[n - 1]) < 3f) return
        add(x, y)
    }

    fun end() {
        if (!drawing) return
        drawing = false
        SoundEngine.setPen(false)
        System.arraycopy(xs, 0, fadeXs, 0, n)
        System.arraycopy(ys, 0, fadeYs, 0, n)
        fadeN = n
        fadeLife = 0.35f
        val pts = (0 until n).map { Pt(xs[it], ys[it]) }
        n = 0
        onStroke(pts, source)
    }

    fun cancel() {
        drawing = false
        n = 0
        SoundEngine.setPen(false)
    }

    private fun add(x: Float, y: Float) {
        if (n >= maxPts) return
        xs[n] = x; ys[n] = y; n++
    }

    fun onTouch(e: MotionEvent): Boolean {
        if (!touchEnabled || !enabled) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> begin(e.x, e.y, InputSource.TOUCH)
            MotionEvent.ACTION_MOVE -> if (source == InputSource.TOUCH) {
                for (h in 0 until e.historySize) move(e.getHistoricalX(h), e.getHistoricalY(h))
                move(e.x, e.y)
            }
            MotionEvent.ACTION_UP -> if (source == InputSource.TOUCH) end()
            MotionEvent.ACTION_CANCEL -> cancel()
        }
        return true
    }

    fun update(dt: Float, fx: EffectLayer, color: Int) {
        if (fadeLife > 0f) fadeLife -= dt
        sparkleTimer += dt
        if (drawing && n > 0 && sparkleTimer > 0.016f) {
            sparkleTimer = 0f
            val x = xs[n - 1]; val y = ys[n - 1]
            fx.particles.spawn(
                PK.GLOW, x, y, (Random.nextFloat() - 0.5f) * 120f, (Random.nextFloat() - 0.5f) * 120f,
                0.5f, 10f + Random.nextFloat() * 8f, 1f, color, color, 2f, 40f
            )
            fx.particles.spawn(
                PK.SPARK, x, y, (Random.nextFloat() - 0.5f) * 500f, (Random.nextFloat() - 0.5f) * 500f,
                0.3f, 3f, 1f, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 3f, 300f
            )
        }
    }

    fun draw(canvas: Canvas, color: Int, width: Float) {
        if (fadeLife > 0f && fadeN > 1) {
            glow.draw(canvas, fadeXs, fadeYs, fadeN, color, width, (fadeLife / 0.35f).coerceIn(0f, 1f))
        }
        if (drawing && n > 1) glow.draw(canvas, xs, ys, n, color, width)
    }

    /** The hand cursor: a glowing orb that gets brighter while pinching. */
    fun drawHandCursor(canvas: Canvas, color: Int, density: Float, paint: android.graphics.Paint) {
        if (!handVisible) return
        val r = (if (handPinching) 16f else 11f) * density
        paint.color = ParticleSystem.withAlpha(color, if (handPinching) 0.35f else 0.18f)
        canvas.drawCircle(handX, handY, r * 2.4f, paint)
        paint.color = ParticleSystem.withAlpha(color, if (handPinching) 0.9f else 0.55f)
        canvas.drawCircle(handX, handY, r, paint)
        paint.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), if (handPinching) 1f else 0.6f)
        canvas.drawCircle(handX, handY, r * 0.4f, paint)
    }
}
