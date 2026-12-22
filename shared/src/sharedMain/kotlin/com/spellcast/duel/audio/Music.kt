package com.spellcast.duel.audio

import com.spellcast.duel.audio.SoundEngine.RATE
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * The procedural soundtrack. Every world has its own theme: a key, a mode, a chord progression,
 * a tempo and its own instruments. A theme is two looping stereo stems of the same length:
 * the calm "base" (pads, bass, a few bell notes) and the "drive" (drums, arpeggios, a pulsing
 * ostinato) that fades in as the fight gets intense (boss fights, low HP, the last phase).
 */
internal object Music {
    /** The menu's theme id (worlds use their chapter number, 0..). */
    const val MENU = 100

    /** Everything that makes a world's theme its own. */
    class Theme(
        val root: Int,
        val scale: IntArray,
        /** Scale degrees of the four chords. */
        val chords: IntArray,
        val bpm: Float,
        /** 0 warm saw pad, 1 glassy FM pad, 2 airy choir pad, 3 reedy organ. */
        val pad: Int,
        /** 0 deep taiko, 1 clockwork ticks, 2 frame drum and shakers, 3 big orchestral hits. */
        val drums: Int,
        /** 0 harp pluck, 1 music box, 2 FM bell, 3 saw pluck. */
        val lead: Int,
        val brightness: Float,
        val seed: Int,
    )

    private val MINOR = intArrayOf(0, 2, 3, 5, 7, 8, 10)
    private val DORIAN = intArrayOf(0, 2, 3, 5, 7, 9, 10)
    private val PHRYGIAN = intArrayOf(0, 1, 3, 5, 7, 8, 10)
    private val LYDIAN = intArrayOf(0, 2, 4, 6, 7, 9, 11)
    private val MAJOR = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    private val HARMONIC = intArrayOf(0, 2, 3, 5, 7, 8, 11)

    /** The theme of chapter [id] (Chapter.ordinal) or [MENU]. Unknown ids fall back to the menu's. */
    fun theme(id: Int): Theme = when (id) {
        0 -> Theme(45, MINOR, intArrayOf(0, 5, 2, 6), 96f, 0, 0, 0, 0.55f, 11) // Elements: A minor, heroic
        1 -> Theme(43, PHRYGIAN, intArrayOf(0, 1, 0, 6), 84f, 2, 2, 2, 0.35f, 12) // Shadows
        2 -> Theme(50, DORIAN, intArrayOf(0, 3, 4, 3), 80f, 1, 2, 1, 0.8f, 13) // Frozen
        3 -> Theme(47, HARMONIC, intArrayOf(0, 3, 4, 0), 92f, 3, 2, 0, 0.5f, 14) // Desert of time
        4 -> Theme(41, PHRYGIAN, intArrayOf(0, 1, 5, 4), 110f, 0, 3, 3, 0.45f, 15) // Chaos
        5 -> Theme(48, DORIAN, intArrayOf(0, 6, 3, 4), 88f, 2, 2, 0, 0.6f, 16) // Forest
        6 -> Theme(46, MINOR, intArrayOf(0, 5, 3, 4), 76f, 1, 0, 2, 0.4f, 17) // Depths
        7 -> Theme(50, LYDIAN, intArrayOf(0, 1, 4, 0), 100f, 3, 1, 1, 0.75f, 18) // Sky city
        8 -> Theme(44, LYDIAN, intArrayOf(0, 4, 5, 1), 72f, 1, 3, 2, 0.7f, 19) // Stars
        9 -> Theme(45, DORIAN, intArrayOf(0, 3, 6, 4), 104f, 3, 1, 1, 0.55f, 20) // Clockwork
        10 -> Theme(49, LYDIAN, intArrayOf(0, 2, 4, 1), 90f, 1, 2, 1, 0.9f, 21) // Crystal
        11 -> Theme(48, HARMONIC, intArrayOf(0, 4, 5, 4), 116f, 3, 1, 3, 0.65f, 22) // Circus
        12 -> Theme(42, MAJOR, intArrayOf(0, 5, 3, 4), 70f, 2, 2, 1, 0.6f, 23) // Dreams
        13 -> Theme(43, MAJOR, intArrayOf(0, 4, 5, 3), 98f, 2, 3, 2, 0.8f, 24) // Gate
        else -> Theme(45, DORIAN, intArrayOf(0, 3, 5, 4), 78f, 0, 2, 0, 0.5f, 7) // Menu
    }

    /** The two stems of a theme, interleaved stereo 16-bit (half the memory of floats). */
    class Stems(val base: ShortArray, val drive: ShortArray)

    /** Bars per chord and chords per loop: 8 bars of 4 beats. */
    private const val BARS_PER_CHORD = 2

    fun build(id: Int): Stems {
        val t = theme(id)
        val beat = 60f / t.bpm
        val loopSec = beat * 4 * BARS_PER_CHORD * t.chords.size
        val loop = (loopSec * RATE).toInt()
        val tail = (2.5f * RATE).toInt()
        val baseL = FloatArray(loop + tail); val baseR = FloatArray(loop + tail)
        val drvL = FloatArray(loop + tail); val drvR = FloatArray(loop + tail)
        val rnd = Random(t.seed)
        val chordLen = beat * 4 * BARS_PER_CHORD
        for ((ci, deg) in t.chords.withIndex()) {
            val start = ci * chordLen
            val notes = chord(t, deg)
            // Pad: the chord's notes spread across the stereo field, swelling in and out.
            for ((k, note) in notes.withIndex()) {
                val pan = -0.6f + 1.2f * k / (notes.size - 1).coerceAtLeast(1)
                pad(t, baseL, baseR, start, chordLen + 0.6f, Dsp.hz(note.toFloat() + 12f), pan, 0.075f)
            }
            // Bass: the root on beat one of each bar, and a softer fifth on beat three.
            for (bar in 0 until BARS_PER_CHORD) {
                val bt = start + bar * 4 * beat
                bass(baseL, baseR, bt, beat * 2f, Dsp.hz(notes[0].toFloat() - 12f), 0.2f)
                bass(baseL, baseR, bt + 2 * beat, beat * 1.8f, Dsp.hz(notes[0].toFloat() - 12f + 7f), 0.12f)
            }
            // A few slow bell notes of the melody.
            repeat(2) {
                val at = start + (rnd.nextInt(4 * BARS_PER_CHORD)) * beat
                val note = scaleNote(t, deg + 7 + rnd.nextInt(5)) + 12
                lead(t, baseL, baseR, at, beat * 3f, Dsp.hz(note.toFloat()), rnd.nextFloat() * 1.2f - 0.6f, 0.07f)
            }
            // Drive: an arpeggio in eighths through the chord, panned left and right.
            val steps = 8 * BARS_PER_CHORD
            for (st in 0 until steps) {
                val at = start + st * beat / 2f
                val n = notes[ARP[st % ARP.size] % notes.size] + 12
                lead(t, drvL, drvR, at, beat * 0.7f, Dsp.hz(n.toFloat()), if (st % 2 == 0) -0.45f else 0.45f, 0.05f)
            }
            // A low pulsing ostinato in sixteenths.
            for (st in 0 until 16 * BARS_PER_CHORD) {
                val at = start + st * beat / 4f
                val acc = if (st % 4 == 0) 1f else 0.55f
                pluck(drvL, drvR, at, beat * 0.22f, Dsp.hz(notes[0].toFloat()), 0f, 0.07f * acc, 900f)
            }
            drums(t, drvL, drvR, start, beat, rnd)
        }
        // Each stem gets its room, then the tail wraps around so the loop is seamless.
        reverb(baseL, baseR, 0.45f)
        reverb(drvL, drvR, 0.25f)
        return Stems(pack(baseL, baseR, loop), pack(drvL, drvR, loop))
    }

    private val ARP = intArrayOf(0, 1, 2, 3, 2, 1, 2, 3)

    /** Four notes of the chord on scale [degree]: root, third, fifth and an added color tone. */
    private fun chord(t: Theme, degree: Int): IntArray =
        intArrayOf(scaleNote(t, degree), scaleNote(t, degree + 2), scaleNote(t, degree + 4), scaleNote(t, degree + if (t.brightness > 0.6f) 8 else 6))

    private fun scaleNote(t: Theme, degree: Int): Int {
        val oct = Math.floorDiv(degree, t.scale.size)
        return t.root + 12 * oct + t.scale[Math.floorMod(degree, t.scale.size)]
    }

    private fun idx(sec: Float) = (sec * RATE).toInt()

    /** A sustained pad note in the theme's timbre. */
    private fun pad(t: Theme, l: FloatArray, r: FloatArray, at: Float, len: Float, f: Float, pan: Float, amp: Float) {
        val s0 = idx(at)
        val n = idx(len)
        val env = Dsp.Adsr(len * 0.3f, 0.4f, 0.85f, len * 0.35f, 1.5f)
        val o1 = Dsp.Osc(); val o2 = Dsp.Osc(); val fm = Dsp.Fm()
        val filt = Dsp.Svf()
        val pl = Dsp.panL(pan) * amp; val pr = Dsp.panR(pan) * amp
        val noise = Dsp.Pink()
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            val e = env.at(tt, len)
            val lfo = sin(tt * 1.7f + f) * 0.5f + 0.5f
            val x = when (t.pad) {
                0 -> filt.lp(o1.saw(f * 0.997f, 6) + o2.saw(f * 1.004f, 6), 500f + 1400f * t.brightness * (0.6f + 0.4f * lfo), 0.9f)
                1 -> fm.next(f, 2f, 0.9f * e + 0.4f * lfo) * 0.8f + o1.sine(f * 2.001f) * 0.15f
                2 -> filt.bp(noise.next() * 3f + o1.saw(f, 4) * 0.5f, f * (2f + lfo), 7f) * 1.2f + o2.sine(f) * 0.35f
                else -> (o1.square(f, 5) * 0.5f + o2.sine(f * 2f) * 0.4f) * (0.85f + 0.15f * lfo)
            }
            val y = x * e
            l[j] += y * pl; r[j] += y * pr
        }
    }

    /** A round bass note: sine plus a little low-passed saw, with a soft attack. */
    private fun bass(l: FloatArray, r: FloatArray, at: Float, len: Float, f: Float, amp: Float) {
        val s0 = idx(at)
        val n = idx(len)
        val o = Dsp.Osc(); val o2 = Dsp.Osc(); val filt = Dsp.Svf()
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            val e = min(1f, tt / 0.015f) * exp(-tt * 1.6f) * (1f - (tt / len).pow(6))
            val y = (o.sine(f) + filt.lp(o2.saw(f, 6), 300f, 1f) * 0.5f) * e * amp
            l[j] += y; r[j] += y
        }
    }

    /** A melodic note in the theme's lead voice. */
    private fun lead(t: Theme, l: FloatArray, r: FloatArray, at: Float, len: Float, f: Float, pan: Float, amp: Float) {
        when (t.lead) {
            3 -> pluck(l, r, at, len, f, pan, amp * 1.2f, 2400f * t.brightness + 800f)
            else -> {
                val s0 = idx(at)
                val n = idx(len + 0.8f)
                val fm = Dsp.Fm()
                val pl = Dsp.panL(pan) * amp; val pr = Dsp.panR(pan) * amp
                for (i in 0 until n) {
                    val j = s0 + i
                    if (j >= l.size) break
                    val tt = i.toFloat() / RATE
                    val atk = min(1f, tt / 0.004f)
                    val y = when (t.lead) {
                        0 -> fm.next(f, 1f, 1.2f * exp(-tt * 6f)) * exp(-tt * 3.2f) // harp
                        1 -> fm.next(f, 3.5f, 0.9f * exp(-tt * 9f)) * exp(-tt * 4.5f) // music box
                        else -> fm.next(f, 1.4f, 2f * exp(-tt * 3f)) * exp(-tt * 1.8f) // bell
                    } * atk
                    l[j] += y * pl; r[j] += y * pr
                }
            }
        }
    }

    /** A plucked note: a saw through a closing low-pass. */
    private fun pluck(l: FloatArray, r: FloatArray, at: Float, len: Float, f: Float, pan: Float, amp: Float, cutoff: Float) {
        val s0 = idx(at)
        val n = idx(len)
        val o = Dsp.Osc(); val filt = Dsp.Svf()
        val pl = Dsp.panL(pan) * amp; val pr = Dsp.panR(pan) * amp
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            val e = min(1f, tt / 0.003f) * exp(-tt * 9f) * (1f - (i.toFloat() / n).pow(4))
            val y = filt.lp(o.saw(f, 10), 200f + cutoff * exp(-tt * 14f), 1.6f) * e
            l[j] += y * pl; r[j] += y * pr
        }
    }

    /** Two bars of drums per call, in the theme's style. */
    private fun drums(t: Theme, l: FloatArray, r: FloatArray, start: Float, beat: Float, rnd: Random) {
        for (bar in 0 until BARS_PER_CHORD) {
            val b0 = start + bar * 4 * beat
            when (t.drums) {
                0 -> { // taiko: big hits on 1 and 3, a roll at the end of the bar
                    kick(l, r, b0, 0.5f, 55f); kick(l, r, b0 + 2 * beat, 0.4f, 60f)
                    tom(l, r, b0 + 3 * beat, 0.25f, 110f, -0.3f); tom(l, r, b0 + 3.5f * beat, 0.25f, 95f, 0.3f)
                    for (k in 0 until 8) hat(l, r, b0 + k * beat / 2f, 0.03f + if (k % 2 == 1) 0.02f else 0f, if (k % 2 == 0) 0.35f else -0.35f)
                }
                1 -> { // clockwork: ticks and tocks, a light kick
                    kick(l, r, b0, 0.32f, 70f); kick(l, r, b0 + 2.5f * beat, 0.22f, 70f)
                    for (k in 0 until 16) tick(l, r, b0 + k * beat / 4f, if (k % 4 == 0) 0.09f else 0.04f, if (k % 2 == 0) 2600f else 1900f, if (k % 2 == 0) -0.5f else 0.5f)
                }
                2 -> { // frame drum and shakers
                    tom(l, r, b0, 0.35f, 85f, 0f); tom(l, r, b0 + 1.5f * beat, 0.2f, 120f, -0.2f); tom(l, r, b0 + 2.5f * beat, 0.25f, 100f, 0.2f)
                    for (k in 0 until 16) hat(l, r, b0 + k * beat / 4f, 0.015f + rnd.nextFloat() * 0.02f, sin(k * 0.8f) * 0.6f)
                }
                else -> { // orchestral: kick, snare-like hits, cymbal swell at the end of the loop half
                    kick(l, r, b0, 0.5f, 50f); kick(l, r, b0 + 1.5f * beat, 0.3f, 55f); kick(l, r, b0 + 2 * beat, 0.45f, 50f)
                    snare(l, r, b0 + beat, 0.18f); snare(l, r, b0 + 3 * beat, 0.2f)
                    for (k in 0 until 8) hat(l, r, b0 + k * beat / 2f, 0.025f, if (k % 2 == 0) 0.4f else -0.4f)
                }
            }
        }
    }

    private fun kick(l: FloatArray, r: FloatArray, at: Float, amp: Float, f0: Float) {
        val s0 = idx(at); val n = idx(0.5f)
        var ph = 0f
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            ph += Dsp.TAU * (f0 + 90f * exp(-tt * 30f)) / RATE
            val y = Dsp.drive(sin(ph) * exp(-tt * 7f), 1.6f) * amp
            l[j] += y; r[j] += y
        }
    }

    private fun tom(l: FloatArray, r: FloatArray, at: Float, amp: Float, f0: Float, pan: Float) {
        val s0 = idx(at); val n = idx(0.45f)
        var ph = 0f
        val pl = Dsp.panL(pan) * amp; val pr = Dsp.panR(pan) * amp
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            ph += Dsp.TAU * (f0 * (1f + 0.4f * exp(-tt * 20f))) / RATE
            val y = (sin(ph) + Dsp.white() * 0.15f * exp(-tt * 40f)) * exp(-tt * 8f)
            l[j] += y * pl; r[j] += y * pr
        }
    }

    private fun snare(l: FloatArray, r: FloatArray, at: Float, amp: Float) {
        val s0 = idx(at); val n = idx(0.3f)
        val f = Dsp.Svf()
        var ph = 0f
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            ph += Dsp.TAU * 190f / RATE
            val y = (f.bp(Dsp.white(), 2500f, 0.8f) * exp(-tt * 14f) + sin(ph) * 0.5f * exp(-tt * 25f)) * amp
            l[j] += y; r[j] += y
        }
    }

    private fun hat(l: FloatArray, r: FloatArray, at: Float, amp: Float, pan: Float) {
        val s0 = idx(at); val n = idx(0.07f)
        val f = Dsp.Svf()
        val pl = Dsp.panL(pan) * amp; val pr = Dsp.panR(pan) * amp
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            val y = f.hp(Dsp.white(), 7000f, 0.9f) * exp(-tt * 60f)
            l[j] += y * pl; r[j] += y * pr
        }
    }

    private fun tick(l: FloatArray, r: FloatArray, at: Float, amp: Float, f: Float, pan: Float) {
        val s0 = idx(at); val n = idx(0.04f)
        val pl = Dsp.panL(pan) * amp; val pr = Dsp.panR(pan) * amp
        for (i in 0 until n) {
            val j = s0 + i
            if (j >= l.size) break
            val tt = i.toFloat() / RATE
            val y = sin(Dsp.TAU * f * tt) * exp(-tt * 120f)
            l[j] += y * pl; r[j] += y * pr
        }
    }

    private fun reverb(l: FloatArray, r: FloatArray, wet: Float) {
        val rv = Dsp.Reverb(1.2f, 0.4f).apply { feedback = 0.84f }
        for (i in l.indices) {
            rv.process(l[i], r[i])
            l[i] += rv.outL * wet * 2f
            r[i] += rv.outR * wet * 2f
        }
    }

    /** Folds the tail into the start (a seamless loop), normalizes and packs to 16-bit stereo. */
    private fun pack(l: FloatArray, r: FloatArray, loop: Int): ShortArray {
        for (i in loop until l.size) {
            l[i - loop] += l[i]; r[i - loop] += r[i]
        }
        var peak = 0.0001f
        for (i in 0 until loop) peak = max(peak, max(abs(l[i]), abs(r[i])))
        val k = 0.7f / peak * 32767f
        val out = ShortArray(loop * 2)
        for (i in 0 until loop) {
            out[2 * i] = (l[i] * k).toInt().coerceIn(-32767, 32767).toShort()
            out[2 * i + 1] = (r[i] * k).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Plays the stems live: the wanted theme is built in the background, then cross-faded in
     * over a few seconds; [intensity] fades the drive stem in and out.
     */
    class Player {
        @Volatile private var wanted = -1
        private var cur: Stems? = null
        private var curId = -1
        private var curPos = 0
        private var curGain = 0f
        private var old: Stems? = null
        private var oldPos = 0
        private var oldGain = 0f
        private var driveGain = 0f
        @Volatile var intensity = 0f
        @Volatile var level = 0f
        private val cache = java.util.concurrent.ConcurrentHashMap<Int, Stems>()
        private val building = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
        private var outL = FloatArray(0)
        private var outR = FloatArray(0)

        /** Plays theme [id] (or nothing for -1). Safe from any thread. */
        fun play(id: Int) {
            wanted = id
            if (id < 0 || cache.containsKey(id) || !building.add(id)) return
            if (AudioOut.build(SoundEngine.Job.MUSIC, id)) return
            Thread({
                try {
                    keep(id, build(id))
                } catch (_: Throwable) {
                }
                building.remove(id)
            }, "spellcast-music-synth").apply { priority = Thread.NORM_PRIORITY - 1; start() }
        }

        private fun keep(id: Int, st: Stems) {
            // Keep at most the menu theme and two others in memory.
            if (cache.size >= 3) cache.keys.filter { it != MENU && it != wanted }.take(cache.size - 2).forEach { cache.remove(it) }
            cache[id] = st
        }

        /** A theme made elsewhere (the browser's synthesis worker). */
        fun accept(id: Int, st: Stems) { keep(id, st); building.remove(id) }

        /** Renders [frames] of music at volume [vol] (read with [left] and [right]). */
        fun render(frames: Int, vol: Float) {
            if (outL.size < frames) { outL = FloatArray(frames); outR = FloatArray(frames) }
            java.util.Arrays.fill(outL, 0, frames, 0f)
            java.util.Arrays.fill(outR, 0, frames, 0f)
            val w = wanted
            if (w != curId) {
                val st = if (w < 0) null else cache[w]
                if (w < 0 || st != null) {
                    old = cur; oldPos = curPos; oldGain = curGain
                    cur = st; curId = w; curGain = 0f
                    // Start the new theme in step with the old one's beat when lengths allow.
                    curPos = 0
                }
            }
            val target = level * vol
            val dTarget = intensity.coerceIn(0f, 1f)
            val c = cur
            val o = old
            for (i in 0 until frames) {
                curGain += (target - curGain) * 0.00003f
                driveGain += (dTarget - driveGain) * 0.00002f
                if (c != null) {
                    val p = curPos * 2
                    val b = 1f / 32767f
                    outL[i] += (c.base[p] + c.drive[p] * driveGain) * b * curGain
                    outR[i] += (c.base[p + 1] + c.drive[p + 1] * driveGain) * b * curGain
                    curPos++
                    if (curPos * 2 >= c.base.size) curPos = 0
                }
                if (o != null) {
                    oldGain -= oldGain * 0.00003f
                    val p = oldPos * 2
                    val b = 1f / 32767f
                    outL[i] += (o.base[p] + o.drive[p] * driveGain) * b * oldGain
                    outR[i] += (o.base[p + 1] + o.drive[p + 1] * driveGain) * b * oldGain
                    oldPos++
                    if (oldPos * 2 >= o.base.size) oldPos = 0
                }
            }
            if (o != null && oldGain < 0.0005f) old = null
        }

        fun left(i: Int) = outL[i]
        fun right(i: Int) = outR[i]
    }
}
