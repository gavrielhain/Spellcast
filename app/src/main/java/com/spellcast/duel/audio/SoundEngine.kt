package com.spellcast.duel.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** Every sound in the game. All of them are synthesized in code, no audio files. */
enum class Sfx {
    WHOOSH, FIRE_CAST, LIGHTNING, BOOM, BIG_BOOM, SHIELD_HUM, BLOCK, ICE, HEAL, VORTEX,
    HIT, FIZZLE, COMBO, TICK, GONG, VICTORY, DEFEAT, CLICK, LEVEL_UP, REFLECT,
    COMBO_STEAM, COMBO_SHATTER, COMBO_FIRESTORM, COMBO_MIRROR, COMBO_SANCTUARY, DUAL_CAST
}

/**
 * A tiny software mixer: one streaming float AudioTrack, a mixing thread and voices made of
 * pre-synthesized sample buffers. Includes a looping ambient drone and a "magic pen" loop.
 */
object SoundEngine {
    const val RATE = 44100
    private const val BLOCK = 512

    private class Voice(val data: FloatArray, var pos: Float, val rate: Float, val gain: Float, val loop: Boolean, val tag: Int)

    private val buffers = HashMap<Sfx, FloatArray>()
    private val voices = ArrayList<Voice>()
    private val lock = Any()

    @Volatile private var ready = false
    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile var soundOn = true
    @Volatile var musicOn = true

    private var drone: FloatArray? = null
    private var pen: FloatArray? = null
    @Volatile private var droneTarget = 0f
    private var droneGain = 0f
    @Volatile private var penTarget = 0f
    private var penGain = 0f
    private var dronePos = 0
    private var penPos = 0
    private var thread: Thread? = null

    /** Synthesizes everything on a background thread and starts the mixer. Safe to call twice. */
    fun init() {
        if (thread != null) return
        val t = Thread({ runMixer() }, "spellcast-audio")
        t.priority = Thread.MAX_PRIORITY
        thread = t
        running = true
        t.start()
    }

    fun play(s: Sfx, gain: Float = 1f, pitch: Float = 1f) {
        if (!ready || !soundOn) return
        val data = buffers[s] ?: return
        val p = pitch * (0.97f + Random.nextFloat() * 0.06f)
        synchronized(lock) {
            if (voices.size > 24) voices.removeAt(0)
            voices.add(Voice(data, 0f, p, gain, false, s.ordinal))
        }
    }

    fun setAmbient(on: Boolean) { droneTarget = if (on) 0.55f else 0f }
    fun setPen(on: Boolean) { penTarget = if (on) 0.22f else 0f }
    fun pause() { paused = true }
    fun resume() { paused = false }

    private fun runMixer() {
        try {
            synthesizeAll()
        } catch (_: Throwable) {
        }
        ready = true
        val minBuf = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(max(minBuf, BLOCK * 4 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        } catch (_: Throwable) {
            return
        }
        val out = FloatArray(BLOCK)
        var playing = false
        while (running) {
            if (paused) {
                if (playing) { track.pause(); track.flush(); playing = false }
                try { Thread.sleep(40) } catch (_: InterruptedException) {}
                continue
            }
            if (!playing) { track.play(); playing = true }
            mix(out)
            track.write(out, 0, BLOCK, AudioTrack.WRITE_BLOCKING)
        }
        track.release()
    }

    private fun mix(out: FloatArray) {
        java.util.Arrays.fill(out, 0f)
        synchronized(lock) {
            val it = voices.iterator()
            while (it.hasNext()) {
                val v = it.next()
                var pos = v.pos
                val d = v.data
                var i = 0
                while (i < out.size) {
                    val ip = pos.toInt()
                    if (ip >= d.size - 1) break
                    val frac = pos - ip
                    out[i] += (d[ip] * (1f - frac) + d[ip + 1] * frac) * v.gain
                    pos += v.rate
                    i++
                }
                v.pos = pos
                if (pos.toInt() >= d.size - 1) it.remove()
            }
        }
        // Ambient drone and pen loop with smoothed gains.
        val dr = drone
        val pn = pen
        val dTarget = if (musicOn) droneTarget else 0f
        val pTarget = if (soundOn) penTarget else 0f
        for (i in out.indices) {
            droneGain += (dTarget - droneGain) * 0.0004f
            penGain += (pTarget - penGain) * 0.002f
            if (dr != null && droneGain > 0.0005f) {
                out[i] += dr[dronePos] * droneGain
            }
            dronePos = if (dr != null) (dronePos + 1) % dr.size else 0
            if (pn != null && penGain > 0.0005f) {
                out[i] += pn[penPos] * penGain
            }
            penPos = if (pn != null) (penPos + 1) % pn.size else 0
            // Soft clip.
            out[i] = tanh(out[i] * 0.9f)
        }
    }

    // ------------------------------------------------------------------
    // Synthesis
    // ------------------------------------------------------------------

    private fun synthesizeAll() {
        buffers[Sfx.WHOOSH] = whoosh(0.45f, 400f, 2600f)
        buffers[Sfx.FIRE_CAST] = mixOf(whoosh(0.6f, 250f, 1800f), crackle(0.6f, 40f, 0.5f), 1f, 0.6f)
        buffers[Sfx.LIGHTNING] = lightning()
        buffers[Sfx.BOOM] = boom(1.2f, 90f, 0.8f)
        buffers[Sfx.BIG_BOOM] = reverb(boom(2.4f, 70f, 1f), 0.4f)
        buffers[Sfx.SHIELD_HUM] = shieldHum()
        buffers[Sfx.BLOCK] = clang()
        buffers[Sfx.ICE] = ice()
        buffers[Sfx.HEAL] = reverb(chimes(floatArrayOf(523f, 659f, 784f, 1046f), 0.09f, 1.3f), 0.35f)
        buffers[Sfx.VORTEX] = vortex()
        buffers[Sfx.HIT] = hit()
        buffers[Sfx.FIZZLE] = fizzle()
        buffers[Sfx.COMBO] = reverb(chimes(floatArrayOf(880f, 1318f, 1760f, 2637f), 0.05f, 0.9f), 0.3f)
        buffers[Sfx.TICK] = chimes(floatArrayOf(660f), 0f, 0.25f)
        buffers[Sfx.GONG] = reverb(gong(), 0.4f)
        buffers[Sfx.VICTORY] = reverb(chimes(floatArrayOf(523f, 659f, 784f, 1046f, 1318f, 1568f), 0.12f, 2.2f), 0.45f)
        buffers[Sfx.DEFEAT] = reverb(chimes(floatArrayOf(392f, 370f, 311f, 262f, 196f), 0.22f, 2.2f, soft = true), 0.45f)
        buffers[Sfx.CLICK] = chimes(floatArrayOf(1200f), 0f, 0.08f)
        buffers[Sfx.LEVEL_UP] = reverb(chimes(floatArrayOf(784f, 988f, 1175f, 1568f, 1976f, 2349f), 0.07f, 1.6f), 0.4f)
        buffers[Sfx.REFLECT] = mixOf(vortex(), clang(), 0.7f, 0.8f)
        buffers[Sfx.COMBO_STEAM] = steamHiss()
        buffers[Sfx.COMBO_SHATTER] = glassShatter()
        buffers[Sfx.COMBO_FIRESTORM] = firestormRoar()
        buffers[Sfx.COMBO_MIRROR] = mirrorShimmer()
        buffers[Sfx.COMBO_SANCTUARY] = sanctuaryChoir()
        buffers[Sfx.DUAL_CAST] = dualCast()
        drone = ambientDrone()
        pen = penLoop()
    }

    private fun n(sec: Float) = (sec * RATE).toInt()
    private fun noise() = Random.nextFloat() * 2f - 1f

    private fun env(i: Int, total: Int, attack: Float, curve: Float = 3f): Float {
        val t = i.toFloat() / total
        val a = if (t < attack) t / attack else 1f
        val r = (1f - t).coerceAtLeast(0f).pow(curve)
        return a * r
    }

    /** Band-passed noise with a frequency sweep up then down. */
    private fun whoosh(sec: Float, f0: Float, f1: Float): FloatArray {
        val len = n(sec)
        val out = FloatArray(len)
        var low = 0f; var band = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val f = f0 + (f1 - f0) * sin(PI * t).toFloat()
            val fc = 2f * sin(PI * f / RATE).toFloat()
            val high = noise() - low - 0.6f * band
            band += fc * high
            low += fc * band
            out[i] = band * env(i, len, 0.25f, 1.6f) * 0.9f
        }
        return out
    }

    private fun crackle(sec: Float, density: Float, amp: Float): FloatArray {
        val len = n(sec)
        val out = FloatArray(len)
        var i = 0
        while (i < len) {
            i += (RATE / density * Random.nextFloat()).toInt() + 1
            val pop = n(0.002f + Random.nextFloat() * 0.006f)
            val a = amp * (0.3f + Random.nextFloat())
            for (k in 0 until pop) if (i + k < len) out[i + k] += noise() * a * (1f - k.toFloat() / pop)
        }
        for (k in 0 until len) out[k] *= env(k, len, 0.05f, 1.2f)
        return out
    }

    private fun lightning(): FloatArray {
        val len = n(0.9f)
        val out = crackle(0.9f, 220f, 0.9f)
        var ph = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val f = 1800.0 * exp(-t * 4.0) + 90.0
            ph += 2 * PI * f / RATE
            val zap = (if (sin(ph) > 0) 1f else -1f) * 0.25f * (1f - t).pow(2)
            out[i] = out[i] + zap + noise() * 0.15f * (1f - t).pow(4)
        }
        return reverb(out, 0.25f)
    }

    private fun boom(sec: Float, f0: Float, noiseAmt: Float): FloatArray {
        val len = n(sec)
        val out = FloatArray(len)
        var ph = 0.0
        var low = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val f = f0 * exp(-t * 3.0).toFloat() + 28f
            ph += 2 * PI * f / RATE
            low += (noise() - low) * 0.04f
            val body = sin(ph).toFloat() * (1f - t).pow(2.2f)
            val rumble = low * noiseAmt * 3f * (1f - t).pow(1.5f)
            val crack = if (t < 0.03f) noise() * (1f - t / 0.03f) else 0f
            out[i] = tanh((body * 1.3f + rumble + crack * 0.7f) * 1.6f)
        }
        return out
    }

    private fun shieldHum(): FloatArray {
        val len = n(1.3f)
        val out = FloatArray(len)
        val freqs = floatArrayOf(220f, 330f, 441f, 662f)
        for (i in 0 until len) {
            val t = i.toFloat() / RATE
            var s = 0f
            for ((k, f) in freqs.withIndex()) s += sin(2 * PI * f * t).toFloat() / (k + 1.5f)
            val trem = 0.75f + 0.25f * sin(2 * PI * 9 * t).toFloat()
            out[i] = s * trem * env(i, len, 0.08f, 1.3f) * 0.55f
        }
        return out
    }

    private fun clang(): FloatArray {
        val len = n(0.9f)
        val out = FloatArray(len)
        val partials = floatArrayOf(523f, 1307f, 2011f, 3120f, 4410f)
        for (i in 0 until len) {
            val t = i.toFloat() / RATE
            var s = 0f
            for ((k, f) in partials.withIndex()) s += sin(2 * PI * f * t).toFloat() * exp(-t * (4f + k * 3f)) / (k + 1)
            out[i] = s * 0.8f + if (i < n(0.01f)) noise() * 0.4f else 0f
        }
        return reverb(out, 0.25f)
    }

    private fun ice(): FloatArray {
        val len = n(0.8f)
        val out = FloatArray(len)
        repeat(14) {
            val start = n(Random.nextFloat() * 0.45f)
            val f = 1800f + Random.nextFloat() * 2600f
            val dur = n(0.18f)
            for (k in 0 until dur) {
                if (start + k >= len) break
                val t = k.toFloat() / RATE
                out[start + k] += sin(2 * PI * f * t).toFloat() * exp(-t * 22f) * 0.22f
            }
        }
        val hiss = whoosh(0.8f, 3000f, 7000f)
        for (i in 0 until len) out[i] += hiss[i] * 0.35f
        return reverb(out, 0.3f)
    }

    private fun chimes(freqs: FloatArray, spacing: Float, sec: Float, soft: Boolean = false): FloatArray {
        val len = n(sec)
        val out = FloatArray(len)
        for ((idx, f) in freqs.withIndex()) {
            val start = n(idx * spacing)
            for (k in 0 until len - start) {
                val t = k.toFloat() / RATE
                val decay = exp(-t * if (soft) 2.2f else 3.2f)
                val atk = min(1f, t / 0.004f)
                val s = sin(2 * PI * f * t).toFloat() + 0.3f * sin(2 * PI * f * 2.01 * t).toFloat()
                out[start + k] += s * decay * atk * 0.28f
            }
        }
        return out
    }

    private fun vortex(): FloatArray {
        val len = n(1.0f)
        val out = FloatArray(len)
        var low = 0f; var band = 0f
        var ph = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val lfo = 0.5f + 0.5f * sin(2 * PI * 7 * t * (1 + t)).toFloat()
            val f = 300f + 2200f * lfo
            val fc = 2f * sin(PI * f / RATE).toFloat()
            val high = noise() - low - 0.4f * band
            band += fc * high; low += fc * band
            ph += 2 * PI * (600.0 - 450.0 * t) / RATE
            out[i] = (band * 0.7f + sin(ph).toFloat() * 0.25f) * env(i, len, 0.15f, 1.5f)
        }
        return out
    }

    private fun hit(): FloatArray {
        val len = n(0.5f)
        val out = FloatArray(len)
        var ph = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / len
            ph += 2 * PI * (130.0 * exp(-t * 4.0) + 45.0) / RATE
            out[i] = tanh((sin(ph).toFloat() * (1f - t).pow(3) + noise() * (1f - t).pow(10) * 0.8f) * 2f)
        }
        return out
    }

    private fun fizzle(): FloatArray {
        val len = n(0.45f)
        val out = FloatArray(len)
        var low = 0f
        for (i in 0 until len) {
            low += (noise() - low) * 0.15f
            out[i] = low * env(i, len, 0.05f, 2.5f) * 1.6f
        }
        return out
    }

    private fun gong(): FloatArray {
        val len = n(1.8f)
        val out = FloatArray(len)
        val partials = floatArrayOf(110f, 220.7f, 331f, 512f, 697f)
        for (i in 0 until len) {
            val t = i.toFloat() / RATE
            var s = 0f
            for ((k, f) in partials.withIndex()) s += sin(2 * PI * f * t).toFloat() * exp(-t * (1.2f + k)) / (k + 1)
            out[i] = s * min(1f, t / 0.01f) * 0.7f
        }
        return out
    }

    /** 8 second seamless loop: every frequency completes a whole number of cycles. */
    private fun ambientDrone(): FloatArray {
        val sec = 8
        val len = RATE * sec
        val out = FloatArray(len)
        val freqs = floatArrayOf(55f, 82.5f, 110f, 165f, 220.125f)
        val amps = floatArrayOf(0.35f, 0.22f, 0.18f, 0.08f, 0.05f)
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            var s = 0.0
            for (k in freqs.indices) {
                val lfo = 0.6 + 0.4 * sin(2 * PI * (k + 1) * t / sec + k)
                s += sin(2 * PI * freqs[k] * t) * amps[k] * lfo
            }
            out[i] = s.toFloat() * 0.6f
        }
        return out
    }

    /** A shimmering loop played while the player is drawing. */
    private fun penLoop(): FloatArray {
        val len = RATE * 2
        val out = FloatArray(len)
        var low = 0f; var band = 0f
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            val fc = 2f * sin(PI * 5000.0 / RATE).toFloat()
            val high = noise() - low - 0.3f * band
            band += fc * high; low += fc * band
            val shimmer = sin(2 * PI * 1760 * t) * 0.15 * (0.5 + 0.5 * sin(2 * PI * 3 * t))
            out[i] = band * 0.18f + shimmer.toFloat()
        }
        // Crossfade the ends to hide the seam of the noise.
        val fade = n(0.05f)
        for (i in 0 until fade) {
            val a = i.toFloat() / fade
            out[i] = out[i] * a + out[len - fade + i] * (1f - a)
        }
        return out
    }

    // ------------------------------------------------------------------
    // Named combo sounds
    // ------------------------------------------------------------------

    /** A pressure-release hiss over a soft low rumble, swelling then fading. */
    private fun steamHiss(): FloatArray {
        val len = n(1.6f)
        val out = FloatArray(len)
        var prev = 0f
        var low = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val nz = noise()
            val high = nz - prev // crude high-pass: bright hiss
            prev = nz
            low += (noise() - low) * 0.02f
            val swell = if (t < 0.12f) t / 0.12f else (1f - t).pow(1.4f)
            out[i] = (high * 0.35f * (0.6f + 0.4f * sin(2 * PI * 13 * t).toFloat()) + low * 2.2f) * swell
        }
        return reverb(out, 0.35f)
    }

    /** Breaking glass: a sharp crack and a shower of bright detuned pings. */
    private fun glassShatter(): FloatArray {
        val len = n(1.3f)
        val out = FloatArray(len)
        for (i in 0 until n(0.04f)) out[i] += noise() * (1f - i.toFloat() / n(0.04f))
        repeat(40) {
            val start = n(Random.nextFloat().pow(2) * 0.7f)
            val f = 2500f + Random.nextFloat() * 6000f
            val dur = n(0.08f + Random.nextFloat() * 0.25f)
            val a = 0.08f + Random.nextFloat() * 0.12f
            for (k in 0 until dur) {
                if (start + k >= len) break
                val t = k.toFloat() / RATE
                out[start + k] += (sin(2 * PI * f * t).toFloat() + 0.4f * sin(2 * PI * f * 2.76 * t).toFloat()) * exp(-t * 30f) * a
            }
        }
        val zap = lightning()
        for (i in 0 until min(len, zap.size)) out[i] += zap[i] * 0.35f
        return reverb(out, 0.3f)
    }

    /** A roaring wall of fire: low band noise, dense crackle and a falling whoosh. */
    private fun firestormRoar(): FloatArray {
        val len = n(1.9f)
        val out = FloatArray(len)
        var low = 0f; var band = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / len
            val fc = 2f * sin(PI * (180f + 220f * sin(PI * t).toFloat()) / RATE).toFloat()
            val high = noise() - low - 0.5f * band
            band += fc * high; low += fc * band
            out[i] = band * 1.4f * env(i, len, 0.1f, 1.2f)
        }
        val cr = crackle(1.9f, 90f, 0.55f)
        val wh = whoosh(1.2f, 900f, 200f)
        for (i in 0 until len) out[i] += cr[i] + (if (i < wh.size) wh[i] * 0.6f else 0f)
        return reverb(boomTail(out), 0.3f)
    }

    private fun boomTail(x: FloatArray): FloatArray {
        val b = boom(0.9f, 70f, 0.6f)
        for (i in b.indices) if (i < x.size) x[i] += b[i] * 0.5f
        return x
    }

    /** Shimmering bells with a slow chorus, like light bouncing between mirrors. */
    private fun mirrorShimmer(): FloatArray {
        val len = n(1.7f)
        val out = FloatArray(len)
        val freqs = floatArrayOf(1046f, 1318f, 1568f, 2093f)
        for ((idx, f) in freqs.withIndex()) {
            val start = n(idx * 0.06f)
            for (k in 0 until len - start) {
                val t = k.toFloat() / RATE
                val decay = exp(-t * 2.4f)
                val s = sin(2 * PI * f * t).toFloat() + sin(2 * PI * f * 1.007 * t).toFloat() + 0.5f * sin(2 * PI * f * 0.5 * t).toFloat()
                out[start + k] += s * decay * min(1f, t / 0.01f) * 0.12f
            }
        }
        val sw = vortex()
        for (i in 0 until min(len, sw.size)) out[i] += sw[i] * 0.3f
        return reverb(out, 0.5f)
    }

    /** Two rising sweeps that meet in a bright chord and a deep impact. */
    private fun dualCast(): FloatArray {
        val len = n(1.6f)
        val out = FloatArray(len)
        var p1 = 0.0; var p2 = 0.0
        val rise = n(0.45f)
        for (i in 0 until rise) {
            val t = i.toFloat() / rise
            p1 += 2 * PI * (220.0 + 660.0 * t * t) / RATE
            p2 += 2 * PI * (330.0 + 990.0 * t * t) / RATE
            out[i] += (sin(p1).toFloat() + sin(p2).toFloat()) * 0.18f * t
        }
        val chord = chimes(floatArrayOf(523f, 784f, 1046f, 1568f), 0.0f, 1.1f)
        val b = boom(1.0f, 80f, 0.7f)
        for (i in chord.indices) if (rise + i < len) out[rise + i] += chord[i] * 0.9f
        for (i in b.indices) if (rise + i < len) out[rise + i] += b[i] * 0.6f
        return reverb(out, 0.35f)
    }

    /** A warm choir-like major chord with vibrato and soft bells. */
    private fun sanctuaryChoir(): FloatArray {
        val len = n(2.0f)
        val out = FloatArray(len)
        val freqs = floatArrayOf(261.6f, 329.6f, 392f, 523.3f, 659.3f)
        for (i in 0 until len) {
            val t = i.toFloat() / RATE
            val vib = 1f + 0.004f * sin(2 * PI * 5.5 * t).toFloat()
            var s = 0f
            for ((k, f) in freqs.withIndex()) {
                // Each voice: fundamental plus soft "vowel" partials.
                val ph = 2 * PI * f * vib * t
                s += (sin(ph).toFloat() + 0.35f * sin(2 * ph).toFloat() + 0.15f * sin(3 * ph).toFloat()) / (k + 2f)
            }
            out[i] = s * env(i, len, 0.25f, 1.3f) * 0.5f
        }
        val bells = chimes(floatArrayOf(1046f, 1318f, 1568f), 0.12f, 1.2f, soft = true)
        for (i in bells.indices) if (i < len) out[i] += bells[i] * 0.6f
        return reverb(out, 0.5f)
    }

    private fun mixOf(a: FloatArray, b: FloatArray, ga: Float, gb: Float): FloatArray {
        val out = FloatArray(max(a.size, b.size))
        for (i in a.indices) out[i] += a[i] * ga
        for (i in b.indices) out[i] += b[i] * gb
        return out
    }

    /** Small Schroeder reverb: 4 parallel combs + 2 series all-passes. Adds a tail. */
    private fun reverb(input: FloatArray, wet: Float): FloatArray {
        val tail = n(0.8f)
        val len = input.size + tail
        val dry = FloatArray(len)
        System.arraycopy(input, 0, dry, 0, input.size)
        val acc = FloatArray(len)
        val combs = intArrayOf(1557, 1617, 1491, 1422)
        for (d in combs) {
            val buf = FloatArray(d)
            var idx = 0
            for (i in 0 until len) {
                val y = buf[idx]
                buf[idx] = dry[i] + y * 0.78f
                acc[i] += y
                idx = (idx + 1) % d
            }
        }
        for (d in intArrayOf(225, 556)) {
            val buf = FloatArray(d)
            var idx = 0
            for (i in 0 until len) {
                val b = buf[idx]
                val y = -acc[i] + b
                buf[idx] = acc[i] + b * 0.5f
                acc[i] = y
                idx = (idx + 1) % d
            }
        }
        val out = FloatArray(len)
        var peak = 0f
        for (i in 0 until len) {
            out[i] = dry[i] + acc[i] * wet * 0.25f
            peak = max(peak, abs(out[i]))
        }
        if (peak > 1f) for (i in 0 until len) out[i] /= peak
        return out
    }
}
