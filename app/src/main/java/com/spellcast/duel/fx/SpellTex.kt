package com.spellcast.duel.fx

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedural textures for the spells, made once on a background thread: looping flipbooks of
 * noise fire, electric plasma, swirling energy, a void and water caustics, plus a few smoke puffs.
 * They are drawn as sprites (rotated, scaled, additive), which gives shader-like animated fire and
 * smoke on every phone without a GPU shader.
 *
 * The masks (`ALPHA_8`) take the paint's color when drawn, so one texture serves every color.
 * Until [ready] is true the spells draw their plain glow instead.
 */
object SpellTex {
    const val FRAMES = 12
    private const val SIZE = 128
    private const val PERIOD = 8

    @Volatile var ready = false
        private set

    /** Colored fire ball, tail towards -y (rotate it so the tail trails the shot). */
    lateinit var fire: Array<Bitmap> private set
    /** Electric plasma filaments (white-blue, colored at the rim). */
    lateinit var plasma: Array<Bitmap> private set
    /** A rotating swirl mask (tinted when drawn). */
    lateinit var swirl: Array<Bitmap> private set
    /** A churning blob mask for voids and mist (tinted when drawn). */
    lateinit var churn: Array<Bitmap> private set
    /** Water caustic light inside a sphere mask (tinted when drawn). */
    lateinit var caustic: Array<Bitmap> private set
    /** Four soft, irregular smoke puffs (masks). */
    lateinit var smoke: Array<Bitmap> private set
    /** A tileable noise mask for dissolving things (bright = goes last). */
    lateinit var dissolve: Bitmap private set
    /** A tileable honeycomb of glowing hexagon outlines (mask), for shield domes. */
    lateinit var hex: Bitmap private set

    private val lock = Any()

    /** Makes the textures if they don't exist yet (blocking). Safe to call from any thread. */
    fun warm() {
        if (ready) return
        synchronized(lock) {
            if (ready) return
            fire = Array(FRAMES) { fireFrame(it) }
            plasma = Array(FRAMES) { plasmaFrame(it) }
            swirl = Array(FRAMES) { swirlFrame(it) }
            churn = Array(FRAMES) { churnFrame(it) }
            caustic = Array(FRAMES) { causticFrame(it) }
            smoke = Array(4) { smokePuff(it) }
            dissolve = dissolveMask()
            hex = hexTile()
            ready = true
        }
    }

    /** Starts [warm] on a background thread. */
    fun warmAsync() {
        if (ready) return
        Thread({ runCatching { warm() } }, "spell-tex").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    /** The flipbook frame at [time] seconds for a loop of [fps] frames a second. */
    fun frame(book: Array<Bitmap>, time: Float, fps: Float = 20f, offset: Int = 0): Bitmap {
        val i = ((time * fps).toInt() + offset).mod(book.size)
        return book[i]
    }

    // ------------------------------------------------------------------
    // Noise (tileable gradient noise and fBm)
    // ------------------------------------------------------------------

    private val perm = IntArray(512).also { p ->
        val base = IntArray(256) { it }
        val r = java.util.Random(1337)
        for (i in 255 downTo 1) { val j = r.nextInt(i + 1); val t = base[i]; base[i] = base[j]; base[j] = t }
        for (i in 0 until 512) p[i] = base[i and 255]
    }

    private fun grad(h: Int, x: Float, y: Float): Float = when (h and 7) {
        0 -> x + y; 1 -> -x + y; 2 -> x - y; 3 -> -x - y
        4 -> x; 5 -> -x; 6 -> y; else -> -y
    }

    private fun fade(t: Float) = t * t * t * (t * (t * 6f - 15f) + 10f)

    /** Gradient noise in about -1..1 that repeats every [period] units on both axes. */
    fun noise(x: Float, y: Float, period: Int): Float {
        val fx = floor(x); val fy = floor(y)
        val xi = fx.toInt().mod(period); val yi = fy.toInt().mod(period)
        val xj = (xi + 1) % period; val yj = (yi + 1) % period
        val dx = x - fx; val dy = y - fy
        val u = fade(dx); val v = fade(dy)
        val a = grad(perm[perm[xi] + yi], dx, dy)
        val b = grad(perm[perm[xj] + yi], dx - 1f, dy)
        val c = grad(perm[perm[xi] + yj], dx, dy - 1f)
        val d = grad(perm[perm[xj] + yj], dx - 1f, dy - 1f)
        val ab = a + (b - a) * u
        val cd = c + (d - c) * u
        return (ab + (cd - ab) * v) * 0.7071f
    }

    /** Fractal noise (octaves doubling in frequency, still tileable), about -1..1. */
    fun fbm(x: Float, y: Float, period: Int, octaves: Int = 4): Float {
        var sum = 0f; var amp = 0.5f; var f = 1f; var p = period
        for (i in 0 until octaves) {
            sum += amp * noise(x * f, y * f, p)
            amp *= 0.5f; f *= 2f; p *= 2
        }
        return sum
    }

    private fun smooth(e0: Float, e1: Float, x: Float): Float {
        val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun argb(a: Float, r: Float, g: Float, b: Float): Int = Color.argb(
        (a.coerceIn(0f, 1f) * 255).toInt(), (r.coerceIn(0f, 1f) * 255).toInt(),
        (g.coerceIn(0f, 1f) * 255).toInt(), (b.coerceIn(0f, 1f) * 255).toInt(),
    )

    private inline fun build(config: Bitmap.Config, size: Int = SIZE, px: (u: Float, v: Float) -> Int): Bitmap {
        val out = IntArray(size * size)
        for (j in 0 until size) for (i in 0 until size) {
            val u = (i + 0.5f) / size * 2f - 1f
            val v = (j + 0.5f) / size * 2f - 1f
            out[j * size + i] = px(u, v)
        }
        val argb = Bitmap.createBitmap(out, size, size, Bitmap.Config.ARGB_8888)
        if (config == Bitmap.Config.ARGB_8888) return argb
        val a = argb.extractAlpha()
        argb.recycle()
        return a
    }

    private fun alphaOnly(a: Float): Int = argb(a, 1f, 1f, 1f)

    // ------------------------------------------------------------------
    // Flipbooks
    // ------------------------------------------------------------------

    /**
     * Fire: noise scrolled along the tail (+y in the texture) inside a teardrop, colored by a
     * black-body ramp (white, yellow, orange, red, smoke). Loops because the noise repeats.
     */
    private fun fireFrame(f: Int): Bitmap {
        val scroll = f.toFloat() / FRAMES * PERIOD
        return build(Bitmap.Config.ARGB_8888) { u, v ->
            // A teardrop: round head around (0, -0.35), a tail narrowing to a point at v = 0.95.
            val hy = -0.35f
            val tail = ((v - hy) / (0.95f - hy)).coerceIn(0f, 1f)
            val halfW = 0.4f * (1f - tail * tail * 0.15f - tail * 0.85f)
            val d = if (v < hy) sqrt(u * u + (v - hy) * (v - hy)) / 0.4f else abs(u) / halfW.coerceAtLeast(0.02f)
            val density = 1f - d
            // Noise rising along the tail breaks the edge into licking tongues.
            val n = fbm(u * 2.6f + 3f, v * 1.8f + scroll, PERIOD, 4)
            val n2 = fbm(u * 5f - 7f, v * 3.5f + scroll * 2f, PERIOD, 3)
            var heat = density * 1.25f + n * 0.95f + n2 * 0.35f - tail * 0.55f
            heat = heat.coerceIn(0f, 1.2f) * (1f - smooth(0.85f, 1f, v))
            val r = smooth(0.05f, 0.32f, heat)
            val g = smooth(0.28f, 0.8f, heat)
            val b = smooth(0.7f, 1.1f, heat)
            val a = smooth(0.03f, 0.28f, heat)
            argb(a, r, g * 0.9f, b * 0.8f)
        }
    }

    /** Plasma: ridged noise filaments in a sphere, white-hot at the center, blue at the rim. */
    private fun plasmaFrame(f: Int): Bitmap {
        val t = f.toFloat() / FRAMES * PERIOD
        return build(Bitmap.Config.ARGB_8888) { u, v ->
            val r = sqrt(u * u + v * v)
            val mask = 1f - smooth(0.5f, 0.95f, r)
            // Thin ridges where the noise crosses zero: crackling filaments.
            val n1 = abs(fbm(u * 2.2f + t, v * 2.2f - t * 0.5f, PERIOD, 4))
            val n2 = abs(fbm(u * 3.1f - t * 0.5f + 5f, v * 3.1f + t, PERIOD, 3))
            val fil = (1f - smooth(0.0f, 0.06f, n1)) * 0.9f + (1f - smooth(0.0f, 0.04f, n2)) * 0.6f
            val core = exp(-r * r * 14f)
            val haze = exp(-r * r * 3f) * 0.18f
            val k = (fil * mask + core + haze).coerceIn(0f, 1f)
            val rim = smooth(0.15f, 0.8f, r)
            argb(k, 0.7f + 0.3f * (1f - rim), 0.86f + 0.14f * (1f - rim), 1f)
        }
    }

    /** Swirl: noise in polar coordinates, twisted towards the center and turning as it loops. */
    private fun swirlFrame(f: Int): Bitmap {
        val spin = f.toFloat() / FRAMES
        return build(Bitmap.Config.ALPHA_8) { u, v ->
            val r = sqrt(u * u + v * v)
            val ang = (atan2(v, u) / (2f * PI.toFloat()) + 0.5f) // 0..1
            val twist = ang + r * 0.9f - spin
            val n = fbm(twist * PERIOD, r * 3f, PERIOD, 3) * 0.5f + 0.5f
            val arms = 0.5f + 0.5f * sin((twist * 3f) * 2f * PI.toFloat())
            val mask = (1f - smooth(0.5f, 0.98f, r)) * smooth(0.0f, 0.25f, r + 0.1f)
            alphaOnly(mask * (0.35f * n + 0.65f * arms * n * 1.4f))
        }
    }

    /** Churn: slowly boiling blobs in a soft disc (voids, mist, clouds). */
    private fun churnFrame(f: Int): Bitmap {
        val t = f.toFloat() / FRAMES * PERIOD
        return build(Bitmap.Config.ALPHA_8) { u, v ->
            val r = sqrt(u * u + v * v)
            val ang = atan2(v, u)
            val wob = fbm(cos(ang) * 1.5f + t * 0.25f + 4f, sin(ang) * 1.5f + 4f, PERIOD, 3) * 0.25f
            val edge = 1f - smooth(0.55f + wob, 0.95f + wob, r)
            val n = fbm(u * 2f + t, v * 2f + t * 0.5f, PERIOD, 4) * 0.5f + 0.5f
            alphaOnly(edge * smooth(0.25f, 0.8f, n) * 1.1f)
        }
    }

    /** Caustics: bright wavy cells of light inside a sphere, like sun through water. */
    private fun causticFrame(f: Int): Bitmap {
        val t = f.toFloat() / FRAMES * PERIOD
        return build(Bitmap.Config.ALPHA_8) { u, v ->
            val r = sqrt(u * u + v * v)
            val mask = 1f - smooth(0.7f, 0.97f, r)
            val a = abs(fbm(u * 2f + t * 0.5f, v * 2f - t * 0.25f, PERIOD, 3))
            val b = abs(fbm(u * 2f - t * 0.25f + 3f, v * 2f + t * 0.5f + 1f, PERIOD, 3))
            val lines = 1f - smooth(0.0f, 0.12f, min(a, b))
            val shade = 0.25f + 0.35f * (1f - r) + smooth(0.6f, 0.95f, r) * 0.6f
            alphaOnly(mask * (lines * 0.8f + shade * 0.5f))
        }
    }

    private fun smokePuff(k: Int): Bitmap = build(Bitmap.Config.ALPHA_8, 96) { u, v ->
        val r = sqrt(u * u + v * v)
        val ang = atan2(v, u)
        val wob = fbm(cos(ang) * 1.2f + k * 2.3f, sin(ang) * 1.2f + k * 1.7f, PERIOD, 3) * 0.35f
        val edge = 1f - smooth(0.35f + wob, 0.92f + wob, r)
        val n = fbm(u * 2.5f + k * 5f, v * 2.5f, PERIOD, 4) * 0.5f + 0.5f
        alphaOnly(edge * (0.35f + 0.65f * n))
    }

    private fun dissolveMask(): Bitmap = build(Bitmap.Config.ALPHA_8) { u, v ->
        val n = fbm((u + 1f) * 4f, (v + 1f) * 4f, PERIOD, 4) * 0.5f + 0.5f
        alphaOnly(n)
    }

    /**
     * Honeycomb tile: flat-topped hexagons of side 26 px; the tile is 3 sides wide and two
     * hexagon heights tall, so it repeats without seams (rounded to whole pixels).
     */
    private fun hexTile(): Bitmap {
        val side = 26f
        val hh = side * 1.7320508f
        val tw = (side * 3f).toInt()
        val th = hh.toInt() * 1
        val bmp = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE; strokeWidth = 2.2f; color = 0xFFFFFFFF.toInt()
        }
        val fillP = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0x30FFFFFF }
        val path = android.graphics.Path()
        fun hexAt(cx: Float, cy: Float) {
            path.reset()
            for (i in 0..6) {
                val a = (i % 6) * PI.toFloat() / 3f
                val x = cx + cos(a) * side * 0.96f; val y = cy + sin(a) * side * 0.96f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            c.drawPath(path, fillP)
            c.drawPath(path, p)
        }
        // Columns at x = 0, 1.5 side, 3 side (the last wraps to the first); odd columns shifted half a height.
        for (col in -1..2) for (row in -1..1) {
            val cx = col * side * 1.5f
            val cy = row * th.toFloat() + (if (col.mod(2) == 1) th / 2f else 0f)
            hexAt(cx, cy)
        }
        val a = bmp.extractAlpha()
        bmp.recycle()
        return a
    }

    /** For tests: a little summary that textures are made and differ between frames. */
    internal fun describe(): String = if (!ready) "not ready" else
        "fire ${fire.size}x${fire[0].width}, plasma ${plasma.size}, swirl ${swirl.size}, churn ${churn.size}, caustic ${caustic.size}, smoke ${smoke.size}"
}
