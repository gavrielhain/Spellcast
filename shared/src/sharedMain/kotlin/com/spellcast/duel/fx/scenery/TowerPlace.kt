package com.spellcast.duel.fx.scenery

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Wizards' Tower: the open top of the highest tower, over a sea of clouds at night. A huge moon,
 * a ruined colonnade with the statues of the first masters, a carpet of stars.
 */
internal object TowerPlace : Scenery() {
    private const val MOON = 0xFFDCE6FF.toInt()
    private const val STONE = 0xFF6E6C92.toInt()
    private const val BRASS = 0xFFC79A48.toInt()

    override fun dusk(v: Look) = intArrayOf(0xFF0B0B30.toInt(), 0xFF3A2F74.toInt(), 0xFF15122E.toInt())

    override fun Ink.air(v: Look) {
        sunX = 292f; sunY = 40f; sun = 0xFFC9D6FF.toInt(); hazeColor = 0xFF7F78C4.toInt()
        live?.let { it.anger = 0xFF7A1FC0.toInt(); it.rubble = 0xFF77749A.toInt() }
    }

    override fun Ink.sky(v: Look) {
        sky(-20f, hz + 30f, 0xFF070822.toInt(), 0xFF14144A.toInt(), 0xFF37307E.toInt(), 0xFF7A5FB4.toInt(), 0xFFD49CC4.toInt())
        rect(-60f, hz + 29f, 460f, H + 30f, 0xFF2A2458.toInt())
        // The river of stars.
        c.save(); c.rotate(-24f, 120f, 90f)
        for (i in 0 until 26) soft(-60f + i * 22f, 96f + r(-14f, 14f), r(26f, 46f), r(12f, 26f), mix(0xFF6E5AD0.toInt(), 0xFFD080C8.toInt(), r(0f, 1f)), 0.13f)
        veil(Tex.wisps, -120f, 40f, 460f, 150f, 0xFFB08CFF.toInt(), 0.28f, 190f, 0.6f)
        for (i in 0 until 190) { val y = 95f + (r(-1f, 1f) * r(0f, 1f)) * 62f; oval(r(-90f, 440f), y, r(0.3f, 0.8f), r(0.3f, 0.8f), 0xFFFFFFFF.toInt(), r(0.3f, 0.9f)) }
        c.restore()
        for (i in 0 until 90) { val s = r(0.35f, 1.1f); oval(r(-20f, 420f), r(0f, hz - 60f), s, s, 0xFFEAF0FF.toInt(), r(0.4f, 1f)) }
        for (i in 0 until 16) pulse(r(0f, 400f), r(6f, hz - 90f), r(3f, 6f), if (rnd.nextBoolean()) 0xFFFFE6C0.toInt() else 0xFFBFD4FF.toInt(), 0.75f, 0.6f, r(0.8f, 2.6f), react = 0f)
        moon(292f, 118f, 62f)
        for (i in 0 until 4) cloud(r(-10f, 410f), 182f + i * 24f, r(150f, 240f), r(26f, 38f), mix(0xFF6B5AA8.toInt(), 0xFFB48CC8.toInt(), i / 3f), 0.8f)
        fog(170f, 34f, 0xFFB7A4E8.toInt(), 0.3f, 3f)
        emit(Dot.STAR, 40f, 400f, 0f, 90f, -260f, 90f, 0.12f, 1.8f, 0xFFDDE8FF.toInt(), 0.8f)
        pulse(292f, 118f, 190f, 0xFF9AB0FF.toInt(), 0.18f, 0.12f, 0.5f, react = 0f)
    }

    private fun Ink.moon(x: Float, y: Float, rad: Float) {
        glow(x, y, rad * 3.4f, 0xFF7C8CFF.toInt(), 0.4f); glow(x, y, rad * 1.9f, MOON, 0.4f)
        val p = path { addCircle(x, y, rad, Path.Direction.CW) }
        val sx = sunX; val sy = sunY; sunX = x - 200f; sunY = y - 160f
        ball(x, y, rad, 0xFFD3DBF4.toInt(), Tex.PLASTER)
        c.save(); c.clipPath(p)
        for (q in arrayOf(floatArrayOf(-0.3f, -0.2f, 0.34f), floatArrayOf(0.2f, 0.25f, 0.4f), floatArrayOf(-0.15f, 0.42f, 0.26f), floatArrayOf(0.42f, -0.32f, 0.22f))) soft(x + q[0] * rad, y + q[1] * rad, q[2] * rad * 1.5f, q[2] * rad * 1.3f, 0xFF7C84B4.toInt(), 0.5f)
        for (i in 0 until 15) { val a = r(0f, 6.28f); val d = r(0f, 0.85f) * rad; val s = rad * r(0.03f, 0.11f); val cx = x + cos(a) * d; val cy = y + sin(a) * d; oval(cx, cy, s, s * 0.92f, 0xFF8C94C0.toInt(), 0.75f); oval(cx + s * 0.18f, cy + s * 0.2f, s * 0.8f, s * 0.72f, 0xFFE6ECFF.toInt(), 0.5f) }
        c.restore()
        sunX = sx; sunY = sy
    }

    override fun Ink.far(v: Look) {
        haze = 0.55f
        range(hz - 34f, 96f, 5, 0xFF3C3A78.toInt(), 0xFFD8DCFF.toInt(), 0.3f, bottom = hz + 40f)
        mist(hz - 30f, 50f, 0xFFB49AD8.toInt(), 0.6f)
        haze = 0.36f
        spire(64f, hz + 20f, 21f, 176f); spire(98f, hz + 24f, 15f, 124f); spire(30f, hz + 24f, 17f, 134f)
        spire(344f, hz + 20f, 17f, 118f); spire(372f, hz + 20f, 22f, 158f)
        // Bridges between them.
        for (q in arrayOf(floatArrayOf(68f, 98f, hz - 58f), floatArrayOf(344f, 372f, hz - 44f))) { rect(q[0], q[2], q[1], q[2] + 5f, 0xFF4A4682.toInt()); for (i in 0..3) { val x = q[0] + (q[1] - q[0]) * (i + 0.5f) / 4f; oval(x, q[2] + 11f, 3f, 6f, 0xFF241F50.toInt(), 0.7f) } }
        haze = 0.25f
        for (i in 0 until 7) cloud(-20f + i * 74f, hz + 6f + r(-8f, 8f), 150f, 40f, 0xFFA48CCB.toInt(), 0.95f)
        fog(hz - 14f, 34f, 0xFFD9C2F0.toInt(), 0.5f, 7f)
        // Something with wings lives up here.
        piece(0f, 74f, 40f, 16f, Move.CROSS, 700f, 2.6f, flap = true) { raw(path { moveTo(20f, 9f); quadTo(12f, 0f, 1f, 5f); quadTo(9f, 5f, 12f, 9f); quadTo(16f, 8f, 19f, 13f); lineTo(24f, 12f); quadTo(26f, 8f, 30f, 9f); quadTo(33f, 4f, 39f, 4f); quadTo(29f, 0f, 20f, 9f); close() }, 0xFF1B1840.toInt()) }
    }

    /** A slim tower with a pointed roof and lit windows. */
    private fun Ink.spire(x: Float, base: Float, w: Float, h: Float) {
        val top = base - h; val body = top + w * 2.1f
        masonry(path { moveTo(x - w * 0.55f, base); lineTo(x - w * 0.42f, body); lineTo(x + w * 0.42f, body); lineTo(x + w * 0.55f, base); close() }, 0xFF5A5696.toInt(), 5f, 3.4f, vary = 0.1f, texA = 0.3f, shade = 0.65f)
        body(poly(x - w * 0.62f, body, x - w * 0.5f, body - w * 0.22f, x + w * 0.5f, body - w * 0.22f, x + w * 0.62f, body, x + w * 0.44f, body + w * 0.25f, x - w * 0.44f, body + w * 0.25f), 0xFF6A66A6.toInt(), rimW = 1f)
        body(path { moveTo(x - w * 0.6f, body - w * 0.18f); quadTo(x - w * 0.12f, top + w * 0.9f, x, top); quadTo(x + w * 0.12f, top + w * 0.9f, x + w * 0.6f, body - w * 0.18f); close() }, 0xFF3B2E78.toInt(), Tex.SCALE, 0.5f, 26f, rimW = 1.2f, ao = 0.2f)
        stroke(BRASS, 0.8f) { moveTo(x, top); lineTo(x, top - w * 0.4f) }
        for (i in 0 until 5) { val wy = body + (h - w * 2.4f) * (0.1f + i * 0.17f); val wx = x + r(-0.25f, 0.25f) * w
            if (wy < base - 24f) { oval(wx, wy, w * 0.07f + 0.5f, w * 0.13f + 0.8f, 0xFFFFD27A.toInt()); pulse(wx, wy, w * 0.5f, 0xFFFFB050.toInt(), 0.5f, 0.3f, r(0.5f, 2f)) } }
    }

    override fun Ink.mid(v: Look) {
        haze = 0.16f
        // The parapet, then the ring of columns and what is left of its arches.
        for (s in listOf(-1f, 1f)) {
            val a = 200f + s * 102f; val b = 200f + s * 160f
            val whole = s < 0
            arcade(a, b, whole)
            column(a, hz + 4f, 92f, 11f, STONE, band = if (whole) BRASS else 0)
            column(b, hz + 8f, 84f, 12.5f, STONE, band = BRASS)
        }
        val wall = path { addRect(-40f, hz - 24f, 440f, hz + 26f, Path.Direction.CW) }
        masonry(wall, STONE, 24f, 12f, shade = 0.55f)
        body(path { addRect(-40f, hz - 30f, 440f, hz - 22f, Path.Direction.CW) }, light(STONE, 0.12f), rimW = 1.6f, ao = 0f)
        // Ivy over the parapet.
        for (i in 0 until 26) { val x = if (i % 2 == 0) r(-20f, 110f) else r(290f, 420f); leaves(x, hz - 26f + r(-3f, 16f), r(3.5f, 7f), 0xFF3F6A5C.toInt()) }
        // The air behind the opponent is calm and dark.
        soft(200f, gy - 50f, 96f, 104f, 0xFF16123C.toInt(), 0.5f)
        orrery(136f, 128f)
        fog(hz + 6f, 30f, 0xFFBBA8EC.toInt(), 0.32f, -9f)
    }

    private fun Ink.arcade(a: Float, b: Float, whole: Boolean) {
        val x0 = minOf(a, b) - 12f; val x1 = maxOf(a, b) + 12f; val cx = (a + b) / 2f
        val p = if (whole) path { addRect(x0 - 30f, 66f, x1, 126f, Path.Direction.CW) } else path { moveTo(x0 + 4f, 100f); lineTo(x0 + 10f, 84f); lineTo(x0 + 22f, 88f); lineTo(x0 + 30f, 70f); lineTo(x0 + 48f, 74f); lineTo(x0 + 56f, 62f); lineTo(x1 + 40f, 62f); lineTo(x1 + 40f, 126f); lineTo(x0 + 4f, 126f); close() }
        val hole = archPath(cx, 190f, 44f, 98f); p.op(hole, Path.Op.DIFFERENCE)
        p.op(path { addRect(x0 - 60f, 112f, cx - 34f, 140f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        masonry(p, STONE, 15f, 8f)
        c.save(); c.clipRect(x0 - 40f, 66f, x1 + 40f, 128f); archStones(cx, 190f, 44f, 98f, 6f, light(STONE, 0.1f)); c.restore()
        if (whole) body(path { addRect(x0 - 34f, 60f, x1 + 5f, 68f, Path.Direction.CW) }, light(STONE, 0.15f), rimW = 1.4f, ao = 0f)
    }

    /** The brass model of the heavens, still turning. */
    private fun Ink.orrery(x: Float, y: Float) {
        rod(x, y + 34f, x, hz - 20f, 4f, BRASS)
        glow(x, y, 46f, 0xFFFFC46A.toInt(), 0.35f)
        for ((i, q) in listOf(34f to 9f, 27f to -14f, 19f to 24f).withIndex()) piece(x, y, 76f, 76f, Move.SPIN, q.second, 1f, 0.5f, 0.5f) {
            line.shader = null; line.strokeWidth = 3.2f; line.color = dark(BRASS, 0.55f); val o = RectF(38f - q.first, 38f - q.first * (0.35f + i * 0.2f), 38f + q.first, 38f + q.first * (0.35f + i * 0.2f)); c.drawOval(o, line)
            line.strokeWidth = 1.4f; line.color = light(BRASS, 0.35f); c.drawOval(o, line)
            ball(38f + q.first, 38f, 4.4f - i * 0.6f, intArrayOf(0xFF6FA8FF.toInt(), 0xFFFF8A6A.toInt(), 0xFFB48CFF.toInt())[i])
        }
        pulse(x, y, 15f, 0xFFFFD890.toInt(), 0.95f, 0.15f, 1.4f)
        ball(x, y, 5.5f, 0xFFFFE6A8.toInt())
    }

    override fun Ink.ground(v: Look) {
        floor(hz + 8f, 300f, 11) {
            rect(0f, 0f, 400f, 400f, 0xFF35335A.toInt())
            for (j in 0 until 5) for (i in 0 until 5) { val o = if (j % 2 == 0) 0f else 40f; val x = (i * 80f + o); val col = mix(0xFF5E5C88.toInt(), 0xFF46446E.toInt(), r(0f, 1f))
                for (xx in floatArrayOf(x, x - 400f)) { val p = path { addRoundRect(RectF(xx + 1.6f, j * 80f + 1.6f, xx + 78.4f, j * 80f + 78.4f), 3f, 3f, Path.Direction.CW) }; body(p, col, null, lit = 0.15f, shade = 0.25f, rimA = 0.5f, rimW = 2f, ao = 0f) } }
            texture(path { addRect(0f, 0f, 400f, 400f, Path.Direction.CW) }, Tex.STONE, 0.75f, 200f)
            for (i in 0 until 9) { var x = r(20f, 380f); var y = r(20f, 380f); stroke(0xFF15132C.toInt(), 1.6f, 0.8f) { moveTo(x, y); repeat(5) { x += r(-16f, 16f); y += r(4f, 18f); lineTo(x, y) } } }
            for (i in 0 until 14) soft(r(0f, 400f), r(0f, 400f), r(8f, 26f), r(6f, 20f), 0xFF3C5A58.toInt(), 0.35f)
        }
        // The carpet of stars, from the dais to the player.
        val rug = road(hz + 8f, 118f); val inner = road(hz + 8f, 100f)
        c.save(); c.clipPath(rug)
        floor(hz + 8f, 236f, 5) {
            rect(0f, 0f, 400f, 400f, 0xFF262C74.toInt()); texture(path { addRect(0f, 0f, 400f, 400f, Path.Direction.CW) }, Tex.CLOTH, 0.5f, 100f)
            for (x in floatArrayOf(14f, 386f)) rect(x - 10f, 0f, x + 10f, 400f, 0xFFB98E46.toInt())
            for (x in floatArrayOf(34f, 366f)) rect(x - 2f, 0f, x + 2f, 400f, 0xFFB98E46.toInt())
            for (j in 0 until 8) for (x in floatArrayOf(14f, 386f)) flat(poly(x, j * 50f + 10f, x + 7f, j * 50f + 25f, x, j * 50f + 40f, x - 7f, j * 50f + 25f), 0xFF1C2058.toInt())
            for (j in 0 until 2) { val y = 100f + j * 200f; flat(path { for (i in 0 until 16) { val a = 6.2832f * i / 16; val d = if (i % 2 == 0) (if (i % 4 == 0) 74f else 46f) else 20f; if (i == 0) moveTo(200f + cos(a) * d, y + sin(a) * d) else lineTo(200f + cos(a) * d, y + sin(a) * d) }; close() }, 0xFFA9843F.toInt()); oval(200f, y, 15f, 15f, 0xFF262C74.toInt()) }
            for (i in 0 until 40) oval(r(50f, 350f), r(0f, 400f), 2f, 2f, 0xFFB8C4F0.toInt(), 0.8f)
        }
        c.restore()
        strokeP(rug, 0xFF0C0C26.toInt(), 2f, 0.6f)
        // Moonlight across the floor.
        c.save(); c.rotate(12f, 300f, hz + 60f); for (i in 0 until 3) soft(250f + i * 46f, hz + 130f + i * 60f, 40f + i * 14f, 90f, 0xFFA9B8FF.toInt(), 0.16f); c.restore()
        settle(hz + 8f, 0.72f, 0.62f)
        for (x in floatArrayOf(48f, 352f)) glow(x, H * 0.52f, 120f, 0xFFFF9A48.toInt(), 0.42f, 46f)
        fill.shader = android.graphics.LinearGradient(0f, hz + 6f, 0f, hz + 44f, fade(0xFF0C0A24.toInt(), 0.75f), 0, android.graphics.Shader.TileMode.CLAMP); fill.color = -1; c.drawRect(-60f, hz + 6f, 460f, hz + 44f, fill); fill.shader = null
        dais(200f, gy, 84f, 19f, 3, 13f, 0xFF7E7CA8.toInt(), trim = BRASS)
        // The first masters watch from both sides of the stairs.
        statue(78f, hz + 38f, 128f, 0xFF8481AE.toInt(), eyes = 0xFF8FD0FF.toInt()); pulse(78f, hz - 54f, 22f, 0xFF8FD0FF.toInt(), 0.35f)
        statue(322f, hz + 38f, 128f, 0xFF8481AE.toInt(), broken = true)
        for (i in 0 until 10) { val a = 3.1416f * (i + 0.5f) / 10f; rune(200f - cos(a) * 96f, gy + 15f + sin(a) * 22f, 6.5f, 0xFF8FC0FF.toInt(), 0.8f, i) }
        pulse(200f, gy + 26f, 130f, 0xFF7FA8FF.toInt(), 0.22f, 0.4f, 0.8f, ry = 34f)
        fog(hz + 40f, 26f, 0xFF9C90DC.toInt(), 0.2f, 12f)
    }

    override fun Ink.near(v: Look) {
        for (s in listOf(-1f, 1f)) {
            val x1 = 200f + s * 166f; val x0 = 200f + s * 196f
            // Two great columns on each side, the nearer one half out of the picture.
            column(x1, H * 0.5f, -20f, 19f, 0xFF5B5984.toInt(), band = BRASS)
            column(x0 + s * 6f, H * 0.7f, -20f, 31f, 0xFF45436C.toInt(), flutes = 7, band = BRASS)
            // What the wizards left at their feet.
            for (i in 0 until 5) { val cx = 200f + s * (138f + i * 9f); val cy = H * 0.5f + 8f + (i % 2) * 9f; val hh = r(9f, 24f); candle(cx, cy, 5f, hh); flame(cx, cy - hh, 5.4f) }
        }
        glow(48f, H * 0.5f, 90f, 0xFFFF9A40.toInt(), 0.3f, 40f); glow(352f, H * 0.5f, 90f, 0xFFFF9A40.toInt(), 0.3f, 40f)
        val covers = intArrayOf(0xFF7A2A3A.toInt(), 0xFF2A4A7A.toInt(), 0xFF3A6A4A.toInt(), 0xFF6A4A8A.toInt())
        books(66f, H * 0.7f + 14f, 42f, 5, covers); books(38f, H * 0.7f + 26f, 46f, 3, covers)
        // A globe of the stars on its stand.
        contact(346f, H * 0.7f + 22f, 26f); rod(346f, H * 0.7f + 20f, 346f, H * 0.7f - 20f, 5f, BRASS); rod(328f, H * 0.7f + 22f, 364f, H * 0.7f + 22f, 5f, BRASS)
        ball(346f, H * 0.7f - 38f, 22f, 0xFF2E4A8E.toInt(), Tex.PLASTER); line.color = light(BRASS, 0.2f); line.strokeWidth = 2.6f; c.drawOval(319f, H * 0.7f - 48f, 373f, H * 0.7f - 28f, line)
        pulse(340f, H * 0.7f - 42f, 30f, 0xFF8FB8FF.toInt(), 0.4f)
        val star: Ink.(Float, Float, Float) -> Unit = { x, y, s -> flat(path { for (i in 0 until 16) { val a = 6.2832f * i / 16 - 1.5708f; val d = if (i % 2 == 0) (if (i % 4 == 0) s else s * 0.62f) else s * 0.26f; if (i == 0) moveTo(x + cos(a) * d, y + sin(a) * d) else lineTo(x + cos(a) * d, y + sin(a) * d) }; close() }, light(BRASS, 0.2f)) }
        waving(40f, 66f, 42f, 150f, 0xFF3A2C86.toInt(), BRASS, star); waving(360f, 66f, 42f, 150f, 0xFF3A2C86.toInt(), BRASS, star)
        for (q in arrayOf(floatArrayOf(70f, 196f, 4.4f), floatArrayOf(92f, 330f, 5f), floatArrayOf(322f, 210f, 4.2f), floatArrayOf(300f, 352f, 5f), floatArrayOf(28f, 392f, 6f), floatArrayOf(376f, 404f, 6f), floatArrayOf(112f, 96f, 3.4f))) floatingCandle(q[0], q[1], q[2])
        ray(300f, -30f, H * 0.75f, 70f, 14f, 0xFFB4C4FF.toInt(), 0.2f); ray(360f, -30f, H * 0.8f, 50f, 22f, 0xFFB4C4FF.toInt(), 0.16f); ray(220f, -30f, H * 0.6f, 46f, 9f, 0xFFB4C4FF.toInt(), 0.12f)
        emit(Dot.GLOW, 0f, 400f, H * 0.4f, H, 0f, -16f, 5f, 2f, 0xFFB48CFF.toInt(), 7f, 0xFF8FC0FF.toInt())
        emit(Dot.EMBER, 40f, 100f, H * 0.46f, H * 0.5f, 0f, -26f, 1f, 1.8f, 0xFFFFC070.toInt(), 1.6f); emit(Dot.EMBER, 300f, 360f, H * 0.46f, H * 0.5f, 0f, -26f, 1f, 1.8f, 0xFFFFC070.toInt(), 1.6f)
    }

    override fun Ink.front(v: Look) {
        rimK = 1.4f
        // Out of focus: a candelabrum and books at the corners, vines and a lamp above.
        brazier(20f, H + 6f, 74f, 0xFF3A2E3E.toInt()); flame(20f, H - 74f, 30f)
        books(384f, H + 8f, 96f, 4, intArrayOf(0xFF4A2036.toInt(), 0xFF20305A.toInt(), 0xFF3A2A5A.toInt()))
        for (s in listOf(0f, 400f)) for (i in 0 until 9) { val x = if (s == 0f) r(-20f, 60f) else r(340f, 420f); leaves(x, r(-14f, 18f), r(12f, 22f), 0xFF1F3440.toInt()) }
        emit(Dot.GLOW, 0f, 400f, H * 0.5f, H, 0f, -14f, 0.6f, 7f, 0xFF8C78E0.toInt(), 8f)
    }
}
