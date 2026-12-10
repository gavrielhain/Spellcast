package com.spellcast.duel.recognition

import com.spellcast.duel.game.Spell
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Canonical shapes for every spell (unit square, y down) plus several variations each:
 * different start points, drawing directions and proportions.
 *
 * The 28 shapes were designed together with a confusion-matrix test (SpellConfusionTest): each
 * one is recognized from noisy, rotated, stretched drawings at 98-100% against all the others.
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
        Spell.STONE_WALL -> battlement()
        Spell.EARTHQUAKE -> poly(0.05f to 0.05f, 0.95f to 0.05f, 0.05f to 0.95f, 0.95f to 0.95f)
        Spell.POISON_CLOUD -> sShape()
        Spell.WIND_BLADE -> poly(0.05f to 0.5f, 0.95f to 0.5f)
        Spell.WATER_WAVE -> arc(0.5f, 0.5f, 0.45f, 0.45f, -PI / 4, -PI * 1.5, 40)
        Spell.MANA_MAGNET -> uShape()
        Spell.DECOY -> eight(1f)
        Spell.TIME_STOP -> infinity(1f)
        Spell.SHADOW_BOLT -> poly(0.05f to 0.05f, 0.95f to 0.05f, 0.38f to 0.95f)
        Spell.LIGHT_BEAM -> poly(0.1f to 0.05f, 0.1f to 0.95f, 0.9f to 0.95f)
        Spell.THORNS -> coil()
        Spell.CAGE -> flipY(uShape())
        Spell.BLOOD_PACT -> heart()
        Spell.FAMILIAR -> alpha()
        Spell.GRAVITY_WELL -> poly(0.05f to 0.1f, 0.95f to 0.1f, 0.5f to 0.95f, 0.05f to 0.1f)
        Spell.LAVA_BURST -> poly(0.05f to 0.95f, 0.5f to 0.05f, 0.95f to 0.95f)
        Spell.BLINK -> poly(0.1f to 0.95f, 0.1f to 0.05f, 0.9f to 0.05f)
        Spell.BUBBLE -> omega()
        Spell.SANDSTORM -> poly(0.05f to 0.05f, 0.95f to 0.05f, 0.05f to 0.95f, 0.95f to 0.95f, 0.05f to 0.05f)
        Spell.CURSE -> question()
        Spell.NOVA -> poly(0.5f to 0.02f, 0.98f to 0.5f, 0.5f to 0.98f, 0.02f to 0.5f, 0.5f to 0.02f)
    }

    /** Spells recognized by the line check instead of templates (upward and sideways lines). */
    val lineSpells = setOf(Spell.HEAL, Spell.WIND_BLADE)

    /** $1 templates of each spell (lines have none). */
    val bySpell: Map<Spell, List<Template>> by lazy { build().groupBy { Spell.valueOf(it.name) } }

    /** All $1 templates. */
    val all: List<Template> get() = bySpell.values.flatten()

    /** The templates of [spells] only. */
    fun forSpells(spells: Collection<Spell>): List<Template> = spells.flatMap { bySpell[it].orEmpty() }

    private fun build(): List<Template> {
        val out = ArrayList<Template>()
        fun add(spell: Spell, pts: List<Pt>) { out.add(Template(spell.name, pts)) }
        fun addBoth(spell: Spell, pts: List<Pt>) { add(spell, pts); add(spell, pts.reversed()) }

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
            val ltr = (0..segments).map { i -> (i.toFloat() / segments) to (if (i % 2 == 0) 0.15f else 0.85f) }
            add(Spell.LIGHTNING, poly(*ltr.toTypedArray()))
            add(Spell.LIGHTNING, poly(*ltr.map { (1f - it.first) to it.second }.toTypedArray()))
            add(Spell.LIGHTNING, poly(*ltr.map { it.first to (1f - it.second) }.toTypedArray()))
            add(Spell.LIGHTNING, poly(*ltr.map { (1f - it.first) to (1f - it.second) }.toTypedArray()))
        }
        add(Spell.LIGHTNING, poly(0.7f to 0f, 0.25f to 0.45f, 0.75f to 0.55f, 0.3f to 1f))
        add(Spell.LIGHTNING, poly(0.3f to 0f, 0.75f to 0.45f, 0.25f to 0.55f, 0.7f to 1f))
        add(Spell.LIGHTNING, poly(0.75f to 0f, 0.2f to 0.4f, 0.8f to 0.6f, 0.25f to 1f))

        // Circle: both directions, eight start angles (the match is rotation sensitive), ellipses.
        for (dir in listOf(1.0, -1.0)) for (k in 0 until 8) {
            add(Spell.SHIELD, arc(0.5f, 0.5f, 0.5f, 0.5f, k * PI / 4, dir * 2 * PI * 1.05, 48))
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

        // Spiral: inward and outward, both directions, 1.6 to 3.2 turns, eight start angles.
        for (cw in listOf(true, false)) for (outward in listOf(true, false)) {
            for (turns in listOf(1.6, 2.0, 2.4, 2.8, 3.2)) for (k in 0 until 8) {
                add(Spell.VORTEX, spiral(0.5f, 0.5f, 0.5f, turns, cw, outward, -PI / 2 + k * PI / 4))
            }
        }

        // Star: every start vertex, both directions.
        for (start in 0..4) for (cw in listOf(true, false)) add(Spell.METEOR, star(start, cw))

        // ---- expansion shapes ----
        addBoth(Spell.STONE_WALL, battlement())
        addBoth(Spell.EARTHQUAKE, poly(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f))
        addBoth(Spell.POISON_CLOUD, sShape())
        addBoth(Spell.WATER_WAVE, arc(0.5f, 0.5f, 0.5f, 0.5f, -PI / 4, -PI * 1.5, 40))
        addBoth(Spell.MANA_MAGNET, uShape())
        for (d in listOf(1f, -1f)) addBoth(Spell.DECOY, eight(d))
        for (d in listOf(1f, -1f)) addBoth(Spell.TIME_STOP, infinity(d))
        add(Spell.SHADOW_BOLT, poly(0f to 0f, 1f to 0f, 0.35f to 1f))
        add(Spell.LIGHT_BEAM, poly(0f to 0f, 0f to 1f, 1f to 1f))
        coil().let { add(Spell.THORNS, it); add(Spell.THORNS, flipX(it)) }
        addBoth(Spell.CAGE, flipY(uShape()))
        heart().let { add(Spell.BLOOD_PACT, it); add(Spell.BLOOD_PACT, flipX(it)) }
        alpha().let { add(Spell.FAMILIAR, it); add(Spell.FAMILIAR, flipY(it)) }
        closedStarts(listOf(0f to 0f, 1f to 0f, 0.5f to 1f)).forEach { add(Spell.GRAVITY_WELL, it) }
        addBoth(Spell.LAVA_BURST, poly(0f to 1f, 0.5f to 0f, 1f to 1f))
        add(Spell.BLINK, poly(0f to 1f, 0f to 0f, 1f to 0f))
        addBoth(Spell.BUBBLE, omega())
        poly(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f, 0f to 0f).let { add(Spell.SANDSTORM, it); add(Spell.SANDSTORM, flipX(it)) }
        add(Spell.CURSE, question())
        closedStarts(listOf(0.5f to 0f, 1f to 0.5f, 0.5f to 1f, 0f to 0.5f)).take(4).forEach { add(Spell.NOVA, it) }

        return out
    }

    // ---- shape helpers ----

    fun poly(vararg v: Pair<Float, Float>): List<Pt> = v.map { Pt(it.first, it.second) }

    fun arc(cx: Float, cy: Float, rx: Float, ry: Float, start: Double, sweep: Double, n: Int): List<Pt> =
        (0..n).map { i ->
            val a = start + sweep * i / n
            Pt(cx + rx * cos(a).toFloat(), cy + ry * sin(a).toFloat())
        }

    fun spiral(cx: Float, cy: Float, r: Float, turns: Double, clockwise: Boolean, outward: Boolean, start: Double = -PI / 2): List<Pt> {
        val n = (turns * 40).toInt()
        val pts = (0..n).map { i ->
            val t = i.toDouble() / n
            val a = start + (if (clockwise) 1 else -1) * t * turns * 2 * PI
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

    fun flipX(p: List<Pt>) = p.map { Pt(1f - it.x, it.y) }
    fun flipY(p: List<Pt>) = p.map { Pt(it.x, 1f - it.y) }

    /** A closed polygon started at every vertex, in both directions. */
    private fun closedStarts(v: List<Pair<Float, Float>>): List<List<Pt>> {
        val out = ArrayList<List<Pt>>()
        for (s in v.indices) {
            val seq = (0..v.size).map { k -> v[(s + k) % v.size] }.map { Pt(it.first, it.second) }
            out.add(seq)
            out.add(seq.reversed())
        }
        return out
    }

    /** Scales a shape into the unit square. */
    private fun fit(p: List<Pt>): List<Pt> {
        val b = DollarRecognizer.bounds(p)
        val w = (b[2] - b[0]).coerceAtLeast(1e-4f)
        val h = (b[3] - b[1]).coerceAtLeast(1e-4f)
        return p.map { Pt((it.x - b[0]) / w, (it.y - b[1]) / h) }
    }

    /** Castle wall outline: up, a tower top, down into the gap, up, the other tower, down. */
    fun battlement() = poly(0f to 1f, 0f to 0f, 0.33f to 0f, 0.33f to 0.4f, 0.67f to 0.4f, 0.67f to 0f, 1f to 0f, 1f to 1f)

    /** S: over the top bowl from the right, then around the bottom bowl. */
    fun sShape(): List<Pt> {
        val a = arc(0.5f, 0.27f, 0.42f, 0.25f, -0.35, -(PI * 1.5 - 0.35), 30)
        val b = arc(0.5f, 0.73f, 0.42f, 0.25f, -PI / 2, PI * 1.5 - 0.35, 30)
        return a + b.drop(1)
    }

    /** U with straight sides (a magnet). */
    fun uShape(): List<Pt> = listOf(Pt(0f, 0f), Pt(0f, 0.5f)) + arc(0.5f, 0.5f, 0.5f, 0.5f, PI, -PI, 24).drop(1).dropLast(1) + listOf(Pt(1f, 0.5f), Pt(1f, 0f))

    /** Upright figure eight from the top; [d] = which way the first loop goes. */
    fun eight(d: Float): List<Pt> = (0..80).map { i ->
        Pt(0.5f + d * 0.45f * sin(4 * PI * i / 80).toFloat(), 0.5f - 0.5f * cos(2 * PI * i / 80).toFloat())
    }

    /** Lying eight (infinity) from its center. */
    fun infinity(d: Float): List<Pt> = (0..80).map { i ->
        Pt(0.5f + 0.5f * sin(2 * PI * i / 80).toFloat(), 0.5f - d * 0.42f * sin(4 * PI * i / 80).toFloat())
    }

    /** Three loops drawn left to right, like a curling vine. */
    fun coil(): List<Pt> {
        val loops = 3
        val n = 40 * loops
        return (0..n).map { i ->
            val t = i.toDouble() / n
            val a = 2 * PI * loops * t
            Pt((0.1 + 0.7 * t - 0.12 * sin(a)).toFloat(), (0.9 - 0.35 * (1 - cos(a))).toFloat())
        }
    }

    /** Fish-like alpha: a loop on the left, tails crossing to the right. */
    fun alpha(): List<Pt> {
        val t0 = 1.55
        return flipX(fit((0..90).map { i ->
            val t = -t0 + 2 * t0 * i / 90
            Pt((t * t).toFloat(), (t.pow(3) - t).toFloat())
        }))
    }

    /** Heart from its bottom tip, left lobe first. */
    fun heart(): List<Pt> {
        val pts = (0..80).map { i ->
            val t = 2 * PI * i / 80
            val x = 16 * sin(t).pow(3)
            val y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
            Pt(x.toFloat(), (-y).toFloat())
        }
        return fit(pts.subList(40, 81) + pts.subList(1, 41))
    }

    /** Omega: a foot, the round body, the other foot. */
    fun omega(): List<Pt> = listOf(Pt(0f, 1f), Pt(0.3f, 1f)) + arc(0.5f, 0.45f, 0.35f, 0.45f, PI * 0.65, PI * 1.7, 36) + listOf(Pt(1f, 1f))

    /** Question mark without the dot: the hook, then straight down. */
    fun question(): List<Pt> = arc(0.5f, 0.3f, 0.4f, 0.28f, PI * 1.05, PI * 1.45, 30) + listOf(Pt(0.5f, 0.62f), Pt(0.5f, 0.95f))
}
