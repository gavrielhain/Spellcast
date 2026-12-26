package com.spellcast.duel.fx.scenery

import android.graphics.Path
import android.graphics.RectF

/**
 * The Crystal Cave: a hall under the mountain, lit by its crystals and one shaft of daylight. A glowing
 * lake, a waterfall out of the dark, and the cart and lamp of miners who left in a hurry.
 */
internal object CavePlace : Scenery() {
    private const val CYAN = 0xFF3FD8F0.toInt()
    private const val VIOLET = 0xFFA05CF0.toInt()
    private const val ROCK = 0xFF35566E.toInt()

    override fun dusk(v: Look) = intArrayOf(0xFF06222E.toInt(), 0xFF125266.toInt(), 0xFF071820.toInt())
    override fun Ink.air(v: Look) {
        sunX = 130f; sunY = 10f; sun = 0xFFA8F4FF.toInt(); hazeColor = 0xFF2C8A9C.toInt()
        live?.let { it.anger = 0xFF6A18B8.toInt(); it.rubble = 0xFF466A7C.toInt() }
    }

    override fun Ink.sky(v: Look) {
        sky(-20f, hz + 40f, 0xFF04161E.toInt(), 0xFF0C3A4A.toInt(), 0xFF1F7C8C.toInt(), 0xFF3FA8B0.toInt()); rect(-60f, hz + 39f, 460f, H + 30f, 0xFF0A2630.toInt())
        // Daylight falls through a hole in the roof.
        glow(130f, 20f, 170f, 0xFF9CF6FF.toInt(), 0.8f); glow(140f, 120f, 120f, 0xFF7CE8F0.toInt(), 0.45f, 190f)
        veil(Tex.wisps, -40f, 0f, 440f, hz, 0xFF7FE8F0.toInt(), 0.16f, 260f)
        haze = 0.62f
        for (i in 0 until 9) { val x = r(-10f, 410f); crystal(x, hz + 20f, r(70f, 150f), r(-0.35f, 0.35f), r(16f, 30f), if (i % 3 == 0) VIOLET else CYAN) }
        teeth(-30f, 430f, -10f, 100f, 15, ROCK)
    }

    override fun Ink.far(v: Look) {
        haze = 0.5f
        // The far wall opens in natural arches.
        val wall = path { moveTo(-40f, -20f); lineTo(440f, -20f); lineTo(440f, hz + 30f); lineTo(-40f, hz + 30f); close() }
        val h1 = path { moveTo(66f, hz + 40f); cubicTo(50f, 160f, 70f, 40f, 140f, 22f); cubicTo(226f, 16f, 240f, 90f, 236f, 170f); cubicTo(238f, 210f, 250f, 250f, 246f, hz + 40f); close() }
        val h2 = path { moveTo(278f, hz + 40f); cubicTo(270f, 190f, 290f, 118f, 322f, 112f); cubicTo(356f, 112f, 366f, 180f, 360f, hz + 40f); close() }
        wall.op(h1, Path.Op.DIFFERENCE); wall.op(h2, Path.Op.DIFFERENCE)
        body(wall, ROCK, Tex.ROCK, 0.7f, 150f, 0.3f, 0.6f, 0.9f, 3f, 0.2f)
        for (i in 0 until 7) { val x = r(80f, 230f); crystals(x, hz + 26f, r(30f, 64f), if (i % 2 == 0) CYAN else VIOLET, 4) }
        teeth(80f, 236f, 26f, 46f, 9, ROCK)
        crystals(318f, hz + 24f, 74f, VIOLET, 6)
        fog(hz - 10f, 46f, 0xFF7EE0E8.toInt(), 0.4f, 6f)
        // The waterfall, out of the dark into the lake.
        flow(path { moveTo(302f, 116f); quadTo(316f, 112f, 338f, 116f); lineTo(346f, hz + 26f); lineTo(294f, hz + 26f); close() }, 290f, 110f, 350f, hz + 26f, Tex.streaks, 0xFFBFF6FF.toInt(), 0.75f, 70f, 0f, 150f, 2.4f)
        pulse(320f, hz + 20f, 60f, 0xFFD0FAFF.toInt(), 0.7f, 0.2f, 3f, ry = 26f, react = 0f)
        ray(118f, -30f, 420f, 70f, -3f, 0xFFB8FBFF.toInt(), 0.5f, 0.8f); ray(160f, -30f, 380f, 40f, 6f, 0xFFB8FBFF.toInt(), 0.32f, 1f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.14f
        teeth(-20f, 130f, -10f, 130f, 6, ROCK, tipGlow = CYAN); teeth(250f, 430f, -10f, 118f, 7, ROCK, tipGlow = CYAN)
        for (s in listOf(-1f, 1f)) { crag(s, 60f, hz + 40f, 26f, 74f, ROCK, rough = 9f) }
        // A stone dragon, older than the mountain, asleep under the right wall.
        val by = hz + 30f
        body(path { moveTo(250f, by); cubicTo(252f, by - 40f, 286f, by - 58f, 316f, by - 44f); cubicTo(350f, by - 86f, 410f, by - 80f, 440f, by - 50f); lineTo(440f, by + 6f); close() }, 0xFF44687C.toInt(), Tex.SCALE, 0.75f, 74f, rimW = 2f)
        body(path { moveTo(246f, by); cubicTo(238f, by - 16f, 246f, by - 30f, 262f, by - 34f); lineTo(258f, by - 52f); lineTo(274f, by - 36f); cubicTo(294f, by - 34f, 306f, by - 20f, 308f, by); close() }, 0xFF4C7288.toInt(), Tex.SCALE, 0.6f, 50f, rimW = 1.8f)
        stroke(0xFF0A1C26.toInt(), 1.8f, 0.9f) { moveTo(264f, by - 19f); quadTo(272f, by - 15f, 280f, by - 20f) }
        for (i in 0 until 5) raw(poly(318f + i * 18f, by - 46f - i * 5f, 326f + i * 18f, by - 72f - i * 5f, 336f + i * 18f, by - 50f - i * 6f), air(0xFF5A8298.toInt()))
        crystals(74f, hz + 30f, 88f, CYAN, 7, 0.1f); pulse(74f, hz - 6f, 80f, CYAN, 0.45f, 0.4f, 0.9f)
        crystals(112f, hz + 34f, 48f, VIOLET, 5, 0.2f); pulse(112f, hz + 14f, 46f, VIOLET, 0.45f, 0.4f, 1.2f)
        soft(200f, gy - 50f, 92f, 100f, 0xFF052029.toInt(), 0.55f)
        fog(hz + 14f, 28f, 0xFF8AE8EE.toInt(), 0.3f, -8f)
        piece(0f, 96f, 26f, 12f, Move.CROSS, 500f, 3.4f, flap = true) { raw(path { moveTo(13f, 8f); quadTo(8f, 1f, 1f, 2f); quadTo(5f, 5f, 5f, 8f); quadTo(9f, 6f, 13f, 11f); quadTo(17f, 6f, 21f, 8f); quadTo(21f, 5f, 25f, 2f); quadTo(18f, 1f, 13f, 8f); close() }, 0xFF05171F.toInt()) }
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 10f
        // The lake shines through the ground on both sides.
        val lakes = listOf(road(top, 78f, -54f, wobble = 22f), road(top, 66f, 446f, wobble = -18f))
        floor(top, 330f, 23) {
            rect(0f, 0f, 400f, 400f, 0xFF27414F.toInt())
            for (i in 0 until 60) { val x = r(0f, 400f); val y = r(0f, 400f); val s = r(14f, 40f); body(path { for (k in 0 until 7) { val a = 6.2832f * k / 7f; val d = s * r(0.7f, 1.1f); if (k == 0) moveTo(x + d, y) else lineTo(x + kotlin.math.cos(a) * d, y + kotlin.math.sin(a) * d) }; close() }, mix(0xFF2B4858.toInt(), 0xFF3D6172.toInt(), r(0f, 1f)), null, lit = 0.12f, shade = 0.35f, rimW = 1.6f, rimA = 0.35f, ao = 0f) }
            texture(path { addRect(0f, 0f, 400f, 400f, Path.Direction.CW) }, Tex.ROCK, 0.8f, 200f)
        }
        // The miners' rails run down the middle.
        val rail = floatArrayOf(-22f, 22f)
        c.save(); c.clipPath(road(top, 34f)); floor(top, 330f, 3) { for (j in 0 until 8) rect(200f - 34f, j * 50f + 6f, 200f + 34f, j * 50f + 20f, 0xFF4A3626.toInt()); for (j in 0 until 8) rect(200f - 34f, j * 50f + 6f, 200f + 34f, j * 50f + 9f, 0xFF7A5C40.toInt()) }; c.restore()
        for (x in rail) { val p = road(top, 1.9f, 200f + x); flat(p, 0xFF5C6F7C.toInt()); val q = road(top, 0.6f, 200f + x - 0.7f); flat(q, 0xFFBFE8F0.toInt()) }
        settle(top, 0.7f, 0.5f)
        for (p in lakes) { c.save(); c.translate(0f, 3f); strokeP(p, 0xFF061820.toInt(), 9f, 0.7f); c.restore(); strokeP(p, 0xFF86F2FF.toInt(), 5f, 0.35f); hole(p); raw(p, 0xFF08485A.toInt(), 0.94f); c.save(); c.clipPath(p); fill.color = -1; fill.shader = android.graphics.LinearGradient(0f, top, 0f, H * 0.84f, 0xFF58CFE0.toInt(), fade(0xFF063040.toInt(), 0.3f), android.graphics.Shader.TileMode.CLAMP); c.drawRect(-60f, top, 460f, H, fill); fill.shader = null; c.restore(); strokeP(p, 0xFFC8FBFF.toInt(), 1.2f, 0.7f)
            flow(p, -30f, top, 430f, H, Tex.caustics, 0xFFA8FAFF.toInt(), 0.3f, 120f, 7f, 5f, 0.45f); flow(p, -30f, top, 430f, H, Tex.caustics, 0xFF60D8F0.toInt(), 0.24f, 170f, -9f, 4f, 0.4f) }
        for (i in 0 until 7) { val s = if (i % 2 == 0) -1f else 1f; val y = top + 50f + i * 46f; rock(200f + s * (74f + i * 9f + r(0f, 12f)), y, r(14f, 24f) * (1f + i * 0.12f), r(8f, 15f) * (1f + i * 0.12f), ROCK) }
        slab(200f, gy, 88f, 20f, 42f, 0xFF3E6278.toInt(), top = 0xFF567F94.toInt())
        for (q in arrayOf(floatArrayOf(108f, 34f, 34f, 0f), floatArrayOf(128f, 48f, 24f, 1f), floatArrayOf(288f, 36f, 36f, 1f), floatArrayOf(268f, 50f, 22f, 0f))) { val col = if (q[3] == 0f) CYAN else VIOLET; crystals(q[0], gy + q[1], q[2], col, 5, (q[0] - 200f) * 0.004f); pulse(q[0], gy + q[1] - q[2] * 0.4f, q[2] * 1.5f, col, 0.5f, 0.4f, r(0.7f, 1.5f)) }
        emit(Dot.DROP, 40f, 360f, -10f, 0f, 0f, 120f, 1.4f, 1.5f, 0xFFB8F8FF.toInt(), 1.7f)
    }

    override fun Ink.near(v: Look) {
        teeth(-20f, 96f, -24f, 150f, 4, 0xFF24414F.toInt(), tipGlow = CYAN); teeth(300f, 420f, -24f, 170f, 4, 0xFF24414F.toInt(), tipGlow = VIOLET)
        crag(-1f, H * 0.12f, H * 0.62f, 20f, 58f, 0xFF264452.toInt(), waist = 18f); crag(1f, H * 0.1f, H * 0.66f, 26f, 50f, 0xFF264452.toInt(), waist = 20f)
        crystals(26f, H * 0.62f, 118f, CYAN, 8, 0.18f); pulse(30f, H * 0.56f, 120f, CYAN, 0.42f, 0.4f, 0.8f)
        crystals(380f, H * 0.53f, 104f, VIOLET, 8, -0.22f); pulse(376f, H * 0.48f, 110f, VIOLET, 0.42f, 0.4f, 1.1f)
        for (q in arrayOf(floatArrayOf(62f, 0.645f, 40f), floatArrayOf(84f, 0.66f, 26f), floatArrayOf(46f, 0.67f, 24f))) mushroom(q[0], H * q[1], q[2], 0xFF3FE0C0.toInt())
        for (q in arrayOf(floatArrayOf(8f, 0.3f, 24f), floatArrayOf(22f, 0.33f, 18f))) mushroom(q[0], H * q[1], q[2], 0xFF9A6CFF.toInt())
        // The cart, still full.
        val x = 340f; val y = H * 0.72f
        contact(x, y + 4f, 48f)
        for (k in 0 until 12) { val a = r(-28f, 28f); crystal(x + a, y - 34f, r(14f, 30f), a * 0.02f + r(-0.3f, 0.3f), r(6f, 10f), if (k % 3 == 0) VIOLET else CYAN) }
        pulse(x, y - 48f, 60f, CYAN, 0.4f, 0.3f, 1.3f)
        body(poly(x - 40f, y - 40f, x + 40f, y - 40f, x + 30f, y - 6f, x - 30f, y - 6f), 0xFF5A4634.toInt(), Tex.WOOD, 0.8f, 60f, rot = 90f)
        for (k in 0..2) rod(x - 38f + k * 3f, y - 36f + k * 13f, x + 38f - k * 3f, y - 36f + k * 13f, 3f, 0xFF6E7C88.toInt())
        for (s in listOf(-1f, 1f)) gear(x + s * 20f, y - 2f, 11f, 10, 0xFF5E6C78.toInt(), 4)
        rod(x - 54f, y + 8f, x - 28f, y - 48f, 4f, 0xFF7A5636.toInt()); stroke(0xFF9AB0BC.toInt(), 5f) { moveTo(x - 44f, y - 44f); quadTo(x - 28f, y - 60f, x - 10f, y - 42f) }
        lantern(338f, H * 0.36f, 13f, 0xFFFFB45A.toInt())
        ray(120f, -40f, H * 0.7f, 90f, -4f, 0xFFA8F6FF.toInt(), 0.16f)
        emit(Dot.GLOW, 0f, 400f, H * 0.3f, H, 0f, -12f, 5f, 2.2f, CYAN, 7f, VIOLET)
    }

    override fun Ink.front(v: Look) {
        teeth(-30f, 84f, -24f, 96f, 3, 0xFF122A34.toInt()); teeth(330f, 430f, -24f, 84f, 3, 0xFF122A34.toInt())
        crystals(6f, H + 12f, 130f, 0xFF2AA8C0.toInt(), 6, 0.2f); crystals(398f, H + 14f, 112f, 0xFF7A48C0.toInt(), 6, -0.25f)
        emit(Dot.GLOW, 0f, 400f, H * 0.5f, H, 0f, -12f, 0.6f, 7f, CYAN, 8f)
    }
}
