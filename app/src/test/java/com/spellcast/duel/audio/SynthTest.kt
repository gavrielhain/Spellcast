package com.spellcast.duel.audio

import com.spellcast.duel.game.Element
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The layered element sounds and the voices are real, clean and quick to make. */
class SynthTest {
    private fun check(name: String, x: FloatArray, maxSec: Float) {
        assertTrue("$name is empty", x.size > SoundEngine.RATE / 20)
        assertTrue("$name is too long", x.size <= SoundEngine.RATE * maxSec)
        var peak = 0f
        for (v in x) {
            assertTrue("$name has a bad sample", v.isFinite())
            peak = maxOf(peak, abs(v))
        }
        assertTrue("$name is silent ($peak)", peak > 0.05f)
        assertTrue("$name clips ($peak)", peak <= 1.6f)
    }

    @Test
    fun everyElementHasLayeredSounds() {
        val t0 = System.nanoTime()
        for (e in Element.entries) {
            val kit = ElementSounds.kit(e)
            check("$e charge", kit.charge, 2f)
            check("$e travel", kit.travel, 2f)
            kit.impacts.forEachIndexed { i, x -> check("$e impact $i", x, 3f) }
        }
        for (k in 0 until 3) check("boom $k", ElementSounds.subBoom(k), 1f)
        for (v in Vocal.entries) Vocals.build(v).forEachIndexed { i, x -> check("$v $i", x, 3f) }
        val sec = (System.nanoTime() - t0) / 1e9
        assertTrue("synthesis took $sec s", sec < 20)
    }

    /** With -Dsound.dump=1, writes every element sound as a WAV into build/sounds for listening. */
    @Test
    fun dumpForListening() {
        if (System.getProperty("sound.dump") == null) return
        val dir = java.io.File("build/sounds").apply { mkdirs() }
        for (e in Element.entries) {
            val kit = ElementSounds.kit(e)
            wav(java.io.File(dir, "${e.name.lowercase()}_cast.wav"), kit.charge)
            kit.impacts.forEachIndexed { i, x -> wav(java.io.File(dir, "${e.name.lowercase()}_impact$i.wav"), x) }
        }
        val m = Music.build(0)
        val mono = FloatArray(m.base.size / 2) { i -> (m.base[2 * i] + m.drive[2 * i]) / 32767f * 0.6f }
        wav(java.io.File(dir, "music_0.wav"), mono)
    }

    private fun wav(f: java.io.File, x: FloatArray) {
        val bb = java.nio.ByteBuffer.allocate(44 + x.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray()).putInt(36 + x.size * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(SoundEngine.RATE).putInt(SoundEngine.RATE * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(x.size * 2)
        for (v in x) bb.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        f.writeBytes(bb.array())
    }
}
