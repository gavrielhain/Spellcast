package com.spellcast.duel.fx

import android.graphics.Bitmap
import android.graphics.Canvas
import com.spellcast.duel.fx.scenery.Place
import com.spellcast.duel.fx.scenery.Stage
import com.spellcast.duel.game.Element
import com.spellcast.duel.game.GraphicsQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The scenery engine: every place paints and lives through a fight, within its budget of memory. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SceneryTest {
    private val w = 1080
    private val h = 2340
    private val small: Bitmap = Bitmap.createBitmap(270, 585, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(small).apply { scale(0.25f, 0.25f) }
    private fun stage(p: Place) = Stage().also { it.place = p }
    private fun Stage.frame(dt: Float = 1f / 30f) { update(dt); draw(canvas, w, h); drawFront(canvas) }
    private fun picture() = IntArray(270 * 585).also { small.getPixels(it, 0, 270, 0, 0, 270, 585) }

    @Test
    fun everyPlaceLivesThroughAFightWithinItsMemory() {
        val out = StringBuilder()
        for (p in Place.entries) {
            val s = stage(p)
            s.frame()
            assertTrue("$p painted", s.ready)
            assertTrue("$p takes ${s.bytes / 1_000_000} MB", s.bytes < 24_000_000)
            s.frame()
            val t0 = System.nanoTime()
            repeat(12) { s.frame() }
            out.append("$p ${s.bytes / 1_000_000} MB, ${(System.nanoTime() - t0) / 12_000_000.0} ms\n")
            for (e in Element.entries) s.onImpact(500f, 1500f, 0xFFFF8030.toInt(), 1.6f, e, 1900f)
            s.phase = 2; repeat(4) { s.frame(0.1f) }; s.phase = 3; repeat(4) { s.frame(0.1f) }
            for (y in listOf(20, 200, 400, 580)) assertEquals("$p covers the screen at $y", 255, small.getPixel(135, y) ushr 24)
            s.release(); Stage.trim()
        }
        java.io.File("build/scenery-cost.txt").writeText(out.toString())
    }

    @Test
    fun screensShareOnePaintedPlaceAndTrimFreesIt() {
        val a = stage(Place.MENU); a.frame()
        val b = stage(Place.MENU); b.frame()
        assertTrue(b.ready)
        a.release()
        Stage.trim()
        b.frame()
        assertTrue("still shown by the other screen", b.ready && b.bytes > 0)
        b.release()
        assertFalse(b.ready)
    }

    @Test
    fun loweringTheQualityInAFightKeepsThePaintedLayers() {
        val s = stage(Place.CAVE); s.frame()
        val before = s.bytes
        s.quality = GraphicsQuality.LOW; repeat(3) { s.frame() }
        assertEquals(before, s.bytes)
        s.release(); Stage.trim()
        // A fight that starts on LOW is painted small from the beginning.
        val low = stage(Place.CAVE); low.quality = GraphicsQuality.LOW; low.frame()
        assertTrue("${low.bytes} < $before / 2", low.bytes < before / 2)
        low.release()
    }

    @Test
    fun tiltingThePhoneMovesTheScenery() {
        val s = stage(Place.SHOP); s.frame()
        s.frame(0f); val still = picture()
        s.tiltX = 1f; s.frame(0f)
        assertFalse(still.contentEquals(picture()))
        s.release()
    }
}
