package com.spellcast.duel.audio

import com.spellcast.duel.audio.SoundEngine.RATE
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * A voice of its own for every boss, from formant synthesis: a glottal buzz with the boss's
 * pitch and throat size, shaped by vowel formants, with a character layer from its world
 * (an icy breath, a metal ring, a ghostly octave, bubbles, a crackle of fire...). Mega bosses
 * are lower, bigger and get a sub-bass rumble under every sound.
 */
internal object BossVoices {
    /** The settings that make a boss sound like itself. */
    class Profile(
        val pitch: Float,
        /** < 1 shifts the formants down: a bigger throat. */
        val size: Float,
        val growl: Float,
        val breath: Float,
        val flutterHz: Float,
        val vowelA: Int,
        val vowelB: Int,
        /** 0 none, 1 metal ring, 2 ghost octave, 3 icy breath, 4 fire crackle, 5 bubbles, 6 glass, 7 choir, 8 robot steps. */
        val color: Int,
        val drive: Float,
        val mega: Boolean,
        val seed: Int,
    )

    fun profile(boss: Boss): Profile {
        val r = Random(boss.ordinal * 131 + 7)
        val ch = boss.chapter
        val color = when (ch) {
            Chapter.ELEMENTS -> 4
            Chapter.SHADOWS -> 2
            Chapter.FROZEN -> 3
            Chapter.TIME -> 8
            Chapter.CHAOS -> 4
            Chapter.FOREST -> 0
            Chapter.DEPTHS -> 5
            Chapter.SKY_CITY -> 1
            Chapter.STARS -> 7
            Chapter.CLOCKWORK -> 8
            Chapter.CRYSTAL -> 6
            Chapter.CIRCUS -> 0
            Chapter.DREAMS -> 2
            Chapter.GATE -> 7
        }
        val mega = boss.isMega
        // Later bosses in a chapter are bigger; the circus is shrill, the dreams soft.
        val late = ((boss.numberInChapter - 1) / 6f).coerceIn(0f, 1f)
        var pitch = 120f - 45f * late + r.nextFloat() * 30f
        if (ch == Chapter.CIRCUS) pitch *= 1.6f
        if (mega) pitch *= 0.6f
        return Profile(
            pitch = pitch,
            size = (0.92f - 0.2f * late - r.nextFloat() * 0.08f) * if (mega) 0.78f else 1f,
            growl = (0.3f + 0.6f * r.nextFloat()) * if (ch == Chapter.DREAMS || ch == Chapter.STARS) 0.3f else 1f,
            breath = 0.25f + 0.4f * r.nextFloat(),
            flutterHz = 18f + r.nextFloat() * 26f,
            vowelA = r.nextInt(5),
            vowelB = r.nextInt(5),
            color = color,
            drive = 1.4f + r.nextFloat() * 1.6f + if (ch == Chapter.CHAOS || mega) 1.5f else 0f,
            mega = mega,
            seed = boss.ordinal,
        )
    }

    /** The roar, growl and laugh of [boss] (two variants each). */
    fun build(boss: Boss): Map<Vocal, Array<FloatArray>> {
        val p = profile(boss)
        val r = Random(p.seed * 17 + 3)
        return mapOf(
            Vocal.BOSS_ROAR to Array(2) { roar(p, r, 1.2f + r.nextFloat() * 0.3f) },
            Vocal.BOSS_GROWL to Array(2) { growl(p, r) },
            Vocal.BOSS_LAUGH to Array(2) { laugh(p, r) },
        )
    }

    private fun roar(p: Profile, r: Random, sec: Float): FloatArray {
        val contour = floatArrayOf(0.8f, 1.15f, 1.05f, 0.75f, 0.6f).map { it * p.pitch }.toFloatArray()
        val out = voice(p, r, sec, contour, p.vowelA, (p.vowelA + 1) % 5, 1f)
        if (p.mega) sub(out, p.pitch * 0.5f, 0.35f)
        return finish(out, 0.95f)
    }

    private fun growl(p: Profile, r: Random): FloatArray {
        val contour = floatArrayOf(1f, 0.85f, 0.8f).map { it * p.pitch * 0.9f }.toFloatArray()
        val out = voice(p, r, 0.5f + r.nextFloat() * 0.15f, contour, p.vowelB, 2, 0.85f)
        if (p.mega) sub(out, p.pitch * 0.5f, 0.25f)
        return finish(out, 0.85f)
    }

    private fun laugh(p: Profile, r: Random): FloatArray {
        val beats = 4
        val step = (0.2f * RATE).toInt()
        val out = FloatArray(step * beats + (0.4f * RATE).toInt())
        for (b in 0 until beats) {
            val f = p.pitch * (1.25f - b * 0.08f)
            val h = voice(p, r, 0.17f, floatArrayOf(f * 1.1f, f), 0, 1, 0.9f - b * 0.12f)
            for (i in h.indices) if (b * step + i < out.size) out[b * step + i] += h[i]
        }
        return finish(out, 0.85f)
    }

    /**
     * The voice itself: glottal pulses following [contour] (Hz), through three formant bands
     * gliding from vowel [va] to [vb], with throat flutter, breath and the world's color.
     */
    private fun voice(p: Profile, r: Random, sec: Float, contour: FloatArray, va: Int, vb: Int, amp: Float): FloatArray {
        val len = (sec * RATE).toInt()
        val out = FloatArray(len)
        val b1 = Dsp.Svf(); val b2 = Dsp.Svf(); val b3 = Dsp.Svf()
        val hiss = Dsp.Svf()
        val ring = Dsp.Osc()
        val a = Dsp.VOWELS[va]; val b = Dsp.VOWELS[vb]
        var ph = 0f
        var ph2 = 0f
        var bubble = 0f
        val jit = 0.96f + r.nextFloat() * 0.08f
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val pos = t * (contour.size - 1)
            val k = pos.toInt().coerceAtMost(contour.size - 2)
            var f0 = (contour[k] + (contour[k + 1] - contour[k]) * (pos - k)) * jit
            f0 *= 1f + 0.012f * sin(Dsp.TAU * 5f * i / RATE)
            if (p.color == 8) f0 = floor(f0 / 12f) * 12f // stepped, mechanical pitch
            if (p.color == 5) f0 *= 1f + 0.06f * sin(Dsp.TAU * 9f * i / RATE) // a watery wobble
            ph += f0 / RATE
            ph -= floor(ph)
            val saw = 2f * ph - 1f
            val flutter = 1f + p.growl * sin(Dsp.TAU * p.flutterHz * i / RATE) * (0.6f + 0.4f * Dsp.white())
            var src = saw * flutter + Dsp.white() * p.breath
            if (p.color == 2) { // a ghostly second voice an octave below
                ph2 += f0 * 0.5f / RATE; ph2 -= floor(ph2)
                src += (2f * ph2 - 1f) * 0.6f
            }
            val f1 = (a[0] + (b[0] - a[0]) * t) * p.size
            val f2 = (a[1] + (b[1] - a[1]) * t) * p.size
            val f3 = (a[2] + (b[2] - a[2]) * t) * p.size
            var y = b1.bp(src, f1, 6f) * 1.2f + b2.bp(src, f2, 8f) * 0.7f + b3.bp(src, f3, 10f) * 0.3f
            y = Dsp.tube(y, p.drive)
            when (p.color) {
                1 -> y = y * (0.55f + 0.45f * ring.sine(f0 * 3.7f)) // ring modulation: metal
                3 -> y += hiss.bp(Dsp.white(), 6500f, 1.5f) * 0.35f // icy breath
                4 -> if (r.nextFloat() < 0.002f) bubble = 1f // fire crackle pops
                5 -> if (r.nextFloat() < 0.0008f) bubble = 1f // bubbles
                6 -> y += ring.sine(f0 * 8.1f) * 0.12f * y // glassy shimmer
                7 -> y = y * 0.7f + b3.band * 0.6f // a choir-like airy top
                8 -> y = y * (if (sin(Dsp.TAU * 14f * i / RATE) > 0f) 1f else 0.55f) // robotic chop
            }
            if (bubble > 0.01f) {
                y += sin(Dsp.TAU * (if (p.color == 5) 600f else 2500f) * bubble * bubble * i / RATE) * bubble * 0.4f
                bubble *= 0.997f
            }
            val e = min(1f, t / 0.06f) * (1f - t).pow(1.1f)
            out[i] = y * e * amp
        }
        return out
    }

    /** A sub-bass rumble under a mega boss's voice. */
    private fun sub(x: FloatArray, f: Float, amp: Float) {
        var ph = 0f
        for (i in x.indices) {
            val t = i.toFloat() / x.size
            ph += Dsp.TAU * max(30f, f) / RATE
            x[i] += sin(ph) * amp * min(1f, t / 0.05f) * (1f - t)
        }
    }

    private fun finish(x: FloatArray, peak: Float): FloatArray = Dsp.normalize(x, peak)

    /**
     * The warning before a boss's big attack: a low, swelling two-note horn (FM brass) with a
     * tremolo, so the ear knows to get ready even before the eye does.
     */
    fun warningHorn(): FloatArray {
        val len = (1.1f * RATE).toInt()
        val out = FloatArray(len)
        val fm = Dsp.Fm(); val fm2 = Dsp.Fm()
        for (i in 0 until len) {
            val t = i.toFloat() / RATE
            val second = t > 0.45f
            val f = if (second) 98f else 110f
            val e = if (!second) min(1f, t / 0.12f) * (1f - 0.3f * (t / 0.45f)) else min(1f, (t - 0.45f) / 0.08f) * exp(-(t - 0.45f) * 2.2f)
            val idx = 2.5f * e
            val trem = 0.85f + 0.15f * sin(Dsp.TAU * 7f * t)
            val y = fm.next(f, 1f, idx) * 0.6f + fm2.next(f * 1.5f, 1f, idx * 0.6f) * 0.3f
            out[i] = Dsp.drive(y * e * trem, 1.8f) * 0.8f
        }
        return Dsp.normalize(out, 0.85f)
    }

    /** For tests: how far apart two voices are (mean absolute spectral-ish difference). */
    internal fun distance(a: FloatArray, b: FloatArray): Float {
        val n = min(a.size, b.size)
        var d = 0f
        for (i in 0 until n step 32) d += abs(abs(a[i]) - abs(b[i]))
        return d / (n / 32).coerceAtLeast(1)
    }
}
