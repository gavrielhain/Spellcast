package com.spellcast.duel.fx.scenery

import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * World 11, the Crystal Mine: a geode as big as a cathedral; rails, lamps and tools of the miners who
 * sang to the stone. The Heart of the Mountain's version: the innermost chamber, white light split into colors.
 */
internal object CrystalPlace : Scenery() {
    private const val ROCK = 0xFF2E4A58.toInt()
    private val PRISM = intArrayOf(0xFF5AF0D0.toInt(), 0xFF5AB8FF.toInt(), 0xFFB08AFF.toInt(), 0xFFFF80C8.toInt(), 0xFFFFD070.toInt(), 0xFF90F080.toInt())
    private fun gem(v: Look, i: Int) = if (v.mega) PRISM[i.mod(6)] else PRISM[intArrayOf(0, 0, 1, 0, 1, 3)[i.mod(6)]]
    override fun dusk(v: Look) = if (v.mega) intArrayOf(0xFF2A1A50.toInt(), 0xFF8A6AC0.toInt(), 0xFF141030.toInt()) else intArrayOf(0xFF061A24.toInt(), 0xFF1E7A80.toInt(), 0xFF06141C.toInt())
    override fun Ink.air(v: Look) {
        sunX = 200f; sunY = 120f; sun = if (v.mega) 0xFFF4E8FF.toInt() else 0xFFB0FFF0.toInt(); hazeColor = if (v.mega) 0xFF6A50A8.toInt() else 0xFF1E7080.toInt()
        live?.let { it.anger = if (v.mega) 0xFFFF3A90.toInt() else 0xFF7A30FF.toInt(); it.rubble = 0xFF7ADCD0.toInt(); it.rumbles = v.mega }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF120A2A.toInt(), 0xFF3A2470.toInt(), 0xFF8A5CB8.toInt(), 0xFFE0B0E0.toInt())
            // One white light, broken into every color.
            for (i in 0 until 24) { val a = 6.2832f * i / 24f; val w = 0.1f; raw(poly(200f, 126f, 200f + cos(a - w) * 330f, 126f + sin(a - w) * 330f, 200f + cos(a + w) * 330f, 126f + sin(a + w) * 330f), PRISM[i % 6], 0.2f) }
            glow(200f, 126f, 170f, -1, 0.7f); for (i in 0 until 12) ray(200f, 126f, 330f, 26f, i * 30f, PRISM[i % 6], 0.2f, 4f)
            // The heart.
            val h = path { moveTo(200f, 214f); lineTo(142f, 128f); lineTo(154f, 78f); lineTo(184f, 70f); lineTo(200f, 92f); lineTo(216f, 70f); lineTo(248f, 78f); lineTo(260f, 128f); close() }
            body(h, 0xFFFF9AD8.toInt(), Tex.CRYSTAL, 0.7f, 70f, 0.6f, 0.4f, 1f, 3f, 0f)
            for ((i, p) in listOf(poly(200f, 214f, 142f, 128f, 172f, 118f), poly(200f, 214f, 172f, 118f, 228f, 118f), poly(200f, 214f, 228f, 118f, 260f, 128f), poly(142f, 128f, 154f, 78f, 172f, 118f), poly(154f, 78f, 184f, 70f, 172f, 118f), poly(184f, 70f, 200f, 92f, 172f, 118f), poly(172f, 118f, 200f, 92f, 228f, 118f), poly(216f, 70f, 248f, 78f, 228f, 118f), poly(248f, 78f, 260f, 128f, 228f, 118f)).withIndex()) { raw(p, PRISM[i % 6], 0.4f); strokeP(p, -1, 1.2f, 0.8f) }
            pulse(200f, 136f, 130f, 0xFFFFC0F0.toInt(), 0.7f, 0.6f, 3.4f)
        } else {
            sky(-20f, hz + 40f, 0xFF04121A.toInt(), 0xFF0A3440.toInt(), 0xFF1E7A80.toInt(), 0xFF5AC8B8.toInt())
            glow(200f, 170f, 200f, 0xFF60F0D8.toInt(), 0.55f)
            haze = 0.5f
            for (i in 0 until 17) { val x = -20f + i * 27f; crystal(x, hz + 20f, r(70f, 190f) * (if (x in 140f..260f) 0.5f else 1f), r(-0.3f, 0.3f), r(18f, 34f), gem(v, i)) }
        }
        haze = 0.3f
        teeth(-30f, 430f, -10f, 120f, 13, ROCK, Tex.ROCK)
        for (i in 0 until 12) { val x = if (i % 2 == 0) r(-10f, 120f) else r(280f, 410f); crystal(x, -14f, r(60f, 130f), 3.1416f + r(-0.3f, 0.3f), r(12f, 24f), gem(v, i)) }
        fog(200f, 60f, if (v.mega) 0xFFE8C0FF.toInt() else 0xFF80F0E0.toInt(), 0.4f, 7f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.26f
        // The old workings: scaffolds, a bridge and its lamps.
        if (!v.mega) {
            for (s in listOf(-1f, 1f)) { val x = 200f + s * 142f; for (k in listOf(-24f, 24f)) rod(x + k, hz + 30f, x + k, 150f, 5f, 0xFF6A4E36.toInt()); for (j in 0 until 3) { val y = 166f + j * 48f; rod(x - 30f, y, x + 30f, y, 5f, 0xFF7E5E40.toInt()); rod(x - 24f, y, x + 24f, y + 46f, 2.6f, 0xFF5A422E.toInt()) }; pulse(x, 176f, 40f, 0xFFFFC060.toInt(), 0.5f, 0.3f, 1.6f) }
            stroke(0xFF6A5240.toInt(), 2f) { moveTo(170f - 60f, 166f); quadTo(200f, 206f, 290f, 166f) }; stroke(0xFF6A5240.toInt(), 1.4f) { moveTo(110f, 148f); quadTo(200f, 190f, 290f, 148f) }
            for (i in 0 until 19) { val t = (i + 0.5f) / 19f; val x = 110f + 180f * t; val y = 166f + 40f * 2f * t * (1f - t); rod(x - 4f, y, x + 4f, y, 3f, 0xFF7E5E40.toInt()); if (i % 3 == 0) rod(x, y, x, y - 17f, 0.9f, 0xFF6A5240.toInt()) }
        } else for (i in 0 until 9) { val x = if (i % 2 == 0) r(-10f, 100f) else r(300f, 410f); crystal(x, hz + 24f, r(110f, 220f), (200f - x) * 0.0016f, r(24f, 38f), gem(v, i)) }
        hill(hz - 4f, 14f, ROCK, Tex.ROCK, 0.7f, 1.4f, hz + 50f)
        fog(hz - 8f, 40f, if (v.mega) 0xFFFFC0F0.toInt() else 0xFF60E0D0.toInt(), 0.45f, 9f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.06f
        for (s in listOf(-1f, 1f)) for (i in 0 until 5) { val x = 200f + s * (106f + i * 24f); val col = gem(v, i + (if (s < 0) 0 else 2)); crystal(x, hz + 30f, 84f + i * 26f + r(-10f, 10f), s * (0.34f - i * 0.05f), 20f + i * 3f, col); if (i % 2 == 0) pulse(x + s * 14f, hz - 40f - i * 8f, 60f, col, 0.35f, 0.4f, r(0.6f, 1.4f)) }
        for (i in 0 until 10) { val x = if (i % 2 == 0) r(-10f, 126f) else r(274f, 410f); rock(x, hz + 32f, r(28f, 54f), r(16f, 34f), ROCK) }
        soft(200f, gy - 46f, 84f, 94f, if (v.mega) 0xFF24143C.toInt() else 0xFF062028.toInt(), if (v.mega) 0.35f else 0.62f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 16f
        floor(top, 300f, 161) {
            sheet(0xFF20343E.toInt())
            for (i in 0 until 60) soft(r(0f, 400f), r(0f, 400f), r(24f, 70f), r(16f, 44f), if (i % 2 == 0) 0xFF122028.toInt() else 0xFF3A5A64.toInt(), 0.5f)
            grain(Tex.ROCK, 0.8f, 133.34f)
            // Veins of crystal run through the rock.
            repeat(13) { k -> var x = r(0f, 400f); var y = r(0f, 400f); var a = r(0f, 6.28f); val p = path { moveTo(x, y); repeat(10) { x += cos(a) * 24f; y += sin(a) * 24f; a += r(-0.8f, 0.8f); lineTo(x, y) } }; val col = gem(v, k); strokeP(p, 0xFF081218.toInt(), 8f, 0.7f); strokeP(p, col, 3.6f, 0.55f); strokeP(p, light(col, 0.6f), 1f, 0.7f) }
            for (i in 0 until 40) { val x = r(0f, 400f); val y = r(0f, 400f); val s = r(3f, 8f); val col = gem(v, i); raw(poly(x, y - s, x + s * 0.7f, y, x, y + s, x - s * 0.7f, y), col, 0.7f); raw(poly(x, y - s, x - s * 0.7f, y, x, y), light(col, 0.6f), 0.8f) }
        }
        settle(top, 0.68f, 0.55f, if (v.mega) 0xFF100A20.toInt() else 0xFF041016.toInt()); seam(top, 40f, 0.6f)
        // The ore railway, off to the right.
        val van = top - 34f; val rx = { x: Float, y: Float -> 200f + (x - 200f) * (y - van) / (H - van) }
        var y = top + 6f; while (y < H + 10f) { val k = (y - van) / (H - van); rod(rx(286f, y), y, rx(372f, y), y, 9f * k + 0.8f, 0xFF5E4632.toInt()); y += 30f * k + 1.5f }
        for (x in floatArrayOf(300f, 358f)) { val p = road(top, 3f, x); flat(p, 0xFF7A8890.toInt()); strokeP(road(top, 0.6f, x - 1f), 0xFFE0FFFA.toInt(), 0.8f, 0.7f) }
        slab(200f, gy, 88f, 20f, 46f, 0xFF3E5E6A.toInt(), Tex.ROCK, if (v.mega) 0xFFA890D0.toInt() else 0xFF5A8A90.toInt(), gem(v, 0))
        for (q in arrayOf(floatArrayOf(98f, 58f, 44f), floatArrayOf(302f, 58f, 48f), floatArrayOf(124f, 70f, 24f), floatArrayOf(276f, 70f, 24f))) crystals(q[0], gy + q[1], q[2], gem(v, q[2].toInt()), 5)
        mark(v, 84f, 14f, 24f)
        pulse(200f, gy + 40f, 150f, gem(v, 3), 0.25f, 0.4f, 1f, ry = 50f)
    }

    override fun Ink.near(v: Look) {
        for (s in listOf(-1f, 1f)) { crag(s, -30f, H * 0.78f, 40f, 58f, 0xFF20343E.toInt(), rough = 13f, waist = 14f)
            for (i in 0 until 6) { val col = gem(v, i * 2 + (if (s < 0) 0 else 1)); val b = H * (0.44f + i * 0.055f); crystal(200f + s * (188f - i * 2f), b, r(56f, 92f), -s * (0.22f + i * 0.08f), r(16f, 26f), col); rock(200f + s * 186f, b + 9f, 60f, 24f, 0xFF20343E.toInt()); if (i % 2 == 0) pulse(200f + s * 160f, b - 26f, 54f, col, 0.4f, 0.4f, r(0.7f, 1.6f)) } }
        // A cart full of ore, a pick, a miner's lamp still burning.
        val x = 336f; val y = H * 0.71f; contact(x, y + 4f, 42f); for (i in 0 until 9) crystal(x + r(-26f, 26f), y - 38f, r(14f, 34f), r(-0.6f, 0.6f), r(8f, 13f), gem(v, i)); body(poly(x - 38f, y - 46f, x + 38f, y - 46f, x + 28f, y - 8f, x - 28f, y - 8f), 0xFF6A5A50.toInt(), Tex.METAL, 0.8f, 60f); rod(x - 40f, y - 46f, x + 40f, y - 46f, 5f, 0xFF9A8878.toInt()); for (k in listOf(-1f, 1f)) { ball(x + k * 18f, y - 4f, 9f, 0xFF50545A.toInt()); oval(x + k * 18f, y - 4f, 3f, 3f, 0xFFB0B8C0.toInt()) }; pulse(x, y - 56f, 50f, gem(v, 0), 0.5f)
        rod(62f, H * 0.735f, 86f, H * 0.65f, 4.4f, 0xFF7E5E40.toInt()); stroke(0xFFA0B0B8.toInt(), 5f) { moveTo(66f, H * 0.655f); quadTo(86f, H * 0.638f, 104f, H * 0.668f) }
        lantern(98f, H * 0.715f, 11f, 0xFFFFC060.toInt(), 0xFF8A6A40.toInt(), 0f, 1f)
        if (!v.mega) { rod(20f, 60f, 20f, H * 0.34f, 10f, 0xFF6A4E36.toInt()); rod(14f, 66f, 90f, 52f, 9f, 0xFF7E5E40.toInt()); lantern(78f, 58f, 12f, 0xFFFFC060.toInt(), 0xFF8A6A40.toInt(), 3f, 34f) }
        else for (i in 0 until 8) piece(if (i % 2 == 0) r(24f, 84f) else r(316f, 376f), H * (0.07f + i * 0.055f), 30f, 50f, Move.BOB, r(5f, 10f), r(0.4f, 1f), 0.5f, 0.5f) { crystal(15f, 46f, 42f, r(-0.3f, 0.3f), 13f, PRISM[i % 6]) }
        piece(320f, H * 0.02f, 50f, 70f, Move.LOOSE, 1.4f, phase = 2) { crystal(25f, 4f, 60f, 3.1416f, 24f, gem(v, 1)) }; piece(84f, H * 0.02f, 50f, 70f, Move.LOOSE, -1.4f, phase = 3) { crystal(25f, 4f, 64f, 3.1416f, 24f, gem(v, 2)) }
        emit(Dot.GLOW, 0f, 400f, H * 0.2f, H, 4f, -8f, 8f, 1.8f, gem(v, 0), 6f, if (v.mega) PRISM[3] else PRISM[2]); emit(Dot.DROP, 90f, 310f, 20f, 60f, 0f, 260f, 0.8f, 1.8f, 0xFFC0FFF4.toInt(), 1.6f)
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 4) { val col = dark(gem(v, i), 0.55f); crystal(-6f + i * 20f, H + 24f, 130f - i * 22f, 0.1f + i * 0.14f, 32f, col); crystal(406f - i * 20f, H + 24f, 120f - i * 20f, -0.1f - i * 0.14f, 32f, col) }
        teeth(-30f, 70f, -24f, 80f, 3, 0xFF0C1A20.toInt(), Tex.ROCK); teeth(336f, 430f, -24f, 70f, 3, 0xFF0C1A20.toInt(), Tex.ROCK)
    }
}

/**
 * World 12, the Midnight Circus: under the striped canvas, with an audience of eyes. The Big Top's
 * version is outside, since the tent itself is the enemy: a night fair with a wheel and fireworks.
 */
internal object CircusPlace : Scenery() {
    private const val RED = 0xFFB02A34.toInt()
    private const val CREAM = 0xFFE8D4AC.toInt()
    private const val GOLD = 0xFFF0B848.toInt()
    override fun dusk(v: Look) = if (v.mega) intArrayOf(0xFF0A0A24.toInt(), 0xFF4A2460.toInt(), 0xFF120A18.toInt()) else intArrayOf(0xFF2A0A12.toInt(), 0xFF7A2A2E.toInt(), 0xFF1E100C.toInt())
    override fun Ink.air(v: Look) {
        sunX = 200f; sunY = 20f; sun = 0xFFFFE0A0.toInt(); hazeColor = if (v.mega) 0xFF3A2A6A.toInt() else 0xFF5A1C26.toInt()
        live?.let { it.anger = if (v.mega) 0xFF60E020.toInt() else 0xFF8A10A0.toInt(); it.rubble = GOLD }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF050516.toInt(), 0xFF141040.toInt(), 0xFF4A2070.toInt(), 0xFFC04A70.toInt())
            for (i in 0 until 110) { val s = r(0.3f, 1f); oval(r(-20f, 420f), r(-10f, hz - 40f), s, s, -1, r(0.3f, 1f)) }
            // Fireworks, frozen at their best moment, each breathing in its own time.
            for ((i, q) in arrayOf(floatArrayOf(70f, 60f, 44f), floatArrayOf(330f, 46f, 52f), floatArrayOf(200f, 30f, 36f), floatArrayOf(120f, 130f, 28f)).withIndex()) { val col = intArrayOf(0xFFFF6A80.toInt(), 0xFFFFD060.toInt(), 0xFF70E0FF.toInt(), 0xFFB0FF80.toInt())[i]; for (k in 0 until 22) { val a = 6.2832f * k / 22f; val l = q[2] * r(0.8f, 1.05f); stroke(col, 1f, 0.45f) { moveTo(q[0] + cos(a) * l * 0.3f, q[1] + sin(a) * l * 0.3f); quadTo(q[0] + cos(a) * l * 0.8f, q[1] + sin(a) * l * 0.8f, q[0] + cos(a) * l, q[1] + sin(a) * l + 5f) }; oval(q[0] + cos(a) * l, q[1] + sin(a) * l + 5f, 1.5f, 1.5f, light(col, 0.5f)) }; pulse(q[0], q[1], q[2] * 1.7f, col, 0.6f, 0.95f, 0.9f + i * 0.23f) }
        } else {
            // The canvas, gathered at the mast.
            sky(-20f, hz + 40f, 0xFF3A0C14.toInt(), 0xFF5A1820.toInt(), 0xFF3A1018.toInt(), 0xFF200A10.toInt())
            val n = 22; for (i in 0 until n) { val a = -90f + i * 580f / n; val b = a + 580f / n; val p = path { moveTo(200f, -60f); quadTo(200f + (a - 200f) * 0.5f, 70f, a, 172f); quadTo((a + b) / 2f, 186f, b, 172f); quadTo(200f + (b - 200f) * 0.5f, 70f, 200f, -60f); close() }; body(p, if (i % 2 == 0) RED else CREAM, Tex.CLOTH, 0.6f, 70f, 0.2f, 0.55f, 0.3f, 1.2f, 0.4f) }
            soft(200f, -10f, 330f, 60f, 0xFF14040A.toInt(), 0.6f); for (s in listOf(0f, 400f)) soft(s, 110f, 120f, 130f, 0xFF14040A.toInt(), 0.7f)
            for (i in 0 until 18) { val a = -20f + i * 26f; body(path { moveTo(a, 170f); lineTo(a + 26f, 170f); lineTo(a + 13f, 198f); close() }, if (i % 2 == 0) GOLD else RED, Tex.CLOTH, 0.4f, 30f, rimW = 0.8f) }
        }
    }

    override fun Ink.far(v: Look) {
        haze = 0.34f
        if (v.mega) {
            // The great wheel, and the small tents of the fair.
            for (k in listOf(-1f, 1f)) rod(320f, 160f, 320f + k * 36f, hz + 20f, 5f, 0xFF6A5A80.toInt())
            piece(320f, 160f, 170f, 170f, Move.SPIN, 6f, 1f, 0.5f, 0.5f) { line.shader = null; for (rr in listOf(78f, 70f)) { line.strokeWidth = 2.6f; line.color = air(0xFFA88AC0.toInt()); c.drawCircle(85f, 85f, rr, line) }; for (i in 0 until 12) { val a = 6.2832f * i / 12f; rod(85f, 85f, 85f + cos(a) * 78f, 85f + sin(a) * 78f, 1.6f, 0xFFA88AC0.toInt()); val x = 85f + cos(a) * 77f; val y = 85f + sin(a) * 77f; val col = intArrayOf(0xFFFF7080.toInt(), 0xFFFFD060.toInt(), 0xFF70E0F0.toInt())[i % 3]; glow(x, y, 9f, col, 0.9f); ball(x, y, 4.6f, col) } }
            pulse(320f, 160f, 110f, 0xFFFFA0C0.toInt(), 0.3f, 0.4f, 1.5f)
            for (q in arrayOf(floatArrayOf(40f, 80f, 100f), floatArrayOf(108f, 60f, 76f), floatArrayOf(262f, 56f, 60f), floatArrayOf(380f, 70f, 80f))) tent(q[0], hz + 24f, q[1], q[2])
        } else {
            // Rows of an audience that never leaves.
            for (row in 0 until 4) { val y = 214f + row * 24f; body(path { moveTo(-30f, y + 8f); quadTo(200f, y - 12f, 430f, y + 8f); lineTo(430f, y + 40f); quadTo(200f, y + 20f, -30f, y + 40f); close() }, mix(0xFF3A141C.toInt(), 0xFF6A2A2E.toInt(), row / 3f), Tex.WOOD, 0.5f, 60f, ao = 0.2f)
                for (i in 0 until 21) { val x = -18f + i * 21f + (row % 2) * 9f; val yy = y - 9f + 10f * ((x - 200f) / 230f) * ((x - 200f) / 230f); val s = r(6f, 8f); val col = mix(0xFF120810.toInt(), 0xFF2E1622.toInt(), r(0f, 1f)); oval(x, yy + 9f, s * 1.25f, s, col); oval(x, yy, s * 0.72f, s * 0.8f, col)
                    when (i % 4) { 0 -> { rect(x - s * 0.6f, yy - s * 1.7f, x + s * 0.6f, yy - s * 0.4f, col); rect(x - s, yy - s * 0.6f, x + s, yy - s * 0.36f, col) }; 1 -> raw(poly(x - s * 0.6f, yy - s * 0.4f, x, yy - s * 2f, x + s * 0.6f, yy - s * 0.4f), col); else -> Unit }
                    if (rnd.nextFloat() < 0.6f) for (e in listOf(-1f, 1f)) oval(x + e * s * 0.28f, yy, 0.9f, 1.1f, 0xFFFFD870.toInt()) } }
        }
        fog(hz - 10f, 34f, if (v.mega) 0xFFC060A0.toInt() else 0xFFA05048.toInt(), 0.35f, 7f)
    }

    private fun Ink.tent(x: Float, y: Float, w: Float, h: Float) {
        for (i in 0 until 6) { val a = x - w / 2 + i * w / 6; val b = a + w / 6; body(poly(a, y, a, y - h * 0.4f, b, y - h * 0.4f, b, y), if (i % 2 == 0) RED else CREAM, Tex.CLOTH, 0.4f, 40f, rimW = 0.6f); body(path { moveTo(x + (a - x) * 1.12f, y - h * 0.38f); quadTo(x + (a - x) * 0.4f, y - h * 0.6f, x, y - h); quadTo(x + (b - x) * 0.4f, y - h * 0.6f, x + (b - x) * 1.12f, y - h * 0.38f); close() }, if (i % 2 == 0) CREAM else RED, Tex.CLOTH, 0.4f, 40f, rimW = 0.6f, ao = 0f) }
        raw(path { moveTo(x - w * 0.1f, y); quadTo(x - w * 0.06f, y - h * 0.2f, x, y - h * 0.36f); quadTo(x + w * 0.06f, y - h * 0.2f, x + w * 0.1f, y); close() }, 0xFFFFD080.toInt()); pulse(x, y - h * 0.14f, w * 0.4f, 0xFFFFC060.toInt(), 0.5f)
        rod(x, y - h, x, y - h * 1.2f, 1.4f, GOLD); raw(poly(x, y - h * 1.2f, x + w * 0.2f, y - h * 1.14f, x, y - h * 1.07f), GOLD)
    }

    private fun Ink.bulbs(x0: Float, y0: Float, x1: Float, y1: Float, sag: Float, n: Int) {
        val my = (y0 + y1) / 2f + sag * 2f; stroke(0xFF1A0E14.toInt(), 1.2f) { moveTo(x0, y0); quadTo((x0 + x1) / 2f, my, x1, y1) }
        for (i in 1 until n) { val t = i / n.toFloat(); val u = 1f - t; val x = u * u * x0 + 2f * u * t * (x0 + x1) / 2f + t * t * x1; val y = u * u * y0 + 2f * u * t * my + t * t * y1; val col = intArrayOf(0xFFFFE090.toInt(), 0xFFFF8080.toInt(), 0xFF90E0FF.toInt(), 0xFFB0FF90.toInt())[i % 4]; oval(x, y + 3f, 2.8f, 3.6f, light(col, 0.4f)); pulse(x, y + 3f, 11f, col, 0.7f, 0.5f, 1.5f + (i % 3) * 0.8f, react = 0.4f) }
    }

    override fun Ink.mid(v: Look) {
        haze = 0.06f
        if (v.mega) {
            // The gate of the fair: a laughing mouth.
            for (s in listOf(-1f, 1f)) { val x = 200f + s * 124f; body(poly(x - 24f, hz + 34f, x - 20f, 110f, x + 20f, 110f, x + 24f, hz + 34f), RED, Tex.WOOD, 0.6f, 70f); for (i in 0 until 6) body(poly(x - 21f, 126f + i * 34f, x + 21f, 112f + i * 34f, x + 21f, 126f + i * 34f, x - 21f, 140f + i * 34f), CREAM, null, ao = 0f, rimW = 0.6f); ball(x, 92f, 21f, GOLD); pulse(x, 92f, 40f, GOLD, 0.5f)
                for (e in 0 until 3) balloon(x + s * (36f + e * 14f), 150f + e * 26f, 13f, intArrayOf(0xFFE84858.toInt(), 0xFF50B8E8.toInt(), 0xFFF0C040.toInt())[e]) }
            bulbs(76f, 100f, 324f, 100f, 28f, 17)
        } else {
            for (s in listOf(-1f, 1f)) { val x = 200f + s * 124f; for (i in 0 until 9) { val y = -20f + i * 40f; body(poly(x - 11f, y, x + 11f, y - 12f, x + 11f, y + 9f, x - 11f, y + 21f), if (i % 2 == 0) CREAM else RED, Tex.WOOD, 0.4f, 40f, ao = 0f, rimW = 1f); body(poly(x - 11f, y + 21f, x + 11f, y + 9f, x + 11f, y + 28f, x - 11f, y + 40f), if (i % 2 == 0) RED else CREAM, Tex.WOOD, 0.4f, 40f, ao = 0f, rimW = 1f) }; raw(path { addRect(x + 3f, -20f, x + 11f, hz + 30f, Path.Direction.CW) }, 0xFF14040A.toInt(), 0.35f) }
            // Ringside curtain and the tightrope.
            rod(120f, 126f, 280f, 126f, 1.6f, 0xFFD8C8A0.toInt()); piece(166f, 66f, 40f, 66f, Move.SWAY, 9f, 1.3f) { rod(4f, 0f, 6f, 56f, 1.2f, 0xFFD8C8A0.toInt()); rod(36f, 0f, 34f, 56f, 1.2f, 0xFFD8C8A0.toInt()); rod(3f, 57f, 37f, 57f, 3.4f, GOLD) }
            bulbs(-10f, 160f, 124f, 120f, 20f, 9); bulbs(276f, 120f, 410f, 160f, 20f, 9)
        }
        // The low wall of the ring.
        for (i in 0 until 12) { val a = -20f + i * 37f; val q = { x: Float -> hz + 10f + 10f * ((x - 200f) / 200f) * ((x - 200f) / 200f) }; body(poly(a, q(a), a + 37f, q(a + 37f), a + 37f, q(a + 37f) + 26f, a, q(a) + 26f), if (i % 2 == 0) RED else CREAM, Tex.WOOD, 0.5f, 50f, rimW = 1.4f); if (i % 2 == 0) { val x = a + 18f; val y = q(x) + 11f; flat(path { for (k in 0 until 10) { val an = -1.5708f + 0.62832f * k; val d = if (k % 2 == 0) 8f else 3.4f; if (k == 0) moveTo(x + cos(an) * d, y + sin(an) * d) else lineTo(x + cos(an) * d, y + sin(an) * d) }; close() }, GOLD) } }
        soft(200f, gy - 46f, 84f, 94f, if (v.mega) 0xFF120A24.toInt() else 0xFF240A10.toInt(), 0.62f)
    }

    private fun Ink.balloon(x: Float, y: Float, s: Float, col: Int) = piece(x, y + s * 2f, s * 2.6f, s * 6f, Move.SWAY, 6f, r(0.6f, 1.1f), 0.5f, 1f) { val m = s * 1.3f; stroke(0xFFE8E0D0.toInt(), 0.7f, 0.7f) { moveTo(m, s * 2.6f); quadTo(m + 4f, s * 4f, m, s * 6f) }; body(path { addOval(RectF(m - s, 2f, m + s, s * 2.5f), Path.Direction.CW) }, col, null, lit = 0.5f, ao = 0.2f, rimW = 1f); raw(poly(m - 2.4f, s * 2.74f, m, s * 2.4f, m + 2.4f, s * 2.74f), col); soft(m - s * 0.35f, s * 0.8f, s * 0.3f, s * 0.45f, -1, 0.8f) }

    override fun Ink.ground(v: Look) {
        val top = hz + 30f
        floor(top, 300f, 171) {
            if (v.mega) { sheet(0xFF4A3A3A.toInt()); for (j in 0 until 20) for (i in 0 until 4) { val x = i * 100f + (j % 2) * 50f - 25f; val y = j * 20f; for (o in floatArrayOf(0f, 400f)) body(path { addRect(x + 1f - o, y + 1f, x + 99f - o, y + 19f, Path.Direction.CW) }, mix(0xFF6E5048.toInt(), 0xFF50383A.toInt(), r(0f, 1f)), null, lit = 0.1f, shade = 0.3f, rimW = 1.6f, ao = 0f) }; grain(Tex.WOOD, 0.8f) }
            else { sheet(0xFF7A5230.toInt()); for (i in 0 until 60) soft(r(0f, 400f), r(0f, 400f), r(24f, 70f), r(14f, 34f), if (i % 2 == 0) 0xFF5A381E.toInt() else 0xFF9A7040.toInt(), 0.45f); grain(Tex.SAND, 0.6f, 133.34f); for (i in 0 until 300) { val x = r(0f, 400f); val y = r(0f, 400f); val a = r(0f, 3.14f); rod(x, y, x + cos(a) * 7f, y + sin(a) * 7f, 1.2f, if (i % 2 == 0) 0xFFC09A58.toInt() else 0xFF4A3018.toInt()) } }
            for (i in 0 until 90) { val x = r(0f, 400f); val y = r(0f, 400f); c.save(); c.translate(x, y); c.rotate(r(0f, 180f)); rect(-3f, -1.6f, 3f, 1.6f, intArrayOf(0xFFE85060.toInt(), 0xFF60C0E8.toInt(), 0xFFF0C850.toInt(), 0xFF80D870.toInt())[i % 4], 0.8f); c.restore() }
        }
        // The big star of the ring.
        val van = top - 34f; val star = path { for (k in 0 until 10) { val a = -1.5708f + 0.62832f * k; val d = if (k % 2 == 0) 150f else 66f; val k2 = 1f / (1f - sin(a) * d / 330f); val x = 200f + cos(a) * d * k2 * 0.72f; val y = van + (H * 0.66f - van) * k2; if (k == 0) moveTo(x, y) else lineTo(x, y) }; close() }
        raw(star, if (v.mega) 0xFF8A5CC0.toInt() else 0xFFB03038.toInt(), 0.35f); strokeP(star, GOLD, 3f, 0.45f)
        settle(top, 0.68f, 0.55f, if (v.mega) 0xFF0A0614.toInt() else 0xFF140806.toInt()); seam(top, 36f, 0.6f)
        // An elephant's drum for a stage.
        dais(200f, gy, 84f, 19f, 2, 22f, 0xFFA83A40.toInt(), Tex.WOOD, GOLD)
        for (i in 0 until 13) { val a = 3.1416f * (i + 0.5f) / 13f; val x = 200f - cos(a) * 96f; val y = gy + 30f + sin(a) * 22f; oval(x, y, 3f, 3f, 0xFFFFF0C0.toInt()); pulse(x, y, 11f, 0xFFFFD880.toInt(), 0.7f, 0.7f, 2.5f, react = 0.5f) }
        mark(v, 90f, 12f, 20f)
        glow(200f, H * 0.5f, 150f, 0xFFFFE0A0.toInt(), 0.12f, 80f)
    }

    override fun Ink.near(v: Look) {
        // Drapes with tassels.
        if (!v.mega) for (s in listOf(-1f, 1f)) { val e = 200f + s * 230f; for (i in 0 until 4) { val x = 200f + s * (204f - i * 13f); body(path { moveTo(x - 9f, -20f); lineTo(x + 9f, -20f); cubicTo(x + 10f, H * 0.2f, x + s * 4f + 8f, H * 0.3f, x + s * (14f + i * 6f) + 6f, H * 0.42f); cubicTo(x + 12f, H * 0.5f, x + 10f, H * 0.7f, x + 13f, H * 0.78f); lineTo(x - 13f, H * 0.78f); cubicTo(x - 10f, H * 0.6f, x - 6f, H * 0.5f, x + s * (14f + i * 6f) - 6f, H * 0.42f); cubicTo(x + s * 4f - 8f, H * 0.3f, x - 9f, H * 0.2f, x - 9f, -20f); close() }, if (i % 2 == 0) 0xFF8A1E2A.toInt() else 0xFF6A1420.toInt(), Tex.CLOTH, 0.7f, 70f, rimW = 1.6f, ao = 0.2f) }; stroke(GOLD, 6f) { moveTo(e, H * 0.4f); quadTo(200f + s * 190f, H * 0.435f, 200f + s * 164f, H * 0.405f) }; ball(200f + s * 164f, H * 0.41f, 6f, GOLD); for (k in -2..2) rod(200f + s * 164f + k * 1.6f, H * 0.415f, 200f + s * 164f + k * 2.4f, H * 0.455f, 1.6f, GOLD) }
        else for (s in listOf(-1f, 1f)) { val x = 200f + s * 186f; val b = H * 0.66f; val col = if (s < 0) 0xFF3A6A9A.toInt() else 0xFF9A3A5A.toInt()
            // Booths with awnings, prizes on the shelf.
            contact(x, b, 54f); body(path { addRect(x - 44f, b - 200f, x + 44f, b, Path.Direction.CW) }, dark(col, 0.45f), Tex.WOOD, 0.6f, 60f); body(path { addRect(x - 48f, b - 66f, x + 48f, b - 54f, Path.Direction.CW); addRect(x - 44f, b - 54f, x + 44f, b, Path.Direction.CW) }, col, Tex.WOOD, 0.6f, 60f); glow(x, b - 130f, 60f, 0xFFFFC870.toInt(), 0.6f)
            for (i in 0 until 4) { val px = x - 30f + i * 20f; ball(px, b - 74f, 7f, intArrayOf(0xFFE8A050.toInt(), 0xFF80C0E0.toInt(), 0xFFE080A0.toInt(), 0xFFB0D870.toInt())[i]); for (e in listOf(-1f, 1f)) ball(px + e * 5f, b - 82f, 3f, intArrayOf(0xFFE8A050.toInt(), 0xFF80C0E0.toInt(), 0xFFE080A0.toInt(), 0xFFB0D870.toInt())[i]) }
            for (i in 0 until 6) { val a = x - 54f + i * 18f; body(path { moveTo(a + 4f, b - 214f); lineTo(a + 16f, b - 214f); lineTo(a + 18f, b - 176f); quadTo(a + 9f, b - 160f, a, b - 176f); close() }, if (i % 2 == 0) CREAM else col, Tex.CLOTH, 0.5f, 40f, rimW = 1f) }; pulse(x, b - 120f, 70f, 0xFFFFC060.toInt(), 0.4f, 0.3f, 2f) }
        for (i in 0 until 5) ray(60f + i * 70f, -20f, H * 0.72f, 60f, 20f - i * 10f, intArrayOf(0xFFFFE0A0.toInt(), 0xFFFF9AA0.toInt(), 0xFFFFF0D0.toInt(), 0xFFA0D0FF.toInt(), 0xFFFFE0A0.toInt())[i], 0.13f, 9f)
        // The juggler's ball, clubs, a hat; a ring for the lions.
        val x = 72f; val y = H * 0.76f; contact(x, y, 26f); ball(x, y - 24f, 25f, CREAM); c.save(); c.clipPath(path { addCircle(x, y - 24f, 25f, Path.Direction.CW) }); for (i in 0 until 3) stroke(RED, 9f, 0.9f) { moveTo(x - 22f + i * 22f, y - 52f); quadTo(x - 34f + i * 34f, y - 24f, x - 22f + i * 22f, y + 4f) }; soft(x + 12f, y - 8f, 22f, 22f, 0xFF14040A.toInt(), 0.6f); c.restore()
        val hx = 336f; val hy = H * 0.755f; contact(hx, hy, 28f); body(path { addRect(hx - 15f, hy - 36f, hx + 15f, hy - 3f, Path.Direction.CW) }, 0xFF2A2030.toInt(), Tex.CLOTH, 0.5f, 40f); rect(hx - 15.5f, hy - 14f, hx + 15.5f, hy - 7f, RED); body(path { addOval(RectF(hx - 26f, hy - 8f, hx + 26f, hy + 2f), Path.Direction.CW) }, 0xFF2A2030.toInt(), Tex.CLOTH, 0.5f, 40f, ao = 0f); for (k in 0 until 2) { rod(hx - 38f - k * 9f, hy + 4f, hx - 30f - k * 14f, hy - 26f, 6f, if (k == 0) GOLD else RED) }
        for (i in 0 until 3) balloon(if (i == 0) 44f else 352f + i * 8f, H * (0.2f + i * 0.05f), 15f, intArrayOf(0xFFE84858.toInt(), 0xFF50B8E8.toInt(), 0xFFF0C040.toInt())[i])
        emit(Dot.CONFETTI, 0f, 400f, -20f, 0f, 6f, 46f, if (v.mega) 9f else 5f, 3f, 0xFFFF6070.toInt(), 14f, 0xFF60C8FF.toInt()); emit(Dot.GLOW, 0f, 400f, H * 0.2f, H, 4f, -8f, 5f, 1.6f, 0xFFFFE0A0.toInt(), 6f)
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 9) { val x = -10f + i * 52f; val y = 6f + 16f * (1f - abs(x - 200f) / 200f) * -1f; raw(path { moveTo(x - 26f, -26f); lineTo(x + 26f, -26f); lineTo(x + 26f, y); quadTo(x, y + 30f, x - 26f, y); close() }, if (i % 2 == 0) 0xFF3A0C16.toInt() else 0xFF4E3A2C.toInt()) }
        for (i in 0 until 4) { val x = if (i % 2 == 0) 6f + i * 22f else 392f - i * 20f; oval(x, H + 10f, 30f, 34f, 0xFF10060C.toInt()); oval(x, H - 26f, 15f, 17f, 0xFF10060C.toInt()) }
        emit(Dot.CONFETTI, 0f, 400f, -20f, 0f, 14f, 90f, 0.6f, 8f, 0xFFF0C850.toInt(), 11f, 0xFFFF6A90.toInt())
    }
}

/**
 * World 13, the Land of Dreams: beds that sail on clouds, a door without a house, a sleeping moon.
 * The Endless Dream's version: the nightmare under it, black water and a moon that is awake.
 */
internal object DreamsPlace : Scenery() {
    private const val LAV = 0xFF9A84D0.toInt()
    override fun dusk(v: Look) = if (v.mega) intArrayOf(0xFF080618.toInt(), 0xFF2E2A6A.toInt(), 0xFF06050F.toInt()) else intArrayOf(0xFF3A3478.toInt(), 0xFFC090D0.toInt(), 0xFF2A2454.toInt())
    override fun Ink.air(v: Look) {
        sunX = 130f; sunY = 70f; sun = if (v.mega) 0xFFC8D0FF.toInt() else 0xFFFFE8F0.toInt(); hazeColor = if (v.mega) 0xFF2A2A68.toInt() else 0xFF9A80C8.toInt()
        live?.let { it.anger = if (v.mega) 0xFFA01040.toInt() else 0xFF3A1A9A.toInt(); it.rubble = 0xFFC8B8F0.toInt() }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF04030E.toInt(), 0xFF100E34.toInt(), 0xFF2E2E78.toInt(), 0xFF6A5AA8.toInt()); veil(Tex.wisps, -40f, -20f, 440f, hz + 20f, 0xFF7080FF.toInt(), 0.25f, 240f)
            // The moon opened its eye.
            glow(200f, 112f, 200f, 0xFFB0B8FF.toInt(), 0.6f); ball(200f, 112f, 88f, 0xFFB8B8DC.toInt(), Tex.PLASTER)
            for (i in 0 until 12) { val a = r(0f, 6.28f); val d = r(58f, 78f); oval(200f + cos(a) * d, 112f + sin(a) * d, r(4f, 9f), r(3f, 7f), 0xFF7A78A8.toInt(), 0.5f) }
            val e = path { moveTo(130f, 112f); quadTo(200f, 52f, 270f, 112f); quadTo(200f, 172f, 130f, 112f); close() }; raw(e, 0xFFF4F0FF.toInt()); c.save(); c.clipPath(e); for (i in 0 until 16) stroke(0xFFC04060.toInt(), 1f, 0.6f) { val s = if (i % 2 == 0) -1f else 1f; val y = r(80f, 144f); moveTo(200f + s * 76f, y); quadTo(200f + s * 54f, y + r(-9f, 9f), 200f + s * 38f, 112f + (y - 112f) * 0.5f) }; ball(200f, 112f, 31f, 0xFF6A4AD0.toInt()); for (i in 0 until 30) { val a = 6.2832f * i / 30f; rod(200f + cos(a) * 14f, 112f + sin(a) * 14f, 200f + cos(a) * 28f, 112f + sin(a) * 28f, 1.2f, 0xFFB8A0FF.toInt()) }; oval(200f, 112f, 13f, 15f, 0xFF04030E.toInt()); oval(191f, 101f, 5f, 5f, -1); soft(200f, 66f, 90f, 24f, 0xFF04030E.toInt(), 0.7f); c.restore(); strokeP(e, 0xFF3A3870.toInt(), 5f)
            pulse(200f, 112f, 150f, 0xFFA0A0FF.toInt(), 0.35f, 0.5f, 0.9f)
        } else {
            sky(-20f, hz + 40f, 0xFF2A2A70.toInt(), 0xFF5A4AA0.toInt(), 0xFFB07AC8.toInt(), 0xFFF8B8C8.toInt(), 0xFFFFE0C8.toInt())
            for (i in 0 until 60) { val s = r(0.4f, 1.1f); oval(r(-20f, 420f), r(-10f, 120f), s, s, -1, r(0.4f, 1f)) }
            glow(130f, 86f, 150f, 0xFFFFF0D0.toInt(), 0.6f)
            // The moon sleeps, in a night cap.
            val m = path { moveTo(150f, 34f); cubicTo(84f, 40f, 78f, 134f, 146f, 142f); cubicTo(120f, 122f, 116f, 108f, 128f, 100f); lineTo(118f, 92f); quadTo(130f, 88f, 128f, 78f); cubicTo(126f, 60f, 136f, 44f, 150f, 34f); close() }
            body(m, 0xFFFFECC0.toInt(), Tex.PLASTER, 0.4f, 60f, 0.4f, 0.3f, 0.8f, 2f, 0.1f); stroke(0xFF9A7A60.toInt(), 1.8f) { moveTo(107f, 80f); quadTo(114f, 86f, 121f, 80f); moveTo(112f, 112f); quadTo(118f, 114f, 122f, 109f) }
            body(path { moveTo(98f, 62f); quadTo(108f, 22f, 152f, 30f); quadTo(174f, 38f, 176f, 66f); quadTo(162f, 46f, 144f, 46f); quadTo(120f, 48f, 98f, 62f); close() }, 0xFF7A6AD8.toInt(), Tex.CLOTH, 0.5f, 40f, ao = 0f); ball(176f, 70f, 7f, -1)
            pulse(124f, 88f, 120f, 0xFFFFF0C8.toInt(), 0.3f, 0.3f, 0.6f)
            for (i in 0 until 9) cloud(r(-20f, 420f), r(140f, 240f), r(130f, 230f), r(26f, 44f), mix(0xFFC890D8.toInt(), 0xFFFFD0D8.toInt(), r(0f, 1f)), 0.75f)
        }
        for (i in 0 until 14) pulse(r(0f, 400f), r(0f, 190f), r(4f, 8f), -1, 0.8f, 0.7f, r(0.8f, 2f), react = 0f)
        // Stars that hang on strings.
        for (i in 0 until 7) { val x = 20f + i * 60f; val l = r(40f, 100f); if (abs(x - 200f) > 60f) piece(x, -14f, 26f, l + 20f, Move.SWAY, 3f, r(0.5f, 0.9f)) { stroke(0xFFE8E0FF.toInt(), 0.7f, 0.6f) { moveTo(13f, 0f); lineTo(13f, l) }; glow(13f, l + 6f, 13f, 0xFFFFE8A0.toInt(), 0.7f); raw(path { for (k in 0 until 10) { val a = -1.5708f + 0.62832f * k; val d = if (k % 2 == 0) 10f else 4.6f; if (k == 0) moveTo(13f + cos(a) * d, l + 6f + sin(a) * d) else lineTo(13f + cos(a) * d, l + 6f + sin(a) * d) }; close() }, if (v.mega) 0xFFA0A8E8.toInt() else 0xFFFFE090.toInt()) } }
    }

    /** A bed on its way somewhere, on a cloud. */
    private fun Ink.bed(x: Float, y: Float, s: Float, quilt: Int, amp: Float = 6f) = piece(x, y, s * 2.6f, s * 1.9f, Move.BOB, amp, r(0.4f, 0.8f), 0.5f, 0.5f) {
        val m = s * 1.3f; val b = s * 1.35f; val wood = 0xFF8A6070.toInt()
        body(path { addRoundRect(RectF(m - s, b - s * 1.1f, m - s * 0.86f, b), 3f, 3f, Path.Direction.CW); addRoundRect(RectF(m + s * 0.86f, b - s * 0.7f, m + s, b), 3f, 3f, Path.Direction.CW) }, wood, Tex.WOOD, 0.6f, 40f); body(path { moveTo(m - s * 0.88f, b - s * 0.5f); quadTo(m - s * 0.4f, b - s * 0.76f, m, b - s * 0.6f); quadTo(m + s * 0.5f, b - s * 0.7f, m + s * 0.88f, b - s * 0.46f); lineTo(m + s * 0.88f, b - s * 0.12f); lineTo(m - s * 0.88f, b - s * 0.12f); close() }, quilt, Tex.CLOTH, 0.5f, 40f); for (i in 0 until 5) oval(m - s * 0.3f + i * s * 0.26f, b - s * 0.36f, s * 0.07f, s * 0.07f, 0xFFFFE8A0.toInt()); body(path { addRoundRect(RectF(m - s * 0.84f, b - s * 0.78f, m - s * 0.42f, b - s * 0.5f), 6f, 6f, Path.Direction.CW) }, 0xFFF4F0FF.toInt(), Tex.CLOTH, 0.4f, 30f, ao = 0f)
        cloud(m, b + s * 0.16f, s * 2.5f, s * 0.6f, if (haze > 0f) mix(0xFFFFFFFF.toInt(), hazeColor, 0.25f) else 0xFFE8DCF8.toInt(), 0.95f)
    }

    override fun Ink.far(v: Look) {
        haze = if (v.mega) 0.45f else 0.35f
        if (v.mega) {
            // Hands in the sea; a staircase that goes nowhere, upside down.
            for (i in 0 until 9) { val x = if (i % 2 == 0) r(0f, 120f) else r(280f, 400f); val h = r(50f, 110f); val lean = r(-10f, 10f); body(path { moveTo(x - 9f, hz + 30f); lineTo(x - 7f + lean, hz + 30f - h); lineTo(x + 7f + lean, hz + 30f - h); lineTo(x + 9f, hz + 30f); close() }, 0xFF1E1C48.toInt(), Tex.PLASTER, 0.4f, 40f); for (k in -2..2) rod(x + lean + k * 3f, hz + 32f - h, x + lean * 1.4f + k * 6f, hz + 12f - h + abs(k) * 5f, 4f, 0xFF1E1C48.toInt()) }
        } else { bed(296f, 168f, 34f, 0xFF7AA8E0.toInt()); bed(46f, 196f, 26f, 0xFFE088B0.toInt()) }
        for (i in 0 until 9) cloud(-20f + i * 54f, hz + 16f, 140f, 50f, if (v.mega) mix(0xFF1E1C4C.toInt(), 0xFF3A3680.toInt(), r(0f, 1f)) else mix(0xFFD0A0E0.toInt(), 0xFFFFD8E8.toInt(), r(0f, 1f)), 0.95f)
        fog(hz - 14f, 40f, if (v.mega) 0xFF6A6AD0.toInt() else 0xFFFFE0F0.toInt(), 0.45f, 8f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.1f
        val frameC = if (v.mega) 0xFF3A3470.toInt() else 0xFFD8B0A0.toInt()
        // A door without a house, slightly open.
        for ((i, x) in (if (v.mega) floatArrayOf(66f, 112f, 292f, 338f) else floatArrayOf(92f)).withIndex()) { val h = if (v.mega) 100f + (i % 2) * 34f else 118f; val w = h * 0.52f; val b = hz + 26f; body(archPath(x, b, w * 1.24f, h * 1.12f, false), frameC, Tex.WOOD, 0.6f, 50f); raw(archPath(x, b, w, h, false), if (v.mega) 0xFFC02850.toInt() else 0xFFFFF4C8.toInt()); glow(x, b - h * 0.4f, w, if (v.mega) 0xFFFF4060.toInt() else 0xFFFFF0C0.toInt(), 0.7f); val dl = path { moveTo(x - w / 2, b); lineTo(x - w / 2, b - h * 0.72f); quadTo(x - w * 0.4f, b - h * 0.98f, x - w * 0.02f, b - h * 0.92f); lineTo(x + w * 0.1f, b + 5f); close() }; body(dl, if (v.mega) 0xFF2A2458.toInt() else 0xFF5A8AD0.toInt(), Tex.WOOD, 0.7f, 50f); ball(x - w * 0.02f, b - h * 0.42f, 3f, 0xFFFFD870.toInt()); pulse(x + w * 0.2f, b - h * 0.4f, w * 1.1f, if (v.mega) 0xFFFF3050.toInt() else 0xFFFFE8A0.toInt(), 0.5f, 0.4f, 0.8f + i * 0.3f) }
        // Stairs that climb into the sky.
        if (!v.mega) for (i in 0 until 9) { val x = 276f + i * 15f; val y = hz + 16f - i * 21f; piece(x, y, 44f, 20f, Move.BOB, 2.4f, 0.8f, 0.5f, 0.5f, ph = i * 0.5f) { body(path { addRoundRect(RectF(4f, 4f, 40f, 12f), 4f, 4f, Path.Direction.CW) }, mix(0xFFFFE0F0.toInt(), LAV, i / 9f), Tex.PLASTER, 0.4f, 40f, rimW = 1.6f) } }
        for (i in 0 until 12) { val x = if (i % 2 == 0) r(-20f, 126f) else r(276f, 420f); cloud(x, hz + 34f, r(70f, 120f), r(24f, 40f), if (v.mega) 0xFF2E2A68.toInt() else mix(0xFFE0B8E8.toInt(), 0xFFFFF0F6.toInt(), r(0f, 1f)), 0.95f) }
        soft(200f, gy - 46f, 84f, 94f, if (v.mega) 0xFF0A0822.toInt() else 0xFF5A4090.toInt(), 0.55f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 18f
        if (v.mega) {
            floor(top, 300f, 181) { sheet(0xFF0A0A26.toInt()); for (i in 0 until 60) soft(r(0f, 400f), r(0f, 400f), r(30f, 90f), r(6f, 16f), if (i % 2 == 0) 0xFF2A2C70.toInt() else 0xFF04040F.toInt(), 0.6f); grain(Tex.SAND, 0.4f, 200f) }
            val all = path { addRect(-30f, top, 430f, H + 20f, Path.Direction.CW) }; flow(all, 0f, 0f, 0f, 0f, Tex.wisps, 0xFF7078E0.toInt(), 0.3f, 220f, 7f, 5f, 0.35f)
            // The moon's path on the water.
            for (i in 0 until 26) { val k = i / 26f; val y = top + 16f + k * k * (H - top); soft(200f + r(-1f, 1f) * (16f + k * 60f), y, r(18f, 40f) * (0.6f + k), 2.4f + k * 5f, 0xFFD0D6FF.toInt(), 0.6f) }
            settle(top, 0.6f, 0.15f, 0xFF03030C.toInt()); glow(200f, H * 0.5f, 110f, 0xFF8088F0.toInt(), 0.22f, 200f)
        } else {
            // A patchwork quilt as big as a meadow.
            floor(top, 300f, 182) {
                sheet(0xFF5A4A90.toInt())
                for (j in 0 until 5) for (i in 0 until 5) { val x = i * 80f; val y = j * 80f; val col = intArrayOf(0xFF6A5CA8.toInt(), 0xFF8A64A4.toInt(), 0xFF5878B0.toInt(), 0xFFA0709A.toInt(), 0xFF6A84A8.toInt())[(i * 2 + j) % 5]; body(path { addRoundRect(RectF(x + 1f, y + 1f, x + 79f, y + 79f), 9f, 9f, Path.Direction.CW) }, col, Tex.CLOTH, 0.7f, 60f, 0.35f, 0.4f, 0.5f, 2.4f, 0f)
                    for (k in 0 until 6) for (e in floatArrayOf(6f, 74f)) { val d = 9f + k * 11f; rod(x + d, y + e, x + d + 6f, y + e, 1.4f, 0xFFD8CCE0.toInt()); rod(x + e, y + d, x + e, y + d + 6f, 1.4f, 0xFFD8CCE0.toInt()) }
                    when ((i + j * 2) % 4) { 0 -> flat(path { for (k in 0 until 10) { val a = -1.5708f + 0.62832f * k; val d = if (k % 2 == 0) 19f else 8f; if (k == 0) moveTo(x + 40f + cos(a) * d, y + 40f + sin(a) * d) else lineTo(x + 40f + cos(a) * d, y + 40f + sin(a) * d) }; close() }, 0xFFF0D8A0.toInt(), 0.7f); 1 -> flat(path { moveTo(x + 48f, y + 22f); cubicTo(x + 18f, y + 24f, x + 18f, y + 58f, x + 48f, y + 60f); cubicTo(x + 34f, y + 50f, x + 34f, y + 32f, x + 48f, y + 22f); close() }, 0xFFE8E0FF.toInt(), 0.7f); 2 -> for (a in 0 until 3) for (b in 0 until 3) oval(x + 20f + a * 20f, y + 20f + b * 20f, 4f, 4f, 0xFFFFE0E8.toInt(), 0.5f); else -> Unit } }
            }
            settle(top, 0.6f, 0.55f, 0xFF1A1440.toInt()); seam(top, 34f, 0.4f, 0xFF3A2A70.toInt())
        }
        // A cloud carries the stage.
        for (i in 0 until 9) cloud(110f + i * 22f, gy + 78f, 90f, 34f, if (v.mega) 0xFF35327A.toInt() else 0xFFD8C4EC.toInt(), 0.95f)
        dais(200f, gy, 84f, 19f, 2, 16f, if (v.mega) 0xFF4A4690.toInt() else 0xFFC0A8E0.toInt(), Tex.PLASTER, 0xFFFFE0A0.toInt())
        for (i in 0 until 7) cloud(120f + i * 27f, gy + 84f, 64f, 22f, if (v.mega) 0xFF4642A0.toInt() else 0xFFF4E8FF.toInt(), 0.85f)
        mark(v, 92f, 12f, 18f)
        fog(H * 0.5f, 44f, if (v.mega) 0xFF6068D0.toInt() else 0xFFE8D0F8.toInt(), 0.25f, 12f)
    }

    override fun Ink.near(v: Look) {
        // Pillows and toys big as houses.
        val soften = if (v.mega) 0xFF343078.toInt() else 0xFFF0E4FF.toInt()
        for (s in listOf(-1f, 1f)) for (i in 0 until 3) { val x = 200f + s * (176f + i * 6f); val y = H * 0.7f - i * 44f; contact(x, y + 6f, 50f); body(path { moveTo(x - 58f, y - 44f); quadTo(x, y - 60f, x + 58f, y - 44f); quadTo(x + 66f, y - 20f, x + 58f, y + 4f); quadTo(x, y + 14f, x - 58f, y + 4f); quadTo(x - 66f, y - 20f, x - 58f, y - 44f); close() }, if (v.mega) dark(intArrayOf(0xFF4A4490.toInt(), 0xFF5A3A78.toInt(), 0xFF3A4A88.toInt())[i], 0.1f) else intArrayOf(0xFFB8A0E0.toInt(), 0xFFE8A8C8.toInt(), 0xFF98B8E8.toInt())[i], Tex.CLOTH, 0.7f, 70f, rimW = 2.6f) }
        // A rocking horse; a clock without time; a teddy with one eye.
        val tx = 346f; val ty = H * 0.56f; val fur = if (v.mega) 0xFF4A3A5A.toInt() else 0xFFB08468.toInt(); ball(tx, ty - 22f, 24f, fur, Tex.CLOTH); ball(tx, ty - 58f, 19f, fur, Tex.CLOTH); for (e in listOf(-1f, 1f)) { ball(tx + e * 15f, ty - 73f, 8f, fur, Tex.CLOTH); ball(tx + e * 24f, ty - 26f, 9f, fur, Tex.CLOTH); ball(tx + e * 15f, ty - 2f, 11f, fur, Tex.CLOTH) }; ball(tx, ty - 53f, 8f, light(fur, 0.3f)); oval(tx, ty - 57f, 3f, 2.2f, 0xFF20121A.toInt()); if (v.mega) { for (e in listOf(-1f, 1f)) { oval(tx + e * 7f, ty - 62f, 3f, 3f, 0xFFFF4060.toInt()); pulse(tx + e * 7f, ty - 62f, 11f, 0xFFFF4060.toInt(), 0.8f, 0.5f, 1f) } } else { oval(tx - 7f, ty - 62f, 2.6f, 2.6f, 0xFF20121A.toInt()); rod(tx + 5f, ty - 64f, tx + 9f, ty - 60f, 1.4f, 0xFF20121A.toInt()); rod(tx + 9f, ty - 64f, tx + 5f, ty - 60f, 1.4f, 0xFF20121A.toInt()) }
        for (i in 0 until 3) { val x = 44f + i * 8f; val y = H * 0.565f - i * 30f; c.save(); c.translate(x, y); c.rotate((i - 1) * 9f); body(path { addRoundRect(RectF(-16f, -30f, 16f, 0f), 4f, 4f, Path.Direction.CW) }, intArrayOf(0xFFE07888.toInt(), 0xFF70A8E0.toInt(), 0xFFE8C070.toInt())[i].let { if (v.mega) dark(it, 0.45f) else it }, Tex.WOOD, 0.5f, 40f, rimW = 1.8f); strokeP(Ink.runePath(0f, -15f, 17f, i * 3 + 1), 0xFFFFF8F0.toInt(), 2.6f, 0.9f); c.restore() }
        if (!v.mega) { bed(20f, H * 0.12f, 38f, 0xFF8A7AE0.toInt(), 9f)
            // Sheep, on their way over the bed.
            for (i in 0 until 3) piece(0f, H * 0.36f + i * 7f, 46f, 36f, Move.CROSS, 420f + i * 60f, 1.2f) { for (k in listOf(14f, 20f, 27f, 32f)) rod(k, 22f, k, 32f, 2.4f, 0xFF3A2E4A.toInt()); cloud(23f, 25f, 34f, 20f, 0xFFFFFBFF.toInt()); oval(38f, 14f, 5f, 4.4f, 0xFF4A3A5A.toInt()); oval(39f, 13f, 1f, 1f, -1) } }
        else for (i in 0 until 7) piece(if (i % 2 == 0) r(30f, 80f) else r(320f, 370f), H * (0.08f + i * 0.06f), 44f, 30f, Move.BOB, 8f, r(0.4f, 0.9f), 0.5f, 0.5f) { val e = path { moveTo(4f, 15f); quadTo(22f, 0f, 40f, 15f); quadTo(22f, 30f, 4f, 15f); close() }; raw(e, 0xFFE0E0FF.toInt()); oval(22f, 15f, 6.6f, 7f, 0xFF5A3AC0.toInt()); oval(22f, 15f, 2.6f, 5f, 0xFF04030E.toInt()); strokeP(e, 0xFF14123A.toInt(), 2f) }
        for (i in 0 until 6) cloud(if (i % 2 == 0) r(-20f, 60f) else r(340f, 420f), H * 0.755f, r(90f, 130f), r(28f, 40f), soften, 0.95f)
        emit(Dot.STAR, 0f, 400f, H * 0.1f, H, 3f, -9f, 6f, 2.2f, if (v.mega) 0xFFA0A8FF.toInt() else 0xFFFFF0B0.toInt(), 6f); emit(Dot.BUBBLE, 0f, 400f, H * 0.6f, H, 6f, -22f, 1.6f, 6f, if (v.mega) 0xFF8088E0.toInt() else 0xFFFFE0FF.toInt(), 10f)
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 6) cloud(if (i % 2 == 0) -10f + i * 12f else 410f - i * 12f, H + 26f, 170f, 74f, if (v.mega) 0xFF16143C.toInt() else 0xFF6A5698.toInt(), 0.95f)
        for (s in listOf(0f, 400f)) cloud(s, 8f, 170f, 60f, if (v.mega) 0xFF100E30.toInt() else 0xFF574A90.toInt(), 0.9f)
        emit(Dot.BUBBLE, 0f, 400f, H * 0.8f, H, 8f, -40f, 0.4f, 16f, 0xFFE8D8FF.toInt(), 12f)
    }
}

/**
 * World 14, the Gate of the First Star: marble and gold on the deepest blue, scales, a loom of light and
 * the closed gate. The First Star's version: the gate stands open and the light comes out.
 */
internal object GatePlace : Scenery() {
    private const val MARBLE = 0xFFB4BCD8.toInt()
    private const val GOLD = 0xFFF0C868.toInt()
    override fun dusk(v: Look) = if (v.mega) intArrayOf(0xFF2A3A78.toInt(), 0xFFF0D898.toInt(), 0xFF1A2048.toInt()) else intArrayOf(0xFF060C28.toInt(), 0xFF2A4488.toInt(), 0xFF080E24.toInt())
    override fun Ink.air(v: Look) {
        sunX = 200f; sunY = 110f; sun = 0xFFFFF0C8.toInt(); hazeColor = if (v.mega) 0xFFB09A80.toInt() else 0xFF2A4080.toInt()
        live?.let { it.anger = if (v.mega) 0xFFFFFFFF.toInt() else 0xFFFFB030.toInt(); it.rubble = 0xFFC8D0E8.toInt() }
    }

    override fun Ink.sky(v: Look) {
        sky(-20f, hz + 40f, 0xFF02061A.toInt(), 0xFF0A1A4A.toInt(), if (v.mega) 0xFF4A5A9A.toInt() else 0xFF1E3A80.toInt(), if (v.mega) 0xFFE8C898.toInt() else 0xFF5A80C0.toInt())
        veil(Tex.wisps, -40f, -20f, 440f, hz, 0xFF80A0FF.toInt(), 0.25f, 260f)
        for (i in 0 until 210) { val s = r(0.3f, 1.2f); oval(r(-26f, 426f), r(-16f, hz), s, s, if (i % 4 == 0) 0xFFFFE8B0.toInt() else -1, r(0.3f, 1f)) }
        for (i in 0 until 14) pulse(r(0f, 400f), r(0f, 200f), r(4f, 8f), 0xFFFFF4D8.toInt(), 0.8f, 0.6f, r(0.7f, 2f), react = 0f)
        // Constellations: the archer and the weaver.
        for (q in listOf(floatArrayOf(30f, 60f, 54f, 40f, 78f, 62f, 66f, 96f, 40f, 104f, 30f, 60f), floatArrayOf(330f, 40f, 352f, 74f, 384f, 66f, 372f, 104f, 344f, 116f, 352f, 74f))) { stroke(0xFFA8C0FF.toInt(), 1f, 0.6f) { moveTo(q[0], q[1]); for (i in 2 until q.size step 2) lineTo(q[i], q[i + 1]) }; for (i in 0 until q.size step 2) { glow(q[i], q[i + 1], 8f, 0xFFFFF0C8.toInt(), 0.9f); oval(q[i], q[i + 1], 1.8f, 1.8f, -1) } }
        if (v.mega) {
            glow(200f, 120f, 260f, 0xFFFFE8B0.toInt(), 0.9f); for (i in 0 until 16) ray(200f, 120f, 420f, 34f, i * 22.5f, 0xFFFFF0C0.toInt(), 0.3f, 5f)
            pulse(200f, 120f, 230f, 0xFFFFF0C8.toInt(), 0.5f, 0.35f, 1f)
            line.shader = null; for ((i, k) in floatArrayOf(98f, 112f, 128f).withIndex()) { line.strokeWidth = 3f - i * 0.7f; line.color = fade(0xFFFFF4D8.toInt(), 0.8f - i * 0.2f); c.drawCircle(200f, 120f, k, line) }
        } else { glow(200f, 80f, 150f, 0xFF90B0FF.toInt(), 0.5f); glow(200f, 44f, 50f, 0xFFFFF0C8.toInt(), 0.5f) }
    }

    /** One wing of the gate, [k] = how wide it is seen (1 = closed). */
    private fun Ink.leaf(s: Float, b: Float, t: Float, w: Float, k: Float) {
        val hinge = 200f + s * w; val inn = hinge - s * w * k; val lift = (1f - k) * 16f
        val p = path { moveTo(hinge, b); lineTo(hinge, t + 46f); quadTo((hinge + inn) / 2f, t + 8f, inn, t - lift + (if (k > 0.9f) 0f else 22f)); lineTo(inn, b + lift); close() }
        body(p, 0xFF5A6CA8.toInt(), Tex.METAL, 0.6f, 90f, rimW = 3f)
        c.save(); c.clipPath(p)
        for (i in 0 until 4) { val y = t + 66f + i * 42f; for (j in 0 until 2) { val x = hinge - s * w * k * (0.27f + j * 0.46f); val rr = w * 0.19f; stroke(GOLD, 2f) { addOval(RectF(x - rr * k, y - rr, x + rr * k, y + rr), Path.Direction.CW) }; strokeP(Ink.runePath(x, y, rr * 1.1f, i * 2 + j), 0xFFFFE8A8.toInt(), 1.8f) } }
        c.restore(); strokeP(p, GOLD, 4f)
    }

    override fun Ink.far(v: Look) {
        haze = if (v.mega) 0.3f else 0.2f
        val b = hz + 30f
        for (i in 0 until 5) cloud(20f + i * 90f, hz + 14f, 170f, 44f, if (v.mega) 0xFFE8D0B0.toInt() else 0xFF3A5090.toInt(), 0.8f)
        // The gate.
        archStones(200f, b, 178f, 292f, 25f, MARBLE, true)
        if (v.mega) { raw(archPath(200f, b, 176f, 288f), 0xFFFFF6DC.toInt()); glow(200f, b - 130f, 120f, -1, 1f, 170f); leaf(-1f, b, b - 288f, 88f, 0.34f); leaf(1f, b, b - 288f, 88f, 0.34f) }
        else { raw(archPath(200f, b, 176f, 288f), 0xFF14204A.toInt()); c.save(); c.clipPath(archPath(200f, b, 176f, 288f)); leaf(-1f, b, b - 288f, 88f, 0.99f); leaf(1f, b, b - 288f, 88f, 0.99f); c.restore(); rod(200f, b, 200f, b - 280f, 3f, 0xFFFFF4D0.toInt()); pulse(200f, b - 130f, 26f, 0xFFFFF0C0.toInt(), 0.8f, 0.4f, 0.8f, ry = 170f); ball(200f, b - 150f, 15f, GOLD); rune(200f, b - 150f, 17f, 0xFFFFFFF0.toInt()) }
        // The first star over it.
        val y = b - 316f; glow(200f, y, 54f, 0xFFFFE8B0.toInt(), 0.7f); raw(path { for (k in 0 until 16) { val a = -1.5708f + 0.3927f * k; val d = if (k % 4 == 0) 34f else if (k % 2 == 0) 17f else 7f; if (k == 0) moveTo(200f + cos(a) * d, y + sin(a) * d) else lineTo(200f + cos(a) * d, y + sin(a) * d) }; close() }, 0xFFFFFCF0.toInt()); pulse(200f, y, 70f, 0xFFFFE0A0.toInt(), 0.4f, 0.4f, 1.2f)
        fog(hz - 6f, 40f, if (v.mega) 0xFFFFF0D0.toInt() else 0xFF80A0E0.toInt(), 0.4f, 7f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.05f
        for (s in listOf(-1f, 1f)) { column(200f + s * 126f, hz + 32f, 74f, 13f, MARBLE, Tex.PLASTER, 5, band = GOLD); column(200f + s * 172f, hz + 36f, 40f, 16f, MARBLE, Tex.PLASTER, 5, band = GOLD)
            body(poly(200f + s * 108f, 74f, 200f + s * 230f, 26f, 200f + s * 230f, 50f, 200f + s * 108f, 88f), light(MARBLE, 0.1f), Tex.PLASTER, 0.5f, 70f, ao = 0.2f); flame(200f + s * 126f, 66f, 14f, 0xFF80B0FF.toInt(), 0xFFFFFFFF.toInt()); statue(200f + s * 150f, hz + 34f, 104f, light(MARBLE, 0.12f), eyes = 0xFFFFE8A0.toInt()) }
        for (s in listOf(-1f, 1f)) for (k in 0..1) waving(200f + s * (126f + k * 48f), 104f - k * 20f, 22f, 92f, 0xFF2A3C88.toInt(), GOLD, { x, y, z -> rune(x, y, z, 0xFFFFF0C0.toInt()) }, torn = false, amp = 2f)
        soft(200f, gy - 46f, 80f, 92f, if (v.mega) 0xFF6A5A58.toInt() else 0xFF081030.toInt(), if (v.mega) 0.3f else 0.6f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 20f
        floor(top, 290f, 191) {
            sheet(0xFF1A2448.toInt())
            for (j in 0 until 4) for (i in 0 until 4) { val x = i * 100f; val y = j * 100f; body(path { addRect(x + 1.4f, y + 1.4f, x + 98.6f, y + 98.6f, Path.Direction.CW) }, if ((i + j) % 2 == 0) 0xFF5A6690.toInt() else 0xFF2A3660.toInt(), Tex.PLASTER, 0.6f, 100f, 0.2f, 0.35f, 0.6f, 2.4f, 0f)
                for (k in 0 until 3) { var a = x + r(6f, 94f); var b = y + 4f; stroke(0xFFC8D4F8.toInt(), 1f, 0.35f) { moveTo(a, b); repeat(6) { a = (a + r(-14f, 14f)).coerceIn(x + 4f, x + 96f); b += 15f; lineTo(a, b) } } }
                if ((i + j) % 2 == 1) { flat(path { for (k in 0 until 16) { val a = -1.5708f + 0.3927f * k; val d = if (k % 4 == 0) 34f else if (k % 2 == 0) 20f else 9f; if (k == 0) moveTo(x + 50f + cos(a) * d, y + 50f + sin(a) * d) else lineTo(x + 50f + cos(a) * d, y + 50f + sin(a) * d) }; close() }, GOLD, 0.6f) } }
            for (k in 0..4) { rect(k * 100f - 1.6f, 0f, k * 100f + 1.6f, 400f, GOLD, 0.7f); rect(0f, k * 100f - 1.6f, 400f, k * 100f + 1.6f, GOLD, 0.7f) }
        }
        // Light of the gate on the marble.
        if (v.mega) { val p = road(top, 120f); raw(p, 0xFFFFF0C8.toInt(), 0.16f); pulse(200f, H * 0.52f, 130f, 0xFFFFF0C8.toInt(), 0.24f, 0.4f, 1f, ry = 160f) } else glow(200f, H * 0.42f, 130f, 0xFF90B0FF.toInt(), 0.2f, 60f)
        settle(top, 0.66f, 0.6f, 0xFF060A20.toInt()); seam(top, 40f, 0.6f, 0xFF060A20.toInt())
        dais(200f, gy, 84f, 19f, 4, 11f, 0xFFA0AACC.toInt(), Tex.PLASTER, GOLD); mark(v)
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 122f; brazier(x, gy + 80f, 34f, GOLD); flame(x, gy + 44f, 19f, 0xFF70A8FF.toInt(), -1) }
    }

    override fun Ink.near(v: Look) {
        for (s in listOf(-1f, 1f)) { column(200f + s * 190f, H * (if (s < 0) 0.68f else 0.62f), -40f, 25f, 0xFF8E98BC.toInt(), Tex.PLASTER, 6, band = GOLD)
            stroke(0xFF4A6A50.toInt(), 3f) { val x = 200f + s * 190f; moveTo(x - 24f, H * 0.6f); for (i in 1..6) quadTo(x + (if (i % 2 == 0) -34f else 34f), H * 0.6f - i * 34f + 17f, x + (if (i % 2 == 0) -22f else 22f), H * 0.6f - i * 34f) } }
        // The great scales: a feather and a star.
        val x = 336f; val b = H * 0.735f; contact(x, b, 40f); body(poly(x - 26f, b, x - 16f, b - 14f, x + 16f, b - 14f, x + 26f, b), GOLD, Tex.METAL, 0.6f, 50f); rod(x, b - 12f, x, b - 150f, 6f, GOLD); ball(x, b - 152f, 7f, GOLD)
        piece(x, b - 146f, 120f, 110f, Move.SWAY, 3f, 0.6f, 0.5f, 0f) { stroke(GOLD, 4.4f) { moveTo(14f, 14f); quadTo(60f, -4f, 106f, 10f) }; for (q in arrayOf(floatArrayOf(14f, 14f), floatArrayOf(106f, 10f))) { for (k in listOf(-1f, 1f)) rod(q[0], q[1], q[0] + k * 13f, q[1] + 58f, 0.9f, 0xFFD8B860.toInt()); body(path { moveTo(q[0] - 15f, q[1] + 58f); quadTo(q[0], q[1] + 76f, q[0] + 15f, q[1] + 58f); close() }, GOLD, Tex.METAL, 0.5f, 30f, ao = 0f) }; glow(14f, 64f, 15f, 0xFFFFF4C8.toInt(), 1f); oval(14f, 66f, 3f, 3f, -1); stroke(-1, 3f) { moveTo(98f, 66f); quadTo(106f, 56f, 114f, 54f) } }
        // The weaver's loom, threads of light on it.
        val lx = 70f; val lb = H * 0.75f; contact(lx, lb, 40f); for (k in listOf(-1f, 1f)) { rod(lx + k * 32f, lb, lx + k * 32f, lb - 104f, 6f, 0xFF9A7A58.toInt()); rod(lx + k * 32f - 12f, lb, lx + k * 32f + 12f, lb, 6f, 0xFF9A7A58.toInt()) }; rod(lx - 36f, lb - 100f, lx + 36f, lb - 100f, 7f, 0xFFB08E68.toInt()); rod(lx - 36f, lb - 22f, lx + 36f, lb - 22f, 7f, 0xFFB08E68.toInt()); for (i in 0 until 13) rod(lx - 26f + i * 4.4f, lb - 97f, lx - 26f + i * 4.4f, lb - 24f, 1f, 0xFFD8E4FF.toInt()); body(path { addRect(lx - 27f, lb - 60f, lx + 28f, lb - 24f, Path.Direction.CW) }, 0xFF24347C.toInt(), Tex.CLOTH, 0.6f, 30f); for (i in 0 until 16) { val s = r(0.7f, 1.8f); oval(lx + r(-24f, 25f), lb - r(27f, 57f), s, s, 0xFFFFF0C0.toInt()) }; pulse(lx, lb - 60f, 44f, 0xFFB8CCFF.toInt(), 0.5f, 0.4f, 1f)
        // Rings of an armillary, slowly turning.
        for (s in listOf(-1f, 1f)) piece(200f + s * 150f, H * 0.16f, 76f, 76f, Move.SPIN, s * 10f, 1f, 0.5f, 0.5f) { line.shader = null; line.strokeWidth = 3.4f; line.color = GOLD; c.drawCircle(38f, 38f, 34f, line); c.drawOval(RectF(4f, 26f, 72f, 50f), line); c.drawOval(RectF(26f, 4f, 50f, 72f), line); glow(38f, 38f, 15f, 0xFFFFF4D0.toInt(), 1f); ball(38f, 38f, 6f, 0xFFFFF0C0.toInt()) }
        if (v.mega) for (i in 0 until 8) glyph(if (i % 2 == 0) r(56f, 96f) else r(304f, 344f), H * (0.26f + i * 0.04f), 15f, 0xFFFFF0B0.toInt(), 7f)
        emit(Dot.STAR, 0f, 400f, H * 0.1f, H, 0f, if (v.mega) -26f else -9f, if (v.mega) 13f else 7f, 2f, 0xFFFFF0C0.toInt(), 6f, 0xFFB8CCFF.toInt())
        for (i in 0 until 3) ray(130f + i * 70f, -20f, H * 0.8f, 60f, 10f - i * 10f, 0xFFD8E4FF.toInt(), 0.12f)
    }

    override fun Ink.front(v: Look) {
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 206f; body(path { addRect(x - 30f, H - 70f, x + 30f, H + 20f, Path.Direction.CW) }, 0xFF2A3258.toInt(), Tex.PLASTER, 0.6f, 60f); body(path { addRect(x - 38f, H - 82f, x + 38f, H - 66f, Path.Direction.CW) }, 0xFF6A5A38.toInt(), Tex.METAL, 0.5f, 50f, ao = 0f) }
        cloud(20f, H + 24f, 220f, 60f, 0xFF1E2A58.toInt(), 0.8f); cloud(390f, H + 24f, 220f, 60f, 0xFF1E2A58.toInt(), 0.8f)
        emit(Dot.STAR, 0f, 400f, H * 0.5f, H, 0f, -20f, 0.4f, 4f, 0xFFFFF4D0.toInt(), 7f)
    }
}
