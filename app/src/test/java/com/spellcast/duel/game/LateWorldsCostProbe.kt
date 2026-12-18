package com.spellcast.duel.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.data.InputMode
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** Measures draw time and memory allocated per frame for one boss of every world (`-Dcost.probe=1`). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-mdpi")
class LateWorldsCostProbe {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun costPerWorld() {
        assumeTrue(System.getProperty("cost.probe") != null)
        // java.lang.management isn't on the Android compile classpath: reached by reflection.
        val mx = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
        val allocated = Class.forName("com.sun.management.ThreadMXBean").getMethod("getThreadAllocatedBytes", java.lang.Long.TYPE)
        val tid = Thread.currentThread().id
        fun allocatedBytes() = allocated.invoke(mx, tid) as Long
        val bmp = Bitmap.createBitmap(411, 891, Bitmap.Config.ARGB_8888)
        val out = StringBuilder()
        for (c in Chapter.entries) for (b in listOf(c.bosses.last(), c.mega)) {
            GameRandom.source = Random(1)
            val engine = DuelEngine(Wizard("A", 3, 2, 60), Wizard(b.hebrewName, b.robe, b.glow, 10))
            engine.playerSpells = Spell.entries.toList()
            val brain = BossBrain(engine, b, BossDifficulty.NORMAL)
            val scene = DuelScene(context, engine, brain, CastingSetup(null, InputMode.TOUCH), 60, false, {}).apply {
                arena = Arena.forBoss(b); graphics = GraphicsQuality.HIGH
            }
            val canvas = Canvas(bmp)
            // Warm up past the countdown, into the fight.
            repeat(200) { engine.me.hp = engine.me.maxHp; scene.update(1f / 30f, 411, 891); scene.draw(canvas, 411, 891) }
            var drawNs = 0L; var updNs = 0L
            val a0 = allocatedBytes()
            val frames = 150
            repeat(frames) {
                engine.me.hp = engine.me.maxHp
                val t0 = System.nanoTime(); scene.update(1f / 30f, 411, 891)
                val t1 = System.nanoTime(); scene.draw(canvas, 411, 891)
                updNs += t1 - t0; drawNs += System.nanoTime() - t1
            }
            val alloc = (allocatedBytes() - a0) / frames
            out.append("COST ${c.name} ${b.name}: update ${updNs / frames / 1000} us, draw ${drawNs / frames / 1000} us, alloc ${alloc / 1024} KB/frame, particles ${scene.fx.particles.count}\n")
        }
        java.io.File("build/late-cost.txt").writeText(out.toString())
    }
}
