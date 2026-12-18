package com.spellcast.duel.audio

import com.spellcast.duel.audio.SoundEngine.RATE
import com.spellcast.duel.audio.SoundEngine.n
import com.spellcast.duel.game.Element
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Element impacts built the way sound designers layer them: a sharp ATTACK (the first 50 ms
 * that tell the ear what hit), a BODY in the element's character, and a TAIL of what is left
 * (crackling embers, falling shards, rolling thunder, rubble...). [v] varies every layer a
 * little so the variants never sound alike.
 */
internal object ElementLayers {
    private fun idx(sec: Float) = (sec * RATE).toInt()

    /** One complete impact of [e]: attack + body + tail, normalized. */
    fun impact(e: Element, v: Float, rnd: Random): FloatArray {
        val out = FloatArray(n(2.4f))
        when (e) {
            Element.FIRE -> {
                thump(out, 0f, 72f * v, 0.55f, 0.9f)
                noiseBurst(out, 0f, 0.05f, 1800f, 0.6f, 0.8f)
                roar(out, 0.01f, 0.9f, 2400f * v, 260f, 0.85f, 2.4f)
                embers(out, 0.15f, 1.6f, 70, 0.28f, rnd)
            }
            Element.ICE -> {
                noiseBurst(out, 0f, 0.025f, 6500f, 3f, 0.9f)
                ping(out, 0f, 3300f * v, 0.5f, 3.1f, 0.35f)
                shards(out, 0.01f, 0.7f, 34, 2600f * v, 7600f * v, 0.13f, rnd)
                shimmer(out, 0.1f, 1.7f, floatArrayOf(2093f, 2637f, 3136f, 3951f).map { it * v }.toFloatArray(), 0.07f, rnd)
                thump(out, 0f, 120f * v, 0.25f, 0.35f)
            }
            Element.LIGHTNING -> {
                crack(out, 0f, 0.12f, 1f)
                arcs(out, 0.02f, 0.55f, 0.32f, v, rnd)
                thunder(out, 0.12f, 2.2f, 0.75f, v, rnd)
            }
            Element.EARTH -> {
                thump(out, 0f, 48f * v, 0.8f, 1f)
                noiseBurst(out, 0f, 0.06f, 700f, 1f, 0.6f)
                rumble(out, 0.02f, 1.2f, 0.55f, 180f)
                debris(out, 0.08f, 1.3f, 30, 0.22f, rnd)
            }
            Element.SHADOW -> {
                thump(out, 0f, 58f * v, 0.5f, 0.6f)
                swell(out, 0f, 1.5f, 98f * v, 0.28f)
                whisperSwell(out, 0.05f, 1.6f, 0.5f, rnd)
                sweepDown(out, 0.05f, 1.1f, 330f * v, 60f, 0.18f)
            }
            Element.LIGHT -> {
                ping(out, 0f, 2637f * v, 0.4f, 1.0f, 0.4f)
                noiseBurst(out, 0f, 0.03f, 8000f, 2f, 0.35f)
                choir(out, 0.02f, 1.6f, floatArrayOf(523.3f, 659.3f, 784f, 1046.5f).map { it * v }.toFloatArray(), 0.16f)
                shimmer(out, 0.15f, 1.8f, floatArrayOf(2093f, 2637f, 3136f, 4186f).map { it * v }.toFloatArray(), 0.06f, rnd)
                thump(out, 0f, 110f, 0.3f, 0.3f)
            }
            Element.ARCANE -> {
                sweepDown(out, 0f, 0.3f, 2200f * v, 280f, 0.32f)
                thump(out, 0f, 90f * v, 0.4f, 0.5f)
                hum(out, 0.03f, 1.2f, 110f * v, 0.22f)
                sparkles(out, 0.08f, 1.6f, 40, 0.08f, rnd)
            }
            Element.WATER -> {
                noiseBurst(out, 0f, 0.04f, 1200f, 1.2f, 0.7f)
                thump(out, 0f, 90f * v, 0.35f, 0.45f)
                roar(out, 0.01f, 0.7f, 3000f * v, 400f, 0.55f, 1.2f)
                drips(out, 0.2f, 1.2f, 9, 0.18f, v, rnd)
            }
            Element.AIR -> {
                noiseBurst(out, 0f, 0.03f, 3000f, 0.8f, 0.6f)
                gust(out, 0f, 1.0f, v, 0.75f)
                thump(out, 0f, 105f * v, 0.3f, 0.4f)
            }
            Element.NATURE -> {
                debris(out, 0f, 0.25f, 18, 0.25f, rnd, wood = true)
                thump(out, 0f, 95f * v, 0.4f, 0.55f)
                whisperSwell(out, 0.05f, 0.9f, 0.25f, rnd)
                shimmer(out, 0.1f, 1.0f, floatArrayOf(659f, 784f, 988f).map { it * v }.toFloatArray(), 0.06f, rnd)
            }
            Element.TIME -> {
                ping(out, 0f, 660f * v, 1.8f, 2.76f, 0.35f)
                ticks(out, 0f, 1.2f, 8, 0.12f)
                thump(out, 0f, 100f, 0.35f, 0.4f)
                sweepDown(out, 0.1f, 1.4f, 1200f * v, 300f, 0.08f)
            }
        }
        return loud(Dsp.normalize(trim(out), 0.9f), 0.11f)
    }

    /**
     * Evens out loudness between elements: a quiet sound with a sharp transient (ice's crack
     * over its shimmer) gets its body raised and its peak gently compressed.
     */
    private fun loud(x: FloatArray, targetRms: Float): FloatArray {
        val rms = Dsp.rms(x)
        if (rms <= 0f || rms >= targetRms) return x
        val g = (targetRms / rms).coerceAtMost(4f)
        val norm = kotlin.math.tanh(g)
        for (i in x.indices) x[i] = kotlin.math.tanh(x[i] * g) / norm * 0.9f
        return x
    }

    /** A short element-colored "ignite" that starts every cast (the attack of the cast sound). */
    fun castAttack(e: Element, rnd: Random): FloatArray {
        val out = FloatArray(n(0.35f))
        when (e) {
            Element.FIRE -> { noiseBurst(out, 0f, 0.08f, 900f, 0.8f, 0.7f); thump(out, 0f, 110f, 0.15f, 0.4f) }
            Element.ICE -> { ping(out, 0f, 3520f, 0.25f, 3.1f, 0.4f); noiseBurst(out, 0f, 0.03f, 7000f, 2f, 0.3f) }
            Element.LIGHTNING -> { crack(out, 0f, 0.05f, 0.7f); arcs(out, 0.01f, 0.2f, 0.25f, 1f, rnd) }
            Element.EARTH -> { thump(out, 0f, 70f, 0.25f, 0.8f); debris(out, 0f, 0.2f, 6, 0.2f, rnd) }
            Element.SHADOW -> { sweepDown(out, 0f, 0.3f, 400f, 120f, 0.3f) }
            Element.LIGHT -> { ping(out, 0f, 2093f, 0.3f, 1f, 0.35f) }
            Element.ARCANE -> { sparkles(out, 0f, 0.3f, 10, 0.12f, rnd); ping(out, 0f, 1318f, 0.25f, 1.5f, 0.2f) }
            Element.WATER -> { noiseBurst(out, 0f, 0.05f, 1500f, 1.5f, 0.5f) }
            Element.AIR -> { noiseBurst(out, 0f, 0.1f, 2500f, 0.7f, 0.5f) }
            Element.NATURE -> { debris(out, 0f, 0.15f, 5, 0.2f, rnd, wood = true) }
            Element.TIME -> { ticks(out, 0f, 0.3f, 3, 0.2f) }
        }
        return Dsp.normalize(trim(out), 0.7f)
    }

    // ------------------------------------------------------------------
    // Layers. Each adds into [out] starting at [at] seconds.
    // ------------------------------------------------------------------

    /** A punchy low hit: a sine dropping from a click to [f] Hz. */
    fun thump(out: FloatArray, at: Float, f: Float, len: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        var ph = 0f
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val t = i.toFloat() / RATE
            ph += Dsp.TAU * (f + f * 2.5f * exp(-t * 40f)) / RATE
            out[j] += Dsp.drive(sin(ph) + 0.35f * sin(2f * ph), 1.5f) * exp(-t * 6f / len) * min(1f, t / 0.002f) * amp
        }
    }

    /** A burst of band-passed noise: the "smack" of contact. */
    fun noiseBurst(out: FloatArray, at: Float, len: Float, f: Float, q: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        val svf = Dsp.Svf()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            out[j] += svf.bp(Dsp.white(), f, q) * (1f - k).pow(2f) * amp * 1.6f
        }
    }

    /** Roaring flame or water: pink noise through a resonant low-pass sweeping down, saturated. */
    fun roar(out: FloatArray, at: Float, len: Float, f0: Float, f1: Float, amp: Float, drive: Float) {
        val s0 = idx(at); val n = idx(len)
        val pink = Dsp.Pink(); val svf = Dsp.Svf()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            val f = f1 + (f0 - f1) * (1f - k).pow(2f)
            val flicker = 0.7f + 0.3f * sin(i * Dsp.TAU * 13f / RATE + sin(i * 0.0007f) * 3f)
            val x = svf.lp(pink.next() * 4f, f, 1.4f)
            out[j] += Dsp.tube(x, drive) * flicker * min(1f, k / 0.03f) * (1f - k).pow(1.4f) * amp
        }
    }

    /** Crackling embers: random short pops with falling density. */
    fun embers(out: FloatArray, at: Float, len: Float, count: Int, amp: Float, rnd: Random) {
        val s0 = idx(at)
        repeat(count) {
            val p = s0 + idx(rnd.nextFloat().pow(1.8f) * len)
            val d = idx(0.002f + rnd.nextFloat() * 0.006f)
            val a = amp * (0.3f + rnd.nextFloat()) * (1f - (p - s0).toFloat() / idx(len)).coerceAtLeast(0.1f)
            val svf = Dsp.Svf()
            val f = 1500f + rnd.nextFloat() * 4000f
            for (i in 0 until d) {
                val j = p + i; if (j >= out.size) break
                out[j] += svf.bp(Dsp.white(), f, 1.5f) * (1f - i.toFloat() / d) * a * 2f
            }
        }
    }

    /** An inharmonic struck ping (glass, bell), partial ratio [ratio]. */
    fun ping(out: FloatArray, at: Float, f: Float, len: Float, ratio: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        val fm = Dsp.Fm()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val t = i.toFloat() / RATE
            out[j] += fm.next(f, ratio, 1.6f * exp(-t * 12f)) * exp(-t * 5f / len) * min(1f, t / 0.001f) * amp
        }
    }

    /** A shower of falling shards: many short detuned pings, denser at the start. */
    fun shards(out: FloatArray, at: Float, len: Float, count: Int, f0: Float, f1: Float, amp: Float, rnd: Random) {
        repeat(count) {
            val st = at + rnd.nextFloat().pow(2.2f) * len
            val f = f0 + rnd.nextFloat() * (f1 - f0)
            ping(out, st, f, 0.05f + rnd.nextFloat() * 0.18f, 2.76f + rnd.nextFloat() * 0.3f, amp * (0.5f + rnd.nextFloat()))
        }
    }

    /** A crystalline shimmer: slow random bell tones that ring and fade. */
    fun shimmer(out: FloatArray, at: Float, len: Float, freqs: FloatArray, amp: Float, rnd: Random) {
        for ((k, f) in freqs.withIndex()) {
            val st = at + k * 0.06f + rnd.nextFloat() * 0.1f
            val s0 = idx(st); val n = idx(len)
            var p1 = 0f; var p2 = 0f
            for (i in 0 until n) {
                val j = s0 + i; if (j >= out.size) break
                val t = i.toFloat() / RATE
                p1 += Dsp.TAU * f / RATE; p2 += Dsp.TAU * f * 1.003f / RATE
                val trem = 0.75f + 0.25f * sin(t * Dsp.TAU * (5f + k))
                out[j] += (sin(p1) + sin(p2)) * 0.5f * trem * exp(-t * 3f / len) * min(1f, t / 0.01f) * amp
            }
        }
    }

    /** The snap of a strike: a few ms of white noise with a square-wave bite. */
    fun crack(out: FloatArray, at: Float, len: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        var ph = 0f
        val hp = Dsp.Svf()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            ph += Dsp.TAU * (3000f * exp(-k * 5f) + 150f) / RATE
            val sq = if (sin(ph) > 0f) 0.4f else -0.4f
            out[j] += (hp.hp(Dsp.white(), 1500f, 0.8f) * 1.2f + sq) * (1f - k).pow(3f) * amp
        }
    }

    /** Buzzing electric arcs: an FM buzz on the mains hum, gated in random stutters. */
    fun arcs(out: FloatArray, at: Float, len: Float, amp: Float, v: Float, rnd: Random) {
        val s0 = idx(at); val n = idx(len)
        val fm = Dsp.Fm(); val bp = Dsp.Svf()
        var gate = 1f; var gateT = 0
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            if (--gateT <= 0) { gate = if (rnd.nextFloat() < 0.7f) 1f else 0.15f; gateT = idx(0.01f + rnd.nextFloat() * 0.04f) }
            val k = i.toFloat() / n
            val x = fm.next(120f * v, 7.03f, 4f) * 0.6f + Dsp.white() * 0.4f
            out[j] += Dsp.drive(bp.bp(x, 1800f + 900f * sin(i * 0.0011f), 1.2f) * 2f, 2f) * gate * (1f - k).pow(1.2f) * amp
        }
    }

    /** Rolling thunder: low noise in rumbling bursts fading into the distance, with a slow pan-free roll. */
    fun thunder(out: FloatArray, at: Float, len: Float, amp: Float, v: Float, rnd: Random) {
        val s0 = idx(at); val n = idx(len)
        val lp = Dsp.Svf(); val lp2 = Dsp.Svf()
        val bursts = FloatArray(5) { rnd.nextFloat() * 0.7f }
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            var roll = 0.35f
            for (b in bursts) roll += exp(-((k - b) * 10f).pow(2)) * 0.65f
            val x = lp2.lp(lp.lp(Dsp.white() * 6f, 140f * v + 220f * (1f - k), 1.1f), 400f, 0.7f)
            out[j] += Dsp.drive(x * roll, 2.2f) * (1f - k).pow(1.5f) * min(1f, k / 0.04f) * amp
        }
    }

    /** A deep rumble of the ground. */
    fun rumble(out: FloatArray, at: Float, len: Float, amp: Float, f: Float) {
        val s0 = idx(at); val n = idx(len)
        val lp = Dsp.Svf(); val o = Dsp.Osc()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            val x = lp.lp(Dsp.white() * 5f, f, 1.2f) + o.sine(38f) * 0.4f
            out[j] += Dsp.drive(x, 1.8f) * (1f - k).pow(1.3f) * min(1f, k / 0.05f) * amp
        }
    }

    /** Rock (or [wood]) debris: dense short knocks with resonant bodies, bouncing to a stop. */
    fun debris(out: FloatArray, at: Float, len: Float, count: Int, amp: Float, rnd: Random, wood: Boolean = false) {
        repeat(count) {
            val st = at + rnd.nextFloat().pow(1.6f) * len
            val s0 = idx(st); val d = idx(0.03f + rnd.nextFloat() * 0.06f)
            val f = if (wood) 400f + rnd.nextFloat() * 900f else 140f + rnd.nextFloat() * 420f
            val bp = Dsp.Svf()
            val a = amp * (0.4f + rnd.nextFloat()) * (1f - (st - at) / len).coerceAtLeast(0.15f)
            for (i in 0 until d) {
                val j = s0 + i; if (j >= out.size) break
                val t = i.toFloat() / RATE
                out[j] += (bp.bp(Dsp.white(), f, if (wood) 6f else 3f) * 2f + sin(Dsp.TAU * f * t) * 0.5f) * exp(-t * 70f) * a
            }
        }
    }

    /** A dark swelling drone that rises and sinks (shadow). */
    fun swell(out: FloatArray, at: Float, len: Float, f: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        val a = Dsp.Osc(); val b = Dsp.Osc(); val lp = Dsp.Svf()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            val x = lp.lp(a.saw(f * 0.995f, 8) + b.saw(f * 1.011f, 8), 200f + 900f * sin(k * Math.PI.toFloat()), 2f)
            out[j] += x * sin(k * Math.PI.toFloat()).pow(1.5f) * amp
        }
    }

    /** Whispers swelling in and out (shadow, nature): noise through moving vowel formants. */
    fun whisperSwell(out: FloatArray, at: Float, len: Float, amp: Float, rnd: Random) {
        val s0 = idx(at); val n = idx(len)
        val f1 = Dsp.Svf(); val f2 = Dsp.Svf(); val hi = Dsp.Svf()
        val seed = rnd.nextFloat() * 6f
        val rate = 4f + rnd.nextFloat() * 3f
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val t = i.toFloat() / RATE
            val k = i.toFloat() / n
            val x = Dsp.white()
            val v = f1.bp(x, 550f + 250f * sin(t * 8f + seed), 9f) * 1.4f + f2.bp(x, 1500f + 600f * sin(t * 5.7f + seed), 11f) + hi.bp(x, 5000f, 3f) * 0.3f
            val syl = (0.5f + 0.5f * sin(Dsp.TAU * rate * t + seed)).pow(2)
            out[j] += v * syl * sin(k * Math.PI.toFloat()) * amp * 2f
        }
    }

    /** A falling glide (arcane zap, shadow sinking). */
    fun sweepDown(out: FloatArray, at: Float, len: Float, f0: Float, f1: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        val fm = Dsp.Fm()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            val f = f1 + (f0 - f1) * (1f - k).pow(2.5f)
            out[j] += fm.next(f, 2f, 0.8f * (1f - k)) * (1f - k).pow(1.6f) * min(1f, k / 0.01f) * amp
        }
    }

    /** A choir-like chord: sawtooth voices through two vowel formants, with slow vibrato. */
    fun choir(out: FloatArray, at: Float, len: Float, freqs: FloatArray, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        for ((k, f) in freqs.withIndex()) {
            val o = Dsp.Osc(); val fa = Dsp.Svf(); val fb = Dsp.Svf()
            for (i in 0 until n) {
                val j = s0 + i; if (j >= out.size) break
                val t = i.toFloat() / RATE
                val kk = i.toFloat() / n
                val vib = 1f + 0.006f * sin(Dsp.TAU * (5.2f + k * 0.3f) * t)
                val x = o.saw(f * vib, 12)
                val y = fa.bp(x, 750f, 6f) * 1.3f + fb.bp(x, 1150f, 8f)
                out[j] += y * min(1f, kk / 0.08f) * (1f - kk).pow(1.3f) * amp
            }
        }
    }

    /** A magic hum: detuned sines beating against each other. */
    fun hum(out: FloatArray, at: Float, len: Float, f: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        val a = Dsp.Osc(); val b = Dsp.Osc(); val c = Dsp.Osc()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            out[j] += (a.sine(f) + b.sine(f * 1.008f) + 0.5f * c.sine(f * 2.003f)) * 0.4f * min(1f, k / 0.06f) * (1f - k).pow(1.2f) * amp
        }
    }

    /** Magical sparkles: short high blips scattered over time. */
    fun sparkles(out: FloatArray, at: Float, len: Float, count: Int, amp: Float, rnd: Random) {
        repeat(count) {
            val st = at + rnd.nextFloat() * len
            val f = 2500f + rnd.nextFloat() * 5000f
            val s0 = idx(st); val d = idx(0.04f + rnd.nextFloat() * 0.08f)
            val a = amp * (0.4f + rnd.nextFloat()) * (1f - (st - at) / len).coerceAtLeast(0.2f)
            for (i in 0 until d) {
                val j = s0 + i; if (j >= out.size) break
                val t = i.toFloat() / RATE
                out[j] += sin(Dsp.TAU * f * t) * exp(-t * 45f) * a
            }
        }
    }

    /** Water drops after a splash. */
    fun drips(out: FloatArray, at: Float, len: Float, count: Int, amp: Float, v: Float, rnd: Random) {
        repeat(count) {
            val st = at + rnd.nextFloat() * len
            val s0 = idx(st); val d = idx(0.08f)
            val f0 = (700f + rnd.nextFloat() * 700f) * v
            var ph = 0f
            for (i in 0 until d) {
                val j = s0 + i; if (j >= out.size) break
                val t = i.toFloat() / RATE
                ph += Dsp.TAU * f0 * (1f + 1.5f * t / 0.08f) / RATE
                out[j] += sin(ph) * exp(-t * 50f) * amp
            }
        }
    }

    /** A rushing gust. */
    fun gust(out: FloatArray, at: Float, len: Float, v: Float, amp: Float) {
        val s0 = idx(at); val n = idx(len)
        val bp = Dsp.Svf(); val pink = Dsp.Pink()
        for (i in 0 until n) {
            val j = s0 + i; if (j >= out.size) break
            val k = i.toFloat() / n
            val f = (400f + 1800f * sin(k * Math.PI.toFloat())) * v
            out[j] += bp.bp(pink.next() * 6f, f, 1.5f) * min(1f, k / 0.08f) * (1f - k).pow(1.6f) * amp
        }
    }

    /** Clock ticks, evenly spaced. */
    fun ticks(out: FloatArray, at: Float, len: Float, count: Int, amp: Float) {
        for (c in 0 until count) {
            val s0 = idx(at + c * len / count); val d = idx(0.03f)
            val f = if (c % 2 == 0) 2600f else 2000f
            for (i in 0 until d) {
                val j = s0 + i; if (j >= out.size) break
                val t = i.toFloat() / RATE
                out[j] += sin(Dsp.TAU * f * t) * exp(-t * 150f) * amp * (1f - c * 0.08f).coerceAtLeast(0.3f)
            }
        }
    }

    /** Cuts the silent end so short sounds do not hold a voice for nothing. */
    private fun trim(x: FloatArray): FloatArray {
        var peak = 0f
        for (v in x) peak = max(peak, kotlin.math.abs(v))
        val floor = peak * 0.002f
        var end = x.size
        while (end > RATE / 10 && kotlin.math.abs(x[end - 1]) < floor) end--
        // A short fade so the cut never clicks.
        val fade = min(idx(0.02f), end)
        for (i in 0 until fade) x[end - 1 - i] *= i.toFloat() / fade
        return x.copyOf(end)
    }
}
