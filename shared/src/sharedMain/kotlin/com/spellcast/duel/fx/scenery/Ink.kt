package com.spellcast.duel.fx.scenery

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.fx.FxAssets
import com.spellcast.duel.fx.ParticleSystem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal fun mix(a: Int, b: Int, t: Float) = ParticleSystem.lerpColor(a or (0xFF shl 24), b or (0xFF shl 24), t.coerceIn(0f, 1f))
internal fun light(c: Int, t: Float) = mix(c, 0xFFFFFFFF.toInt(), t)
internal fun dark(c: Int, t: Float) = mix(c, 0xFF000000.toInt(), t)
internal fun fade(c: Int, a: Float) = (((a.coerceIn(0f, 1f)) * 255f).toInt() shl 24) or (c and 0xFFFFFF)
internal fun rgb(v: Int) = v or (0xFF shl 24)

/**
 * The brush the scenery is painted with. Coordinates are 1/400 of the scene's width; [H] is the
 * scene's height in them. Every solid shape gets a light side and a dark side, a texture, shade at
 * its foot and a lit rim; [haze] pushes everything toward the color of the air (far = lighter, softer).
 */
internal class Ink(val c: Canvas, val H: Float, seed: Int) {
    val rnd = Random(seed)
    fun r(a: Float, b: Float) = a + (b - a) * rnd.nextFloat()

    /** Where the light is (a point: things turn their lit side to it). */
    var sunX = 60f
    var sunY = -100f
    var sun = 0xFFFFFFFF.toInt()
    var hazeColor = 0
    var haze = 0f
    /** Strength of the lit rims. */
    var rimK = 1f
    /** How dark the dark sides get. */
    var shadeK = 1f

    /** Where the opponent stands (the top of the dais) and where the ground meets the scenery. */
    var gy = H * 0.297f
    var hz = gy + 44f
    /** The depth layer being painted (see [Stage]) and the list of living things to add to. */
    var layer = 0
    var live: Live? = null
    /** Pixels in one unit. */
    var res = 1f

    fun air(col: Int) = if (haze <= 0f) rgb(col) else mix(col, hazeColor, haze)

    val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    val add = FxAssets.additive()
    private val bmp = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val b = RectF()
    private val m = Matrix()
    private val dst = RectF()

    inline fun path(f: Path.() -> Unit) = Path().apply(f)
    fun poly(vararg p: Float) = path { moveTo(p[0], p[1]); for (i in 2 until p.size - 1 step 2) lineTo(p[i], p[i + 1]); close() }

    // ---------------------------------------------------------------- basics

    fun flat(p: Path, col: Int, a: Float = 1f) { fill.shader = null; fill.color = fade(air(col), a); c.drawPath(p, fill) }
    fun raw(p: Path, col: Int, a: Float = 1f) { fill.shader = null; fill.color = fade(col, a); c.drawPath(p, fill) }
    fun rect(l: Float, t: Float, r: Float, bt: Float, col: Int, a: Float = 1f) { fill.shader = null; fill.color = fade(air(col), a); c.drawRect(l, t, r, bt, fill) }
    fun oval(x: Float, y: Float, rx: Float, ry: Float, col: Int, a: Float = 1f) { fill.shader = null; fill.color = fade(air(col), a); dst.set(x - rx, y - ry, x + rx, y + ry); c.drawOval(dst, fill) }
    inline fun stroke(col: Int, w: Float, a: Float = 1f, f: Path.() -> Unit) = strokeP(path(f), col, w, a)
    fun strokeP(p: Path, col: Int, w: Float, a: Float = 1f) { line.shader = null; line.strokeWidth = w; line.color = fade(air(col), a); c.drawPath(p, line) }

    /** A vertical gradient over the whole width. */
    fun sky(y0: Float, y1: Float, vararg cols: Int) {
        fill.color = -1
        fill.shader = LinearGradient(0f, y0, 0f, y1, if (cols.size == 1) intArrayOf(cols[0], cols[0]) else cols.copyOf(), null, Shader.TileMode.CLAMP)
        c.drawRect(-80f, min(y0, y1), 480f, max(y0, y1), fill)
        fill.shader = null
    }

    /** Light added around a point. */
    fun glow(x: Float, y: Float, r: Float, col: Int, a: Float, ry: Float = r) {
        add.shader = null
        add.color = fade(col, a)
        dst.set(x - r, y - ry, x + r, y + ry)
        c.drawBitmap(FxAssets.glow, null, dst, add)
    }

    /** A soft patch of color (mist, shade) that covers instead of adding light. */
    fun soft(x: Float, y: Float, rx: Float, ry: Float, col: Int, a: Float) {
        bmp.color = fade(col, a)
        dst.set(x - rx, y - ry, x + rx, y + ry)
        c.drawBitmap(FxAssets.puff, null, dst, bmp)
        bmp.color = -1
    }

    /** Air in front of everything painted so far, thickest at [y]. */
    fun mist(y: Float, h: Float, col: Int, a: Float) {
        fill.color = -1
        fill.shader = LinearGradient(0f, y - h, 0f, y + h, intArrayOf(fade(col, 0f), fade(col, a), fade(col, 0f)), null, Shader.TileMode.CLAMP)
        c.drawRect(-80f, y - h, 480f, y + h, fill)
        fill.shader = null
    }

    private fun tile(t: Bitmap, span: Float, ox: Float = 0f, oy: Float = 0f, sy: Float = 1f, rot: Float = 0f): BitmapShader {
        val sh = BitmapShader(t, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        m.reset(); m.setScale(span / t.width, span * sy / t.width)
        if (rot != 0f) m.postRotate(rot)
        m.postTranslate(ox, oy)
        sh.setLocalMatrix(m)
        return sh
    }

    fun texture(p: Path, t: Tex, a: Float, span: Float = 110f, sy: Float = 1f, rot: Float = 0f) {
        fill.shader = tile(t.tile, span, r(0f, span), r(0f, span), sy, rot)
        fill.color = fade(-1, a * (1f - haze * 0.75f))
        c.drawPath(p, fill)
        fill.shader = null
    }

    /** One of the masks of [Tex] over a rectangle in [col] (added light when [lit]). */
    fun veil(t: Bitmap, l: Float, tp: Float, r: Float, bt: Float, col: Int, a: Float, span: Float, sy: Float = 1f, lit: Boolean = true) {
        val q = if (lit) add else fill
        q.shader = tile(t, span, r(0f, span), r(0f, span), sy)
        q.color = -1
        q.colorFilter = android.graphics.PorterDuffColorFilter(rgb(col), android.graphics.PorterDuff.Mode.SRC_IN)
        q.alpha = (a * 255f).toInt().coerceIn(0, 255)
        c.drawRect(l, tp, r, bt, q)
        q.colorFilter = null; q.shader = null; q.alpha = 255
    }

    private fun bounds(p: Path) = b.also { p.computeBounds(it, true) }

    /** Light and dark over a shape according to where the light is. */
    private fun shaded(p: Path, base: Int, lit: Float, shade: Float) {
        bounds(p)
        val cx = b.centerX(); val cy = b.centerY()
        var dx = sunX - cx; var dy = sunY - cy
        val d = max(1f, hypot(dx, dy)); dx /= d; dy /= d
        val half = (abs(dx) * b.width() + abs(dy) * b.height()) * 0.5f + 0.5f
        val k = shade * shadeK
        fill.color = -1
        fill.shader = LinearGradient(
            cx + dx * half, cy + dy * half, cx - dx * half, cy - dy * half,
            intArrayOf(air(mix(light(base, lit * 0.6f), sun, lit * 0.5f)), air(base), air(dark(base, k * 0.55f)), air(dark(base, k))), floatArrayOf(0f, 0.35f, 0.72f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawPath(p, fill)
        fill.shader = null
    }

    /** Shade gathering at the foot of a shape (it stands on something). */
    fun foot(p: Path, a: Float, from: Float = 0.55f) {
        bounds(p)
        fill.color = -1
        fill.shader = LinearGradient(0f, b.top + b.height() * from, 0f, b.bottom, 0, fade(air(dark(hazeColor, 0.75f)), a), Shader.TileMode.CLAMP)
        c.drawPath(p, fill)
        fill.shader = null
    }

    /** A line of light along the edges that face the light. */
    fun rim(p: Path, col: Int, w: Float, a: Float) {
        bounds(p)
        var dx = sunX - b.centerX(); var dy = sunY - b.centerY()
        val d = max(1f, hypot(dx, dy)); dx /= d; dy /= d
        c.save()
        c.clipPath(p)
        c.translate(-dx * w * 0.55f, -dy * w * 0.55f)
        line.shader = null
        line.strokeWidth = w; line.color = fade(col, a * rimK * (1f - haze * 0.6f) * 0.55f); c.drawPath(p, line)
        line.strokeWidth = w * 0.45f; line.color = fade(light(col, 0.35f), a * rimK * (1f - haze * 0.6f)); c.drawPath(p, line)
        c.restore()
    }

    /** The full treatment: tones, texture, shade at the foot, lit rim. */
    fun body(p: Path, base: Int, tex: Tex? = Tex.STONE, texA: Float = 0.5f, span: Float = 110f, lit: Float = 0.35f, shade: Float = 0.6f, rimA: Float = 0.6f, rimW: Float = 2.2f, ao: Float = 0.45f, sy: Float = 1f, rot: Float = 0f) {
        shaded(p, base, lit, shade)
        if (tex != null) texture(p, tex, texA, span, sy, rot)
        if (ao > 0f) foot(p, ao)
        if (rimA > 0f) rim(p, sun, rimW, rimA)
    }

    /** Shadow of something standing at (x, y). */
    fun contact(x: Float, y: Float, rx: Float, a: Float = 0.55f, ry: Float = rx * 0.22f) = soft(x, y, rx * 1.35f, ry * 1.7f, dark(hazeColor, 0.85f), a)

    // ---------------------------------------------------------------- land

    /** A mountain range: every peak has a lit face and a dark one, with [snow] on top. */
    fun range(y: Float, amp: Float, peaks: Int, base: Int, snow: Int = 0, snowK: Float = 0.35f, tex: Tex = Tex.ROCK, texA: Float = 0.5f, bottom: Float = y + amp * 0.6f, x0: Float = -40f, x1: Float = 440f) {
        val step = (x1 - x0) / peaks
        for (i in (0..peaks).sortedBy { if (it % 2 == 0) 0 else 1 }) {
            val px = x0 + step * (i + r(-0.25f, 0.25f))
            val ph = amp * r(0.5f, 1f)
            val wL = step * r(0.9f, 1.5f); val wR = step * r(0.9f, 1.5f)
            peak(px, y - ph, px - wL, px + wR, bottom, base, snow, snowK, tex, texA)
        }
    }

    fun peak(px: Float, py: Float, xl: Float, xr: Float, bottom: Float, base: Int, snow: Int, snowK: Float, tex: Tex = Tex.ROCK, texA: Float = 0.5f) {
        val n = 7
        fun edge(xe: Float) = Array(n + 1) { k -> val t = k / n.toFloat(); val j = if (k in 1 until n) 1f else 0f
            floatArrayOf(px + (xe - px) * (t + r(-0.05f, 0.05f) * j), py + (bottom - py) * (Math.pow(t.toDouble(), 0.85).toFloat() + r(-0.03f, 0.03f) * j)) }
        val left = edge(xl); val right = edge(xr)
        // The ridge between the faces zigzags down.
        val ridge = Array(n + 1) { k -> val t = k / n.toFloat(); floatArrayOf(px + (if (k % 2 == 0) -1 else 1) * (xr - xl) * 0.045f * (if (k == 0) 0f else 1f) + (xr - xl) * 0.05f * t, py + (bottom - py) * t) }
        val whole = path { moveTo(px, py); for (e in left) lineTo(e[0], e[1]); for (e in right.reversed()) lineTo(e[0], e[1]); close() }
        val litLeft = sunX < px
        shaded(whole, base, 0.3f, 0.5f)
        texture(whole, tex, texA, 130f)
        val darkSide = path { moveTo(px, py); for (e in ridge) lineTo(e[0], e[1]); for (e in (if (litLeft) right else left).reversed()) lineTo(e[0], e[1]); close() }
        raw(darkSide, dark(air(base), 0.75f), 0.5f * (1f - haze * 0.5f))
        // Spurs: small ridges leaving the main one.
        for (k in 1 until n - 1) {
            val e = ridge[k]; val s = if (litLeft) -1f else 1f; val len = (bottom - py) * 0.22f * r(0.6f, 1.2f)
            raw(poly(e[0], e[1], e[0] + s * len * 0.75f, e[1] + len, e[0] + s * len * 0.1f, e[1] + len * 0.8f), dark(air(base), 0.7f), 0.28f * (1f - haze * 0.5f))
        }
        if (snow != 0) {
            val k = snowK
            val cut = path {
                moveTo(px, py)
                val a = left[2]; val z = right[2]
                lineTo(px + (a[0] - px) * k * 2f, py + (a[1] - py) * k * 2f)
                val m = 9
                for (i in 1 until m) {
                    val t = i / m.toFloat()
                    val x = px + (a[0] - px) * k * 2f * (1 - t) + (z[0] - px) * k * 2f * t
                    lineTo(x, py + (a[1] - py) * k * (if (i % 2 == 0) 1.5f else 2.9f) * r(0.8f, 1.15f))
                }
                lineTo(px + (z[0] - px) * k * 2f, py + (z[1] - py) * k * 2f); close()
            }
            shaded(cut, snow, 0.5f, 0.35f)
            c.save(); c.clipPath(cut); raw(darkSide, mix(dark(air(snow), 0.45f), hazeColor, 0.35f), 0.7f); c.restore()
        }
        rim(whole, sun, 1.6f, 0.5f)
        // Air gathers at the foot.
        fill.color = -1
        fill.shader = LinearGradient(0f, py + (bottom - py) * 0.3f, 0f, bottom, fade(hazeColor, 0f), fade(hazeColor, 0.35f + haze * 0.4f), Shader.TileMode.CLAMP)
        c.drawPath(whole, fill); fill.shader = null
    }

    /** Rolling ground with a soft lit top. Returns the height function's path. */
    fun hill(y: Float, amp: Float, base: Int, tex: Tex = Tex.SAND, texA: Float = 0.4f, waves: Float = 1.3f, bottom: Float = H, span: Float = 120f, sharp: Boolean = false): Path {
        val ph = r(0f, 6.28f); val ph2 = r(0f, 6.28f)
        fun hy(x: Float): Float { val s = sin(x / 400f * 6.283f * waves + ph); return y - amp * (if (sharp) 1f - abs(s) * 1.6f else s) * 0.6f - amp * 0.4f * sin(x / 400f * 6.283f * waves * 2.3f + ph2) }
        val p = path { moveTo(-60f, bottom); var x = -60f; while (x <= 460f) { lineTo(x, hy(x)); x += 5f }; lineTo(460f, bottom); close() }
        body(p, base, tex, texA, span, 0.35f, 0.45f, 0.6f, 2f, 0.3f)
        return p
    }

    /** A faceted boulder. */
    fun rock(x: Float, y: Float, w: Float, h: Float, base: Int, tex: Tex = Tex.ROCK, top: Int = 0) {
        contact(x, y, w * 0.6f)
        val n = 9
        val pts = Array(n + 1) { i -> val t = i / n.toFloat(); val a = PI.toFloat() * (1f - t); val k = r(0.82f, 1.1f)
            floatArrayOf(x + cos(a) * w / 2f * k, y - sin(a) * h * k * (if (i == 0 || i == n) 0f else 1f)) }
        val p = path { moveTo(pts[0][0], y); for (q in pts) lineTo(q[0], q[1]); lineTo(pts[n][0], y); close() }
        body(p, base, tex, 0.65f, 90f, 0.35f, 0.65f, 0.75f, 1.8f)
        val mx = x + r(-0.12f, 0.12f) * w; val my = y - h * r(0.42f, 0.6f)
        // Facets away from the light.
        for (i in 0 until n) {
            val a = pts[i]; val z = pts[i + 1]
            val away = ((a[0] + z[0]) / 2f - x) * (sunX - x) < 0f
            raw(poly(mx, my, a[0], a[1], z[0], z[1]), if (away) 0xFF000000.toInt() else sun, if (away) r(0.08f, 0.24f) else r(0f, 0.09f))
        }
        if (top != 0) capping(p, top, y - h * 0.62f, h * 0.16f)
    }

    /** Snow, moss or sand lying on the top of a shape. */
    fun capping(p: Path, col: Int, level: Float, drip: Float) {
        c.save(); c.clipPath(p)
        val q = path {
            moveTo(-60f, level - 400f); lineTo(-60f, level)
            var x = -60f; while (x < 460f) { val w = r(5f, 12f); quadTo(x + w / 2f, level + drip * r(0.2f, 1.3f), x + w, level + r(-0.2f, 0.2f) * drip); x += w }
            lineTo(460f, level - 400f); close()
        }
        raw(q, air(dark(col, 0.35f)), 0.95f)
        c.translate(0f, -drip * 0.35f)
        raw(q, air(col), 1f)
        c.restore()
        rim(p, light(col, 0.5f), 1.6f, 0.6f)
    }

    /** A cluster of crystals growing from (x, y). */
    fun crystals(x: Float, y: Float, size: Float, col: Int, n: Int = 5, lean: Float = 0f, glowA: Float = 0.5f) {
        if (glowA > 0f) glow(x, y - size * 0.4f, size * 1.3f, col, glowA * 0.55f)
        for (i in 0 until n) {
            val t = if (n == 1) 0f else (i / (n - 1f) - 0.5f) * 2f
            val a = lean + t * 0.85f + r(-0.12f, 0.12f)
            crystal(x + t * size * 0.22f, y, size * (1f - abs(t) * 0.5f) * r(0.8f, 1.05f), a, size * r(0.13f, 0.2f), col)
        }
        crystal(x, y, size * r(0.9f, 1.1f), lean + r(-0.1f, 0.1f), size * 0.2f, col)
    }

    /** One crystal: [ang] 0 points up. */
    fun crystal(x: Float, y: Float, len: Float, ang: Float, w: Float, col: Int) {
        c.save(); c.translate(x, y); c.rotate(ang * 57.3f)
        val tip = w * 1.5f
        val whole = poly(-w / 2f, 0f, -w / 2f * 1.1f, -len + tip, 0f, -len, w / 2f * 1.05f, -len + tip * 0.8f, w / 2f * 0.9f, 0f)
        val litLeft = sunX < x
        fill.color = -1
        fill.shader = LinearGradient(0f, 0f, 0f, -len, intArrayOf(air(dark(col, 0.7f)), air(dark(col, 0.25f)), air(light(col, 0.45f))), null, Shader.TileMode.CLAMP)
        c.drawPath(whole, fill); fill.shader = null
        texture(whole, Tex.CRYSTAL, 0.35f, 46f)
        val fl = -w * 0.12f; val fr = w * 0.2f
        raw(poly(-w / 2f, 0f, -w / 2f * 1.1f, -len + tip, 0f, -len, fl, -len + tip * 1.2f, fl, 0f), if (litLeft) light(air(col), 0.7f) else 0xFF000000.toInt(), if (litLeft) 0.35f else 0.3f)
        raw(poly(w / 2f * 0.9f, 0f, w / 2f * 1.05f, -len + tip * 0.8f, 0f, -len, fr, -len + tip * 1.1f, fr, 0f), if (litLeft) 0xFF000000.toInt() else light(air(col), 0.7f), if (litLeft) 0.34f else 0.35f)
        strokeP(path { moveTo(fl, 0f); lineTo(fl, -len + tip * 1.2f); lineTo(0f, -len); lineTo(fr, -len + tip * 1.1f); lineTo(fr, 0f) }, light(col, 0.75f), 0.7f, 0.6f)
        strokeP(whole, light(col, 0.6f), 0.6f, 0.45f)
        c.restore()
    }

    /** Hanging (or, with [up], standing) stone or ice teeth between x0 and x1. */
    fun teeth(x0: Float, x1: Float, y: Float, len: Float, n: Int, base: Int, tex: Tex = Tex.ROCK, up: Boolean = false, tipGlow: Int = 0) {
        for (i in (0 until n).shuffled(rnd)) {
            val x = x0 + (x1 - x0) * (i + r(0.1f, 0.9f)) / n
            val w = (x1 - x0) / n * r(0.8f, 1.7f); val l = len * r(0.35f, 1f) * (if (up) -1f else 1f)
            val bend = r(-0.12f, 0.12f) * w
            val p = path { moveTo(x - w / 2, y); quadTo(x - w * 0.16f, y + l * 0.35f, x + bend, y + l); quadTo(x + w * 0.2f, y + l * 0.3f, x + w / 2, y); close() }
            body(p, base, tex, 0.6f, 80f, 0.3f, 0.7f, 0.6f, 1.5f, 0f)
            raw(path { moveTo(x + w * 0.05f, y); quadTo(x + w * 0.06f, y + l * 0.4f, x + bend, y + l); quadTo(x + w * 0.2f, y + l * 0.3f, x + w / 2, y); close() }, 0xFF000000.toInt(), if (sunX < x) 0.3f else 0.12f)
            if (tipGlow != 0) glow(x + bend, y + l * 0.92f, w * 0.5f, tipGlow, 0.4f)
        }
    }

    // ---------------------------------------------------------------- built things

    /** A round column: base, shaft with flutes, capital. Broken off when [broken]. */
    fun column(x: Float, base: Float, top: Float, rad: Float, col: Int, tex: Tex = Tex.STONE, flutes: Int = 5, broken: Boolean = false, band: Int = 0, plain: Boolean = false) {
        contact(x, base, rad * 1.7f)
        val litLeft = sunX < x
        fun cyl(l: Float, t: Float, r2: Float, bt: Float, c0: Int): Path {
            val p = path { addRect(l, t, r2, bt, Path.Direction.CW) }
            val cs = intArrayOf(air(dark(c0, 0.5f)), air(mix(light(c0, 0.3f), sun, 0.25f)), air(dark(c0, 0.1f)), air(dark(c0, 0.62f)), air(dark(c0, 0.84f)))
            fill.color = -1
            fill.shader = LinearGradient(if (litLeft) l else r2, 0f, if (litLeft) r2 else l, 0f, cs, floatArrayOf(0f, 0.22f, 0.45f, 0.8f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(l, t, r2, bt, fill); fill.shader = null
            return p
        }
        val capH = rad * 0.75f
        val shaftTop = if (broken) top else top + capH
        val shaft = if (broken) path {
            moveTo(x - rad, base - capH); lineTo(x - rad, top + rad * r(0f, 0.8f)); lineTo(x - rad * 0.4f, top + rad * r(0.4f, 1f)); lineTo(x - rad * 0.05f, top); lineTo(x + rad * 0.4f, top + rad * r(0.6f, 1.2f)); lineTo(x + rad, top + rad * r(0.2f, 1.6f)); lineTo(x + rad, base - capH); close()
        } else null
        if (shaft != null) { c.save(); c.clipPath(shaft) }
        val sh = cyl(x - rad, shaftTop - (if (broken) rad else 0f), x + rad, base - capH, col)
        texture(sh, tex, 0.4f, max(60f, rad * 5f))
        for (i in 1..flutes) {
            val t = i / (flutes + 1f); val fx = x - rad * cos(t * PI.toFloat())
            strokeP(path { moveTo(fx, shaftTop); lineTo(fx, base - capH) }, 0xFF000000.toInt(), rad * 0.09f * sin(t * PI.toFloat()) + 0.3f, 0.28f)
            strokeP(path { moveTo(fx + rad * 0.07f, shaftTop); lineTo(fx + rad * 0.07f, base - capH) }, sun, rad * 0.04f + 0.2f, 0.14f)
        }
        if (band != 0) for (yy in listOf(0.3f, 0.7f)) { val y = shaftTop + (base - capH - shaftTop) * yy; cyl(x - rad * 1.06f, y - rad * 0.22f, x + rad * 1.06f, y + rad * 0.22f, band) }
        // A few cracks.
        repeat(2) { var cx = x + r(-0.7f, 0.7f) * rad; var cy = r(shaftTop, base - capH); stroke(0xFF000000.toInt(), 0.7f, 0.45f) { moveTo(cx, cy); repeat(4) { cx += r(-0.25f, 0.25f) * rad; cy += r(0.15f, 0.5f) * rad; lineTo(cx, cy) } } }
        if (shaft != null) { c.restore(); rim(shaft, sun, 1.6f, 0.6f) }
        fill.color = -1
        fill.shader = LinearGradient(0f, base - (base - top) * 0.35f, 0f, base, 0, fade(dark(hazeColor, 0.8f), 0.5f * (1f - haze)), Shader.TileMode.CLAMP)
        c.drawRect(x - rad, base - (base - top) * 0.35f, x + rad, base - capH, fill); fill.shader = null
        if (!plain) {
            for ((k, w) in listOf(1.35f, 1.18f).withIndex()) { cyl(x - rad * w, base - capH * (0.5f + k * 0.5f), x + rad * w, base - capH * k * 0.5f, light(col, 0.06f)) }
            if (!broken) {
                cyl(x - rad * 1.12f, top + capH * 0.6f, x + rad * 1.12f, top + capH, col)
                cyl(x - rad * 1.38f, top, x + rad * 1.38f, top + capH * 0.6f, light(col, 0.1f))
                strokeP(path { moveTo(x - rad * 1.38f, top + 0.4f); lineTo(x + rad * 1.38f, top + 0.4f) }, sun, 0.8f, 0.5f * rimK)
            }
        }
    }

    /**
     * A wall seen in perspective, from the near edge (x0: y0t..y0b) to the far edge (x1: y1t..y1b).
     * [at] maps (s along the wall 0..1, t from the top 0..1) to the picture.
     */
    inner class Wall(val x0: Float, val y0t: Float, val y0b: Float, val x1: Float, val y1t: Float, val y1b: Float) {
        private val z = (y0b - y0t) / max(1f, y1b - y1t)
        fun sx(s: Float): Float { val k = s / (z + (1f - z) * s) * 1f; return x0 + (x1 - x0) * (z * s / (1f + (z - 1f) * s)).also { if (k.isNaN()) return x0 } }
        fun p(s: Float, t: Float, o: FloatArray = FloatArray(2)): FloatArray {
            val k = z * s / (1f + (z - 1f) * s)
            o[0] = x0 + (x1 - x0) * k
            val top = y0t + (y1t - y0t) * k; val bot = y0b + (y1b - y0b) * k
            o[1] = top + (bot - top) * t
            return o
        }
        fun quad(s0: Float, t0: Float, s1: Float, t1: Float): Path { val a = p(s0, t0); val b = p(s1, t0); val d = p(s1, t1); val e = p(s0, t1); return poly(a[0], a[1], b[0], b[1], d[0], d[1], e[0], e[1]) }
        /** The size of one unit of wall height there. */
        fun scale(s: Float): Float { val a = p(s, 0f); val e = p(s, 1f); return e[1] - a[1] }
        /** Laid stones: [cols] along, [rows] up; each its own tone, with lit upper edges. */
        fun bricks(cols: Int, rows: Int, base: Int, tex: Tex = Tex.STONE, vary: Float = 0.16f, gap: Float = 0.06f, near: Float = 0f, texA: Float = 0.55f) {
            val all = quad(0f, 0f, 1f, 1f)
            flat(all, dark(base, 0.62f))
            for (j in 0 until rows) {
                val off = if (j % 2 == 0) 0f else 0.5f
                for (i in -1..cols) {
                    val s0 = max(0f, (i + off + gap) / cols); val s1 = min(1f, (i + off + 1f - gap) / cols)
                    if (s1 - s0 < 0.002f) continue
                    val t0 = (j + gap) / rows; val t1 = (j + 1f - gap) / rows
                    val v = r(-vary, vary)
                    val col = if (v > 0f) light(base, v * 0.8f) else dark(base, -v * 1.6f)
                    val q = quad(s0, t0, s1, t1)
                    flat(q, dark(col, near * (1f - (s0 + s1) / 2f)))
                    val a = p(s0, t0); val b2 = p(s1, t0)
                    strokeP(path { moveTo(a[0], a[1]); lineTo(b2[0], b2[1]) }, sun, 0.7f, 0.22f)
                    val e = p(s0, t1); val d = p(s1, t1)
                    strokeP(path { moveTo(e[0], e[1]); lineTo(d[0], d[1]) }, 0xFF000000.toInt(), 0.9f, 0.3f)
                }
            }
            texture(all, tex, texA, 100f)
        }
    }

    /** Laid stones on a flat wall. */
    fun masonry(p: Path, base: Int, bw: Float, bh: Float, tex: Tex = Tex.STONE, vary: Float = 0.16f, texA: Float = 0.5f, shade: Float = 0.5f, rimA: Float = 0.6f) {
        val q = RectF(); p.computeBounds(q, true)
        shaded(p, dark(base, 0.35f), 0.2f, shade)
        c.save(); c.clipPath(p)
        var y = q.top; var row = 0
        while (y < q.bottom) {
            var x = q.left - (if (row % 2 == 0) 0f else bw * 0.5f) - r(0f, bw * 0.1f)
            while (x < q.right) {
                val w = bw * r(0.8f, 1.2f); val v = r(-vary, vary)
                val col = if (v > 0f) light(base, v) else dark(base, -v * 1.7f)
                fill.shader = null; fill.color = fade(air(col), 0.72f)
                c.drawRoundRect(x + 0.6f, y + 0.6f, x + w - 0.6f, y + bh - 0.6f, 1.2f, 1.2f, fill)
                fill.color = fade(sun, 0.16f); c.drawRect(x + 1f, y + 0.6f, x + w - 1f, y + 1.3f, fill)
                fill.color = fade(0, 0.22f); c.drawRect(x + 1f, y + bh - 1.7f, x + w - 1f, y + bh - 0.6f, fill)
                x += w
            }
            y += bh; row++
        }
        c.restore()
        texture(p, tex, texA, 100f)
        // The whole wall still falls into shade away from the light.
        val cx = q.centerX(); val litLeft = sunX < cx
        fill.color = -1
        fill.shader = LinearGradient(if (litLeft) q.left else q.right, q.top, if (litLeft) q.right else q.left, q.bottom, 0, fade(air(dark(base, 0.85f)), shade), Shader.TileMode.CLAMP)
        c.drawPath(p, fill); fill.shader = null
        foot(p, 0.45f, 0.6f)
        rim(p, sun, 1.8f, rimA)
    }

    /** The outline of a pointed (or round) arch opening. */
    fun archPath(x: Float, base: Float, w: Float, h: Float, pointed: Boolean = true) = path {
        val l = x - w / 2; val r2 = x + w / 2; val sp = base - h + w * (if (pointed) 0.75f else 0.5f)
        moveTo(l, base); lineTo(l, sp)
        if (pointed) { quadTo(l, base - h + w * 0.18f, x, base - h); quadTo(r2, base - h + w * 0.18f, r2, sp) } else { cubicTo(l, sp - w * 0.66f, r2, sp - w * 0.66f, r2, sp) }
        lineTo(r2, base); close()
    }

    /** Stones around an arch opening. */
    fun archStones(x: Float, base: Float, w: Float, h: Float, t: Float, col: Int, pointed: Boolean = true, tex: Tex = Tex.STONE) {
        val outer = archPath(x, base, w + t * 2, h + t, pointed)
        outer.op(archPath(x, base + 1f, w, h + 1f, pointed), Path.Op.DIFFERENCE)
        body(outer, col, tex, 0.6f, 80f, 0.4f, 0.6f, 0.8f, 1.8f)
        c.save(); c.clipPath(outer)
        val n = 11
        for (i in 0..n) { val a = PI.toFloat() * i / n; val cy = base - h + w * 0.6f; strokeP(path { moveTo(x, cy); lineTo(x + cos(a) * w * 2, cy - sin(a) * w * 2) }, 0xFF000000.toInt(), 0.9f, 0.4f) }
        var y = base - h + w * 0.8f; while (y < base) { strokeP(path { moveTo(x - w, y); lineTo(x + w, y) }, 0xFF000000.toInt(), 0.9f, 0.4f); y += t * 1.4f }
        c.restore()
        strokeP(archPath(x, base, w, h, pointed), 0xFF000000.toInt(), 1.4f, 0.55f)
    }

    /** A tall window with light behind it; [panes] are stained glass colors. */
    fun window(x: Float, base: Float, w: Float, h: Float, frame: Int, lightCol: Int, panes: IntArray? = null, a: Float = 1f) {
        glow(x, base - h * 0.5f, h * 0.9f, lightCol, 0.32f * a)
        val o = archPath(x, base, w, h)
        fill.color = -1
        fill.shader = LinearGradient(0f, base - h, 0f, base, light(lightCol, 0.45f), dark(lightCol, 0.25f), Shader.TileMode.CLAMP)
        c.drawPath(o, fill); fill.shader = null
        if (panes != null) {
            c.save(); c.clipPath(o)
            val cy = base - h + w * 0.62f; val n = 10
            for (i in 0 until n) { val a0 = 6.2832f * i / n; val a1 = 6.2832f * (i + 1) / n; val rr = w * 0.42f
                raw(poly(x, cy, x + cos(a0) * rr, cy + sin(a0) * rr, x + cos(a1) * rr, cy + sin(a1) * rr), panes[i % panes.size], 0.75f); strokeP(path { moveTo(x, cy); lineTo(x + cos(a0) * rr, cy + sin(a0) * rr) }, 0xFF100808.toInt(), 0.8f, 0.8f) }
            var y = cy + w * 0.5f; var k = 0
            while (y < base) { for (s in 0 until 3) { val l = x - w / 2 + s * w / 3f; raw(poly(l, y, l + w / 6f, y - w * 0.16f, l + w / 3f, y, l + w / 3f, y + w * 0.4f, l + w / 6f, y + w * 0.56f, l, y + w * 0.4f), panes[(k + s * 2) % panes.size], 0.62f); strokeP(poly(l, y, l + w / 6f, y - w * 0.16f, l + w / 3f, y, l + w / 3f, y + w * 0.4f, l + w / 6f, y + w * 0.56f, l, y + w * 0.4f), 0xFF100808.toInt(), 0.7f, 0.8f) }; y += w * 0.5f; k++ }
            c.restore()
        } else {
            strokeP(path { moveTo(x, base); lineTo(x, base - h) }, dark(frame, 0.6f), 1.4f)
            var y = base - h * 0.2f; while (y > base - h * 0.75f) { strokeP(path { moveTo(x - w / 2, y); lineTo(x + w / 2, y) }, dark(frame, 0.6f), 1f); y -= h * 0.22f }
        }
        archStones(x, base, w, h, max(2.4f, w * 0.16f), frame)
        fill.shader = null
        body(path { addRect(x - w * 0.72f, base, x + w * 0.72f, base + max(2f, w * 0.12f), Path.Direction.CW) }, light(frame, 0.1f), Tex.STONE, 0.4f, 60f, ao = 0f)
    }

    /** Stairs or a round dais: [n] steps, widest at the bottom, its top at (x, y). */
    fun dais(x: Float, y: Float, rx: Float, ry: Float, n: Int, stepH: Float, col: Int, tex: Tex = Tex.STONE, trim: Int = 0, grow: Float = 1.14f) {
        contact(x, y + n * stepH + ry * 0.5f, rx * Math.pow(grow.toDouble(), n.toDouble()).toFloat() * 0.95f, 0.75f, ry * 1.7f)
        for (i in n - 1 downTo 0) {
            val k = Math.pow(grow.toDouble(), i.toDouble()).toFloat(); val w = rx * k; val h = ry * k; val ty = y + i * stepH + (h - ry) * 0.35f
            val side = path { moveTo(x - w, ty); lineTo(x - w, ty + stepH); arcTo(RectF(x - w, ty + stepH - h, x + w, ty + stepH + h), 180f, -180f); lineTo(x + w, ty); arcTo(RectF(x - w, ty - h, x + w, ty + h), 0f, 180f); close() }
            val lx = if (sunX < x) x - w else x + w
            fill.color = -1
            fill.shader = LinearGradient(lx, 0f, x * 2 - lx, 0f, intArrayOf(air(dark(col, 0.3f)), air(col), air(dark(col, 0.45f)), air(dark(col, 0.75f))), floatArrayOf(0f, 0.3f, 0.65f, 1f), Shader.TileMode.CLAMP)
            c.drawPath(side, fill); fill.shader = null
            texture(side, tex, 0.65f, 80f)
            foot(side, 0.5f, 0.6f)
            // Block joints on the riser.
            c.save(); c.clipPath(side)
            val m = 14; for (j in 1 until m) { val a = PI.toFloat() * j / m; val jx = x - cos(a) * w; val jy = ty + sin(a) * h; strokeP(path { moveTo(jx, jy); lineTo(jx, jy + stepH) }, 0xFF000000.toInt(), 0.8f, 0.35f) }
            c.restore()
            val top = path { addOval(RectF(x - w, ty - h, x + w, ty + h), Path.Direction.CW) }
            shaded(top, light(col, 0.1f), 0.3f, 0.45f)
            texture(top, tex, 0.55f, 90f, 0.4f)
            line.shader = null; line.strokeWidth = 1.3f; line.color = fade(light(sun, 0.2f), 0.55f * rimK); c.drawArc(RectF(x - w + 0.6f, ty - h + 0.6f, x + w - 0.6f, ty + h - 0.2f), 5f, 170f, false, line)
            if (trim != 0) { line.strokeWidth = 1.6f; line.color = fade(air(trim), 0.85f); c.drawArc(RectF(x - w * 0.93f, ty - h * 0.93f, x + w * 0.93f, ty + h * 0.93f), 0f, 360f, false, line) }
        }
    }

    /** A hanging cloth with folds, a frayed end and an emblem. */
    fun banner(x: Float, y: Float, w: Float, h: Float, col: Int, trim: Int, emblem: (Ink.(Float, Float, Float) -> Unit)? = null, torn: Boolean = true) {
        val p = path {
            moveTo(x - w / 2, y); lineTo(x + w / 2, y); lineTo(x + w / 2 * 0.98f, y + h * 0.86f)
            if (torn) { var xx = x + w / 2; repeat(6) { xx -= w / 6; lineTo(xx + w * r(0.02f, 0.1f), y + h * r(0.8f, 1.02f)); lineTo(xx, y + h * r(0.82f, 0.94f)) } } else { lineTo(x, y + h); lineTo(x - w / 2 * 0.98f, y + h * 0.86f) }
            close()
        }
        body(p, col, Tex.CLOTH, 0.55f, w * 2.4f, 0.25f, 0.55f, 0.4f, 1.2f, 0.35f)
        for (i in 0 until 4) { val fx = x - w / 2 + w * (i + 0.6f) / 4f; fill.color = -1; fill.shader = LinearGradient(fx - w * 0.09f, 0f, fx + w * 0.09f, 0f, intArrayOf(fade(0, 0f), fade(0, 0.3f), fade(sun, 0.1f)), null, Shader.TileMode.CLAMP); c.save(); c.clipPath(p); c.drawRect(fx - w * 0.09f, y, fx + w * 0.09f, y + h, fill); c.restore(); fill.shader = null }
        strokeP(path { moveTo(x - w * 0.42f, y + h * 0.02f); lineTo(x - w * 0.41f, y + h * 0.82f) }, trim, w * 0.045f, 0.8f)
        strokeP(path { moveTo(x + w * 0.42f, y + h * 0.02f); lineTo(x + w * 0.41f, y + h * 0.82f) }, trim, w * 0.045f, 0.8f)
        emblem?.invoke(this, x, y + h * 0.42f, w * 0.3f)
        rod(x - w * 0.62f, y, x + w * 0.62f, y, w * 0.07f, trim)
    }

    /** A thin round bar (rails, poles, pipes, chains' rods). */
    fun rod(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, col: Int) {
        val p = path { moveTo(x0, y0); lineTo(x1, y1) }
        val dx = x1 - x0; val dy = y1 - y0; val d = max(0.01f, hypot(dx, dy)); val nx = -dy / d; val ny = dx / d
        val s = if ((sunX - x0) * nx + (sunY - y0) * ny > 0f) 1f else -1f
        strokeP(p, dark(col, 0.62f), w)
        c.save(); c.translate(nx * w * 0.12f * s, ny * w * 0.12f * s); strokeP(p, col, w * 0.62f); c.translate(nx * w * 0.12f * s, ny * w * 0.12f * s); strokeP(p, mix(light(col, 0.45f), sun, 0.4f), w * 0.2f, 0.85f); c.restore()
    }

    fun chain(x0: Float, y0: Float, x1: Float, y1: Float, sag: Float, size: Float, col: Int) {
        val n = max(3, (hypot(x1 - x0, y1 - y0) / (size * 1.25f)).toInt())
        for (i in 0..n) {
            val t = i / n.toFloat(); val x = x0 + (x1 - x0) * t; val y = y0 + (y1 - y0) * t + sag * 4f * t * (1 - t)
            val a = kotlin.math.atan2((y1 - y0) / n + sag * 4f * (1 - 2 * t) / n, (x1 - x0) / n) * 57.3f
            c.save(); c.translate(x, y); c.rotate(a)
            val rx = size * 0.72f; val ry = if (i % 2 == 0) size * 0.4f else size * 0.12f
            line.shader = null; line.strokeWidth = size * 0.3f; line.color = air(dark(col, 0.55f)); c.drawOval(-rx, -ry, rx, ry, line)
            line.strokeWidth = size * 0.12f; line.color = air(light(col, 0.35f)); c.drawArc(RectF(-rx, -ry, rx, ry), 200f, 130f, false, line)
            c.restore()
        }
    }

    /** A cog wheel. */
    fun gear(x: Float, y: Float, rad: Float, teeth: Int, col: Int, spokes: Int = 5, tex: Tex = Tex.METAL) {
        val p = path {
            for (i in 0 until teeth * 4) { val a = 6.2832f * i / (teeth * 4f); val rr = if (i % 4 < 2) rad else rad * 0.84f; if (i == 0) moveTo(x + cos(a) * rr, y + sin(a) * rr) else lineTo(x + cos(a) * rr, y + sin(a) * rr) }
            close()
        }
        val holes = path {
            for (i in 0 until spokes) {
                val a0 = 6.2832f * i / spokes + 0.16f; val a1 = 6.2832f * (i + 1) / spokes - 0.16f; val ri = rad * 0.3f; val ro = rad * 0.66f
                moveTo(x + cos(a0 + 0.12f) * ri, y + sin(a0 + 0.12f) * ri)
                for (k in 0..6) { val a = a0 + (a1 - a0) * k / 6f; lineTo(x + cos(a) * ro, y + sin(a) * ro) }
                lineTo(x + cos(a1 - 0.12f) * ri, y + sin(a1 - 0.12f) * ri); close()
            }
        }
        p.op(holes, Path.Op.DIFFERENCE)
        c.save(); c.translate(rad * 0.05f, rad * 0.07f); raw(p, 0xFF000000.toInt(), 0.4f); c.restore()
        body(p, col, tex, 0.7f, rad * 2.2f, 0.45f, 0.6f, 0.9f, max(0.8f, rad * 0.05f), 0f)
        line.shader = null; line.strokeWidth = rad * 0.035f; line.color = fade(0, 0.4f); c.drawCircle(x, y, rad * 0.75f, line)
        line.color = fade(sun, 0.3f); c.drawCircle(x, y, rad * 0.77f, line)
        ball(x, y, rad * 0.2f, light(col, 0.12f)); ball(x, y, rad * 0.09f, dark(col, 0.35f))
        for (i in 0 until spokes) { val a = 6.2832f * i / spokes; ball(x + cos(a) * rad * 0.48f, y + sin(a) * rad * 0.48f, rad * 0.045f, light(col, 0.3f)) }
    }

    /** A lit sphere. */
    fun ball(x: Float, y: Float, rad: Float, col: Int, tex: Tex? = null) {
        val litX = if (sunX < x) -1f else 1f
        fill.color = -1
        fill.shader = RadialGradient(x + litX * rad * 0.35f, y - rad * 0.4f, rad * 1.5f, intArrayOf(air(mix(light(col, 0.55f), sun, 0.3f)), air(col), air(dark(col, 0.6f)), air(dark(col, 0.8f))), floatArrayOf(0f, 0.4f, 0.8f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, rad, fill); fill.shader = null
        if (tex != null) texture(path { addCircle(x, y, rad, Path.Direction.CW) }, tex, 0.6f, rad * 2f)
    }

    // ---------------------------------------------------------------- growing things

    /** A tree: tapering branches from (x, y); [leaf] 0 = bare. */
    fun tree(x: Float, y: Float, h: Float, w: Float, bark: Int, leaf: Int = 0, lean: Float = 0f, twist: Float = 0.5f, roots: Boolean = true, puff: Float = 1f) {
        contact(x, y, w * 1.6f)
        val tips = ArrayList<FloatArray>()
        fun limb(x0: Float, y0: Float, a: Float, len: Float, w0: Float, d: Int) {
            val a1 = a + r(-twist, twist) * 0.5f
            val mx = x0 + sin(a) * len * 0.5f; val my = y0 - cos(a) * len * 0.5f
            val x1 = mx + sin(a1) * len * 0.5f; val y1 = my - cos(a1) * len * 0.5f
            val w1 = w0 * 0.62f
            val nx = cos(a); val ny = sin(a); val n1x = cos(a1); val n1y = sin(a1)
            val p = path { moveTo(x0 - nx * w0 / 2, y0 - ny * w0 / 2); quadTo(mx - nx * w0 * 0.4f, my - ny * w0 * 0.4f, x1 - n1x * w1 / 2, y1 - n1y * w1 / 2); lineTo(x1 + n1x * w1 / 2, y1 + n1y * w1 / 2); quadTo(mx + nx * w0 * 0.4f, my + ny * w0 * 0.4f, x0 + nx * w0 / 2, y0 + ny * w0 / 2); close() }
            if (w0 > 2.2f) body(p, bark, Tex.BARK, 0.75f, 60f, 0.3f, 0.7f, 0.8f, max(0.7f, w0 * 0.12f), 0f) else flat(p, dark(bark, 0.2f))
            if (d == 0 || w1 < 0.8f) { tips.add(floatArrayOf(x1, y1)); return }
            val kids = if (rnd.nextFloat() < 0.35f) 3 else 2
            for (i in 0 until kids) limb(x1, y1, a1 + (i - (kids - 1) / 2f) * r(0.55f, 0.95f) + r(-0.15f, 0.15f), len * r(0.62f, 0.82f), w1 * (if (i == 0) 1f else 0.8f), d - 1)
            if (d <= 2) tips.add(floatArrayOf(x1, y1))
        }
        if (roots) for (i in 0 until 5) { val s = (i - 2) / 2f; val rx = x + s * w * 1.6f; body(path { moveTo(x + s * w * 0.3f - w * 0.16f, y - w * 0.9f); quadTo(x + s * w * 0.8f, y - w * 0.25f, rx + s * w * 0.4f, y + w * 0.12f); quadTo(x + s * w * 0.7f, y + w * 0.02f, x + s * w * 0.3f + w * 0.16f, y - w * 0.3f); close() }, bark, Tex.BARK, 0.7f, 60f, ao = 0.4f) }
        limb(x, y, lean, h * 0.4f, w, 4)
        if (leaf != 0) {
            val s = h * 0.13f * puff
            for (t in tips) leaves(t[0], t[1] + s * 0.2f, s * r(0.8f, 1.3f), dark(leaf, 0.45f))
            for (t in tips) leaves(t[0] + (if (sunX < x) -1 else 1) * s * 0.25f, t[1] - s * 0.25f, s * r(0.55f, 0.95f), leaf)
        }
    }

    /** A clump of leaves. */
    fun leaves(x: Float, y: Float, s: Float, col: Int) {
        val n = 11
        val p = path {
            for (i in 0..n) { val a = 6.2832f * i / n; val k = if (i % 2 == 0) r(0.95f, 1.15f) else r(0.7f, 0.85f); val px = x + cos(a) * s * k; val py = y + sin(a) * s * 0.78f * k; if (i == 0) moveTo(px, py) else quadTo(x + cos(a - 0.28f) * s * 1.22f, y + sin(a - 0.28f) * s * 0.95f, px, py) }
            close()
        }
        body(p, col, Tex.LEAF, 0.7f, s * 3.4f, 0.4f, 0.65f, 0.35f, 1f, 0.3f)
    }

    /** Blades of grass, reeds or seaweed along a line. */
    fun grass(x0: Float, x1: Float, y0: Float, h: Float, n: Int, col: Int, lean: Float = 0f) {
        // Dark soil under it, and roots at different depths: no straight line where it meets the ground.
        soft((x0 + x1) / 2f, y0, (x1 - x0) * 0.62f, h * 0.16f, dark(col, 0.75f), 0.6f)
        for (i in 0 until n) {
            val y = y0 + h * (0.2f * i / n - 0.12f)
            val x = r(x0, x1); val hh = h * r(0.5f, 1.1f); val b = lean + r(-0.35f, 0.35f); val w = hh * 0.055f + 0.5f
            val cc = if (rnd.nextFloat() < 0.4f) light(col, r(0f, 0.25f)) else dark(col, r(0f, 0.45f))
            flat(path { moveTo(x - w, y); quadTo(x - w * 0.4f + b * hh * 0.3f, y - hh * 0.6f, x + b * hh, y - hh); quadTo(x + w + b * hh * 0.3f, y - hh * 0.55f, x + w, y); close() }, cc)
        }
    }

    /** A fern or palm frond. */
    fun frond(x: Float, y: Float, len: Float, a: Float, col: Int, droop: Float = 0.8f, leafL: Float = 0.3f) {
        var px = x; var py = y; var an = a; val n = 13
        val spine = path { moveTo(x, y); for (i in 1..n) { an += droop / n * (if (a > 0) 1 else -1); px += sin(an) * len / n; py -= cos(an) * len / n; lineTo(px, py) } }
        px = x; py = y; an = a
        for (i in 1..n) {
            an += droop / n * (if (a > 0) 1 else -1); px += sin(an) * len / n; py -= cos(an) * len / n
            val l = len * leafL * sin((i / (n + 1f)) * PI.toFloat()).let { it * 0.8f + 0.2f }
            for (s in listOf(-1f, 1f)) {
                val la = an + s * 1.05f; val ex = px + sin(la) * l; val ey = py - cos(la) * l + l * 0.18f
                val nx = cos(la) * l * 0.13f; val ny = sin(la) * l * 0.13f
                flat(path { moveTo(px, py); quadTo((px + ex) / 2 + nx, (py + ey) / 2 + ny, ex, ey); quadTo((px + ex) / 2 - nx, (py + ey) / 2 - ny, px, py); close() }, if (s * (if (sunX < x) -1 else 1) > 0) light(col, 0.12f) else dark(col, 0.35f))
            }
        }
        strokeP(spine, light(col, 0.2f), len * 0.018f + 0.4f, 0.8f)
    }

    /** A bank of clouds: dark bellies, lit tops. */
    fun cloud(x: Float, y: Float, w: Float, h: Float, col: Int, a: Float = 1f, n: Int = 16) {
        val pts = Array(n) { floatArrayOf(x + r(-0.5f, 0.5f) * w, r(0f, 1f), r(0.5f, 1f)) }
        val k = air(col); val shadeC = mix(dark(k, 0.45f), hazeColor, 0.35f)
        fun at(p: FloatArray): Float { val e = 1f - abs(p[0] - x) / (w * 0.5f); return y - p[1] * h * (0.25f + 0.75f * e) }
        for (p in pts) soft(p[0], at(p) + h * 0.22f, h * 0.75f * p[2], h * 0.5f * p[2], shadeC, 0.6f * a)
        for (p in pts) soft(p[0], at(p), h * 0.62f * p[2], h * 0.46f * p[2], k, 0.55f * a)
        val s = if (sunX < x) -1f else 1f
        for (p in pts) if (p[1] > 0.35f) soft(p[0] + s * h * 0.12f, at(p) - h * 0.14f, h * 0.4f * p[2], h * 0.28f * p[2], mix(light(k, 0.5f), sun, 0.45f), 0.55f * a)
    }

    // ---------------------------------------------------------------- small things that tell the story

    /** A robed wizard's statue on a pedestal; [broken] loses its head. */
    fun statue(x: Float, y: Float, h: Float, col: Int, broken: Boolean = false, eyes: Int = 0, face: Float = 0f) {
        contact(x, y, h * 0.3f)
        val w = h * 0.36f; val pd = h * 0.24f
        body(path { addRect(x - w * 0.62f, y - pd, x + w * 0.62f, y, Path.Direction.CW) }, col, Tex.STONE, 0.6f, 60f)
        body(path { addRect(x - w * 0.72f, y - pd - h * 0.03f, x + w * 0.72f, y - pd + h * 0.02f, Path.Direction.CW) }, light(col, 0.1f), Tex.STONE, 0.5f, 60f, ao = 0f)
        val by = y - pd - h * 0.03f; val sh = by - h * 0.5f
        val robe = path { moveTo(x - w * 0.52f, by); quadTo(x - w * 0.34f, by - h * 0.22f, x - w * 0.4f, sh + h * 0.03f); quadTo(x, sh - h * 0.06f, x + w * 0.4f, sh + h * 0.03f); quadTo(x + w * 0.34f, by - h * 0.22f, x + w * 0.52f, by); close() }
        body(robe, col, Tex.STONE, 0.65f, 60f, 0.4f, 0.65f, 0.9f, 1.4f)
        for (i in -2..2) strokeP(path { moveTo(x + i * w * 0.1f, sh + h * 0.14f); quadTo(x + i * w * 0.13f, by - h * 0.15f, x + i * w * 0.2f, by) }, 0xFF000000.toInt(), h * 0.008f + 0.4f, 0.4f)
        // Folded sleeves and a staff.
        body(path { moveTo(x - w * 0.42f, sh + h * 0.04f); quadTo(x - w * 0.5f, sh + h * 0.2f, x - w * 0.05f, sh + h * 0.24f); lineTo(x, sh + h * 0.14f); quadTo(x - w * 0.22f, sh + h * 0.12f, x - w * 0.2f, sh + h * 0.03f); close() }, light(col, 0.05f), Tex.STONE, 0.5f, 50f, ao = 0f)
        rod(x + w * 0.44f, by, x + w * 0.44f, sh - h * (if (broken) 0.02f else 0.24f), h * 0.026f, col)
        if (!broken) {
            ball(x + w * 0.44f, sh - h * 0.26f, h * 0.035f, light(col, 0.15f))
            val hy = sh - h * 0.07f
            ball(x, hy, h * 0.075f, col, Tex.STONE)
            body(path { moveTo(x - w * 0.36f, hy - h * 0.02f); quadTo(x, hy - h * 0.09f, x + w * 0.36f, hy - h * 0.02f); quadTo(x + w * 0.14f, hy - h * 0.09f, x + w * 0.06f, hy - h * 0.24f); quadTo(x - w * 0.1f, hy - h * 0.1f, x - w * 0.36f, hy - h * 0.02f); close() }, col, Tex.STONE, 0.6f, 50f, rimA = 0.9f)
            if (eyes != 0) for (s in listOf(-1f, 1f)) { glow(x + s * h * 0.026f, hy + h * 0.008f, h * 0.05f, eyes, 0.9f); oval(x + s * h * 0.026f, hy + h * 0.008f, h * 0.009f, h * 0.007f, light(eyes, 0.6f)) }
        } else rock(x - w * 0.95f, y + 1f, h * 0.15f, h * 0.13f, col, Tex.STONE)
    }

    fun skull(x: Float, y: Float, s: Float, col: Int = 0xFFD8CDB4.toInt(), eyes: Int = 0) {
        contact(x, y + s * 0.62f, s * 0.6f, 0.4f)
        body(path { moveTo(x - s * 0.3f, y + s * 0.6f); lineTo(x - s * 0.33f, y + s * 0.28f); cubicTo(x - s * 0.75f, y + s * 0.1f, x - s * 0.6f, y - s * 0.65f, x, y - s * 0.65f); cubicTo(x + s * 0.6f, y - s * 0.65f, x + s * 0.75f, y + s * 0.1f, x + s * 0.33f, y + s * 0.28f); lineTo(x + s * 0.3f, y + s * 0.6f); close() }, col, Tex.PLASTER, 0.5f, s * 3f, 0.35f, 0.6f, 0.7f, s * 0.08f + 0.4f)
        for (k in listOf(-1f, 1f)) { oval(x + k * s * 0.25f, y, s * 0.17f, s * 0.2f, 0xFF0A0608.toInt()); if (eyes != 0) glow(x + k * s * 0.25f, y, s * 0.4f, eyes, 0.9f) }
        raw(poly(x, y + s * 0.12f, x - s * 0.07f, y + s * 0.27f, x + s * 0.07f, y + s * 0.27f), 0xFF0A0608.toInt(), 0.9f)
        for (k in -1..1) strokeP(path { moveTo(x + k * s * 0.12f, y + s * 0.42f); lineTo(x + k * s * 0.12f, y + s * 0.6f) }, 0xFF0A0608.toInt(), s * 0.035f, 0.8f)
    }

    fun bone(x: Float, y: Float, len: Float, a: Float, col: Int = 0xFFD0C4A8.toInt()) {
        val dx = cos(a) * len / 2; val dy = sin(a) * len / 2
        rod(x - dx, y - dy, x + dx, y + dy, len * 0.12f, col)
        for (s in listOf(-1f, 1f)) for (t in listOf(-1f, 1f)) ball(x + s * dx - sin(a) * t * len * 0.06f, y + s * dy + cos(a) * t * len * 0.06f, len * 0.08f, col)
    }

    /** Ribs of something huge standing out of the ground. */
    fun ribs(x: Float, y: Float, w: Float, h: Float, n: Int, col: Int) {
        for (i in 0 until n) {
            val t = i / (n - 1f); val rx = x + (t - 0.5f) * w; val rh = h * (0.55f + 0.45f * sin(t * PI.toFloat())); val lean = (t - 0.5f) * 14f
            for (s in listOf(-1f, 1f)) {
                val bx = rx + s * h * 0.1f
                body(path { moveTo(bx - 3f, y); cubicTo(bx + s * h * 0.42f, y - rh * 0.5f, bx + s * h * 0.25f + lean, y - rh * 0.95f, rx + lean, y - rh); cubicTo(bx + s * h * 0.34f + lean, y - rh * 0.88f, bx + s * h * 0.52f, y - rh * 0.45f, bx + 3f, y); close() }, col, Tex.PLASTER, 0.6f, 60f, 0.35f, 0.65f, 0.7f, 1.3f)
            }
        }
    }

    /** Books in a pile. */
    fun books(x: Float, y: Float, w: Float, n: Int, cols: IntArray) {
        contact(x, y, w * 0.6f)
        var yy = y
        for (i in 0 until n) {
            val h = w * r(0.14f, 0.22f); val bw = w * r(0.8f, 1.05f); val bx = x + r(-0.1f, 0.1f) * w; val col = cols[rnd.nextInt(cols.size)]
            body(path { addRoundRect(RectF(bx - bw / 2, yy - h, bx + bw / 2, yy), h * 0.2f, h * 0.2f, Path.Direction.CW) }, col, Tex.CLOTH, 0.3f, 40f, 0.3f, 0.6f, 0.6f, 0.9f, 0.3f)
            val right = rnd.nextBoolean()
            rect(if (right) bx + bw * 0.1f else bx - bw / 2 + 0.6f, yy - h * 0.8f, if (right) bx + bw / 2 - 0.6f else bx - bw * 0.1f, yy - h * 0.2f, 0xFFE2D4B0.toInt(), 0.92f)
            for (k in 1..2) rect(if (right) bx + bw * 0.1f else bx - bw / 2 + 0.6f, yy - h * (0.2f + k * 0.2f), if (right) bx + bw / 2 - 0.6f else bx - bw * 0.1f, yy - h * (0.2f + k * 0.2f) + 0.4f, 0xFF7A6A4A.toInt(), 0.6f)
            val sx = if (right) bx - bw * 0.3f else bx + bw * 0.3f; rect(sx - w * 0.02f, yy - h, sx + w * 0.02f, yy, 0xFFD8B050.toInt(), 0.8f)
            yy -= h
        }
    }

    /** A candle; the flame is alive ([Stage.flame]). */
    fun candle(x: Float, y: Float, w: Float, h: Float) {
        body(path { moveTo(x - w / 2, y); lineTo(x - w / 2, y - h); quadTo(x, y - h + w * 0.3f, x + w / 2, y - h - w * 0.1f); lineTo(x + w / 2, y); close() }, 0xFFE8DCC0.toInt(), null, lit = 0.4f, shade = 0.55f, rimW = 0.8f)
        for (i in 0 until 3) { val dx = x + r(-0.45f, 0.45f) * w; rod(dx, y - h + w * 0.2f, dx, y - h + h * r(0.2f, 0.6f), w * 0.2f, 0xFFF0E6CC.toInt()) }
        stroke(0xFF201008.toInt(), 0.6f) { moveTo(x, y - h); lineTo(x, y - h - w * 0.4f) }
    }

    /** A fire bowl on a stand; the fire is alive. */
    fun brazier(x: Float, y: Float, s: Float, col: Int) {
        contact(x, y, s * 0.6f)
        for (k in listOf(-1f, 1f)) rod(x + k * s * 0.12f, y - s * 0.7f, x + k * s * 0.42f, y, s * 0.09f, col)
        rod(x, y - s * 0.7f, x, y, s * 0.1f, col)
        body(path { moveTo(x - s * 0.55f, y - s * 1.05f); quadTo(x - s * 0.4f, y - s * 0.62f, x, y - s * 0.6f); quadTo(x + s * 0.4f, y - s * 0.62f, x + s * 0.55f, y - s * 1.05f); close() }, col, Tex.METAL, 0.7f, s * 1.6f, 0.4f, 0.65f, 0.9f, 1.2f, 0.3f)
        body(path { addOval(RectF(x - s * 0.58f, y - s * 1.14f, x + s * 0.58f, y - s * 0.96f), Path.Direction.CW) }, light(col, 0.12f), Tex.METAL, 0.5f, s, ao = 0f)
        oval(x, y - s * 1.06f, s * 0.46f, s * 0.06f, 0xFFFFB050.toInt(), 0.9f)
    }

    /** One of twelve made-up letters, glowing. */
    fun rune(x: Float, y: Float, s: Float, col: Int, a: Float = 1f, kind: Int = rnd.nextInt(12), glowK: Float = 1f) {
        val p = runePath(x, y, s, kind)
        if (glowK > 0f) glow(x, y, s * 1.6f, col, 0.35f * a * glowK)
        add.style = Paint.Style.STROKE; add.strokeCap = Paint.Cap.ROUND; add.strokeJoin = Paint.Join.ROUND
        add.color = fade(col, a * 0.35f); add.strokeWidth = s * 0.3f; c.drawPath(p, add)
        add.color = fade(light(col, 0.5f), a); add.strokeWidth = s * 0.1f; c.drawPath(p, add)
        add.style = Paint.Style.FILL
    }

    fun drawTiny(b: Bitmap, l: Float, t: Float, r2: Float, bt: Float, a: Float = 1f) { bmp.alpha = (a * 255).toInt(); dst.set(l, t, r2, bt); c.drawBitmap(b, null, dst, bmp); bmp.alpha = 255 }

    companion object {
        fun runePath(x: Float, y: Float, s: Float, kind: Int): Path = Path().apply {
            val a = s * 0.5f
            fun m(px: Float, py: Float) = moveTo(x + px * a, y + py * a)
            fun l(px: Float, py: Float) = lineTo(x + px * a, y + py * a)
            when (kind.mod(12)) {
                0 -> { m(-0.4f, 1f); l(-0.4f, -1f); l(0.5f, -0.4f); l(-0.4f, 0.1f) }
                1 -> { m(0f, 1f); l(0f, -1f); m(-0.6f, -0.4f); l(0f, -1f); l(0.6f, -0.4f) }
                2 -> { m(-0.6f, 1f); l(-0.6f, -1f); l(0.6f, 1f); l(0.6f, -1f) }
                3 -> { m(0f, -1f); l(0.6f, 0f); l(0f, 1f); l(-0.6f, 0f); close(); m(-0.2f, 0f); l(0.2f, 0f) }
                4 -> { m(-0.6f, -1f); l(0.6f, 1f); m(0.6f, -1f); l(-0.6f, 1f) }
                5 -> { m(-0.5f, -1f); l(0.5f, -0.3f); l(-0.5f, 0.3f); l(0.5f, 1f) }
                6 -> { m(0f, 1f); l(0f, -1f); m(-0.5f, 0f); l(0.5f, -0.5f); m(-0.5f, 0.6f); l(0.5f, 0.1f) }
                7 -> { m(-0.5f, 1f); l(-0.5f, -0.6f); l(0.5f, -1f); l(0.5f, 0.6f) }
                8 -> { m(0f, -1f); l(0f, 1f); m(-0.6f, 1f); l(0f, 0.2f); l(0.6f, 1f) }
                9 -> { m(-0.6f, -0.6f); l(0f, -1f); l(0.6f, -0.6f); m(0f, -1f); l(0f, 1f); m(-0.4f, 0.4f); l(0.4f, 0.4f) }
                10 -> { m(-0.5f, -1f); l(-0.5f, 1f); m(-0.5f, 0f); l(0.5f, -0.8f); m(-0.1f, -0.3f); l(0.5f, 1f) }
                else -> { addCircle(x, y, a * 0.55f, Path.Direction.CW); m(0f, -1f); l(0f, -0.55f); m(0f, 0.55f); l(0f, 1f) }
            }
        }
    }
}
