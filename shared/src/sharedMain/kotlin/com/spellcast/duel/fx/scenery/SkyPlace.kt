package com.spellcast.duel.fx.scenery

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Sky Temple: white marble above the clouds in the golden hour. Floating islands with waterfalls
 * that end in the air, blue mosaics, and a garden that nobody has pruned for a thousand years.
 */
internal object SkyPlace : Scenery() {
    private const val MARBLE = 0xFFD8D0DC.toInt()
    private const val GOLD = 0xFFE0B050.toInt()

    override fun dusk(v: Look) = intArrayOf(0xFF3A78B8.toInt(), 0xFFF0C49A.toInt(), 0xFF3A5078.toInt())
    override fun Ink.air(v: Look) {
        sunX = 70f; sunY = 90f; sun = 0xFFFFE6B0.toInt(); hazeColor = 0xFFE8B8A4.toInt(); shadeK = 0.85f
        live?.let { it.anger = 0xFF3A2A80.toInt(); it.rubble = 0xFFD8CCC8.toInt() }
    }

    override fun Ink.sky(v: Look) {
        sky(-20f, hz + 40f, 0xFF1F5A9E.toInt(), 0xFF4A92C8.toInt(), 0xFF86A8C8.toInt(), 0xFFDCA88C.toInt(), 0xFFE89468.toInt()); rect(-60f, hz + 39f, 460f, H + 30f, 0xFFC890A0.toInt())
        glow(70f, 116f, 240f, 0xFFFF9C50.toInt(), 0.4f); glow(70f, 116f, 90f, 0xFFFFF0C0.toInt(), 1f); oval(70f, 116f, 22f, 22f, 0xFFFFFBE8.toInt())
        for (i in 0 until 9) cloud(r(-20f, 420f), 40f + i * 24f, r(120f, 230f), r(22f, 44f), mix(0xFFE8E4F4.toInt(), 0xFFFFC8A0.toInt(), i / 8f), 0.75f)
        pulse(70f, 116f, 150f, 0xFFFFE0A0.toInt(), 0.16f, 0.15f, 0.6f, react = 0f)
        fog(120f, 40f, 0xFFFFF0E0.toInt(), 0.3f, 4f)
        for (i in 0 until 5) ray(70f, 110f, 420f, 30f, -8f + i * -16f, 0xFFFFE8B0.toInt(), 0.09f, 3f)
    }

    private fun Ink.island(x: Float, y: Float, w: Float, h: Float, temple: Boolean) {
        val p = path { moveTo(x - w / 2, y); quadTo(x, y - h * 0.1f, x + w / 2, y); lineTo(x + w * 0.38f, y + h * 0.3f); lineTo(x + w * 0.2f, y + h * 0.42f); lineTo(x + w * 0.09f, y + h * 0.82f); lineTo(x - w * 0.02f, y + h); lineTo(x - w * 0.12f, y + h * 0.6f); lineTo(x - w * 0.3f, y + h * 0.4f); close() }
        body(p, 0xFF9A7E84.toInt(), Tex.ROCK, 0.8f, 80f, rimW = 1.8f)
        for (i in 0 until 6) { val a = x + (i - 2.5f) * w * 0.14f; raw(poly(a, y + h * 0.12f, a + w * 0.07f, y + h * 0.1f, a + w * 0.02f + (x - a) * 0.4f, y + h * r(0.5f, 0.8f)), dark(air(0xFF7A5E6A.toInt()), 0.2f), 0.45f) }
        capping(p, 0xFF7FB060.toInt(), y + h * 0.08f, h * 0.12f)
        if (temple) { val b = y - h * 0.02f; val tw = w * 0.5f; val th = w * 0.34f
            for (i in 0..4) column(x - tw / 2 + tw * i / 4f, b, b - th, w * 0.024f, MARBLE, flutes = 1)
            body(poly(x - tw * 0.62f, b - th, x, b - th * 1.5f, x + tw * 0.62f, b - th), MARBLE, Tex.PLASTER, 0.4f, 50f, rimW = 1.2f, ao = 0f); body(path { addRect(x - tw * 0.62f, b - th, x + tw * 0.62f, b - th * 0.86f, Path.Direction.CW) }, light(MARBLE, 0.2f), null, rimW = 0.8f, ao = 0f); ball(x, b - th * 1.18f, w * 0.03f, GOLD)
        } else for (i in 0 until 5) leaves(x + r(-0.36f, 0.36f) * w, y - h * 0.08f, w * r(0.05f, 0.1f), 0xFF6E9E54.toInt())
    }

    override fun Ink.far(v: Look) {
        haze = 0.42f
        fun float(x: Float, y: Float, w: Float, h: Float, temple: Boolean) = piece(x, y, w * 1.2f, h + w * 0.6f, Move.BOB, 3f, 0.5f, 0.5f, 0.4f) { island(w * 0.6f, w * 0.55f, w, h, temple) }
        float(324f, 118f, 110f, 84f, true); float(120f, 74f, 56f, 44f, false); float(250f, 60f, 38f, 30f, false)
        flow(path { addRect(296f, 128f, 304f, 236f, Path.Direction.CW) }, 296f, 128f, 304f, 236f, Tex.streaks, 0xFFFFFFFF.toInt(), 0.65f, 40f, 0f, 90f, 2.4f)
        pulse(300f, 232f, 26f, 0xFFFFFFFF.toInt(), 0.5f, 0.2f, 2f, react = 0f)
        haze = 0.2f
        for (i in 0 until 9) cloud(-10f + i * 54f, hz + 10f + r(-12f, 10f), 130f, 56f, 0xFFF0D4D8.toInt(), 0.95f)
        fog(hz - 16f, 40f, 0xFFFFE4D4.toInt(), 0.6f, 9f)
        for (i in 0 until 3) piece(0f, 90f + i * 13f, 16f, 8f, Move.CROSS, 300f + i * 20f, 2.8f, flap = true) { stroke(0xFFFFFFFF.toInt(), 1.6f) { moveTo(1f, 2f); quadTo(5f, 1f, 8f, 6f); quadTo(11f, 1f, 15f, 2f) } }
    }

    override fun Ink.mid(v: Look) {
        haze = 0.1f
        // A round temple without its roof: columns, a broken ring, a golden sun disc.
        for (s in listOf(-1f, 1f)) {
            column(200f + s * 104f, hz + 8f, 96f, 11f, MARBLE, Tex.PLASTER, 6, band = GOLD)
            column(200f + s * 158f, hz + 12f, if (s > 0) 172f else 90f, 13f, MARBLE, Tex.PLASTER, 6, broken = s > 0, band = GOLD)
        }
        body(poly(20f, 74f, 118f, 82f, 126f, 100f, 26f, 94f), MARBLE, Tex.PLASTER, 0.5f, 70f, ao = 0.2f); body(poly(14f, 66f, 122f, 76f, 118f, 84f, 20f, 76f), light(MARBLE, 0.3f), Tex.PLASTER, 0.4f, 70f, ao = 0f)
        body(poly(284f, 84f, 330f, 80f, 336f, 90f, 328f, 98f, 320f, 92f, 312f, 101f, 282f, 100f), MARBLE, Tex.PLASTER, 0.5f, 70f, ao = 0.2f)
        for (i in 0 until 20) { val x = if (i % 2 == 0) r(10f, 120f) else r(284f, 330f); val y = if (x < 200) 92f + r(0f, 12f) else 94f + r(0f, 8f); leaves(x, y, r(4f, 8f), 0xFF6A9A50.toInt()) }
        for (x in floatArrayOf(52f, 74f, 312f)) piece(x, 98f, 16f, 60f, Move.SWAY, 3f, 0.9f) { for (k in 0 until 9) { leaves(8f + r(-2f, 2f), 4f + k * 6f, 3.8f - k * 0.2f, if (k % 3 == 2) 0xFFE8A0C0.toInt() else 0xFF5E9048.toInt()) } }
        val wall = path { addRect(-40f, hz - 14f, 440f, hz + 28f, Path.Direction.CW) }
        body(wall, MARBLE, Tex.PLASTER, 0.6f, 110f); body(path { addRect(-40f, hz - 20f, 440f, hz - 12f, Path.Direction.CW) }, light(MARBLE, 0.3f), Tex.PLASTER, 0.4f, 90f, ao = 0f)
        for (i in 0 until 22) { val x = -30f + i * 22f; body(path { moveTo(x - 4f, hz - 12f); cubicTo(x - 9f, hz, x - 7f, hz + 10f, x - 4f, hz + 20f); lineTo(x + 4f, hz + 20f); cubicTo(x + 7f, hz + 10f, x + 9f, hz, x + 4f, hz - 12f); close() }, light(MARBLE, 0.1f), Tex.PLASTER, 0.4f, 40f, rimW = 1f) }
        soft(200f, gy - 50f, 94f, 104f, 0xFF2C3E70.toInt(), 0.62f)
        fog(hz + 14f, 24f, 0xFFFFE8DC.toInt(), 0.4f, -9f)
    }

    override fun Ink.ground(v: Look) {
        val top = hz + 12f
        floor(top, 280f, 51) {
            rect(0f, 0f, 400f, 400f, 0xFF6A7298.toInt())
            for (j in 0 until 4) for (i in 0 until 4) { val x = i * 100f; val y = j * 100f; val d = (i + j) % 2 == 0
                body(path { addRect(x + 1f, y + 1f, x + 99f, y + 99f, Path.Direction.CW) }, if (d) 0xFF8E94B8.toInt() else 0xFF55628E.toInt(), null, lit = 0.15f, shade = 0.12f, rimW = 2f, rimA = 0.4f, ao = 0f)
                if (!d) { flat(path { for (k in 0 until 16) { val a = 6.2832f * k / 16f; val q = if (k % 2 == 0) 40f else 17f; if (k == 0) moveTo(x + 50f + cos(a) * q, y + 50f + sin(a) * q) else lineTo(x + 50f + cos(a) * q, y + 50f + sin(a) * q) }; close() }, 0xFFB8965A.toInt()); oval(x + 50f, y + 50f, 12f, 12f, 0xFF3E4C78.toInt()) }
                else { line.shader = null; line.strokeWidth = 3f; line.color = 0xFFB8965A.toInt(); c.drawCircle(x + 50f, y + 50f, 38f, line); oval(x + 50f, y + 50f, 9f, 9f, 0xFF55628E.toInt()) } }
            for (i in 0 until 8) { var x = r(0f, 400f); var y = r(0f, 400f); stroke(0xFF2E365A.toInt(), 1.6f, 0.7f) { moveTo(x, y); repeat(6) { x += r(-18f, 18f); y += r(-4f, 20f); lineTo(x, y) } } }
            texture(path { addRect(0f, 0f, 400f, 400f, Path.Direction.CW) }, Tex.PLASTER, 0.6f, 200f)
        }
        settle(top, 0.5f, 0.55f, 0xFF1A2444.toInt())
        // Long shadows of the columns, and the sun between them.
        c.save(); c.clipRect(-40f, top, 440f, H + 20f)
        for (i in 0 until 4) { val x = 20f + i * 70f; raw(poly(x, top, x + 12f, top, x + 190f + i * 20f, H * 0.8f, x + 130f + i * 20f, H * 0.8f), 0xFFFFD090.toInt(), 0.1f) }
        c.restore()
        dais(200f, gy, 84f, 19f, 3, 13f, 0xFFC4BCD0.toInt(), Tex.PLASTER, GOLD)
        for (s in listOf(-1f, 1f)) { val x = 200f + s * 112f; val y = gy + 64f; contact(x, y, 20f); body(path { moveTo(x - 9f, y); quadTo(x - 5f, y - 16f, x - 18f, y - 34f); lineTo(x + 18f, y - 34f); quadTo(x + 5f, y - 16f, x + 9f, y); close() }, MARBLE, Tex.PLASTER, 0.5f, 50f); for (k in 0 until 9) leaves(x + r(-17f, 17f), y - 38f - r(0f, 16f), r(6f, 10f), if (k % 3 == 0) 0xFFF0A0B8.toInt() else 0xFF5E9450.toInt()) }
        fog(hz + 50f, 28f, 0xFFFFE8DC.toInt(), 0.2f, 12f)
    }

    override fun Ink.near(v: Look) {
        column(398f, H * 0.62f, -20f, 30f, 0xFFA8A0B8.toInt(), Tex.PLASTER, 8, band = GOLD); column(2f, H * 0.7f, -20f, 33f, 0xFF9C96B4.toInt(), Tex.PLASTER, 8, band = GOLD)
        for (i in 0 until 16) { val y = i * H * 0.034f; leaves(30f + sin(i * 0.9f) * 9f, y, r(8f, 13f), 0xFF4E8246.toInt()); if (i % 3 == 0) leaves(38f + sin(i * 0.9f) * 9f, y + 6f, 5f, 0xFFF0A8C0.toInt()) }
        for (i in 0 until 10) leaves(372f + sin(i * 0.8f) * 8f, i * H * 0.03f, r(8f, 12f), 0xFF4E8246.toInt())
        // A winged guardian who lost a wing, and the fountain.
        val x = 340f; val y = H * 0.7f
        statue(x, y, 150f, 0xFFB4ACC4.toInt())
        for (k in 0 until 7) body(path { moveTo(x - 20f, y - 100f + k * 3f); quadTo(x - 50f - k * 2f, y - 150f + k * 14f, x - 62f + k * 4f, y - 170f + k * 24f); quadTo(x - 30f, y - 120f + k * 14f, x - 16f, y - 88f + k * 3f); close() }, 0xFFC8C0D4.toInt(), Tex.PLASTER, 0.4f, 40f, rimW = 1f, ao = 0f)
        val fx = 62f; val fy = H * 0.66f
        contact(fx, fy + 6f, 56f); body(path { moveTo(fx - 52f, fy - 26f); quadTo(fx - 40f, fy + 4f, fx, fy + 8f); quadTo(fx + 40f, fy + 4f, fx + 52f, fy - 26f); close() }, 0xFFB8B0C8.toInt(), Tex.PLASTER, 0.5f, 80f); body(path { addOval(RectF(fx - 54f, fy - 36f, fx + 54f, fy - 16f), Path.Direction.CW) }, 0xFFD4CCDC.toInt(), Tex.PLASTER, 0.4f, 60f, ao = 0f)
        oval(fx, fy - 26f, 46f, 7f, 0xFF3E9AC8.toInt()); flow(path { addOval(RectF(fx - 46f, fy - 33f, fx + 46f, fy - 19f), Path.Direction.CW) }, 0f, 0f, 0f, 0f, Tex.caustics, 0xFFFFFFFF.toInt(), 0.6f, 60f, 5f, 3f, 0.4f)
        column(fx, fy - 26f, fy - 74f, 6f, 0xFFC8C0D4.toInt(), Tex.PLASTER, 2); body(path { moveTo(fx - 22f, fy - 80f); quadTo(fx, fy - 62f, fx + 22f, fy - 80f); close() }, 0xFFC8C0D4.toInt(), Tex.PLASTER, 0.4f, 40f)
        for (k in listOf(-1f, 1f)) flow(path { moveTo(fx + k * 18f, fy - 78f); quadTo(fx + k * 32f, fy - 70f, fx + k * 34f, fy - 26f); lineTo(fx + k * 28f, fy - 26f); quadTo(fx + k * 27f, fy - 66f, fx + k * 16f, fy - 76f); close() }, 0f, 0f, 0f, 0f, Tex.streaks, 0xFFE8FBFF.toInt(), 0.85f, 30f, 0f, 70f, 2f)
        ray(-20f, 20f, H * 0.9f, 80f, 28f, 0xFFFFE0A0.toInt(), 0.14f); ray(-20f, -30f, H * 0.95f, 60f, 42f, 0xFFFFE0A0.toInt(), 0.12f)
        emit(Dot.LEAF, -20f, 300f, -20f, 100f, 26f, 26f, 2.2f, 3.6f, 0xFFF8B8CC.toInt(), 12f, 0xFFFFE0E8.toInt())
        emit(Dot.GLOW, 0f, 400f, H * 0.2f, H, 6f, -6f, 4f, 1.8f, 0xFFFFE8B0.toInt(), 7f)
    }

    override fun Ink.front(v: Look) {
        for (i in 0 until 12) { val l = i % 2 == 0; val x = if (l) r(-26f, 54f) else r(350f, 426f); leaves(x, H - r(-14f, 40f), r(18f, 32f), if (i % 5 == 0) 0xFFB86A8A.toInt() else 0xFF2E5438.toInt()) }
        for (i in 0 until 8) leaves(if (i % 2 == 0) r(-20f, 60f) else r(340f, 420f), r(-20f, 14f), r(14f, 24f), 0xFF345C3C.toInt())
        emit(Dot.LEAF, -20f, 200f, -20f, 0f, 60f, 90f, 0.25f, 10f, 0xFFE898B4.toInt(), 9f)
        cloud(200f, H + 30f, 440f, 50f, 0xFFB8A4B8.toInt(), 0.35f)
    }
}
