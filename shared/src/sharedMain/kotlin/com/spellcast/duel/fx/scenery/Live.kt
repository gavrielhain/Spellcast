package com.spellcast.duel.fx.scenery

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Shader
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max

/** How a painted piece moves. */
internal enum class Move {
    /** Swings around its anchor (signs, lamps, plants). */
    SWAY,
    /** Cloth: waves run down it. */
    WAVE,
    SPIN,
    /** Floats up and down. */
    BOB,
    /** Crosses the screen and comes back later (birds, whales, clouds). */
    CROSS,
    /** Stays, until the boss reaches [Piece.phase]: then it breaks off and falls. */
    LOOSE,
}

/** Painted once, drawn every frame somewhere else. */
internal class Piece(
    val layer: Int, val bmp: Bitmap, val x: Float, val y: Float, val w: Float, val h: Float, val ax: Float, val ay: Float,
    val move: Move, val amp: Float, val speed: Float, val ph: Float, val phase: Int, val lit: Boolean, val flap: Boolean,
) { var vy = 0f; var dy = 0f; var rot = 0f; var falling = false; var gone = false }

internal class Flame(val layer: Int, val x: Float, val y: Float, val s: Float, val col: Int, val core: Int, val ph: Float, /** Rides a floating piece: its amplitude, speed and phase. */ val bob: Float = 0f, val bobSpeed: Float = 1f, val bobPh: Float = 0f) { var flare = 0f }

/** A light that breathes, and flares when a spell lands near it. */
internal class Pulse(val layer: Int, val x: Float, val y: Float, val rx: Float, val ry: Float, val col: Int, val a: Float, val depth: Float, val speed: Float, val ph: Float, val react: Float) { var flare = 0f }

/** A strip of fog or light sliding sideways. */
internal class Band(val layer: Int, val bmp: Bitmap, val y: Float, val h: Float, val col: Int, val a: Float, val span: Float, val speed: Float, val lit: Boolean, val breathe: Float, val ph: Float)

/** A texture flowing inside a shape (water, lava, light on water). */
internal class Flow(val layer: Int, val clip: Path?, val l: Float, val t: Float, val r: Float, val b: Float, tile: Bitmap, col: Int, val a: Float, val span: Float, val sy: Float, val vx: Float, val vy: Float, val lit: Boolean) {
    val shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    val tint = PorterDuffColorFilter(rgb(col), PorterDuff.Mode.SRC_IN)
    val k = 1f / tile.width
}

internal class Ray(val layer: Int, val x: Float, val y: Float, val len: Float, val w: Float, val ang: Float, val col: Int, val a: Float, val sway: Float, val ph: Float)

internal class Glyph(val layer: Int, val x: Float, val y: Float, val s: Float, val col: Int, val path: Path, val ph: Float, val bob: Float)

/** Lightning somewhere in the sky every few seconds; [phase] = only from this boss phase on. */
internal class Storm(val layer: Int, val x0: Float, val x1: Float, val y0: Float, val y1: Float, val every: Float, val col: Int, val phase: Int, val bolt: Boolean) { var wait = every * 0.6f; var life = 0f; var x = 0f; val path = Path() }

internal enum class Dot { GLOW, EMBER, SNOW, LEAF, BUBBLE, SAND, RAIN, PAGE, STAR, ASH, DROP, CHIP, DUST, CONFETTI }

internal class Emitter(
    val layer: Int, val kind: Dot, val x0: Float, val x1: Float, val y0: Float, val y1: Float, val vx: Float, val vy: Float,
    val rate: Float, val size: Float, val col: Int, val col2: Int, val life: Float, val phase: Int,
) { var due = 0f }

/** Everything that moves in a place. Filled while the place is painted, so lights sit exactly on what was painted. */
internal class Live {
    val pieces = ArrayList<Piece>()
    val flames = ArrayList<Flame>()
    val pulses = ArrayList<Pulse>()
    val bands = ArrayList<Band>()
    val flows = ArrayList<Flow>()
    val rays = ArrayList<Ray>()
    val glyphs = ArrayList<Glyph>()
    val storms = ArrayList<Storm>()
    val emitters = ArrayList<Emitter>()
    /** The color the sky turns to in the boss's later phases. */
    var anger = 0xFFB01830.toInt()
    /** The color of the stone (or ice, or sand) that crumbles when the arena is hit. */
    var rubble = 0xFF6A6470.toInt()
    /** The ground shakes by itself now and then. */
    var rumbles = false
    /** Spots of shimmering hot air: x, y, radius. */
    val heat = ArrayList<FloatArray>()
}

// ------------------------------------------------------------------ added from the painters

internal fun Ink.flame(x: Float, y: Float, s: Float, col: Int = 0xFFFF8A2A.toInt(), core: Int = 0xFFFFE9A0.toInt(), bob: Float = 0f, bobSpeed: Float = 1f, bobPh: Float = 0f) { live?.flames?.add(Flame(layer, x, y, s, col, core, r(0f, 9f), bob, bobSpeed, bobPh)) }
internal fun Ink.pulse(x: Float, y: Float, rx: Float, col: Int, a: Float = 0.5f, depth: Float = 0.3f, speed: Float = 1.2f, ry: Float = rx, react: Float = 1f) { live?.pulses?.add(Pulse(layer, x, y, rx, ry, col, a, depth, speed, r(0f, 9f), react)) }
internal fun Ink.fog(y: Float, h: Float, col: Int, a: Float, speed: Float = 6f, span: Float = 620f, lit: Boolean = false, curtain: Boolean = false, breathe: Float = 0.2f) { live?.bands?.add(Band(layer, if (curtain) Tex.curtain else Tex.band, y, h, col, a, span, speed, lit, breathe, r(0f, 600f))) }
internal fun Ink.flow(clip: Path?, l: Float, t: Float, r2: Float, b: Float, tile: Bitmap, col: Int, a: Float, span: Float, vx: Float, vy: Float, sy: Float = 1f, lit: Boolean = true) { live?.flows?.add(Flow(layer, clip, l, t, r2, b, tile, col, a, span, sy, vx, vy, lit)) }
/** [ang] in degrees: 0 = straight down, positive = leaning to the right. */
internal fun Ink.ray(x: Float, y: Float, len: Float, w: Float, ang: Float, col: Int, a: Float, sway: Float = 2f) { live?.rays?.add(Ray(layer, x, y, len, w, ang, col, a, sway, r(0f, 9f))) }
internal fun Ink.glyph(x: Float, y: Float, s: Float, col: Int, bob: Float = 4f, kind: Int = rnd.nextInt(12)) { live?.glyphs?.add(Glyph(layer, x, y, s, col, Ink.runePath(0f, 0f, s, kind), r(0f, 9f), bob)) }
internal fun Ink.storm(x0: Float, x1: Float, y0: Float, y1: Float, every: Float, col: Int, phase: Int = 0, bolt: Boolean = true) { live?.storms?.add(Storm(layer, x0, x1, y0, y1, every, col, phase, bolt)) }
internal fun Ink.emit(kind: Dot, x0: Float, x1: Float, y0: Float, y1: Float, vx: Float, vy: Float, rate: Float, size: Float, col: Int, life: Float, col2: Int = col, phase: Int = 0, on: Int = layer) { live?.emitters?.add(Emitter(on, kind, x0, x1, y0, y1, vx, vy, rate, size, col, col2, life, phase)) }
internal fun Ink.heat(x: Float, y: Float, rad: Float) { live?.heat?.add(floatArrayOf(x, y, rad)) }

/**
 * A moving piece: [paint] draws it in a box [w] x [h] whose anchor (ax, ay as parts of the box) sits at (x, y).
 * Inside, coordinates start at the box's upper left corner.
 */
internal fun Ink.piece(x: Float, y: Float, w: Float, h: Float, move: Move, amp: Float = 4f, speed: Float = 1f, ax: Float = 0.5f, ay: Float = 0f, phase: Int = 0, lit: Boolean = false, flap: Boolean = false, ph: Float = r(0f, 9f), paint: Ink.() -> Unit) {
    val l = live ?: return
    val k = res
    val b = Bitmap.createBitmap(ceil(w * k).toInt().coerceAtLeast(2), ceil(h * k).toInt().coerceAtLeast(2), Bitmap.Config.ARGB_8888)
    val cv = Canvas(b); cv.scale(k, k)
    val q = Ink(cv, H, rnd.nextInt())
    q.sunX = sunX - (x - w * ax); q.sunY = sunY - (y - h * ay); q.sun = sun; q.hazeColor = hazeColor; q.haze = haze; q.rimK = rimK; q.shadeK = shadeK; q.res = res
    q.paint()
    l.pieces.add(Piece(layer, b, x, y, w, h, ax, ay, move, amp, speed, ph, phase, lit, flap))
}

/** Cloth that waves, with its painter. */
internal fun Ink.waving(x: Float, y: Float, w: Float, h: Float, col: Int, trim: Int, emblem: (Ink.(Float, Float, Float) -> Unit)? = null, torn: Boolean = true, amp: Float = 2.4f) =
    piece(x, y - 2f, w * 1.4f, h + 6f, Move.WAVE, amp, 1f) { banner(w * 0.7f, 2f, w, h, col, trim, emblem, torn) }

/** Hot air over [p]... used by the ground: a hole through which the layer below shows. */
internal fun Ink.hole(p: Path) {
    fill.shader = null; fill.color = -1
    fill.xfermode = android.graphics.PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    c.drawPath(p, fill)
    fill.xfermode = null
}

/**
 * The ground: [plan] is painted once from above on a square (0..400 both ways, it repeats), then laid
 * down in perspective from [top] to the bottom of the scene. [span] = how wide one square is at the bottom.
 */
internal fun Ink.floor(top: Float, span: Float, seed: Int, vanish: Float = 34f, plan: Ink.() -> Unit) {
    val n = 512
    val b0 = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val cv = Canvas(b0); cv.scale(n / 400f, n / 400f)
    val q = Ink(cv, 400f, seed); q.sunX = -300f; q.sunY = -300f; q.sun = sun; q.hazeColor = hazeColor; q.res = n / 400f
    q.plan()
    val mips = arrayOf(b0, Bitmap.createScaledBitmap(b0, n / 2, n / 2, true), Bitmap.createScaledBitmap(b0, n / 4, n / 4, true), Bitmap.createScaledBitmap(b0, n / 8, n / 8, true))
    val shaders = Array(4) { BitmapShader(mips[it], Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
    val m = Matrix()
    val van = top - vanish
    val step = 1f / res
    fill.color = -1
    fill.isAntiAlias = false
    var y = kotlin.math.floor(top / step) * step
    val depth = 1.15f
    while (y < H + 20f) {
        val s = (y + step * 0.5f - van) / (H - van)
        // The world is 1/s away: narrower across, and a row covers more of it.
        val a = span * s / n
        val v = -depth * (H - van) / span / s
        val dv = depth * (H - van) / span / (s * s) / (H - van)
        val mip = when { a * res > 0.7f -> 0; a * res > 0.34f -> 1; a * res > 0.17f -> 2; else -> 3 }
        val f = (1 shl mip).toFloat()
        m.reset(); m.setScale(a * f, f / (dv * n))
        m.postTranslate(200f - n * 0.5f * a, y + step * 0.5f - v / dv)
        shaders[mip].setLocalMatrix(m)
        fill.shader = shaders[mip]
        c.drawRect(-60f, y, 460f, y + step, fill)
        y += step
    }
    fill.shader = null
    fill.isAntiAlias = true
    for (x in mips) x.recycle()
}

/** A candle floating in the air. */
internal fun Ink.floatingCandle(x: Float, y: Float, s: Float, col: Int = 0xFFFF9A3A.toInt()) {
    val ph = r(0f, 9f); val sp = r(0.6f, 1.1f)
    piece(x, y, s * 2.4f, s * 5f, Move.BOB, 3.5f, sp, 0.5f, 0f, ph = ph) { candle(s * 1.2f, s * 4.2f, s * 1.1f, s * 3.2f); glow(s * 1.2f, s * 1.2f, s * 1.6f, 0xFFFFC070.toInt(), 0.5f) }
    flame(x, y + s * 0.9f, s * 1.15f, col, bob = 3.5f, bobSpeed = sp, bobPh = ph)
}

/** A strip of the ground between two world lines, in the same perspective as [floor]: carpets, roads, rivers. [half] = half its width at the bottom. */
internal fun Ink.road(top: Float, half: Float, x: Float = 200f, bottom: Float = H + 20f, vanish: Float = 34f, wobble: Float = 0f): Path {
    val van = top - vanish
    fun k(y: Float) = (y - van) / (H - van)
    fun cx(y: Float) = 200f + (x - 200f) * k(y) + (if (wobble == 0f) 0f else kotlin.math.sin(1.4f / k(y)) * wobble * k(y))
    return path {
        moveTo(cx(top) - half * k(top), top)
        var y = top; while (y < bottom) { lineTo(cx(y) - half * k(y), y); y += 4f }
        lineTo(cx(bottom) - half * k(bottom), bottom)
        y = bottom; while (y > top) { lineTo(cx(y) + half * k(y), y); y -= 4f }
        lineTo(cx(top) + half * k(top), top); close()
    }
}

/** Shade over the ground: dark at the far edge (contact with the scenery), at the sides, and calm in the middle. */
internal fun Ink.settle(top: Float, sides: Float = 0.6f, middle: Float = 0.25f, col: Int = dark(hazeColor, 0.88f)) {
    fill.color = -1
    fill.shader = android.graphics.LinearGradient(-30f, 0f, 430f, 0f, intArrayOf(fade(col, sides), fade(col, 0f), fade(col, 0f), fade(col, sides)), floatArrayOf(0f, 0.3f, 0.7f, 1f), Shader.TileMode.CLAMP)
    c.drawRect(-60f, top, 460f, H + 20f, fill)
    fill.shader = android.graphics.LinearGradient(0f, H * 0.62f, 0f, H + 10f, 0, fade(col, sides), Shader.TileMode.CLAMP)
    c.drawRect(-60f, H * 0.62f, 460f, H + 20f, fill)
    fill.shader = null
    soft(200f, H * 0.62f, 170f, H * 0.2f, col, middle)
}

/** Near things are darker toward the screen's edges and its bottom, so the eye stays in the middle. */
internal fun Ink.frame(a: Float, col: Int = dark(hazeColor, 0.9f)) {
    fill.xfermode = android.graphics.PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    fill.color = -1
    fill.shader = android.graphics.LinearGradient(-26f, 0f, 426f, 0f, intArrayOf(fade(col, a), fade(col, a * 0.35f), 0, 0, fade(col, a * 0.35f), fade(col, a)), floatArrayOf(0f, 0.13f, 0.27f, 0.73f, 0.87f, 1f), Shader.TileMode.CLAMP)
    c.drawRect(-40f, -20f, 440f, H + 20f, fill)
    fill.shader = android.graphics.LinearGradient(0f, H * 0.55f, 0f, H, 0, fade(col, a * 0.7f), Shader.TileMode.CLAMP)
    c.drawRect(-40f, H * 0.55f, 440f, H + 20f, fill)
    fill.shader = null
    fill.xfermode = null
}

// ------------------------------------------------------------------ bigger things several places share

/** A rock wall along one side of the screen ([s] -1 left, 1 right), reaching [r0] units in at the top and [r1] at the bottom. */
internal fun Ink.crag(s: Float, y0: Float, y1: Float, r0: Float, r1: Float, col: Int, tex: Tex = Tex.ROCK, texA: Float = 0.6f, rough: Float = 11f, top: Int = 0, waist: Float = 0f): Path {
    val edge = if (s < 0) -30f else 430f
    fun x(d: Float) = if (s < 0) d else 400f - d
    val n = ((y1 - y0) / 30f).toInt().coerceAtLeast(3)
    val pts = Array(n + 1) { i -> val t = i / n.toFloat(); val d = r0 + (r1 - r0) * t - waist * kotlin.math.sin(t * 3.1416f); floatArrayOf(x(d + r(-rough, rough)), y0 + (y1 - y0) * t + r(-7f, 7f)) }
    val p = path { moveTo(edge, y0); for (q in pts) lineTo(q[0], q[1]); lineTo(edge, y1); close() }
    body(p, col, tex, texA, 130f, 0.3f, 0.6f, 0.8f, 2.4f, 0.35f)
    c.save(); c.clipPath(p)
    for (i in 0 until n) {
        val a = pts[i]; val b = pts[i + 1]; val w = kotlin.math.abs(a[0] - edge)
        val ix = a[0] + s * w * r(0.25f, 0.6f); val iy = (a[1] + b[1]) / 2f + r(-12f, 12f)
        val up = b[1] - a[1] > 0 && (b[0] - a[0]) * -s > 0f
        raw(poly(a[0], a[1], b[0], b[1], ix, iy), if (up) sun else dark(col, 0.9f), if (up) r(0.08f, 0.2f) else r(0.16f, 0.4f))
        raw(poly(b[0], b[1], ix, iy, ix + s * w * 0.4f, iy + r(16f, 44f)), dark(col, 0.92f), r(0.12f, 0.34f))
        stroke(light(col, 0.4f), 0.9f, 0.4f) { moveTo(a[0], a[1]); lineTo(ix, iy) }
        if (top != 0 && rnd.nextFloat() < 0.6f) soft(a[0] + s * 8f, a[1], 18f, 6f, top, 0.8f)
    }
    c.restore()
    return p
}

/** A rough platform instead of built stairs: the same place for the opponent's feet. */
internal fun Ink.slab(x: Float, y: Float, rx: Float, ry: Float, hgt: Float, col: Int, tex: Tex = Tex.ROCK, top: Int = 0, crackCol: Int = 0) {
    contact(x, y + hgt + ry * 0.4f, rx * 1.15f, 0.8f, ry * 1.8f)
    val n = 22
    val ks = FloatArray(n) { r(0.94f, 1.07f) }
    fun px(i: Int) = x + kotlin.math.cos(6.2832f * i / n) * rx * ks[i % n]
    fun py(i: Int) = y + kotlin.math.sin(6.2832f * i / n) * ry * ks[i % n]
    val side = path { moveTo(px(0), py(0)); for (i in 1..n / 2) lineTo(px(i), py(i)); for (i in n / 2 downTo 0) { val g = 1f + 0.1f * r(0.4f, 1.6f); lineTo(x + (px(i) - x) * g, py(i) + hgt * r(0.86f, 1.12f)) }; close() }
    body(side, col, tex, 0.75f, 90f, 0.2f, 0.7f, 0.5f, 1.5f, 0.6f)
    c.save(); c.clipPath(side)
    for (i in 0 until n / 2) { val a = px(i); raw(poly(a, py(i), px(i + 1), py(i + 1), (a + px(i + 1)) / 2f + r(-5f, 5f), py(i) + hgt * r(0.6f, 1f)), if (i % 2 == 0) 0xFF000000.toInt() else sun, if (i % 2 == 0) 0.26f else 0.1f); if (crackCol != 0) stroke(crackCol, 1.4f, 0.9f) { moveTo(a, py(i)); lineTo(a + r(-6f, 6f), py(i) + hgt * 0.5f); lineTo(a + r(-9f, 9f), py(i) + hgt) } }
    c.restore()
    val t = path { moveTo(px(0), py(0)); for (i in 1 until n) lineTo(px(i), py(i)); close() }
    body(t, if (top != 0) top else light(col, 0.14f), tex, 0.55f, 80f, 0.3f, 0.4f, 0.95f, 1.6f, 0f, 0.45f)
    if (crackCol != 0) { c.save(); c.clipPath(t); repeat(6) { var a = x + r(-0.7f, 0.7f) * rx; var b = y + r(-0.7f, 0.7f) * ry; stroke(crackCol, 1.3f, 0.95f) { moveTo(a, b); repeat(4) { a += r(-16f, 16f); b += r(-4f, 4f); lineTo(a, b) } } }; c.restore() }
}

/** A mushroom that glows from below. */
internal fun Ink.mushroom(x: Float, y: Float, h: Float, col: Int, lit: Float = 0.6f) {
    contact(x, y, h * 0.3f)
    body(path { moveTo(x - h * 0.07f, y - h * 0.7f); quadTo(x - h * 0.05f, y - h * 0.3f, x - h * 0.13f, y); lineTo(x + h * 0.13f, y); quadTo(x + h * 0.04f, y - h * 0.35f, x + h * 0.08f, y - h * 0.7f); close() }, mix(col, 0xFFF4EFE0.toInt(), 0.6f), Tex.PLASTER, 0.4f, 40f, rimW = 0.8f)
    val cap = path { moveTo(x - h * 0.46f, y - h * 0.62f); cubicTo(x - h * 0.42f, y - h * 1.08f, x + h * 0.42f, y - h * 1.08f, x + h * 0.46f, y - h * 0.62f); quadTo(x, y - h * 0.5f, x - h * 0.46f, y - h * 0.62f); close() }
    body(cap, col, Tex.PLASTER, 0.4f, 50f, 0.45f, 0.6f, 0.9f, 1.3f, 0f)
    oval(x, y - h * 0.62f, h * 0.4f, h * 0.06f, light(col, 0.55f), 0.8f)
    for (i in 0 until 5) oval(x + r(-0.3f, 0.3f) * h, y - h * r(0.72f, 0.88f), h * r(0.02f, 0.05f), h * r(0.015f, 0.035f), light(col, 0.7f), 0.8f)
    pulse(x, y - h * 0.55f, h * 1f, col, lit * 0.6f, 0.35f, r(0.6f, 1.4f))
}

/** A hanging lamp with its light. */
internal fun Ink.lantern(x: Float, y: Float, s: Float, col: Int = 0xFFFFB050.toInt(), metal: Int = 0xFF5A4630.toInt(), swing: Float = 2f, rope: Float = 30f) {
    piece(x, y, s * 2.4f, rope + s * 3f, Move.SWAY, swing, r(0.7f, 1.2f)) {
        val cx = s * 1.2f
        rod(cx, 0f, cx, rope, 1f, metal)
        val t = rope
        body(poly(cx - s * 0.62f, t + s * 0.55f, cx, t, cx + s * 0.62f, t + s * 0.55f), metal, Tex.METAL, 0.5f, 30f, rimW = 0.9f, ao = 0f)
        val g = path { addRoundRect(android.graphics.RectF(cx - s * 0.45f, t + s * 0.55f, cx + s * 0.45f, t + s * 1.8f), s * 0.15f, s * 0.15f, Path.Direction.CW) }
        raw(g, light(col, 0.35f)); glow(cx, t + s * 1.2f, s * 1f, 0xFFFFFFFF.toInt(), 0.7f)
        for (i in -1..1) rod(cx + i * s * 0.45f, t + s * 0.55f, cx + i * s * 0.45f, t + s * 1.8f, s * 0.09f, metal)
        body(path { addRect(cx - s * 0.56f, t + s * 1.78f, cx + s * 0.56f, t + s * 2f, Path.Direction.CW) }, metal, Tex.METAL, 0.5f, 30f, rimW = 0.8f, ao = 0f)
    }
    pulse(x, y + rope + s * 1.2f, s * 4.2f, col, 0.55f, 0.22f, r(1.4f, 3f))
}

/** The whole square of a ground plan. */
internal fun Ink.sheet(col: Int) = rect(0f, 0f, 400f, 400f, col)
internal fun Ink.grain(t: Tex, a: Float, span: Float = 200f) = texture(path { addRect(0f, 0f, 400f, 400f, Path.Direction.CW) }, t, a, span)

/** The boss's mark on its platform: signs and a ring of light in its color. */
internal fun Ink.mark(v: Look, rx: Float = 98f, dy: Float = 16f, ry: Float = 22f, col: Int = v.accent, n: Int = 9) {
    if (!v.boss) return
    for (i in 0 until n) { val a = 3.1416f * (i + 0.5f) / n; rune(200f - kotlin.math.cos(a) * rx, gy + dy + kotlin.math.sin(a) * ry, 7f, col, 0.85f, i * 5 + v.accent.mod(7)) }
    pulse(200f, gy + 24f, 135f, col, 0.34f, 0.35f, if (v.mega) 2.4f else 1.1f, ry = 38f)
}

/** A line of dark contact where the ground meets what stands behind it. */
internal fun Ink.seam(top: Float, h: Float = 36f, a: Float = 0.7f, col: Int = dark(hazeColor, 0.88f)) {
    fill.color = -1; fill.shader = android.graphics.LinearGradient(0f, top, 0f, top + h, fade(col, a), 0, Shader.TileMode.CLAMP); c.drawRect(-60f, top, 460f, top + h, fill); fill.shader = null
}

/** A fir tree, with snow when [snow] is given. */
internal fun Ink.fir(x: Float, y: Float, h: Float, col: Int, snow: Int = 0) {
    contact(x, y, h * 0.24f)
    rod(x, y, x, y - h * 0.3f, h * 0.06f, 0xFF4A3426.toInt())
    val n = 6
    for (i in 0 until n) {
        val t = i / n.toFloat(); val yb = y - h * (0.1f + 0.72f * t); val w = h * 0.31f * (1f - t * 0.8f); val yt = yb - h * 0.32f
        val p = path { moveTo(x, yt); quadTo(x + w * 0.3f, yb - h * 0.1f, x + w, yb + h * 0.02f); val m = 5; for (k in 1..m * 2) { val f = k / (m * 2f); lineTo(x + w - 2f * w * f, yb + (if (k % 2 == 0) h * 0.02f else -h * 0.035f) + h * 0.03f * kotlin.math.sin(f * 3.1416f)) }; quadTo(x - w * 0.3f, yb - h * 0.1f, x, yt); close() }
        body(p, col, Tex.LEAF, 0.6f, h * 0.5f, 0.3f, 0.6f, 0.5f, 1.2f, 0.45f)
        if (snow != 0) { c.save(); c.clipPath(p); val s = if (sunX < x) -1f else 1f; raw(poly(x, yt - 4f, x + s * w * 1.1f, yb + h * 0.01f, x + s * w * 0.6f, yb - h * 0.03f, x + s * w * 0.4f, yb - h * 0.005f, x - s * w * 0.05f, yb - h * 0.09f), air(snow), 0.9f); raw(poly(x, yt - 4f, x - s * w * 0.8f, yb - h * 0.02f, x - s * w * 0.4f, yb - h * 0.06f, x, yb - h * 0.12f), air(dark(snow, 0.35f)), 0.7f); c.restore() }
    }
}

/** An upright carved stone. */
internal fun Ink.menhir(x: Float, y: Float, w: Float, h: Float, col: Int, sign: Int = 0, tex: Tex = Tex.ROCK, lean: Float = 0f) {
    contact(x, y, w * 0.9f)
    val p = path { moveTo(x - w * 0.5f, y); lineTo(x - w * 0.46f + lean * 0.5f, y - h * 0.55f); lineTo(x - w * 0.34f + lean, y - h * 0.93f); lineTo(x + w * 0.05f + lean, y - h); lineTo(x + w * 0.36f + lean, y - h * 0.88f); lineTo(x + w * 0.45f + lean * 0.5f, y - h * 0.4f); lineTo(x + w * 0.52f, y); close() }
    body(p, col, tex, 0.7f, 80f, rimW = 1.8f)
    c.save(); c.clipPath(p); raw(poly(x + w * 0.05f + lean, y - h, x + w * 0.6f + lean, y - h, x + w * 0.6f, y, x + w * 0.16f, y), 0xFF000000.toInt(), if (sunX < x) 0.32f else 0.06f); c.restore()
    if (sign != 0) for (i in 0 until 3) rune(x + lean * 0.6f - w * 0.06f, y - h * (0.3f + i * 0.22f), w * 0.3f, sign, 0.95f)
}

/** A long pointed blade of stone, ice or shadow leaning by [ang]. */
internal fun Ink.spike(x: Float, y: Float, w: Float, h: Float, ang: Float, col: Int, tex: Tex = Tex.ROCK, texA: Float = 0.6f) {
    c.save(); c.translate(x, y); c.rotate(ang)
    val ox = sunX; val oy = sunY; sunX -= x; sunY -= y
    body(path { moveTo(-w / 2, 6f); quadTo(-w * 0.3f, -h * 0.5f, 0f, -h); quadTo(w * 0.22f, -h * 0.45f, w / 2, 6f); close() }, col, tex, texA, 80f, 0.3f, 0.65f, 0.8f, 1.6f)
    raw(path { moveTo(w * 0.04f, 6f); quadTo(w * 0.05f, -h * 0.5f, 0f, -h); quadTo(w * 0.22f, -h * 0.45f, w / 2, 6f); close() }, 0xFF000000.toInt(), if (sunX < 0) 0.34f else 0.08f)
    sunX = ox; sunY = oy
    c.restore()
}

/** A thick pipe with collars. */
internal fun Ink.pipe(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, col: Int, collars: Int = 3) {
    rod(x0, y0, x1, y1, w, col)
    val d = max(1f, hypot(x1 - x0, y1 - y0)); val dx = (x1 - x0) / d; val dy = (y1 - y0) / d
    for (i in 0 until collars) { val t = (i + 0.5f) / collars; val x = x0 + (x1 - x0) * t; val y = y0 + (y1 - y0) * t; line.strokeCap = android.graphics.Paint.Cap.BUTT; rod(x - dx * w * 0.18f, y - dy * w * 0.18f, x + dx * w * 0.18f, y + dy * w * 0.18f, w * 1.3f, light(col, 0.12f)); line.strokeCap = android.graphics.Paint.Cap.ROUND }
}
