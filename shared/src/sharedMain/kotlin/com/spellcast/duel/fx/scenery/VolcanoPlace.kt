package com.spellcast.duel.fx.scenery

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Heart of the Volcano: a crust of black stone on a sea of fire, before a mountain that never
 * stops erupting. Basalt pillars, giant chains, and the bones of what they once held.
 */
internal object VolcanoPlace : Scenery() {
    private const val LAVA = 0xFFFF6A18.toInt()
    private const val HOT = 0xFFFFD060.toInt()
    private const val BASALT = 0xFF4A3638.toInt()

    override fun dusk(v: Look) = intArrayOf(0xFF1E0808.toInt(), 0xFF8A2410.toInt(), 0xFF180808.toInt())
    override fun Ink.air(v: Look) {
        sunX = 250f; sunY = 130f; sun = 0xFFFF9A4A.toInt(); hazeColor = 0xFFA83A1C.toInt()
        live?.let { it.anger = 0xFFFF2A08.toInt(); it.rubble = 0xFF5A4040.toInt(); it.rumbles = true }
    }

    override fun Ink.sky(v: Look) {
        sky(-20f, hz + 40f, 0xFF140507.toInt(), 0xFF3A0E0E.toInt(), 0xFF8A2412.toInt(), 0xFFE8641E.toInt(), 0xFFFFB048.toInt()); rect(-60f, hz + 39f, 460f, H + 30f, 0xFF5A1408.toInt())
        glow(262f, 120f, 220f, LAVA, 0.6f)
        for (i in 0 until 10) cloud(r(-20f, 420f), r(4f, 110f), r(130f, 220f), r(30f, 52f), mix(0xFF2A1214.toInt(), 0xFF7A2A1A.toInt(), r(0f, 1f)), 0.9f)
        veil(Tex.wisps, -60f, -20f, 460f, 190f, 0xFFFF7A30.toInt(), 0.2f, 240f)
        storm(180f, 340f, -10f, 110f, 5f, 0xFFFF9A60.toInt())
        fog(60f, 60f, 0xFF1E0A0A.toInt(), 0.7f, 9f, 560f); fog(130f, 40f, 0xFF5A1A10.toInt(), 0.5f, -6f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.42f
        // The mountain, open at the top and bleeding.
        val m = path { moveTo(110f, hz + 30f); quadTo(200f, 220f, 232f, 128f); lineTo(243f, 134f); lineTo(258f, 126f); lineTo(274f, 135f); lineTo(290f, 127f); quadTo(320f, 220f, 420f, hz + 30f); close() }
        body(m, 0xFF5A2C28.toInt(), Tex.ROCK, 0.85f, 120f, 0.1f, 0.6f, 0.9f, 2.6f, 0f)
        c.save(); c.clipPath(m)
        for (i in 0 until 7) { var x = 238f + i * 8f; var y = 126f; val d = (i - 3f) * 3.2f; val w = r(1.6f, 4f); val p = path { moveTo(x, y); while (y < hz + 30f) { x += d * r(0.2f, 1.4f) + r(-4f, 4f); y += 14f; lineTo(x, y) } }; strokeP(p, 0xFFC8300C.toInt(), w * 2.6f, 0.6f); strokeP(p, LAVA, w * 1.4f); strokeP(p, HOT, w * 0.5f) }
        c.restore()
        glow(262f, 126f, 60f, HOT, 0.9f, 30f)
        pulse(262f, 112f, 90f, LAVA, 0.7f, 0.35f, 2.2f)
        flame(262f, 134f, 44f, LAVA, HOT); flame(248f, 134f, 28f, LAVA, HOT); flame(278f, 134f, 30f, LAVA, HOT)
        emit(Dot.EMBER, 246f, 278f, 118f, 128f, 0f, -70f, 9f, 2.4f, 0xFFFFA040.toInt(), 1.8f)
        haze = 0.3f
        for (i in 0 until 11) { val x = -10f + i * 42f; if (x < 140f || x > 320f) peak(x, hz - r(50f, 120f), x - r(20f, 34f), x + r(20f, 34f), hz + 30f, 0xFF4A2626.toInt(), 0, 0f) }
        fog(hz - 8f, 44f, 0xFFFF7A30.toInt(), 0.4f, 8f, lit = true)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.12f
        // The gate of the old fire forge: two black towers and what hung between them.
        for (s in listOf(-1f, 1f)) {
            val x = 200f + s * 128f
            val p = path { moveTo(x - 30f, hz + 30f); lineTo(x - 22f, 104f); lineTo(x - 28f, 98f); lineTo(x - 26f, 74f); lineTo(x - 14f, 84f); lineTo(x - 7f, 60f - s * 8f); lineTo(x + 5f, 84f); lineTo(x + 14f, 72f); lineTo(x + 26f, 78f); lineTo(x + 28f, 98f); lineTo(x + 22f, 104f); lineTo(x + 30f, hz + 30f); close() }
            masonry(p, BASALT, 17f, 9f, Tex.ROCK, texA = 0.6f)
            window(x, 190f, 15f, 42f, 0xFF5A4242.toInt(), LAVA); pulse(x, 170f, 40f, LAVA, 0.5f, 0.4f, 1.8f)
            for (i in 0 until 3) { var a = x + r(-20f, 20f); var b = r(200f, 240f); val q = path { moveTo(a, b); repeat(6) { a += r(-7f, 7f); b += r(6f, 13f); lineTo(a, b) } }; strokeP(q, LAVA, 2.4f, 0.8f); strokeP(q, HOT, 0.9f) }
            chain(x - s * 24f, 100f, x - s * 70f, 40f, 16f, 9f, 0xFF7A5A50.toInt())
        }
        for (i in 0 until 9) { val x = if (i % 2 == 0) r(-10f, 60f) else r(340f, 410f); hexes(x, hz + 32f, r(60f, 130f), r(18f, 26f)) }
        // Lava falls from the walls behind them.
        for (x in floatArrayOf(30f, 372f)) { flow(path { moveTo(x - 9f, hz - 90f); lineTo(x + 9f, hz - 90f); lineTo(x + 14f, hz + 34f); lineTo(x - 14f, hz + 34f); close() }, x - 14f, hz - 90f, x + 14f, hz + 34f, Tex.streaks, HOT, 0.9f, 60f, 0f, 60f, 2f); stroke(LAVA, 24f, 0.9f) { moveTo(x, hz - 84f); lineTo(x, hz + 34f) }; pulse(x, hz + 20f, 60f, LAVA, 0.6f, 0.3f, 2f) }
        soft(200f, gy - 50f, 92f, 104f, 0xFF1E0808.toInt(), 0.7f)
        fog(hz + 10f, 30f, LAVA, 0.35f, -10f, lit = true)
    }

    /** Six-sided basalt pillars, side by side. */
    private fun Ink.hexes(x: Float, base: Float, h: Float, w: Float, n: Int = 4, col: Int = BASALT) {
        for (i in (0 until n).sortedBy { kotlin.math.abs(it - n / 2) }.reversed()) {
            val px = x + (i - n / 2f) * w * 0.72f; val ph = h * r(0.6f, 1f); val t = base - ph
            body(poly(px - w * 0.5f, t, px - w * 0.18f, t + w * 0.18f, px - w * 0.18f, base, px - w * 0.5f, base), dark(col, if (sunX < x) 0f else 0.35f), Tex.ROCK, 0.6f, 70f, rimW = 1.2f, ao = 0.3f)
            body(poly(px - w * 0.18f, t + w * 0.18f, px + w * 0.24f, t + w * 0.17f, px + w * 0.24f, base, px - w * 0.18f, base), dark(col, 0.12f), Tex.ROCK, 0.6f, 70f, rimW = 1.2f, ao = 0.3f)
            body(poly(px + w * 0.24f, t + w * 0.17f, px + w * 0.5f, t, px + w * 0.5f, base, px + w * 0.24f, base), dark(col, if (sunX < x) 0.4f else 0f), Tex.ROCK, 0.6f, 70f, rimW = 1.2f, ao = 0.3f)
            body(poly(px - w * 0.5f, t, px - w * 0.18f, t + w * 0.18f, px + w * 0.24f, t + w * 0.17f, px + w * 0.5f, t, px + w * 0.2f, t - w * 0.15f, px - w * 0.24f, t - w * 0.14f), light(col, 0.18f), Tex.ROCK, 0.4f, 60f, rimW = 1.2f, ao = 0f)
        }
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 12f
        // The sea of fire shows between the plates.
        floor(top, 300f, 41) {
            rect(0f, 0f, 400f, 400f, 0xFFD84810.toInt())
            for (i in 0 until 30) glow(r(0f, 400f), r(0f, 400f), r(20f, 60f), HOT, 0.5f)
            val n = 6; val pts = Array(n * n) { k -> floatArrayOf((k % n + 0.5f + r(-0.3f, 0.3f)) * 400f / n, (k / n + 0.5f + r(-0.3f, 0.3f)) * 400f / n) }
            for (k in 0 until n * n) for (oy in -1..1) for (ox in -1..1) {
                val px = pts[k][0] + ox * 400f; val py = pts[k][1] + oy * 400f
                if (px < -60f || px > 460f || py < -60f || py > 460f) continue
                val rr = java.util.Random(k * 31L); val gap = 0.86f + rr.nextFloat() * 0.1f
                val p = path { for (i in 0 until 9) { val a = 6.2832f * i / 9f; val d = 400f / n * 0.53f * gap * (0.86f + rr.nextFloat() * 0.26f); if (i == 0) moveTo(px + cos(a) * d, py + sin(a) * d) else lineTo(px + cos(a) * d, py + sin(a) * d) }; close() }
                strokeP(p, 0xFF5A1406.toInt(), 6f, 0.9f)
                body(p, mix(0xFF3A2A2C.toInt(), 0xFF4E383A.toInt(), rr.nextFloat()), null, lit = 0.1f, shade = 0.5f, rimW = 3f, rimA = 0.4f, ao = 0f)
            }
            texture(path { addRect(0f, 0f, 400f, 400f, Path.Direction.CW) }, Tex.ROCK, 0.7f, 200f)
        }
        settle(top, 0.45f, 0.75f, 0xFF120404.toInt()); soft(200f, H * 0.8f, 190f, H * 0.2f, 0xFF120404.toInt(), 0.6f)
        // Two rivers of lava along the sides.
        for ((i, p) in listOf(road(top, 44f, -34f, wobble = 18f), road(top, 38f, 436f, wobble = -16f)).withIndex()) {
            strokeP(p, 0xFF1A0806.toInt(), 13f, 0.85f); strokeP(p, 0xFFA0280A.toInt(), 7f, 0.9f); raw(p, 0xFFC83E0A.toInt()); strokeP(p, HOT, 1.6f, 0.9f)
            flow(p, -30f, top, 430f, H, Tex.fog, HOT, 0.55f, 150f, 3f, 26f, 0.6f); flow(p, -30f, top, 430f, H, Tex.wisps, 0xFF2A0A06.toInt(), 0.75f, 120f, -2f, 18f, 0.55f, lit = false)
            pulse(if (i == 0) 50f else 356f, H * 0.6f, 130f, LAVA, 0.4f, 0.3f, 1.1f, ry = 220f)
        }
        slab(200f, gy, 88f, 20f, 44f, 0xFF463236.toInt(), top = 0xFF5C4448.toInt(), crackCol = LAVA)
        pulse(200f, gy + 34f, 130f, LAVA, 0.4f, 0.4f, 1.5f, ry = 40f)
        for (s in listOf(-1f, 1f)) { brazier(200f + s * 108f, gy + 64f, 32f, 0xFF5A4448.toInt()); flame(200f + s * 108f, gy + 30f, 19f, LAVA, HOT) }
        heat(60f, H * 0.6f, 80f); heat(344f, H * 0.6f, 80f); heat(200f, hz, 70f)
        emit(Dot.EMBER, 0f, 90f, hz + 30f, H, 0f, -60f, 7f, 2f, 0xFFFF9A30.toInt(), 3f); emit(Dot.EMBER, 310f, 400f, hz + 30f, H, 0f, -60f, 7f, 2f, 0xFFFF9A30.toInt(), 3f)
    }

    override fun Ink.near(v: Look) {
        sunX = 200f; sunY = H * 0.7f; sun = 0xFFFF7A2A.toInt()
        crag(-1f, -20f, H * 0.5f, 50f, 20f, 0xFF33262A.toInt(), rough = 14f, waist = 8f); crag(1f, -20f, H * 0.46f, 42f, 22f, 0xFF33262A.toInt(), rough = 14f)
        hexes(12f, H * 0.66f, H * 0.3f, 30f, 4, 0xFF3A2A2E.toInt()); hexes(392f, H * 0.62f, H * 0.24f, 30f, 4, 0xFF3A2A2E.toInt())
        for (q in arrayOf(floatArrayOf(-20f, H * 0.2f, 96f, 36f), floatArrayOf(420f, H * 0.14f, 330f, 60f))) chain(q[0], q[1], q[2], q[3] - 60f, 60f, 20f, 0xFF6E5248.toInt())
        // The bones of the last dragon.
        ribs(58f, H * 0.72f, 86f, 104f, 5, 0xFFB89A84.toInt())
        val x = 338f; val y = H * 0.7f
        contact(x, y + 6f, 60f)
        body(path { moveTo(x + 60f, y - 4f); cubicTo(x + 66f, y - 46f, x + 30f, y - 58f, x + 4f, y - 44f); lineTo(x - 52f, y - 18f); quadTo(x - 60f, y - 8f, x - 48f, y - 2f); lineTo(x - 10f, y + 4f); close() }, 0xFFC4A890.toInt(), Tex.PLASTER, 0.7f, 90f, rimW = 2f)
        raw(path { moveTo(x + 8f, y - 32f); quadTo(x + 26f, y - 38f, x + 30f, y - 22f); quadTo(x + 18f, y - 16f, x + 8f, y - 32f); close() }, 0xFF1A0A08.toInt()); pulse(x + 20f, y - 27f, 18f, LAVA, 0.9f, 0.4f, 1.2f)
        oval(x - 44f, y - 14f, 4f, 3f, 0xFF1A0A08.toInt())
        for (i in 0 until 7) raw(poly(x - 46f + i * 9f, y - 3f + i * 0.6f, x - 42f + i * 9f, y + 11f, x - 38f + i * 9f, y - 2f + i * 0.6f), 0xFFE8D4BC.toInt())
        for (k in 0..1) body(path { moveTo(x + 34f + k * 16f, y - 50f + k * 8f); quadTo(x + 60f + k * 14f, y - 84f, x + 40f + k * 20f, y - 112f + k * 16f); quadTo(x + 78f + k * 12f, y - 80f, x + 50f + k * 12f, y - 42f + k * 8f); close() }, 0xFF8A6A58.toInt(), Tex.BARK, 0.5f, 40f, ao = 0f)
        piece(52f, H * 0.1f, 40f, 60f, Move.LOOSE, 1f, phase = 2) { teeth(2f, 38f, 0f, 56f, 2, 0xFF33262A.toInt()) }
        piece(350f, H * 0.07f, 44f, 80f, Move.LOOSE, -1f, phase = 3) { teeth(2f, 42f, 0f, 76f, 2, 0xFF33262A.toInt()) }
        emit(Dot.ASH, 0f, 400f, -20f, 0f, 14f, 34f, 5f, 2.2f, 0xFF8A7470.toInt(), 14f)
    }

    override fun Ink.front(v: Look) {
        sunX = 200f; sunY = H * 0.7f; sun = LAVA
        rock(10f, H + 14f, 150f, 110f, 0xFF241A1E.toInt()); rock(396f, H + 14f, 140f, 84f, 0xFF241A1E.toInt())
        teeth(-30f, 70f, -24f, 80f, 3, 0xFF1E1418.toInt()); teeth(340f, 430f, -24f, 70f, 3, 0xFF1E1418.toInt())
        emit(Dot.EMBER, 0f, 400f, H * 0.8f, H, 0f, -110f, 0.9f, 5f, 0xFFFF8A30.toInt(), 5f)
    }
}
