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
 * $1 handles 1-D gestures poorly, so straight lines are detected first: upward is HEAL,
 * sideways is WIND_BLADE, anything else fizzles.
 *
 * In a duel only the equipped spells are matched ([allowed]), so a shape can never turn into a
 * spell the player didn't bring.
 */
object SpellRecognizer {
    /** Minimum $1 score to accept a spell. */
    const val THRESHOLD = 0.80f

    private val templateCache = HashMap<Set<Spell>, List<Template>>()

    private fun templatesFor(allowed: Set<Spell>): List<Template> =
        synchronized(templateCache) { templateCache.getOrPut(allowed) { SpellTemplates.forSpells(allowed) } }

    /** Per-spell acceptance score: spirals vary a lot between people, two-stroke shapes are easy to hit by accident. */
    fun threshold(s: Spell): Float = when (s) {
        Spell.VORTEX -> THRESHOLD - 0.07f
        Spell.ICE, Spell.BLINK, Spell.LIGHT_BEAM, Spell.SHADOW_BOLT -> THRESHOLD + 0.04f
        else -> THRESHOLD
    }

    fun recognize(points: List<Pt>, minSize: Float, allowed: Collection<Spell> = Spell.entries): Recognition {
        val set = allowed.toSet()
        if (points.size < 4) return Recognition(null, 0f)
        val b = DollarRecognizer.bounds(points)
        val w = b[2] - b[0]
        val h = b[3] - b[1]
        val big = max(w, h)
        if (big < minSize) return Recognition(null, 0f)

        lineCheck(points, w, h, set)?.let { return it }

        val templates = templatesFor(set)
        if (templates.isEmpty()) return Recognition(null, 0f)
        val ranked = DollarRecognizer.rank(points, templates)
        if (ranked.isEmpty()) return Recognition(null, 0f)
        val best = ranked[0]
        val bestSpell = Spell.valueOf(best.name)
        val runner = ranked.firstOrNull { it.name != best.name }
        val runnerSpell = runner?.let { Spell.valueOf(it.name) }
        val needed = threshold(bestSpell)
        return if (best.score >= needed) Recognition(bestSpell, best.score, runnerSpell)
        else Recognition(null, best.score, bestSpell)
    }

    /** Returns a recognition if the stroke is (nearly) a straight line, else null. */
    private fun lineCheck(points: List<Pt>, w: Float, h: Float, allowed: Set<Spell>): Recognition? {
        val first = points.first()
        val last = points.last()
        val chord = DollarRecognizer.dist(first, last)
        // Path length on a coarse copy (every n-th point), so hand jitter doesn't count as curvature.
        val step = max(1, points.size / 8)
        val coarse = points.filterIndexed { i, _ -> i % step == 0 } + last
        val length = DollarRecognizer.pathLength(coarse)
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
        val vertical = abs(first.y - last.y)
        return when {
            up > 0f && side < up * 0.6f && Spell.HEAL in allowed -> Recognition(Spell.HEAL, max(score, THRESHOLD))
            side > vertical * 1.7f && Spell.WIND_BLADE in allowed -> Recognition(Spell.WIND_BLADE, max(score, THRESHOLD))
            else -> Recognition(null, score * 0.5f)
        }
    }

    /** Accuracy in percent for UI feedback. */
    fun accuracyPercent(score: Float): Int = (((score - 0.6f) / 0.4f).coerceIn(0f, 1f) * 100).toInt()
}
