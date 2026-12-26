package com.spellcast.duel.fx.scenery

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * The backdrops of the menus. They are quieter than the arenas: the detail sits at the top, the bottom
 * and the edges, and the middle, where the buttons and texts are, stays dark and even.
 */

/** A dark, even middle for lists and texts. */
private fun Ink.quiet(col: Int, a: Float) { soft(200f, H * 0.58f, 330f, H * 0.42f, col, a) }

/** Main menu: the academy on its rock over the lake, on a night of falling stars. */
internal object MenuPlace : Scenery() {
    private const val STONE = 0xFF5C5890.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF0A0C2C.toInt(), 0xFF2A2660.toInt(), 0xFF080818.toInt())
    override fun Ink.air(v: Look) { sunX = 300f; sunY = 90f; sun = 0xFFD8D4FF.toInt(); hazeColor = 0xFF3A3A80.toInt() }

    override fun Ink.sky(v: Look) {
        sky(-20f, H * 0.6f, 0xFF050618.toInt(), 0xFF10123C.toInt(), 0xFF2A2866.toInt(), 0xFF5A4488.toInt(), 0xFF8A5C90.toInt())
        veil(Tex.wisps, -40f, -20f, 440f, H * 0.4f, 0xFF8A70FF.toInt(), 0.24f, 300f)
        for (i in 0 until 170) { val s = r(0.3f, 1.2f); oval(r(-26f, 426f), r(-16f, H * 0.46f), s, s, if (i % 5 == 0) 0xFFFFE8B8.toInt() else -1, r(0.3f, 0.9f)) }
        glow(312f, 104f, 170f, 0xFF9A90F0.toInt(), 0.5f); ball(312f, 104f, 33f, 0xFFDCD8F4.toInt(), Tex.PLASTER); for (q in arrayOf(floatArrayOf(302f, 96f, 7f), floatArrayOf(322f, 114f, 5f), floatArrayOf(320f, 92f, 3.6f))) oval(q[0], q[1], q[2], q[2] * 0.9f, 0xFFA8A0CC.toInt(), 0.5f)
        pulse(312f, 104f, 110f, 0xFFB0A8FF.toInt(), 0.25f, 0.3f, 0.5f)
        for (i in 0 until 6) cloud(r(0f, 400f), H * r(0.17f, 0.38f), r(140f, 240f), r(14f, 28f), 0xFF4A4080.toInt(), 0.7f)
        fog(H * 0.14f, 70f, 0xFF60F0C8.toInt(), 0.24f, 5f, 700f, lit = true, curtain = true); fog(H * 0.2f, 40f, 0xFF39366E.toInt(), 0.5f, 6f)
        emit(Dot.STAR, 0f, 420f, 0f, H * 0.2f, -260f, 110f, 0.22f, 1.6f, 0xFFE8ECFF.toInt(), 0.9f)
        for (i in 0 until 7) pulse(r(0f, 400f), r(0f, H * 0.3f), r(3f, 6f), -1, 0.7f, 0.6f, r(0.7f, 1.8f))
    }

    override fun Ink.far(v: Look) {
        haze = 0.5f; val w = H * 0.5f
        range(w - 70f, 120f, 5, 0xFF4A4A80.toInt(), 0xFFB8B8E8.toInt(), 0.35f, bottom = w + 30f)
        haze = 0.36f; range(w - 26f, 60f, 7, 0xFF34386A.toInt(), bottom = w + 30f)
        for (i in 0 until 16) { val x = r(180f, 420f); fir(x, w + 4f, r(20f, 38f), 0xFF26345A.toInt()) }
        fog(w - 10f, 40f, 0xFF8A80D0.toInt(), 0.45f, 6f)
    }

    private fun Ink.turret(x: Float, b: Float, r0: Float, h: Float, roof: Int = 0xFF3A2C78.toInt()) {
        masonry(path { addRect(x - r0, b - h, x + r0, b, Path.Direction.CW) }, STONE, 9f, 6f, shade = 0.55f)
        body(path { moveTo(x - r0 * 1.3f, b - h + 3f); quadTo(x - r0 * 0.4f, b - h - r0 * 1.2f, x, b - h - r0 * 3f); quadTo(x + r0 * 0.4f, b - h - r0 * 1.2f, x + r0 * 1.3f, b - h + 3f); close() }, roof, Tex.SCALE, 0.7f, 30f, rimW = 1.4f, ao = 0.2f)
        rod(x, b - h - r0 * 2.9f, x, b - h - r0 * 3.7f, 0.9f, 0xFFD8B860.toInt()); raw(poly(x, b - h - r0 * 3.7f, x + r0, b - h - r0 * 3.45f, x, b - h - r0 * 3.2f), 0xFFC04868.toInt())
        for (k in 0 until (h / 34f).toInt()) { val y = b - h + 20f + k * 32f; raw(archPath(x, y + 6f, r0 * 0.5f, r0 * 0.95f), 0xFFFFD88A.toInt()); glow(x, y, r0 * 1.2f, 0xFFFFB050.toInt(), 0.6f); if (rnd.nextBoolean()) pulse(x, y, r0 * 1.5f, 0xFFFFB860.toInt(), 0.4f, 0.4f, r(0.5f, 2f)) }
    }

    override fun Ink.mid(v: Look) {
        haze = 0.12f; val w = H * 0.5f
        // The rock and the academy.
        turret(38f, w - 40f, 12f, 112f); turret(150f, w - 40f, 10f, 80f); turret(118f, w - 46f, 14f, 130f); turret(64f, w - 46f, 13f, 92f); turret(88f, w - 46f, 18f, 176f)
        masonry(path { addRect(20f, w - 100f, 160f, w - 34f, Path.Direction.CW) }, STONE, 11f, 7f); for (i in 0 until 14) rect(20f + i * 10.4f, w - 106f, 26f + i * 10.4f, w - 99f, STONE)
        for (i in 0 until 5) window(38f + i * 25f, w - 50f, 9f, 26f, STONE, 0xFFFFD080.toInt())
        val cliff = path { moveTo(-40f, w - 60f); lineTo(4f, w - 42f); lineTo(60f, w - 38f); lineTo(172f, w - 40f); lineTo(190f, w - 22f); lineTo(184f, w - 6f); lineTo(214f, w + 14f); lineTo(-40f, w + 14f); close() }
        body(cliff, 0xFF383860.toInt(), Tex.ROCK, 0.9f, 80f, rimW = 2.4f); for (i in 0 until 9) soft(r(-10f, 200f), w + 12f, 26f, 5f, 0xFFB8B4F0.toInt(), 0.35f); for (i in 0 until 12) leaves(r(-10f, 186f), w - r(30f, 42f), r(5f, 9f), 0xFF2E4A5A.toInt())
        // The old bridge to the shore.
        for (i in 0 until 5) { val x = 208f + i * 44f; body(path { moveTo(x - 22f, w - 20f); lineTo(x + 22f, w - 20f); lineTo(x + 22f, w + 14f); lineTo(x + 15f, w + 14f); quadTo(x, w - 22f, x - 15f, w + 14f); lineTo(x - 22f, w + 14f); close() }, STONE, Tex.STONE, 0.7f, 50f, rimW = 1.4f); raw(path { moveTo(x - 15f, w + 14f); quadTo(x, w - 22f, x + 15f, w + 14f); close() }, 0xFF14143A.toInt(), 0.9f); if (i % 2 == 1) { rod(x, w - 20f, x, w - 36f, 1.6f, 0xFF2A2848.toInt()); glow(x, w - 38f, 9f, 0xFFFFC060.toInt(), 0.9f); pulse(x, w - 38f, 16f, 0xFFFFB860.toInt(), 0.5f, 0.4f, 1.5f) } }
        fog(w - 2f, 28f, 0xFF8078C8.toInt(), 0.4f, -8f)
        for (i in 0 until 3) piece(0f, H * (0.2f + i * 0.05f), 16f, 9f, Move.CROSS, 300f + i * 170f, 1.7f + i * 0.4f, flap = true) { raw(path { moveTo(8f, 6f); quadTo(4f, 0f, 0f, 3f); quadTo(5f, 4f, 8f, 8f); quadTo(11f, 4f, 16f, 3f); quadTo(12f, 0f, 8f, 6f); close() }, 0xFF100E28.toInt()) }
    }

    override fun Ink.ground(v: Look) {
        // The lake: the academy and the moon lie in it, broken by small waves.
        val top = H * 0.5f + 12f; val lake = path { addRect(-60f, top, 460f, H + 30f, Path.Direction.CW) }
        sky(top, H + 20f, 0xFF38346E.toInt(), 0xFF191A44.toInt(), 0xFF0A0B22.toInt(), 0xFF060714.toInt())
        soft(88f, top + 60f, 90f, 80f, 0xFF10112E.toInt(), 0.8f); for (i in 0 until 11) { val y = top + 10f + i * 11f; soft(88f + r(-34f, 34f), y, 9f, 1.8f, 0xFFFFC060.toInt(), 0.8f) }
        texture(lake, Tex.SAND, 0.3f, 200f, 0.4f)
        flow(lake, 0f, 0f, 0f, 0f, Tex.wisps, 0xFF7A78D8.toInt(), 0.16f, 260f, 6f, 1.5f, 0.2f)
        // The academy upside down in the water.
        c.save(); c.clipRect(-60f, top, 460f, H); for ((x, w0, h) in listOf(Triple(38f, 11f, 96f), Triple(64f, 12f, 84f), Triple(88f, 17f, 158f), Triple(118f, 13f, 120f), Triple(150f, 9f, 74f))) { soft(x, top + h * 0.42f, w0 * 1.5f, h * 0.62f, 0xFF050614.toInt(), 0.85f) }; c.restore()
        quiet(0xFF060716.toInt(), 0.6f)
        for (i in 0 until 46) { val k = i / 46f; soft(312f + r(-1f, 1f) * (6f + k * 40f), top + 5f + k * 230f, r(12f, 34f), 1.4f + k * 2f, 0xFFD8D4FF.toInt(), 0.9f * (1f - k * 0.85f)) }
        for (i in 0 until 26) { val k = i / 26f; soft(floatArrayOf(38f, 88f, 118f, 64f)[i % 4] + r(-4f, 4f), top + 6f + k * 120f, r(6f, 13f), 1.8f, 0xFFFFC060.toInt(), 0.9f * (1f - k * 0.8f)) }
        piece(262f, top + 36f, 44f, 34f, Move.BOB, 2f, 0.8f, 0.5f, 0.5f) { body(path { moveTo(2f, 20f); quadTo(22f, 27f, 42f, 20f); quadTo(38f, 32f, 30f, 33f); lineTo(14f, 33f); quadTo(6f, 32f, 2f, 20f); close() }, 0xFF6A4A3A.toInt(), Tex.WOOD, 0.6f, 30f, rimW = 1f); raw(poly(18f, 23f, 22f, 9f, 27f, 23f), 0xFF15122C.toInt()); raw(poly(17f, 10f, 23f, 0f, 27f, 10f), 0xFF15122C.toInt()); rod(37f, 20f, 38f, 8f, 1f, 0xFF3A2C28.toInt()); glow(38f, 9f, 8f, 0xFFFFC060.toInt(), 1f) }
        fog(top + 16f, 30f, 0xFF7070C0.toInt(), 0.3f, 10f)
        emit(Dot.GLOW, 0f, 400f, top, H, 4f, -6f, 4f, 1.6f, 0xFFFFE0A0.toInt(), 6f, 0xFFA0B0FF.toInt())
    }

    override fun Ink.near(v: Look) {
        // Reeds and the jetty with its lamp.
        for (s in listOf(-1f, 1f)) { val e = 200f + s * 200f; rock(e, H * 0.99f, 130f, 74f, 0xFF20223C.toInt(), top = 0xFF223A40.toInt()); grass(e - 60f, e + 60f, H * 0.95f, 70f, 34, 0xFF1E3440.toInt()) }
        rod(28f, H * 0.95f, 28f, H * 0.8f, 5f, 0xFF3A2E44.toInt()); stroke(0xFF3A2E44.toInt(), 4f) { moveTo(28f, H * 0.805f); quadTo(30f, H * 0.785f, 48f, H * 0.79f) }; lantern(48f, H * 0.79f, 9f, 0xFFFFB850.toInt(), 0xFF6A5040.toInt(), 3f, 8f)
        for (i in 0 until 5) mushroom(floatArrayOf(352f, 368f, 382f, 334f, 60f)[i], H * (0.955f + (i % 3) * 0.008f), 16f + (i * 7) % 14, 0xFF70D8E8.toInt(), 0.6f)
    }

    override fun Ink.front(v: Look) {
        for (s in listOf(0f, 400f)) tree(s, -40f, -190f, 18f, 0xFF0C0C20.toInt(), roots = false, lean = if (s == 0f) 0.5f else -0.5f)
        for (i in 0 until 8) leaves(if (i % 2 == 0) r(-24f, 40f) else r(360f, 424f), r(-24f, 14f), r(16f, 28f), 0xFF10142E.toInt())
        emit(Dot.LEAF, -20f, 200f, -20f, 0f, 24f, 34f, 0.3f, 5f, 0xFF6A5AA0.toInt(), 14f)
    }
}

/** The campaign map: the lands of the journey as islands in a sea of clouds, under the travellers' stars. */
internal object MapPlace : Scenery() {
    override fun dusk(v: Look) = intArrayOf(0xFF081430.toInt(), 0xFF2A4A78.toInt(), 0xFF081020.toInt())
    override fun Ink.air(v: Look) { sunX = 70f; sunY = 120f; sun = 0xFFFFE0B8.toInt(); hazeColor = 0xFF3A5888.toInt() }

    override fun Ink.sky(v: Look) {
        sky(-20f, H, 0xFF040A20.toInt(), 0xFF0E2248.toInt(), 0xFF2A4A78.toInt(), 0xFF4A5E88.toInt(), 0xFF1C2A4C.toInt(), 0xFF0A1024.toInt())
        for (i in 0 until 140) { val s = r(0.3f, 1.1f); oval(r(-26f, 426f), r(-16f, H * 0.4f), s, s, -1, r(0.3f, 0.9f)) }
        glow(70f, 130f, 200f, 0xFFFFC890.toInt(), 0.35f)
        // A chart drawn on the sky: rings, a rose of winds and a route of stars.
        line.shader = null; for (k in floatArrayOf(60f, 92f, 128f, 170f)) { line.strokeWidth = 0.9f; line.color = fade(0xFFFFE0A8.toInt(), 0.2f); c.drawCircle(290f, 150f, k, line) }; for (i in 0 until 16) { val a = 6.2832f * i / 16f; stroke(0xFFFFE0A8.toInt(), 0.7f, 0.16f) { moveTo(290f, 150f); lineTo(290f + cos(a) * 230f, 150f + sin(a) * 230f) } }
        for (i in 0 until 8) { val a = 0.7854f * i; val l = if (i % 2 == 0) 40f else 22f; raw(poly(290f + cos(a) * l, 150f + sin(a) * l, 290f + cos(a + 0.4f) * 8f, 150f + sin(a + 0.4f) * 8f, 290f, 150f), 0xFFFFE0A8.toInt(), 0.5f); raw(poly(290f + cos(a) * l, 150f + sin(a) * l, 290f + cos(a - 0.4f) * 8f, 150f + sin(a - 0.4f) * 8f, 290f, 150f), 0xFFB07840.toInt(), 0.5f) }
        var px = 30f; var py = 40f; for (i in 1..8) { val x = 30f + i * 44f; val y = 60f + 34f * sin(i * 1.3f); stroke(0xFFFFE8B8.toInt(), 0.9f, 0.5f) { moveTo(px, py); lineTo(x, y) }; glow(x, y, 9f, 0xFFFFE8B8.toInt(), 0.8f); oval(x, y, 1.6f, 1.6f, -1); pulse(x, y, 12f, 0xFFFFE0A0.toInt(), 0.5f, 0.6f, r(0.6f, 1.6f)); px = x; py = y }
        for (i in 0 until 9) cloud(r(-20f, 420f), H * r(0.32f, 0.6f), r(180f, 280f), r(70f, 100f), mix(0xFF3A5688.toInt(), 0xFF6A7CA8.toInt(), r(0f, 1f)), 0.55f, 30)
        fog(H * 0.4f, 60f, 0xFF7A90C0.toInt(), 0.4f, 7f)
    }

    /** An island of the journey; [kind] says which land it is. */
    private fun Ink.isle(x: Float, y: Float, s: Float, kind: Int, amp: Float = 4f) = piece(x, y, s * 2.4f, s * 2.8f, Move.BOB, amp, r(0.3f, 0.7f), 0.5f, 0.5f) {
        val m = s * 1.2f; val g = s * 1.5f
        val top = intArrayOf(0xFF4E8A4A.toInt(), 0xFFDCEEFA.toInt(), 0xFFD8A860.toInt(), 0xFF4A3030.toInt(), 0xFF6A5A90.toInt(), 0xFF3E7A5A.toInt())[kind]
        body(path { moveTo(m - s, g); lineTo(m - s * 0.72f, g + s * 0.36f); lineTo(m - s * 0.4f, g + s * 0.5f); lineTo(m - s * 0.16f, g + s * 1.1f); lineTo(m + s * 0.1f, g + s * 0.66f); lineTo(m + s * 0.44f, g + s * 0.7f); lineTo(m + s * 0.7f, g + s * 0.28f); lineTo(m + s, g); close() }, 0xFF5A5068.toInt(), Tex.ROCK, 0.9f, 50f, rimW = 1.6f)
        body(path { moveTo(m - s * 1.04f, g + 2f); quadTo(m - s * 0.5f, g - s * 0.24f, m, g - s * 0.16f); quadTo(m + s * 0.6f, g - s * 0.26f, m + s * 1.04f, g + 2f); quadTo(m, g + s * 0.24f, m - s * 1.04f, g + 2f); close() }, top, if (kind == 2) Tex.SAND else Tex.LEAF, 0.5f, 40f, rimW = 1.4f, ao = 0.1f)
        when (kind) {
            0 -> { for (i in 0 until 4) menhir(m - s * 0.5f + i * s * 0.34f, g - s * 0.04f, s * 0.15f, s * r(0.4f, 0.62f), 0xFF8A887C.toInt(), 0xFF90E0FF.toInt()); leaves(m + s * 0.7f, g - s * 0.12f, s * 0.2f, top) }
            1 -> { crystals(m, g - s * 0.02f, s * 0.9f, 0xFF9ADCF6.toInt(), 6); fir(m - s * 0.6f, g, s * 0.6f, 0xFF2E5A60.toInt(), 0xFFE8F6FF.toInt()) }
            2 -> { body(poly(m, g - s * 0.92f, m - s * 0.66f, g, m + s * 0.66f, g), 0xFFC89850.toInt(), Tex.STONE, 0.7f, 30f); raw(poly(m, g - s * 0.92f, m + s * 0.66f, g, m + s * 0.16f, g), 0xFF3A2030.toInt(), 0.4f) }
            3 -> { body(poly(m - s * 0.18f, g - s * 0.8f, m + s * 0.18f, g - s * 0.8f, m + s * 0.62f, g, m - s * 0.62f, g), 0xFF4A3634.toInt(), Tex.ROCK, 0.8f, 40f); glow(m, g - s * 0.8f, s * 0.5f, 0xFFFF6A20.toInt(), 1f); stroke(0xFFFF8030.toInt(), s * 0.06f) { moveTo(m, g - s * 0.8f); lineTo(m - s * 0.08f, g - s * 0.4f); lineTo(m + s * 0.1f, g - s * 0.05f) } }
            4 -> { for (q in listOf(-0.34f to 0.6f, 0f to 0.9f, 0.34f to 0.66f)) { val a = m + q.first * s; val h = q.second * s; rect(a - s * 0.11f, g - h, a + s * 0.11f, g, 0xFF6A6098.toInt()); body(poly(a - s * 0.16f, g - h, a, g - h - s * 0.42f, a + s * 0.16f, g - h), 0xFF3E2E7A.toInt(), Tex.SCALE, 0.6f, 20f, ao = 0f); glow(a, g - h * 0.6f, s * 0.12f, 0xFFFFD070.toInt(), 1f) } }
            else -> { tree(m, g, s * 1.2f, s * 0.2f, 0xFF5A4636.toInt(), 0xFF4A8A58.toInt()) }
        }
    }

    override fun Ink.far(v: Look) {
        haze = 0.45f
        isle(80f, H * 0.2f, 40f, 4); isle(214f, H * 0.28f, 28f, 1); isle(352f, H * 0.33f, 34f, 0); isle(130f, H * 0.4f, 22f, 2)
        for (i in 0 until 8) cloud(i * 58f, H * 0.48f + r(-10f, 10f), 180f, 90f, 0xFF50689C.toInt(), 0.75f, 30)
        // The travellers' airship.
        piece(0f, H * 0.25f, 74f, 60f, Move.CROSS, 240f, 1.1f) { body(path { moveTo(4f, 22f); cubicTo(12f, 2f, 60f, 2f, 70f, 22f); cubicTo(60f, 40f, 12f, 40f, 4f, 22f); close() }, 0xFFB86A58.toInt(), Tex.CLOTH, 0.5f, 30f, rimW = 1.2f, ao = 0.3f); for (i in 0..2) stroke(0xFFF0D090.toInt(), 0.9f, 0.7f) { moveTo(22f + i * 15f, 8f); quadTo(20f + i * 17f, 22f, 22f + i * 15f, 37f) }; body(poly(24f, 44f, 52f, 44f, 47f, 54f, 28f, 54f), 0xFF6A4A38.toInt(), Tex.WOOD, 0.5f, 20f); for (k in listOf(28f, 48f)) rod(k, 36f, k, 45f, 0.8f, 0xFF3A2C28.toInt()); glow(38f, 49f, 7f, 0xFFFFD080.toInt(), 1f) }
        fog(H * 0.46f, 50f, 0xFF8AA0D0.toInt(), 0.4f, 9f)
    }
    override fun Ink.mid(v: Look) {
        haze = 0.2f
        isle(22f, H * 0.47f, 44f, 3, 6f); isle(386f, H * 0.55f, 46f, 2, 6f)
        for (i in 0 until 8) cloud(-10f + i * 60f, H * 0.69f + r(-14f, 14f), 210f, 110f, 0xFF304468.toInt(), 0.7f, 34)
    }
    override fun Ink.ground(v: Look) {
        for (i in 0 until 12) cloud(r(-20f, 420f), H * (0.74f + i * 0.026f), r(190f, 280f), 120f, mix(0xFF2A3A60.toInt(), 0xFF141E3A.toInt(), i / 12f), 0.7f, 34)
        quiet(0xFF060C1E.toInt(), 0.62f); fog(H * 0.72f, 60f, 0xFF50689C.toInt(), 0.35f, 14f)
    }
    override fun Ink.near(v: Look) {
        isle(14f, H * 0.8f, 58f, 5, 7f); isle(392f, H * 0.84f, 56f, 1, 7f)
        emit(Dot.GLOW, 0f, 400f, H * 0.2f, H, 7f, -5f, 4f, 1.6f, 0xFFFFE8B0.toInt(), 7f, 0xFFA8C8FF.toInt())
        for (i in 0 until 3) piece(0f, H * (0.36f + i * 0.012f), 15f, 9f, Move.CROSS, 500f + i * 24f, 2f, flap = true) { raw(path { moveTo(7f, 6f); quadTo(4f, 0f, 0f, 3f); quadTo(5f, 4f, 7f, 8f); quadTo(10f, 4f, 14f, 3f); quadTo(11f, 0f, 7f, 6f); close() }, 0xFFE8ECFF.toInt(), 0.8f) }
    }
    override fun Ink.front(v: Look) { for (i in 0 until 5) cloud(i * 100f, H + 30f, 260f, 130f, 0xFF0C1630.toInt(), 0.8f, 34); fog(H - 30f, 60f, 0xFF3A5080.toInt(), 0.35f, 26f) }
}

/** The shop: a magic bazaar after dark, shelves to the ceiling, carpets, lamps of coloured glass. */
internal object ShopPlace : Scenery() {
    private val GLASS = intArrayOf(0xFF40D8D0.toInt(), 0xFFFF9A40.toInt(), 0xFFE05AA0.toInt(), 0xFF7A8AFF.toInt(), 0xFF90E060.toInt())
    override fun dusk(v: Look) = intArrayOf(0xFF14202C.toInt(), 0xFF3A3038.toInt(), 0xFF0E0C14.toInt())
    override fun Ink.air(v: Look) { sunX = 200f; sunY = 90f; sun = 0xFFFFD090.toInt(); hazeColor = 0xFF2A3A48.toInt() }

    override fun Ink.sky(v: Look) {
        // The street seen through the arch.
        sky(-20f, H * 0.6f, 0xFF08142A.toInt(), 0xFF16385A.toInt(), 0xFF3E6A80.toInt(), 0xFFC08A60.toInt())
        for (i in 0 until 60) { val s = r(0.4f, 1.1f); oval(r(60f, 340f), r(0f, H * 0.22f), s, s, -1, r(0.4f, 1f)) }
        ball(252f, 84f, 15f, 0xFFF4E8C8.toInt()); glow(252f, 84f, 60f, 0xFFE8DCB0.toInt(), 0.4f)
        haze = 0.4f; for (i in 0 until 8) { val x = 60f + i * 40f; val h = r(60f, 120f); body(path { addRect(x - 18f, H * 0.36f - h, x + 18f, H * 0.4f, Path.Direction.CW) }, 0xFF6A5A5A.toInt(), Tex.PLASTER, 0.5f, 50f); body(path { moveTo(x - 17f, H * 0.36f - h); cubicTo(x - 24f, H * 0.36f - h - 24f, x - 4f, H * 0.36f - h - 26f, x, H * 0.36f - h - 40f); cubicTo(x + 4f, H * 0.36f - h - 26f, x + 24f, H * 0.36f - h - 24f, x + 17f, H * 0.36f - h); close() }, if (i % 2 == 0) 0xFF2E8A8A.toInt() else 0xFFC08A48.toInt(), Tex.SCALE, 0.5f, 30f, ao = 0f); raw(archPath(x, H * 0.36f - h + 34f, 9f, 18f), 0xFFFFD080.toInt()) }
        fog(H * 0.32f, 40f, 0xFFE0A070.toInt(), 0.35f, 6f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.12f
        // The wall of the shop with its great arch, and shelves on both sides.
        val wall = path { fillType = Path.FillType.EVEN_ODD; addRect(-60f, -30f, 460f, H + 30f, Path.Direction.CW); addPath(archPath(200f, H * 0.4f, 216f, H * 0.36f)) }
        body(wall, 0xFF4A3A44.toInt(), Tex.PLASTER, 0.7f, 100f, 0.1f, 0.4f, 0f, 1f, 0.3f)
        archStones(200f, H * 0.4f, 216f, H * 0.36f, 17f, 0xFF7A6458.toInt())
        for (row in 0 until 9) { val y = 96f + row * 74f; for (s in listOf(-1f, 1f)) { val a = if (s < 0) -30f else 312f; val b = a + 118f
            rect(a, y - 60f, b, y, 0xFF1A1218.toInt(), 0.75f); body(path { addRect(a - 4f, y, b + 4f, y + 8f, Path.Direction.CW) }, 0xFF7A5236.toInt(), Tex.WOOD, 0.7f, 60f, rot = 90f, ao = 0f)
            var x = a + 10f; while (x < b - 6f) { val k = rnd.nextInt(5); val col = GLASS[rnd.nextInt(5)]; when (k) {
                0, 1 -> { val h = r(20f, 34f); body(path { moveTo(x - 3f, y - h); lineTo(x - 3f, y - h * 0.66f); quadTo(x - 10f, y - h * 0.5f, x - 9f, y - 3f); quadTo(x, y + 1f, x + 9f, y - 3f); quadTo(x + 10f, y - h * 0.5f, x + 3f, y - h * 0.66f); lineTo(x + 3f, y - h); close() }, col, Tex.CRYSTAL, 0.4f, 24f, 0.6f, 0.4f, 0.9f, 1.2f, 0.1f); rect(x - 3.4f, y - h - 4f, x + 3.4f, y - h + 1f, 0xFF8A6A4A.toInt()); glow(x, y - 10f, 14f, col, 0.45f); if (row % 2 == 0 && k == 0) pulse(x, y - 11f, 17f, col, 0.4f, 0.5f, r(0.5f, 1.8f)); x += 23f }
                2 -> { books(x - 7f, y, 30f, 5, intArrayOf(0xFF7A3040.toInt(), 0xFF2E5A78.toInt(), 0xFF7A6A34.toInt())); x += 34f }
                3 -> { ball(x + 2f, y - 13f, 11f, col); body(path { moveTo(x - 9f, y); lineTo(x - 4f, y - 5f); lineTo(x + 8f, y - 5f); lineTo(x + 13f, y); close() }, 0xFFC09040.toInt(), Tex.METAL, 0.5f, 20f, ao = 0f); x += 30f }
                else -> { body(path { addRect(x - 8f, y - 19f, x + 13f, y, Path.Direction.CW) }, 0xFF8A5C38.toInt(), Tex.WOOD, 0.6f, 24f); rect(x - 8f, y - 12f, x + 13f, y - 9f, 0xFFD8A848.toInt()); x += 30f } } } } }
        // The balcony of the arch, with pots of glowing herbs, and wooden panels under it.
        val b = H * 0.4f
        for (i in 0 until 9) { val x = 104f + i * 24f; body(path { moveTo(x - 4f, b); quadTo(x - 9f, b - 13f, x - 3f, b - 25f); lineTo(x + 3f, b - 25f); quadTo(x + 9f, b - 13f, x + 4f, b); close() }, 0xFF8A7264.toInt(), Tex.STONE, 0.5f, 30f, rimW = 1f) }
        for (y in floatArrayOf(b - 32f, b)) body(path { addRect(84f, y, 316f, y + 9f, Path.Direction.CW) }, 0xFF9A8270.toInt(), Tex.STONE, 0.6f, 60f, rimW = 1.6f)
        for ((x, col) in listOf(112f to 0xFF50E0A0.toInt(), 290f to 0xFFE070D0.toInt())) { body(poly(x - 11f, b - 48f, x + 11f, b - 48f, x + 7f, b - 32f, x - 7f, b - 32f), 0xFFA8603C.toInt(), Tex.PLASTER, 0.5f, 20f); leaves(x, b - 56f, 13f, dark(col, 0.45f)); for (k in 0 until 6) glow(x + r(-10f, 10f), b - 56f + r(-8f, 8f), 5f, col, 0.9f); pulse(x, b - 56f, 22f, col, 0.35f, 0.4f, 1f) }
        for (i in 0 until 4) { val x = 92f + i * 54f; for (j in 0 until 4) body(path { addRect(x + 3f, b + 18f + j * 94f, x + 51f, b + 104f + j * 94f, Path.Direction.CW) }, 0xFF5A3E30.toInt(), Tex.WOOD, 0.7f, 70f, rimW = 1.6f, ao = 0.5f) }
        fog(H * 0.38f, 40f, 0xFFB08878.toInt(), 0.2f, 5f)
    }

    override fun Ink.mid(v: Look) {
        // Beams, coloured lamps, and carpets for sale; one of them does not want to stay.
        for (y in floatArrayOf(18f, 52f)) body(path { addRect(-40f, y - 7f, 440f, y + 7f, Path.Direction.CW) }, 0xFF5A3C28.toInt(), Tex.WOOD, 0.8f, 80f, rot = 90f, rimW = 1.4f)
        for (i in 0 until 7) { val col = GLASS[i % 5]; lantern(36f + i * 54f, 56f, 11f + (i % 3) * 2f, col, 0xFFC09040.toInt(), 3f, 22f + (i * 37) % 60) }
        for (s in listOf(-1f, 1f)) waving(200f + s * 118f, 58f, 50f, 170f, if (s < 0) 0xFF8A2E44.toInt() else 0xFF1E6A78.toInt(), 0xFFE0B050.toInt(), { x, y, z -> for (k in 1..3) stroke(0xFFE8C070.toInt(), 1.6f, 0.8f) { moveTo(x, y - z * 0.5f * k); lineTo(x + z * 0.36f * k, y); lineTo(x, y + z * 0.5f * k); lineTo(x - z * 0.36f * k, y); close() } }, torn = false, amp = 2f)
        piece(200f, H * 0.2f, 96f, 34f, Move.BOB, 11f, 0.8f, 0.5f, 0.5f) { body(path { moveTo(4f, 12f); quadTo(26f, 0f, 48f, 12f); quadTo(70f, 24f, 92f, 10f); lineTo(88f, 20f); quadTo(68f, 33f, 46f, 21f); quadTo(26f, 10f, 8f, 22f); close() }, 0xFFB04868.toInt(), Tex.CLOTH, 0.7f, 30f, rimW = 1.2f, ao = 0f); for (k in 0..4) { rod(4f + k * 0.9f, 13f + k * 2f, k * 0.9f, 15f + k * 2f, 0.8f, 0xFFE8C070.toInt()); rod(92f - k * 0.9f, 11f + k * 2f, 95f - k * 0.9f, 13f + k * 2f, 0.8f, 0xFFE8C070.toInt()) } }
        quiet(0xFF0A080E.toInt(), 0.8f)
    }

    override fun Ink.ground(v: Look) {
        // The counter, with scales, a cash box and a sleeping cat.
        val y = H * 0.87f
        body(path { addRect(-60f, y, 460f, H + 30f, Path.Direction.CW) }, 0xFF5A3A26.toInt(), Tex.WOOD, 0.8f, 90f, 0.2f, 0.7f); body(path { addRect(-60f, y - 11f, 460f, y + 3f, Path.Direction.CW) }, 0xFF9A6A42.toInt(), Tex.WOOD, 0.7f, 110f, rot = 90f, rimW = 2f, ao = 0f)
        for (i in 0 until 6) { val x = 6f + i * 78f; stroke(0xFF2A1810.toInt(), 2f, 0.8f) { addRect(x - 30f, y + 16f, x + 30f, H + 20f, Path.Direction.CW) }; rune(x, y + 48f, 20f, 0xFFD8A848.toInt(), 0.5f) }
        val cx = 66f; body(path { moveTo(cx - 30f, y - 10f); cubicTo(cx - 40f, y - 40f, cx + 14f, y - 42f, cx + 26f, y - 10f); close() }, 0xFF2A2430.toInt(), Tex.CLOTH, 0.4f, 30f); ball(cx + 22f, y - 19f, 11f, 0xFF2A2430.toInt()); for (k in listOf(-1f, 1f)) raw(poly(cx + 22f + k * 9f, y - 24f, cx + 22f + k * 8f, y - 36f, cx + 22f + k * 1f, y - 28f), 0xFF2A2430.toInt()); pulse(cx - 4f, y - 26f, 26f, 0xFF806890.toInt(), 0.12f, 1f, 1.2f)
        val sx = 336f; rod(sx, y - 10f, sx, y - 70f, 4f, 0xFFD8A848.toInt()); rod(sx - 28f, y - 64f, sx + 28f, y - 68f, 3f, 0xFFD8A848.toInt()); for (k in listOf(-1f, 1f)) { for (q in listOf(-1f, 1f)) rod(sx + k * 28f, y - 66f - k * 2f, sx + k * 28f + q * 11f, y - 38f - k * 2f, 0.8f, 0xFFB08838.toInt()); body(path { moveTo(sx + k * 28f - 13f, y - 38f - k * 2f); quadTo(sx + k * 28f, y - 25f, sx + k * 28f + 13f, y - 38f - k * 2f); close() }, 0xFFD8A848.toInt(), Tex.METAL, 0.5f, 20f, ao = 0f) }; for (i in 0 until 6) ball(sx + 22f + i * 2.6f, y - 42f - (i % 2) * 3f, 2.6f, 0xFFFFD860.toInt())
        for (i in 0 until 9) { oval(140f + r(-20f, 26f), y - 13f - r(0f, 5f), 5f, 2.2f, if (i % 2 == 0) 0xFFFFD860.toInt() else 0xFFD8A030.toInt()) }
        candle(270f, y - 11f, 8f, 26f)
    }
    override fun Ink.near(v: Look) {
        emit(Dot.GLOW, 0f, 400f, H * 0.2f, H, 3f, -6f, 5f, 1.6f, 0xFFFFD890.toInt(), 7f, 0xFF60E0D8.toInt())
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 196f; body(path { moveTo(x - 26f, H + 20f); quadTo(x - 38f, H * 0.95f, x - 18f, H * 0.9f); lineTo(x + 18f, H * 0.9f); quadTo(x + 38f, H * 0.95f, x + 26f, H + 20f); close() }, 0xFF9A5A3A.toInt(), Tex.PLASTER, 0.6f, 50f) }
        ray(200f, -20f, H * 0.6f, 100f, 0f, 0xFFFFD8A0.toInt(), 0.1f)
    }
    override fun Ink.front(v: Look) { for (i in 0 until 7) { val x = if (i % 2 == 0) -6f + i * 8f else 406f - i * 8f; chain(x, -20f, x, 60f + i * 12f, 0f, 14f, 0xFF2A1E18.toInt()); ball(x, 70f + i * 12f, 13f, dark(GLASS[i % 5], 0.65f)) } }
}

/** The wardrobe: the royal tailor's hall, mirrors that remember, robes on stands, a moonlit window. */
internal object WardrobePlace : Scenery() {
    private const val GOLD = 0xFFD8AC5A.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF241430.toInt(), 0xFF4A2A50.toInt(), 0xFF120A18.toInt())
    override fun Ink.air(v: Look) { sunX = 200f; sunY = 110f; sun = 0xFFFFE0C0.toInt(); hazeColor = 0xFF3A2448.toInt() }

    override fun Ink.sky(v: Look) {
        // Wallpaper with crowns and moons.
        sky(-20f, H + 20f, 0xFF2A1636.toInt(), 0xFF4A2850.toInt(), 0xFF3A1E40.toInt(), 0xFF1A0E20.toInt())
        for (j in 0 until 19) for (i in 0 until 10) { val x = i * 46f + (j % 2) * 23f - 8f; val y = j * 50f; stroke(0xFFB878A8.toInt(), 1.4f, 0.24f) { moveTo(x, y - 20f); quadTo(x + 19f, y, x, y + 20f); quadTo(x - 19f, y, x, y - 20f) }; oval(x, y, 3f, 4f, 0xFFD8A070.toInt(), 0.3f) }
        texture(path { addRect(-60f, -30f, 460f, H + 30f, Path.Direction.CW) }, Tex.CLOTH, 0.5f, 120f)
        glow(200f, 130f, 190f, 0xFFFFC890.toInt(), 0.35f)
    }
    override fun Ink.far(v: Look) {
        haze = 0.1f
        // The window, and the moon in it.
        val b = H * 0.4f; raw(archPath(200f, b, 130f, H * 0.32f), 0xFF14204A.toInt()); c.save(); c.clipPath(archPath(200f, b, 130f, H * 0.32f)); glow(222f, H * 0.17f, 90f, 0xFF90A0F0.toInt(), 0.8f); ball(222f, H * 0.17f, 22f, 0xFFF0EEF8.toInt(), Tex.PLASTER); for (i in 0 until 40) { val s = r(0.5f, 1.3f); oval(r(136f, 264f), r(H * 0.08f, b), s, s, -1, r(0.4f, 1f)) }; for (i in 0 until 5) cloud(140f + i * 32f, b - 8f, 80f, 40f, 0xFF3A3A78.toInt(), 0.9f); c.restore()
        archStones(200f, b, 130f, H * 0.32f, 13f, GOLD, tex = Tex.METAL); for (k in listOf(-32f, 0f, 32f)) rod(200f + k, b, 200f + k, H * 0.12f + abs(k) * 0.9f, 3f, 0xFF8A6A3A.toInt()); for (y in floatArrayOf(0.2f, 0.3f)) rod(136f, H * y, 264f, H * y, 3f, 0xFF8A6A3A.toInt())
        for (i in 0 until 3) ray(180f + i * 24f, H * 0.12f, H * 0.6f, 50f, 14f - i * 14f, 0xFFB0B8FF.toInt(), 0.16f)
        // Tall mirrors.
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 138f; val p = archPath(x, H * 0.52f, 74f, H * 0.36f, false); body(archPath(x, H * 0.53f, 92f, H * 0.385f, false), GOLD, Tex.METAL, 0.6f, 50f, rimW = 2f); raw(p, 0xFF5A6488.toInt()); c.save(); c.clipPath(p); soft(x, H * 0.3f, 40f, H * 0.2f, 0xFFA8B4E0.toInt(), 0.6f); for (k in 0 until 3) raw(poly(x - 60f + k * 34f, H * 0.53f, x - 10f + k * 34f, H * 0.14f, x + 2f + k * 34f, H * 0.14f, x - 48f + k * 34f, H * 0.53f), -1, 0.13f); soft(x, H * 0.48f, 26f, H * 0.09f, 0xFF241A3A.toInt(), 0.7f); c.restore(); pulse(x, H * 0.32f, 40f, 0xFFB0C0FF.toInt(), 0.3f, 0.6f, 0.7f, ry = 110f); crystal(x, H * 0.155f, 22f, 0f, 11f, 0xFFFF80B0.toInt()) }
    }

    /** A robe on its stand. */
    private fun Ink.robe(x: Float, y: Float, h: Float, col: Int, trim: Int, hat: Boolean) {
        contact(x, y, h * 0.3f); rod(x, y, x, y - h, h * 0.03f, 0xFF7A5438.toInt()); for (k in listOf(-1f, 1f)) rod(x, y - h * 0.03f, x + k * h * 0.16f, y, h * 0.03f, 0xFF7A5438.toInt())
        val p = path { moveTo(x - h * 0.05f, y - h * 0.84f); lineTo(x - h * 0.17f, y - h * 0.78f); lineTo(x - h * 0.3f, y - h * 0.42f); lineTo(x - h * 0.19f, y - h * 0.38f); lineTo(x - h * 0.13f, y - h * 0.56f); lineTo(x - h * 0.23f, y - h * 0.09f); quadTo(x, y - h * 0.03f, x + h * 0.23f, y - h * 0.09f); lineTo(x + h * 0.13f, y - h * 0.56f); lineTo(x + h * 0.19f, y - h * 0.38f); lineTo(x + h * 0.3f, y - h * 0.42f); lineTo(x + h * 0.17f, y - h * 0.78f); lineTo(x + h * 0.05f, y - h * 0.84f); close() }
        body(p, col, Tex.CLOTH, 0.7f, 50f, rimW = 2f); stroke(trim, h * 0.018f) { moveTo(x - h * 0.23f, y - h * 0.09f); quadTo(x, y - h * 0.03f, x + h * 0.23f, y - h * 0.09f); moveTo(x, y - h * 0.82f); lineTo(x, y - h * 0.07f) }; for (i in 0 until 5) oval(x + r(-0.12f, 0.12f) * h, y - h * r(0.14f, 0.5f), h * 0.014f, h * 0.014f, trim); rod(x - h * 0.12f, y - h * 0.55f, x + h * 0.12f, y - h * 0.55f, h * 0.03f, trim)
        if (hat) { body(path { moveTo(x - h * 0.1f, y - h * 0.94f); quadTo(x - h * 0.02f, y - h * 1.1f, x + h * 0.09f, y - h * 1.24f); quadTo(x + h * 0.07f, y - h * 1.06f, x + h * 0.1f, y - h * 0.94f); close() }, col, Tex.CLOTH, 0.6f, 40f); body(path { addOval(RectF(x - h * 0.19f, y - h * 0.97f, x + h * 0.19f, y - h * 0.9f), Path.Direction.CW) }, col, Tex.CLOTH, 0.6f, 40f, ao = 0f) } else ball(x, y - h * 0.92f, h * 0.065f, 0xFFB89068.toInt(), Tex.WOOD)
    }

    override fun Ink.mid(v: Look) {
        haze = 0f
        body(path { addRect(-60f, H * 0.72f - 26f, 460f, H * 0.72f + 2f, Path.Direction.CW) }, 0xFF5A3448.toInt(), Tex.WOOD, 0.7f, 70f, rot = 90f, rimW = 1.6f); body(path { addRect(118f, H * 0.4f, 282f, H * 0.4f + 11f, Path.Direction.CW) }, GOLD, Tex.METAL, 0.5f, 50f, rimW = 2f)
        for (x in floatArrayOf(152f, 248f)) for (k in 0 until 4) { val y = H * 0.4f + 26f + k * 48f; stroke(GOLD, 1.4f, 0.35f) { addRect(x - 40f, y, x + 40f, y + 38f, Path.Direction.CW) } }
        robe(54f, H * 0.62f, 190f, 0xFF3A4A9A.toInt(), GOLD, true); robe(350f, H * 0.62f, 196f, 0xFF8A2E4A.toInt(), GOLD, true)
        // The chandelier.
        chain(200f, -20f, 200f, 54f, 0f, 11f, GOLD); for (k in listOf(-1f, 1f)) for (i in 1..3) { val x = 200f + k * i * 24f; stroke(GOLD, 3f) { moveTo(200f, 60f); quadTo(200f + k * i * 12f, 92f - i * 4f, x, 72f - i * 2f) }; candle(x, 72f - i * 2f, 5f, 14f) }; ball(200f, 62f, 9f, GOLD); crystal(200f, 66f, 30f, 3.1416f, 11f, 0xFFFFE8C8.toInt()); pulse(200f, 60f, 130f, 0xFFFFC880.toInt(), 0.4f, 0.2f, 1.6f)
        quiet(0xFF0C0612.toInt(), 0.8f)
    }
    override fun Ink.ground(v: Look) {
        val top = H * 0.72f
        floor(top, 200f, 201) { sheet(0xFF4A2C30.toInt()); for (j in 0 until 10) for (i in 0 until 10) { c.save(); c.translate(i * 40f + 20f, j * 40f + 20f); c.rotate(if ((i + j) % 2 == 0) 0f else 90f); for (k in 0 until 4) body(path { addRect(-19.6f, -19.6f + k * 10f, 19.6f, -10.2f + k * 10f, Path.Direction.CW) }, mix(0xFF6A4436.toInt(), 0xFF4E3030.toInt(), rnd.nextFloat()), null, lit = 0.1f, shade = 0.2f, rimW = 1f, ao = 0f); c.restore() }; grain(Tex.WOOD, 0.6f) }
        raw(road(top, 100f), 0xFF7A2440.toInt(), 0.85f); strokeP(road(top, 92f), GOLD, 2f, 0.7f)
        settle(top, 0.6f, 0.4f, 0xFF0C0612.toInt()); seam(top, 50f, 0.8f)
    }
    override fun Ink.near(v: Look) {
        // The tailor's things: rolls of cloth, a chest, threads and a big pair of scissors.
        for (i in 0 until 5) { val x = -4f + (i % 3) * 22f; val y = H * 0.97f - (i / 3) * 26f; ball(x + 10f, y - 14f, 14f, intArrayOf(0xFF8A3A5A.toInt(), 0xFF2E6A8A.toInt(), 0xFFB08040.toInt(), 0xFF5A4A9A.toInt(), 0xFF3A7A5A.toInt())[i], Tex.CLOTH); line.shader = null; for (q in 1..3) { line.strokeWidth = 1f; line.color = fade(0xFF140A18.toInt(), 0.5f); c.drawCircle(x + 10f, y - 14f, q * 3.6f, line) } }
        val x = 346f; val y = H * 0.975f; body(path { addRect(x - 40f, y - 42f, x + 50f, y, Path.Direction.CW) }, 0xFF6A4030.toInt(), Tex.WOOD, 0.8f, 50f); body(path { addRoundRect(RectF(x - 44f, y - 62f, x + 54f, y - 38f), 12f, 12f, Path.Direction.CW) }, 0xFF7E5038.toInt(), Tex.WOOD, 0.7f, 50f); for (k in listOf(-24f, 32f)) rect(x + k - 4f, y - 62f, x + k + 4f, y, GOLD); ball(x + 4f, y - 36f, 6f, GOLD)
        for (i in 0 until 3) { val a = 318f + i * 16f; body(path { addRect(a - 5f, y - 80f, a + 5f, y - 64f, Path.Direction.CW) }, intArrayOf(0xFFE06080.toInt(), 0xFF60C0E0.toInt(), 0xFFF0C860.toInt())[i], Tex.CLOTH, 0.7f, 10f, ao = 0f); rect(a - 7f, y - 82f, a + 7f, y - 79f, 0xFF9A7048.toInt()); rect(a - 7f, y - 65f, a + 7f, y - 62f, 0xFF9A7048.toInt()) }
        // A needle that sews by itself.
        piece(112f, H * 0.68f, 60f, 40f, Move.BOB, 9f, 1.4f, 0.5f, 0.5f) { stroke(0xFFFF90B8.toInt(), 1.2f, 0.9f) { moveTo(2f, 30f); cubicTo(14f, 6f, 26f, 40f, 38f, 14f) }; rod(36f, 16f, 56f, 4f, 2f, 0xFFE8ECF4.toInt()); glow(56f, 4f, 8f, -1, 0.9f) }
        emit(Dot.GLOW, 0f, 400f, H * 0.15f, H, 3f, -6f, 5f, 1.6f, 0xFFFFD8A0.toInt(), 7f, 0xFFE0A0FF.toInt()); emit(Dot.STAR, 100f, 300f, H * 0.6f, H * 0.7f, 4f, -10f, 0.7f, 1.6f, 0xFFFFC0E0.toInt(), 4f)
    }
    override fun Ink.front(v: Look) {
        for (s in listOf(-1f, 1f)) for (i in 0 until 4) { val x = 200f + s * (222f - i * 13f); body(path { moveTo(x - 10f, -20f); lineTo(x + 10f, -20f); cubicTo(x + 8f, H * 0.3f, x + s * 8f + 6f, H * 0.4f, x + s * 14f + 5f, H * 0.52f); quadTo(x + 9f, H * 0.7f, x + 12f, H + 20f); lineTo(x - 12f, H + 20f); quadTo(x - 9f, H * 0.7f, x + s * 14f - 5f, H * 0.52f); cubicTo(x + s * 8f - 6f, H * 0.4f, x - 8f, H * 0.3f, x - 10f, -20f); close() }, if (i % 2 == 0) 0xFF4A1430.toInt() else 0xFF360E24.toInt(), Tex.CLOTH, 0.6f, 60f, ao = 0.1f) }
    }
}

/** The spellbook: the observatory at the top of the academy; a great telescope, orreries, pages in the air. */
internal object SpellbookPlace : Scenery() {
    private const val BRASS = 0xFFC8984A.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF10102E.toInt(), 0xFF2E2A58.toInt(), 0xFF0C0A1A.toInt())
    override fun Ink.air(v: Look) { sunX = 200f; sunY = 60f; sun = 0xFFC8C8FF.toInt(); hazeColor = 0xFF2A2850.toInt() }

    override fun Ink.sky(v: Look) {
        sky(-20f, H * 0.5f, 0xFF04061C.toInt(), 0xFF10184A.toInt(), 0xFF3A3480.toInt(), 0xFF7A5AA0.toInt())
        veil(Tex.wisps, -40f, -20f, 440f, H * 0.5f, 0xFFB080FF.toInt(), 0.45f, 260f); veil(Tex.wisps, -40f, -20f, 440f, H * 0.5f, 0xFF50C0F0.toInt(), 0.25f, 190f)
        for (i in 0 until 230) { val s = r(0.3f, 1.3f); oval(r(-26f, 426f), r(-16f, H * 0.45f), s, s, if (i % 4 == 0) 0xFFFFE8B8.toInt() else -1, r(0.4f, 1f)) }
        for (i in 0 until 12) pulse(r(60f, 340f), r(0f, H * 0.36f), r(4f, 7f), -1, 0.8f, 0.6f, r(0.7f, 2f))
        emit(Dot.STAR, 60f, 400f, 0f, H * 0.2f, -260f, 120f, 0.25f, 1.6f, 0xFFE8ECFF.toInt(), 0.9f)
    }
    override fun Ink.far(v: Look) {
        haze = 0.08f
        // The dome: iron ribs and a wide opening to the stars.
        val cx = 200f; val b = H * 0.4f
        val shell = path { fillType = Path.FillType.EVEN_ODD; addRect(-60f, -30f, 460f, H + 30f, Path.Direction.CW); moveTo(56f, b); cubicTo(40f, H * 0.12f, 120f, H * 0.02f, 200f, H * 0.015f); cubicTo(280f, H * 0.02f, 360f, H * 0.12f, 344f, b); close() }
        body(shell, 0xFF343058.toInt(), Tex.METAL, 0.7f, 110f, 0.15f, 0.4f, 0f, 1f, 0.2f)
        for (i in -3..3) stroke(BRASS, if (abs(i) == 3) 7f else 2.6f, if (abs(i) == 3) 1f else 0.75f) { moveTo(cx + i * 48f, b); cubicTo(cx + i * 53f, H * 0.16f, cx + i * 28f, H * 0.03f, cx, H * 0.012f) }; for (k in floatArrayOf(0.13f, 0.25f)) stroke(BRASS, 2.4f, 0.75f) { moveTo(cx - 146f + (0.25f - k) * 240f, H * k); quadTo(cx, H * (k - 0.05f), cx + 146f - (0.25f - k) * 240f, H * k) }
        body(path { addRect(-60f, b, 460f, b + 16f, Path.Direction.CW) }, BRASS, Tex.METAL, 0.6f, 80f, rimW = 2f); for (i in 0 until 13) rune(8f + i * 32f, b + 8f, 10f, 0xFFFFF0B8.toInt(), 0.9f, i)
        // Shelves of scrolls and books under the ring.
        for (row in 0 until 7) { val y = b + 76f + row * 60f; for (s in listOf(-1f, 1f)) { val a = if (s < 0) -30f else 306f; rect(a, y - 54f, a + 124f, y, 0xFF120E20.toInt(), 0.8f); body(path { addRect(a - 4f, y, a + 128f, y + 7f, Path.Direction.CW) }, 0xFF6A4A38.toInt(), Tex.WOOD, 0.7f, 60f, rot = 90f, ao = 0f); if ((row + (if (s < 0) 0 else 1)) % 2 == 0) { var x = a + 5f; while (x < a + 112f) { val w = r(7f, 13f); val h = r(30f, 47f); val col = intArrayOf(0xFF5A3A78.toInt(), 0xFF2E4A78.toInt(), 0xFF7A4038.toInt(), 0xFF3A6A5A.toInt(), 0xFF806038.toInt())[rnd.nextInt(5)]; body(path { addRect(x, y - h, x + w, y, Path.Direction.CW) }, col, Tex.CLOTH, 0.6f, 30f, rimW = 1f, ao = 0.3f); for (k in floatArrayOf(0.14f, 0.8f)) rect(x + 1f, y - h * k - 2f, x + w - 1f, y - h * k, BRASS, 0.85f); if (rnd.nextInt(4) == 0) glow(x + w / 2f, y - h * 0.5f, 7f, 0xFFB0A0FF.toInt(), 0.8f); x += w + 0.6f } } else for (i in 0 until 16) { val x = a + 10f + (i % 8) * 14f; val yy = y - 7f - (i / 8) * 13f; ball(x, yy, 6.4f, 0xFFD8C8A0.toInt()); oval(x, yy, 2.4f, 2.4f, 0xFF7A6244.toInt()) } } }
        fog(b + 10f, 40f, 0xFF7A70C0.toInt(), 0.25f, 6f)
    }
    override fun Ink.mid(v: Look) {
        // An orrery turning over everything.
        val x = 292f; val y = H * 0.19f
        rod(x, y + 6f, x, H * 0.44f, 5f, BRASS); ball(x, y, 13f, 0xFFFFD070.toInt()); pulse(x, y, 60f, 0xFFFFC860.toInt(), 0.6f, 0.3f, 1f)
        for ((i, k) in floatArrayOf(28f, 44f, 62f).withIndex()) piece(x, y, k * 2f + 24f, k * 2f + 24f, Move.SPIN, 16f - i * 5f, 1f, 0.5f, 0.5f) { val m = k + 12f; line.shader = null; line.strokeWidth = 1.6f; line.color = BRASS; c.drawCircle(m, m, k, line); ball(m + k, m, 6f + i * 1.8f, intArrayOf(0xFF60C8E8.toInt(), 0xFFE07A5A.toInt(), 0xFFA890E8.toInt())[i], Tex.PLASTER); if (i == 1) ball(m - k, m, 4f, 0xFFB8C0C8.toInt()) }
        // The telescope.
        c.save(); c.translate(98f, H * 0.36f); c.rotate(-52f); body(path { addRoundRect(RectF(-60f, -15f, 30f, 15f), 5f, 5f, Path.Direction.CW) }, 0xFF5A4A8A.toInt(), Tex.METAL, 0.6f, 50f, rimW = 2f); body(path { addRoundRect(RectF(26f, -19f, 104f, 19f), 5f, 5f, Path.Direction.CW) }, BRASS, Tex.METAL, 0.6f, 50f, rimW = 2.4f); for (k in floatArrayOf(-58f, -14f, 26f, 98f)) body(path { addRect(k - 4f, -21f, k + 5f, 21f, Path.Direction.CW) }, light(BRASS, 0.15f), Tex.METAL, 0.5f, 30f, ao = 0f); body(path { addRect(-84f, -8f, -60f, 8f, Path.Direction.CW) }, BRASS, Tex.METAL, 0.5f, 30f); oval(105f, 0f, 5f, 17f, 0xFF90C8FF.toInt()); c.restore()
        glow(162f, H * 0.262f, 26f, 0xFFA0D0FF.toInt(), 0.6f); for (k in listOf(-1f, 1f)) rod(98f, H * 0.37f, 98f + k * 34f, H * 0.52f, 6f, 0xFF7A5438.toInt()); ball(98f, H * 0.365f, 12f, BRASS)
        quiet(0xFF08061A.toInt(), 0.8f)
    }
    override fun Ink.ground(v: Look) {
        // The great book on its desk, writing itself.
        val y = H * 0.9f
        body(path { addRect(-60f, y, 460f, H + 30f, Path.Direction.CW) }, 0xFF4A3028.toInt(), Tex.WOOD, 0.8f, 90f, rot = 90f); body(path { addRect(-60f, y - 8f, 460f, y + 4f, Path.Direction.CW) }, 0xFF7E5840.toInt(), Tex.WOOD, 0.7f, 110f, rot = 90f, rimW = 2f, ao = 0f)
        for (s in listOf(-1f, 1f)) { val p = path { moveTo(200f, y - 14f); quadTo(200f + s * 40f, y - 46f, 200f + s * 112f, y - 30f); lineTo(200f + s * 124f, y - 6f); quadTo(200f + s * 46f, y - 20f, 200f, y + 2f); close() }; body(p, 0xFFE8D8B0.toInt(), Tex.PLASTER, 0.4f, 40f, rimW = 1.6f, ao = 0.2f); for (i in 0 until 4) stroke(0xFF5A4030.toInt(), 1.1f, 0.7f) { moveTo(200f + s * 14f, y - 17f + i * 4f); quadTo(200f + s * 46f, y - 38f + i * 5f, 200f + s * 106f, y - 27f + i * 5f) } }
        pulse(200f, y - 26f, 120f, 0xFFA890FF.toInt(), 0.4f, 0.4f, 0.9f, ry = 60f); for (i in 0 until 5) glyph(140f + i * 30f, y - 58f - (i % 2) * 14f, 13f, 0xFFC0B0FF.toInt(), 6f)
        candle(34f, y - 8f, 10f, 34f); candle(56f, y - 8f, 8f, 22f); candle(368f, y - 8f, 10f, 30f)
        rod(330f, y - 8f, 344f, y - 44f, 2f, 0xFFF0F0FF.toInt()); body(path { moveTo(336f, y - 26f); quadTo(334f, y - 50f, 350f, y - 62f); quadTo(354f, y - 42f, 338f, y - 24f); close() }, 0xFF80A8E8.toInt(), Tex.LEAF, 0.5f, 20f, ao = 0f); body(path { addRoundRect(RectF(318f, y - 22f, 338f, y - 6f), 4f, 4f, Path.Direction.CW) }, 0xFF2A2448.toInt(), Tex.CRYSTAL, 0.4f, 20f)
    }
    override fun Ink.near(v: Look) {
        emit(Dot.PAGE, 0f, 400f, H * 0.2f, H * 0.9f, 7f, -9f, 0.5f, 7f, 0xFFE8DCB8.toInt(), 12f)
        emit(Dot.GLOW, 0f, 400f, H * 0.2f, H, 3f, -7f, 5f, 1.6f, 0xFFC0B0FF.toInt(), 7f, 0xFFFFE0A0.toInt())
        for (i in 0 until 4) floatingCandle(if (i % 2 == 0) 20f + i * 12f else 384f - i * 8f, H * (0.5f + i * 0.08f), 12f)
        for (i in 0 until 3) ray(150f + i * 50f, -20f, H * 0.62f, 54f, 10f - i * 10f, 0xFFB0B0FF.toInt(), 0.14f)
    }
    override fun Ink.front(v: Look) {
        gear(0f, H + 8f, 72f, 16, 0xFF241C2C.toInt(), 6); gear(404f, H + 14f, 80f, 18, 0xFF201A2C.toInt(), 6)
        for (s in listOf(0f, 400f)) chain(if (s == 0f) 10f else 390f, -20f, if (s == 0f) 10f else 390f, 74f, 0f, 12f, 0xFF241C30.toInt())
    }
}
