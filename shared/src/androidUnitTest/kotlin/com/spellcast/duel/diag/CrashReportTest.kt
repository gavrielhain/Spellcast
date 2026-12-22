package com.spellcast.duel.diag

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.viewinterop.AndroidView
import com.spellcast.duel.fx.GameView
import com.spellcast.duel.fx.Scene
import com.spellcast.duel.ui.PendingCrashDialog
import com.spellcast.duel.ui.SpellcastTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.TimeUnit

/** A failing fight stops with a report instead of closing the app; a crash is offered as a report on the next start. */
@RunWith(RobolectricTestRunner::class)
class CrashReportTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Before fun fresh() = ErrorLog.resetForTest(rule.activity)

    private class Failing(val failEvery: Boolean) : Scene {
        var frames = 0
        override fun update(dt: Float, width: Int, height: Int) {
            frames++
            if (failEvery || frames == 5) throw IllegalStateException("broken frame $frames")
        }
        override fun draw(canvas: Canvas, width: Int, height: Int) {}
    }

    private fun run(scene: Scene): GameView {
        var view: GameView? = null
        rule.setContent { AndroidView(factory = { ctx -> GameView(ctx).also { it.scene = scene; view = it } }) }
        repeat(120) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS); rule.mainClock.advanceTimeBy(16) }
        rule.waitForIdle()
        return view!!
    }

    @Test
    fun oneBadFrameIsLoggedOnceAndTheGameGoesOn() {
        val scene = Failing(failEvery = false)
        val view = run(scene)
        assertFalse(view.broken)
        assertTrue("the game kept going (${scene.frames} frames)", scene.frames > 20)
        assertEquals(1, ErrorLog.written)
        assertTrue(ErrorLog.lastEntry!!.contains("broken frame 5"))
    }

    @Test
    fun aSceneThatKeepsFailingStopsAndSaysSo() {
        var entry: String? = null
        val scene = Failing(failEvery = true)
        var view: GameView? = null
        rule.setContent {
            AndroidView(factory = { ctx -> GameView(ctx).also { v -> v.scene = scene; v.onBroken = { entry = it }; view = v } })
        }
        repeat(120) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS); rule.mainClock.advanceTimeBy(16) }
        rule.waitForIdle()
        assertTrue(view!!.broken)
        assertNotNull(entry)
        assertTrue(entry!!.contains("scene stopped") && entry!!.contains("IllegalStateException"))
        val stoppedAt = scene.frames
        repeat(20) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
        assertEquals("a stopped scene isn't run again", stoppedAt, scene.frames)
        assertTrue("written once per kind plus the stop", ErrorLog.written in 2..3)
    }

    @Test
    fun theLastCrashIsOfferedAsAReport() {
        val ctx = rule.activity
        ErrorLog.install(ctx)
        File(ctx.filesDir, "ux_crash.txt").writeText("=== crash in main · v1\nscreen: Fight\njava.lang.IllegalStateException: boom\n")
        rule.setContent { SpellcastTheme { PendingCrashDialog() } }
        rule.onNodeWithTag("pendingCrash").assertExists()
        rule.onNodeWithTag("crashSend").performClick()
        val clip = (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip!!.getItemAt(0).text.toString()
        assertTrue(clip, clip.startsWith("Spellcast ") && "Android" in clip && "boom" in clip)
        rule.onNodeWithTag("crashDone").performClick()
        rule.onAllNodesWithTag("pendingCrash").assertCountEquals(0)
        assertNull(ErrorLog.pendingCrash())
    }
}
