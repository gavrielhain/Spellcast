package com.spellcast.duel.fx.scenery

import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * World 6, the Forest of Souls: a clearing between trees as old as the world; green moonlight, paper
 * lamps for the dead, a swamp that glows. The corrupted World Tree's version: its hollow trunk, dripping sap.
 */
internal object ForestPlace : Scenery() {
    private const val BARK = 0xFF5A4A3A.toInt()
    private const val LEAF = 0xFF3E7A4A.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF061A12.toInt(), 0xFF2E7A58.toInt(), 0xFF08140E.toInt())
    override fun Ink.air(v: Look) {
        sunX = 160f; sunY = -30f; sun = if (v.mega) 0xFFD8FF70.toInt() else 0xFFC8FFD8.toInt(); hazeColor = if (v.mega) 0xFF6A7A1E.toInt() else 0xFF3A9070.toInt()
        live?.let { it.anger = if (v.mega) 0xFF8A20B0.toInt() else 0xFF7ACB20.toInt(); it.rubble = 0xFF5A4A36.toInt() }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) sky(-20f, hz + 40f, 0xFF0C1204.toInt(), 0xFF2A3A0A.toInt(), 0xFF6A7A18.toInt(), 0xFFB0B038.toInt()) else sky(-20f, hz + 40f, 0xFF04140F.toInt(), 0xFF0E3A2C.toInt(), 0xFF2E8064.toInt(), 0xFF80C89C.toInt())
        glow(160f, 60f, 210f, sun, 0.55f); if (!v.mega) { oval(160f, 62f, 27f, 27f, 0xFFF0FFF0.toInt()); glow(160f, 62f, 60f, -1, 0.5f) }
        haze = 0.66f
        for (i in 0 until 15) { val x = -20f + i * 31f + r(-8f, 8f); val w = r(9f, 20f); body(poly(x - w * 0.6f, hz + 30f, x - w * 0.36f, -20f, x + w * 0.36f, -20f, x + w * 0.6f, hz + 30f), BARK, Tex.BARK, 0.5f, 70f, rimW = 1.4f, ao = 0f) }
        for (i in 0 until 26) leaves(r(-20f, 420f), r(-20f, 44f), r(18f, 36f), LEAF)
        fog(200f, 70f, if (v.mega) 0xFFC8D060.toInt() else 0xFFA8F0C8.toInt(), 0.5f, 5f)
        for (i in 0 until 4) ray(90f + i * 50f, -30f, 400f, 38f, 6f - i * 6f, sun, 0.3f, 1f)
    }

    private fun Ink.trunk(x: Float, base: Float, w: Float, top: Float, col: Int = BARK) {
        contact(x, base, w * 1.2f)
        for (k in -3..3) if (k != 0) { val rx = x + k * w * 0.42f; body(path { moveTo(x + k * w * 0.1f, base - w * 1.2f); quadTo(x + k * w * 0.26f, base - w * 0.2f, rx + k * w * 0.08f, base + w * 0.08f); lineTo(rx - k * w * 0.05f, base + w * 0.1f); quadTo(x + k * w * 0.1f, base - w * 0.05f, x, base - w * 0.5f); close() }, dark(col, 0.1f), Tex.BARK, 0.7f, 70f, rimW = 1.6f) }
        val p = path { moveTo(x - w * 0.58f, base); quadTo(x - w * 0.3f, base - (base - top) * 0.3f, x - w * 0.42f, top); lineTo(x + w * 0.42f, top); quadTo(x + w * 0.3f, base - (base - top) * 0.35f, x + w * 0.58f, base); close() }
        body(p, col, Tex.BARK, 0.85f, 90f, 0.35f, 0.7f, 0.9f, 2.6f, 0.4f)
        val k = if (sunX < x) 1f else -1f; c.save(); c.clipPath(p); raw(poly(x + k * w * 0.1f, base, x + k * w * 0.12f, top, x + k * w, top, x + k * w, base), 0xFF000000.toInt(), 0.36f); c.restore()
    }

    override fun Ink.far(v: Look) {
        haze = 0.42f
        for (i in 0 until 7) { val x = floatArrayOf(-6f, 44f, 92f, 132f, 276f, 322f, 380f)[i]; trunk(x, hz + 24f, r(20f, 30f), -20f) }
        for (i in 0 until 16) leaves(r(-20f, 420f), r(-20f, 30f), r(24f, 40f), LEAF)
        // The gate of the old shrine.
        haze = 0.3f
        if (!v.mega) { for (s in listOf(-1f, 1f)) rod(236f + s * 30f, hz + 26f, 236f + s * 27f, 142f, 8f, 0xFFA04434.toInt()); body(path { moveTo(188f, 132f); quadTo(236f, 144f, 284f, 132f); lineTo(280f, 146f); quadTo(236f, 154f, 192f, 146f); close() }, 0xFFB04A38.toInt(), Tex.WOOD, 0.5f, 50f, ao = 0f); rod(200f, 166f, 272f, 166f, 5f, 0xFFA04434.toInt()) }
        fog(hz - 14f, 50f, if (v.mega) 0xFFB8C850.toInt() else 0xFF90E0B8.toInt(), 0.55f, 8f)
        // Souls between the trees.
        for (i in 0 until 4) piece(70f + i * 86f, 190f + (i % 2) * 24f, 26f, 40f, Move.BOB, 9f, r(0.5f, 0.9f), 0.5f, 0.4f, lit = true) { glow(13f, 14f, 13f, 0xFF9AFFD8.toInt(), 0.9f); raw(path { moveTo(6f, 14f); cubicTo(5f, 2f, 21f, 2f, 20f, 14f); quadTo(21f, 26f, 14f, 39f); quadTo(13f, 28f, 8f, 25f); close() }, 0xFFBFFFE4.toInt(), 0.5f); oval(10.5f, 13f, 1.6f, 2.4f, 0xFF0A3A2A.toInt()); oval(15.5f, 13f, 1.6f, 2.4f, 0xFF0A3A2A.toInt()) }
    }

    override fun Ink.mid(v: Look) {
        haze = 0.1f
        if (v.mega) {
            // The trunk itself, wide as a house, open and glowing with poison.
            val t = path { moveTo(60f, hz + 36f); cubicTo(96f, 230f, 92f, 120f, 66f, -20f); lineTo(334f, -20f); cubicTo(308f, 120f, 304f, 230f, 340f, hz + 36f); close() }
            body(t, 0xFF4A3A2E.toInt(), Tex.BARK, 0.95f, 120f, 0.25f, 0.6f, 0.9f, 3f)
            val h = path { moveTo(132f, hz + 40f); cubicTo(116f, 190f, 130f, 70f, 200f, 44f); cubicTo(270f, 70f, 284f, 190f, 268f, hz + 40f); close() }
            strokeP(h, 0xFF2A1E18.toInt(), 16f); strokeP(h, 0xFF7A6248.toInt(), 5f, 0.8f); raw(h, 0xFF1A2006.toInt()); glow(200f, 190f, 110f, 0xFFB8F020.toInt(), 0.7f, 150f); veil(Tex.wisps, 0f, 0f, 0f, 0f, 0, 0f, 100f)
            flow(h, 0f, 0f, 0f, 0f, Tex.wisps, 0xFFD0FF40.toInt(), 0.5f, 140f, 3f, -16f); pulse(200f, 170f, 130f, 0xFFA8F020.toInt(), 0.5f, 0.4f, 1.4f, ry = 160f)
            for (i in 0 until 12) { val x = if (i % 2 == 0) r(72f, 120f) else r(282f, 330f); var y = r(20f, 150f); val l = r(50f, 130f); strokeP(path { moveTo(x, y); quadTo(x + 4f, y + l * 0.5f, x, y + l) }, 0xFFA8E030.toInt(), r(2.4f, 5f)); ball(x, y + l, r(3f, 5f), 0xFFC8FF50.toInt()); pulse(x, y + l, 14f, 0xFFB8F040.toInt(), 0.6f, 0.4f, r(1f, 2f)) }
            for (s in listOf(-1f, 1f)) for (i in 0 until 4) spike(200f + s * (120f + i * 14f), 40f + i * 50f, 18f, 60f, s * (64f + i * 9f), 0xFF4A3A2E.toInt(), Tex.BARK)
        } else { trunk(52f, hz + 34f, 46f, -20f); trunk(352f, hz + 34f, 52f, -20f)
            // Shelf fungus and faces grown into the bark.
            for (i in 0 until 8) { val x = if (i % 2 == 0) 74f else 326f; mushroom(x + r(-4f, 4f), 110f + i * 22f, r(13f, 20f), if (i % 3 == 0) 0xFF6FE0C0.toInt() else 0xFFE0A050.toInt(), 0.5f) }
            for (x in floatArrayOf(52f, 352f)) { for (e in listOf(-1f, 1f)) raw(path { moveTo(x + e * 4f, 196f); quadTo(x + e * 9f, 188f, x + e * 14f, 194f); quadTo(x + e * 9f, 200f, x + e * 4f, 196f); close() }, 0xFF0A120C.toInt()); raw(path { moveTo(x - 9f, 220f); quadTo(x, 212f, x + 9f, 220f); quadTo(x, 232f, x - 9f, 220f); close() }, 0xFF0A120C.toInt()); for (e in listOf(-1f, 1f)) pulse(x + e * 9f, 194f, 8f, 0xFFA0FFB0.toInt(), 0.7f, 0.7f, 0.7f) } }
        for (i in 0 until 26) { val x = if (i % 2 == 0) r(-20f, 128f) else r(278f, 420f); leaves(x, hz + r(8f, 30f), r(7f, 14f), LEAF) }
        for (i in 0 until 14) frond(if (i % 2 == 0) r(0f, 120f) else r(284f, 400f), hz + 36f, r(30f, 50f), r(-0.9f, 0.9f), 0xFF4E8E4A.toInt())
        soft(200f, gy - 46f, 80f, 92f, if (v.mega) 0xFF10180A.toInt() else 0xFF08281C.toInt(), if (v.mega) 0.4f else 0.65f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 16f
        floor(top, 300f, 111) {
            sheet(0xFF2E3A22.toInt())
            for (i in 0 until 80) soft(r(0f, 400f), r(0f, 400f), r(20f, 60f), r(16f, 40f), intArrayOf(0xFF4A6A32.toInt(), 0xFF1E2816.toInt(), 0xFF5A4630.toInt())[i % 3], 0.55f)
            grain(Tex.ROCK, 0.4f)
            for (i in 0 until 260) { val x = r(0f, 400f); val y = r(0f, 400f); c.save(); c.translate(x, y); c.rotate(r(0f, 360f)); oval(0f, 0f, r(4f, 8f), r(2f, 3.6f), intArrayOf(0xFF7A5A2E.toInt(), 0xFF5A7A3A.toInt(), 0xFF8A7A3A.toInt(), 0xFF40562A.toInt())[i % 4]); stroke(0xFF1E1A10.toInt(), 0.6f, 0.6f) { moveTo(-5f, 0f); lineTo(5f, 0f) }; c.restore() }
            for (i in 0 until 9) { var x = r(0f, 400f); var y = r(0f, 400f); var a = r(0f, 6.28f); val p = path { moveTo(x, y); repeat(8) { x += cos(a) * 22f; y += sin(a) * 22f; a += r(-0.7f, 0.7f); lineTo(x, y) } }; strokeP(p, 0xFF14120C.toInt(), 10f, 0.6f); strokeP(p, 0xFF5A4630.toInt(), 6f); strokeP(p, 0xFF8A7050.toInt(), 1.6f, 0.8f) }
        }
        val slime = if (v.mega) 0xFFB8F030.toInt() else 0xFF50F0B0.toInt()
        for (p in listOf(road(top, 58f, -34f, wobble = 30f), road(top, 50f, 440f, wobble = -26f))) { strokeP(p, 0xFF0A1008.toInt(), 9f, 0.7f); strokeP(p, slime, 3f, 0.4f); raw(p, if (v.mega) 0xFF3A4A08.toInt() else 0xFF0E4A3C.toInt(), 0.94f); flow(p, 0f, 0f, 0f, 0f, Tex.fog, slime, 0.4f, 160f, 5f, 6f, 0.5f); flow(p, 0f, 0f, 0f, 0f, Tex.caustics, slime, 0.16f, 110f, -4f, 3f, 0.45f) }
        settle(top, 0.65f, 0.55f, 0xFF060E08.toInt()); seam(top, 34f, 0.5f)
        // An enormous stump for a stage.
        slab(200f, gy, 88f, 20f, 48f, BARK, Tex.BARK, 0xFFA08058.toInt())
        line.shader = null; for (i in 1..6) { line.strokeWidth = 1.2f; line.color = fade(0xFF4A3420.toInt(), 0.6f); c.drawOval(200f - i * 13f, gy - i * 2.9f, 200f + i * 13f, gy + i * 2.9f, line) }
        for (q in arrayOf(floatArrayOf(106f, 62f, 30f), floatArrayOf(124f, 72f, 20f), floatArrayOf(290f, 64f, 34f), floatArrayOf(272f, 74f, 18f))) mushroom(q[0], gy + q[1], q[2], if (v.mega) 0xFFB050E0.toInt() else 0xFF60E8C0.toInt())
        mark(v, 86f, 18f, 22f)
        for (i in 0 until 5) pulse(if (i % 2 == 0) r(20f, 80f) else r(320f, 390f), H * r(0.5f, 0.85f), 40f, slime, 0.25f, 0.6f, r(0.6f, 1.5f), ry = 14f)
        emit(Dot.BUBBLE, 20f, 90f, H * 0.5f, H * 0.8f, 0f, -14f, 1f, 3f, slime, 1.6f); fog(H * 0.48f, 34f, slime, 0.16f, 14f)
    }

    override fun Ink.near(v: Look) {
        trunk(0f, H * 0.66f, 88f, -30f, 0xFF3E3226.toInt()); trunk(408f, H * 0.6f, 84f, -30f, 0xFF3E3226.toInt())
        for (i in 0 until 20) { val l = i % 2 == 0; leaves(if (l) r(-20f, 100f) else r(300f, 420f), r(-24f, 50f), r(16f, 30f), 0xFF2E5E38.toInt()) }
        // Paper lamps on the branches, for those who are gone.
        stroke(0xFF3E3226.toInt(), 8f) { moveTo(20f, 90f); quadTo(70f, 74f, 112f, 92f) }; stroke(0xFF3E3226.toInt(), 8f) { moveTo(384f, 120f); quadTo(340f, 96f, 300f, 112f) }
        for (q in arrayOf(floatArrayOf(84f, 82f, 36f), floatArrayOf(108f, 90f, 60f), floatArrayOf(322f, 104f, 54f), floatArrayOf(346f, 104f, 26f))) lantern(q[0], q[1], 11f, if (v.mega) 0xFFC080FF.toInt() else 0xFFFFC060.toInt(), 0xFF5A3A2A.toInt(), 3f, q[2])
        // Vines that sway.
        for (i in 0 until 6) piece(if (i % 2 == 0) 20f + i * 14f else 390f - i * 14f, -6f, 16f, 100f + i * 14f, Move.SWAY, 2.4f, r(0.5f, 0.9f)) { val l = 98f + i * 10f; stroke(0xFF4A5A30.toInt(), 1.6f) { moveTo(8f, 0f); quadTo(11f, l * 0.5f, 8f, l) }; for (k in 0 until 9) leaves(8f + (if (k % 2 == 0) -3f else 3f), 6f + k * l / 9f, 4f, 0xFF4A8444.toInt()) }
        // The little shrine and its offerings; a deer skull with moss.
        val x = 344f; val y = H * 0.7f; contact(x, y + 4f, 34f); body(path { addRect(x - 22f, y - 46f, x + 22f, y, Path.Direction.CW) }, 0xFF6A6458.toInt(), Tex.STONE, 0.7f, 50f); body(path { moveTo(x - 36f, y - 42f); quadTo(x - 16f, y - 54f, x, y - 72f); quadTo(x + 16f, y - 54f, x + 36f, y - 42f); close() }, 0xFF5A5448.toInt(), Tex.STONE, 0.7f, 50f); raw(archPath(x, y - 4f, 22f, 32f, false), 0xFF141008.toInt()); flame(x, y - 8f, 10f, if (v.mega) 0xFF9A40E0.toInt() else 0xFF50F0B0.toInt(), 0xFFE0FFF0.toInt()); leaves(x - 20f, y - 48f, 10f, LEAF); leaves(x + 26f, y - 44f, 8f, LEAF)
        skull(60f, H * 0.705f, 17f, eyes = if (v.mega) 0xFFB8F030.toInt() else 0xFF60FFC0.toInt()); for (s in listOf(-1f, 1f)) stroke(0xFFC8BCA0.toInt(), 3f) { moveTo(60f + s * 8f, H * 0.692f); quadTo(60f + s * 28f, H * 0.67f, 60f + s * 26f, H * 0.635f); moveTo(60f + s * 22f, H * 0.67f); lineTo(60f + s * 38f, H * 0.65f) }
        // Moss, ferns and stones where the trunks meet the ground.
        for ((x0, x1, b) in listOf(Triple(-30f, 62f, H * 0.66f), Triple(346f, 430f, H * 0.6f))) { soft((x0 + x1) / 2f, b, 70f, 14f, 0xFF0A120A.toInt(), 0.8f); for (i in 0 until 9) leaves(x0 + (x1 - x0) * i / 8f, b + r(-5f, 5f), r(8f, 14f), if (i % 2 == 0) 0xFF24482C.toInt() else 0xFF346A3C.toInt()); grass(x0, x1, b + 8f, 26f, 26, 0xFF3C7640.toInt()) }
        for (i in 0 until 12) frond(if (i % 2 == 0) r(-10f, 80f) else r(320f, 410f), H * r(0.66f, 0.76f), r(44f, 74f), r(-1f, 1f), 0xFF3C7640.toInt())
        emit(Dot.GLOW, 0f, 400f, H * 0.25f, H, 8f, -8f, 9f, 2.2f, if (v.mega) 0xFFD0FF50.toInt() else 0xFFA8FFB0.toInt(), 6f, if (v.mega) 0xFFC070FF.toInt() else 0xFFFFE080.toInt()); emit(Dot.LEAF, 0f, 400f, -20f, 0f, 14f, 30f, 1.6f, 4f, 0xFF7A9A40.toInt(), 16f, 0xFFB07A30.toInt())
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 10) frond(if (i % 2 == 0) r(-20f, 30f) else r(370f, 420f), H + 24f, r(120f, 170f), (if (i % 2 == 0) 1 else -1) * r(0.1f, 1f), 0xFF183420.toInt())
        for (i in 0 until 10) leaves(if (i % 2 == 0) r(-26f, 54f) else r(346f, 426f), r(-30f, 10f), r(26f, 42f), 0xFF14301C.toInt())
        emit(Dot.GLOW, 0f, 400f, H * 0.6f, H, 4f, -12f, 0.6f, 6f, 0xFFB0FFB0.toInt(), 7f)
    }
}

/**
 * World 7, the Depths of the Sea: a drowned city with a wrecked galleon, shafts of light, fish that live
 * in the windows. The Serpent's version: the trench below, black water and lights that are lures.
 */
internal object DepthsPlace : Scenery() {
    private const val STONE = 0xFF5E8A94.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF0A5A8A.toInt(), 0xFF0C4470.toInt(), 0xFF041828.toInt())
    override fun Ink.air(v: Look) {
        sunX = 210f; sunY = -60f; sun = if (v.mega) 0xFF60FFD0.toInt() else 0xFFB8F0FF.toInt(); hazeColor = if (v.mega) 0xFF083848.toInt() else 0xFF1470A8.toInt()
        live?.let { it.anger = 0xFF063AA0.toInt(); it.rubble = 0xFF6A9098.toInt() }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) { sky(-20f, hz + 60f, 0xFF020A14.toInt(), 0xFF042028.toInt(), 0xFF0A4A50.toInt(), 0xFF0E6058.toInt()); glow(200f, 150f, 200f, 0xFF20C0A0.toInt(), 0.4f)
            haze = 0.5f; ribs(200f, hz + 40f, 330f, 260f, 7, 0xFF7A9A94.toInt())
        } else {
            sky(-20f, hz + 60f, 0xFF4AC0E8.toInt(), 0xFF1E8AC4.toInt(), 0xFF0E5C98.toInt(), 0xFF0C4478.toInt())
            glow(210f, -10f, 260f, 0xFFD0FAFF.toInt(), 0.8f, 130f)
            for (i in 0 until 6) flow(path { addRect(-30f, -20f, 430f, 14f + i * 13f, Path.Direction.CW) }, 0f, 0f, 0f, 0f, Tex.caustics, -1, 0.07f, 130f, 10f, 5f, 0.4f)
            for (i in 0 until 7) ray(110f + i * 32f, -30f, 480f, 34f, 22f - i * 8f, 0xFFC0F4FF.toInt(), 0.34f, 2f)
            // A whale goes by.
            piece(0f, 116f, 150f, 60f, Move.CROSS, 500f, 1.4f) { haze = 0.5f; body(path { moveTo(148f, 30f); cubicTo(130f, 4f, 70f, 4f, 40f, 22f); quadTo(24f, 28f, 12f, 14f); lineTo(4f, 10f); quadTo(8f, 24f, 14f, 30f); quadTo(6f, 36f, 2f, 48f); quadTo(16f, 44f, 26f, 36f); cubicTo(60f, 58f, 130f, 58f, 148f, 30f); close() }, 0xFF2A6088.toInt(), Tex.PLASTER, 0.4f, 60f, rimW = 1.6f); raw(path { moveTo(104f, 44f); quadTo(92f, 56f, 74f, 58f); quadTo(84f, 48f, 88f, 42f); close() }, 0xFF1A4668.toInt()) }
        }
        fog(200f, 70f, hazeColor, 0.5f, 5f)
    }

    private fun Ink.coral(x: Float, y: Float, h: Float, col: Int, kind: Int) {
        contact(x, y, h * 0.3f)
        when (kind % 3) {
            0 -> { fun arm(a: Float, b: Float, an: Float, l: Float, w: Float, d: Int) { val ex = a + sin(an) * l; val ey = b - cos(an) * l; rod(a, b, ex, ey, w, col); ball(ex, ey, w * 0.62f, light(col, 0.3f)); if (d > 0) for (k in 0..1) arm(ex, ey, an + (k - 0.5f) * r(0.6f, 1.3f), l * 0.72f, w * 0.78f, d - 1) }; arm(x, y, 0f, h * 0.34f, h * 0.12f, 3) }
            1 -> for (i in 0 until 7) { val a = (i - 3) * 0.24f; val hh = h * r(0.6f, 1f); c.save(); c.translate(x + i * 2f - 6f, y); c.rotate(a * 57f); body(path { moveTo(-h * 0.05f, 0f); lineTo(-h * 0.08f, -hh); quadTo(0f, -hh * 1.08f, h * 0.08f, -hh); lineTo(h * 0.05f, 0f); close() }, col, Tex.PLASTER, 0.5f, 40f, rimW = 1f); oval(0f, -hh, h * 0.06f, h * 0.03f, dark(col, 0.6f)); c.restore() }
            else -> { body(path { moveTo(x - h * 0.05f, y); cubicTo(x - h * 0.8f, y - h * 0.4f, x - h * 0.5f, y - h * 1.1f, x, y - h); cubicTo(x + h * 0.5f, y - h * 1.1f, x + h * 0.8f, y - h * 0.4f, x + h * 0.05f, y); close() }, col, Tex.LEAF, 0.7f, 40f); for (i in -4..4) stroke(dark(col, 0.5f), h * 0.02f, 0.6f) { moveTo(x, y); quadTo(x + i * h * 0.08f, y - h * 0.5f, x + i * h * 0.13f, y - h * 0.95f) } }
        }
    }

    private fun Ink.kelp(x: Float, y: Float, h: Float, col: Int) = piece(x, y, h * 0.3f, h, Move.SWAY, 3.4f, r(0.5f, 0.9f), 0.5f, 1f) { val m = h * 0.15f; stroke(dark(col, 0.2f), h * 0.018f + 0.6f) { moveTo(m, h); cubicTo(m - h * 0.05f, h * 0.7f, m + h * 0.05f, h * 0.35f, m, 2f) }; for (i in 0 until 13) { val yy = h * (0.95f - i * 0.07f); val s = if (i % 2 == 0) -1f else 1f; body(path { moveTo(m, yy); quadTo(m + s * h * 0.06f, yy - h * 0.06f, m + s * h * 0.13f, yy - h * 0.09f); quadTo(m + s * h * 0.05f, yy + h * 0.02f, m, yy); close() }, col, null, rimW = 0.8f, ao = 0f) } }

    private fun Ink.fish(n: Int, y: Float, col: Int, sp: Float, w: Float = 60f) = piece(0f, y, w, w * 0.6f, Move.CROSS, r(100f, 500f), sp) { for (i in 0 until n) { val x = r(w * 0.12f, w * 0.88f); val b = r(w * 0.08f, w * 0.52f); val s = w * 0.055f; val d = if (sp > 0) 1f else -1f; raw(path { moveTo(x + d * s, b); quadTo(x, b - s * 0.6f, x - d * s * 0.8f, b); lineTo(x - d * s * 1.4f, b - s * 0.5f); lineTo(x - d * s * 1.4f, b + s * 0.5f); lineTo(x - d * s * 0.8f, b); quadTo(x, b + s * 0.6f, x + d * s, b); close() }, if (i % 3 == 0) light(col, 0.4f) else col) } }

    override fun Ink.far(v: Look) {
        haze = if (v.mega) 0.55f else 0.5f
        // Towers of the sunken city.
        for (q in arrayOf(floatArrayOf(40f, 150f, 40f), floatArrayOf(96f, 100f, 30f), floatArrayOf(330f, 130f, 40f), floatArrayOf(378f, 180f, 44f))) { masonry(path { addRect(q[0] - q[2] / 2, hz + 30f - q[1], q[0] + q[2] / 2, hz + 30f, Path.Direction.CW) }, STONE, 10f, 7f); body(path { moveTo(q[0] - q[2] * 0.56f, hz + 32f - q[1]); quadTo(q[0], hz - 10f - q[1], q[0] + q[2] * 0.56f, hz + 32f - q[1]); close() }, 0xFF6A9A88.toInt(), Tex.SCALE, 0.5f, 40f); for (k in 0 until 3) { raw(archPath(q[0], hz + 14f - q[1] + 32f * (k + 1), 9f, 18f), 0xFF062438.toInt(), 0.8f) } }
        haze = 0.34f
        if (!v.mega) {
            // The galleon.
            c.save(); c.translate(262f, hz - 34f); c.rotate(-11f)
            for ((i, m) in floatArrayOf(-44f, 6f, 52f).withIndex()) { val hh = 110f - abs(i - 1) * 22f; rod(m, -20f, m - 4f, -20f - hh, 4f, 0xFF6A5444.toInt()); rod(m - 26f, -hh * 0.7f - 10f, m + 22f, -hh * 0.7f - 10f, 2.6f, 0xFF6A5444.toInt()); body(path { moveTo(m - 24f, -hh * 0.7f - 8f); lineTo(m + 20f, -hh * 0.7f - 8f); lineTo(m + 16f, -hh * 0.7f + 14f); lineTo(m + 4f, -hh * 0.7f + 6f); lineTo(m - 2f, -hh * 0.7f + 28f); lineTo(m - 14f, -hh * 0.7f + 10f); lineTo(m - 20f, -hh * 0.7f + 22f); close() }, 0xFFA8B0A0.toInt(), Tex.CLOTH, 0.5f, 40f, ao = 0f) }
            body(path { moveTo(-92f, -34f); lineTo(-70f, -26f); lineTo(60f, -26f); lineTo(84f, -48f); lineTo(94f, -46f); quadTo(86f, 14f, 50f, 24f); lineTo(-56f, 24f); quadTo(-84f, 0f, -92f, -34f); close() }, 0xFF6E5442.toInt(), Tex.WOOD, 0.9f, 70f, rot = 90f); for (i in 0 until 6) oval(-54f + i * 20f, -8f, 4f, 4f, 0xFF081820.toInt()); raw(path { moveTo(-10f, 24f); lineTo(-4f, 4f); lineTo(8f, 10f); lineTo(16f, -2f); lineTo(24f, 24f); close() }, 0xFF061420.toInt()); c.restore()
            fish(16, 150f, 0xFFFFD070.toInt(), 2.2f); fish(12, 96f, 0xFF90E8FF.toInt(), -1.8f, 50f)
        } else { range(hz - 30f, 130f, 6, 0xFF1E4A54.toInt(), bottom = hz + 40f)
            for (i in 0 until 6) { val x = floatArrayOf(40f, 84f, 128f, 276f, 330f, 374f)[i]; pulse(x, 60f + (i * 53) % 150, 26f, 0xFF60FFD0.toInt(), 0.7f, 0.7f, r(0.6f, 1.5f)) } }
        fog(hz - 10f, 44f, if (v.mega) 0xFF107068.toInt() else 0xFF40A8D8.toInt(), 0.5f, 7f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.18f
        for (s in listOf(-1f, 1f)) { column(200f + s * 108f, hz + 26f, if (s < 0) 100f else 170f, 13f, STONE, broken = s > 0, band = 0xFF4AA890.toInt()); column(200f + s * 160f, hz + 28f, if (s < 0) 150f else 92f, 14f, STONE, broken = s < 0, band = 0xFF4AA890.toInt()) }
        body(poly(296f, 92f, 420f, 84f, 420f, 100f, 298f, 108f), STONE, Tex.STONE, 0.6f, 70f)
        for (i in 0 until 14) { val x = if (i % 2 == 0) r(10f, 132f) else r(272f, 396f); coral(x, hz + 34f, r(24f, 52f), (if (v.mega) intArrayOf(0xFF2AA890.toInt(), 0xFF5A58B0.toInt(), 0xFF20788A.toInt()) else intArrayOf(0xFFE8607A.toInt(), 0xFFF0A050.toInt(), 0xFFB070D8.toInt(), 0xFFE8D070.toInt()))[i % 3], i) }
        for (i in 0 until 5) kelp(floatArrayOf(76f, 30f, 126f, 284f, 344f)[i], hz + 36f, r(70f, 130f), 0xFF3E8A5A.toInt())
        soft(200f, gy - 46f, 84f, 96f, if (v.mega) 0xFF021018.toInt() else 0xFF083860.toInt(), 0.6f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 18f
        floor(top, 290f, 121) {
            sheet(if (v.mega) 0xFF1E3E44.toInt() else 0xFF5C8890.toInt())
            for (i in 0 until 50) soft(r(0f, 400f), r(0f, 400f), r(30f, 80f), r(14f, 34f), if (i % 2 == 0) (if (v.mega) 0xFF0E242C.toInt() else 0xFF3A6474.toInt()) else (if (v.mega) 0xFF35605E.toInt() else 0xFF92B4A8.toInt()), 0.5f)
            grain(Tex.SAND, 0.7f, 133.34f)
            for (i in 0 until 12) { val x = (i % 4) * 100f + r(10f, 60f); val y = (i / 4) * 133f + r(10f, 80f); c.save(); c.translate(x, y); c.rotate(r(-20f, 20f)); body(path { addRoundRect(RectF(0f, 0f, r(40f, 74f), r(34f, 56f)), 5f, 5f, Path.Direction.CW) }, STONE, Tex.STONE, 0.6f, 80f, rimW = 2.4f, ao = 0f); c.restore() }
            for (i in 0 until 18) { val x = r(0f, 400f); val y = r(0f, 400f); val col = intArrayOf(0xFFF0A080.toInt(), 0xFFF4E4D0.toInt(), 0xFFE07090.toInt())[i % 3]; if (i % 3 == 0) flat(path { for (k in 0 until 10) { val a = 0.628f * k; val d = if (k % 2 == 0) 9f else 4f; if (k == 0) moveTo(x + d, y) else lineTo(x + cos(a) * d, y + sin(a) * d) }; close() }, col) else { body(path { moveTo(x, y + 6f); quadTo(x - 9f, y, x - 7f, y - 6f); quadTo(x, y - 11f, x + 7f, y - 6f); quadTo(x + 9f, y, x, y + 6f); close() }, col, null, rimW = 1f, ao = 0f) } }
        }
        settle(top, 0.7f, 0.72f, 0xFF021424.toInt()); seam(top, 44f, 0.6f)
        val all = path { addRect(-30f, top, 430f, H + 20f, Path.Direction.CW) }
        if (!v.mega) { flow(all, 0f, 0f, 0f, 0f, Tex.caustics, 0xFFB8F4FF.toInt(), 0.09f, 150f, 9f, 5f, 0.5f); flow(all, 0f, 0f, 0f, 0f, Tex.caustics, 0xFFB8F4FF.toInt(), 0.05f, 210f, -7f, 4f, 0.5f) } else for (i in 0 until 7) pulse(r(20f, 380f), r(top + 30f, H * 0.9f), r(30f, 60f), 0xFF30E0B0.toInt(), 0.28f, 0.6f, r(0.5f, 1.3f), ry = 14f)
        // A giant shell with a stage of pearl.
        dais(200f, gy, 84f, 19f, 3, 14f, if (v.mega) 0xFF3A6A70.toInt() else 0xFF8AB4B8.toInt(), Tex.STONE, 0xFF60D0B0.toInt())
        for (q in arrayOf(floatArrayOf(98f, 66f, 40f), floatArrayOf(304f, 68f, 44f), floatArrayOf(120f, 80f, 20f))) coral(q[0], gy + q[1], q[2], if (v.mega) 0xFF2AB898.toInt() else intArrayOf(0xFFF07088.toInt(), 0xFFF0B060.toInt(), 0xFFB878E0.toInt())[(q[2].toInt() / 4) % 3], q[2].toInt())
        mark(v)
        // An amphora and a chest that nobody closed.
        val x = 286f; val y = gy + 104f; contact(x, y, 22f); body(path { addRect(x - 18f, y - 16f, x + 18f, y, Path.Direction.CW) }, 0xFF7A5434.toInt(), Tex.WOOD, 0.7f, 40f); for (i in 0 until 12) ball(x + r(-15f, 15f), y - 17f - r(0f, 5f), 2.6f, 0xFFFFD060.toInt()); body(path { moveTo(x - 18f, y - 22f); quadTo(x - 14f, y - 42f, x, y - 42f); quadTo(x + 16f, y - 42f, x + 18f, y - 26f); close() }, 0xFF8A6040.toInt(), Tex.WOOD, 0.6f, 40f, ao = 0f); pulse(x, y - 20f, 26f, 0xFFFFD060.toInt(), 0.5f)
    }

    override fun Ink.near(v: Look) {
        crag(-1f, H * 0.36f, H * 0.76f, 8f, 66f, if (v.mega) 0xFF16343C.toInt() else 0xFF2E5E70.toInt(), rough = 8f); crag(1f, H * 0.3f, H * 0.74f, 6f, 56f, if (v.mega) 0xFF16343C.toInt() else 0xFF2E5E70.toInt(), rough = 8f)
        // The anchor and the statue of the sea king.
        rod(66f, H * 0.735f, 84f, H * 0.52f, 7f, 0xFF5A7078.toInt()); stroke(0xFF5A7078.toInt(), 8f) { moveTo(30f, H * 0.7f); quadTo(56f, H * 0.77f, 104f, H * 0.715f) }; rod(70f, H * 0.545f, 96f, H * 0.555f, 5f, 0xFF5A7078.toInt()); line.shader = null; line.color = 0xFF6A8088.toInt(); line.strokeWidth = 4f; c.drawCircle(85f, H * 0.508f, 8f, line); chain(86f, H * 0.5f, 10f, H * 0.2f, 24f, 11f, 0xFF5A7078.toInt())
        statue(346f, H * 0.725f, 170f, if (v.mega) 0xFF3A6468.toInt() else 0xFF6A98A0.toInt(), eyes = 0xFF60FFD8.toInt())
        for (i in 0 until 8) { val l = i % 2 == 0; coral(if (l) r(4f, 58f) else r(350f, 398f), H * r(0.6f, 0.76f), r(34f, 62f), (if (v.mega) intArrayOf(0xFF2A9A88.toInt(), 0xFF4A50A0.toInt()) else intArrayOf(0xFFE05A78.toInt(), 0xFFE89A48.toInt()))[i / 2 % 2], i) }
        for (i in 0 until 6) kelp(if (i % 2 == 0) r(-4f, 46f) else r(362f, 404f), H * 0.76f, H * r(0.3f, 0.5f), if (v.mega) 0xFF1E5A50.toInt() else 0xFF2E7A50.toInt())
        if (v.mega) for (q in arrayOf(floatArrayOf(52f, 0.2f), floatArrayOf(350f, 0.3f))) piece(q[0], H * q[1], 70f, 60f, Move.BOB, 9f, 0.6f, 0.5f, 0.5f) { val d = if (q[0] < 200f) 1f else -1f; val m = 35f; stroke(0xFF2A4A50.toInt(), 1.6f) { moveTo(m, 28f); quadTo(m + d * 16f, 4f, m + d * 30f, 16f) }; glow(m + d * 30f, 18f, 13f, 0xFF90FFE0.toInt(), 1f); body(path { moveTo(m + d * 26f, 34f); quadTo(m + d * 8f, 20f, m - d * 16f, 32f); lineTo(m - d * 30f, 22f); lineTo(m - d * 28f, 48f); lineTo(m - d * 16f, 42f); quadTo(m + d * 6f, 58f, m + d * 24f, 46f); lineTo(m + d * 14f, 40f); close() }, 0xFF1E3A44.toInt(), Tex.SCALE, 0.6f, 30f, rimW = 1.4f); oval(m + d * 10f, 32f, 3f, 3f, 0xFFD8FFF0.toInt()) }
        else { fish(9, H * 0.4f, 0xFFFF9A60.toInt(), 2.8f, 70f); piece(0f, H * 0.3f, 40f, 46f, Move.CROSS, 700f, -1f) { glow(20f, 14f, 20f, 0xFFFFA0E0.toInt(), 0.6f); body(path { moveTo(4f, 20f); cubicTo(4f, 0f, 36f, 0f, 36f, 20f); quadTo(20f, 26f, 4f, 20f); close() }, 0xFFE8A0D8.toInt(), null, lit = 0.6f, ao = 0f); for (i in 0 until 6) stroke(0xFFF0B8E8.toInt(), 1.2f, 0.7f) { moveTo(8f + i * 5f, 20f); quadTo(4f + i * 6f, 32f, 9f + i * 5f, 45f) } } }
        emit(Dot.BUBBLE, 20f, 110f, H * 0.7f, H, 0f, -52f, 3f, 3f, 0xFFD0F8FF.toInt(), 9f); emit(Dot.BUBBLE, 290f, 390f, H * 0.7f, H, 0f, -52f, 3f, 3f, 0xFFD0F8FF.toInt(), 9f); emit(Dot.GLOW, 0f, 400f, 0f, H, 5f, 4f, 7f, 1.2f, if (v.mega) 0xFF70FFD8.toInt() else 0xFFD0F4FF.toInt(), 7f)
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 5) { coral(if (i % 2 == 0) i * 14f - 8f else 408f - i * 14f, H + 26f, r(80f, 120f), if (v.mega) 0xFF0E3A3C.toInt() else 0xFF6A2A48.toInt(), i) }
        grass(-30f, 70f, H + 24f, 150f, 14, 0xFF0E3A34.toInt()); grass(330f, 430f, H + 24f, 140f, 14, 0xFF0E3A34.toInt())
        emit(Dot.BUBBLE, 0f, 400f, H, H + 10f, 0f, -90f, 0.5f, 12f, 0xFFB0E8F8.toInt(), 12f)
    }
}

/**
 * World 8, the Sky City: ivory towers with brass domes above the evening clouds, airships at the docks,
 * a street of light. The Colossus' version: the reactor deck, in a storm, with the city burning below.
 */
internal object SkyCityPlace : Scenery() {
    private const val IVORY = 0xFFC8BCB8.toInt()
    private const val BRASS = 0xFFD8A24A.toInt()
    private const val BLUE = 0xFF5AD0FF.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF1E2450.toInt(), 0xFFB87A98.toInt(), 0xFF181830.toInt())
    override fun Ink.air(v: Look) {
        sunX = 330f; sunY = 170f; sun = 0xFFFFC890.toInt(); hazeColor = if (v.mega) 0xFF9A4A3A.toInt() else 0xFF9A6A98.toInt()
        live?.let { it.anger = 0xFFFF7A18.toInt(); it.rubble = 0xFFA89A98.toInt(); it.rumbles = v.mega }
    }

    private fun Ink.tower(x: Float, base: Float, w: Float, h: Float, v: Look) {
        val t = base - h
        body(poly(x - w * 0.5f, base, x - w * 0.42f, t, x + w * 0.42f, t, x + w * 0.5f, base), IVORY, Tex.PLASTER, 0.5f, 70f)
        for (k in 0 until (h / 26f).toInt()) { val y = t + 14f + k * 26f; body(path { addRect(x - w * 0.5f, y + 11f, x + w * 0.5f, y + 14.5f, Path.Direction.CW) }, BRASS, Tex.METAL, 0.5f, 40f, rimW = 0.8f, ao = 0f); for (q in -1..1) { val a = x + q * w * 0.24f; val on = rnd.nextFloat() < 0.7f; raw(archPath(a, y + 8f, w * 0.12f, 12f, false), if (on) 0xFFFFE0A0.toInt() else 0xFF2A2848.toInt()); if (on && rnd.nextFloat() < 0.3f) pulse(a, y + 2f, w * 0.3f, 0xFFFFC870.toInt(), 0.4f, 0.4f, r(0.5f, 2f)) } }
        body(path { moveTo(x - w * 0.54f, t); cubicTo(x - w * 0.6f, t - w * 0.7f, x - w * 0.16f, t - w * 0.72f, x, t - w * 1.25f); cubicTo(x + w * 0.16f, t - w * 0.72f, x + w * 0.6f, t - w * 0.7f, x + w * 0.54f, t); close() }, BRASS, Tex.METAL, 0.5f, 50f, rimW = 1.6f, ao = 0.2f); rod(x, t - w * 1.2f, x, t - w * 1.7f, 1.4f, BRASS); pulse(x, t - w * 1.7f, w * 0.4f, if (v.mega) 0xFFFF5030.toInt() else BLUE, 0.8f, 0.6f, r(1f, 2f))
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) { sky(-20f, hz + 40f, 0xFF12101E.toInt(), 0xFF3A2238.toInt(), 0xFF8A3E38.toInt(), 0xFFE87A3A.toInt()); glow(200f, hz, 260f, 0xFFFF7A30.toInt(), 0.7f, 130f); for (i in 0 until 13) cloud(r(-20f, 420f), r(0f, 130f), r(150f, 260f), r(34f, 60f), mix(0xFF1E1826.toInt(), 0xFF7A3E40.toInt(), r(0f, 1f)), 0.9f); storm(20f, 380f, 10f, 220f, 1.8f, 0xFFB0D0FF.toInt()) }
        else { sky(-20f, hz + 40f, 0xFF141A44.toInt(), 0xFF3A3A78.toInt(), 0xFF9A5E92.toInt(), 0xFFF09A7A.toInt(), 0xFFFFD090.toInt()); for (i in 0 until 60) { val s = r(0.3f, 0.9f); oval(r(-20f, 420f), r(0f, 90f), s, s, -1, r(0.3f, 0.9f)) }; glow(330f, 210f, 200f, 0xFFFFC070.toInt(), 0.75f); oval(330f, 212f, 26f, 26f, 0xFFFFF0C0.toInt())
            for (i in 0 until 8) cloud(r(-20f, 420f), 130f + i * 16f, r(120f, 230f), r(16f, 30f), mix(0xFF8A5C94.toInt(), 0xFFFFB898.toInt(), i / 7f), 0.75f) }
        fog(180f, 46f, if (v.mega) 0xFF6A2E2A.toInt() else 0xFFFFC0A8.toInt(), 0.4f, 8f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.42f
        for (q in arrayOf(floatArrayOf(30f, 34f, 170f), floatArrayOf(72f, 26f, 120f), floatArrayOf(108f, 30f, 150f), floatArrayOf(292f, 28f, 130f), floatArrayOf(340f, 36f, 180f), floatArrayOf(384f, 28f, 130f))) tower(q[0], hz + 26f, q[1], q[2], v)
        for (i in 0 until 6) cloud(i * 80f, hz + 16f, 150f, 44f, if (v.mega) 0xFF6A3034.toInt() else 0xFFD898A0.toInt(), 0.95f)
        haze = 0.2f
        for (q in arrayOf(floatArrayOf(96f, 1.6f, 300f), floatArrayOf(58f, -1.1f, 520f))) piece(0f, q[0], 90f, 56f, Move.CROSS, q[2], q[1]) { airship(45f, 20f, 40f, if (v.mega) 0xFF6A3A3A.toInt() else 0xFFB04A48.toInt()) }
        fog(hz - 8f, 40f, if (v.mega) 0xFFE07040.toInt() else 0xFFFFD0B8.toInt(), 0.5f, 10f)
    }

    private fun Ink.airship(x: Float, y: Float, s: Float, col: Int) {
        body(path { moveTo(x - s, y); cubicTo(x - s * 0.7f, y - s * 0.5f, x + s * 0.7f, y - s * 0.5f, x + s, y); cubicTo(x + s * 0.7f, y + s * 0.5f, x - s * 0.7f, y + s * 0.5f, x - s, y); close() }, col, Tex.CLOTH, 0.5f, 40f, rimW = 1.4f, ao = 0.3f); for (i in -2..2) stroke(BRASS, 1f, 0.8f) { moveTo(x + i * s * 0.3f, y - s * 0.38f); quadTo(x + i * s * 0.36f, y, x + i * s * 0.3f, y + s * 0.38f) }
        body(poly(x - s * 0.4f, y + s * 0.55f, x + s * 0.4f, y + s * 0.55f, x + s * 0.3f, y + s * 0.8f, x - s * 0.3f, y + s * 0.8f), 0xFF6A4A34.toInt(), Tex.WOOD, 0.6f, 30f); for (i in -1..1) { stroke(0xFF3A2A28.toInt(), 0.7f) { moveTo(x + i * s * 0.3f, y + s * 0.4f); lineTo(x + i * s * 0.3f, y + s * 0.56f) }; oval(x + i * s * 0.2f, y + s * 0.66f, 1.7f, 1.7f, 0xFFFFE090.toInt()) }
    }

    override fun Ink.mid(v: Look) {
        haze = 0.08f
        if (v.mega) {
            // The reactor the Colossus was built around.
            for (s in listOf(-1f, 1f)) { for (i in 0 until 3) pipe(200f + s * (92f + i * 24f), hz + 36f, 200f + s * (92f + i * 24f), 60f + i * 30f, 15f, if (i % 2 == 0) BRASS else 0xFF7A6A70.toInt(), 4); stroke(BRASS, 15f) { moveTo(200f + s * 92f, 64f); quadTo(200f + s * 90f, 26f, 200f + s * 30f, 24f) }; tower(200f + s * 186f, hz + 34f, 44f, 190f, v) }
            line.shader = null; for (i in 0..3) { line.strokeWidth = 7f - i; line.color = air(if (i % 2 == 0) dark(BRASS, 0.35f) else light(BRASS, 0.2f)); c.drawCircle(200f, 140f, 96f - i * 9f, line) }
            glow(200f, 140f, 110f, 0xFFFF8A30.toInt(), 0.8f); pulse(200f, 140f, 120f, 0xFFFF9A40.toInt(), 0.7f, 0.5f, 3f)
            piece(200f, 140f, 196f, 196f, Move.SPIN, 14f, 1f, 0.5f, 0.5f) { gear(98f, 98f, 94f, 22, 0xFFA8783A.toInt(), 8) }
        } else {
            for (s in listOf(-1f, 1f)) { tower(200f + s * 148f, hz + 34f, 46f, 160f, v)
                piece(200f + s * 104f, 172f, 66f, 66f, Move.SPIN, s * 12f, 1f, 0.5f, 0.5f) { gear(33f, 33f, 31f, 14, BRASS, 6) } }
            // The bridge of light behind the stage.
            body(path { addRect(-30f, hz - 14f, 430f, hz + 2f, Path.Direction.CW) }, BRASS, Tex.METAL, 0.6f, 80f); for (i in 0 until 24) rod(-24f + i * 20f, hz - 34f, -24f + i * 20f, hz - 14f, 2f, BRASS); rod(-30f, hz - 34f, 430f, hz - 34f, 3.4f, light(BRASS, 0.1f)); body(path { addRect(-30f, hz + 2f, 430f, hz + 36f, Path.Direction.CW) }, IVORY, Tex.PLASTER, 0.5f, 90f); for (i in 0 until 16) rune(-10f + i * 28f, hz + 14f, 11f, BLUE, 0.8f, i)
        }
        soft(200f, gy - 46f, 84f, 94f, if (v.mega) 0xFF241014.toInt() else 0xFF2A2450.toInt(), 0.6f)
        fog(hz + 20f, 26f, if (v.mega) 0xFFFF9050.toInt() else 0xFFFFD8C8.toInt(), 0.3f, -9f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 18f; val glowC = if (v.mega) 0xFFFF6A28.toInt() else BLUE
        floor(top, 290f, 131) {
            sheet(0xFF3A3448.toInt())
            for (j in 0 until 4) for (i in 0 until 4) { val x = i * 100f; val y = j * 100f; body(path { addRoundRect(RectF(x + 3f, y + 3f, x + 97f, y + 97f), 12f, 12f, Path.Direction.CW) }, if ((i + j) % 2 == 0) 0xFF6E6474.toInt() else 0xFF585064.toInt(), Tex.METAL, 0.6f, 120f, rimW = 3f, rimA = 0.7f, ao = 0f)
                for (a in listOf(14f, 86f)) for (b in listOf(14f, 86f)) { oval(x + a, y + b, 4f, 4f, 0xFF2A2434.toInt()); oval(x + a - 0.8f, y + b - 0.8f, 2.8f, 2.8f, BRASS) }
                if ((i + j) % 2 == 0) { line.shader = null; line.strokeWidth = 4f; line.color = BRASS; c.drawCircle(x + 50f, y + 50f, 30f, line); rune(x + 50f, y + 50f, 30f, glowC, 0.7f, i + j * 4) } else for (k in 0 until 5) rect(x + 26f, y + 26f + k * 11f, x + 74f, y + 30f + k * 11f, 0xFF241E30.toInt()) }
        }
        settle(top, 0.6f, 0.6f, 0xFF0C0A1C.toInt()); seam(top)
        // Lines of light run to the stage.
        for (x in floatArrayOf(110f, 290f)) { val p = road(top, 3.4f, x); raw(p, glowC, 0.7f); strokeP(p, light(glowC, 0.6f), 0.8f, 0.8f); flow(p, 0f, 0f, 0f, 0f, Tex.streaks, -1, 0.8f, 60f, 0f, -120f, 2f); pulse(200f + (x - 200f) * 0.6f, H * 0.62f, 40f, glowC, 0.3f, 0.4f, 2f, ry = 200f) }
        dais(200f, gy, 84f, 19f, 3, 14f, 0xFF9A8C94.toInt(), Tex.METAL, BRASS); mark(v)
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 118f; val y = gy + 74f; contact(x, y, 20f); column(x, y, y - 64f, 9f, IVORY, Tex.PLASTER, 3, band = BRASS); ball(x, y - 76f, 12f, glowC); pulse(x, y - 76f, 44f, glowC, 0.7f, 0.3f, 1.6f) }
        if (v.mega) { emit(Dot.DUST, 60f, 340f, hz + 30f, H * 0.6f, 0f, -30f, 2f, 14f, 0xFFC0A8A0.toInt(), 3f); heat(200f, hz - 60f, 90f) }
    }

    override fun Ink.near(v: Look) {
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 186f; val b = H * (if (s < 0) 0.68f else 0.62f)
            // A pylon with a crystal heart.
            contact(x, b, 50f); body(poly(x - 34f, b, x - 22f, b - H * 0.3f, x + 22f, b - H * 0.3f, x + 34f, b), 0xFF8E8290.toInt(), Tex.METAL, 0.6f, 90f); for (k in 0..3) body(path { addRect(x - 36f + k * 3f, b - k * 66f - 12f, x + 36f - k * 3f, b - k * 66f, Path.Direction.CW) }, BRASS, Tex.METAL, 0.6f, 60f, ao = 0f)
            raw(archPath(x, b - 40f, 26f, 90f), 0xFF14122A.toInt()); crystal(x, b - 44f, 72f, 0f, 15f, if (v.mega) 0xFFFF7A3A.toInt() else BLUE); pulse(x, b - 78f, 56f, if (v.mega) 0xFFFF7A3A.toInt() else BLUE, 0.6f, 0.35f, 1.5f)
            piece(x, b - H * 0.3f - 34f, 92f, 92f, Move.SPIN, s * 9f, 1f, 0.5f, 0.5f) { gear(46f, 46f, 44f, 16, 0xFFB8863E.toInt(), 6) }
            pipe(200f + s * 216f, -20f, 200f + s * 196f, b - H * 0.3f - 60f, 20f, 0xFF7A6A74.toInt(), 3); pipe(200f + s * 160f, -20f, 200f + s * 160f, 90f, 10f, BRASS, 2) }
        waving(74f, 70f, 40f, 130f, if (v.mega) 0xFF7A2A24.toInt() else 0xFF2E4A8E.toInt(), BRASS, { x, y, s -> gear(x, y, s * 0.9f, 10, BRASS, 5) }, amp = if (v.mega) 6f else 3f); waving(326f, 70f, 40f, 130f, if (v.mega) 0xFF7A2A24.toInt() else 0xFF2E4A8E.toInt(), BRASS, { x, y, s -> gear(x, y, s * 0.9f, 10, BRASS, 5) }, amp = if (v.mega) 6f else 3f)
        // Cargo waiting for an airship: crates, a barrel, the dock's telescope.
        for (q in arrayOf(floatArrayOf(72f, 0.74f, 40f), floatArrayOf(100f, 0.752f, 28f), floatArrayOf(80f, 0.696f, 28f))) { val x = q[0]; val y = H * q[1]; val s = q[2]; contact(x, y, s * 0.7f); body(path { addRect(x - s / 2, y - s, x + s / 2, y, Path.Direction.CW) }, 0xFF8A6240.toInt(), Tex.WOOD, 0.7f, 50f); rod(x - s / 2, y - s, x + s / 2, y, 3f, 0xFF6A4830.toInt()); for (k in listOf(-1f, 1f)) rod(x + k * s / 2, y - s, x + k * s / 2, y, 3.4f, BRASS) }
        rod(338f, H * 0.735f, 346f, H * 0.665f, 4f, BRASS); rod(362f, H * 0.735f, 346f, H * 0.665f, 4f, BRASS); rod(326f, H * 0.67f, 374f, H * 0.638f, 12f, BRASS); rod(366f, H * 0.643f, 382f, H * 0.632f, 16f, light(BRASS, 0.1f))
        if (v.mega) { emit(Dot.RAIN, -20f, 420f, -20f, 0f, 60f, 620f, 26f, 1.6f, 0xFFB0C8E8.toInt(), 2f); emit(Dot.EMBER, 0f, 400f, H * 0.4f, H, 20f, -60f, 6f, 2f, 0xFFFF9A40.toInt(), 3f) } else emit(Dot.GLOW, 0f, 400f, H * 0.3f, H, 10f, -8f, 5f, 2f, 0xFFFFD890.toInt(), 6f, BLUE)
    }

    override fun Ink.front(v: Look) {
        gear(6f, H + 10f, 78f, 16, 0xFF4A3A28.toInt(), 6); gear(400f, H + 24f, 88f, 18, 0xFF3E3228.toInt(), 6)
        pipe(-10f, -20f, -10f, 120f, 40f, 0xFF3A3038.toInt(), 2); pipe(412f, -20f, 412f, 100f, 40f, 0xFF3A3038.toInt(), 2)
        cloud(200f, H + 34f, 460f, 60f, if (v.mega) 0xFF3A2024.toInt() else 0xFF7A5878.toInt(), 0.4f)
    }
}

/**
 * World 9, Beyond the Stars: a road of glass between dead worlds; a ringed giant, monoliths that hold
 * constellations. The Last Twilight's version: the edge of a black hole, eating a pink sun.
 */
internal object StarsPlace : Scenery() {
    private const val ROCK = 0xFF4A4470.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF05030F.toInt(), 0xFF2A1A5A.toInt(), 0xFF05030C.toInt())
    override fun Ink.air(v: Look) {
        sunX = if (v.mega) 200f else 90f; sunY = 110f; sun = if (v.mega) 0xFFFFA8D8.toInt() else 0xFFB8C8FF.toInt(); hazeColor = if (v.mega) 0xFF5A1E5A.toInt() else 0xFF2E2470.toInt()
        live?.let { it.anger = 0xFFFF3AA0.toInt(); it.rubble = 0xFF5A5480.toInt() }
    }

    override fun Ink.sky(v: Look) {
        sky(-20f, hz + 90f, 0xFF020108.toInt(), 0xFF080418.toInt(), 0xFF120A30.toInt(), 0xFF1E1048.toInt()); rect(-60f, hz + 89f, 460f, H + 30f, 0xFF0A0620.toInt())
        val a = if (v.mega) 0xFFFF5AB0.toInt() else 0xFF6A4AFF.toInt(); val b = if (v.mega) 0xFFFFB060.toInt() else 0xFF20B8E0.toInt()
        for (i in 0 until 26) soft(r(-20f, 420f), r(0f, hz + 40f), r(50f, 110f), r(30f, 70f), if (i % 2 == 0) a else b, 0.12f)
        veil(Tex.wisps, -40f, -20f, 440f, H, a, 0.4f, 330f); veil(Tex.wisps, -40f, -20f, 440f, H, b, 0.28f, 240f); veil(Tex.fog, -40f, -20f, 440f, H, 0xFFFF90D0.toInt(), 0.12f, 300f)
        for (i in 0 until 330) { val s = r(0.25f, 1.1f) * (if (i % 30 == 0) 1.8f else 1f); oval(r(-26f, 426f), r(-16f, H), s, s, intArrayOf(-1, 0xFFC0D0FF.toInt(), 0xFFFFE0C0.toInt())[i % 3], r(0.3f, 1f)) }
        for (i in 0 until 18) pulse(r(0f, 400f), r(0f, H * 0.6f), r(3f, 7f), 0xFFE8EEFF.toInt(), 0.8f, 0.6f, r(0.8f, 2.6f), react = 0f)
        if (v.mega) {
            // The disc of fire around nothing.
            glow(200f, 112f, 230f, 0xFFFF6AB0.toInt(), 0.6f)
            c.save(); c.translate(200f, 112f); c.rotate(-14f)
            for (i in 0 until 60) { line.shader = null; line.strokeWidth = r(1f, 4f); line.color = fade(mix(0xFFFFE0B0.toInt(), 0xFFFF4AA0.toInt(), i / 60f), r(0.2f, 0.7f)); val k = 82f + i * 1.6f; c.drawOval(-k, -k * 0.27f, k, k * 0.27f, line) }
            glow(0f, 0f, 120f, 0xFFFFD0A0.toInt(), 0.9f); oval(0f, 0f, 63f, 63f, 0xFFFFE8D0.toInt()); oval(0f, 0f, 60f, 60f, 0xFF020006.toInt())
            for (i in 0 until 30) { line.strokeWidth = r(1f, 3.4f); line.color = fade(mix(0xFFFFF0D0.toInt(), 0xFFFF6AB0.toInt(), i / 30f), 0.7f); val k = 78f + i * 2f; c.drawArc(RectF(-k, -k * 0.26f, k, k * 0.26f), 2f, 176f, false, line) }
            c.restore(); pulse(200f, 112f, 200f, 0xFFFF80C0.toInt(), 0.35f, 0.4f, 1f)
        } else {
            // The ringed giant.
            val x = 292f; val y = 116f; glow(x, y, 130f, 0xFFFFA070.toInt(), 0.4f)
            val ring = { from: Float -> c.save(); c.translate(x, y); c.rotate(-18f); line.shader = null; for (i in 0 until 9) { line.strokeWidth = 3f; line.color = fade(mix(0xFFFFE0B0.toInt(), 0xFFB07AC0.toInt(), i / 9f), if (i == 4) 0.2f else 0.8f); val k = 78f + i * 4f; c.drawArc(RectF(-k, -k * 0.24f, k, k * 0.24f), from, 180f, false, line) }; c.restore() }
            ring(180f); ball(x, y, 56f, 0xFFD88A6A.toInt(), Tex.PLASTER); c.save(); c.clipPath(path { addCircle(x, y, 56f, Path.Direction.CW) }); c.rotate(-18f, x, y); for (i in 0 until 8) soft(x, y - 46f + i * 13f, 90f, 6f, if (i % 2 == 0) 0xFF8A4A5A.toInt() else 0xFFFFD0A0.toInt(), 0.5f); soft(x + 30f, y + 20f, 60f, 70f, 0xFF10061E.toInt(), 0.8f); c.restore(); ring(0f)
            ball(96f, 70f, 13f, 0xFF7AA8D8.toInt(), Tex.PLASTER); ball(66f, 150f, 6f, 0xFFB8A0D8.toInt())
        }
        emit(Dot.STAR, 0f, 400f, 0f, hz, -300f, 130f, 0.35f, 1.8f, 0xFFE0E8FF.toInt(), 0.9f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.3f
        // Pieces of a broken moon.
        for (q in arrayOf(floatArrayOf(60f, 196f, 70f), floatArrayOf(120f, 232f, 34f), floatArrayOf(350f, 216f, 64f), floatArrayOf(296f, 238f, 30f), floatArrayOf(26f, 110f, 30f), floatArrayOf(376f, 40f, 36f))) piece(q[0], q[1], q[2] * 1.4f, q[2] * 1.2f, Move.BOB, r(3f, 7f), r(0.3f, 0.7f), 0.5f, 0.5f) { val s = q[2]; c.save(); c.translate(s * 0.7f, s * 0.6f); body(poly(-s * 0.6f, -s * 0.06f, -s * 0.34f, -s * 0.34f, s * 0.1f, -s * 0.4f, s * 0.5f, -s * 0.2f, s * 0.62f, s * 0.06f, s * 0.2f, s * 0.3f, s * 0.02f, s * 0.5f, -s * 0.24f, s * 0.26f), ROCK, Tex.ROCK, 0.9f, 60f, rimW = 2f); for (i in 0 until 4) oval(r(-0.3f, 0.3f) * s, r(-0.2f, 0.1f) * s, s * 0.07f, s * 0.045f, dark(ROCK, 0.5f), 0.8f); c.restore() }
        fog(hz, 46f, if (v.mega) 0xFFE060A0.toInt() else 0xFF6A60E0.toInt(), 0.4f, 8f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.06f
        // Monoliths, each with its own constellation.
        for ((i, x) in floatArrayOf(42f, 98f, 302f, 358f).withIndex()) {
            val h = floatArrayOf(190f, 140f, 150f, 200f)[i]; val w = 40f - (i % 3) * 4f; val b = hz + 34f; val lean = (x - 200f) * 0.05f
            body(poly(x - w / 2, b, x - w * 0.44f + lean, b - h, x + w * 0.44f + lean, b - h - 8f, x + w / 2, b), 0xFF2A2648.toInt(), Tex.METAL, 0.4f, 90f, 0.4f, 0.7f, 1f, 2.4f)
            var px = 0f; var py = 0f; for (k in 0 until 7) { val a = x + lean * 0.6f + r(-0.34f, 0.34f) * w; val y = b - h * (0.14f + k * 0.12f); if (k > 0) stroke(sun, 0.8f, 0.6f) { moveTo(px, py); lineTo(a, y) }; glow(a, y, 7f, sun, 0.9f); oval(a, y, 1.4f, 1.4f, -1); if (k % 3 == 0) pulse(a, y, 13f, sun, 0.6f, 0.6f, r(0.8f, 2f)); px = a; py = y }
        }
        soft(200f, gy - 46f, 82f, 90f, 0xFF05030E.toInt(), 0.55f)
        for (i in 0 until 12) { val x = if (i % 2 == 0) r(-10f, 130f) else r(270f, 410f); rock(x, hz + 36f, r(18f, 40f), r(10f, 26f), ROCK) }
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 20f; val lineC = if (v.mega) 0xFFFF80C8.toInt() else 0xFF7AA0FF.toInt()
        // Glass over the abyss: stars shine through.
        floor(top, 300f, 141) {
            sheet(0xFF0C0826.toInt()); veil(Tex.wisps, 0f, 0f, 400f, 400f, if (v.mega) 0xFFC03A90.toInt() else 0xFF4A3AC0.toInt(), 0.55f, 200f); veil(Tex.wisps, 0f, 0f, 400f, 400f, if (v.mega) 0xFFFF9A60.toInt() else 0xFF20A0D0.toInt(), 0.25f, 133.34f)
            for (i in 0 until 170) { val s = r(0.7f, 2.4f); oval(r(0f, 400f), r(0f, 400f), s, s, -1, r(0.4f, 1f)) }
            for (j in 0..3) for (i in 0..3) { val x = i * 100f + (if (j % 2 == 0) 0f else 50f); val y = j * 100f; for (ox in floatArrayOf(0f, -400f)) { val p = poly(x + ox + 50f, y + 2f, x + ox + 98f, y + 27f, x + ox + 98f, y + 73f, x + ox + 50f, y + 98f, x + ox + 2f, y + 73f, x + ox + 2f, y + 27f); raw(p, -1, 0.05f + 0.06f * rnd.nextFloat()); strokeP(p, lineC, 5f, 0.35f); strokeP(p, light(lineC, 0.6f), 1.4f, 0.9f) } }
        }
        settle(top, 0.75f, 0.6f, 0xFF04020C.toInt()); seam(top - 6f, 90f, 0.9f, 0xFF0A0620.toInt()); fog(top + 8f, 26f, if (v.mega) 0xFFE060A0.toInt() else 0xFF7A70F0.toInt(), 0.4f, 9f)
        slab(200f, gy, 88f, 20f, 46f, ROCK, Tex.ROCK, 0xFF5E5890.toInt(), lineC); mark(v, 84f, 14f, 24f)
        pulse(200f, gy + 30f, 140f, lineC, 0.3f, 0.4f, 1f, ry = 40f)
        for (i in 0 until 5) glyph(130f + i * 35f, H * 0.5f + (i % 2) * 14f, 13f, lineC, 5f)
    }

    override fun Ink.near(v: Look) {
        for (s in listOf(-1f, 1f)) { crag(s, H * 0.36f, H * 0.78f, -6f, 60f, 0xFF2E2A4C.toInt(), rough = 12f)
            for (i in 0 until 5) crystal(200f + s * (150f + i * 12f), H * 0.72f, r(60f, 130f), s * (-0.24f + i * 0.14f), r(12f, 22f), if (v.mega) 0xFFE060B0.toInt() else 0xFF7A70E8.toInt()); pulse(200f + s * 170f, H * 0.66f, 90f, if (v.mega) 0xFFFF70B8.toInt() else 0xFF8A80FF.toInt(), 0.45f, 0.4f, 1f) }
        // The skeleton of a traveller who came too far, still holding a lamp.
        val x = 76f; val y = H * 0.775f; for (i in 0 until 5) { line.shader = null; line.strokeWidth = 2.4f; line.color = 0xFFC8C0D8.toInt(); c.drawArc(RectF(x - 13f, y - 40f + i * 6f, x + 13f, y - 30f + i * 6f), 0f, 180f, false, line) }; rod(x, y - 42f, x, y - 6f, 3f, 0xFFC8C0D8.toInt()); skull(x + 2f, y - 54f, 12f, 0xFFD0C8E0.toInt()); bone(x + 16f, y - 2f, 30f, 0.2f, 0xFFC8C0D8.toInt()); bone(x + 24f, y - 24f, 28f, 0.6f, 0xFFC8C0D8.toInt()); lantern(x + 40f, y - 30f, 9f, 0xFF90E0FF.toInt(), 0xFF6A6080.toInt(), 0f, 2f)
        for (i in 0 until 8) { val l = i % 2 == 0; val s = r(20f, 48f); piece(if (l) r(6f, 70f) else r(330f, 394f), H * (0.05f + i * 0.045f), s * 1.4f, s * 1.3f, Move.BOB, r(5f, 11f), r(0.3f, 0.8f), 0.5f, 0.5f) { c.save(); c.translate(s * 0.7f, s * 0.65f); c.rotate(r(0f, 360f)); body(poly(-s * 0.5f, 0f, -s * 0.16f, -s * 0.4f, s * 0.36f, -s * 0.3f, s * 0.5f, s * 0.1f, s * 0.05f, s * 0.44f, -s * 0.34f, s * 0.3f), 0xFF3A3560.toInt(), Tex.ROCK, 0.9f, 50f, rimW = 2f); c.restore() } }
        emit(Dot.GLOW, 0f, 400f, H * 0.2f, H, 0f, -12f, 7f, 1.8f, if (v.mega) 0xFFFFA0D8.toInt() else 0xFFB0C0FF.toInt(), 6f)
        if (v.mega) emit(Dot.STAR, 0f, 400f, H * 0.3f, H * 0.8f, 0f, -240f, 3f, 1.4f, 0xFFFFB0D8.toInt(), 1.6f)
    }

    override fun Ink.front(v: Look) {
        rock(8f, H + 16f, 150f, 90f, 0xFF16132A.toInt()); rock(398f, H + 16f, 140f, 100f, 0xFF16132A.toInt())
        for (i in 0 until 4) crystal(if (i % 2 == 0) 20f + i * 14f else 390f - i * 14f, H + 10f, 110f, if (i % 2 == 0) 0.2f else -0.2f, 26f, if (v.mega) 0xFF8A3A70.toInt() else 0xFF3E3890.toInt())
        emit(Dot.GLOW, 0f, 400f, H * 0.6f, H, 0f, -16f, 0.6f, 7f, sun, 7f)
    }
}

/**
 * World 10, Clockwork: the inside of a clock the size of a city. Brass, steam, oil lamps; everything
 * turns. The Heart of the Machine's version: the furnace room, red hot, pistons at full speed.
 */
internal object ClockworkPlace : Scenery() {
    private const val BRASS = 0xFFC08A3E.toInt()
    private const val COPPER = 0xFFB0623E.toInt()
    private const val IRON = 0xFF565C62.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF1E140A.toInt(), 0xFF8A5E28.toInt(), 0xFF140E08.toInt())
    override fun Ink.air(v: Look) {
        sunX = 200f; sunY = 90f; sun = if (v.mega) 0xFFFF8A4A.toInt() else 0xFFFFDC98.toInt(); hazeColor = if (v.mega) 0xFF7A2A14.toInt() else 0xFF8A6A3A.toInt()
        live?.let { it.anger = 0xFFFF3A10.toInt(); it.rubble = 0xFF8A6A40.toInt(); it.rumbles = v.mega }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) sky(-20f, hz + 40f, 0xFF120806.toInt(), 0xFF3E140A.toInt(), 0xFF9A3412.toInt(), 0xFFFF8A30.toInt()) else sky(-20f, hz + 40f, 0xFF1A1610.toInt(), 0xFF4A3A20.toInt(), 0xFF9A7436.toInt(), 0xFFD8AC5A.toInt())
        glow(200f, 110f, 230f, sun, 0.55f)
        haze = 0.5f
        for (q in arrayOf(floatArrayOf(40f, 60f, 60f, 20f), floatArrayOf(360f, 50f, 70f, 22f), floatArrayOf(70f, 190f, 46f, 16f), floatArrayOf(340f, 190f, 54f, 18f), floatArrayOf(130f, 10f, 40f, 14f), floatArrayOf(270f, 6f, 44f, 14f))) piece(q[0], q[1], q[2] * 2.1f, q[2] * 2.1f, Move.SPIN, (if (q[3] % 4 == 0f) 1f else -1f) * 360f / q[2] * 0.7f, 1f, 0.5f, 0.5f) { gear(q[2] * 1.05f, q[2] * 1.05f, q[2], q[3].toInt(), if (v.mega) IRON else BRASS, 6) }
        haze = 0.3f
        if (v.mega) {
            // The mouth of the furnace.
            body(path { addCircle(200f, 126f, 104f, Path.Direction.CW) }, IRON, Tex.METAL, 0.8f, 90f, ao = 0f); for (i in 0 until 16) { val a = 6.2832f * i / 16f; ball(200f + cos(a) * 95f, 126f + sin(a) * 95f, 4f, 0xFF8A8078.toInt()) }
            val m = path { addCircle(200f, 126f, 84f, Path.Direction.CW) }; raw(m, 0xFFFF6A18.toInt()); glow(200f, 140f, 90f, 0xFFFFE080.toInt(), 1f); flow(m, 0f, 0f, 0f, 0f, Tex.wisps, 0xFFFFD060.toInt(), 0.45f, 150f, 6f, -60f, 0.8f); soft(200f, 90f, 80f, 60f, 0xFF7A1A04.toInt(), 0.7f); for (i in 0 until 7) flame(146f + i * 18f, 200f, 16f + (i % 3) * 7f); for (i in -4..4) rod(200f + i * 18f, 126f - 82f * kotlin.math.sqrt(1f - (i / 4.8f) * (i / 4.8f)), 200f + i * 18f, 126f + 82f * kotlin.math.sqrt(1f - (i / 4.8f) * (i / 4.8f)), 5f, 0xFF3A2E2A.toInt()); pulse(200f, 126f, 200f, 0xFFFF7A28.toInt(), 0.55f, 0.4f, 3f); heat(200f, 126f, 110f)
        } else {
            // The great dial, seen from behind, with daylight in it.
            glow(200f, 112f, 140f, 0xFFFFE8B0.toInt(), 0.6f); body(path { addCircle(200f, 112f, 100f, Path.Direction.CW) }, BRASS, Tex.METAL, 0.7f, 90f, ao = 0f); raw(path { addCircle(200f, 112f, 88f, Path.Direction.CW) }, 0xFFF4DCA4.toInt()); soft(200f, 112f, 88f, 88f, 0xFFFFF6DC.toInt(), 0.7f)
            line.shader = null; line.strokeWidth = 2f; line.color = 0xFF6A4A20.toInt(); c.drawCircle(200f, 112f, 66f, line); for (i in 0 until 12) { val a = 6.2832f * i / 12f; strokeP(Ink.runePath(200f + cos(a) * 77f, 112f + sin(a) * 77f, 14f, i), 0xFF5A3A18.toInt(), 2.4f); rod(200f + cos(a) * 66f, 112f + sin(a) * 66f, 200f, 112f, 1.2f, 0xFF8A6630.toInt()) }
            piece(200f, 112f, 20f, 150f, Move.SPIN, 6f, 1f, 0.5f, 0.5f) { raw(poly(10f, 3f, 15f, 30f, 12f, 86f, 8f, 86f, 5f, 30f), 0xFF3A2410.toInt()); oval(10f, 75f, 6f, 6f, 0xFF3A2410.toInt()) }; piece(200f, 112f, 22f, 100f, Move.SPIN, 0.5f, 1f, 0.5f, 0.5f) { raw(poly(11f, 4f, 19f, 22f, 13f, 56f, 9f, 56f, 3f, 22f), 0xFF3A2410.toInt()) }
            for (i in 0 until 5) ray(140f + i * 30f, 110f, 360f, 30f, 24f - i * 12f, 0xFFFFE8B0.toInt(), 0.22f, 0.6f)
        }
        fog(210f, 50f, if (v.mega) 0xFFFF7A40.toInt() else 0xFFE8C888.toInt(), 0.35f, 9f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.26f
        for (s in listOf(-1f, 1f)) { for (i in 0 until 3) { val x = 200f + s * (112f + i * 34f); pipe(x, hz + 30f, x, 40f + i * 34f, 16f, if (i % 2 == 0) COPPER else IRON, 4); stroke(air(if (i % 2 == 0) COPPER else IRON), 15f) { moveTo(x, 44f + i * 34f); quadTo(x, 14f + i * 30f, x + s * 44f, 14f + i * 30f) } }
            // Pistons.
            piece(200f + s * 98f, 150f, 30f, 90f, Move.BOB, if (v.mega) 13f else 8f, if (v.mega) 4.4f else 1.8f, 0.5f, 0f) { rod(15f, 2f, 15f, 60f, 9f, 0xFFB0B4B8.toInt()); body(path { addRoundRect(RectF(2f, 56f, 28f, 88f), 4f, 4f, Path.Direction.CW) }, IRON, Tex.METAL, 0.7f, 40f) } }
        fog(hz - 6f, 40f, if (v.mega) 0xFFE06A38.toInt() else 0xFFD0B080.toInt(), 0.4f, -10f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.06f
        for (q in arrayOf(floatArrayOf(48f, hz - 18f, 62f, 18f), floatArrayOf(132f, hz + 14f, 34f, 12f), floatArrayOf(352f, hz - 12f, 66f, 18f), floatArrayOf(266f, hz + 16f, 32f, 12f))) piece(q[0], q[1], q[2] * 2.1f, q[2] * 2.1f, Move.SPIN, (if (q[2] > 50f) 1f else -1.9f) * (if (v.mega) 22f else 9f), 1f, 0.5f, 0.5f) { gear(q[2] * 1.05f, q[2] * 1.05f, q[2], q[3].toInt(), if (q[2] > 50f) BRASS else COPPER, if (q[2] > 50f) 7 else 5) }
        // Gauges on the wall.
        for (q in arrayOf(floatArrayOf(30f, 150f, 17f), floatArrayOf(74f, 126f, 12f), floatArrayOf(330f, 140f, 14f), floatArrayOf(374f, 160f, 18f))) { ball(q[0], q[1], q[2] * 1.2f, BRASS); raw(path { addCircle(q[0], q[1], q[2], Path.Direction.CW) }, 0xFFF0E0B8.toInt()); for (i in 0 until 8) { val a = 2.4f + i * 0.6f; rod(q[0] + cos(a) * q[2] * 0.76f, q[1] + sin(a) * q[2] * 0.76f, q[0] + cos(a) * q[2] * 0.92f, q[1] + sin(a) * q[2] * 0.92f, 1f, 0xFF3A2410.toInt()) }; piece(q[0], q[1], 4f, q[2] * 1.7f, Move.SWAY, if (v.mega) 60f else 34f, r(1f, 2f), 0.5f, 0.1f) { raw(poly(0f, 0f, 4f, 0f, 2f, q[2] * 0.8f), 0xFFC02818.toInt()) } }
        body(path { addRect(-40f, hz + 14f, 440f, hz + 40f, Path.Direction.CW) }, IRON, Tex.METAL, 0.8f, 90f); for (i in 0 until 30) ball(-30f + i * 16f, hz + 20f, 2.2f, 0xFF9A9288.toInt())
        soft(200f, gy - 46f, 84f, 92f, if (v.mega) 0xFF240A04.toInt() else 0xFF2A1C0C.toInt(), 0.62f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 20f
        floor(top, 280f, 151) {
            sheet(0xFF1A130C.toInt())
            // Under the grating the machine goes on.
            for (q in arrayOf(floatArrayOf(100f, 100f, 80f), floatArrayOf(300f, 100f, 70f), floatArrayOf(200f, 300f, 90f), floatArrayOf(0f, 300f, 74f), floatArrayOf(400f, 300f, 74f))) gear(q[0], q[1], q[2], 18, 0xFF5A4224.toInt(), 6)
            if (v.mega) for (i in 0 until 9) glow(r(0f, 400f), r(0f, 400f), 70f, 0xFFFF5A18.toInt(), 0.5f)
            for (j in 0 until 4) for (i in 0 until 4) if ((i + j) % 2 == 0) { val x = i * 100f; val y = j * 100f; body(path { addRect(x + 1f, y + 1f, x + 99f, y + 99f, Path.Direction.CW) }, if (j % 2 == 0) 0xFF6A5234.toInt() else 0xFF565048.toInt(), Tex.METAL, 0.8f, 110f, rimW = 3f, ao = 0f); for (a in 0 until 5) for (b in 0 until 5) { val o = if (b % 2 == 0) 0f else 9f; rod(x + 12f + a * 18f + o, y + 14f + b * 18f, x + 18f + a * 18f + o - 3f, y + 20f + b * 18f, 3f, 0xFF8A7250.toInt()) } } else { val x = i * 100f; val y = j * 100f; for (k in 0 until 7) { rod(x + 7f + k * 14.4f, y, x + 7f + k * 14.4f, y + 100f, 3.4f, 0xFF7A6A54.toInt()); rod(x, y + 7f + k * 14.4f, x + 100f, y + 7f + k * 14.4f, 3.4f, 0xFF8A7A60.toInt()) } }
        }
        settle(top, 0.62f, 0.6f, 0xFF0C0602.toInt()); seam(top, 40f)
        // Rails of the maintenance carts, along both sides.
        for (x in floatArrayOf(66f, 334f)) { val p = road(top, 2.6f, x); flat(p, 0xFF8A8078.toInt()); strokeP(road(top, 0.5f, x - 1f), 0xFFFFE8C0.toInt(), 0.8f, 0.7f) }
        dais(200f, gy, 84f, 19f, 3, 14f, 0xFF8A6C44.toInt(), Tex.METAL, 0xFFF0C060.toInt())
        for (i in 0 until 24) { val a = 3.1416f * (i + 0.5f) / 24f; ball(200f - cos(a) * 108f, gy + 34f + sin(a) * 25f, 2.4f, 0xFFD8B070.toInt()) }
        mark(v)
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 120f; pipe(x, gy + 90f, x, gy + 48f, 12f, COPPER, 1); emit(Dot.DUST, x - 3f, x + 3f, gy + 42f, gy + 46f, s * 4f, -46f, if (v.mega) 5f else 2.4f, 9f, 0xFFE8DCC8.toInt(), 2.4f) }
        if (v.mega) pulse(200f, H * 0.6f, 230f, 0xFFFF5A20.toInt(), 0.26f, 0.5f, 3f, ry = 150f)
    }

    override fun Ink.near(v: Look) {
        for (s in listOf(-1f, 1f)) {
            pipe(200f + s * 196f, H * 0.74f, 200f + s * 196f, -30f, 38f, if (s < 0) COPPER else IRON, 6); pipe(200f + s * 160f, H * 0.5f, 200f + s * 160f, -30f, 15f, BRASS, 5)
            stroke(BRASS, 15f) { moveTo(200f + s * 160f, H * 0.5f - 4f); quadTo(200f + s * 160f, H * 0.53f, 200f + s * 200f, H * 0.53f) }
            // A valve wheel, and a gear half out of the picture.
            line.shader = null; line.color = 0xFFA83A28.toInt(); line.strokeWidth = 5f; val y = H * (if (s < 0) 0.34f else 0.4f); c.drawCircle(200f + s * 160f, y, 17f, line); for (i in 0 until 3) { val a = i * 1.047f; rod(200f + s * 160f - cos(a) * 16f, y - sin(a) * 16f, 200f + s * 160f + cos(a) * 16f, y + sin(a) * 16f, 3.4f, 0xFFA83A28.toInt()) }; ball(200f + s * 160f, y, 5f, BRASS)
            piece(200f + s * 206f, H * (if (s < 0) 0.6f else 0.56f), 176f, 176f, Move.SPIN, s * (if (v.mega) 18f else 7f), 1f, 0.5f, 0.5f) { gear(88f, 88f, 85f, 22, dark(BRASS, 0.2f), 7) }
        }
        lantern(62f, 60f, 14f, 0xFFFFC060.toInt(), BRASS, 2f, 60f); lantern(338f, 60f, 14f, 0xFFFFC060.toInt(), BRASS, 2f, 90f)
        // The workbench of the tinker, a wind-up bird, tools.
        val x = 76f; val y = H * 0.76f; contact(x, y, 46f); body(path { addRect(x - 40f, y - 34f, x + 40f, y - 26f, Path.Direction.CW) }, 0xFF7A5434.toInt(), Tex.WOOD, 0.7f, 60f, rot = 90f, ao = 0f); for (k in listOf(-1f, 1f)) rod(x + k * 32f, y - 28f, x + k * 34f, y, 6f, 0xFF6A4830.toInt()); gear(x - 22f, y - 44f, 10f, 10, BRASS, 4); gear(x - 6f, y - 41f, 7f, 8, COPPER, 4); rod(x + 6f, y - 36f, x + 30f, y - 38f, 3f, 0xFFA8B0B4.toInt()); ball(x + 22f, y - 46f, 7f, BRASS); raw(poly(x + 28f, y - 48f, x + 36f, y - 45f, x + 28f, y - 43f), 0xFFE8C060.toInt()); oval(x + 24f, y - 48f, 1.6f, 1.6f, 0xFF30100A.toInt())
        for (q in arrayOf(floatArrayOf(330f, 0.755f, 30f), floatArrayOf(356f, 0.765f, 24f))) { val a = q[0]; val b = H * q[1]; val s = q[2]; contact(a, b, s * 0.6f); val p = path { moveTo(a - s * 0.4f, b); quadTo(a - s * 0.56f, b - s * 0.7f, a - s * 0.4f, b - s * 1.4f); lineTo(a + s * 0.4f, b - s * 1.4f); quadTo(a + s * 0.56f, b - s * 0.7f, a + s * 0.4f, b); close() }; body(p, 0xFF6A5A4A.toInt(), Tex.WOOD, 0.7f, 40f); for (k in listOf(0.24f, 1.12f)) rod(a - s * 0.47f, b - s * k, a + s * 0.47f, b - s * k, 3f, BRASS) }
        piece(330f, H * 0.02f, 50f, 50f, Move.LOOSE, 2f, phase = 2) { gear(25f, 25f, 23f, 12, COPPER, 5) }; piece(70f, H * 0.04f, 60f, 60f, Move.LOOSE, -2f, phase = 3) { gear(30f, 30f, 28f, 14, BRASS, 5) }
        emit(Dot.EMBER, 0f, 400f, H * 0.3f, H * 0.9f, 0f, -20f, if (v.mega) 9f else 3f, 1.8f, 0xFFFFB050.toInt(), 3f); emit(Dot.DUST, 0f, 60f, H * 0.5f, H * 0.54f, 30f, -20f, 1.6f, 12f, 0xFFD8CCB8.toInt(), 3f); emit(Dot.DUST, 340f, 400f, H * 0.5f, H * 0.54f, -30f, -20f, 1.6f, 12f, 0xFFD8CCB8.toInt(), 3f)
    }

    override fun Ink.front(v: Look) {
        gear(0f, H + 6f, 92f, 18, 0xFF3A2A18.toInt(), 6); gear(402f, H + 18f, 80f, 16, 0xFF2E2620.toInt(), 6)
        chain(-10f, -20f, 40f, 130f, 8f, 26f, 0xFF3A2E20.toInt()); chain(410f, -20f, 372f, 110f, 8f, 26f, 0xFF3A2E20.toInt())
        emit(Dot.DUST, 0f, 400f, H, H + 10f, 0f, -40f, 0.7f, 30f, 0xFFB8A890.toInt(), 5f)
    }
}
