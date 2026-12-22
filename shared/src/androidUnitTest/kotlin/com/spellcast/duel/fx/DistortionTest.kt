package com.spellcast.duel.fx

import android.graphics.Bitmap
import android.graphics.Canvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Ultra distortion: its shader compiles, it keeps its limits, and it stays out of the way where it can't run. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DistortionTest {
    @Test
    fun shaderCompiles() {
        // Throws on a syntax error in the AGSL source.
        var sh = runCatching { android.graphics.RuntimeShader(Distortion.SHADER) }
        // The test runtime's shader compiler is older than Android 13's and only knows sample(shader, p)
        // for what phones write as shader.eval(p): check everything else with the old spelling.
        if (sh.exceptionOrNull()?.message?.contains("cannot swizzle value of type 'shader'") == true) {
            sh = runCatching { android.graphics.RuntimeShader(Distortion.SHADER.replace("content.eval(p + off)", "sample(content, p + off)")) }
        }
        val e = sh.exceptionOrNull()
        if (e is UnsupportedOperationException || e is UnsatisfiedLinkError || e is NoClassDefFoundError) return // not in this test runtime
        assertTrue("shader failed: ${e?.message}\n${Distortion.SHADER}", sh.isSuccess)
        sh.getOrThrow().setFloatUniform("s0", floatArrayOf(1f, 2f, 3f, 4f))
        sh.getOrThrow().setFloatUniform("w2", floatArrayOf(1f, 2f, 3f, 4f))
        sh.getOrThrow().setFloatUniform("time", 1f)
    }

    @Test
    fun limitsAndSoftwareCanvas() {
        val d = Distortion()
        repeat(20) { d.spot(1f, 1f, 10f, 2f); d.wave(1f, 1f, 10f, 2f) }
        assertEquals(Distortion.MAX_SPOTS + Distortion.MAX_WAVES, d.pending)
        d.spot(1f, 1f, 10f, 0f)
        val c = Canvas(Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888))
        // A bitmap canvas is not hardware: nothing is recorded, the frame is drawn straight.
        assertFalse(d.available(c))
        assertNull(d.begin(c, 10, 10))
        d.reset()
        assertEquals(0, d.pending)
    }

    @Test
    fun cinematicRunsAndEnds() {
        val c = Cinematic(3f)
        c.start(Cinematic.Style.LEGENDARY, intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt()), short = false)
        assertTrue(c.active)
        val canvas = Canvas(Bitmap.createBitmap(300, 600, Bitmap.Config.ARGB_8888))
        repeat(200) { c.update(1f / 60f); c.draw(canvas, 300, 600) }
        assertFalse(c.active)
        c.start(Cinematic.Style.NOVA, intArrayOf(0xFFFFFFFF.toInt()), short = true)
        repeat(30) { c.update(1f / 60f) }
        assertTrue(c.active)
    }
}
