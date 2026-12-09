package com.spellcast.duel.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.recognition.SpellTemplates
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Runs the real scenes (simulation + drawing into a bitmap) for many frames. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SceneRenderTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val w = 540
    private val h = 1170
    private val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bmp)

    private fun stroke(scene: com.spellcast.duel.fx.Scene, spell: Spell, cx: Float, cy: Float, size: Float) {
        val pts = SpellTemplates.canonical(spell).let { com.spellcast.duel.recognition.DollarRecognizer.resample(it, 40) }
        val t0 = SystemClock.uptimeMillis()
        fun ev(action: Int, i: Int) = MotionEvent.obtain(t0, t0 + i * 16L, action,
            cx + (pts[i].x - 0.5f) * size, cy + (pts[i].y - 0.5f) * size, 0)
        scene.onTouch(ev(MotionEvent.ACTION_DOWN, 0))
        for (i in 1 until pts.size) scene.onTouch(ev(MotionEvent.ACTION_MOVE, i))
        scene.onTouch(ev(MotionEvent.ACTION_UP, pts.size - 1))
    }

    @Test
    fun duelSceneRunsAndRenders() {
        for (d in Difficulty.entries) {
            val engine = DuelEngine(Wizard("אני", 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 30), Wizard(d.wizardName, d.robe, d.glow, d.level))
            val ai = AiWizard(engine, d)
            val casts = ArrayList<Spell?>()
            val scene = DuelScene(context, engine, ai, CastingSetup(null, InputMode.TOUCH), 30, debug = true, onCastAttempt = { casts.add(it) })
            var frame = 0
            val spells = Spell.entries
            while (engine.phase.value != Phase.OVER && frame < 60 * 240) {
                scene.update(1f / 60f, w, h)
                if (frame % 2 == 0) scene.draw(canvas, w, h)
                if (engine.phase.value == Phase.FIGHT && frame % 50 == 0) {
                    engine.me.mana = 100f
                    stroke(scene, spells[(frame / 50) % spells.size], w / 2f, h * 0.6f, 300f)
                }
                frame++
            }
            println("$d: frames=$frame phase=${engine.phase.value} casts=${casts.size} recognized=${casts.count { it != null }} particles=${scene.fx.particles.count}")
            assertTrue("strokes should be recognized: $casts", casts.count { it != null } >= casts.size * 0.8)
        }
    }

    @Test
    fun trainingAndMenuScenesRender() {
        val results = ArrayList<Triple<Spell, Spell?, Int>>()
        val scene = TrainingScene(context, CastingSetup(null, InputMode.TOUCH), 0xFF7FF3FF.toInt()) { t, g, a -> results.add(Triple(t, g, a)) }
        for (s in Spell.entries) {
            scene.target = s
            repeat(30) { scene.update(1f / 60f, w, h); scene.draw(canvas, w, h) }
            stroke(scene, s, w / 2f, h * 0.6f, 300f)
            repeat(60) { scene.update(1f / 60f, w, h); scene.draw(canvas, w, h) }
        }
        println("training results: $results")
        assertTrue(results.all { it.first == it.second })
        val menu = MenuScene(context)
        repeat(300) { menu.update(1f / 60f, w, h); menu.draw(canvas, w, h) }
    }
}
