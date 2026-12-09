package com.spellcast.duel.recognition

import com.spellcast.duel.game.Spell
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Canonical shapes for every spell (unit square, y down) plus several variations each:
 * different start points, drawing directions and proportions.
 */
object SpellTemplates {

    /** The "ideal" shape of each spell, used for demos, the spellbook and the rune display. */
    fun canonical(spell: Spell): List<Pt> = when (spell) {
        Spell.FIREBALL -> poly(0.5f to 0.05f, 0.95f to 0.9f, 0.05f to 0.9f, 0.5f to 0.05f)
        Spell.LIGHTNING -> poly(0.05f to 0.15f, 0.35f to 0.85f, 0.65f to 0.15f, 0.95f to 0.85f)
        Spell.SHIELD -> arc(0.5f, 0.5f, 0.45f, 0.45f, -PI / 2, 2 * PI * 1.02, 48)
        Spell.ICE -> poly(0.1f to 0.1f, 0.5f to 0.9f, 0.9f to 0.1f)
        Spell.VORTEX -> spiral(0.5f, 0.5f, 0.47f, 2.4, clockwise = true, outward = false)
        Spell.HEAL -> poly(0.5f to 0.95f, 0.5f to 0.05f)
        Spell.METEOR -> star(0, clockwise = true)
    }

    /** All $1 templates. HEAL is recognized separately as a straight line. */
    val all: List<Template> by lazy { build() }

    private fun build(): List<Template> {
        val out = ArrayList<Template>()
        fun add(spell: Spell, pts: List<Pt>, extraRotation: Float = 0f) {
            out.add(Template(spell.name, pts, extraRotation))
        }

        // Triangle: 3 start vertices x 2 directions, plus a tall and a wide variant.
        for (shape in listOf(
            listOf(0.5f to 0f, 1f to 0.9f, 0f to 0.9f),
            listOf(0.5f to 0f, 1f to 1f, 0f to 1f),
            listOf(0.5f to 0f, 0.8f to 1f, 0.2f to 1f),
        )) {
            for (start in 0..2) for (cw in listOf(true, false)) {
                val order = if (cw) listOf(0, 1, 2) else listOf(0, 2, 1)
                val seq = (0..3).map { shape[order[(start + it) % 3]] }
                add(Spell.FIREBALL, poly(*seq.toTypedArray()))
            }
        }

        // Zigzag: horizontal sawtooth with 3, 4 and 5 strokes, both directions, and a vertical bolt.
        for (segments in 3..5) {
            val ltr = (0..segments).map { i ->
                (i.toFloat() / segments) to (if (i % 2 == 0) 0.15f else 0.85f)
            }
            add(Spell.LIGHTNING, poly(*ltr.toTypedArray()))
            add(Spell.LIGHTNING, poly(*ltr.map { (1f - it.first) to it.second }.toTypedArray()))
            add(Spell.LIGHTNING, poly(*ltr.map { it.first to (1f - it.second) }.toTypedArray()))
            add(Spell.LIGHTNING, poly(*ltr.map { (1f - it.first) to (1f - it.second) }.toTypedArray()))
        }
        add(Spell.LIGHTNING, poly(0.7f to 0f, 0.25f to 0.45f, 0.75f to 0.55f, 0.3f to 1f))
        add(Spell.LIGHTNING, poly(0.3f to 0f, 0.75f to 0.45f, 0.25f to 0.55f, 0.7f to 1f))
        add(Spell.LIGHTNING, poly(0.75f to 0f, 0.2f to 0.4f, 0.8f to 0.6f, 0.25f to 1f))

        // Circle: both directions, several start angles, slight overshoot and ellipses.
        for (cw in listOf(true, false)) for (start in listOf(-PI / 2, 0.0, PI / 2, PI)) {
            val sweep = if (cw) 2 * PI * 1.05 else -2 * PI * 1.05
            add(Spell.SHIELD, arc(0.5f, 0.5f, 0.5f, 0.5f, start, sweep, 48))
        }
        add(Spell.SHIELD, arc(0.5f, 0.5f, 0.5f, 0.38f, -PI / 2, 2 * PI, 48))
        add(Spell.SHIELD, arc(0.5f, 0.5f, 0.38f, 0.5f, -PI / 2, -2 * PI, 48))

        // V: both directions and several opening widths.
        for (w in listOf(0.5f, 0.35f, 0.25f)) {
            add(Spell.ICE, poly((0.5f - w) to 0f, 0.5f to 1f, (0.5f + w) to 0f))
            add(Spell.ICE, poly((0.5f + w) to 0f, 0.5f to 1f, (0.5f - w) to 0f))
        }
        add(Spell.ICE, poly(0.05f to 0f, 0.4f to 1f, 0.95f to 0.05f))
        add(Spell.ICE, poly(0.95f to 0f, 0.6f to 1f, 0.05f to 0.05f))

        // Spiral: inward and outward, both directions, 1.6 to 3.2 turns. A spiral that starts at
        // its center has an unstable indicative angle, so copies rotated after normalization
        // (every 45 degrees, the golden-section search covers the gaps) are added as well.
        for (cw in listOf(true, false)) for (outward in listOf(true, false)) {
            for (turns in listOf(1.6, 2.0, 2.4, 2.8, 3.2)) {
                val shape = spiral(0.5f, 0.5f, 0.5f, turns, cw, outward)
                for (k in 0 until 8) add(Spell.VORTEX, shape, (k * PI / 4).toFloat())
            }
        }

        // Star: every start vertex, both directions.
        for (start in 0..4) for (cw in listOf(true, false)) add(Spell.METEOR, star(start, cw))

        return out
    }

    // ---- shape helpers ----


    fun poly(vararg v: Pair<Float, Float>): List<Pt> = v.map { Pt(it.first, it.second) }

    fun arc(cx: Float, cy: Float, rx: Float, ry: Float, start: Double, sweep: Double, n: Int): List<Pt> =
        (0..n).map { i ->
            val a = start + sweep * i / n
            Pt(cx + rx * cos(a).toFloat(), cy + ry * sin(a).toFloat())
        }

    fun spiral(cx: Float, cy: Float, r: Float, turns: Double, clockwise: Boolean, outward: Boolean): List<Pt> {
        val n = (turns * 40).toInt()
        val pts = (0..n).map { i ->
            val t = i.toDouble() / n
            val a = -PI / 2 + (if (clockwise) 1 else -1) * t * turns * 2 * PI
            val rr = r * (0.12 + 0.88 * t)
            Pt(cx + (rr * cos(a)).toFloat(), cy + (rr * sin(a)).toFloat())
        }
        return if (outward) pts else pts.reversed()
    }

    /** One-stroke pentagram starting at vertex [start] (0 = top). */
    fun star(start: Int, clockwise: Boolean): List<Pt> {
        val vertices = (0..4).map { i ->
            val a = -PI / 2 + i * 2 * PI / 5
            Pt(0.5f + 0.5f * cos(a).toFloat(), 0.52f + 0.5f * sin(a).toFloat())
        }
        val step = if (clockwise) 2 else 3 // skip one vertex each time
        return (0..5).map { k -> vertices[(start + k * step) % 5] }
    }
}
