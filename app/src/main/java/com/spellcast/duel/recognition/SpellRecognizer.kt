package com.spellcast.duel.recognition

import com.spellcast.duel.game.Spell
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Result of recognizing a drawn stroke. [spell] is null when the cast fizzles. */
data class Recognition(val spell: Spell?, val score: Float, val runnerUp: Spell? = null)

/**
 * Spell recognition on top of the $1 recognizer.
 *
 * $1 is rotation invariant and handles 1-D gestures poorly, so straight lines are detected
 * first and accepted as HEAL only when drawn upward.
 */
object SpellRecognizer {
    /** Minimum $1 score to accept a spell. */
    const val THRESHOLD = 0.80f

    fun recognize(points: List<Pt>, minSize: Float): Recognition {
        if (points.size < 4) return Recognition(null, 0f)
        val b = DollarRecognizer.bounds(points)
        val w = b[2] - b[0]
        val h = b[3] - b[1]
        val big = max(w, h)
        if (big < minSize) return Recognition(null, 0f)

        lineCheck(points, w, h)?.let { return it }

        val ranked = DollarRecognizer.rank(points, SpellTemplates.all)
        if (ranked.isEmpty()) return Recognition(null, 0f)
        val best = ranked[0]
        val bestSpell = Spell.valueOf(best.name)
        val runner = ranked.firstOrNull { it.name != best.name }
        val runnerSpell = runner?.let { Spell.valueOf(it.name) }
        // Spirals vary a lot between people (turn count, tightness), simple Vs are easy to hit by accident.
        val needed = when (bestSpell) {
            Spell.VORTEX -> THRESHOLD - 0.07f
            Spell.ICE -> THRESHOLD + 0.04f
            else -> THRESHOLD
        }
        return if (best.score >= needed) Recognition(bestSpell, best.score, runnerSpell)
        else Recognition(null, best.score, bestSpell)
    }

    /** Returns a recognition if the stroke is (nearly) a straight line, else null. */
    private fun lineCheck(points: List<Pt>, w: Float, h: Float): Recognition? {
        val first = points.first()
        val last = points.last()
        val chord = DollarRecognizer.dist(first, last)
        val length = DollarRecognizer.pathLength(points)
        if (length <= 0f) return null
        val straightness = chord / length
        val thin = min(w, h) / max(w, h)
        // Max perpendicular deviation from the chord, relative to the chord length.
        var maxDev = 0f
        if (chord > 0f) {
            val dx = (last.x - first.x) / chord
            val dy = (last.y - first.y) / chord
            for (p in points) {
                val dev = abs((p.x - first.x) * dy - (p.y - first.y) * dx)
                if (dev > maxDev) maxDev = dev
            }
        }
        val isLine = straightness > 0.88f && maxDev < chord * 0.16f && thin < 0.45f
        if (!isLine) return null
        val up = first.y - last.y // positive when drawn upward (screen y grows down)
        val side = abs(last.x - first.x)
        val score = (straightness * (1f - maxDev / max(chord, 1f))).coerceIn(0f, 1f)
        return if (up > 0f && side < up * 0.6f) Recognition(Spell.HEAL, max(score, THRESHOLD))
        else Recognition(null, score * 0.5f)
    }

    /** Accuracy in percent for UI feedback. */
    fun accuracyPercent(score: Float): Int = (((score - 0.6f) / 0.4f).coerceIn(0f, 1f) * 100).toInt()
}
