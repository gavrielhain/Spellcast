package com.spellcast.duel.fx.scenery

import android.graphics.Bitmap
import android.graphics.Canvas
import com.spellcast.duel.fx.SpellTex
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * What surfaces are made of. Each is a tile of light and shade (white where the bumps face the light,
 * black where they turn away), laid over a shape's own colors, so one tile serves every color.
 * Made the first time they are needed and kept: 256 KB each.
 */
internal enum class Tex(private val strength: Float) {
    STONE(3.2f), ROCK(4.4f), WOOD(3f), BARK(4.6f), SAND(2.6f), ICE(3f), METAL(2.4f), CLOTH(2.4f), CRYSTAL(3f), LEAF(4.2f), SCALE(3.4f), PLASTER(1.8f);

    private var made: Bitmap? = null
    val tile: Bitmap get() = made ?: synchronized(this) { made ?: relief().also { made = it } }

    /** Height at (x, y), both 0..1, repeating at the edges. */
    private fun height(x: Float, y: Float): Float = when (this) {
        STONE -> SpellTex.fbm(x * 8f, y * 8f, 8, 5) * 0.8f - crack(x, y, 5, 0.05f) * 0.55f - pits(x, y) * 0.3f
        ROCK -> ridged(x * 4f, y * 6f, 4, 6) * 1.1f + SpellTex.fbm(x * 16f, y * 16f, 16, 3) * 0.35f - crack(x, y, 4, 0.04f) * 0.4f
        WOOD -> {
            val warp = SpellTex.fbm(x * 4f, y * 2f, 4, 2)
            sin((x * 14f + warp * 1.1f) * 6.2832f) * 0.16f + SpellTex.noise(x * 64f, y * 4f, 64) * 0.4f + SpellTex.fbm(x * 8f, y * 4f, 8, 3) * 0.3f
        }
        BARK -> (1f - abs(SpellTex.noise(x * 12f + SpellTex.noise(x * 4f, y * 4f, 4) * 0.8f, y * 3f, 12)) * 2f) * 0.6f + SpellTex.fbm(x * 24f, y * 8f, 24, 3) * 0.4f
        SAND -> sin((y * 12f + SpellTex.fbm(x * 3f, y * 3f, 3, 3) * 2.2f) * 6.2832f) * 0.22f + SpellTex.noise(x * 64f, y * 64f, 64) * 0.2f
        ICE -> SpellTex.fbm(x * 3f, y * 3f, 3, 3) * 0.7f + crack(x, y, 4, 0.03f) * 0.5f + crack(x + 0.3f, y + 0.4f, 7, 0.02f) * 0.25f
        METAL -> SpellTex.noise(x * 4f, y * 96f, 96) * 0.12f + SpellTex.fbm(x * 6f, y * 6f, 6, 4) * 0.35f - pits(x, y) * 0.35f
        CLOTH -> (sin(x * 256f * 0.785f) + sin(y * 256f * 0.785f)) * 0.06f + sin((x * 5f + SpellTex.noise(x * 3f, y * 3f, 3) * 0.6f) * 6.2832f) * 0.35f
        CRYSTAL -> cells(x, y, 5) * 0.9f + SpellTex.fbm(x * 4f, y * 4f, 4, 2) * 0.3f
        LEAF -> (1f - cells(x, y, 14)) * 0.55f + (1f - cells(x + 0.21f, y + 0.37f, 7)) * 0.7f
        SCALE -> { val r = y * 12f; val s = x * 10f + if (floor(r).toInt() % 2 == 0) 0.5f else 0f; val u = s - floor(s) - 0.5f; val v = r - floor(r); 0.7f * sqrt((1f - min(1f, u * u * 4f + (1f - v) * (1f - v) * 0.7f)).coerceAtLeast(0f)) }
        PLASTER -> SpellTex.fbm(x * 6f, y * 6f, 6, 6) * 0.9f
    }

    private fun relief(): Bitmap {
        val n = SIZE
        val hs = FloatArray(n * n)
        for (j in 0 until n) for (i in 0 until n) hs[j * n + i] = height(i / n.toFloat(), j / n.toFloat())
        val out = IntArray(n * n)
        for (j in 0 until n) for (i in 0 until n) {
            val l = hs[j * n + (i + n - 1) % n]; val r = hs[j * n + (i + 1) % n]
            val u = hs[((j + n - 1) % n) * n + i]; val d = hs[((j + 1) % n) * n + i]
            // The light comes from the upper left; low places are also a little darker.
            val s = ((r - l) * 0.6f + (d - u) * 0.8f) * strength + (hs[j * n + i]) * 0.45f
            out[j * n + i] = if (s >= 0f) ((min(1f, s) * 200f).toInt() shl 24) or 0xFFFFFF else (min(1f, -s) * 235f).toInt() shl 24
        }
        return Bitmap.createBitmap(out, n, n, Bitmap.Config.ARGB_8888)
    }

    companion object {
        const val SIZE = 256

        fun ridged(x: Float, y: Float, p: Int, oct: Int): Float {
            var s = 0f; var a = 0.5f; var f = 1f; var q = p
            for (i in 0 until oct) { s += a * (1f - 2f * abs(SpellTex.noise(x * f, y * f, q * 2))); a *= 0.5f; f *= 2f; q *= 2 }
            return s * 0.7f
        }

        private fun hash(x: Int, y: Int, k: Int): Float {
            var h = x * 374761393 + y * 668265263 + k * 1274126177
            h = (h xor (h ushr 13)) * 1274126177
            return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
        }

        /** Distances to the nearest and second nearest point of a scattered grid of [n] cells. */
        private inline fun <T> voronoi(x: Float, y: Float, n: Int, out: (Float, Float) -> T): T {
            val gx = x * n; val gy = y * n
            val ix = floor(gx).toInt(); val iy = floor(gy).toInt()
            var a = 9f; var b = 9f
            for (dy in -1..1) for (dx in -1..1) {
                val cx = (ix + dx).mod(n); val cy = (iy + dy).mod(n)
                val px = ix + dx + 0.15f + 0.7f * hash(cx, cy, 1) - gx
                val py = iy + dy + 0.15f + 0.7f * hash(cx, cy, 2) - gy
                val d = px * px + py * py
                if (d < a) { b = a; a = d } else if (d < b) b = d
            }
            return out(sqrt(a), sqrt(b))
        }

        /** 1 on the lines between cells, falling to 0. */
        fun crack(x: Float, y: Float, n: Int, w: Float): Float {
            val wx = x + SpellTex.noise(x * 6f, y * 6f, 6) * 0.03f; val wy = y + SpellTex.noise(x * 6f + 3f, y * 6f, 6) * 0.03f
            return voronoi(wx, wy, n) { a, b -> (1f - (b - a) / (w * n)).coerceIn(0f, 1f) }
        }

        fun cells(x: Float, y: Float, n: Int): Float = voronoi(x, y, n) { a, _ -> min(1f, a * 1.2f) }
        private fun pits(x: Float, y: Float): Float = voronoi(x, y, 18) { a, _ -> (1f - a * 3.2f).coerceIn(0f, 1f) }

        private var fogMade: Bitmap? = null
        /** Soft tileable fog (a mask: it takes the paint's color). */
        val fog: Bitmap get() = fogMade ?: mask { x, y ->
            val f = SpellTex.fbm(x * 4f, y * 3f, 12, 5)
            ((f + 0.18f) * 1.5f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        }.also { fogMade = it }

        private var cloudMade: Bitmap? = null
        /** Fine wisps, for nebulas, smoke and aurora. */
        val wisps: Bitmap get() = cloudMade ?: mask { x, y ->
            val q = SpellTex.fbm(x * 4f, y * 4f, 4, 3)
            val f = SpellTex.fbm(x * 4f + q * 1.6f, y * 4f + q * 1.2f, 4, 5)
            ((f + 0.12f) * 2f).coerceIn(0f, 1f).let { it * it }
        }.also { cloudMade = it }

        private var causticMade: Bitmap? = null
        /** Light through water: bright curling lines. */
        val caustics: Bitmap get() = causticMade ?: mask { x, y ->
            val wx = x + SpellTex.noise(x * 4f, y * 4f, 4) * 0.05f; val wy = y + SpellTex.noise(x * 4f + 2f, y * 4f + 1f, 4) * 0.05f
            val c = voronoi(wx, wy, 6) { a, b -> (1f - (b - a) * 1.5f).coerceIn(0f, 1f) }
            c * c * c
        }.also { causticMade = it }

        private var streakMade: Bitmap? = null
        /** Long falling streaks (tiles downward), for waterfalls, lava and light curtains. */
        val streaks: Bitmap get() = streakMade ?: mask { x, y ->
            ((SpellTex.noise(x * 32f, y * 2f, 32) + SpellTex.noise(x * 16f, y * 4f, 16)) * 0.7f + 0.3f).coerceIn(0f, 1f)
        }.also { streakMade = it }

        private fun mask(f: (Float, Float) -> Float): Bitmap {
            val out = IntArray(SIZE * SIZE)
            for (j in 0 until SIZE) for (i in 0 until SIZE) out[j * SIZE + i] = ((f(i / 256f, j / 256f) * 255f).toInt().coerceIn(0, 255) shl 24) or 0xFFFFFF
            return Bitmap.createBitmap(out, SIZE, SIZE, Bitmap.Config.ARGB_8888)
        }

        /** A looping flame (masks, tail up), 48x80. */
        val flame: Array<Bitmap> by lazy {
            Array(12) { f ->
                val w = 48; val h = 80; val out = IntArray(w * h); val sc = f / 12f * 4f
                for (j in 0 until h) for (i in 0 until w) {
                    val u = (i + 0.5f) / w * 2f - 1f; val v = (j + 0.5f) / h
                    val up = 1f - v
                    val n = SpellTex.noise(u * 1.3f + 5f, v * 2.4f + sc, 4) * 0.55f * up + SpellTex.noise(u * 3f + 9f, v * 4.8f + sc * 2f, 8) * 0.28f * up
                    val wd = (if (v > 0.78f) sqrt((1f - (v - 0.78f) / 0.22f).coerceAtLeast(0f)) else kotlin.math.exp(-(0.78f - v) * 2.3f)) * 0.5f
                    val a = ((wd - abs(u + n)) / (0.12f + 0.3f * wd)).coerceIn(0f, 1f) * (v * 3.2f).coerceIn(0f, 1f)
                    out[j * w + i] = ((a * 255f).toInt() shl 24) or 0xFFFFFF
                }
                val b = Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888); b.extractAlpha().also { b.recycle() }
            }
        }

        /** A strip of fog: repeats sideways, fades out above and below (mask). */
        val band: Bitmap by lazy { strip { x, y -> ((SpellTex.fbm(x * 4f, y * 2f + 1f, 4, 5) + 0.2f) * 1.6f).coerceIn(0f, 1f) } }
        /** The same as hanging curtains of light (aurora). */
        val curtain: Bitmap by lazy { strip { x, y ->
            val q = SpellTex.noise(x * 4f, 0.5f, 4) * 0.35f
            val low = 0.62f + SpellTex.fbm(x * 3f, 2.5f, 3, 3) * 0.55f
            val ray = 0.45f + 0.55f * (SpellTex.noise(x * 32f + q * 9f, 3.5f, 32) + 0.5f).coerceIn(0f, 1f)
            val d = low - y
            (if (d < 0f) (1f + d * 9f).coerceAtLeast(0f) else kotlin.math.exp(-d * 3.2f)) * ray * 1.15f
        } }
        private fun strip(f: (Float, Float) -> Float): Bitmap {
            val w = 384; val h = 96; val out = IntArray(w * h)
            for (j in 0 until h) { val y = (j + 0.5f) / h; val e = (sin(y * 3.1416f)).let { it * (2f - it) }
                for (i in 0 until w) out[j * w + i] = ((f(i / w.toFloat(), y) * e * 255f).toInt().coerceIn(0, 255) shl 24) or 0xFFFFFF }
            val b = Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888); return b.extractAlpha().also { b.recycle() }
        }

        /** A shaft of light: soft sides, fading downward (mask). */
        val beam: Bitmap by lazy {
            val w = 64; val h = 128; val out = IntArray(w * h)
            for (j in 0 until h) for (i in 0 until w) {
                val u = (i + 0.5f) / w * 2f - 1f; val v = (j + 0.5f) / h
                val hw = 0.35f + 0.6f * v
                val e = (1f - abs(u) / hw).coerceIn(0f, 1f); val s = e * e * (3f - 2f * e)
                val streak = 0.75f + 0.25f * sin(u / hw * 9f) * sin(u / hw * 4f + 1f)
                out[j * w + i] = ((s * streak * (1f - v) * (v * 12f).coerceAtMost(1f) * 255f).toInt().coerceIn(0, 255) shl 24) or 0xFFFFFF
            }
            val b = Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888); b.extractAlpha().also { b.recycle() }
        }

        /** Ice, scorch and cracks left on the ground by spells: sprites drawn flat on it. */
        val scorch: Bitmap by lazy { mark { r, a, n -> val d = r + n * 0.5f; if (d > 0.95f) 0 else shade(0x120804, ((0.95f - d) * 1.9f).coerceIn(0f, 0.85f)) } }
        val frost: Bitmap by lazy { mark { r, a, n ->
            val arm = abs(((a / 6.2832f * 8f) % 1f + 1f) % 1f - 0.5f) * 2f
            val spike = (1f - r * (1.05f + arm * 0.9f) + n * 0.35f).coerceIn(0f, 1f)
            shade(if (arm < 0.25f) 0xFFFFFF else 0xBFEBFF, (spike * 1.3f).coerceIn(0f, 0.85f))
        } }
        val cracks: Bitmap by lazy {
            val b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
            val c = Canvas(b); val k = Ink(c, 192f, 77)
            repeat(11) { i ->
                var a = i * 0.571f + k.r(-0.2f, 0.2f); var x = 96f; var y = 96f
                var w = 5f
                while (w > 0.6f) {
                    val nx = x + kotlin.math.cos(a) * 11f; val ny = y + sin(a) * 11f
                    k.stroke(0xFFFFFFFF.toInt(), w, 1f) { moveTo(x, y); lineTo(nx, ny) }
                    x = nx; y = ny; a += k.r(-0.55f, 0.55f); w *= k.r(0.72f, 0.9f)
                }
            }
            b.extractAlpha()
        }

        private fun shade(rgb: Int, a: Float) = ((a * 255f).toInt() shl 24) or rgb
        private fun mark(px: (Float, Float, Float) -> Int): Bitmap {
            val n = 160; val out = IntArray(n * n)
            for (j in 0 until n) for (i in 0 until n) {
                val u = (i + 0.5f) / n * 2f - 1f; val v = (j + 0.5f) / n * 2f - 1f
                out[j * n + i] = px(sqrt(u * u + v * v), kotlin.math.atan2(v, u), SpellTex.fbm(u * 3f + 8f, v * 3f + 8f, 32, 4))
            }
            return Bitmap.createBitmap(out, n, n, Bitmap.Config.ARGB_8888)
        }
    }
}
