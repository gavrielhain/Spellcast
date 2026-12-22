package com.spellcast.duel.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.fx.SpellTex
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Contact sheets of every spell, combo, triple and ultimate: the cast, the flight and the impact,
 * each cropped around the action. They land in build/snapshots/spells/, and with
 * `-Dspell.sheets=1` also in docs/spells/ (the review pictures kept in the repository).
 *
 * Run one group with `-Dspell.group=spells|combos|triples`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SpellSheetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val group = System.getProperty("spell.group")
    private val toDocs = System.getProperty("spell.sheets") == "1"

    private val cell = 300
    private val label = 230

    private class Shot(val name: String, val frames: List<Bitmap>)

    private fun run(
        name: String, setup: (DuelEngine) -> Unit = {}, castFrames: Int = 6, wide: Boolean = false,
        act: (DuelEngine, step: () -> Unit) -> Unit,
    ): Shot {
        val dm = context.resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        GameRandom.source = kotlin.random.Random(name.hashCode())
        val engine = DuelEngine(Wizard("A", 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 60), Wizard("B", 0xFF9E1F3A.toInt(), 0xFFFF5C8A.toInt(), 60))
        val scene = DuelScene(context, engine, null, CastingSetup(null, InputMode.TOUCH), 60, false, {})
        scene.graphics = GraphicsQuality.HIGH
        scene.arena = Arena.TOWER
        setup(engine)
        fun step() {
            engine.me.mana = 100f; engine.foe.mana = 100f; engine.me.cooldowns.fill(0f)
            engine.foe.hp = engine.foe.hp.coerceAtLeast(60f); engine.me.hp = engine.me.hp.coerceAtLeast(30f)
            scene.update(1f / 60f, w, h)
        }
        val crops = ArrayList<Bitmap>()
        fun grab(cx: Float, cy: Float, size: Int) {
            canvas.drawColor(0, android.graphics.PorterDuff.Mode.CLEAR)
            // Titles and numbers would cover the art: these pictures are about the spells.
            scene.fx.clearTexts()
            scene.draw(canvas, w, h)
            val half = size / 2
            val x0 = (cx.toInt() - half).coerceIn(0, w - size)
            val y0 = (cy.toInt() - half).coerceIn(0, h - size)
            val out = Bitmap.createBitmap(cell, cell, Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(bmp, Rect(x0, y0, x0 + size, y0 + size), RectF(0f, 0f, cell.toFloat(), cell.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
            crops.add(out)
        }
        repeat(250) { step() }
        val before = engine.projectiles.map { it.id }.toSet()
        val foeHp = engine.foe.hp
        engine.me.hp = 40f // so healing has something to heal
        act(engine) { step() }
        repeat(castFrames) { step() }
        if (wide) grab(w / 2f, h * 0.45f, w) else grab(scene.meX, scene.meY - h * 0.08f, (w * 0.75f).toInt())
        // Flight: follow the newest shot to the middle of its way.
        val shot = engine.projectiles.filter { it.id !in before && it.from == Side.ME }.maxByOrNull { it.id }
        val pos = FloatArray(2)
        if (shot != null) {
            var n = 0
            fun onScreen(): Boolean { scene.projectilePos(shot, pos); return pos[0] in w * 0.15f..w * 0.85f && pos[1] in h * 0.08f..h * 0.9f }
            while ((shot.progress < 0.5f || !onScreen()) && n < 300 && shot in engine.projectiles) { step(); n++ }
            scene.projectilePos(shot, pos)
            grab(pos[0], pos[1], (w * 0.62f).toInt())
            n = 0
            while (shot in engine.projectiles && n < 400) { step(); n++ }
            repeat(8) { step() }
            grab(scene.foeX, scene.foeY + h * 0.03f, (w * 0.8f).toInt())
        } else {
            // A spell on myself (shield, heal...): its state, then a moment later.
            repeat(18) { step() }
            grab(scene.meX, scene.meY - h * 0.12f, (w * 0.8f).toInt())
            repeat(40) { step() }
            val onFoe = engine.foe.hp < foeHp
            grab(if (onFoe) scene.foeX else scene.meX, if (onFoe) scene.foeY else scene.meY - h * 0.12f, (w * 0.8f).toInt())
        }
        return Shot(name, crops)
    }

    private fun sheet(file: String, title: String, shots: List<Shot>) {
        val cols = 3
        val head = 70
        val out = Bitmap.createBitmap(label + cols * cell, head + shots.size * cell, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(0xFF0B0A12.toInt())
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE8E4F4.toInt(); textSize = 26f; isFakeBoldText = true }
        c.drawText(title, 16f, 44f, text)
        val sub = Paint(text).apply { textSize = 22f; isFakeBoldText = false; color = 0xFF9890B0.toInt() }
        for ((i, s) in listOf("cast", "flight / state", "impact").withIndex()) c.drawText(s, label + i * cell + 12f, 62f, sub)
        val grid = Paint().apply { color = 0xFF2A2638.toInt(); strokeWidth = 2f }
        for ((r, s) in shots.withIndex()) {
            val y = head + r * cell
            for ((i, f) in s.frames.take(cols).withIndex()) c.drawBitmap(f, (label + i * cell).toFloat(), y.toFloat(), null)
            var ty = y + 40f
            for (part in s.name.split('\n')) { c.drawText(part, 14f, ty, if (ty == y + 40f) text else sub); ty += 30f }
            c.drawLine(0f, y.toFloat(), out.width.toFloat(), y.toFloat(), grid)
        }
        File("build/snapshots/spells").also { it.mkdirs() }.let { d -> File(d, file).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        // The copies kept in the repository are JPEG: a full set of PNGs would be over 20 MB.
        if (toDocs) File("../docs/spells").also { it.mkdirs() }.let { d ->
            File(d, file.replace(".png", ".jpg")).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        }
    }

    @Test
    fun everySpell() {
        if (group != null && group != "spells") return
        SpellTex.warm()
        val spells = Spell.entries
        val shots = spells.map { sp -> run("${sp.name.lowercase()}\n${sp.element.name.lowercase()}") { e, _ -> e.castLocal(sp, true) } }
        for (s in shots) assertTrue("${s.name} has ${s.frames.size} frames", s.frames.size == 3)
        shots.chunked(7).forEachIndexed { i, part -> sheet("spells_${i + 1}.png", "Spells ${i * 7 + 1}-${i * 7 + part.size}", part) }
    }

    @Test
    fun combos() {
        if (group != "combos" && !(group == null && toDocs)) return
        SpellTex.warm()
        // Every classic pair, then one generated pair per kind of reaction not shown yet.
        val classic = Combo.pairs.filter { it.isClassic }
        val shown = classic.map { com.spellcast.duel.fx.SpellArt.reactionOf(it.a.element, it.b.element) }.toMutableSet()
        val extra = ArrayList<Combo>()
        for (c in Combo.pairs.filter { !it.isClassic && it.a.role == Role.ATTACK && it.b.role == Role.ATTACK }) {
            val r = com.spellcast.duel.fx.SpellArt.reactionOf(c.a.element, c.b.element)
            if (shown.add(r)) extra.add(c)
        }
        val list = classic + extra
        val shots = list.map { c ->
            val r = com.spellcast.duel.fx.SpellArt.reactionOf(c.a.element, c.b.element).name.lowercase()
            run("${c.key.lowercase()}\n${c.a.name.lowercase()}+${c.b.name.lowercase()}\n$r") { e, step ->
                e.castLocal(c.a, true)
                repeat(12) { step() }
                e.me.mana = 100f; e.me.cooldowns.fill(0f)
                e.castLocal(c.b, true)
            }
        }
        shots.chunked(7).forEachIndexed { i, part -> sheet("combos_${i + 1}.png", "Combos ${i * 7 + 1}-${i * 7 + part.size}", part) }
    }

    @Test
    fun triplesAndUltimates() {
        if (group != "triples" && !(group == null && toDocs)) return
        SpellTex.warm()
        val shots = ArrayList<Shot>()
        for (c in Combo.triples) {
            shots += run("${c.key.lowercase()}\n${c.spells.joinToString("+") { it.name.lowercase() }}", castFrames = 40, wide = true) { e, step ->
                for ((i, sp) in c.spells.withIndex()) {
                    e.me.mana = 100f; e.me.cooldowns.fill(0f)
                    e.castLocal(sp, true)
                    if (i < c.spells.size - 1) repeat(12) { step() }
                }
            }
        }
        for (sp in listOf(Spell.METEOR, Spell.NOVA)) {
            shots += run("${sp.name.lowercase()}\nultimate", castFrames = 30, wide = true) { e, _ -> e.castLocal(sp, true) }
        }
        shots.chunked(7).forEachIndexed { i, part -> sheet("triples_${i + 1}.png", "Triples and ultimates ${i * 7 + 1}-${i * 7 + part.size}", part) }
    }
}
