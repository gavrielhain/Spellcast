package com.spellcast.duel.fx

import android.graphics.Bitmap
import android.graphics.Canvas
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.Hat
import com.spellcast.duel.game.RobeStyle
import com.spellcast.duel.game.Staff
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * A sheet of wizards in different gear and moments, for before / after comparisons of the character
 * art (`-Dgfx.tag=before` names the file wizards_before.png).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WizardSnapshotTest {
    private val tag = System.getProperty("gfx.tag") ?: "now"

    private val gears = listOf(
        Gear.DEFAULT,
        Gear(Hat.HOOD, RobeStyle.SHADOW, Staff.CRYSTAL),
        Gear(Hat.APPRENTICE, RobeStyle.SHORT, Staff.WAND),
        Gear(Hat.entries[Hat.entries.size / 2], RobeStyle.entries[RobeStyle.entries.size / 2], Staff.entries[Staff.entries.size / 2]),
        Gear(Hat.entries.last(), RobeStyle.entries.last(), Staff.entries.last()),
        Gear(Hat.entries[3], RobeStyle.TIDE, Staff.TWISTED),
    )
    private val colors = listOf(
        0xFF5B2A9E.toInt() to 0xFF7FF3FF.toInt(),
        0xFF9E1F3A.toInt() to 0xFFFF5C8A.toInt(),
        0xFF1F6E4A.toInt() to 0xFF9CFF8A.toInt(),
        0xFF2A4A9E.toInt() to 0xFFFFD86A.toInt(),
        0xFF6A4A20.toInt() to 0xFFFFA040.toInt(),
        0xFF20606E.toInt() to 0xFFB0F0FF.toInt(),
    )

    @Test
    fun sheet() {
        val s = 2f
        val cell = (230 * s).toInt()
        val moments = Moment.entries
        val bmp = Bitmap.createBitmap(cell * moments.size, cell * gears.size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF141024.toInt())
        for ((row, gear) in gears.withIndex()) for ((col, m) in moments.withIndex()) {
            val (robe, glow) = colors[row]
            val cx = col * cell + cell / 2f
            val cy = row * cell + cell / 2f + 10f * s
            draw(c, m, cx, cy, s, robe, glow, gear)
        }
        val dir = File("build/snapshots").apply { mkdirs() }
        java.io.FileOutputStream(File(dir, "wizards_$tag.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Every skin: idle, casting and its victory, then every aura and every victory animation. */
    @Test
    fun skins() {
        val s = 1.4f
        val cell = (230 * s).toInt()
        val cols = 6
        val looks = mutableListOf<Pair<Gear, WizardPose?>>()
        for (skin in com.spellcast.duel.game.Skin.entries) {
            val g = Gear.DEFAULT.with(skin)
            looks += g to null; looks += g to WizardPose.CAST; looks += g to WizardPose.VICTORY
        }
        for (a in com.spellcast.duel.game.Aura.entries.drop(1)) looks += Gear.DEFAULT.copy(aura = a) to null
        for (v in com.spellcast.duel.game.Victory.entries.drop(1)) looks += Gear.DEFAULT.copy(victory = v) to WizardPose.VICTORY
        val rows = (looks.size + cols - 1) / cols
        val bmp = Bitmap.createBitmap(cell * cols, cell * rows, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF141024.toInt())
        for ((i, look) in looks.withIndex()) {
            val (g, pose) = look
            val cx = (i % cols) * cell + cell / 2f
            val cy = (i / cols) * cell + cell / 2f + 14f * s
            WizardArt.draw(
                c, cx, cy, s, 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 1.3f + i * 0.37f, 0f, if (pose == WizardPose.CAST) 0.8f else 0f,
                g, pose = if (pose == WizardPose.CAST) null else pose, poseT = 1f,
            )
        }
        val dir = File("build/snapshots").apply { mkdirs() }
        java.io.FileOutputStream(File(dir, "skins_$tag.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun bossStates() {
        val s = 1.6f
        val bosses = listOf(Boss.ICE_WITCH, Boss.DRAGON, Boss.SANDMAN, Boss.GATE_GUARDIAN, Boss.ARCHON)
        val states = 6
        val cell = (260 * s).toInt()
        val bmp = Bitmap.createBitmap(cell * states, cell * bosses.size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF141024.toInt())
        for ((row, boss) in bosses.withIndex()) for (col in 0 until states) {
            val pose = BossPose()
            var hit = 0f
            var cast = 0f
            when (col) {
                1 -> cast = 0.8f
                2 -> hit = 0.8f
                3 -> pose.phaseFlash = 0.5f
                4 -> pose.defeated = 1f
                5 -> pose.won = 1f
            }
            val k = 1f / BossArt.widthFactor(boss).coerceAtLeast(1f)
            BossArt.draw(c, boss, col * cell + cell / 2f, row * cell + cell / 2f, s * k, 1.3f, hit, cast, pose)
        }
        val dir = File("build/snapshots").apply { mkdirs() }
        java.io.FileOutputStream(File(dir, "bosses_states_$tag.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private enum class Moment { IDLE, CAST, HIT, VICTORY, DEFEAT }

    private fun draw(c: Canvas, m: Moment, cx: Float, cy: Float, s: Float, robe: Int, glow: Int, gear: Gear) {
        val look = if (gear == Gear.DEFAULT) WizardLook.PLAYER else WizardLook.of(robe)
        when (m) {
            Moment.IDLE -> WizardArt.draw(c, cx, cy, s, robe, glow, 1.3f, 0f, 0f, gear, look = look)
            Moment.CAST -> WizardArt.draw(c, cx, cy, s, robe, glow, 1.3f, 0f, 0.8f, gear, look = look)
            Moment.HIT -> WizardArt.draw(c, cx, cy, s, robe, glow, 1.3f, 0.7f, 0f, gear, look = look)
            Moment.VICTORY -> WizardArt.draw(c, cx, cy, s, robe, glow, 1.3f, 0f, 0f, gear, WizardPose.VICTORY, 1f, look)
            Moment.DEFEAT -> WizardArt.draw(c, cx, cy, s, robe, glow, 1.3f, 0f, 0f, gear, WizardPose.DEFEAT, 1f, look)
        }
    }
}
