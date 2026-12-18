package com.spellcast.duel.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin

/** The stereo mixer pans, never clips, and the procedural music loops are real and seamless. */
class MixerTest {
    private fun tone(sec: Float, f: Float) = FloatArray((sec * SoundEngine.RATE).toInt()) { i -> sin(Dsp.TAU * f * i / SoundEngine.RATE) }

    @Test
    fun panningPlacesSoundsLeftAndRight() {
        SoundEngine.clearForTest()
        SoundEngine.setVolumes(0f, 1f, 1f)
        SoundEngine.addForTest(tone(0.5f, 440f), 0.5f, -1f)
        val out = FloatArray(1024)
        var l = 0f; var r = 0f
        repeat(4) {
            SoundEngine.mix(out)
            for (i in 0 until out.size / 2) { l += abs(out[2 * i]); r += abs(out[2 * i + 1]) }
        }
        assertTrue("left $l right $r", l > r * 8f)
        SoundEngine.clearForTest()
    }

    @Test
    fun aPileUpOfBigHitsNeverClips() {
        SoundEngine.clearForTest()
        SoundEngine.setVolumes(0f, 1f, 1f)
        repeat(30) { k -> SoundEngine.addForTest(tone(0.4f, 60f + k * 13f), 1f, (k % 3 - 1).toFloat()) }
        val out = FloatArray(1024)
        var peak = 0f
        repeat(16) {
            SoundEngine.mix(out)
            for (v in out) { assertTrue(v.isFinite()); peak = maxOf(peak, abs(v)) }
        }
        assertTrue("peak $peak", peak <= 1f)
        assertTrue("the limiter worked (${SoundEngine.limiterGain})", SoundEngine.limiterGain < 0.6f || peak > 0.5f)
        SoundEngine.clearForTest()
    }

    @Test
    fun badPitchOrGainNeverBreaksTheMix() {
        // A pitch or gain worked out from the game can be negative, zero or NaN: the mixer
        // thread must keep going (an error there closes the app) and stay audible after.
        SoundEngine.clearForTest()
        SoundEngine.setVolumes(0f, 1f, 1f)
        for (rate in floatArrayOf(-1f, -0.01f, 0f, Float.NaN, Float.POSITIVE_INFINITY, 1000f)) {
            SoundEngine.addForTest(tone(0.3f, 300f), 0.5f, 0f, rate = rate, send = 0.3f)
        }
        SoundEngine.addForTest(tone(0.3f, 300f), Float.NaN, Float.NaN, send = Float.NaN)
        SoundEngine.addForTest(FloatArray(0), 1f, 0f)
        SoundEngine.addForTest(FloatArray(1), 1f, 0f)
        val out = FloatArray(1024)
        repeat(40) { SoundEngine.mix(out); for (v in out) assertTrue(v.isFinite()) }
        SoundEngine.clearForTest()
        SoundEngine.addForTest(tone(0.3f, 440f), 0.5f, 0f)
        var sum = 0f
        repeat(4) { SoundEngine.mix(out); for (v in out) sum += abs(v) }
        assertTrue("still audible: $sum", sum > 1f)
        SoundEngine.clearForTest()
    }

    @Test
    fun limiterHoldsTheCeiling() {
        val lim = Dsp.Limiter(0.9f)
        var peak = 0f
        for (i in 0 until 20000) {
            val x = 3f * sin(i * 0.05f)
            val g = lim.process(x, -x)
            peak = maxOf(peak, abs(lim.clip(x * g)))
        }
        assertTrue("peak $peak", peak <= 0.95f)
    }

    @Test
    fun everyWorldHasItsOwnSeamlessMusic() {
        val t0 = System.nanoTime()
        val ids = listOf(Music.MENU, 0, 4, 9)
        val firsts = HashSet<Int>()
        for (id in ids) {
            val st = Music.build(id)
            val t = Music.theme(id)
            val frames = (60f / t.bpm * 32f * SoundEngine.RATE).toInt()
            assertEquals("theme $id length", frames * 2, st.base.size)
            assertEquals(st.base.size, st.drive.size)
            var diff = 0L
            var energy = 0L
            for (i in 0 until frames) {
                diff += abs(st.base[2 * i] - st.base[2 * i + 1])
                energy += abs(st.base[2 * i].toInt()) + abs(st.drive[2 * i].toInt())
            }
            assertTrue("theme $id is silent", energy / frames > 400)
            assertTrue("theme $id is mono", diff / frames > 50)
            // Seamless: the jump from the last frame to the first is like any other step.
            val jump = abs(st.base[0] - st.base[st.base.size - 2])
            assertTrue("theme $id clicks at the loop ($jump)", jump < 6000)
            firsts.add(st.base.copyOfRange(SoundEngine.RATE * 2, SoundEngine.RATE * 2 + 64).contentHashCode())
        }
        assertEquals("themes differ", ids.size, firsts.size)
        val sec = (System.nanoTime() - t0) / 1e9
        assertTrue("music synthesis took $sec s", sec < 40)
    }
}

/** Every boss has its own voice and the warning horn is real. */
class BossVoiceTest {
    @Test
    fun bossesSoundDifferent() {
        val t0 = System.nanoTime()
        val bosses = listOf(com.spellcast.duel.game.Boss.ICE_WITCH, com.spellcast.duel.game.Boss.NECROMANCER, com.spellcast.duel.game.Boss.megas.first(), com.spellcast.duel.game.Boss.campaign.last())
        val roars = bosses.map { b ->
            val v = BossVoices.build(b)
            for ((k, set) in v) for (x in set) {
                assertTrue("$b $k silent", Dsp.rms(x) > 0.02f)
                for (s in x) assertTrue("$b $k bad sample", s.isFinite() && abs(s) <= 1f)
            }
            v.getValue(Vocal.BOSS_ROAR)[0]
        }
        for (i in roars.indices) for (j in i + 1 until roars.size) {
            assertTrue("${bosses[i]} and ${bosses[j]} sound alike", BossVoices.distance(roars[i], roars[j]) > 0.01f)
        }
        val horn = BossVoices.warningHorn()
        assertTrue(Dsp.rms(horn) > 0.05f)
        val sec = (System.nanoTime() - t0) / 1e9
        assertTrue("boss voices took $sec s", sec < 10)
    }
}
