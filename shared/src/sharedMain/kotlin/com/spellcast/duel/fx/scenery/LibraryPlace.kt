package com.spellcast.duel.fx.scenery

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Ancient Library: a hall of shelves without an end, under a great round window in the late
 * afternoon. Ladders, green lamps, a globe, and books that put themselves back.
 */
internal object LibraryPlace : Scenery() {
    private const val WOOD = 0xFF7A4A28.toInt()
    private const val BRASS = 0xFFD0A050.toInt()
    private val COVERS = intArrayOf(0xFF7E2A22.toInt(), 0xFF2E4E3E.toInt(), 0xFF2A3E66.toInt(), 0xFF8A6A2C.toInt(), 0xFF5A2E4E.toInt(), 0xFF4A3424.toInt(), 0xFF97572A.toInt(), 0xFF3E5E62.toInt())

    override fun dusk(v: Look) = intArrayOf(0xFF3A1E0C.toInt(), 0xFF8A5422.toInt(), 0xFF1E0F08.toInt())
    override fun Ink.air(v: Look) {
        sunX = 200f; sunY = 20f; sun = 0xFFFFD890.toInt(); hazeColor = 0xFFC88844.toInt()
        live?.let { it.anger = 0xFFC02818.toInt(); it.rubble = 0xFF8A6844.toInt() }
    }

    override fun Ink.sky(v: Look) {
        sky(-20f, hz + 40f, 0xFF4A260E.toInt(), 0xFF8A4E1E.toInt(), 0xFFD0883C.toInt(), 0xFFF0BC6A.toInt()); rect(-60f, hz + 39f, 460f, H + 30f, 0xFF3A2010.toInt())
        haze = 0.42f
        // The end wall: shelves up to the vault.
        for (i in 0 until 6) { val x = 30f + i * 68f; shelf(x, hz + 30f, 64f, 330f, 17, 6) }
        glow(200f, 96f, 190f, 0xFFFFC868.toInt(), 0.5f)
        rose(200f, 98f, 74f)
        haze = 0.3f
        for (s in listOf(-1f, 1f)) stroke(WOOD, 12f) { moveTo(200f + s * 206f, 160f); quadTo(200f + s * 190f, 10f, 200f, -30f) }
        fog(190f, 70f, 0xFFFFD080.toInt(), 0.2f, 4f, lit = true)
    }

    /** The round window: twelve petals of colored glass. */
    private fun Ink.rose(x: Float, y: Float, rad: Float) {
        val glass = intArrayOf(0xFFFFD36A.toInt(), 0xFFFF9A4A.toInt(), 0xFFE86A4A.toInt(), 0xFFFFE9A8.toInt(), 0xFF7FC0A8.toInt(), 0xFFFFC05A.toInt())
        glow(x, y, rad * 1.7f, 0xFFFFE0A0.toInt(), 0.8f)
        body(path { addCircle(x, y, rad * 1.14f, Path.Direction.CW) }, 0xFF9A6A3C.toInt(), Tex.STONE, 0.6f, 60f, rimW = 2.4f, ao = 0f)
        raw(path { addCircle(x, y, rad, Path.Direction.CW) }, 0xFFFFE6A0.toInt())
        for (i in 0 until 12) { val a = 6.2832f * i / 12f; c.save(); c.translate(x, y); c.rotate(a * 57.3f)
            val p = path { moveTo(0f, -rad * 0.3f); cubicTo(rad * 0.3f, -rad * 0.5f, rad * 0.24f, -rad * 0.98f, 0f, -rad * 0.98f); cubicTo(-rad * 0.24f, -rad * 0.98f, -rad * 0.3f, -rad * 0.5f, 0f, -rad * 0.3f); close() }
            raw(p, glass[i % 6], 0.85f); line.shader = null; line.color = 0xFF4A2810.toInt(); line.strokeWidth = 2.6f; c.drawPath(p, line)
            line.strokeWidth = 1f; c.drawCircle(0f, -rad * 0.72f, rad * 0.1f, line); c.restore() }
        raw(path { addCircle(x, y, rad * 0.27f, Path.Direction.CW) }, 0xFFFFF6D8.toInt()); line.strokeWidth = 3f; line.color = 0xFF4A2810.toInt(); c.drawCircle(x, y, rad * 0.27f, line); c.drawCircle(x, y, rad, line)
        rune(x, y, rad * 0.26f, 0xFFFF9A30.toInt(), 0.8f, 9, 0f)
        pulse(x, y, rad * 2f, 0xFFFFC870.toInt(), 0.26f, 0.2f, 0.5f, react = 0.3f)
    }

    /** A bookcase seen from the front. */
    private fun Ink.shelf(x: Float, base: Float, w: Float, h: Float, rows: Int, per: Int, wood: Int = WOOD) {
        body(path { addRect(x - w / 2, base - h, x + w / 2, base, Path.Direction.CW) }, dark(wood, 0.45f), Tex.WOOD, 0.4f, 80f, ao = 0.2f)
        val rh = h / rows
        for (j in 0 until rows) { val y = base - j * rh
            var bx = x - w / 2 + 2.5f
            while (bx < x + w / 2 - 3f) { val bw = w / per * r(0.35f, 0.75f); val bh = rh * r(0.6f, 0.84f); if (rnd.nextFloat() > 0.08f) { val col = COVERS[rnd.nextInt(COVERS.size)]; val tp = y - bh - rh * 0.08f; rect(bx, tp, bx + bw - 0.5f, y - rh * 0.08f, col); rect(bx, tp, bx + bw * 0.3f, y - rh * 0.08f, light(col, 0.3f), 0.5f); rect(bx, tp + bh * 0.2f, bx + bw - 0.5f, tp + bh * 0.27f, BRASS, 0.7f) }; bx += bw }
            rect(x - w / 2, y - rh * 0.09f, x + w / 2, y, light(wood, 0.1f)); rect(x - w / 2, y - rh * 0.09f, x + w / 2, y - rh * 0.065f, sun, 0.5f)
            fill.color = -1; fill.shader = android.graphics.LinearGradient(0f, y - rh, 0f, y - rh * 0.55f, fade(0xFF100602.toInt(), 0.65f * (1f - haze)), 0, android.graphics.Shader.TileMode.CLAMP); c.drawRect(x - w / 2, y - rh, x + w / 2, y - rh * 0.5f, fill); fill.shader = null }
        for (s in listOf(-1f, 1f)) rod(x + s * w / 2, base - h, x + s * w / 2, base, 5f, light(wood, 0.08f))
    }

    /** Shelves along a side wall, seen in perspective. */
    private fun Ink.stacks(w: Ink.Wall, rows: Int, cols: Int, wood: Int, nearDark: Float) {
        flat(w.quad(0f, 0f, 1f, 1f), dark(wood, 0.72f))
        for (j in 0 until rows) for (i in 0 until cols) {
            var s = (i + 0.06f) / cols; val end = (i + 0.95f) / cols; val t1 = (j + 0.93f) / rows
            while (s < end) {
                val dw = 1f / cols * r(0.05f, 0.11f); val hh = r(0.55f, 0.82f)
                if (rnd.nextFloat() > 0.07f) { val col = dark(COVERS[rnd.nextInt(COVERS.size)], nearDark * r(0.5f, 1.2f)); val t0 = (j + 0.93f - hh) / rows
                    flat(w.quad(s, t0, minOf(end, s + dw * 0.93f), t1), col); flat(w.quad(s, t0, minOf(end, s + dw * 0.35f), t1), light(col, 0.22f), 0.7f)
                    flat(w.quad(s, t0 + 0.12f / rows, minOf(end, s + dw * 0.93f), t0 + 0.17f / rows), BRASS, 0.6f) }
                s += dw
            }
        }
        for (j in 0..rows) { flat(w.quad(0f, (j - 0.07f) / rows, 1f, (j + 0.02f) / rows), light(wood, 0.05f)); val a = w.p(0f, (j - 0.07f) / rows); val b = w.p(1f, (j - 0.07f) / rows); stroke(sun, 0.9f, 0.45f) { moveTo(a[0], a[1]); lineTo(b[0], b[1]) } }
        for (i in 0..cols) { val a = w.p(i / cols.toFloat(), 0f); val b = w.p(i / cols.toFloat(), 1f); rod(a[0], a[1], b[0], b[1], w.scale(i / cols.toFloat()) * 0.012f + 1.6f, wood) }
        texture(w.quad(0f, 0f, 1f, 1f), Tex.WOOD, 0.25f, 120f)
    }

    override fun Ink.far(v: Look) {
        haze = 0.34f
        for (s in listOf(-1f, 1f)) {
            stacks(Wall(200f + s * 216f, -140f, hz + 60f, 200f + s * 106f, -10f, hz + 24f), 15, 4, WOOD, 0f)
            // The gallery half way up.
            val a = 200f + s * 216f; val b = 200f + s * 100f
            body(poly(a, 96f, b, 122f, b, 128f, a, 106f), light(WOOD, 0.1f), Tex.WOOD, 0.5f, 60f, rimW = 1.6f, ao = 0f)
            for (i in 0..12) { val t = i / 12f; val x = a + (b - a) * t; val yb = 96f + 26f * t; rod(x, yb - 22f + 7f * t, x, yb, 1.8f, BRASS) }
            rod(a, 74f, b, 107f, 3f, BRASS)
        }
        ray(188f, 60f, 420f, 60f, 16f, 0xFFFFDC94.toInt(), 0.42f, 1f); ray(212f, 60f, 430f, 60f, -14f, 0xFFFFDC94.toInt(), 0.42f, 1f); ray(200f, 60f, 380f, 46f, 1f, 0xFFFFE8B0.toInt(), 0.3f, 1f)
        fog(hz - 4f, 40f, 0xFFFFC878.toInt(), 0.3f, 6f)
        piece(0f, 150f, 26f, 18f, Move.CROSS, 260f, 2.2f, flap = true) { flying(13f, 10f, 11f) }
        piece(0f, 64f, 20f, 14f, Move.CROSS, 380f, -1.7f, flap = true) { flying(10f, 8f, 8f) }
    }

    private fun Ink.flying(x: Float, y: Float, s: Float) {
        for (k in listOf(-1f, 1f)) { raw(path { moveTo(x, y + s * 0.4f); quadTo(x + k * s * 0.5f, y - s * 0.4f, x + k * s * 1.1f, y - s * 0.1f); lineTo(x + k * s * 1.1f, y + s * 0.1f); quadTo(x + k * s * 0.5f, y - s * 0.1f, x, y + s * 0.65f); close() }, 0xFF7E2A22.toInt())
            raw(path { moveTo(x, y + s * 0.3f); quadTo(x + k * s * 0.5f, y - s * 0.55f, x + k * s, y - s * 0.28f); lineTo(x + k * s, y - s * 0.06f); quadTo(x + k * s * 0.5f, y - s * 0.25f, x, y + s * 0.45f); close() }, if (k < 0) 0xFFFFF0CC.toInt() else 0xFFE4CD9A.toInt()) }
    }

    override fun Ink.mid(v: Look) {
        haze = 0.12f
        // Reading desks with green lamps, a spiral stair, the librarian's clock.
        val x = 82f
        for (i in 0 until 17) { val a = i * 0.62f; val y = hz + 22f - i * 13f; val dx = cos(a) * 30f; body(poly(x, y - 2f, x + dx, y - 5f + sin(a) * 5f, x + dx, y + sin(a) * 5f, x, y + 3f), if (sin(a) > 0) light(WOOD, 0.15f) else dark(WOOD, 0.2f), Tex.WOOD, 0.4f, 40f, rimW = 1.2f, ao = 0f); rod(x + dx, y - 5f + sin(a) * 5f, x + dx, y - 24f + sin(a) * 5f, 1.6f, BRASS) }
        rod(x, -10f, x, hz + 30f, 7f, BRASS)
        val cx = 318f
        body(path { addRect(cx - 22f, hz - 110f, cx + 22f, hz + 30f, Path.Direction.CW) }, WOOD, Tex.WOOD, 0.7f, 80f)
        body(poly(cx - 28f, hz - 108f, cx, hz - 138f, cx + 28f, hz - 108f), light(WOOD, 0.1f), Tex.WOOD, 0.6f, 60f, ao = 0f)
        ball(cx, hz - 86f, 17f, BRASS); raw(path { addCircle(cx, hz - 86f, 14f, Path.Direction.CW) }, 0xFFFFF0C8.toInt()); for (i in 0 until 12) { val a = 6.2832f * i / 12f; rod(cx + cos(a) * 10.5f, hz - 86f + sin(a) * 10.5f, cx + cos(a) * 12.5f, hz - 86f + sin(a) * 12.5f, 1f, 0xFF3A2010.toInt()) }
        rod(cx, hz - 86f, cx + 5f, hz - 93f, 1.6f, 0xFF2A1408.toInt()); rod(cx, hz - 86f, cx - 2f, hz - 97f, 1.2f, 0xFF2A1408.toInt())
        rect(cx - 13f, hz - 60f, cx + 13f, hz + 10f, 0xFF1E0E06.toInt()); piece(cx, hz - 58f, 20f, 62f, Move.SWAY, 9f, 2.4f) { rod(10f, 0f, 10f, 46f, 1.6f, BRASS); ball(10f, 50f, 7f, BRASS) }
        val parapet = path { addRect(-40f, hz - 6f, 440f, hz + 30f, Path.Direction.CW) }
        body(parapet, WOOD, Tex.WOOD, 0.7f, 90f, rot = 90f); body(path { addRect(-40f, hz - 11f, 440f, hz - 4f, Path.Direction.CW) }, light(WOOD, 0.15f), Tex.WOOD, 0.5f, 90f, ao = 0f, rot = 90f)
        for (i in 0 until 14) { val px = -10f + i * 32f; body(path { addRect(px - 12f, hz, px + 12f, hz + 24f, Path.Direction.CW) }, dark(WOOD, 0.18f), Tex.WOOD, 0.5f, 50f, rimW = 1.2f) }
        soft(200f, gy - 50f, 90f, 96f, 0xFF3A1C0A.toInt(), 0.62f)
        for (q in arrayOf(floatArrayOf(122f, 6f, 24f), floatArrayOf(284f, 4f, 20f), floatArrayOf(362f, 5f, 24f))) books(q[0], hz - 10f, q[2], q[1].toInt(), COVERS)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 12f
        floor(top, 250f, 31) {
            // Herringbone parquet.
            rect(0f, 0f, 400f, 400f, 0xFF3A2010.toInt())
            for (j in -2 until 12) for (i in -1 until 9) for (k in 0..1) { val x = i * 50f; val y = j * 40f + (if (k == 1) 20f else 0f); val col = mix(0xFF7C4C28.toInt(), 0xFF5C3418.toInt(), ((i.mod(8) * 7 + j.mod(10) * 13 + k * 5) % 10) / 10f)
                val p = if (k == 0) poly(x, y + 25f, x + 25f, y, x + 25f, y + 38f, x, y + 63f) else poly(x + 25f, y - 20f, x + 50f, y + 5f, x + 50f, y + 43f, x + 25f, y + 18f); flat(p, col); strokeP(p, 0xFF22100A.toInt(), 1.2f, 0.7f) }
            texture(path { addRect(0f, 0f, 400f, 400f, Path.Direction.CW) }, Tex.WOOD, 0.45f, 133.33f)
        }
        // Colored light from the window lies on the floor.
        for (i in 0 until 7) glow(200f + (i - 3) * 22f, H * 0.5f + (i % 2) * 24f, 34f, intArrayOf(0xFFFFC050.toInt(), 0xFFFF8040.toInt(), 0xFF7FC0A0.toInt())[i % 3], 0.13f, 16f)
        settle(top, 0.78f, 0.55f)
        // The round rug under the player.
        val ry = H * 0.845f
        for ((i, q) in listOf(1f to 0xFF5A1A1A.toInt(), 0.93f to BRASS, 0.9f to 0xFF7A2420.toInt(), 0.72f to BRASS, 0.7f to 0xFF3E1414.toInt()).withIndex()) { val p = path { addOval(RectF(200f - 176f * q.first, ry - 58f * q.first, 200f + 176f * q.first, ry + 58f * q.first), Path.Direction.CW) }; flat(p, dark(q.second, 0.3f)); if (i == 4 || i == 2) texture(p, Tex.CLOTH, 0.4f, 60f, 0.4f) }
        for (i in 0 until 24) { val a = 6.2832f * i / 24f; flat(path { addOval(RectF(200f + cos(a) * 143f - 8f, ry + sin(a) * 47f - 3f, 200f + cos(a) * 143f + 8f, ry + sin(a) * 47f + 3f), Path.Direction.CW) }, dark(BRASS, 0.35f)) }
        glow(60f, H * 0.56f, 110f, 0xFFFFB050.toInt(), 0.34f, 40f); glow(344f, H * 0.6f, 110f, 0xFFFFB050.toInt(), 0.34f, 40f)
        dais(200f, gy, 82f, 18f, 3, 13f, 0xFF8A5830.toInt(), Tex.WOOD, BRASS)
        for ((i, x) in floatArrayOf(96f, 304f).withIndex()) { books(x, gy + 66f, 30f, 7 + i * 2, COVERS); candle(x, gy + 66f - (7 + i * 2) * 5.4f, 6f, 13f); flame(x, gy + 53f - (7 + i * 2) * 5.4f, 6f) }
        emit(Dot.PAGE, 130f, 270f, hz, H * 0.7f, 8f, -14f, 0.5f, 6f, 0xFFF4E4BC.toInt(), 6f)
    }

    override fun Ink.near(v: Look) {
        for (s in listOf(-1f, 1f)) {
            stacks(Wall(200f + s * 270f, -220f, H * 0.86f, 200f + s * 150f, -30f, H * 0.52f), 12, 4, 0xFF5E3719.toInt(), 0.42f)
            val e = 200f + s * 150f
            column(e, H * 0.52f, -30f, 8f, 0xFF6E4220.toInt(), Tex.WOOD, 3, band = BRASS)
        }
        // A ladder on its rail.
        rod(24f, H * 0.7f, 60f, H * 0.1f, 5f, 0xFF9A6838.toInt()); rod(48f, H * 0.715f, 76f, H * 0.1f, 5f, 0xFF9A6838.toInt())
        for (i in 0 until 13) { val t = i / 13f + 0.03f; rod(24f + 36f * t, H * (0.7f - 0.6f * t), 48f + 28f * t, H * (0.715f - 0.615f * t), 3.6f, 0xFFB07C48.toInt()) }
        // The reading table with its lamp.
        val x = 352f; val y = H * 0.7f
        contact(x, y + 6f, 60f); for (k in listOf(-1f, 1f)) rod(x + k * 36f, y - 44f, x + k * 40f, y + 4f, 7f, 0xFF6E4220.toInt())
        body(poly(x - 58f, y - 42f, x - 44f, y - 58f, x + 70f, y - 58f, x + 70f, y - 42f), 0xFF9A6236.toInt(), Tex.WOOD, 0.7f, 70f, rot = 90f); body(path { addRect(x - 58f, y - 42f, x + 70f, y - 34f, Path.Direction.CW) }, 0xFF7A4A26.toInt(), Tex.WOOD, 0.6f, 70f, rot = 90f, ao = 0f)
        flat(path { moveTo(x - 38f, y - 47f); quadTo(x - 24f, y - 56f, x - 12f, y - 50f); quadTo(x, y - 56f, x + 14f, y - 47f); lineTo(x + 14f, y - 44f); quadTo(x, y - 50f, x - 12f, y - 45f); quadTo(x - 26f, y - 50f, x - 38f, y - 44f); close() }, 0xFFF4E2B4.toInt())
        rod(x + 32f, y - 54f, x + 32f, y - 84f, 3f, BRASS); body(path { moveTo(x + 14f, y - 82f); quadTo(x + 18f, y - 100f, x + 32f, y - 100f); quadTo(x + 46f, y - 100f, x + 50f, y - 82f); close() }, 0xFF2E8A5A.toInt(), null, lit = 0.6f, rimW = 1.6f, ao = 0f); oval(x + 32f, y - 82f, 17f, 3f, 0xFFFFF2B0.toInt()); pulse(x + 30f, y - 72f, 80f, 0xFFFFC860.toInt(), 0.6f, 0.12f, 1.3f)
        books(66f, H * 0.735f, 46f, 6, COVERS); books(100f, H * 0.75f, 34f, 3, COVERS)
        lantern(40f, H * 0.3f, 13f, 0xFFFFB450.toInt(), BRASS); lantern(364f, H * 0.24f, 13f, 0xFFFFB450.toInt(), BRASS)
        for (q in arrayOf(floatArrayOf(88f, 206f), floatArrayOf(318f, 262f), floatArrayOf(70f, 420f))) piece(q[0], q[1], 34f, 24f, Move.BOB, 7f, r(0.7f, 1.2f), 0.5f, 0.5f, flap = true) { flying(17f, 13f, 14f) }
        ray(214f, -10f, H * 0.8f, 80f, -12f, 0xFFFFD890.toInt(), 0.16f); ray(180f, -10f, H * 0.8f, 80f, 14f, 0xFFFFD890.toInt(), 0.16f)
        emit(Dot.GLOW, 60f, 340f, H * 0.1f, H * 0.8f, 3f, -3f, 12f, 1.3f, 0xFFFFE6A8.toInt(), 6f)
        emit(Dot.PAGE, 0f, 400f, -20f, -10f, 10f, 26f, 0.35f, 7f, 0xFFF4E4BC.toInt(), 16f)
    }

    override fun Ink.front(v: Look) {
        books(16f, H + 10f, 120f, 5, COVERS); candle(34f, H - 96f, 20f, 36f); flame(34f, H - 134f, 20f)
        // An open book, too near to read.
        body(path { moveTo(290f, H + 20f); quadTo(330f, H - 46f, 372f, H - 14f); quadTo(400f, H - 52f, 440f, H - 24f); lineTo(440f, H + 24f); close() }, 0xFF7E6440.toInt(), Tex.PLASTER, 0.4f)
        emit(Dot.PAGE, 0f, 400f, -20f, -10f, 16f, 60f, 0.1f, 22f, 0xFFD8C08A.toInt(), 14f)
    }
}
