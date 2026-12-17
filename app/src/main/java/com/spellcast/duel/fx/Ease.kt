package com.spellcast.duel.fx

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Easing curves for canvas animations; t is 0..1 (clamped). */
object Ease {
    private fun c(t: Float) = t.coerceIn(0f, 1f)

    fun outCubic(t: Float): Float { val u = 1f - c(t); return 1f - u * u * u }
    fun inCubic(t: Float): Float { val v = c(t); return v * v * v }
    fun inOutSine(t: Float): Float = 0.5f - 0.5f * cos(c(t) * PI.toFloat())

    /** Overshoots a little past 1 and settles back: things that land with a bounce. */
    fun outBack(t: Float, k: Float = 1.70158f): Float {
        val u = c(t) - 1f
        return 1f + (k + 1f) * u * u * u + k * u * u
    }

    /** A springy settle for pops and impacts. */
    fun outElastic(t: Float): Float {
        val v = c(t)
        if (v == 0f || v == 1f) return v
        return 2f.pow(-10f * v) * sin((v * 10f - 0.75f) * (2f * PI.toFloat() / 3f)) + 1f
    }

    /** 0 → 1 → 0 over the span: in for [inFrac], hold, out for [outFrac]. */
    fun envelope(t: Float, inFrac: Float, outFrac: Float): Float = when {
        t <= 0f || t >= 1f -> 0f
        t < inFrac -> outCubic(t / inFrac)
        t > 1f - outFrac -> outCubic((1f - t) / outFrac)
        else -> 1f
    }
}
