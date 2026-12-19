package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The full-screen moment of a legendary triple or an ultimate: black bars slide in like a film,
 * the arena darkens, speed lines rush to the center, the spells' sigils swing in and merge into a
 * growing core, then everything is released in a shockwave and the bars slide away.
 *
 * It only draws over the scene (the fight keeps running underneath; online it is shorter).
 */
class Cinematic(private val density: Float) {
    enum class Style { LEGENDARY, METEOR, NOVA }

    private var t = -1f
    private var length = 1.8f
    private var style = Style.LEGENDARY
    private val colors = IntArray(3)
    private var nColors = 0
    private var seed = 0
    private var own = 0

    private val add = FxAssets.additive()
    private val addStroke = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val art = SpellArt(density)

    val active: Boolean get() = t >= 0f && t < length
    /** 0..1 through the moment (for tests and the scene). */
    val progress: Float get() = if (active) t / length else 0f

    private fun dp(v: Float) = v * density

    /** Starts a moment in the given [style] with up to three spell [spellColors]. [short] for online fights. */
    /**
     * Starts a moment. [tint] is its own color (a triple's combo color): the spells' colors averaged
     * would turn grey and, added over the whole screen, wash the picture out.
     */
    fun start(style: Style, spellColors: IntArray, short: Boolean, tint: Int = 0) {
        this.style = style
        own = tint
        nColors = min(3, spellColors.size)
        for (i in 0 until nColors) colors[i] = spellColors[i]
        length = when (style) { Style.LEGENDARY -> 2.2f; Style.METEOR -> 1.3f; Style.NOVA -> 1.4f } * (if (short) 0.6f else 1f)
        t = 0f
        seed = (System.nanoTime() and 0xFFFF).toInt()
    }

    fun stop() { t = -1f }

    fun update(dt: Float) {
        if (t < 0f) return
        t += dt
        if (t >= length) t = -1f
    }

    private fun mix(): Int {
        if (own != 0) return own
        if (nColors == 0) return 0xFFFFFFFF.toInt()
        var c = colors[0]
        for (i in 1 until nColors) c = ParticleSystem.lerpColor(c, colors[i], 1f / (i + 1))
        return c
    }

    fun draw(canvas: Canvas, w: Int, h: Int) {
        if (!active) return
        val u = t / length
        val fw = w.toFloat(); val fh = h.toFloat()
        val cx = fw / 2f; val cy = fh * 0.45f
        // In and out: 0..1 over the first 18%, back to 0 over the last 18%.
        val env = min(1f, u / 0.18f) * min(1f, (1f - u) / 0.18f)
        val release = if (style == Style.LEGENDARY) 0.3f else 0.6f // the moment everything bursts
        // The arena darkens (a vignette heavier at the edges).
        fill.color = ParticleSystem.withAlpha(0xFF000000.toInt(), 0.35f * env)
        canvas.drawRect(0f, 0f, fw, fh, fill)
        art.quality = com.spellcast.duel.game.GraphicsQuality.HIGH
        val main = mix()
        val tint = when (style) { Style.METEOR -> 0xFFFF5A1A.toInt(); Style.NOVA -> 0xFFFFE6A0.toInt(); Style.LEGENDARY -> main }
        // A wash of the moment's color from the edges.
        add.color = ParticleSystem.withAlpha(tint, 0.06f * env)
        canvas.drawRect(0f, 0f, fw, fh, add)
        if (u < release) {
            val k = u / release
            // Speed lines rushing into the center.
            val lines = 36
            for (i in 0 until lines) {
                val a = i * 6.2832f / lines + seed * 0.01f
                val ph = (k * 2.2f + (i * 37 % 11) / 11f) % 1f
                val r0 = max(fw, fh) * (0.75f - 0.55f * ph)
                val len = dp(60f + (i * 53 % 80))
                addStroke.strokeWidth = dp(if (i % 3 == 0) 2.5f else 1.4f)
                addStroke.color = ParticleSystem.withAlpha(if (nColors > 0) colors[i % nColors] else tint, 0.6f * env * ph)
                canvas.drawLine(cx + cos(a) * r0, cy + sin(a) * r0, cx + cos(a) * (r0 - len), cy + sin(a) * (r0 - len), addStroke)
            }
            when (style) {
                Style.LEGENDARY -> {
                    // Each spell's sigil swings in from its side and shrinks into the core.
                    for (i in 0 until nColors) {
                        val a = i * 2.094f - 1.5708f + k * 3f
                        val d = fw * 0.42f * (1f - k * k)
                        val r = dp(70f) * (1f - 0.5f * k)
                        art.runeRing(canvas, cx + cos(a) * d, cy + sin(a) * d, r, colors[i], k * 400f, env, 6 + i)
                        art.runeRing(canvas, cx + cos(a) * d, cy + sin(a) * d, r * 0.62f, ParticleSystem.lerpColor(colors[i], 0xFFFFFFFF.toInt(), 0.4f), -k * 600f, env, 4)
                        WizardArt.glowSprite(canvas, cx + cos(a) * d, cy + sin(a) * d, r * 1.4f, colors[i], 0.4f * env)
                    }
                }
                Style.METEOR -> {
                    // The sky burns: a shadow grows where it will land.
                    WizardArt.glowSprite(canvas, fw * 0.85f, -fh * 0.05f, fw * (0.4f + 0.5f * k), 0xFFFF4A10.toInt(), 0.5f * env)
                }
                Style.NOVA -> {
                    // Light is drawn in from everywhere.
                    for (i in 0 until 24) {
                        val a = i * 0.2618f + k
                        val d = max(fw, fh) * 0.6f * (1f - k)
                        WizardArt.glowSprite(canvas, cx + cos(a) * d, cy + sin(a) * d, dp(16f), 0xFFFFF4C0.toInt(), env)
                    }
                }
            }
            // The core grows as everything gathers.
            WizardArt.glowSprite(canvas, cx, cy, dp(30f + 60f * k), tint, 0.35f * env)
            WizardArt.glowSprite(canvas, cx, cy, dp(10f + 22f * k), 0xFFFFFFFF.toInt(), 0.5f * env * k)
        } else {
            // Release: a ring of each color rushing out, and a fading core.
            val k = (u - release) / (1f - release)
            val kr = min(1f, k * 2.5f) // the rings are quick; the darkening stays for the flight
            for (i in 0 until max(1, nColors)) {
                if (kr >= 1f) break
                val r = max(fw, fh) * (0.1f + 0.9f * kr) * (1f - i * 0.12f)
                addStroke.strokeWidth = dp(10f - i * 2f) * (1f - kr) + 1f
                addStroke.color = ParticleSystem.withAlpha(if (nColors > 0) colors[i] else tint, 0.8f * (1f - kr))
                canvas.drawCircle(cx, cy, r, addStroke)
            }
            WizardArt.glowSprite(canvas, cx, cy, dp(90f) * (1f + k), tint, 0.3f * (1f - k) * (1f - k))
        }
        // The film bars.
        val bar = fh * 0.085f * env
        fill.color = 0xFF000000.toInt()
        canvas.drawRect(0f, 0f, fw, bar, fill)
        canvas.drawRect(0f, fh - bar, fw, fh, fill)
        // A thin colored line along each bar's edge.
        addStroke.strokeWidth = dp(1.5f)
        addStroke.color = ParticleSystem.withAlpha(tint, 0.7f * env)
        canvas.drawLine(0f, bar, fw, bar, addStroke)
        canvas.drawLine(0f, fh - bar, fw, fh - bar, addStroke)
    }
}
