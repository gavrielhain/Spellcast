package com.spellcast.duel.audio

import com.spellcast.duel.audio.SoundEngine.RATE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * The building blocks of the synthesizer: envelopes, resonant filters, FM operators,
 * distortion, delay and reverb, a limiter and stereo panning. Used both offline (to build
 * sound buffers) and live (in the mixer), so nothing here allocates per sample.
 */
internal object Dsp {
    const val TAU = (2.0 * PI).toFloat()

    fun white(): Float = Random.nextFloat() * 2f - 1f

    /** Soft saturation: [drive] 1 is gentle, 4+ is crunchy. Output stays within -1..1. */
    fun drive(x: Float, drive: Float): Float = tanh(x * drive) / tanh(drive.coerceAtLeast(0.01f))

    /** Asymmetric tube-like distortion (adds even harmonics, good for growls and roars). */
    fun tube(x: Float, drive: Float): Float {
        val y = x * drive
        return if (y >= 0f) tanh(y) else tanh(y * 0.6f) / 0.6f * 0.8f
    }

    /** Bit-free wavefolder for metallic FM-ish grit. */
    fun fold(x: Float, amount: Float): Float = sin(x * amount * 1.5707964f)

    /** Constant-power pan: [pan] -1 (left) .. 1 (right). Returns the left gain (right = [panR]). */
    fun panL(pan: Float): Float = cos((pan.coerceIn(-1f, 1f) + 1f) * 0.25f * PI.toFloat())
    fun panR(pan: Float): Float = sin((pan.coerceIn(-1f, 1f) + 1f) * 0.25f * PI.toFloat())

    /** A note number (69 = A4) to Hz. */
    fun hz(note: Float): Float = 440f * 2f.pow((note - 69f) / 12f)

    /** Polyblep-free but band-limited enough saw for low notes (sum of a few harmonics). */
    fun softSaw(phase: Float, harmonics: Int = 8): Float {
        var s = 0f
        for (k in 1..harmonics) s += sin(phase * k) / k
        return s * 0.55f
    }

    /**
     * Attack, decay, sustain, release over a sound of [length] seconds: the release starts at
     * length - [release].
     */
    class Adsr(val attack: Float, val decay: Float, val sustain: Float, val release: Float, val curve: Float = 2f) {
        fun at(t: Float, length: Float): Float {
            val relStart = (length - release).coerceAtLeast(0f)
            val level = when {
                t < attack -> (t / attack).coerceIn(0f, 1f).pow(1f / curve.coerceAtLeast(1f))
                t < attack + decay -> 1f - (1f - sustain) * ((t - attack) / decay).pow(1f / curve.coerceAtLeast(1f))
                else -> sustain
            }
            if (t < relStart) return level
            val r = ((t - relStart) / release.coerceAtLeast(0.001f)).coerceIn(0f, 1f)
            return level * (1f - r).pow(curve)
        }
    }

    /**
     * A resonant state-variable filter (Chamberlin, oversampled twice): low-, band- and
     * high-pass outputs at once, cheap to sweep every sample.
     */
    class Svf {
        var low = 0f; private set
        var band = 0f; private set
        var high = 0f; private set
        fun run(x: Float, freq: Float, q: Float) {
            val f = 2f * sin(PI.toFloat() * min(freq, RATE * 0.2f) / (RATE * 2f))
            val damp = 1f / q.coerceAtLeast(0.5f)
            repeat(2) {
                high = x - low - damp * band
                band += f * high
                low += f * band
            }
            if (abs(band) > 40f) { band = 0f; low = 0f } // never blow up on a wild sweep
        }
        fun lp(x: Float, freq: Float, q: Float = 0.707f): Float { run(x, freq, q); return low }
        fun bp(x: Float, freq: Float, q: Float = 2f): Float { run(x, freq, q); return band }
        fun hp(x: Float, freq: Float, q: Float = 0.707f): Float { run(x, freq, q); return high }
        fun reset() { low = 0f; band = 0f; high = 0f }
    }

    /** RBJ biquad (fixed coefficients): precise static filters and the vowel formants. */
    class Biquad {
        private var b0 = 1f; private var b1 = 0f; private var b2 = 0f; private var a1 = 0f; private var a2 = 0f
        private var x1 = 0f; private var x2 = 0f; private var y1 = 0f; private var y2 = 0f

        fun lowpass(f: Float, q: Float = 0.707f) = set(f, q, 0)
        fun highpass(f: Float, q: Float = 0.707f) = set(f, q, 1)
        fun bandpass(f: Float, q: Float = 2f) = set(f, q, 2)

        private fun set(f: Float, q: Float, type: Int): Biquad {
            val w = TAU * min(f, RATE * 0.45f) / RATE
            val cw = cos(w); val sw = sin(w)
            val alpha = sw / (2f * q.coerceAtLeast(0.1f))
            val a0: Float
            when (type) {
                0 -> { b0 = (1f - cw) / 2f; b1 = 1f - cw; b2 = (1f - cw) / 2f }
                1 -> { b0 = (1f + cw) / 2f; b1 = -(1f + cw); b2 = (1f + cw) / 2f }
                else -> { b0 = alpha; b1 = 0f; b2 = -alpha }
            }
            a0 = 1f + alpha
            a1 = -2f * cw / a0; a2 = (1f - alpha) / a0
            b0 /= a0; b1 /= a0; b2 /= a0
            return this
        }

        fun process(x: Float): Float {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y
        }
    }

    /** Pink-ish noise (Paul Kellet's economy filter): warmer than white, good for wind and roar. */
    class Pink {
        private var b0 = 0f; private var b1 = 0f; private var b2 = 0f
        fun next(): Float {
            val w = white()
            b0 = 0.99765f * b0 + w * 0.0990460f
            b1 = 0.96300f * b1 + w * 0.2965164f
            b2 = 0.57000f * b2 + w * 1.0526913f
            return (b0 + b1 + b2 + w * 0.1848f) * 0.2f
        }
    }

    /** A two-operator FM voice: the modulator at [ratio] x the carrier, depth [index]. */
    class Fm {
        private var pc = 0f
        private var pm = 0f
        fun next(freq: Float, ratio: Float, index: Float): Float {
            pm += TAU * freq * ratio / RATE
            if (pm > TAU) pm -= TAU
            pc += TAU * freq / RATE
            if (pc > TAU) pc -= TAU
            return sin(pc + index * sin(pm))
        }
    }

    /** A simple sine/saw oscillator with its own phase. */
    class Osc {
        private var ph = 0f
        fun sine(freq: Float): Float { step(freq); return sin(ph) }
        fun saw(freq: Float, harmonics: Int = 8): Float { step(freq); return softSaw(ph, harmonics) }
        fun tri(freq: Float): Float { step(freq); val p = ph / TAU; return 4f * abs(p - 0.5f) - 1f }
        fun square(freq: Float, harmonics: Int = 6): Float {
            step(freq)
            var s = 0f
            var k = 1
            while (k <= harmonics * 2) { s += sin(ph * k) / k; k += 2 }
            return s * 0.9f
        }
        private fun step(freq: Float) { ph += TAU * freq / RATE; if (ph > TAU) ph -= TAU }
    }

    /** A feedback delay line (echo); [time] seconds, up to [maxTime]. */
    class Delay(maxTime: Float) {
        private val buf = FloatArray((maxTime * RATE).toInt().coerceAtLeast(2))
        private var pos = 0
        fun process(x: Float, time: Float, feedback: Float): Float {
            val d = (time * RATE).toInt().coerceIn(1, buf.size - 1)
            var r = pos - d
            if (r < 0) r += buf.size
            val y = buf[r]
            buf[pos] = x + y * feedback
            pos = (pos + 1) % buf.size
            return y
        }
    }

    /**
     * A stereo Freeverb-style room: 4 damped combs and 2 all-passes per channel, the right
     * channel slightly detuned for width. Light enough to run live in the mixer.
     */
    class Reverb(size: Float = 1f, private val damping: Float = 0.3f) {
        private val combL = intArrayOf(1116, 1188, 1277, 1356).map { Comb((it * size).toInt()) }
        private val combR = intArrayOf(1139, 1211, 1300, 1379).map { Comb((it * size).toInt()) }
        private val apL = intArrayOf(556, 441).map { AllPass(it) }
        private val apR = intArrayOf(579, 464).map { AllPass(it) }
        var feedback = 0.8f
        var outL = 0f; private set
        var outR = 0f; private set

        fun process(inL: Float, inR: Float) {
            val x = (inL + inR) * 0.5f * 0.12f
            var l = 0f; var r = 0f
            for (c in combL) l += c.process(x, feedback, damping)
            for (c in combR) r += c.process(x, feedback, damping)
            for (a in apL) l = a.process(l)
            for (a in apR) r = a.process(r)
            outL = l; outR = r
        }

        /** Silences the tail (after a broken block, so nothing bad keeps ringing). */
        fun reset() {
            for (c in combL) c.reset(); for (c in combR) c.reset()
            for (a in apL) a.reset(); for (a in apR) a.reset()
            outL = 0f; outR = 0f
        }

        private class Comb(len: Int) {
            private val buf = FloatArray(len.coerceAtLeast(8))
            private var i = 0
            private var store = 0f
            fun process(x: Float, fb: Float, damp: Float): Float {
                val y = buf[i]
                store = y * (1f - damp) + store * damp
                buf[i] = x + store * fb
                i = (i + 1) % buf.size
                return y
            }
            fun reset() { java.util.Arrays.fill(buf, 0f); store = 0f }
        }

        private class AllPass(len: Int) {
            private val buf = FloatArray(len)
            private var i = 0
            fun process(x: Float): Float {
                val b = buf[i]
                buf[i] = x + b * 0.5f
                i = (i + 1) % buf.size
                return b - x
            }
            fun reset() { java.util.Arrays.fill(buf, 0f) }
        }
    }

    /**
     * A peak limiter for the master bus: instant attack, smooth release, then a gentle soft
     * clip, so a pile-up of big hits gets quieter instead of distorting.
     */
    class Limiter(private val ceiling: Float = 0.92f, releaseSec: Float = 0.12f) {
        private val rel = exp(-1f / (releaseSec * RATE))
        var gain = 1f; private set
        fun process(l: Float, r: Float): Float {
            val peak = max(abs(l), abs(r))
            val want = if (peak * gain > ceiling) ceiling / peak else 1f
            gain = if (want < gain) want else want + (gain - want) * rel
            return gain
        }
        fun reset() { gain = 1f }
        fun clip(x: Float): Float = if (abs(x) < 0.8f) x else tanh(x * 1.1f) / tanh(1.1f) * if (abs(x) > 1.4f) 0.98f else 1f
    }

    /**
     * Vowel formants (Hz, bandwidth-ish Q, gain) for boss voices: a, o, u, e, i.
     * Shift them down for a bigger, darker creature.
     */
    val VOWELS: Array<FloatArray> = arrayOf(
        floatArrayOf(800f, 1150f, 2900f),
        floatArrayOf(450f, 800f, 2830f),
        floatArrayOf(325f, 700f, 2700f),
        floatArrayOf(400f, 1600f, 2700f),
        floatArrayOf(290f, 1870f, 2800f),
    )

    /** Normalizes [x] in place so its peak is [peak]. */
    fun normalize(x: FloatArray, peak: Float = 0.9f): FloatArray {
        var m = 0f
        for (v in x) m = max(m, abs(v))
        if (m > 0.0001f) { val k = peak / m; for (i in x.indices) x[i] *= k }
        return x
    }

    /** Root mean square of a buffer (tests use it to check that sounds are not silent). */
    fun rms(x: FloatArray): Float {
        var s = 0.0
        for (v in x) s += v * v
        return sqrt(s / x.size.coerceAtLeast(1)).toFloat()
    }
}
