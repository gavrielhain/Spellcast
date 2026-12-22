package com.spellcast.duel.fx

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.Hat
import com.spellcast.duel.game.Hero
import com.spellcast.duel.game.Staff
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Every hero draws in every pose and color set at the shop, battle and icon sizes, without throwing
 * and with something on screen. Contact sheets are saved for review in build/snapshots/heroes
 * (-Dhero.only=FOX_SPIRIT,ELF_SORCERESS draws only those).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class HeroSheetTest {
    private val dir = File("build/snapshots/heroes").apply { mkdirs() }
    private val only = System.getProperty("hero.only").orEmpty().split(',').filter { it.isNotBlank() }.toSet()
    private val heroes = Hero.entries.filter { it != Hero.CLASSIC && (only.isEmpty() || it.name in only) }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 22f }

    /** A time at which [h]'s signature animation is half played. */
    private fun sigTime(h: Hero) = 8.5f * 3f - h.id * 1.31f + 0.95f

    private fun bg(c: Canvas, w: Int, h: Int) {
        val p = Paint().apply { shader = android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF2A1A4A.toInt(), 0xFF120A22.toInt(), android.graphics.Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    }

    private fun lit(b: Bitmap, x0: Int, y0: Int, w: Int, h: Int): Int {
        var n = 0
        for (y in y0 until minOf(b.height, y0 + h) step 3) for (x in x0 until minOf(b.width, x0 + w) step 3) {
            val p = b.getPixel(x, y)
            if (((p shr 16) and 0xFF) + ((p shr 8) and 0xFF) + (p and 0xFF) > 260) n++
        }
        return n
    }

    private fun save(b: Bitmap, name: String) = java.io.FileOutputStream(File(dir, "$name.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }

    /** One sheet per hero: big idle, the five poses and the signature at battle size, the color sets, icons. */
    @Test fun everyHeroInEveryPose() {
        val poses = listOf<WizardPose?>(null, WizardPose.CAST, WizardPose.HIT, WizardPose.VICTORY, WizardPose.DEFEAT)
        for (h in heroes) {
            val w = 1500; val ht = 760
            val b = Bitmap.createBitmap(w, ht, Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            bg(c, w, ht)
            c.drawText("${h.id} ${h.name} ${h.rarity}", 12f, 26f, label)
            // Big (shop preview).
            WizardArt.draw(c, 170f, 300f, 2.0f, 0, 0, 1.3f, 0f, 0f, Gear().on(h), null, 1f)
            // Battle size, every pose and the signature.
            for ((i, p) in poses.withIndex()) {
                val x = 400f + i * 150f
                val gear = Gear().on(h)
                when (p) {
                    null -> WizardArt.draw(c, x, 220f, 1f, 0, 0, 2.1f, 0f, 0f, gear)
                    WizardPose.CAST -> WizardArt.draw(c, x, 220f, 1f, 0, 0, 2.1f, 0f, 0.8f, gear)
                    WizardPose.HIT -> WizardArt.draw(c, x, 220f, 1f, 0, 0, 2.1f, 0.7f, 0f, gear)
                    else -> WizardArt.draw(c, x, 220f, 1f, 0, 0, 2.1f, 0f, 0f, gear, p, 1f)
                }
                c.drawText(p?.name ?: "IDLE", x - 30f, 345f, label)
            }
            WizardArt.draw(c, 400f + 5 * 150f, 220f, 1f, 0, 0, sigTime(h), 0f, 0f, Gear().on(h))
            c.drawText("SIGNATURE", 400f + 5 * 150f - 50f, 345f, label)
            // The colour sets, and the staff and hat of the wardrobe where they fit.
            for (v in h.palettes.indices) {
                val x = 400f + v * 150f
                WizardArt.draw(c, x, 520f, 1f, 0, 0, 1.7f + v, 0f, 0f, Gear().on(h, v))
                c.drawText(h.palette(v).name, x - 40f, 650f, label)
            }
            WizardArt.draw(c, 400f + 3 * 150f, 520f, 1f, 0, 0, 1.2f, 0f, 0.6f, Gear(hat = Hat.entries[3], staff = Staff.entries[4]).on(h))
            c.drawText("GEAR", 400f + 3 * 150f - 20f, 650f, label)
            // Icons.
            for (i in 0 until 3) WizardArt.draw(c, 1080f + i * 70f + 40f, 520f, 0.32f + i * 0.08f, 0, 0, 1f, 0f, 0f, Gear().on(h))
            c.drawText("ICONS", 1100f, 650f, label)
            save(b, "%02d_%s".format(h.id, h.name.lowercase()))
            assertTrue("${h.name} draws nothing", lit(b, 60, 60, 260, 420) > 120)
        }
    }

    /** The contact sheet of all heroes (docs/characters.png). */
    @Test fun contactSheet() {
        val all = Hero.entries.filter { it != Hero.CLASSIC && it.unlock != com.spellcast.duel.game.GearUnlock.Hidden }
        val cols = 6
        val cw = 240; val ch = 320
        val rows = (all.size + cols - 1) / cols
        val b = Bitmap.createBitmap(cols * cw, rows * ch + 40, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        bg(c, b.width, b.height)
        val title = Paint(label).apply { textSize = 26f; isFakeBoldText = true }
        c.drawText("Spellcast", 16f, 30f, title)
        val name = Paint(label).apply { textSize = 21f; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
        val tag = Paint(label).apply { textSize = 16f; textAlign = Paint.Align.CENTER }
        for ((i, h) in all.withIndex()) {
            val x = (i % cols) * cw + cw / 2f
            val y = 40 + (i / cols) * ch
            WizardArt.draw(c, x, y + 150f, 1.15f, 0, 0, 2.0f + i * 0.37f, 0f, 0f, Gear().on(h))
            c.drawText(h.hebrewName, x, y + ch - 34f, name)
            tag.color = h.rarity.color
            c.drawText(h.rarity.hebrewName, x, y + ch - 12f, tag)
        }
        save(b, "characters")
    }
}
