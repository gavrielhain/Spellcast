package com.spellcast.duel.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.fx.ArenaBackground
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Every place of the game as pictures: the empty scene, the middle of a fight, and the mega boss's
 * version (build/bg/<tag>). `-Dbg.only=TOWER,FROZEN` and `-Dbg.kind=empty,fight,mega` narrow it down;
 * without `-Dbg.tag` only one place is drawn, as a quick check.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-hdpi")
class BackdropSheetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val tag = System.getProperty("bg.tag")
    private val only = System.getProperty("bg.only")?.split(",") ?: if (tag == null) listOf("TOWER") else null
    private val kinds = System.getProperty("bg.kind")?.split(",") ?: listOf("empty", "fight", "mega")
    private val w get() = context.resources.displayMetrics.widthPixels
    private val h get() = context.resources.displayMetrics.heightPixels
    private val bmp by lazy { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
    private val dir = File("build/bg/${tag ?: "now"}").apply { mkdirs() }

    private fun shot(name: String, draw: (Canvas) -> Unit) {
        val c = Canvas(bmp)
        c.drawColor(0xFF07040F.toInt())
        draw(c)
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun scene(arena: Arena, boss: Boss?): Pair<DuelEngine, DuelScene> {
        GameRandom.source = kotlin.random.Random(5)
        val foe = if (boss == null) Wizard("B", 0xFF9E1F3A.toInt(), 0xFFFF5C8A.toInt(), 40) else Wizard(boss.hebrewName, boss.robe, boss.glow, 40)
        val engine = DuelEngine(Wizard("A", 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 60), foe)
        val s = DuelScene(context, engine, boss?.let { BossBrain(engine, it) }, CastingSetup(null, InputMode.TOUCH), 60, false, {})
        s.graphics = GraphicsQuality.HIGH
        s.arena = arena
        return engine to s
    }

    private fun fight(name: String, arena: Arena, boss: Boss?) {
        val (engine, s) = scene(arena, boss)
        fun run(n: Int) = repeat(n) { engine.me.hp = engine.me.maxHp; engine.me.mana = 100f; engine.foe.mana = 100f; engine.me.cooldowns.fill(0f); s.update(1f / 60f, w, h) }
        run(280)
        engine.castLocal(Spell.FIREBALL, true); run(50)
        engine.castLocal(Spell.FIREBALL, true)
        if (boss == null) engine.castFoe(Spell.LIGHTNING)
        run(24)
        shot(name) { s.draw(it, w, h) }
    }

    private fun wanted(n: String) = only == null || n in only

    @Test fun pictures() {
        for (a in Arena.entries) if (wanted(a.name)) {
            if ("empty" in kinds) shot("${a.name}_empty") { c ->
                val bg = ArenaBackground().also { it.arena = a; it.quality = GraphicsQuality.HIGH }
                bg.draw(c, w, h)
                repeat(400) { bg.update(1f / 60f) }
                bg.draw(c, w, h)
                bg.drawFront(c)
            }
            if ("fight" in kinds) fight("${a.name}_fight", a, null)
        }
        for (ch in Chapter.entries) if (wanted(ch.name)) {
            for (mega in listOf(false, true)) if ((if (mega) "bare" else "empty") in kinds) shot("${ch.name}_${if (mega) "bare" else "empty"}") { c ->
                val bg = ArenaBackground().also { it.show(com.spellcast.duel.fx.scenery.Place.of(ch), mega, (if (mega) ch.mega else ch.bosses[2]).glow); it.quality = GraphicsQuality.HIGH }
                bg.draw(c, w, h)
                repeat(400) { bg.update(1f / 60f) }
                bg.draw(c, w, h)
                bg.drawFront(c)
            }
            if ("rage" in kinds) shot("${ch.name}_rage") { c ->
                // The mega boss's last phase, a moment after it began.
                val bg = ArenaBackground().also { it.show(com.spellcast.duel.fx.scenery.Place.of(ch), true, ch.mega.glow); it.quality = GraphicsQuality.HIGH }
                bg.draw(c, w, h)
                repeat(200) { bg.update(1f / 60f) }
                for (p in 2..3) { bg.stage.phase = p; repeat(if (p == 2) 120 else 45) { bg.update(1f / 60f) } }
                bg.draw(c, w, h)
                bg.drawFront(c)
            }
            if ("fight" in kinds) fight("${ch.name}_fight", Arena.forChapter(ch), ch.bosses[2])
            if ("mega" in kinds) fight("${ch.name}_mega", Arena.forChapter(ch), ch.mega)
        }
        // Casting in the air: the scenery frames the camera's picture (a plain room stands in for it).
        for (p in com.spellcast.duel.fx.scenery.Place.entries.take(19)) if (wanted(p.name) && "air" in kinds) shot("${p.name}_air") { c ->
            val room = android.graphics.Paint()
            room.shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFFB8A890.toInt(), 0xFF5A5048.toInt(), android.graphics.Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), room)
            room.shader = null; room.color = 0xFFD8E4F0.toInt(); c.drawRect(w * 0.08f, h * 0.1f, w * 0.4f, h * 0.36f, room)
            room.color = 0xFF6A4A38.toInt(); c.drawRect(w * 0.55f, h * 0.2f, w * 0.95f, h * 0.7f, room)
            room.color = 0xFFC89878.toInt(); c.drawOval(w * 0.32f, h * 0.45f, w * 0.68f, h * 0.68f, room)
            val s = com.spellcast.duel.fx.scenery.Stage().also { it.place = p; it.camera = true }
            s.draw(c, w, h)
            repeat(300) { s.update(1f / 60f) }
            s.draw(c, w, h)
            s.drawFront(c)
        }
        for (p in com.spellcast.duel.fx.scenery.Place.entries.drop(19)) if (wanted(p.name) && "empty" in kinds) shot("${p.name}_empty") { c ->
            val s = com.spellcast.duel.fx.scenery.Stage().also { it.place = p }
            s.draw(c, w, h)
            repeat(400) { s.update(1f / 60f) }
            s.draw(c, w, h)
            s.drawFront(c)
        }
        GameRandom.source = kotlin.random.Random.Default
        assertTrue(dir.list()!!.isNotEmpty())
    }
}
