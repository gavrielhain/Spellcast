package com.spellcast.duel.fx

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.spellcast.duel.game.Element
import com.spellcast.duel.game.GraphicsQuality
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The flight of every spell, by element: a layered body (textured core, glow, hot center), a
 * trail that follows the real path of the shot, secondary bits (embers, glints, leaves, runes) and
 * an anamorphic flare. Each element has its own identity, so a shot is recognizable whatever
 * color the player gave it.
 *
 * Call [track] for every live shot once per update and [sweep] after; draw with [under] (trail and
 * body, below the hand-drawn shot) and [over] (hot core and flare, above it).
 */
class SpellArt(private val density: Float) {
    var quality: GraphicsQuality = GraphicsQuality.HIGH

    private val add = FxAssets.additive()
    private val addStroke = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val norm = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val rect = RectF()
    private val path = Path()
    private val boltPts = FloatArray(64)

    private fun dp(v: Float) = v * density

    // ------------------------------------------------------------------
    // Trails: the last positions of each shot (pooled, keyed by shot id)
    // ------------------------------------------------------------------

    private class Trail {
        var id = -1
        val xs = FloatArray(LEN)
        val ys = FloatArray(LEN)
        var n = 0
        var head = 0
        var seen = false
        var age = 0f
        /** Heading of the shot (radians, screen coordinates). */
        var angle = 0f

        fun x(back: Int) = xs[(head - back).mod(LEN)]
        fun y(back: Int) = ys[(head - back).mod(LEN)]
    }

    private val trails = Array(MAX_TRAILS) { Trail() }

    private fun trailOf(id: Int): Trail? {
        for (t in trails) if (t.id == id) return t
        return null
    }

    /** Records where shot [id] is now. */
    fun track(id: Int, x: Float, y: Float, dt: Float) {
        var t = trailOf(id)
        if (t == null) {
            t = trails.firstOrNull { it.id == -1 } ?: trails.minByOrNull { it.age } ?: return
            t.id = id; t.n = 0; t.head = 0; t.age = 0f
        }
        t.seen = true
        t.age += dt
        if (t.n > 0) {
            val dx = x - t.x(0); val dy = y - t.y(0)
            // Points at least 8dp apart: in slow motion a tighter trail would pile its glows into white.
            if (dx * dx + dy * dy < dp(8f) * dp(8f)) return
            t.angle = atan2(dy, dx)
        }
        t.head = (t.head + 1) % LEN
        t.xs[t.head] = x; t.ys[t.head] = y
        t.n = min(LEN, t.n + 1)
    }

    /** Forgets shots that were not tracked since the last sweep. */
    fun sweep() {
        for (t in trails) { if (!t.seen) t.id = -1; t.seen = false }
    }

    fun clear() { for (t in trails) { t.id = -1; t.seen = false } }

    /** Heading of shot [id] in radians (or [fallback] if unknown yet). */
    fun heading(id: Int, fallback: Float): Float = trailOf(id)?.takeIf { it.n > 1 }?.angle ?: fallback

    private val detail: Float get() = when (quality) {
        GraphicsQuality.LOW -> 0.45f
        GraphicsQuality.MEDIUM -> 0.75f
        GraphicsQuality.HIGH -> 1f
        GraphicsQuality.ULTRA -> 1.25f
    }

    // ------------------------------------------------------------------
    // Drawing helpers
    // ------------------------------------------------------------------

    private fun sprite(canvas: Canvas, bmp: Bitmap, x: Float, y: Float, r: Float, color: Int, a: Float, paint: Paint = add) {
        paint.color = ParticleSystem.withAlpha(color, a.coerceIn(0f, 1f))
        rect.set(x - r, y - r, x + r, y + r)
        canvas.drawBitmap(bmp, null, rect, paint)
    }

    /** A sprite rotated by [deg] (0 = as drawn) and stretched to [rx] x [ry]. */
    private fun spriteRot(canvas: Canvas, bmp: Bitmap, x: Float, y: Float, rx: Float, ry: Float, deg: Float, color: Int, a: Float, paint: Paint = add) {
        paint.color = ParticleSystem.withAlpha(color, a.coerceIn(0f, 1f))
        canvas.save()
        canvas.rotate(deg, x, y)
        rect.set(x - rx, y - ry, x + rx, y + ry)
        canvas.drawBitmap(bmp, null, rect, paint)
        canvas.restore()
    }

    private fun glow(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) = sprite(canvas, FxAssets.glow, x, y, r, color, a)

    private fun lighten(c: Int, t: Float) = ParticleSystem.lerpColor(c, 0xFFFFFFFF.toInt(), t)
    private fun darken(c: Int, t: Float) = ParticleSystem.lerpColor(c, 0xFF000000.toInt(), t)
    private fun deg(rad: Float) = rad * 57.29578f

    /** A four-pointed glint. */
    private fun glint(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) {
        spriteRot(canvas, FxAssets.glow, x, y, r, r * 0.12f, 0f, color, a)
        spriteRot(canvas, FxAssets.glow, x, y, r * 0.12f, r, 0f, color, a)
        glow(canvas, x, y, r * 0.35f, 0xFFFFFFFF.toInt(), a)
    }

    /** A jagged arc between two points (random each frame: it crackles). */
    private fun arc(canvas: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, color: Int, width: Float, a: Float, jag: Float) {
        val segs = 6
        var px = x0; var py = y0
        var k = 0
        val nx = -(y1 - y0); val ny = x1 - x0
        val len = max(1f, hypot(nx, ny))
        for (i in 1..segs) {
            val t = i / segs.toFloat()
            val off = if (i == segs) 0f else (Random.nextFloat() - 0.5f) * 2f * jag
            val qx = x0 + (x1 - x0) * t + nx / len * off
            val qy = y0 + (y1 - y0) * t + ny / len * off
            boltPts[k++] = px; boltPts[k++] = py; boltPts[k++] = qx; boltPts[k++] = qy
            px = qx; py = qy
        }
        addStroke.strokeWidth = width * 3.5f
        addStroke.color = ParticleSystem.withAlpha(color, 0.22f * a)
        canvas.drawLines(boltPts, 0, k, addStroke)
        addStroke.strokeWidth = width
        addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.7f), a)
        canvas.drawLines(boltPts, 0, k, addStroke)
    }

    private fun leaf(canvas: Canvas, x: Float, y: Float, size: Float, deg: Float, color: Int, a: Float) {
        canvas.save()
        canvas.rotate(deg, x, y)
        path.reset()
        path.moveTo(x - size, y)
        path.quadTo(x, y - size * 0.7f, x + size, y)
        path.quadTo(x, y + size * 0.7f, x - size, y)
        fill.color = ParticleSystem.withAlpha(color, a)
        canvas.drawPath(path, fill)
        line.strokeWidth = size * 0.12f
        line.color = ParticleSystem.withAlpha(lighten(color, 0.5f), a)
        canvas.drawLine(x - size * 0.8f, y, x + size * 0.8f, y, line)
        canvas.restore()
    }

    // ------------------------------------------------------------------
    // Stage 2: travel
    // ------------------------------------------------------------------

    /**
     * Trail and body of a flying shot [id] of [element] (and [element2]) at ([x], [y]) in [color].
     * [k] is its size (1 = a normal shot). [body] scales the element body (0 = trail only, for shots
     * whose body is drawn elsewhere; below 1 under a hand-drawn shape).
     */
    fun under(canvas: Canvas, id: Int, element: Element, element2: Element?, x: Float, y: Float, color: Int, k: Float, time: Float, body: Float = 1f) {
        val tr = trailOf(id)
        val ang = tr?.takeIf { it.n > 1 }?.angle ?: -1.5708f
        if (SpellTex.ready) {
            trail(canvas, tr, element, color, k, time, id)
            if (body > 0f) bodyOf(canvas, element, x, y, ang, color, k * body, time, id)
            if (body > 0f && element2 != null && element2 != element) bodyOf(canvas, element2, x, y, ang, color, k * body * 0.6f, time, id + 7)
        } else {
            glow(canvas, x, y, dp(64f) * k, color, 0.28f)
        }
    }

    /** The hot center and an anamorphic flare, drawn over the shot. */
    fun over(canvas: Canvas, element: Element, x: Float, y: Float, color: Int, k: Float, time: Float) {
        val hot = lighten(color, 0.55f)
        glow(canvas, x, y, dp(22f) * k, hot, 0.7f)
        glow(canvas, x, y, dp(10f) * k, 0xFFFFFFFF.toInt(), 0.95f)
        if (quality == GraphicsQuality.LOW || element == Element.SHADOW) return
        // A thin horizontal lens streak and a short vertical one, breathing a little.
        val br = 0.85f + 0.15f * sin(time * 23f + x * 0.01f)
        val len = dp(if (element == Element.LIGHT) 120f else 70f) * k * br
        spriteRot(canvas, FxAssets.glow, x, y, len, dp(2.6f) * k, 0f, hot, 0.55f)
        spriteRot(canvas, FxAssets.glow, x, y, len * 0.35f, dp(2f) * k, 90f, hot, 0.4f)
    }

    private fun trail(canvas: Canvas, tr: Trail?, e: Element, color: Int, k: Float, time: Float, id: Int) {
        if (tr == null || tr.n < 2) return
        val n = tr.n
        val step = if (detail < 0.8f) 2 else 1
        when (e) {
            Element.FIRE -> {
                // Old flames first: smoke, then fire tongues getting bigger towards the shot.
                for (i in n - 1 downTo 1 step step) {
                    val f = i / n.toFloat()
                    val x = tr.x(i); val y = tr.y(i)
                    if (i > n / 2) sprite(canvas, SpellTex.smoke[(i + id) % 4], x, y - dp(8f) * f, dp(26f + 30f * f) * k, 0xFF2A2026.toInt(), 0.22f * (1f - f), norm)
                    val ang = deg(tr.angle) + 90f
                    spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 24f, i + id), x, y, dp(22f) * k * (1f - f * 0.6f), dp(34f) * k * (1f - f * 0.5f), ang, 0xFFFFFFFF.toInt(), 0.75f * (1f - f))
                }
            }
            Element.ICE -> {
                for (i in n - 1 downTo 1 step step) {
                    val f = i / n.toFloat()
                    sprite(canvas, SpellTex.frame(SpellTex.churn, time, 8f, i + id), tr.x(i), tr.y(i), dp(18f + 26f * f) * k, 0xFFCFF6FF.toInt(), 0.28f * (1f - f))
                    if ((i + id + (time * 12f).toInt()) % 4 == 0) glint(canvas, tr.x(i) + dp(8f) * sin(i * 2.1f), tr.y(i), dp(9f) * k, 0xFFE8FBFF.toInt(), 0.9f * (1f - f))
                }
            }
            Element.LIGHTNING -> {
                for (i in n - 1 downTo 1 step step) {
                    val f = i / n.toFloat()
                    sprite(canvas, SpellTex.frame(SpellTex.plasma, time, 30f, i), tr.x(i), tr.y(i), dp(20f) * k * (1f - f * 0.5f), 0xFFFFFFFF.toInt(), 0.35f * (1f - f))
                }
                // The jagged path it burned through the air.
                var i = 0
                while (i + 2 < n) {
                    val a = 1f - i / n.toFloat()
                    arc(canvas, tr.x(i), tr.y(i), tr.x(i + 2), tr.y(i + 2), color, dp(1.6f) * k, 0.8f * a, dp(7f) * k)
                    i += 2
                }
            }
            Element.EARTH -> {
                for (i in n - 1 downTo 1 step step) {
                    val f = i / n.toFloat()
                    sprite(canvas, SpellTex.smoke[(i + id) % 4], tr.x(i), tr.y(i), dp(16f + 34f * f) * k, 0xFF6A5440.toInt(), 0.35f * (1f - f), norm)
                }
            }
            Element.WATER -> {
                for (i in n - 1 downTo 1 step step) {
                    val f = i / n.toFloat()
                    val wob = sin(i * 1.7f + time * 9f) * dp(10f) * f
                    val px = tr.x(i) + wob; val py = tr.y(i)
                    val r = dp(5f) * k * (1f - f * 0.6f)
                    fill.color = ParticleSystem.withAlpha(color, 0.55f * (1f - f))
                    canvas.drawCircle(px, py, r, fill)
                    glow(canvas, px - r * 0.3f, py - r * 0.3f, r * 0.9f, 0xFFFFFFFF.toInt(), 0.6f * (1f - f))
                    if (i % 3 == 0) sprite(canvas, SpellTex.frame(SpellTex.caustic, time, 12f, i), tr.x(i), py, dp(22f) * k * (1f - f * 0.5f), color, 0.25f * (1f - f))
                }
            }
            Element.AIR -> {
                // Speed lines streaming behind.
                val a = tr.angle
                val bx = -cos(a); val by = -sin(a)
                val nx = -by; val ny = bx
                for (j in 0 until (5 * detail).toInt().coerceAtLeast(2)) {
                    val off = ((j * 37 + id * 13) % 9 - 4) * dp(7f) * k
                    val l0 = dp(14f + (j * 23 % 30)) * k
                    val l1 = l0 + dp(60f + (j * 41 % 50)) * k
                    val sx = tr.x(0) + nx * off; val sy = tr.y(0) + ny * off
                    addStroke.strokeWidth = dp(1.6f)
                    addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.6f), 0.5f)
                    canvas.drawLine(sx + bx * l0, sy + by * l0, sx + bx * l1, sy + by * l1, addStroke)
                }
                for (i in n - 1 downTo 2 step 3) {
                    val f = i / n.toFloat()
                    sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 30f, i), tr.x(i), tr.y(i), dp(20f) * k * (1f - f * 0.4f), color, 0.25f * (1f - f))
                }
            }
            Element.NATURE -> {
                for (i in n - 1 downTo 1 step 2) {
                    val f = i / n.toFloat()
                    val sway = sin(time * 6f + i) * dp(12f) * f
                    leaf(canvas, tr.x(i) + sway, tr.y(i), dp(7f) * k * (1f - f * 0.4f), time * 200f + i * 40f, if (i % 4 == 1) 0xFFB8F070.toInt() else color, 0.85f * (1f - f))
                }
            }
            Element.SHADOW -> {
                for (i in n - 1 downTo 1 step step) {
                    val f = i / n.toFloat()
                    sprite(canvas, SpellTex.frame(SpellTex.churn, time, 10f, i + id), tr.x(i), tr.y(i), dp(18f + 28f * f) * k, 0xFF0C0614.toInt(), 0.55f * (1f - f), norm)
                    if (i % 3 == 0) sprite(canvas, SpellTex.frame(SpellTex.churn, time, 10f, i), tr.x(i), tr.y(i), dp(14f + 16f * f) * k, color, 0.3f * (1f - f))
                }
            }
            Element.LIGHT -> {
                for (i in n - 1 downTo 1 step step) {
                    val f = i / n.toFloat()
                    glow(canvas, tr.x(i), tr.y(i), dp(16f) * k * (1f - f * 0.5f), color, 0.35f * (1f - f))
                    if ((i + (time * 15f).toInt()) % 3 == 0) glint(canvas, tr.x(i) + dp(10f) * sin(i * 2.7f), tr.y(i) + dp(6f) * cos(i * 1.3f), dp(10f) * k, 0xFFFFF8E0.toInt(), 0.9f * (1f - f))
                }
            }
            Element.ARCANE -> {
                for (i in n - 1 downTo 1 step 2) {
                    val f = i / n.toFloat()
                    val r = dp(6f) * k * (1f - f * 0.3f)
                    val x = tr.x(i) + sin(time * 5f + i) * dp(10f) * f
                    val y = tr.y(i)
                    addStroke.strokeWidth = dp(1.5f)
                    addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.4f), 0.85f * (1f - f))
                    canvas.save(); canvas.rotate(time * 180f + i * 30f, x, y)
                    // Little glyphs: a triangle, a square or a diamond.
                    path.reset()
                    val sides = 3 + i % 3
                    for (s in 0..sides) {
                        val a = s * 6.2832f / sides
                        if (s == 0) path.moveTo(x + cos(a) * r, y + sin(a) * r) else path.lineTo(x + cos(a) * r, y + sin(a) * r)
                    }
                    canvas.drawPath(path, addStroke)
                    canvas.restore()
                    glow(canvas, x, y, r * 2f, color, 0.3f * (1f - f))
                }
            }
            Element.TIME -> {
                // Echoes of where the shot was a moment ago.
                for (back in intArrayOf(9, 6, 3)) {
                    if (back >= n) continue
                    val f = back / n.toFloat()
                    clock(canvas, tr.x(back), tr.y(back), dp(20f) * k, color, time - back * 0.05f, 0.3f * (1f - f))
                }
                for (i in n - 1 downTo 1 step 2) {
                    val f = i / n.toFloat()
                    glow(canvas, tr.x(i) + sin(i * 3.1f) * dp(8f), tr.y(i) + f * dp(10f), dp(4f) * k, 0xFFFFE6A0.toInt(), 0.8f * (1f - f))
                }
            }
        }
    }

    private fun clock(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, time: Float, a: Float) {
        addStroke.strokeWidth = r * 0.08f
        addStroke.color = ParticleSystem.withAlpha(color, a)
        canvas.drawCircle(x, y, r, addStroke)
        for (t in 0 until 12) {
            val an = t * 0.5236f
            val r0 = if (t % 3 == 0) r * 0.72f else r * 0.84f
            canvas.drawLine(x + cos(an) * r0, y + sin(an) * r0, x + cos(an) * r * 0.95f, y + sin(an) * r * 0.95f, addStroke)
        }
        addStroke.strokeWidth = r * 0.1f
        addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.6f), a)
        val h1 = time * 9f; val h2 = time * 1.5f
        canvas.drawLine(x, y, x + cos(h1) * r * 0.8f, y + sin(h1) * r * 0.8f, addStroke)
        canvas.drawLine(x, y, x + cos(h2) * r * 0.5f, y + sin(h2) * r * 0.5f, addStroke)
    }

    private fun bodyOf(canvas: Canvas, e: Element, x: Float, y: Float, ang: Float, color: Int, k: Float, time: Float, id: Int) {
        val r = dp(34f) * k
        when (e) {
            Element.FIRE -> {
                glow(canvas, x, y, r * 2.3f, 0xFFFF5A10.toInt(), 0.4f)
                // The flame streams back from the shot (the texture's tail points along +y).
                val back = deg(ang) + 90f
                spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 22f, id), x, y + 0f, r * 0.95f, r * 1.9f, back, 0xFFFFFFFF.toInt(), 1f)
                spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 22f, id + 5), x, y, r * 0.7f, r * 1.3f, back + 12f * sin(time * 9f), 0xFFFFFFFF.toInt(), 0.8f)
                glow(canvas, x, y, r * 0.75f, 0xFFFFE6A0.toInt(), 0.9f)
            }
            Element.ICE -> {
                glow(canvas, x, y, r * 2f, color, 0.3f)
                sprite(canvas, SpellTex.frame(SpellTex.churn, time, 8f, id), x, y, r * 1.3f, 0xFFDFFBFF.toInt(), 0.35f)
            }
            Element.LIGHTNING -> {
                glow(canvas, x, y, r * 2.2f, color, 0.35f)
                sprite(canvas, SpellTex.frame(SpellTex.plasma, time, 30f, id), x, y, r * 1.15f, 0xFFFFFFFF.toInt(), 1f)
                val arcs = if (detail < 0.8f) 2 else 4
                for (i in 0 until arcs) {
                    val a = Random.nextFloat() * 6.2832f
                    val d = r * (1.2f + Random.nextFloat() * 0.9f)
                    arc(canvas, x, y, x + cos(a) * d, y + sin(a) * d, color, dp(1.4f), 0.9f, r * 0.25f)
                }
            }
            Element.EARTH -> {
                glow(canvas, x, y, r * 1.6f, 0xFFFF8A30.toInt(), 0.18f)
                sprite(canvas, SpellTex.smoke[id.mod(4)], x, y, r * 1.4f, 0xFF7A6450.toInt(), 0.35f, norm)
                for (i in 0 until 4) {
                    val a = time * 5f + i * 1.57f
                    val px = x + cos(a) * r * 0.9f; val py = y + sin(a) * r * 0.45f
                    fill.color = 0xFF5A4630.toInt()
                    canvas.drawCircle(px, py, dp(3.2f) * k, fill)
                }
            }
            Element.WATER -> {
                glow(canvas, x, y, r * 2f, color, 0.3f)
                fill.color = ParticleSystem.withAlpha(darken(color, 0.35f), 0.55f)
                canvas.drawCircle(x, y, r * 0.8f, fill)
                sprite(canvas, SpellTex.frame(SpellTex.caustic, time, 12f, id), x, y, r * 0.86f, lighten(color, 0.3f), 0.9f)
                addStroke.strokeWidth = dp(2f) * k
                addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.6f), 0.7f)
                canvas.drawCircle(x, y, r * 0.8f, addStroke)
                rect.set(x - r * 0.6f, y - r * 0.6f, x + r * 0.6f, y + r * 0.6f)
                addStroke.color = 0xCCFFFFFF.toInt()
                canvas.drawArc(rect, 200f, 60f, false, addStroke)
            }
            Element.AIR -> {
                glow(canvas, x, y, r * 1.6f, color, 0.25f)
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 40f, id), x, y, r * 1.2f, lighten(color, 0.3f), 0.85f)
                addStroke.strokeWidth = dp(2f) * k
                for (i in 0 until 2) {
                    val rr = r * (0.9f + i * 0.35f)
                    rect.set(x - rr, y - rr * 0.38f, x + rr, y + rr * 0.38f)
                    addStroke.color = ParticleSystem.withAlpha(0xFFF0FFFA.toInt(), 0.65f - i * 0.2f)
                    canvas.drawArc(rect, (time * (900f - i * 300f)) % 360f, 200f, false, addStroke)
                }
            }
            Element.NATURE -> {
                glow(canvas, x, y, r * 1.8f, color, 0.3f)
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 20f, id), x, y, r, color, 0.6f)
                for (i in 0 until 5) {
                    val a = time * 4f + i * 1.2566f
                    leaf(canvas, x + cos(a) * r * 0.85f, y + sin(a) * r * 0.85f, dp(8f) * k, deg(a) + 90f, if (i % 2 == 0) color else 0xFFB8F070.toInt(), 0.95f)
                }
                glow(canvas, x, y, r * 0.5f, 0xFFF0FFD0.toInt(), 0.8f)
            }
            Element.SHADOW -> {
                // A void: dark at the heart, with violet energy churning at its rim.
                sprite(canvas, SpellTex.frame(SpellTex.churn, time, 12f, id), x, y, r * 1.6f, 0xFF06020C.toInt(), 0.75f, norm)
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 26f, id), x, y, r * 1.35f, color, 0.85f)
                fill.color = 0xF0050208.toInt()
                canvas.drawCircle(x, y, r * 0.42f, fill)
                addStroke.strokeWidth = dp(1.8f) * k
                addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.4f), 0.9f)
                canvas.drawCircle(x, y, r * 0.44f, addStroke)
            }
            Element.LIGHT -> {
                glow(canvas, x, y, r * 2.4f, color, 0.35f)
                glow(canvas, x, y, r * 0.9f, 0xFFFFFFFF.toInt(), 0.6f)
                addStroke.strokeWidth = dp(1.5f) * k
                for (i in 0 until 8) {
                    val a = time * 1.5f + i * 0.785f
                    val l = r * (if (i % 2 == 0) 1.7f else 1.1f)
                    addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.5f), 0.55f)
                    canvas.drawLine(x + cos(a) * r * 0.3f, y + sin(a) * r * 0.3f, x + cos(a) * l, y + sin(a) * l, addStroke)
                }
            }
            Element.ARCANE -> {
                glow(canvas, x, y, r * 1.9f, color, 0.3f)
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 18f, id), x, y, r * 1.15f, color, 0.8f)
                runeRing(canvas, x, y, r * 1.05f, color, time * 120f, 0.85f, 7)
                runeRing(canvas, x, y, r * 0.7f, lighten(color, 0.4f), -time * 200f, 0.75f, 5)
            }
            Element.TIME -> {
                glow(canvas, x, y, r * 1.9f, color, 0.3f)
                clock(canvas, x, y, r * 0.85f, color, time, 0.95f)
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 10f, id), x, y, r * 1.2f, color, 0.4f)
            }
        }
    }

    /** A dashed ring with little glyph marks, turned by [rot] degrees. */
    fun runeRing(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, rot: Float, a: Float, marks: Int) {
        canvas.save()
        canvas.rotate(rot, x, y)
        addStroke.strokeWidth = max(1f, r * 0.06f)
        addStroke.color = ParticleSystem.withAlpha(color, a)
        rect.set(x - r, y - r, x + r, y + r)
        val seg = 360f / marks
        for (i in 0 until marks) canvas.drawArc(rect, i * seg + seg * 0.18f, seg * 0.64f, false, addStroke)
        for (i in 0 until marks) {
            val an = (i * seg) / 57.29578f
            val px = x + cos(an) * r; val py = y + sin(an) * r
            canvas.drawCircle(px, py, r * 0.07f, addStroke)
        }
        canvas.restore()
    }

    // ------------------------------------------------------------------
    // Hand-made bodies of the classic spells
    // ------------------------------------------------------------------

    /** The fireball: a roaring flame head with a white-hot heart. */
    fun fireball(canvas: Canvas, id: Int, x: Float, y: Float, k: Float, time: Float) {
        if (!SpellTex.ready) {
            glow(canvas, x, y, dp(70f) * k, 0xFFFF6A10.toInt(), 0.55f); glow(canvas, x, y, dp(30f) * k, 0xFFFFD060.toInt(), 1f); return
        }
        val ang = heading(id, -1.5708f)
        val back = deg(ang) + 90f
        val r = dp(30f) * k
        glow(canvas, x, y, r * 3.2f, 0xFFFF4A08.toInt(), 0.35f)
        spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 26f, id + 3), x, y - 0f, r * 1.15f, r * 2.3f, back + 8f * sin(time * 11f), 0xFFFFFFFF.toInt(), 1f)
        spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 26f, id + 8), x, y, r * 0.85f, r * 1.6f, back - 10f * sin(time * 7f), 0xFFFFFFFF.toInt(), 0.9f)
        glow(canvas, x, y, r * 1.25f, 0xFFFF9A20.toInt(), 0.9f)
        glow(canvas, x, y, r * 0.8f, 0xFFFFD060.toInt(), 1f)
        glow(canvas, x, y, r * 0.4f, 0xFFFFFFFF.toInt(), 1f)
    }

    /** The ice spike: a faceted crystal turning on its long axis, with a frost halo. */
    fun iceSpike(canvas: Canvas, id: Int, x: Float, y: Float, k: Float, time: Float, color: Int) {
        val ang = heading(id, -1.5708f)
        val len = dp(60f) * k
        val wid = dp(17f) * k
        val turn = sin(time * 7f + id)
        glow(canvas, x, y, len * 1.4f, color, 0.35f)
        canvas.save()
        canvas.rotate(deg(ang) + 90f, x, y)
        // Long axis along -y (towards where it flies). Four facets whose widths swap as it turns.
        val tipY = y - len; val tailY = y + len * 0.55f
        val wl = wid * (0.55f + 0.45f * turn); val wr = wid * (0.55f - 0.45f * turn)
        val dark = darken(ParticleSystem.lerpColor(color, 0xFF2A7AD8.toInt(), 0.5f), 0.25f); val mid = ParticleSystem.lerpColor(color, 0xFF5AB8F0.toInt(), 0.45f); val light = lighten(color, 0.55f)
        facet(canvas, x, tipY, x - wid, y, x, tailY, if (turn > 0) light else mid)
        facet(canvas, x, tipY, x + wid, y, x, tailY, if (turn > 0) dark else light)
        facet(canvas, x, tipY, x - wl * 0.6f + wr * 0.3f, y, x, tailY, ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), 0.35f))
        line.strokeWidth = dp(1.3f)
        line.color = 0xEEFFFFFF.toInt()
        path.reset(); path.moveTo(x - wid, y); path.lineTo(x, tipY); path.lineTo(x + wid, y); path.lineTo(x, tailY); path.close()
        canvas.drawPath(path, line)
        canvas.drawLine(x, tipY, x + (wl - wr) * 0.4f, y, line)
        canvas.restore()
        if (SpellTex.ready) sprite(canvas, SpellTex.frame(SpellTex.churn, time, 8f, id), x, y, len * 0.9f, 0xFFE8FBFF.toInt(), 0.25f)
        // A glint racing along the edge.
        val g = (time * 1.7f + id * 0.37f) % 1f
        glint(canvas, x + cos(ang) * len * (g - 0.3f), y + sin(ang) * len * (g - 0.3f), dp(12f) * k, 0xFFFFFFFF.toInt(), 0.9f)
    }

    private fun facet(canvas: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, color: Int) {
        path.reset(); path.moveTo(x0, y0); path.lineTo(x1, y1); path.lineTo(x2, y2); path.close()
        fill.color = color
        canvas.drawPath(path, fill)
    }

    /** The lightning ball at the tip of the bolt: plasma with crackling arcs. */
    fun lightningHead(canvas: Canvas, id: Int, x: Float, y: Float, k: Float, time: Float, color: Int) {
        val r = dp(30f) * k
        glow(canvas, x, y, r * 2.4f, color, 0.4f)
        if (SpellTex.ready) sprite(canvas, SpellTex.frame(SpellTex.plasma, time, 32f, id), x, y, r * 1.2f, 0xFFFFFFFF.toInt(), 1f)
        for (i in 0 until if (detail < 0.8f) 2 else 5) {
            val a = Random.nextFloat() * 6.2832f
            val d = r * (1.3f + Random.nextFloat())
            arc(canvas, x, y, x + cos(a) * d, y + sin(a) * d, color, dp(1.5f), 1f, r * 0.3f)
        }
        glow(canvas, x, y, r * 0.5f, 0xFFFFFFFF.toInt(), 1f)
    }

    /** The meteor: a dark molten rock with glowing cracks inside a roaring fire coat and tail. */
    fun meteor(canvas: Canvas, id: Int, x: Float, y: Float, grow: Float, time: Float) {
        val r = dp(30f) * grow
        val ang = heading(id, 2.2f)
        val back = deg(ang) + 90f
        glow(canvas, x, y, r * 4.6f, 0xFFFF4A10.toInt(), 0.45f)
        if (SpellTex.ready) {
            // A long fire tail streaming behind the rock, then the coat around it.
            spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 26f, id), x, y, r * 1.9f, r * 5f, back, 0xFFFFFFFF.toInt(), 1f)
            spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 26f, id + 6), x, y, r * 1.5f, r * 3.2f, back + 9f * sin(time * 8f), 0xFFFFFFFF.toInt(), 0.95f)
        }
        // The rock: an irregular polygon, turning.
        canvas.save()
        canvas.rotate(time * 90f, x, y)
        path.reset()
        for (i in 0 until 9) {
            val a = i * 0.698f
            val rr = r * (0.82f + 0.18f * sin(i * 2.7f + id))
            if (i == 0) path.moveTo(x + cos(a) * rr, y + sin(a) * rr) else path.lineTo(x + cos(a) * rr, y + sin(a) * rr)
        }
        path.close()
        fill.color = 0xFF2A140A.toInt()
        canvas.drawPath(path, fill)
        // Molten cracks.
        line.strokeWidth = dp(2.2f) * grow
        line.color = 0xFFFF9A30.toInt()
        canvas.drawLine(x - r * 0.5f, y - r * 0.2f, x + r * 0.1f, y + r * 0.1f, line)
        canvas.drawLine(x + r * 0.1f, y + r * 0.1f, x + r * 0.45f, y - r * 0.35f, line)
        canvas.drawLine(x + r * 0.1f, y + r * 0.1f, x - r * 0.05f, y + r * 0.55f, line)
        canvas.restore()
        // Hot leading edge facing the way it falls.
        glow(canvas, x + cos(ang) * r * 0.5f, y + sin(ang) * r * 0.5f, r * 1.1f, 0xFFFFD27A.toInt(), 0.9f)
        glow(canvas, x + cos(ang) * r * 0.6f, y + sin(ang) * r * 0.6f, r * 0.45f, 0xFFFFFFFF.toInt(), 0.9f)
    }


    // ------------------------------------------------------------------
    // Stage 3: impact blasts (pooled), drawn over the target
    // ------------------------------------------------------------------

    private class Blast {
        var alive = false
        /** A healing column instead of an explosion. */
        var heal = false
        /** A combo's merged impact (what its two elements make), or null. */
        var reaction: Reaction? = null
        var color2 = 0
        var e = Element.FIRE
        var x = 0f; var y = 0f
        var t = 0f; var life = 1f
        var size = 1f
        var color = 0
        var seed = 0
        // Flying pieces (shards, rocks, leaves, droplets): position, velocity, spin.
        val px = FloatArray(PIECES); val py = FloatArray(PIECES)
        val vx = FloatArray(PIECES); val vy = FloatArray(PIECES)
        val rot = FloatArray(PIECES); val spin = FloatArray(PIECES)
        var pieces = 0
    }

    private val blasts = Array(MAX_BLASTS) { Blast() }

    /** Live blasts (for tests). */
    val activeBlasts: Int get() = blasts.count { it.alive }

    /**
     * A layered impact of [e] at ([x], [y]) in [color]: an element-tinted flash, shockwave rings,
     * the element's own explosion (flame petals and smoke, ice shards, plasma and arcs, rocks and
     * dust...) and flying pieces. [strength] 0..1.
     */
    fun blast(e: Element, x: Float, y: Float, color: Int, strength: Float) {
        val b = blasts.firstOrNull { !it.alive } ?: blasts.maxByOrNull { it.t / it.life } ?: return
        val st = strength.coerceIn(0f, 1f)
        b.alive = true; b.heal = false; b.reaction = null; b.e = e; b.x = x; b.y = y; b.t = 0f
        b.size = dp(70f + 70f * st) * (if (quality == GraphicsQuality.ULTRA) 1.1f else 1f)
        b.life = when (e) { Element.FIRE, Element.EARTH, Element.SHADOW -> 1.1f; Element.ICE, Element.NATURE -> 1.2f; else -> 0.8f } * (0.85f + 0.3f * st)
        b.color = color
        b.seed = Random.nextInt(1000)
        val n = ((when (e) { Element.ICE -> 14; Element.EARTH -> 12; Element.NATURE -> 14; Element.WATER -> 16; Element.ARCANE -> 8; else -> 0 }) * detail).toInt()
        b.pieces = min(n, PIECES)
        for (i in 0 until b.pieces) {
            val a = Random.nextFloat() * 6.2832f
            val sp = dp(260f + Random.nextFloat() * 420f) * (0.7f + 0.5f * st)
            b.px[i] = x; b.py[i] = y
            b.vx[i] = cos(a) * sp; b.vy[i] = sin(a) * sp - dp(220f)
            b.rot[i] = Random.nextFloat() * 360f; b.spin[i] = (Random.nextFloat() - 0.5f) * 900f
        }
    }

    fun updateBlasts(dt: Float) {
        for (b in blasts) {
            if (!b.alive) continue
            b.t += dt
            if (b.t >= b.life) { b.alive = false; continue }
            val g = if (b.e == Element.NATURE) dp(250f) else dp(1300f)
            val drag = if (b.e == Element.NATURE) 2.5f else 0.6f
            for (i in 0 until b.pieces) {
                b.vx[i] -= b.vx[i] * drag * dt; b.vy[i] += g * dt - b.vy[i] * drag * dt * 0.3f
                b.px[i] += b.vx[i] * dt; b.py[i] += b.vy[i] * dt
                b.rot[i] += b.spin[i] * dt
            }
        }
    }

    fun clearBlasts() { for (b in blasts) b.alive = false }

    /** Adds this frame's heat haze and shockwave rings of the live blasts to [d]. */
    fun feedDistortion(d: Distortion) {
        for (b in blasts) {
            if (!b.alive || b.heal) continue
            val u = b.t / b.life
            if (u < 0.45f) {
                val out = 1f - (1f - u) * (1f - u) * (1f - u)
                d.wave(b.x, b.y, b.size * (0.3f + 2.2f * out), dp(9f) * (1f - u / 0.45f))
            }
            if ((b.e == Element.FIRE || b.reaction == Reaction.MAGMA || b.reaction == Reaction.WILDFIRE || b.reaction == Reaction.STEAM) && u < 0.85f) {
                d.spot(b.x, b.y - b.size * 0.4f, b.size * 1.3f, dp(2.6f) * (1f - u))
            }
        }
    }

    fun drawBlasts(canvas: Canvas) {
        for (b in blasts) if (b.alive) { if (b.heal) drawHeal(canvas, b) else if (b.reaction != null) drawReaction(canvas, b) else drawBlast(canvas, b) }
    }

    private fun ring(canvas: Canvas, x: Float, y: Float, r: Float, width: Float, color: Int, a: Float, flat: Float = 1f) {
        if (a <= 0.01f) return
        rect.set(x - r, y - r * flat, x + r, y + r * flat)
        addStroke.strokeWidth = width * 3f
        addStroke.color = ParticleSystem.withAlpha(color, 0.18f * a)
        canvas.drawOval(rect, addStroke)
        addStroke.strokeWidth = width
        addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.4f), a)
        canvas.drawOval(rect, addStroke)
    }

    private fun drawBlast(canvas: Canvas, b: Blast) {
        val u = b.t / b.life               // 0..1 over the whole blast
        val x = b.x; val y = b.y; val s = b.size; val c = b.color
        val fade = 1f - u
        val out = 1f - (1f - u) * (1f - u) * (1f - u)  // fast start, slow end
        // 1. The flash: a short element-tinted burst with a small white pinpoint.
        if (b.t < 0.14f) {
            val f = 1f - b.t / 0.14f
            glow(canvas, x, y, s * (1.2f + 0.6f * (1f - f)), c, 0.55f * f)
            glow(canvas, x, y, s * 0.35f, 0xFFFFFFFF.toInt(), 0.85f * f)
        }
        // 2. Shockwaves: a fast thin one and a slower soft one along the floor.
        ring(canvas, x, y, s * (0.3f + 2.2f * out), dp(2f), c, 0.9f * fade * fade)
        ring(canvas, x, y + s * 0.35f, s * (0.4f + 2.8f * out), dp(4f), c, 0.55f * fade, flat = 0.3f)
        if (!SpellTex.ready) return
        // 3. The element's own explosion.
        when (b.e) {
            Element.FIRE -> {
                // Smoke billows rising and darkening behind the flames.
                for (i in 0 until (6 * detail).toInt().coerceAtLeast(3)) {
                    val a = i * 1.047f + b.seed
                    val d = s * (0.3f + 0.8f * out)
                    sprite(canvas, SpellTex.smoke[(i + b.seed) % 4], x + cos(a) * d, y + sin(a) * d * 0.6f - s * 0.9f * u, s * (0.5f + 0.7f * out), 0xFF1E1418.toInt(), 0.5f * smoothIn(u, 0.15f) * fade, norm)
                }
                // Flame petals bursting outwards.
                val petals = (8 * detail).toInt().coerceAtLeast(4)
                for (i in 0 until petals) {
                    val a = i * 6.2832f / petals + b.seed
                    val d = s * (0.15f + 0.9f * out)
                    spriteRot(canvas, SpellTex.frame(SpellTex.fire, b.t, 24f, i + b.seed), x + cos(a) * d, y + sin(a) * d * 0.8f,
                        s * 0.45f * (1f - u * 0.4f), s * 0.85f * (1f - u * 0.3f), deg(a) - 90f, 0xFFFFFFFF.toInt(), (1f - u * 1.3f).coerceAtLeast(0f))
                }
                glow(canvas, x, y, s * 1.4f * (0.6f + out), 0xFFFF6A10.toInt(), 0.5f * fade)
                glow(canvas, x, y, s * 0.6f, 0xFFFFD070.toInt(), 0.7f * (1f - u * 2f).coerceAtLeast(0f))
            }
            Element.ICE -> {
                sprite(canvas, SpellTex.frame(SpellTex.churn, b.t, 6f, b.seed), x, y + s * 0.2f, s * (0.8f + 1.2f * out), 0xFFE8FBFF.toInt(), 0.45f * fade)
                // A frost star: six crystal spikes shooting out of the hit.
                for (i in 0 until 6) {
                    val a = i * 1.047f + b.seed * 0.1f
                    val l = s * (0.4f + 1.1f * smoothIn(u, 0.25f)) * (if (i % 2 == 0) 1f else 0.7f)
                    spike(canvas, x, y, a, l, s * 0.09f, c, (1f - smoothIn(u, 0.6f) * 1.2f).coerceAtLeast(0f))
                }
                for (i in 0 until b.pieces) shard(canvas, b.px[i], b.py[i], s * 0.12f, b.rot[i], c, fade)
            }
            Element.LIGHTNING -> {
                sprite(canvas, SpellTex.frame(SpellTex.plasma, b.t, 40f, b.seed), x, y, s * (0.55f + 0.5f * out), 0xFFFFFFFF.toInt(), 0.8f * fade * fade)
                if (u < 0.6f) for (i in 0 until (6 * detail).toInt().coerceAtLeast(3)) {
                    val a = Random.nextFloat() * 6.2832f
                    val d = s * (0.8f + 1.4f * Random.nextFloat())
                    arc(canvas, x, y, x + cos(a) * d, y + sin(a) * d * 0.8f, c, dp(2f), 1f - u, s * 0.2f)
                }
                glow(canvas, x, y, s * 1.6f, c, 0.25f * fade)
            }
            Element.EARTH -> {
                for (i in 0 until (7 * detail).toInt().coerceAtLeast(3)) {
                    val a = i * 0.9f + b.seed
                    val d = s * (0.4f + 1.4f * out)
                    sprite(canvas, SpellTex.smoke[(i + b.seed) % 4], x + cos(a) * d, y + s * 0.3f + sin(a) * d * 0.25f - s * 0.3f * u, s * (0.45f + 0.6f * out), 0xFF8A7058.toInt(), 0.6f * fade, norm)
                }
                for (i in 0 until b.pieces) rock(canvas, b.px[i], b.py[i], s * 0.1f * (0.6f + (i % 3) * 0.3f), b.rot[i], fade)
                glow(canvas, x, y, s * 1.2f, 0xFFFF9A40.toInt(), 0.4f * (1f - u * 2f).coerceAtLeast(0f))
            }
            Element.WATER -> {
                sprite(canvas, SpellTex.frame(SpellTex.caustic, b.t, 14f, b.seed), x, y, s * (0.6f + 1.1f * out), c, 0.7f * fade)
                // The splash crown.
                for (i in 0 until 7) {
                    val a = 3.6f + i * 0.33f
                    val l = s * (0.5f + 1.2f * out)
                    line.strokeWidth = dp(3f) * fade + 1f
                    line.color = ParticleSystem.withAlpha(lighten(c, 0.5f), 0.8f * fade)
                    canvas.drawLine(x + cos(a) * l * 0.4f, y + sin(a) * l * 0.4f, x + cos(a) * l, y + sin(a) * l - s * 0.4f * (1f - u), line)
                }
                for (i in 0 until b.pieces) {
                    fill.color = ParticleSystem.withAlpha(lighten(c, 0.3f), 0.85f * fade)
                    canvas.drawCircle(b.px[i], b.py[i], dp(4f) + s * 0.03f, fill)
                }
            }
            Element.AIR -> {
                sprite(canvas, SpellTex.frame(SpellTex.swirl, b.t, 40f, b.seed), x, y, s * (0.6f + 1.6f * out), lighten(c, 0.3f), 0.8f * fade)
                for (i in 0 until 3) {
                    val r = s * (0.5f + 1.5f * out) * (1f + i * 0.25f)
                    rect.set(x - r, y - r * 0.35f, x + r, y + r * 0.35f)
                    addStroke.strokeWidth = dp(2.5f)
                    addStroke.color = ParticleSystem.withAlpha(0xFFF0FFFA.toInt(), 0.7f * fade)
                    canvas.drawArc(rect, (b.t * 700f + i * 120f) % 360f, 140f, false, addStroke)
                }
            }
            Element.NATURE -> {
                sprite(canvas, SpellTex.frame(SpellTex.swirl, b.t, 20f, b.seed), x, y, s * (0.6f + 1f * out), c, 0.6f * fade)
                for (i in 0 until b.pieces) leaf(canvas, b.px[i], b.py[i], dp(8f), b.rot[i], if (i % 3 == 0) 0xFFB8F070.toInt() else c, fade)
            }
            Element.SHADOW -> {
                // First it swallows (a shrinking void), then it bursts.
                if (u < 0.3f) {
                    val k = 1f - u / 0.3f
                    sprite(canvas, SpellTex.frame(SpellTex.churn, b.t, 14f, b.seed), x, y, s * (0.5f + 0.9f * k), 0xFF06020C.toInt(), 0.85f, norm)
                    sprite(canvas, SpellTex.frame(SpellTex.swirl, b.t, 40f, b.seed), x, y, s * (0.6f + 1.2f * k), c, 0.9f)
                } else {
                    val v = (u - 0.3f) / 0.7f
                    for (i in 0 until (6 * detail).toInt().coerceAtLeast(3)) {
                        val a = i * 1.047f + b.seed
                        val d = s * 1.6f * v
                        sprite(canvas, SpellTex.frame(SpellTex.churn, b.t, 10f, i), x + cos(a) * d, y + sin(a) * d * 0.7f, s * (0.4f + 0.5f * v), 0xFF0A0412.toInt(), 0.6f * (1f - v), norm)
                        sprite(canvas, SpellTex.frame(SpellTex.churn, b.t, 10f, i + 3), x + cos(a) * d, y + sin(a) * d * 0.7f, s * (0.3f + 0.4f * v), c, 0.5f * (1f - v))
                    }
                }
            }
            Element.LIGHT -> {
                val rays = (12 * detail).toInt().coerceAtLeast(6)
                for (i in 0 until rays) {
                    val a = i * 6.2832f / rays + b.seed
                    val l = s * (0.6f + 2.2f * out) * (if (i % 2 == 0) 1f else 0.6f)
                    spriteRot(canvas, FxAssets.glow, x + cos(a) * l * 0.5f, y + sin(a) * l * 0.5f, l * 0.5f, dp(3f), deg(a), lighten(c, 0.4f), 0.8f * fade)
                }
                glow(canvas, x, y, s * (1f + out), c, 0.5f * fade)
                for (i in 0 until 5) {
                    val a = i * 1.2566f + b.t * 2f
                    glint(canvas, x + cos(a) * s * out * 1.3f, y + sin(a) * s * out, dp(14f), 0xFFFFF8E0.toInt(), fade)
                }
            }
            Element.ARCANE -> {
                runeRing(canvas, x, y, s * (0.5f + 1.2f * out), c, b.t * 160f, fade, 7)
                runeRing(canvas, x, y, s * (0.3f + 0.8f * out), lighten(c, 0.4f), -b.t * 260f, fade, 5)
                sprite(canvas, SpellTex.frame(SpellTex.swirl, b.t, 30f, b.seed), x, y, s * (0.5f + out), c, 0.7f * fade)
                for (i in 0 until b.pieces) glow(canvas, b.px[i], b.py[i], dp(7f), lighten(c, 0.5f), fade)
            }
            Element.TIME -> {
                clock(canvas, x, y, s * (0.5f + 0.9f * out), c, -b.t * 6f, fade)
                clock(canvas, x, y, s * (0.3f + 1.6f * out), c, b.t * 3f, 0.4f * fade)
                glow(canvas, x, y, s * 1.3f, c, 0.35f * fade)
            }
        }
    }

    private fun smoothIn(u: Float, until: Float) = (u / until).coerceIn(0f, 1f)

    /** A crystal spike from ([x], [y]) at angle [a], [l] long. */
    private fun spike(canvas: Canvas, x: Float, y: Float, a: Float, l: Float, w: Float, color: Int, alpha: Float) {
        if (alpha <= 0.01f) return
        val ex = x + cos(a) * l; val ey = y + sin(a) * l
        val nx = -sin(a) * w; val ny = cos(a) * w
        path.reset(); path.moveTo(x + nx, y + ny); path.lineTo(ex, ey); path.lineTo(x - nx, y - ny); path.close()
        fill.color = ParticleSystem.withAlpha(ParticleSystem.lerpColor(color, 0xFF6AC8F0.toInt(), 0.4f), 0.85f * alpha)
        canvas.drawPath(path, fill)
        line.strokeWidth = dp(1.2f)
        line.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), alpha)
        canvas.drawLine(x, y, ex, ey, line)
    }

    private fun shard(canvas: Canvas, x: Float, y: Float, r: Float, rot: Float, color: Int, a: Float) {
        canvas.save(); canvas.rotate(rot, x, y)
        path.reset(); path.moveTo(x, y - r * 1.6f); path.lineTo(x + r * 0.6f, y); path.lineTo(x, y + r * 0.8f); path.lineTo(x - r * 0.6f, y); path.close()
        fill.color = ParticleSystem.withAlpha(lighten(color, 0.3f), 0.9f * a)
        canvas.drawPath(path, fill)
        line.strokeWidth = dp(1f); line.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), a)
        canvas.drawPath(path, line)
        canvas.restore()
    }

    private fun rock(canvas: Canvas, x: Float, y: Float, r: Float, rot: Float, a: Float) {
        canvas.save(); canvas.rotate(rot, x, y)
        path.reset()
        for (i in 0 until 6) {
            val an = i * 1.047f
            val rr = r * (0.75f + 0.25f * sin(i * 2.3f + r))
            if (i == 0) path.moveTo(x + cos(an) * rr, y + sin(an) * rr) else path.lineTo(x + cos(an) * rr, y + sin(an) * rr)
        }
        path.close()
        fill.color = ParticleSystem.withAlpha(0xFF5A4430.toInt(), a)
        canvas.drawPath(path, fill)
        line.strokeWidth = dp(1.2f); line.color = ParticleSystem.withAlpha(0xFFFFA040.toInt(), 0.7f * a)
        canvas.drawLine(x - r * 0.4f, y, x + r * 0.3f, y - r * 0.2f, line)
        canvas.restore()
    }


    // ------------------------------------------------------------------
    // Shields, vortex and healing
    // ------------------------------------------------------------------

    private val hexPaint = FxAssets.additive()
    private var hexShader: android.graphics.BitmapShader? = null
    private val dissolvePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
    }
    private var dissolveShader: android.graphics.BitmapShader? = null
    private val dissolveMatrix = android.graphics.ColorMatrix()
    private val clip = Path()

    /** Where each side's shield was last hit (x, y, seconds ago), for its ripples. */
    private val ripX = FloatArray(6); private val ripY = FloatArray(6); private val ripT = FloatArray(6) { 9f }

    /** A shot struck [side]'s shield at ([x], [y]): the hexagons ripple out from there. */
    fun shieldHit(side: Int, x: Float, y: Float) {
        val base = side * 3
        var slot = base
        for (i in base until base + 3) if (ripT[i] > ripT[slot]) slot = i
        ripX[slot] = x; ripY[slot] = y; ripT[slot] = 0f
    }

    fun updateDefenses(dt: Float) { for (i in ripT.indices) ripT[i] += dt }

    /**
     * Starts a dissolve over [l]..[b]: everything drawn until [dissolveEnd] burns away in noisy
     * holes as [amount] goes from 0 (whole) to 1 (gone). Returns the layer to restore.
     */
    fun dissolveBegin(canvas: Canvas, l: Float, t: Float, r: Float, b: Float): Int = canvas.saveLayer(l, t, r, b, null)

    fun dissolveEnd(canvas: Canvas, save: Int, l: Float, t: Float, r: Float, b: Float, amount: Float) {
        if (amount > 0.001f && SpellTex.ready) {
            val sh = dissolveShader ?: android.graphics.BitmapShader(SpellTex.dissolve, android.graphics.Shader.TileMode.MIRROR, android.graphics.Shader.TileMode.MIRROR)
                .also { m -> m.setLocalMatrix(android.graphics.Matrix().apply { setScale(2.5f, 2.5f) }); dissolveShader = m }
            // alpha' = k * (alpha - threshold): a hard, slightly soft edge moving through the noise.
            val k = 6f
            val th = amount * (1f + 1f / k) - 1f / k
            dissolveMatrix.set(floatArrayOf(
                0f, 0f, 0f, 0f, 255f,
                0f, 0f, 0f, 0f, 255f,
                0f, 0f, 0f, 0f, 255f,
                0f, 0f, 0f, k, -th * 255f * k,
            ))
            dissolvePaint.shader = sh
            dissolvePaint.color = 0xFFFFFFFF.toInt()
            dissolvePaint.colorFilter = android.graphics.ColorMatrixColorFilter(dissolveMatrix)
            canvas.drawRect(l, t, r, b, dissolvePaint)
        }
        canvas.restoreToCount(save)
    }

    /**
     * A hexagonal energy dome: a honeycomb that is brighter towards the rim (fresnel), a glowing
     * rim, and ripples running out from recent hits. [full] draws a whole bubble (the opponent's),
     * otherwise the upper half of the ellipse (mine, across the bottom of the screen). [a] 0..1.
     * [fade] > 0 dissolves it.
     */
    fun hexDome(canvas: Canvas, side: Int, cx: Float, cy: Float, rx: Float, ry: Float, full: Boolean, color: Int, a: Float, time: Float, fade: Float) {
        if (a <= 0.01f) return
        val top = cy - ry; val bottom = if (full) cy + ry else cy
        val save = if (fade > 0.01f && quality >= GraphicsQuality.MEDIUM) dissolveBegin(canvas, cx - rx - dp(20f), top - dp(20f), cx + rx + dp(20f), bottom + dp(20f)) else -1
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        clip.reset()
        if (full) clip.addOval(rect, Path.Direction.CW) else { clip.arcTo(rect, 180f, 180f, true); clip.close() }
        // Inner haze and fresnel: soft color filling the dome, brighter at the rim.
        canvas.save()
        canvas.clipPath(clip)
        glow(canvas, cx, cy, max(rx, ry) * 1.1f, color, 0.12f * a)
        if (SpellTex.ready) {
            val sh = hexShader ?: android.graphics.BitmapShader(SpellTex.hex, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT).also { hexShader = it }
            hexPaint.shader = sh
            // Honeycomb: faint everywhere, stronger in a band along the rim, slowly shimmering.
            val shimmer = 0.75f + 0.25f * sin(time * 3f)
            hexPaint.color = ParticleSystem.withAlpha(lighten(color, 0.3f), 0.22f * a * shimmer)
            canvas.drawRect(cx - rx, top, cx + rx, bottom, hexPaint)
            // The rim band: the honeycomb again inside a thick stroke along the edge.
            rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
            hexPaint.color = ParticleSystem.withAlpha(lighten(color, 0.5f), 0.45f * a)
            hexPaint.style = Paint.Style.STROKE
            hexPaint.strokeWidth = min(rx, ry) * 0.25f
            canvas.drawOval(rect, hexPaint)
            hexPaint.style = Paint.Style.FILL
            // Ripples: a ring of lit hexagons spreading from each recent hit.
            for (i in side * 3 until side * 3 + 3) {
                val t = ripT[i]
                if (t > 0.7f) continue
                val k = t / 0.7f
                val rr = dp(30f) + max(rx, ry) * 1.3f * k
                canvas.save()
                path.reset()
                path.addCircle(ripX[i], ripY[i], rr, Path.Direction.CW)
                path.addCircle(ripX[i], ripY[i], (rr - dp(34f)).coerceAtLeast(0f), Path.Direction.CCW)
                canvas.clipPath(path)
                hexPaint.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), 0.9f * (1f - k) * a)
                canvas.drawRect(cx - rx, top, cx + rx, bottom, hexPaint)
                canvas.restore()
                glow(canvas, ripX[i], ripY[i], dp(60f) * (1f - k * 0.5f), color, 0.6f * (1f - k))
            }
        }
        canvas.restore()
        // The rim itself: a wide soft line and a bright thin one.
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        addStroke.strokeWidth = dp(14f)
        addStroke.color = ParticleSystem.withAlpha(color, 0.2f * a)
        if (full) canvas.drawOval(rect, addStroke) else canvas.drawArc(rect, 180f, 180f, false, addStroke)
        addStroke.strokeWidth = dp(3f)
        addStroke.color = ParticleSystem.withAlpha(lighten(color, 0.55f), 0.95f * a)
        if (full) canvas.drawOval(rect, addStroke) else canvas.drawArc(rect, 180f, 180f, false, addStroke)
        // A highlight sliding around the rim.
        val ang = (if (full) time * 1.3f else 3.1416f + (0.5f + 0.5f * sin(time * 0.9f)) * 3.1416f)
        glow(canvas, cx + cos(ang) * rx, cy + sin(ang) * ry, dp(26f), 0xFFFFFFFF.toInt(), 0.55f * a)
        if (save >= 0) dissolveEnd(canvas, save, cx - rx - dp(20f), top - dp(20f), cx + rx + dp(20f), bottom + dp(20f), fade)
    }

    /**
     * A vortex: two flattened spirals turning against each other, a dark eye, and a stream of motes
     * pulled in from the rim. [r] is its radius.
     */
    fun vortex(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, glowColor: Int, a: Float, time: Float) {
        if (a <= 0.01f) return
        glow(canvas, cx, cy, r * 1.4f, color, 0.25f * a)
        if (SpellTex.ready) {
            canvas.save()
            canvas.scale(1f, 0.5f, cx, cy)
            spriteRot(canvas, SpellTex.frame(SpellTex.swirl, time, 30f), cx, cy, r * 1.25f, r * 1.25f, time * 260f, color, 0.85f * a)
            spriteRot(canvas, SpellTex.frame(SpellTex.swirl, time, 30f, 6), cx, cy, r * 0.85f, r * 0.85f, -time * 380f, glowColor, 0.7f * a)
            canvas.restore()
        }
        // The eye.
        rect.set(cx - r * 0.2f, cy - r * 0.1f, cx + r * 0.2f, cy + r * 0.1f)
        fill.color = ParticleSystem.withAlpha(0xFF0A0614.toInt(), 0.7f * a)
        canvas.drawOval(rect, fill)
        // Motes spiralling inwards (analytic, nothing to spawn).
        val n = (28 * detail).toInt()
        for (i in 0 until n) {
            val ph = (time * 0.7f + i / n.toFloat()) % 1f
            val rr = r * (1.15f - ph)
            val an = ph * 7f + i * 2.4f + time * 2f
            glow(canvas, cx + cos(an) * rr, cy + sin(an) * rr * 0.5f, dp(5f) + r * 0.03f, if (i % 3 == 0) 0xFFFFFFFF.toInt() else glowColor, a * ph * (1f - ph) * 3.2f)
        }
    }

    /**
     * Healing at ([x], [y]): a column of light pours down, green-gold motes rise, and a ring of
     * runes turns on the floor. Pooled with the blasts.
     */
    fun heal(x: Float, y: Float, color: Int, strength: Float) {
        val b = blasts.firstOrNull { !it.alive } ?: return
        b.alive = true; b.heal = true; b.reaction = null; b.x = x; b.y = y; b.t = 0f
        b.size = dp(80f + 40f * strength.coerceIn(0f, 1f)); b.life = 1.5f; b.color = color; b.seed = Random.nextInt(1000); b.pieces = 0
    }

    private fun drawHeal(canvas: Canvas, b: Blast) {
        val u = b.t / b.life
        val x = b.x; val y = b.y; val s = b.size; val c = b.color
        val inA = (u / 0.15f).coerceAtMost(1f)
        val fade = inA * (1f - ((u - 0.6f) / 0.4f).coerceIn(0f, 1f))
        // The column of light from above.
        spriteRot(canvas, FxAssets.glow, x, y - s * 1.6f, s * 0.75f, s * 2.4f, 0f, c, 0.35f * fade)
        spriteRot(canvas, FxAssets.glow, x, y - s * 1.6f, s * 0.28f, s * 2.4f, 0f, 0xFFFFFFF0.toInt(), 0.45f * fade)
        // Rays fanning down.
        for (i in -2..2) {
            spriteRot(canvas, FxAssets.glow, x + i * s * 0.28f, y - s * 1.2f, dp(5f), s * 1.8f, i * 7f, lighten(c, 0.5f), 0.3f * fade)
        }
        // The ring on the floor.
        canvas.save()
        canvas.scale(1f, 0.32f, x, y + s * 0.4f)
        runeRing(canvas, x, y + s * 0.4f, s * (0.9f + 0.2f * u), c, b.t * 70f, fade, 8)
        runeRing(canvas, x, y + s * 0.4f, s * 0.62f, lighten(c, 0.4f), -b.t * 110f, 0.8f * fade, 6)
        canvas.restore()
        // Rising motes and little plus signs.
        val n = (22 * detail).toInt()
        for (i in 0 until n) {
            val ph = (u * 1.3f + i * 0.137f) % 1f
            val px = x + sin(i * 2.3f + b.seed) * s * 0.9f + sin(b.t * 3f + i) * dp(6f)
            val py = y + s * 0.5f - ph * s * 2.6f
            val a = fade * sin(ph * 3.1416f)
            if (i % 4 == 0) {
                line.strokeWidth = dp(2.4f)
                line.color = ParticleSystem.withAlpha(lighten(c, 0.6f), a)
                val l = dp(6f)
                canvas.drawLine(px - l, py, px + l, py, line); canvas.drawLine(px, py - l, px, py + l, line)
                glow(canvas, px, py, dp(12f), c, 0.5f * a)
            } else glow(canvas, px, py, dp(7f), if (i % 3 == 0) 0xFFFFF2B0.toInt() else c, a)
        }
    }

    // ------------------------------------------------------------------
    // Combos: two elements merging into a reaction
    // ------------------------------------------------------------------

    /** What two elements become together. */
    enum class Reaction { STEAM, STORM, MAGMA, MUD, BLOOM, BLIZZARD, PLASMA, WILDFIRE, ECLIPSE, CORRUPTION, RIFT, SANDSTORM, TWIN }

    companion object {
        private const val LEN = 16
        private const val MAX_TRAILS = 24
        private const val MAX_BLASTS = 16
        private const val PIECES = 16

        fun reactionOf(a: Element, b: Element): Reaction {
            fun has(x: Element, y: Element) = (a == x && b == y) || (a == y && b == x)
            fun any(x: Element) = a == x || b == x
            return when {
                a == b -> Reaction.TWIN
                has(Element.FIRE, Element.ICE) || has(Element.FIRE, Element.WATER) -> Reaction.STEAM
                has(Element.LIGHTNING, Element.WATER) || has(Element.LIGHTNING, Element.AIR) -> Reaction.STORM
                has(Element.FIRE, Element.EARTH) -> Reaction.MAGMA
                has(Element.EARTH, Element.WATER) -> Reaction.MUD
                has(Element.NATURE, Element.WATER) || has(Element.NATURE, Element.LIGHT) || has(Element.NATURE, Element.EARTH) -> Reaction.BLOOM
                has(Element.ICE, Element.AIR) || has(Element.ICE, Element.WATER) -> Reaction.BLIZZARD
                has(Element.FIRE, Element.LIGHTNING) || has(Element.ARCANE, Element.LIGHTNING) || has(Element.ICE, Element.LIGHTNING) -> Reaction.PLASMA
                has(Element.FIRE, Element.AIR) || has(Element.FIRE, Element.NATURE) -> Reaction.WILDFIRE
                has(Element.SHADOW, Element.LIGHT) -> Reaction.ECLIPSE
                any(Element.SHADOW) -> Reaction.CORRUPTION
                any(Element.ARCANE) || any(Element.TIME) -> Reaction.RIFT
                has(Element.EARTH, Element.AIR) -> Reaction.SANDSTORM
                else -> Reaction.TWIN
            }
        }
    }

    /**
     * The merging look of a shot carrying two elements: both colors braid around each other along
     * the trail and meet in the head, wrapped in what they make together (steam, a storm cloud,
     * magma...).
     */
    fun reaction(canvas: Canvas, id: Int, a: Element, b: Element, x: Float, y: Float, ca: Int, cb: Int, k: Float, time: Float) {
        val tr = trailOf(id)
        val r = dp(34f) * k
        // The braid: two streams twisting around the path, closing in towards the head.
        if (tr != null && tr.n > 2) {
            val nx = -sin(tr.angle); val ny = cos(tr.angle)
            for (i in tr.n - 1 downTo 1) {
                val f = i / tr.n.toFloat()
                val off = sin(i * 0.9f - time * 14f) * r * 0.7f * f
                val px = tr.x(i); val py = tr.y(i)
                glow(canvas, px + nx * off, py + ny * off, dp(9f) * k * (1f - f * 0.5f), ca, 0.8f * (1f - f))
                glow(canvas, px - nx * off, py - ny * off, dp(9f) * k * (1f - f * 0.5f), cb, 0.8f * (1f - f))
            }
        }
        val mix = ParticleSystem.lerpColor(ca, cb, 0.5f)
        if (!SpellTex.ready) { glow(canvas, x, y, r * 1.5f, mix, 0.5f); return }
        when (reactionOf(a, b)) {
            Reaction.STEAM -> for (i in 0 until 5) {
                val an = time * 2f + i * 1.2566f
                sprite(canvas, SpellTex.smoke[(i + id) % 4], x + cos(an) * r * 0.9f, y + sin(an) * r * 0.6f - r * 0.2f, r * (0.8f + 0.2f * sin(time * 3f + i)), 0xFFEAF2F8.toInt(), 0.5f, norm)
            }
            Reaction.STORM -> {
                sprite(canvas, SpellTex.frame(SpellTex.churn, time, 10f, id), x, y - r * 0.3f, r * 1.7f, 0xFF2A3446.toInt(), 0.85f, norm)
                sprite(canvas, SpellTex.frame(SpellTex.churn, time, 10f, id + 4), x, y - r * 0.4f, r * 1.3f, 0xFF4A5A74.toInt(), 0.6f, norm)
                if ((time * 9f + id).toInt() % 3 != 0) for (i in 0 until 2) {
                    val px = x + (Random.nextFloat() - 0.5f) * r * 1.6f
                    arc(canvas, px, y - r * 0.4f, px + (Random.nextFloat() - 0.5f) * r, y + r * 1.4f, ca, dp(1.8f), 1f, r * 0.2f)
                }
                glow(canvas, x, y - r * 0.3f, r * 1.2f, cb, 0.35f)
            }
            Reaction.MAGMA -> {
                glow(canvas, x, y, r * 2f, 0xFFFF5010.toInt(), 0.45f)
                sprite(canvas, SpellTex.frame(SpellTex.churn, time, 6f, id), x, y, r * 1.0f, 0xFF3A1A0A.toInt(), 0.9f, norm)
                sprite(canvas, SpellTex.frame(SpellTex.caustic, time, 10f, id), x, y, r * 0.95f, 0xFFFF7A20.toInt(), 0.9f)
            }
            Reaction.MUD -> {
                sprite(canvas, SpellTex.frame(SpellTex.churn, time, 8f, id), x, y, r * 1.3f, 0xFF5A4028.toInt(), 0.85f, norm)
                sprite(canvas, SpellTex.frame(SpellTex.caustic, time, 10f, id), x, y, r * 0.9f, cb, 0.35f)
            }
            Reaction.BLOOM -> for (i in 0 until 8) {
                val an = time * 3f + i * 0.785f
                leaf(canvas, x + cos(an) * r, y + sin(an) * r, dp(9f) * k, deg(an), if (i % 2 == 0) 0xFFFF9AD0.toInt() else 0xFFFFE070.toInt(), 0.95f)
            }
            Reaction.BLIZZARD -> {
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 40f, id), x, y, r * 1.5f, 0xFFF0FCFF.toInt(), 0.8f)
                for (i in 0 until 6) {
                    val an = time * 6f + i * 1.047f
                    shard(canvas, x + cos(an) * r * 1.1f, y + sin(an) * r * 0.8f, dp(7f) * k, deg(an) + time * 300f, ca, 1f)
                }
            }
            Reaction.PLASMA -> {
                sprite(canvas, SpellTex.frame(SpellTex.plasma, time, 34f, id), x, y, r * 1.4f, mix, 1f)
                for (i in 0 until 3) {
                    val an = Random.nextFloat() * 6.2832f
                    arc(canvas, x, y, x + cos(an) * r * 2f, y + sin(an) * r * 2f, if (i % 2 == 0) ca else cb, dp(1.6f), 1f, r * 0.3f)
                }
            }
            Reaction.WILDFIRE -> for (i in 0 until 4) {
                val an = time * 7f + i * 1.5708f
                spriteRot(canvas, SpellTex.frame(SpellTex.fire, time, 24f, i + id), x + cos(an) * r * 0.9f, y + sin(an) * r * 0.9f, r * 0.45f, r * 0.9f, deg(an), 0xFFFFFFFF.toInt(), 0.9f)
            }
            Reaction.ECLIPSE -> {
                glow(canvas, x, y, r * 2.2f, if (a == Element.LIGHT) ca else cb, 0.6f)
                addStroke.strokeWidth = dp(4f) * k
                addStroke.color = 0xFFFFF4D0.toInt()
                canvas.drawCircle(x, y, r * 0.72f, addStroke)
                fill.color = 0xFF050208.toInt()
                canvas.drawCircle(x, y, r * 0.68f, fill)
            }
            Reaction.CORRUPTION -> {
                val other = if (a == Element.SHADOW) cb else ca
                sprite(canvas, SpellTex.frame(SpellTex.churn, time, 12f, id), x, y, r * 1.5f, 0xFF08040E.toInt(), 0.7f, norm)
                for (i in 0 until 5) {
                    val an = time * 2.5f + i * 1.2566f
                    arc(canvas, x, y, x + cos(an) * r * 1.6f, y + sin(an) * r * 1.6f, other, dp(2f), 0.8f, r * 0.15f)
                }
            }
            Reaction.RIFT -> {
                runeRing(canvas, x, y, r * 1.3f, ca, time * 150f, 0.9f, 6)
                runeRing(canvas, x, y, r * 0.95f, cb, -time * 230f, 0.9f, 4)
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 30f, id), x, y, r * 1.1f, mix, 0.7f)
            }
            Reaction.SANDSTORM -> {
                sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 40f, id), x, y, r * 1.6f, 0xFFD8B070.toInt(), 0.75f)
                sprite(canvas, SpellTex.smoke[id.mod(4)], x, y, r * 1.4f, 0xFFB08850.toInt(), 0.4f, norm)
            }
            Reaction.TWIN -> {
                glow(canvas, x + cos(time * 9f) * r * 0.4f, y + sin(time * 9f) * r * 0.4f, r * 0.8f, ca, 0.8f)
                glow(canvas, x - cos(time * 9f) * r * 0.4f, y - sin(time * 9f) * r * 0.4f, r * 0.8f, cb, 0.8f)
            }
        }
        glow(canvas, x, y, r * 0.55f, lighten(mix, 0.5f), 0.8f)
    }

    /**
     * A legendary orb: the three elements of its spells circling a merged core, each drawn as its
     * own small body, with a three-colored braid behind.
     */
    fun legendary(canvas: Canvas, id: Int, elements: List<Element>, colors: IntArray, aura: Int, x: Float, y: Float, k: Float, time: Float) {
        val n = min(elements.size, colors.size)
        if (n == 0) return
        val tr = trailOf(id)
        val r = dp(46f) * k
        if (tr != null && tr.n > 2) {
            for (i in tr.n - 1 downTo 1) {
                val f = i / tr.n.toFloat()
                for (j in 0 until n) {
                    val an = i * 0.8f - time * 12f + j * 2.094f
                    glow(canvas, tr.x(i) + cos(an) * r * 0.6f * f, tr.y(i) + sin(an) * r * 0.6f * f, dp(10f) * k * (1f - f * 0.5f), colors[j], 0.75f * (1f - f))
                }
            }
        }
        // Three element colors averaged turn grey: the orb wears the combo's own color.
        val mix = aura
        glow(canvas, x, y, r * 2.2f, mix, 0.35f)
        if (SpellTex.ready) {
            sprite(canvas, SpellTex.frame(SpellTex.swirl, time, 30f, id), x, y, r * 1.5f, mix, 0.8f)
            for (j in 0 until n) {
                val an = time * 5f + j * 2.094f
                bodyOf(canvas, elements[j], x + cos(an) * r, y + sin(an) * r * 0.8f, an + 1.5708f, colors[j], k * 0.55f, time, id + j * 11)
            }
            sprite(canvas, SpellTex.frame(SpellTex.plasma, time, 30f, id), x, y, r * 0.7f, lighten(mix, 0.2f), 0.85f)
        }
        glow(canvas, x, y, r * 0.3f, lighten(mix, 0.5f), 0.7f)
    }

    /** The impact of a merged shot: what its two elements make together, on top of each element's own blast. */
    fun reactionBlast(a: Element, b: Element, x: Float, y: Float, ca: Int, cb: Int, strength: Float) {
        val bl = blasts.firstOrNull { !it.alive } ?: return
        bl.alive = true; bl.heal = false; bl.reaction = reactionOf(a, b); bl.e = a
        bl.x = x; bl.y = y; bl.t = 0f
        bl.size = dp(80f + 70f * strength.coerceIn(0f, 1f))
        bl.life = when (bl.reaction) { Reaction.STEAM, Reaction.STORM, Reaction.MUD, Reaction.SANDSTORM -> 2f; else -> 1.2f }
        bl.color = ca; bl.color2 = cb; bl.seed = Random.nextInt(1000); bl.pieces = 0
    }

    private fun drawReaction(canvas: Canvas, b: Blast) {
        val u = b.t / b.life
        val x = b.x; val y = b.y; val s = b.size
        val inA = (b.t / 0.12f).coerceAtMost(1f)
        val fade = inA * (1f - u)
        val out = 1f - (1f - u) * (1f - u)
        val mix = ParticleSystem.lerpColor(b.color, b.color2, 0.5f)
        // Both colors spiral out of the hit and meet: two arms each.
        for (arm in 0 until 4) {
            val c = if (arm % 2 == 0) b.color else b.color2
            for (j in 0 until 6) {
                val t = j / 6f
                val an = arm * 1.5708f + t * 2.2f + b.t * 4f
                val d = s * (0.2f + 1.6f * out) * t
                glow(canvas, x + cos(an) * d, y + sin(an) * d * 0.7f, dp(10f) * (1f - t * 0.5f), c, 0.7f * fade * (1f - t * 0.5f))
            }
        }
        if (!SpellTex.ready) return
        when (b.reaction ?: return) {
            Reaction.STEAM -> for (i in 0 until (9 * detail).toInt().coerceAtLeast(4)) {
                val an = i * 0.7f + b.seed
                val d = s * (0.3f + 1.3f * out) * (0.6f + (i % 3) * 0.2f)
                sprite(canvas, SpellTex.smoke[(i + b.seed) % 4], x + cos(an) * d, y + sin(an) * d * 0.5f - s * 0.8f * u, s * (0.45f + 0.7f * out), 0xFFF2F6FA.toInt(), 0.6f * fade, norm)
            }
            Reaction.STORM -> {
                val cy = y - s * 1.3f
                sprite(canvas, SpellTex.frame(SpellTex.churn, b.t, 8f, b.seed), x, cy, s * (1.2f + 0.6f * out), 0xFF242C3C.toInt(), 0.9f * fade, norm)
                sprite(canvas, SpellTex.frame(SpellTex.churn, b.t, 8f, b.seed + 5), x + s * 0.4f, cy + s * 0.1f, s * (0.9f + 0.5f * out), 0xFF3A4660.toInt(), 0.8f * fade, norm)
                // Strikes from the cloud at three moments, and rain.
                for (k in 0 until 3) {
                    val at = 0.12f + k * 0.22f
                    if (u in at..at + 0.08f) {
                        val px = x + (k - 1) * s * 0.4f
                        arc(canvas, px, cy + s * 0.3f, x + (k - 1) * s * 0.15f, y, b.color, dp(2.4f), 1f, s * 0.15f)
                        glow(canvas, x, y, s * 0.8f, b.color, 0.5f)
                    }
                }
                line.strokeWidth = dp(1.4f)
                line.color = ParticleSystem.withAlpha(b.color2, 0.45f * fade)
                for (i in 0 until (14 * detail).toInt()) {
                    val rx = x + ((i * 53 + b.seed) % 100 - 50) / 50f * s * 1.1f
                    val ry = cy + s * 0.3f + ((b.t * 900f + i * 37f) % (s * 1.6f))
                    canvas.drawLine(rx, ry, rx - dp(3f), ry + dp(14f), line)
                }
            }
            Reaction.MAGMA -> {
                canvas.save(); canvas.scale(1f, 0.35f, x, y + s * 0.5f)
                sprite(canvas, SpellTex.frame(SpellTex.caustic, b.t, 6f, b.seed), x, y + s * 0.5f, s * (0.8f + 0.6f * out), 0xFFFF6A10.toInt(), 0.9f * fade)
                canvas.restore()
                for (i in 0 until 6) {
                    val an = 3.4f + i * 0.5f
                    val d = s * 1.3f * out
                    glow(canvas, x + cos(an) * d, y + sin(an) * d + s * 1.6f * u * u, dp(9f), 0xFFFFA030.toInt(), fade)
                }
            }
            Reaction.MUD -> for (i in 0 until 6) {
                val an = i * 1.047f + b.seed
                sprite(canvas, SpellTex.smoke[(i + b.seed) % 4], x + cos(an) * s * out, y + s * 0.3f + sin(an) * s * 0.3f * out, s * 0.5f, 0xFF5A4028.toInt(), 0.7f * fade, norm)
            }
            Reaction.BLOOM -> for (i in 0 until (16 * detail).toInt()) {
                val an = i * 0.393f + b.seed
                val d = s * (0.3f + 1.4f * out)
                leaf(canvas, x + cos(an) * d, y + sin(an) * d * 0.8f, dp(9f), deg(an) + b.t * 200f, if (i % 2 == 0) 0xFFFF9AD0.toInt() else 0xFFFFE070.toInt(), fade)
            }
            Reaction.BLIZZARD -> {
                sprite(canvas, SpellTex.frame(SpellTex.swirl, b.t, 40f, b.seed), x, y, s * (0.8f + 1.4f * out), 0xFFF0FCFF.toInt(), 0.8f * fade)
                for (i in 0 until 10) {
                    val an = i * 0.628f + b.t * 5f
                    val d = s * (0.4f + 1.3f * out)
                    shard(canvas, x + cos(an) * d, y + sin(an) * d * 0.7f, dp(8f), deg(an) + b.t * 400f, b.color, fade)
                }
            }
            Reaction.PLASMA -> {
                sprite(canvas, SpellTex.frame(SpellTex.plasma, b.t, 40f, b.seed), x, y, s * (0.7f + 0.7f * out), mix, fade)
                if (u < 0.5f) for (i in 0 until 6) {
                    val an = Random.nextFloat() * 6.2832f
                    arc(canvas, x, y, x + cos(an) * s * 1.8f, y + sin(an) * s * 1.4f, if (i % 2 == 0) b.color else b.color2, dp(2f), 1f - u * 2f, s * 0.2f)
                }
            }
            Reaction.WILDFIRE -> for (i in 0 until 8) {
                val an = i * 0.785f + b.t * 6f
                val d = s * (0.3f + 1.2f * out)
                spriteRot(canvas, SpellTex.frame(SpellTex.fire, b.t, 24f, i), x + cos(an) * d, y + sin(an) * d * 0.7f, s * 0.35f, s * 0.7f, deg(an), 0xFFFFFFFF.toInt(), fade)
            }
            Reaction.ECLIPSE -> {
                val light = if (b.e == Element.LIGHT) b.color else b.color2
                glow(canvas, x, y, s * (1.2f + 1.8f * out), light, 0.6f * fade)
                for (i in 0 until 12) {
                    val an = i * 0.5236f
                    spriteRot(canvas, FxAssets.glow, x + cos(an) * s * 1.1f, y + sin(an) * s * 1.1f, s * 0.6f * out + dp(4f), dp(3f), deg(an), light, 0.7f * fade)
                }
                fill.color = ParticleSystem.withAlpha(0xFF050208.toInt(), fade)
                canvas.drawCircle(x, y, s * (0.5f + 0.4f * out), fill)
                addStroke.strokeWidth = dp(3f); addStroke.color = ParticleSystem.withAlpha(0xFFFFF4D0.toInt(), fade)
                canvas.drawCircle(x, y, s * (0.5f + 0.4f * out), addStroke)
            }
            Reaction.CORRUPTION -> {
                sprite(canvas, SpellTex.frame(SpellTex.churn, b.t, 10f, b.seed), x, y, s * (0.8f + out), 0xFF08040E.toInt(), 0.75f * fade, norm)
                val other = if (b.e == Element.SHADOW) b.color2 else b.color
                if (u < 0.7f) for (i in 0 until 7) {
                    val an = i * 0.9f + b.seed
                    arc(canvas, x, y, x + cos(an) * s * 1.7f * out, y + sin(an) * s * 1.3f * out, other, dp(2f), fade, s * 0.12f)
                }
            }
            Reaction.RIFT -> {
                runeRing(canvas, x, y, s * (0.5f + 0.7f * out), b.color, b.t * 200f, fade, 8)
                runeRing(canvas, x, y, s * (0.35f + 0.5f * out), b.color2, -b.t * 300f, fade, 6)
                fill.color = ParticleSystem.withAlpha(0xFF0A0616.toInt(), 0.8f * fade * (1f - u))
                rect.set(x - s * 0.5f * (1f - u), y - s * 0.12f, x + s * 0.5f * (1f - u), y + s * 0.12f)
                canvas.drawOval(rect, fill)
            }
            Reaction.SANDSTORM -> {
                sprite(canvas, SpellTex.frame(SpellTex.swirl, b.t, 40f, b.seed), x, y, s * (1f + 1.2f * out), 0xFFD8B070.toInt(), 0.75f * fade)
                for (i in 0 until 5) sprite(canvas, SpellTex.smoke[(i + b.seed) % 4], x + (i - 2) * s * 0.5f * out, y + s * 0.2f, s * 0.6f, 0xFFB08850.toInt(), 0.5f * fade, norm)
            }
            Reaction.TWIN -> glow(canvas, x, y, s * (0.8f + out), mix, 0.5f * fade)
        }
    }

}
