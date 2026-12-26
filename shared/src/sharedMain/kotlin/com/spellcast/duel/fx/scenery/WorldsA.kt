package com.spellcast.duel.fx.scenery

import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.sin

/**
 * World 1, the Valley of the Elements: an open valley at sunset where fire, ice and storm meet over a
 * ring of standing stones. The titan's version: the three elements have torn the sky into three.
 */
internal object ValleyPlace : Scenery() {
    private const val GRASS = 0xFF4E7A42.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF203858.toInt(), 0xFFD88858.toInt(), 0xFF14281C.toInt())
    override fun Ink.air(v: Look) {
        sunX = 120f; sunY = 150f; sun = 0xFFFFC078.toInt(); hazeColor = if (v.mega) 0xFF6A4A7A.toInt() else 0xFFC88870.toInt()
        live?.let { it.anger = 0xFFFF5A1A.toInt(); it.rubble = 0xFF6E6A58.toInt(); it.rumbles = v.mega }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF0C0C22.toInt(), 0xFF2A2048.toInt(), 0xFF5A3458.toInt(), 0xFF9A5048.toInt())
            glow(20f, 150f, 230f, 0xFFFF4A10.toInt(), 0.8f); glow(390f, 140f, 230f, 0xFF50C8FF.toInt(), 0.75f); glow(200f, 40f, 170f, 0xFFB080FF.toInt(), 0.7f)
            // The storm turns around one point above the titan.
            for (k in 0 until 5) for (i in 0 until 26) { val a = i * 0.36f + k * 1.26f; val d = 18f + i * 8.4f; soft(200f + cos(a) * d * 1.25f, 78f + sin(a) * d * 0.5f, 20f + i * 1.6f, 9f + i * 0.7f, mix(0xFF3A2C5C.toInt(), 0xFFB79AE0.toInt(), r(0f, 1f) * (1f - i / 34f)), 0.42f) }
            glow(200f, 78f, 60f, 0xFFF0E0FF.toInt(), 0.9f, 24f); pulse(200f, 78f, 130f, 0xFFC090FF.toInt(), 0.5f, 0.4f, 2f, ry = 60f)
            storm(150f, 250f, 60f, 210f, 1.6f, 0xFFC8A0FF.toInt())
        } else {
            sky(-20f, hz + 40f, 0xFF16304E.toInt(), 0xFF2E5C78.toInt(), 0xFF8C8A8C.toInt(), 0xFFF0A468.toInt(), 0xFFFFC880.toInt())
            glow(120f, 190f, 210f, 0xFFFFA04A.toInt(), 0.8f); glow(120f, 196f, 50f, 0xFFFFF0B8.toInt(), 1f)
            for (i in 0 until 9) cloud(r(180f, 430f), r(10f, 90f), r(110f, 200f), r(26f, 46f), mix(0xFF35425E.toInt(), 0xFF7C7288.toInt(), r(0f, 1f)), 0.9f)
            for (i in 0 until 5) cloud(r(-20f, 200f), r(60f, 170f), r(90f, 170f), r(12f, 22f), 0xFFF0A880.toInt(), 0.8f)
            storm(260f, 390f, 40f, 180f, 4.5f, 0xFFBFD4FF.toInt())
            fog(70f, 40f, 0xFF39465E.toInt(), 0.5f, 6f)
        }
    }

    override fun Ink.far(v: Look) {
        haze = if (v.mega) 0.25f else 0.42f
        // Fire on the left, ice on the right.
        peak(48f, 128f, -60f, 160f, hz + 30f, 0xFF5E3A32.toInt(), 0, 0f)
        for (i in 0 until 4) { var x = 48f + (i - 1.5f) * 5f; var y = 134f; val p = path { moveTo(x, y); while (y < hz) { x += (i - 1.5f) * 4f + r(-5f, 5f); y += 13f; lineTo(x, y) } }; strokeP(p, 0xFFE04A10.toInt(), 5f, 0.7f); strokeP(p, 0xFFFFC050.toInt(), 1.8f) }
        flame(48f, 136f, if (v.mega) 40f else 20f); pulse(48f, 122f, 90f, 0xFFFF6A20.toInt(), 0.6f, 0.3f, 1.6f)
        emit(Dot.EMBER, 40f, 58f, 120f, 130f, 6f, -34f, 3f, 1.8f, 0xFFFFA040.toInt(), 2.4f)
        peak(330f, 116f, 230f, 460f, hz + 30f, 0xFF7088A0.toInt(), 0xFFEAF6FF.toInt(), 0.5f); peak(392f, 150f, 320f, 480f, hz + 30f, 0xFF687F98.toInt(), 0xFFEAF6FF.toInt(), 0.5f)
        for (i in 0 until 6) crystal(300f + i * 17f, hz - 6f, r(24f, 52f), r(-0.4f, 0.4f), r(7f, 12f), 0xFF9CE4FF.toInt())
        haze = 0.32f
        hill(hz - 26f, 16f, GRASS, Tex.LEAF, 0.4f, 1.1f, hz + 60f)
        // The river from the ice to the valley.
        flow(path { moveTo(262f, hz - 22f); quadTo(244f, hz, 262f, hz + 10f); quadTo(278f, hz + 20f, 268f, hz + 34f); lineTo(292f, hz + 34f); quadTo(296f, hz + 16f, 276f, hz + 6f); quadTo(262f, hz - 4f, 272f, hz - 22f); close() }, 0f, 0f, 0f, 0f, Tex.caustics, 0xFFE0F4FF.toInt(), 0.9f, 50f, 0f, 14f, 0.5f)
        for (i in 0 until 26) { val x = r(-10f, 410f); if (x < 120f || x > 290f) leaves(x, hz - r(6f, 26f), r(5f, 9f), 0xFF44683A.toInt()) }
        fog(hz - 18f, 34f, if (v.mega) 0xFFB08AC0.toInt() else 0xFFFFC8A0.toInt(), 0.4f, 7f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.12f
        for ((i, x) in floatArrayOf(40f, 84f, 126f, 276f, 318f, 364f).withIndex()) {
            val hh = floatArrayOf(118f, 150f, 104f, 112f, 146f, 122f)[i]
            menhir(x, hz + 24f, 28f, hh, 0xFF7C7A74.toInt(), intArrayOf(0xFFFF7A2A.toInt(), 0xFFFF7A2A.toInt(), 0xFFB48CFF.toInt(), 0xFFB48CFF.toInt(), 0xFF7FDFFF.toInt(), 0xFF7FDFFF.toInt())[i], lean = r(-5f, 5f))
            pulse(x, hz - hh * 0.4f, 34f, intArrayOf(0xFFFF7A2A.toInt(), 0xFFB48CFF.toInt(), 0xFF7FDFFF.toInt())[i / 2], 0.4f, 0.4f, 1f)
        }
        // Two of them still carry their roof stone.
        body(poly(24f, hz - 92f, 100f, hz - 134f, 104f, hz - 120f, 28f, hz - 76f), 0xFF87847C.toInt(), Tex.ROCK, 0.7f, 80f, ao = 0.3f)
        hill(hz + 14f, 7f, GRASS, Tex.LEAF, 0.6f, 0.9f, hz + 50f)
        grass(-20f, 420f, hz + 26f, 16f, 120, 0xFF5C8848.toInt())
        soft(200f, gy - 48f, 90f, 96f, if (v.mega) 0xFF1C1430.toInt() else 0xFF2C3044.toInt(), 0.55f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 14f
        floor(top, 300f, 61) {
            sheet(0xFF35552F.toInt())
            for (i in 0 until 90) soft(r(0f, 400f), r(0f, 400f), r(14f, 40f), r(12f, 30f), if (i % 3 == 0) 0xFF6A8A44.toInt() else 0xFF22401F.toInt(), 0.5f)
            for (i in 0 until 700) { val x = r(0f, 400f); val y = r(0f, 400f); stroke(mix(0xFF6E9A4E.toInt(), 0xFF294A24.toInt(), r(0f, 1f)), 1.4f, 0.8f) { moveTo(x, y); lineTo(x + r(-3f, 3f), y - r(6f, 14f)) } }
            for (i in 0 until 34) { val x = r(0f, 400f); val y = r(0f, 400f); val f = intArrayOf(0xFFFFD060.toInt(), 0xFFFF8A60.toInt(), 0xFFB8D8FF.toInt(), 0xFFE8A0E0.toInt())[i % 4]; for (k in 0 until 5) oval(x + cos(k * 1.257f) * 2.4f, y + sin(k * 1.257f) * 2.4f, 1.7f, 1.7f, f); oval(x, y, 1.3f, 1.3f, 0xFFFFF0B0.toInt()) }
        }
        // Old paving from the stones to the player.
        val way = road(top, 96f, wobble = 8f)
        c.save(); c.clipPath(way)
        floor(top, 300f, 62) { sheet(0xFF3A3E30.toInt()); for (j in 0 until 7) for (i in 0 until 6) { val x = 34f + i * 66f + r(-9f, 9f); val y = 30f + j * 57f + r(-8f, 8f); body(path { for (k in 0 until 8) { val a = 6.2832f * k / 8f; val d = r(25f, 34f); if (k == 0) moveTo(x + d, y) else lineTo(x + cos(a) * d, y + sin(a) * d * 0.86f) }; close() }, mix(0xFF7E7A70.toInt(), 0xFF5E5E5A.toInt(), r(0f, 1f)), null, lit = 0.12f, shade = 0.3f, rimW = 2f, rimA = 0.4f, ao = 0f) }; grain(Tex.ROCK, 0.6f) }
        c.restore()
        if (v.mega) for (i in 0 until 6) { var x = 60f + i * 56f; var y = top + 40f; val col = intArrayOf(0xFFFF5A18.toInt(), 0xFFB080FF.toInt(), 0xFF50D0FF.toInt())[i / 2]; val p = path { moveTo(x, y); while (y < H) { x += r(-16f, 16f) * (y / H + 0.3f) + (x - 200f) * 0.06f; y += r(12f, 26f); lineTo(x, y) } }; strokeP(p, 0xFF100A10.toInt(), 8f, 0.7f); strokeP(p, col, 4f, 0.8f); strokeP(p, light(col, 0.6f), 1.4f); pulse(x.coerceIn(0f, 400f), H * 0.7f, 90f, col, 0.12f, 0.5f, 1.4f, ry = 200f) }
        settle(top, 0.68f, 0.5f, 0xFF0C1610.toInt()); seam(top, 40f, 0.5f)
        slab(200f, gy, 88f, 20f, 46f, 0xFF77756C.toInt(), top = 0xFF8A887C.toInt())
        for (i in 0 until 14) leaves(200f + cos(3.1416f * i / 13f) * 98f, gy + 46f + sin(3.1416f * i / 13f) * 20f, r(5f, 9f), 0xFF4A7040.toInt())
        mark(v, 84f, 14f, 24f)
    }

    override fun Ink.near(v: Look) {
        // The totems of fire and ice.
        for (s in listOf(-1f, 1f)) {
            val x = 200f + s * 178f; val b = H * (if (s < 0) 0.66f else 0.62f); val fire = s < 0; val col = if (fire) 0xFF6E4636.toInt() else 0xFF54708A.toInt(); val g = if (fire) 0xFFFF7A24.toInt() else 0xFF7FE4FF.toInt()
            contact(x, b, 50f)
            for (k in 0 until 3) { val y = b - k * 82f; val w = 62f - k * 5f
                body(path { addRoundRect(RectF(x - w / 2, y - 80f, x + w / 2, y), 9f, 9f, Path.Direction.CW) }, if (k % 2 == 0) col else light(col, 0.1f), Tex.WOOD, 0.75f, 80f)
                for (q in listOf(-1f, 1f)) { raw(poly(x + q * 5f, y - 48f, x + q * 24f, y - 58f, x + q * 22f, y - 44f), 0xFF140C10.toInt(), 0.9f); glow(x + q * 15f, y - 50f, 14f, g, 0.95f); pulse(x + q * 15f, y - 50f, 18f, g, 0.5f, 0.4f, 1.5f) }
                body(poly(x - 7f, y - 48f, x + 7f, y - 48f, x + 11f, y - 28f, x - 11f, y - 28f), light(col, 0.15f), Tex.WOOD, 0.5f, 40f, ao = 0f)
                raw(path { moveTo(x - 22f, y - 22f); quadTo(x, y - 14f, x + 22f, y - 22f); quadTo(x, y - 2f, x - 22f, y - 22f); close() }, 0xFF140C10.toInt(), 0.9f); for (t in -2..2) raw(poly(x + t * 7f - 3f, y - 19f, x + t * 7f + 3f, y - 19f, x + t * 7f, y - 11f), 0xFFE8DCC0.toInt(), 0.9f) }
            val tp = b - 246f
            if (fire) { brazier(x, tp + 6f, 40f, 0xFF4A3A36.toInt()); flame(x, tp - 36f, 26f) } else { crystals(x, tp + 4f, 74f, 0xFF8FE8FF.toInt(), 7); pulse(x, tp - 26f, 60f, 0xFF8FE8FF.toInt(), 0.5f) }
        }
        grass(-20f, 90f, H * 0.7f, 44f, 46, 0xFF44703A.toInt()); grass(310f, 420f, H * 0.66f, 40f, 46, 0xFF44703A.toInt())
        rock(64f, H * 0.73f, 40f, 24f, 0xFF66645C.toInt(), top = 0xFF5C8A48.toInt()); rock(346f, H * 0.7f, 46f, 28f, 0xFF66645C.toInt(), top = 0xFF5C8A48.toInt())
        if (v.mega) for (i in 0 until 6) piece(if (i % 2 == 0) r(20f, 90f) else r(310f, 380f), H * (0.1f + i * 0.09f), 34f, 30f, Move.BOB, 6f, r(0.6f, 1.2f), 0.5f, 0.5f) { rock(17f, 26f, 28f, 22f, 0xFF6A6860.toInt()) }
        emit(Dot.GLOW, 0f, 400f, H * 0.35f, H, 6f, -10f, 5f, 2f, 0xFFFFD880.toInt(), 6f, 0xFFA8E8FF.toInt())
        emit(Dot.LEAF, -20f, 200f, 0f, H * 0.4f, 34f, 22f, if (v.mega) 4f else 1.2f, 3.6f, 0xFF9AB85A.toInt(), 10f, 0xFFE0A050.toInt())
    }

    override fun Ink.front(v: Look) {
        grass(-30f, 120f, H + 22f, 110f, 40, 0xFF1E3A20.toInt()); grass(290f, 430f, H + 22f, 96f, 40, 0xFF1E3A20.toInt())
        for (i in 0 until 6) leaves(if (i % 2 == 0) r(-24f, 40f) else r(360f, 424f), r(-20f, 26f), r(18f, 30f), 0xFF20381F.toInt())
        emit(Dot.LEAF, -20f, 100f, 0f, H * 0.5f, 90f, 60f, 0.25f, 10f, 0xFF7A9A48.toInt(), 6f)
    }
}

/**
 * World 2, the Kingdom of Shadows: a crooked black city under a violet crescent; lamps that give more
 * dark than light, eyes in the windows. Mother of Night's version: a total eclipse over the cathedral.
 */
internal object ShadowsPlace : Scenery() {
    private const val STONE = 0xFF4A3E66.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF0C0618.toInt(), 0xFF4A2478.toInt(), 0xFF0A0614.toInt())
    override fun Ink.air(v: Look) {
        sunX = if (v.mega) 200f else 110f; sunY = 90f; sun = if (v.mega) 0xFFFF90B0.toInt() else 0xFFC8A0FF.toInt(); hazeColor = if (v.mega) 0xFF6A1E50.toInt() else 0xFF5A3490.toInt()
        live?.let { it.anger = 0xFF7A0FFF.toInt(); it.rubble = 0xFF4A3E60.toInt() }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF060208.toInt(), 0xFF24081E.toInt(), 0xFF5A1238.toInt(), 0xFFB03A50.toInt())
            glow(200f, 104f, 240f, 0xFFFF3A70.toInt(), 0.7f); glow(200f, 104f, 130f, 0xFFFFC0A0.toInt(), 0.9f)
            for (i in 0 until 40) { val a = 6.2832f * i / 40f + r(-0.06f, 0.06f); val l = r(90f, 150f); raw(poly(200f + cos(a - 0.03f) * 66f, 104f + sin(a - 0.03f) * 66f, 200f + cos(a) * l, 104f + sin(a) * l, 200f + cos(a + 0.03f) * 66f, 104f + sin(a + 0.03f) * 66f), 0xFFFFB0A0.toInt(), 0.3f) }
            oval(200f, 104f, 68f, 68f, 0xFFFFE0D0.toInt()); oval(200f, 104f, 65f, 65f, 0xFF0A0208.toInt())
            pulse(200f, 104f, 150f, 0xFFFF4A80.toInt(), 0.4f, 0.5f, 1.3f)
        } else {
            sky(-20f, hz + 40f, 0xFF08040F.toInt(), 0xFF1C0C36.toInt(), 0xFF4A2280.toInt(), 0xFF9A50B8.toInt())
            glow(110f, 96f, 170f, 0xFF9A5CFF.toInt(), 0.7f); oval(110f, 96f, 40f, 40f, 0xFFEBDCFF.toInt())
            c.save(); c.clipPath(path { addCircle(110f, 96f, 41f, Path.Direction.CW) }); soft(100f, 90f, 40f, 40f, 0xFFB090E0.toInt(), 0.4f); oval(130f, 86f, 38f, 38f, 0xFF2A1450.toInt()); c.restore()
            pulse(96f, 104f, 110f, 0xFFB080FF.toInt(), 0.3f, 0.2f, 0.7f)
        }
        for (i in 0 until 9) cloud(r(-20f, 420f), 60f + i * 22f, r(120f, 240f), r(14f, 28f), if (v.mega) 0xFF3A0E28.toInt() else 0xFF2E1650.toInt(), 0.85f)
        fog(150f, 40f, 0xFF1A0A2E.toInt(), 0.6f, 8f)
        for (i in 0 until 6) piece(0f, 60f + i * 19f, 18f, 9f, Move.CROSS, 160f + i * 60f, 2.4f + i * 0.3f, flap = true) { raw(path { moveTo(9f, 6f); quadTo(6f, 1f, 0.5f, 2f); quadTo(4f, 4f, 5f, 7f); lineTo(9f, 9f); lineTo(13f, 7f); quadTo(14f, 4f, 17.5f, 2f); quadTo(12f, 1f, 9f, 6f); close() }, 0xFF08030E.toInt()) }
    }

    /** A house that leans, with lit or watching windows. */
    private fun Ink.house(x: Float, base: Float, w: Float, h: Float, lean: Float, col: Int = STONE, lamp: Int = 0xFFB4FF6A.toInt()) {
        c.save(); c.translate(x, base); c.skew(-lean, 0f)
        val ox = sunX; val oy = sunY; sunX -= x; sunY -= base
        body(path { addRect(-w / 2, -h, w / 2, 0f, Path.Direction.CW) }, col, Tex.PLASTER, 0.7f, 60f, rimW = 1.4f)
        for (i in 0..2) { val y = -h * (0.08f + i * 0.4f); rod(-w / 2, y, w / 2, y, w * 0.05f, 0xFF2A1E34.toInt()) }
        rod(-w / 2, -h * 0.48f, 0f, -h * 0.08f, w * 0.045f, 0xFF2A1E34.toInt()); rod(w / 2, -h * 0.48f, 0f, -h * 0.88f, w * 0.045f, 0xFF2A1E34.toInt())
        body(path { moveTo(-w * 0.64f, -h + w * 0.08f); quadTo(-w * 0.2f, -h - w * 0.4f, w * 0.06f, -h - w * 1.05f); quadTo(w * 0.24f, -h - w * 0.4f, w * 0.64f, -h + w * 0.08f); close() }, 0xFF30244E.toInt(), Tex.SCALE, 0.7f, 40f, rimW = 1.6f, ao = 0.2f)
        for ((k, q) in listOf(-0.24f to 0.68f, 0.22f to 0.66f, -0.2f to 0.26f, 0.24f to 0.28f).withIndex()) { val a = q.first * w; val b = -h * q.second; rect(a - w * 0.1f, b - w * 0.14f, a + w * 0.1f, b + w * 0.14f, 0xFF120A1C.toInt())
            when (rnd.nextInt(3)) { 0 -> { rect(a - w * 0.08f, b - w * 0.12f, a + w * 0.08f, b + w * 0.12f, lamp); glow(a, b, w * 0.4f, lamp, 0.6f) }; 1 -> for (e in listOf(-1f, 1f)) { oval(a + e * w * 0.035f, b, w * 0.02f, w * 0.03f, 0xFFFFE060.toInt()) }; else -> Unit }
            rod(a, b - w * 0.14f, a, b + w * 0.14f, 0.8f, 0xFF2A1E34.toInt()) }
        sunX = ox; sunY = oy; c.restore()
        if (rnd.nextBoolean()) pulse(x - w * 0.2f, base - h * 0.4f, w * 0.5f, lamp, 0.35f, 0.4f, r(0.6f, 2f))
    }

    private fun Ink.cathedral(x: Float, base: Float, s: Float, glass: Int) {
        for (k in listOf(-1f, 1f)) { val a = x + k * 58f * s
            masonry(path { addRect(a - 17f * s, base - 170f * s, a + 17f * s, base, Path.Direction.CW) }, STONE, 9f, 6f, shade = 0.5f)
            spike(a, base - 168f * s, 40f * s, 86f * s, 0f, 0xFF352852.toInt(), Tex.SCALE); window(a, base - 100f * s, 11f * s, 44f * s, STONE, glass); for (q in listOf(-1f, 1f)) spike(a + q * 16f * s, base - 166f * s, 8f * s, 28f * s, 0f, STONE) }
        body(poly(x - 44f * s, base, x - 44f * s, base - 110f * s, x, base - 168f * s, x + 44f * s, base - 110f * s, x + 44f * s, base), STONE, Tex.STONE, 0.7f, 70f)
        val rr = 21f * s; glow(x, base - 104f * s, rr * 2.4f, glass, 0.6f); oval(x, base - 104f * s, rr, rr, light(glass, 0.2f)); for (i in 0 until 8) { val a = 6.2832f * i / 8f; rod(x, base - 104f * s, x + cos(a) * rr, base - 104f * s + sin(a) * rr, 1.6f * s, 0xFF1A1024.toInt()) }; line.shader = null; line.strokeWidth = 4f * s; line.color = air(light(STONE, 0.15f)); c.drawCircle(x, base - 104f * s, rr, line)
        pulse(x, base - 104f * s, rr * 2.6f, glass, 0.4f, 0.3f, 0.9f)
        for (q in listOf(-0.6f, 0f, 0.6f)) raw(archPath(x + q * 44f * s, base, 18f * s, (if (q == 0f) 62f else 46f) * s), 0xFF0A0512.toInt(), 0.9f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.4f
        for (i in 0 until 9) house(-10f + i * 52f, hz + 20f, r(34f, 44f), r(70f, 130f), r(-0.16f, 0.16f))
        haze = 0.24f
        if (v.mega) cathedral(200f, hz + 30f, 1.3f, 0xFFFF4A78.toInt()) else cathedral(292f, hz + 26f, 1f, 0xFFB070FF.toInt())
        fog(hz - 20f, 50f, if (v.mega) 0xFFA03060.toInt() else 0xFF8A58C8.toInt(), 0.55f, 9f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.08f
        house(42f, hz + 30f, 78f, 150f, 0.12f); house(364f, hz + 30f, 80f, 170f, -0.13f)
        if (!v.mega) house(116f, hz + 26f, 46f, 104f, -0.08f)
        // Washing line of the thieves' guild, the iron fence and its gate.
        rod(70f, 128f, 330f, 138f, 1f, 0xFF1A1224.toInt())
        for (i in 0 until 5) if (i != 2) waving(98f + i * 50f, 134f, 16f, 30f + i * 3f, 0xFF3A2A5A.toInt(), 0xFF1A1224.toInt(), amp = 3f)
        for (i in 0 until 46) { val x = -10f + i * 9.3f; if (x in 150f..250f) continue; rod(x, hz + 24f, x, hz - 26f + 4f * sin(i * 0.8f), 2f, 0xFF2A203C.toInt()); raw(poly(x - 2.4f, hz - 25f + 4f * sin(i * 0.8f), x, hz - 34f + 4f * sin(i * 0.8f), x + 2.4f, hz - 25f + 4f * sin(i * 0.8f)), 0xFF3A2E50.toInt()) }
        rod(-20f, hz - 14f, 148f, hz - 14f, 2.4f, 0xFF2A203C.toInt()); rod(252f, hz - 14f, 420f, hz - 14f, 2.4f, 0xFF2A203C.toInt())
        soft(200f, gy - 46f, 92f, 100f, 0xFF0A0414.toInt(), if (v.mega) 0.55f else 0.65f)
        fog(hz + 8f, 30f, 0xFF7A4ABC.toInt(), 0.45f, -11f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 14f
        floor(top, 270f, 71) {
            sheet(0xFF120C1E.toInt())
            for (j in 0 until 12) for (i in 0 until 11) { val x = i * 40f + (if (j % 2 == 0) 0f else 20f) - 20f; val y = j * 33.34f; body(path { addRoundRect(RectF(x + 1.6f, y + 1.6f, x + 38f, y + 31f), 9f, 9f, Path.Direction.CW) }, mix(0xFF3A3050.toInt(), 0xFF554872.toInt(), r(0f, 1f)), null, lit = 0.25f, shade = 0.4f, rimW = 2.4f, rimA = 0.7f, ao = 0f) }
            grain(Tex.STONE, 0.5f)
        }
        // Puddles that hold the moon's color.
        for (q in arrayOf(floatArrayOf(110f, 0.5f, 42f), floatArrayOf(292f, 0.56f, 56f), floatArrayOf(130f, 0.7f, 70f), floatArrayOf(300f, 0.76f, 60f))) { val y = H * q[1]; val p = path { addOval(RectF(q[0] - q[2], y - q[2] * 0.2f, q[0] + q[2], y + q[2] * 0.2f), Path.Direction.CW); addOval(RectF(q[0], y - q[2] * 0.06f, q[0] + q[2] * 1.3f, y + q[2] * 0.24f), Path.Direction.CW) }; raw(p, if (v.mega) 0xFF5A1838.toInt() else 0xFF3E2470.toInt(), 0.75f); flow(p, 0f, 0f, 0f, 0f, Tex.wisps, sun, 0.4f, 120f, 6f, 2f, 0.4f) }
        settle(top, 0.75f, 0.5f, 0xFF07030E.toInt()); seam(top)
        glow(66f, H * 0.5f, 100f, 0xFFA8FF6A.toInt(), 0.2f, 34f); glow(340f, H * 0.47f, 100f, 0xFFA8FF6A.toInt(), 0.2f, 34f)
        dais(200f, gy, 82f, 19f, 3, 14f, 0xFF4E4070.toInt(), trim = if (v.mega) 0xFFB03A5A.toInt() else 0xFF7A54C0.toInt())
        for (q in arrayOf(floatArrayOf(70f, 66f, 0f), floatArrayOf(104f, 88f, 1f), floatArrayOf(322f, 70f, 1f), floatArrayOf(290f, 92f, 0f))) grave(q[0], gy + q[1], 30f, q[2] == 1f)
        mark(v)
        fog(hz + 60f, 34f, 0xFF7A4AB8.toInt(), 0.35f, 13f)
    }

    private fun Ink.grave(x: Float, y: Float, s: Float, cross: Boolean) {
        contact(x, y, s * 0.7f)
        if (cross) { body(path { addRect(x - s * 0.12f, y - s * 1.4f, x + s * 0.12f, y, Path.Direction.CW); addRect(x - s * 0.42f, y - s * 1.08f, x + s * 0.42f, y - s * 0.84f, Path.Direction.CW) }, 0xFF5E5280.toInt(), Tex.STONE, 0.7f, 50f, rimW = 1.4f) }
        else { body(archPath(x, y, s * 0.9f, s * 1.2f, false), 0xFF5A4E7A.toInt(), Tex.STONE, 0.7f, 50f, rimW = 1.6f); rune(x, y - s * 0.7f, s * 0.36f, 0xFFB48CFF.toInt(), 0.5f) }
        grass(x - s * 0.7f, x + s * 0.7f, y + 2f, s * 0.35f, 10, 0xFF3A3458.toInt())
    }

    override fun Ink.near(v: Look) {
        // Street lamps, bent as if they listened; a gargoyle on a broken wall.
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 160f; val b = H * (if (s < 0) 0.56f else 0.52f)
            contact(x, b, 20f); rod(x, b, x + s * 4f, b - 170f, 6f, 0xFF2E2440.toInt()); stroke(0xFF2E2440.toInt(), 4.4f) { moveTo(x + s * 4f, b - 168f); cubicTo(x + s * 6f, b - 214f, x - s * 30f, b - 214f, x - s * 28f, b - 186f) }
            body(path { addRect(x - 9f, b - 14f, x + 9f, b, Path.Direction.CW) }, 0xFF2E2440.toInt(), Tex.METAL, 0.6f, 40f)
            lantern(x - s * 28f, b - 192f, 12f, 0xFFB4FF6A.toInt(), 0xFF2E2440.toInt(), 3f, 6f) }
        val wall = path { moveTo(-40f, H * 0.52f); lineTo(18f, H * 0.53f); lineTo(26f, H * 0.57f); lineTo(44f, H * 0.575f); lineTo(50f, H * 0.63f); lineTo(64f, H * 0.64f); lineTo(66f, H * 0.74f); lineTo(-40f, H * 0.74f); close() }
        masonry(wall, 0xFF3A2F52.toInt(), 24f, 13f)
        gargoyle(20f, H * 0.532f, 60f, 1f); gargoyle(384f, H * 0.56f, 74f, -1f)
        masonry(path { addRect(346f, H * 0.56f, 440f, H * 0.7f, Path.Direction.CW) }, 0xFF3A2F52.toInt(), 24f, 13f)
        // A dead tree with something hanging from it.
        tree(396f, H * 0.4f, H * 0.42f, 20f, 0xFF2A2036.toInt(), lean = -0.3f, roots = false)
        // Eyes that open and close in the dark.
        for (q in arrayOf(floatArrayOf(20f, 0.44f), floatArrayOf(378f, 0.48f), floatArrayOf(34f, 0.68f), floatArrayOf(364f, 0.66f))) for (e in listOf(-1f, 1f)) pulse(q[0] + e * 6f, H * q[1], 5.5f, if (v.mega) 0xFFFF5070.toInt() else 0xFFFFE060.toInt(), 0.7f, 1f, 0.6f, ry = 3.6f, react = 0.3f)
        if (v.mega) for (i in 0 until 8) glyph(if (i % 2 == 0) r(24f, 84f) else r(316f, 376f), H * (0.14f + i * 0.045f), 15f, 0xFFFF4A80.toInt(), 7f)
        ray(110f, -20f, H * 0.7f, 90f, 10f, sun, 0.12f)
        emit(Dot.GLOW, 0f, 400f, H * 0.4f, H, 6f, -8f, 4f, 2.2f, 0xFF9A6CFF.toInt(), 7f); emit(Dot.ASH, 0f, 400f, -20f, 0f, 10f, 26f, 2f, 2.4f, 0xFF1A1026.toInt(), 16f)
    }

    private fun Ink.gargoyle(x: Float, y: Float, s: Float, d: Float) {
        val col = 0xFF4A3E62.toInt()
        body(path { moveTo(x - d * s * 0.1f, y - s * 0.62f); quadTo(x - d * s * 0.7f, y - s * 1.3f, x - d * s * 0.95f, y - s * 0.7f); quadTo(x - d * s * 0.7f, y - s * 0.75f, x - d * s * 0.66f, y - s * 0.45f); quadTo(x - d * s * 0.4f, y - s * 0.55f, x - d * s * 0.12f, y - s * 0.3f); close() }, dark(col, 0.15f), Tex.STONE, 0.6f, 50f)
        body(path { moveTo(x - d * s * 0.34f, y); cubicTo(x - d * s * 0.46f, y - s * 0.5f, x - d * s * 0.1f, y - s * 0.8f, x + d * s * 0.16f, y - s * 0.62f); quadTo(x + d * s * 0.24f, y - s * 0.3f, x + d * s * 0.34f, y); close() }, col, Tex.STONE, 0.7f, 50f)
        body(path { moveTo(x - d * s * 0.02f, y - s * 0.6f); lineTo(x + d * s * 0.02f, y - s * 1.12f); lineTo(x + d * s * 0.14f, y - s * 0.92f); lineTo(x + d * s * 0.3f, y - s * 1.08f); lineTo(x + d * s * 0.34f, y - s * 0.82f); quadTo(x + d * s * 0.6f, y - s * 0.72f, x + d * s * 0.52f, y - s * 0.6f); lineTo(x + d * s * 0.2f, y - s * 0.5f); close() }, light(col, 0.08f), Tex.STONE, 0.6f, 50f)
        pulse(x + d * s * 0.3f, y - s * 0.75f, s * 0.12f, 0xFFFF7050.toInt(), 0.9f, 0.4f, 1f)
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 9) { val x = if (i % 2 == 0) -16f + i * 9f else 416f - i * 9f; rod(x, H + 20f, x, H - 90f + i * 5f, 7f, 0xFF120A1E.toInt()); raw(poly(x - 8f, H - 88f + i * 5f, x, H - 116f + i * 5f, x + 8f, H - 88f + i * 5f), 0xFF120A1E.toInt()) }
        fog(H - 20f, 60f, 0xFF4A2A80.toInt(), 0.5f, 16f)
        for (s in listOf(0f, 400f)) tree(s, -30f, -150f, 16f, 0xFF120A1E.toInt(), roots = false, lean = if (s == 0f) 0.4f else -0.4f)
    }
}

/**
 * World 3, the Frozen Kingdom: a palace of ice under the northern lights, a frozen lake, knights still
 * standing where the cold caught them. Eternal Winter's version: the heart of the storm.
 */
internal object FrozenPlace : Scenery() {
    private const val ICE = 0xFF8FCBE8.toInt()
    private const val SNOW = 0xFFE4F2FC.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF081C38.toInt(), 0xFF3A7CA0.toInt(), 0xFF0E2A40.toInt())
    override fun Ink.air(v: Look) {
        sunX = 230f; sunY = -60f; sun = 0xFFD8F6FF.toInt(); hazeColor = if (v.mega) 0xFF8AA8C4.toInt() else 0xFF4A8CB0.toInt()
        live?.let { it.anger = 0xFF1A48C0.toInt(); it.rubble = 0xFFCFEAF8.toInt() }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF22344E.toInt(), 0xFF4A6684.toInt(), 0xFF8AA8C0.toInt(), 0xFFB8D0E0.toInt())
            for (i in 0 until 16) cloud(r(-30f, 430f), r(0f, hz), r(160f, 280f), r(40f, 70f), mix(0xFF50687F.toInt(), 0xFFB4CCDC.toInt(), r(0f, 1f)), 0.7f)
            glow(200f, 100f, 130f, 0xFFE8FBFF.toInt(), 0.6f); fog(80f, 80f, 0xFFDDEEF8.toInt(), 0.5f, 70f); fog(180f, 70f, 0xFFDDEEF8.toInt(), 0.5f, 95f)
        } else {
            sky(-20f, hz + 40f, 0xFF030C20.toInt(), 0xFF0A2444.toInt(), 0xFF1E5478.toInt(), 0xFF6AB0C8.toInt())
            for (i in 0 until 130) { val s = r(0.3f, 1f); oval(r(-20f, 420f), r(0f, hz - 40f), s, s, -1, r(0.3f, 1f)) }
            for (i in 0 until 9) pulse(r(0f, 400f), r(0f, 170f), r(3f, 5f), 0xFFDFF4FF.toInt(), 0.7f, 0.6f, r(1f, 2.6f), react = 0f)
            glow(150f, 100f, 200f, 0xFF30E0A0.toInt(), 0.25f, 90f)
            fog(84f, 92f, 0xFF40F0B0.toInt(), 0.75f, 7f, 520f, lit = true, curtain = true); fog(116f, 80f, 0xFF50B0FF.toInt(), 0.55f, -5f, 640f, lit = true, curtain = true); fog(62f, 70f, 0xFFC070FF.toInt(), 0.45f, 9f, 700f, lit = true, curtain = true)
        }
    }

    private fun Ink.palace(x: Float, base: Float, s: Float) {
        for (q in arrayOf(floatArrayOf(-62f, 96f, 22f), floatArrayOf(64f, 104f, 22f), floatArrayOf(-34f, 140f, 26f), floatArrayOf(36f, 132f, 26f), floatArrayOf(0f, 186f, 34f))) {
            val a = x + q[0] * s; val w = q[2] * s; val h = q[1] * s
            body(poly(a - w / 2, base, a - w * 0.42f, base - h * 0.62f, a + w * 0.42f, base - h * 0.62f, a + w / 2, base), ICE, Tex.ICE, 0.6f, 60f, 0.5f, 0.5f, 1f, 1.6f, 0.2f)
            crystal(a, base - h * 0.6f, h * 0.48f, 0f, w * 0.86f, ICE); for (k in listOf(-1f, 1f)) crystal(a + k * w * 0.42f, base - h * 0.58f, h * 0.2f, k * 0.12f, w * 0.26f, ICE)
            for (k in 0..1) { val wy = base - h * (0.28f + k * 0.2f); raw(archPath(a, wy + w * 0.3f, w * 0.2f, w * 0.46f), 0xFFFFE6A8.toInt()); pulse(a, wy, w * 0.5f, 0xFFFFD080.toInt(), 0.45f, 0.3f, r(0.6f, 2f)) }
        }
    }

    override fun Ink.far(v: Look) {
        haze = if (v.mega) 0.62f else 0.42f
        range(hz - 60f, 90f, 5, 0xFF4A6C88.toInt(), SNOW, 0.7f, Tex.ICE, bottom = hz + 40f)
        haze = if (v.mega) 0.45f else 0.22f
        if (v.mega) {
            // What winter was before it stood up: a giant hand of ice reaching from the mountain.
            for (i in 0 until 5) { val a = -44f + i * 20f; val x = 80f + i * 12f; spike(x, hz + 20f, 26f, 150f - kotlin.math.abs(i - 2) * 22f, a * 0.7f, 0xFF7FB0CC.toInt(), Tex.ICE) }
            for (i in 0 until 4) { val x = 300f + i * 24f; spike(x, hz + 20f, 30f, r(90f, 170f), -14f + i * 11f, 0xFF7FB0CC.toInt(), Tex.ICE) }
        } else { palace(302f, hz + 24f, 1f); glow(302f, hz - 60f, 130f, 0xFF9AE4FF.toInt(), 0.25f) }
        for (i in 0 until 9) { val x = r(-10f, 230f); if (x < 130f || x > 235f) fir(x, hz + 22f, r(44f, 74f), 0xFF2E5A60.toInt(), SNOW) }
        fog(hz - 6f, 36f, 0xFFCDEBFA.toInt(), 0.5f, if (v.mega) 60f else 9f)
    }

    override fun Ink.mid(v: Look) {
        haze = if (v.mega) 0.2f else 0.1f
        // A natural arch of ice over the place of the duel.
        val arch = path { moveTo(20f, hz + 34f); cubicTo(14f, 120f, 70f, 34f, 200f, 30f); cubicTo(330f, 34f, 386f, 120f, 380f, hz + 34f); lineTo(336f, hz + 34f); cubicTo(340f, 150f, 300f, 74f, 200f, 70f); cubicTo(100f, 74f, 60f, 150f, 64f, hz + 34f); close() }
        body(arch, ICE, Tex.ICE, 0.8f, 120f, 0.5f, 0.6f, 1f, 3f, 0.25f); capping(arch, SNOW, 48f, 12f)
        c.save(); teeth(96f, 306f, 72f, 44f, 15, ICE, Tex.ICE); c.restore()
        hill(hz + 16f, 6f, SNOW, Tex.SAND, 0.3f, 1.4f, hz + 50f)
        knight(88f, hz + 20f, 92f); knight(312f, hz + 20f, 96f)
        soft(200f, gy - 46f, 88f, 92f, if (v.mega) 0xFF24405C.toInt() else 0xFF082440.toInt(), 0.62f)
    }

    /** A knight inside a block of ice. */
    private fun Ink.knight(x: Float, y: Float, h: Float) {
        val w = h * 0.34f; val m = 0xFF3A5268.toInt()
        contact(x, y, w)
        body(path { moveTo(x - w * 0.5f, y); lineTo(x - w * 0.42f, y - h * 0.6f); lineTo(x + w * 0.42f, y - h * 0.6f); lineTo(x + w * 0.5f, y); close() }, m, Tex.METAL, 0.6f, 40f); ball(x, y - h * 0.7f, h * 0.1f, m); rect(x - h * 0.07f, y - h * 0.71f, x + h * 0.07f, y - h * 0.685f, 0xFF0A1420.toInt())
        for (k in listOf(-1f, 1f)) ball(x + k * w * 0.44f, y - h * 0.55f, h * 0.075f, light(m, 0.1f)); rod(x + w * 0.72f, y, x + w * 0.72f, y - h * 1.02f, 2f, 0xFF6A5A4A.toInt()); raw(poly(x + w * 0.72f - 3f, y - h, x + w * 0.72f, y - h * 1.14f, x + w * 0.72f + 3f, y - h), 0xFFC8DCE8.toInt())
        val p = poly(x - w * 0.9f, y + 2f, x - w * 1.02f, y - h * 0.5f, x - w * 0.62f, y - h * 1.04f, x + w * 0.2f, y - h * 1.2f, x + w * 0.96f, y - h * 0.9f, x + w * 1.1f, y - h * 0.3f, x + w * 0.92f, y + 2f)
        raw(p, 0xFF9ADCF6.toInt(), 0.42f); texture(p, Tex.ICE, 0.6f, 60f); rim(p, -1, 1.8f, 0.9f); raw(poly(x - w * 0.8f, y - h * 0.2f, x - w * 0.6f, y - h * 0.95f, x - w * 0.35f, y - h * 1.05f, x - w * 0.6f, y - h * 0.2f), -1, 0.28f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 16f
        floor(top, 320f, 81) {
            sheet(0xFF2C6A8C.toInt())
            for (i in 0 until 60) soft(r(0f, 400f), r(0f, 400f), r(24f, 80f), r(20f, 60f), if (i % 2 == 0) 0xFF123E5E.toInt() else 0xFF62A8C6.toInt(), 0.5f)
            repeat(16) { var x = r(0f, 400f); var y = r(0f, 400f); var a = r(0f, 6.28f); repeat(9) { val nx = x + cos(a) * 20f; val ny = y + sin(a) * 20f; stroke(0xFFE8FAFF.toInt(), r(0.8f, 2.6f), 0.75f) { moveTo(x, y); lineTo(nx, ny) }; if (rnd.nextFloat() < 0.4f) stroke(0xFFD0F0FF.toInt(), 1f, 0.6f) { moveTo(x, y); lineTo(x + cos(a + 1f) * 22f, y + sin(a + 1f) * 22f) }; x = nx; y = ny; a += r(-0.5f, 0.5f) } }
            for (i in 0 until 40) { val s = r(1f, 4f); oval(r(0f, 400f), r(0f, 400f), s, s, 0xFFDDF6FF.toInt(), 0.4f) }
            for (i in 0 until 18) soft(r(0f, 400f), r(0f, 400f), r(20f, 60f), r(10f, 24f), SNOW, 0.7f)
            grain(Tex.ICE, 0.5f)
        }
        // The lights of the sky lie on the ice.
        if (!v.mega) { glow(130f, H * 0.5f, 120f, 0xFF40F0B0.toInt(), 0.3f, 60f); glow(270f, H * 0.6f, 130f, 0xFF60A0FF.toInt(), 0.26f, 70f) }
        settle(top, 0.5f, 0.55f, 0xFF061C30.toInt()); seam(top, 26f, 0.35f)
        for (s in listOf(-1f, 1f)) for (i in 0 until 7) soft(200f + s * (150f + i * 14f), top + 20f + i * 66f, 60f + i * 12f, 22f + i * 5f, SNOW, 0.75f)
        slab(200f, gy, 88f, 20f, 42f, ICE, Tex.ICE, SNOW)
        teeth(118f, 282f, gy + 18f, 28f, 16, ICE, Tex.ICE)
        for (q in arrayOf(floatArrayOf(98f, 52f, 40f), floatArrayOf(300f, 54f, 44f))) crystals(q[0], gy + q[1], q[2], 0xFF9AE6FF.toInt(), 6)
        mark(v, 80f, 12f, 22f)
        fog(H * 0.52f, 40f, SNOW, if (v.mega) 0.5f else 0.14f, if (v.mega) 110f else 22f)
        if (v.mega) { fog(H * 0.7f, 70f, SNOW, 0.3f, 150f); for (i in 0 until 12) soft(r(0f, 400f), r(top + 40f, H), r(60f, 130f), r(10f, 26f), SNOW, 0.6f) }
    }

    override fun Ink.near(v: Look) {
        fir(12f, H * 0.6f, H * 0.52f, 0xFF1E4650.toInt(), SNOW); fir(398f, H * 0.56f, H * 0.46f, 0xFF1E4650.toInt(), SNOW)
        fir(52f, H * 0.5f, H * 0.24f, 0xFF28525A.toInt(), SNOW)
        for (s in listOf(-1f, 1f)) { val p = path { val e = if (s < 0) -40f else 440f; moveTo(e, H * 0.58f); quadTo(200f + s * 150f, H * 0.58f, 200f + s * 128f, H * 0.72f); quadTo(200f + s * 160f, H * 0.76f, e, H * 0.77f); close() }; body(p, SNOW, Tex.SAND, 0.35f, 90f, 0.4f, 0.5f, 0.9f, 2.4f, 0.4f) }
        // A sword left in the snow, a broken sledge, a banner stiff with frost.
        rod(338f, H * 0.68f, 330f, H * 0.6f, 4f, 0xFFBCD8E8.toInt()); rod(320f, H * 0.605f, 341f, H * 0.598f, 4f, 0xFFC09A50.toInt()); rod(329.5f, H * 0.6f, 327f, H * 0.575f, 4f, 0xFF6A4A34.toInt()); ball(327f, H * 0.572f, 3.6f, 0xFFC09A50.toInt())
        rod(76f, H * 0.68f, 70f, H * 0.42f, 4.6f, 0xFF5A4436.toInt()); waving(92f, H * 0.43f, 34f, 74f, 0xFF2E5C94.toInt(), 0xFFCFE8F4.toInt(), { x, y, s -> for (i in 0 until 6) { val a = i * 1.0472f; stroke(0xFFE8F8FF.toInt(), s * 0.12f) { moveTo(x, y); lineTo(x + cos(a) * s, y + sin(a) * s) } } }, amp = if (v.mega) 6f else 1.6f)
        crystals(366f, H * 0.735f, 60f, ICE, 6, -0.2f); pulse(366f, H * 0.7f, 60f, 0xFF9AE6FF.toInt(), 0.35f)
        teeth(-20f, 74f, -24f, 90f, 6, ICE, Tex.ICE); teeth(326f, 420f, -24f, 80f, 6, ICE, Tex.ICE)
        if (v.mega) { emit(Dot.SNOW, -80f, 300f, -20f, H * 0.7f, 210f, 80f, 46f, 2.6f, -1, 3f); emit(Dot.SAND, -80f, 200f, 0f, H, 420f, 50f, 9f, 1.6f, 0xFFE8F8FF.toInt(), 1.4f) }
        else { emit(Dot.SNOW, -20f, 420f, -20f, 0f, 10f, 40f, 11f, 2.2f, -1, 20f); emit(Dot.GLOW, 0f, 400f, H * 0.4f, H, 12f, -4f, 3f, 1.6f, 0xFFBFF0FF.toInt(), 5f) }
    }

    override fun Ink.front(v: Look) {
        for (s in listOf(0f, 400f)) { soft(s, H + 12f, 150f, 70f, 0xFFB8D4E4.toInt(), 1f); soft(s, H - 6f, 90f, 50f, SNOW, 0.9f) }
        teeth(-30f, 60f, -24f, 64f, 3, 0xFF6AA4C0.toInt(), Tex.ICE); teeth(350f, 430f, -24f, 60f, 3, 0xFF6AA4C0.toInt(), Tex.ICE)
        emit(Dot.SNOW, -60f, 400f, -20f, H * 0.4f, if (v.mega) 260f else 20f, 90f, if (v.mega) 5f else 1f, 8f, 0xFFE8F6FF.toInt(), 9f)
    }
}

/**
 * World 4, the Desert of Time: a drowned temple in a sea of sand, a giant hourglass still running and
 * a sundial as big as the sun. The Sphinx's version: the same desert at midnight, under the clock of heaven.
 */
internal object DesertPlace : Scenery() {
    private const val SAND = 0xFFD8A05A.toInt()
    private const val ROCK = 0xFFC08A4E.toInt()
    private const val GOLD = 0xFFF0C050.toInt()
    override fun dusk(v: Look) = if (v.mega) intArrayOf(0xFF060A24.toInt(), 0xFF2A3A70.toInt(), 0xFF1A1830.toInt()) else intArrayOf(0xFF8A4A2A.toInt(), 0xFFF0B060.toInt(), 0xFF5A3418.toInt())
    override fun Ink.air(v: Look) {
        if (v.mega) { sunX = 200f; sunY = -20f; sun = 0xFFFFE0A0.toInt(); hazeColor = 0xFF34447E.toInt() } else { sunX = 300f; sunY = 70f; sun = 0xFFFFE2A0.toInt(); hazeColor = 0xFFE0A060.toInt() }
        live?.let { it.anger = if (v.mega) 0xFFFFB020.toInt() else 0xFFC04010.toInt(); it.rubble = 0xFFD0A060.toInt() }
    }
    private fun base(v: Look, c: Int) = if (v.mega) mix(c, 0xFF2C3A70.toInt(), 0.5f) else c

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF02041A.toInt(), 0xFF0C1440.toInt(), 0xFF2A3A7C.toInt(), 0xFF7A6A90.toInt())
            veil(Tex.wisps, -40f, -20f, 440f, 200f, 0xFF7A8CFF.toInt(), 0.24f, 230f)
            for (i in 0 until 170) { val s = r(0.3f, 1.1f); oval(r(-20f, 420f), r(-10f, hz - 30f), s, s, 0xFFFFF4D8.toInt(), r(0.3f, 1f)) }
            // The clock of heaven.
            glow(200f, 104f, 190f, 0xFFFFC860.toInt(), 0.4f)
            line.shader = null
            for ((rr, w) in listOf(104f to 3.4f, 97f to 1.2f, 74f to 1.4f)) { line.strokeWidth = w; line.color = fade(GOLD, 0.85f); c.drawCircle(200f, 104f, rr, line) }
            for (i in 0 until 12) { val a = 6.2832f * i / 12f; Ink.runePath(0f, 0f, 1f, 0); rune(200f + cos(a) * 86f, 104f + sin(a) * 86f, 14f, 0xFFFFD870.toInt(), 0.9f, i, 0.6f) }
            for (i in 0 until 60) { val a = 6.2832f * i / 60f; rod(200f + cos(a) * 98f, 104f + sin(a) * 98f, 200f + cos(a) * 103f, 104f + sin(a) * 103f, 1f, GOLD) }
            piece(200f, 104f, 30f, 170f, Move.SPIN, 7f, 1f, 0.5f, 0.5f) { raw(poly(15f, 8f, 21f, 40f, 17f, 85f, 13f, 85f, 9f, 40f), 0xFFFFE090.toInt()); oval(15f, 85f, 5f, 5f, GOLD) }
            piece(200f, 104f, 30f, 120f, Move.SPIN, 0.8f, 1f, 0.5f, 0.5f) { raw(poly(15f, 10f, 24f, 30f, 17f, 60f, 13f, 60f, 6f, 30f), 0xFFFFD060.toInt()) }
            for (i in 0 until 10) pulse(r(0f, 400f), r(0f, 200f), r(3f, 6f), 0xFFFFF0C0.toInt(), 0.8f, 0.6f, r(1f, 2.4f), react = 0f)
        } else {
            sky(-20f, hz + 40f, 0xFF7A3E2A.toInt(), 0xFFC0703A.toInt(), 0xFFECA050.toInt(), 0xFFFFD890.toInt())
            glow(300f, 96f, 250f, 0xFFFFD080.toInt(), 0.7f); oval(300f, 96f, 46f, 46f, 0xFFFFF0C0.toInt()); glow(300f, 96f, 100f, 0xFFFFF4D0.toInt(), 0.8f)
            // The sun is a dial.
            line.shader = null; line.strokeWidth = 2.4f; line.color = 0xFFD08A40.toInt(); c.drawCircle(300f, 96f, 58f, line); for (i in 0 until 12) { val a = 6.2832f * i / 12f; rod(300f + cos(a) * 52f, 96f + sin(a) * 52f, 300f + cos(a) * 64f, 96f + sin(a) * 64f, 2.4f, 0xFFD08A40.toInt()) }
            for (i in 0 until 7) cloud(r(-20f, 420f), 130f + i * 18f, r(160f, 260f), r(8f, 16f), 0xFFFFC890.toInt(), 0.6f)
            fog(190f, 50f, 0xFFFFC880.toInt(), 0.45f, 22f)
        }
    }

    override fun Ink.far(v: Look) {
        haze = 0.42f
        for (q in arrayOf(floatArrayOf(96f, 118f, 120f), floatArrayOf(30f, 176f, 80f), floatArrayOf(182f, 200f, 60f))) {
            val x = q[0]; val t = q[1]; val w = q[2]; val b = hz + 24f; val left = sunX < x
            body(poly(x, t, x - w, b, x + w, b), base(v, ROCK), Tex.STONE, 0.7f, 80f, rimW = 1.4f, ao = 0.2f); raw(if (left) poly(x, t, x + w, b, x + w * 0.24f, b) else poly(x, t, x - w, b, x - w * 0.24f, b), 0xFF3A2030.toInt(), 0.42f)
            var y = t + 9f; while (y < b) { val k = (y - t) / (b - t); stroke(0xFF000000.toInt(), 0.7f, 0.18f) { moveTo(x - w * k, y); lineTo(x + w * k, y) }; y += 8f }
            raw(poly(x, t, x - w * 0.1f, t + (b - t) * 0.1f, x + w * 0.1f, t + (b - t) * 0.1f), GOLD, 0.8f)
        }
        haze = 0.3f
        hill(hz - 22f, 18f, base(v, SAND), Tex.SAND, 0.5f, 1.2f, hz + 60f, sharp = true); hill(hz + 2f, 14f, base(v, SAND), Tex.SAND, 0.5f, 0.9f, hz + 60f, sharp = true)
        for (i in 0 until 4) camel(210f + i * 24f, hz - 14f + i * 2f, 9f)
        fog(hz - 20f, 40f, if (v.mega) 0xFF8090D0.toInt() else 0xFFFFD8A0.toInt(), 0.4f, 26f)
    }

    private fun Ink.camel(x: Float, y: Float, s: Float) = raw(path { moveTo(x - s, y); lineTo(x - s * 0.8f, y - s * 0.7f); quadTo(x - s * 0.2f, y - s * 1.6f, x + s * 0.4f, y - s * 0.8f); lineTo(x + s * 0.8f, y - s * 1.4f); lineTo(x + s * 1.2f, y - s * 1.35f); lineTo(x + s * 0.8f, y - s * 0.7f); lineTo(x + s * 0.6f, y - s * 0.5f); lineTo(x + s * 0.6f, y); lineTo(x + s * 0.4f, y); lineTo(x + s * 0.3f, y - s * 0.5f); lineTo(x - s * 0.6f, y - s * 0.5f); lineTo(x - s * 0.7f, y); close() }, 0xFF4A2A22.toInt(), 0.8f)

    private fun Ink.hourglass(x: Float, y: Float, s: Float, v: Look) {
        contact(x, y, s * 0.5f)
        for (k in listOf(-1f, 1f)) rod(x + k * s * 0.42f, y - s * 0.1f, x + k * s * 0.42f, y - s * 1.9f, s * 0.07f, GOLD)
        val glass = path { moveTo(x - s * 0.36f, y - s * 0.12f); cubicTo(x - s * 0.4f, y - s * 0.6f, x - s * 0.05f, y - s * 0.8f, x - s * 0.04f, y - s); cubicTo(x - s * 0.05f, y - s * 1.2f, x - s * 0.4f, y - s * 1.4f, x - s * 0.36f, y - s * 1.88f); lineTo(x + s * 0.36f, y - s * 1.88f); cubicTo(x + s * 0.4f, y - s * 1.4f, x + s * 0.05f, y - s * 1.2f, x + s * 0.04f, y - s); cubicTo(x + s * 0.05f, y - s * 0.8f, x + s * 0.4f, y - s * 0.6f, x + s * 0.36f, y - s * 0.12f); close() }
        raw(glass, 0xFF9AD0E0.toInt(), 0.35f)
        c.save(); c.clipPath(glass); body(poly(x - s * 0.5f, y, x, y - s * 0.62f, x + s * 0.5f, y), 0xFFFFC860.toInt(), Tex.SAND, 0.5f, 50f); body(poly(x - s * 0.5f, y - s * 1.46f, x + s * 0.5f, y - s * 1.5f, x, y - s * 0.98f), 0xFFFFC860.toInt(), Tex.SAND, 0.5f, 50f); c.restore()
        rod(x, y - s, x, y - s * 0.6f, s * 0.03f, 0xFFFFE090.toInt()); rim(glass, -1, 2f, 0.9f); raw(path { moveTo(x - s * 0.28f, y - s * 1.8f); quadTo(x - s * 0.32f, y - s * 1.4f, x - s * 0.12f, y - s * 1.2f); lineTo(x - s * 0.18f, y - s * 1.2f); quadTo(x - s * 0.36f, y - s * 1.4f, x - s * 0.33f, y - s * 1.8f); close() }, -1, 0.5f)
        for (yy in floatArrayOf(0f, 1.88f)) { body(path { addRoundRect(RectF(x - s * 0.52f, y - s * yy - s * 0.13f, x + s * 0.52f, y - s * yy), s * 0.04f, s * 0.04f, Path.Direction.CW) }, GOLD, Tex.METAL, 0.6f, 50f, ao = 0.2f) }
        pulse(x, y - s * 0.8f, s * 1f, 0xFFFFC860.toInt(), 0.3f, 0.3f, 1f); emit(Dot.SAND, x - 0.6f, x + 0.6f, y - s, y - s * 0.96f, 0f, 60f, 14f, 1.4f, 0xFFFFE0A0.toInt(), s * 0.006f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.12f
        // The temple front, sunk to its windows.
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 132f; body(poly(x - 44f, hz + 30f, x - 34f, 116f, x + 34f, 116f, x + 44f, hz + 30f), base(v, ROCK), Tex.STONE, 0.7f, 90f); body(poly(x - 42f, 116f, x - 48f, 100f, x + 48f, 100f, x + 42f, 116f), light(base(v, ROCK), 0.12f), Tex.STONE, 0.5f, 90f, ao = 0f); for (i in 0 until 3) for (k in 0 until 4) glyphStone(x - 21f + k * 14f, 142f + i * 32f, 11f, v)
            raw(path { addRect(x - 40f, 104f, x + 40f, 108f, Path.Direction.CW) }, if (v.mega) 0xFF3A78C8.toInt() else 0xFF2E7A8A.toInt(), 0.8f) }
        hourglass(76f, hz + 34f, 62f, v)
        statueSphinx(330f, hz + 32f, 60f, v)
        hill(hz + 20f, 7f, base(v, SAND), Tex.SAND, 0.5f, 1.1f, hz + 50f, sharp = true)
        soft(200f, gy - 46f, 88f, 96f, if (v.mega) 0xFF0A1030.toInt() else 0xFF5A2E18.toInt(), 0.55f)
    }

    private fun Ink.glyphStone(x: Float, y: Float, s: Float, v: Look) { val k = rnd.nextInt(12); val p = Ink.runePath(x, y, s, k); strokeP(p, 0xFF3A2010.toInt(), 1.6f, 0.7f); if (v.mega) { strokeP(p, 0xFFFFE090.toInt(), 0.9f, 0.9f); if (rnd.nextFloat() < 0.4f) pulse(x, y, 14f, GOLD, 0.5f, 0.6f, r(0.6f, 2f)) } }

    private fun Ink.statueSphinx(x: Float, y: Float, s: Float, v: Look) {
        val col = light(base(v, ROCK), 0.08f)
        body(path { moveTo(x - s * 0.9f, y); lineTo(x - s * 0.9f, y - s * 0.24f); lineTo(x - s * 0.3f, y - s * 0.3f); cubicTo(x - s * 0.3f, y - s * 0.8f, x + s * 0.2f, y - s * 0.7f, x + s * 0.6f, y - s * 0.68f); quadTo(x + s * 1.05f, y - s * 0.6f, x + s * 1.1f, y); close() }, col, Tex.STONE, 0.7f, 60f)
        body(path { moveTo(x - s * 0.46f, y - s * 0.44f); lineTo(x - s * 0.42f, y - s * 1.12f); quadTo(x - s * 0.12f, y - s * 1.4f, x + s * 0.18f, y - s * 1.12f); lineTo(x + s * 0.26f, y - s * 0.44f); close() }, dark(col, 0.12f), Tex.STONE, 0.5f, 40f); for (i in 0 until 5) stroke(0xFF2E6A8A.toInt(), s * 0.05f, 0.8f) { moveTo(x - s * 0.44f, y - s * (0.52f + i * 0.13f)); lineTo(x - s * 0.3f, y - s * (0.56f + i * 0.13f)) }
        body(path { addRoundRect(RectF(x - s * 0.29f, y - s * 1.16f, x + s * 0.06f, y - s * 0.62f), s * 0.12f, s * 0.12f, Path.Direction.CW) }, light(col, 0.12f), Tex.STONE, 0.5f, 40f); for (k in listOf(-0.2f, -0.02f)) oval(x + s * k, y - s * 0.94f, s * 0.035f, s * 0.02f, 0xFF20100A.toInt())
        if (v.mega) for (k in listOf(-0.2f, -0.02f)) pulse(x + s * k, y - s * 0.94f, 9f, GOLD, 0.9f, 0.4f, 1f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 18f
        floor(top, 300f, 91) {
            sheet(base(v, 0xFFB47C42.toInt()))
            for (i in 0 until 50) soft(r(0f, 400f), r(0f, 400f), r(30f, 90f), r(10f, 28f), if (i % 2 == 0) base(v, 0xFFDCA868.toInt()) else base(v, 0xFF8E5C30.toInt()), 0.5f)
            grain(Tex.SAND, 0.75f, 133.34f)
            for (i in 0 until 26) { val s = r(2f, 7f); oval(r(0f, 400f), r(0f, 400f), s, s * 0.8f, base(v, 0xFF8A6038.toInt()), 0.9f) }
        }
        // The buried road of slabs, with the hours carved in it.
        c.save(); c.clipPath(road(top, 92f)); floor(top, 300f, 92) { for (j in 0 until 5) for (i in 0 until 3) if (rnd.nextFloat() > 0.16f) { val x = 80f + i * 80f; val y = j * 80f; val p = path { addRoundRect(RectF(x + 3f, y + 3f, x + 77f, y + 77f), 6f, 6f, Path.Direction.CW) }; body(p, mix(base(v, 0xFFC8965A.toInt()), base(v, 0xFFA87844.toInt()), r(0f, 1f)), Tex.STONE, 0.6f, 100f, rimW = 2.4f, rimA = 0.5f, ao = 0f); strokeP(Ink.runePath(x + 40f, y + 40f, 34f, j * 3 + i), 0xFF50301A.toInt(), 4f, 0.7f) }; for (i in 0 until 20) soft(r(60f, 340f), r(0f, 400f), r(20f, 50f), r(10f, 24f), base(v, SAND), 0.8f) }; c.restore()
        settle(top, 0.55f, 0.5f, if (v.mega) 0xFF060A20.toInt() else 0xFF2E1608.toInt()); seam(top, 24f, 0.3f)
        dais(200f, gy, 84f, 19f, 3, 14f, base(v, 0xFFD0A064.toInt()), trim = if (v.mega) GOLD else 0xFF2E7A8A.toInt())
        for (i in 0 until 7) soft(120f + i * 27f, gy + 66f, 34f, 9f, base(v, SAND), 0.9f)
        mark(v)
        for (s in listOf(-1f, 1f)) { brazier(200f + s * 118f, gy + 74f, 32f, GOLD); flame(200f + s * 118f, gy + 40f, 17f, if (v.mega) 0xFF4A9AFF.toInt() else 0xFFFF9A30.toInt(), if (v.mega) 0xFFD0F0FF.toInt() else 0xFFFFE9A0.toInt()) }
        fog(H * 0.5f, 40f, base(v, 0xFFF0C080.toInt()), 0.25f, 60f)
    }

    override fun Ink.near(v: Look) {
        // Painted lotus columns, one of them fallen; a gate stone with the eye of time.
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 188f; val b = H * (if (s < 0) 0.68f else 0.6f); val col = base(v, 0xFFB07C48.toInt())
            column(x, b, 40f, 27f, col, Tex.STONE, 0, plain = true)
            for (k in 0 until 5) { val y = 80f + k * (b - 100f) / 5f; val cc = intArrayOf(0xFF2E7A8A.toInt(), 0xFFB8482E.toInt(), GOLD)[k % 3]; for (q in floatArrayOf(0f, 9f)) { rect(x - 27f, y + q, x + 27f, y + q + 5f, base(v, cc), 0.75f) }; for (i in -1..1) glyphStone(x + i * 15f, y + 36f, 15f, v) }
            body(path { moveTo(x - 27f, 46f); quadTo(x - 48f, 26f, x - 46f, -6f); lineTo(x + 46f, -6f); quadTo(x + 48f, 26f, x + 27f, 46f); close() }, light(col, 0.1f), Tex.STONE, 0.5f, 60f); for (i in -3..3) stroke(0xFF2E7A8A.toInt(), 3f, 0.7f) { moveTo(x + i * 7f, 44f); quadTo(x + i * 11f, 22f, x + i * 13f, -4f) }
            soft(x, b + 6f, 60f, 18f, base(v, SAND), 0.95f) }
        c.save(); c.translate(88f, H * 0.715f); c.rotate(-82f); val sx = sunX; sunX = 400f; column(0f, 40f, -60f, 15f, base(v, 0xFFB07C48.toInt()), broken = true); sunX = sx; c.restore(); soft(76f, H * 0.73f, 80f, 14f, base(v, SAND), 0.95f)
        skull(326f, H * 0.69f, 17f); bone(346f, H * 0.708f, 26f, 0.3f); soft(332f, H * 0.712f, 44f, 8f, base(v, SAND), 0.9f)
        for (q in arrayOf(floatArrayOf(300f, 0.7f, 12f), floatArrayOf(108f, 0.68f, 10f))) rock(q[0], H * q[1], q[2] * 2f, q[2], base(v, ROCK))
        if (v.mega) for (i in 0 until 8) glyph(if (i % 2 == 0) r(50f, 90f) else r(310f, 350f), H * (0.16f + i * 0.05f), 17f, 0xFFFFD060.toInt(), 8f)
        // Sand still trickles from the capitals.
        for (x in floatArrayOf(52f, 350f)) flow(path { moveTo(x - 1.5f, 44f); lineTo(x + 1.5f, 44f); lineTo(x + 5f, H * 0.62f); lineTo(x - 5f, H * 0.62f); close() }, 0f, 0f, 0f, 0f, Tex.streaks, 0xFFFFD898.toInt(), 0.45f, 40f, 0f, 120f, 2f)
        emit(Dot.SAND, -60f, 60f, H * 0.2f, H, 240f, 14f, 9f, 1.3f, if (v.mega) 0xFFC8D0FF.toInt() else 0xFFFFE0A0.toInt(), 2.4f); emit(Dot.GLOW, 0f, 400f, H * 0.3f, H, 26f, -4f, 5f, 1.7f, 0xFFFFD890.toInt(), 5f)
        ray(330f, -10f, H * 0.9f, 80f, -20f, sun, 0.14f)
        if (!v.mega) heat(200f, hz + 20f, 110f)
    }

    override fun Ink.front(v: Look) {
        for (s in listOf(0f, 400f)) { soft(s, H + 14f, 160f, 60f, base(v, 0xFF9A6838.toInt()), 1f) }
        for (i in 0 until 5) { frond(-14f, 20f, 130f, 1.1f + i * 0.35f, 0xFF3E4A22.toInt(), 0.9f); frond(414f, 10f, 120f, -1.1f - i * 0.35f, 0xFF3E4A22.toInt(), 0.9f) }
        fog(H - 40f, 60f, base(v, 0xFFE0A868.toInt()), 0.4f, 120f)
    }
}

/**
 * World 5, the Gates of Chaos: pieces of other places falling into a wound in the sky. Nothing here is
 * the right way up. The Heart's version: inside the wound, under a beating heart.
 */
internal object ChaosPlace : Scenery() {
    private const val DARK = 0xFF3A2436.toInt()
    private const val RED = 0xFFFF2A6A.toInt()
    private const val ACID = 0xFF3AF0D0.toInt()
    override fun dusk(v: Look) = intArrayOf(0xFF1A0414.toInt(), 0xFF8A1448.toInt(), 0xFF14040E.toInt())
    override fun Ink.air(v: Look) {
        sunX = 200f; sunY = 110f; sun = 0xFFFF7AA0.toInt(); hazeColor = if (v.mega) 0xFF8A1030.toInt() else 0xFF7A1A5A.toInt()
        live?.let { it.anger = 0xFFFF0A3A.toInt(); it.rubble = 0xFF5A3A50.toInt(); it.rumbles = true }
    }

    override fun Ink.sky(v: Look) {
        if (v.mega) {
            sky(-20f, hz + 40f, 0xFF1A0208.toInt(), 0xFF4A0818.toInt(), 0xFF9A1830.toInt(), 0xFFD84A40.toInt())
            veil(Tex.wisps, -40f, -20f, 440f, hz + 40f, 0xFFFF5A5A.toInt(), 0.3f, 200f)
            // Ribs and veins of the living wall.
            for (i in 0 until 7) { val y = 10f + i * 44f; for (s in listOf(-1f, 1f)) body(path { moveTo(200f + s * 230f, y + 40f); quadTo(200f + s * 160f, y - 30f, 200f + s * 66f, y - 6f); quadTo(200f + s * 160f, y - 8f, 200f + s * 230f, y + 62f); close() }, 0xFF7A2030.toInt(), Tex.BARK, 0.6f, 80f, rimW = 2f, ao = 0f) }
            for (i in 0 until 16) { var x = 200f; var y = 110f; val a = 6.2832f * i / 16f; val p = path { moveTo(x, y); repeat(9) { x += cos(a) * 26f + r(-9f, 9f); y += sin(a) * 24f + r(-9f, 9f); lineTo(x, y) } }; strokeP(p, 0xFF4A0614.toInt(), 7f, 0.8f); strokeP(p, 0xFFFF5060.toInt(), 2.4f, 0.8f) }
            pulse(200f, 110f, 230f, 0xFFFF2040.toInt(), 0.6f, 0.7f, 5f)
        } else {
            sky(-20f, hz + 40f, 0xFF08020C.toInt(), 0xFF2A0828.toInt(), 0xFF6A1248.toInt(), 0xFFC03058.toInt())
            veil(Tex.wisps, -40f, -20f, 440f, hz, 0xFFFF4A90.toInt(), 0.24f, 260f); veil(Tex.wisps, -40f, -20f, 440f, hz, ACID, 0.12f, 170f)
            // The wound.
            glow(200f, 110f, 220f, RED, 0.75f)
            for (k in 0..3) { val g = 1f - k * 0.2f; raw(path { moveTo(200f, 110f - 118f * g); quadTo(200f + 26f * g, 96f, 200f + 74f * g, 104f + 8f * g); quadTo(200f + 24f * g, 124f, 200f + 8f * g, 110f + 112f * g); quadTo(200f - 20f * g, 126f, 200f - 80f * g, 112f - 6f * g); quadTo(200f - 24f * g, 98f, 200f, 110f - 118f * g); close() }, intArrayOf(0xFF8A1048.toInt(), 0xFFFF4A80.toInt(), 0xFFFFC0C8.toInt(), 0xFFFFFFFF.toInt())[k], floatArrayOf(0.7f, 0.8f, 0.9f, 1f)[k]) }
            pulse(200f, 110f, 180f, RED, 0.5f, 0.5f, 2.6f); storm(110f, 290f, 20f, 230f, 2.2f, 0xFFFF80B0.toInt()); storm(60f, 340f, 10f, 200f, 4f, ACID)
        }
        emit(Dot.GLOW, 0f, 400f, 0f, hz, 0f, -20f, 5f, 1.8f, 0xFFFF80A0.toInt(), 5f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.35f
        // Places that were swallowed: a castle upside down, half a mountain, a street of houses.
        if (!v.mega) piece(94f, 0f, 120f, 150f, Move.BOB, 5f, 0.5f) { c.save(); c.translate(60f, 60f); c.scale(1f, -1f); for (q in arrayOf(floatArrayOf(-34f, 46f), floatArrayOf(0f, 76f), floatArrayOf(32f, 54f))) { masonry(path { addRect(q[0] - 11f, 14f - 8f - q[1], q[0] + 11f, 20f, Path.Direction.CW) }, 0xFF6A4464.toInt(), 7f, 5f); body(poly(q[0] - 14f, 6f - q[1], q[0], -22f - q[1], q[0] + 14f, 6f - q[1]), 0xFF4A2A54.toInt(), Tex.SCALE, 0.6f, 30f); oval(q[0], -q[1] * 0.6f, 2f, 4f, 0xFFFFD070.toInt()) }; c.restore(); rock(60f, 66f, 104f, 40f, 0xFF5A3A52.toInt()) }
        for (q in arrayOf(floatArrayOf(330f, 66f, 74f), floatArrayOf(286f, 30f, 34f), floatArrayOf(372f, 150f, 48f), floatArrayOf(36f, 170f, 52f))) piece(q[0], q[1], q[2] * 1.3f, q[2] * 1.2f, Move.BOB, r(4f, 9f), r(0.4f, 0.9f), 0.5f, 0.5f) { val s = q[2]; c.save(); c.translate(s * 0.65f, s * 0.6f); c.rotate(r(-30f, 30f)); val col = if (v.mega) 0xFF7A2838.toInt() else 0xFF5E3C58.toInt(); body(poly(-s * 0.5f, -s * 0.1f, -s * 0.2f, -s * 0.36f, s * 0.24f, -s * 0.32f, s * 0.52f, -s * 0.04f, s * 0.2f, s * 0.24f, s * 0.04f, s * 0.5f, -s * 0.18f, s * 0.24f), col, Tex.ROCK, 0.8f, 60f); if (!v.mega) for (i in 0 until 3) { val x = -s * 0.2f + i * s * 0.2f; rect(x - s * 0.06f, -s * 0.52f, x + s * 0.06f, -s * 0.3f, light(col, 0.1f)); raw(poly(x - s * 0.08f, -s * 0.5f, x, -s * 0.64f, x + s * 0.08f, -s * 0.5f), 0xFF3A1E40.toInt()) }; c.restore() }
        for (i in 0 until 13) { val x = -20f + i * 37f; spike(x, hz + 30f, r(26f, 44f), r(60f, 150f) * (if (x in 130f..270f) 0.4f else 1f), r(-24f, 24f), if (v.mega) 0xFF6A1E2C.toInt() else 0xFF5A2C50.toInt()) }
        fog(hz - 10f, 46f, if (v.mega) 0xFFFF5A60.toInt() else 0xFFE04A88.toInt(), 0.45f, 14f)
    }

    override fun Ink.mid(v: Look) {
        haze = 0.08f
        if (v.mega) {
            // Arches of bone and sinew; the hearts' vessels.
            for (s in listOf(-1f, 1f)) for (i in 0 until 3) body(path { val x = 200f + s * (110f + i * 38f); moveTo(x + s * 14f, hz + 36f); cubicTo(x + s * 40f, 160f, x + s * 10f, 60f + i * 10f, x - s * 60f, 26f + i * 14f); cubicTo(x - s * 4f, 70f + i * 10f, x + s * 16f, 170f, x - s * 6f, hz + 36f); close() }, 0xFFB08A84.toInt(), Tex.PLASTER, 0.7f, 70f, rimW = 2f)
            for (i in 0 until 5) { val x = 70f + i * 65f; stroke(0xFF8A1424.toInt(), 11f) { moveTo(x, -20f); cubicTo(x + 20f, 40f, x - 26f, 70f, 200f + (x - 200f) * 0.4f, 100f) }; stroke(0xFFFF6A70.toInt(), 2.6f, 0.7f) { moveTo(x - 2f, -20f); cubicTo(x + 18f, 40f, x - 28f, 70f, 198f + (x - 200f) * 0.4f, 100f) } }
        } else {
            // The gate itself: two black horns with eyes.
            for (s in listOf(-1f, 1f)) { val x = 200f + s * 118f
                body(path { moveTo(x + s * 34f, hz + 36f); cubicTo(x + s * 56f, 190f, x + s * 40f, 90f, x - s * 40f, 40f); cubicTo(x + s * 2f, 96f, x + s * 4f, 180f, x - s * 20f, hz + 36f); close() }, 0xFF2E1A30.toInt(), Tex.ROCK, 0.8f, 100f, rimW = 3f)
                for (k in 0 until 4) { val y = 120f + k * 44f; val ex = x + s * (12f + k * 2f); val e = path { moveTo(ex - 12f, y); quadTo(ex, y - 11f, ex + 12f, y); quadTo(ex, y + 11f, ex - 12f, y); close() }; raw(e, 0xFFFFE0A0.toInt()); oval(ex, y, 4.6f, 5.6f, RED); oval(ex, y, 1.6f, 5f, 0xFF14020A.toInt()); strokeP(e, 0xFF14060E.toInt(), 1.6f); pulse(ex, y, 26f, RED, 0.5f, 0.6f, r(0.7f, 1.8f)) } }
        }
        for (i in 0 until 11) { val x = if (i % 2 == 0) r(-20f, 96f) else r(304f, 420f); spike(x, hz + 38f, r(20f, 36f), r(40f, 100f), r(-30f, 30f), DARK) }
        soft(200f, gy - 46f, 80f, 90f, 0xFF16040E.toInt(), 0.6f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 16f
        // Broken floors of a hundred palaces over the void.
        floor(top, 300f, 101) {
            sheet(if (v.mega) 0xFFB01838.toInt() else 0xFF8A1050.toInt()); veil(Tex.fog, 0f, 0f, 400f, 400f, if (v.mega) 0xFFFF7060.toInt() else 0xFFFF50A0.toInt(), 0.6f, 200f); veil(Tex.wisps, 0f, 0f, 400f, 400f, if (v.mega) 0xFFFFA080.toInt() else ACID, 0.3f, 200f)
            for (j in 0 until 5) for (i in 0 until 5) { val x = i * 80f + 40f; val y = j * 80f + 40f; if (rnd.nextFloat() < 0.13f) continue
                c.save(); c.translate(x + r(-3f, 3f), y + r(-3f, 3f)); c.rotate(r(-7f, 7f)); val w = r(33f, 38f); val p = poly(-w, -w + r(0f, 9f), -w * r(0f, 0.4f), -w, w, -w + r(0f, 6f), w - r(0f, 8f), w * 0.3f, w, w, -w + r(0f, 14f), w)
                c.translate(3f, 5f); raw(p, 0xFF10020A.toInt(), 0.7f); c.translate(-3f, -5f); body(p, if (v.mega) mix(0xFF5A2830.toInt(), 0xFF3E1A24.toInt(), r(0f, 1f)) else if ((i + j) % 2 == 0) 0xFF4E3A56.toInt() else 0xFF2A1A34.toInt(), null, lit = 0.15f, shade = 0.35f, rimW = 3f, rimA = 0.6f, ao = 0f); if (rnd.nextFloat() < 0.4f) strokeP(Ink.runePath(0f, 0f, w, rnd.nextInt(12)), if (v.mega) 0xFFFF6070.toInt() else RED, 2.4f, 0.5f); c.restore() }
            grain(Tex.ROCK, 0.6f)
        }
        settle(top, 0.55f, 0.68f, 0xFF10020A.toInt()); seam(top, 40f, 0.6f)
        slab(200f, gy, 88f, 20f, 44f, 0xFF44303E.toInt(), top = 0xFF5C4454.toInt(), crackCol = RED)
        for (i in 0 until 8) spike(120f + i * 23f, gy + 62f, 13f, r(16f, 34f), r(-20f, 20f), DARK)
        mark(v, 80f, 14f, 24f, if (v.mega) 0xFFFF3050.toInt() else v.accent)
        pulse(200f, H * 0.7f, 260f, RED, 0.2f, 0.6f, if (v.mega) 5f else 1.6f, ry = 180f)
    }

    override fun Ink.near(v: Look) {
        sunX = 200f; sunY = H * 0.4f
        for (s in listOf(-1f, 1f)) { tentacle(200f + s * 214f, H * 0.72f, s, H * 0.44f, v); tentacle(200f + s * 206f, H * 0.42f, s, H * 0.3f, v) }
        for (i in 0 until 7) { val l = i % 2 == 0; piece(if (l) r(8f, 66f) else r(334f, 392f), H * (0.08f + i * 0.075f), 46f, 44f, Move.BOB, r(5f, 10f), r(0.4f, 1.1f), 0.5f, 0.5f) { c.save(); c.translate(23f, 22f); c.rotate(r(-40f, 40f)); body(poly(-18f, -6f, -4f, -17f, 15f, -11f, 19f, 5f, 3f, 17f, -12f, 12f), 0xFF50364C.toInt(), Tex.ROCK, 0.8f, 50f); c.restore() } }
        for (q in arrayOf(floatArrayOf(66f, 0.72f, 46f), floatArrayOf(338f, 0.69f, 52f))) { val x = q[0]; val y = H * q[1]; for (i in 0 until 4) spike(x + (i - 1.5f) * 15f, y, 18f, q[2] * r(0.7f, 1.4f), (i - 1.5f) * 13f, 0xFF35202F.toInt()); skull(x, y - 4f, 11f, eyes = RED) }
        piece(320f, H * 0.03f, 46f, 60f, Move.LOOSE, 1f, phase = 2) { spike(23f, 4f, 30f, -50f, 0f, DARK) }
        piece(60f, H * 0.05f, 46f, 70f, Move.LOOSE, -1f, phase = 3) { spike(23f, 4f, 34f, -60f, 0f, DARK) }
        emit(Dot.CHIP, 20f, 380f, H * 0.5f, H, 0f, -260f, 1.4f, 1.8f, 0xFF7A5068.toInt(), 1.6f); emit(Dot.EMBER, 0f, 400f, H * 0.5f, H, 0f, -50f, 7f, 2f, 0xFFFF5080.toInt(), 3f, if (v.mega) 0xFFFFA060.toInt() else ACID)
    }

    private fun Ink.tentacle(x0: Float, y0: Float, s: Float, len: Float, v: Look) {
        val n = 22; val pts = Array(n + 1) { i -> val t = i / n.toFloat(); floatArrayOf(x0 - s * (44f * sin(t * 4.4f) + t * 24f), y0 - len * t) }
        val p = path { for (i in 0..n) { val w = 25f * (1f - i / (n + 1f)) + 1f; if (i == 0) moveTo(pts[0][0] + w, pts[0][1]) else lineTo(pts[i][0] + w, pts[i][1]) }; for (i in n downTo 0) { val w = 25f * (1f - i / (n + 1f)) + 1f; lineTo(pts[i][0] - w, pts[i][1]) }; close() }
        body(p, if (v.mega) 0xFF6E1E30.toInt() else 0xFF4A2450.toInt(), Tex.SCALE, 0.6f, 60f, rimW = 2.6f, ao = 0.2f)
        for (i in 1 until n step 2) { val w = 25f * (1f - i / (n + 1f)); oval(pts[i][0] - s * w * 0.45f, pts[i][1], w * 0.26f, w * 0.2f, 0xFFE07A9A.toInt(), 0.8f); oval(pts[i][0] - s * w * 0.45f, pts[i][1], w * 0.13f, w * 0.1f, 0xFF2A0816.toInt(), 0.9f) }
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 4) { spike(-6f + i * 26f, H + 26f, 44f, 120f - i * 22f, 14f - i * 4f, 0xFF1E0E1A.toInt()); spike(406f - i * 26f, H + 26f, 44f, 110f - i * 20f, -14f + i * 4f, 0xFF1E0E1A.toInt()) }
        for (i in 0 until 3) { spike(i * 26f, -30f, 40f, -(96f - i * 20f), 0f, 0xFF1E0E1A.toInt()); spike(400f - i * 26f, -30f, 40f, -(90f - i * 20f), 0f, 0xFF1E0E1A.toInt()) }
        emit(Dot.EMBER, 0f, 400f, H * 0.7f, H, 0f, -100f, 0.7f, 5f, RED, 5f)
    }
}
