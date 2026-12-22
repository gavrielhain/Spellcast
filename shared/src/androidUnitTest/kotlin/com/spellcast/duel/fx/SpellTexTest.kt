package com.spellcast.duel.fx

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The procedural spell textures exist, move from frame to frame, and loop smoothly. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpellTexTest {
    private fun alphaSum(b: Bitmap): Long {
        val px = IntArray(b.width * b.height)
        val copy = if (b.config == Bitmap.Config.ALPHA_8) b.copy(Bitmap.Config.ARGB_8888, false) else b
        copy.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        return px.sumOf { ((it ushr 24) and 255).toLong() }
    }

    private fun diff(a: Bitmap, b: Bitmap): Double {
        val n = a.width * a.height
        val pa = IntArray(n); val pb = IntArray(n)
        val ca = if (a.config == Bitmap.Config.ALPHA_8) a.copy(Bitmap.Config.ARGB_8888, false) else a
        val cb = if (b.config == Bitmap.Config.ALPHA_8) b.copy(Bitmap.Config.ARGB_8888, false) else b
        ca.getPixels(pa, 0, a.width, 0, 0, a.width, a.height)
        cb.getPixels(pb, 0, b.width, 0, 0, b.width, b.height)
        var d = 0L
        for (i in 0 until n) d += kotlin.math.abs(((pa[i] ushr 24) and 255) - ((pb[i] ushr 24) and 255))
        return d.toDouble() / n
    }

    @Test
    fun texturesLoopAndMove() {
        SpellTex.warm()
        assertTrue(SpellTex.ready)
        val books = listOf("fire" to SpellTex.fire, "plasma" to SpellTex.plasma, "swirl" to SpellTex.swirl, "churn" to SpellTex.churn, "caustic" to SpellTex.caustic)
        for ((name, book) in books) {
            assertEquals(SpellTex.FRAMES, book.size)
            for (f in book) assertTrue("$name is empty", alphaSum(f) > f.width * f.height * 8L)
            val step = diff(book[0], book[1])
            val wrap = diff(book[book.size - 1], book[0])
            assertTrue("$name does not move ($step)", step > 0.5)
            // The jump from the last frame back to the first is no bigger than a normal step.
            assertTrue("$name jumps when it loops ($wrap vs $step)", wrap < step * 2.2 + 1.0)
        }
        // A review sheet: every frame of every book on black.
        val cell = 128
        val sheet = Bitmap.createBitmap(cell * SpellTex.FRAMES, cell * (books.size + 1), Bitmap.Config.ARGB_8888)
        val c = Canvas(sheet)
        c.drawColor(0xFF101018.toInt())
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        val tints = intArrayOf(0, 0, 0xFFB46CFF.toInt(), 0xFF8A5CC8.toInt(), 0xFF3FA8FF.toInt())
        for ((row, pair) in books.withIndex()) for ((i, b) in pair.second.withIndex()) {
            p.color = if (tints[row] == 0) 0xFFFFFFFF.toInt() else tints[row]
            c.drawBitmap(b, null, RectF((i * cell).toFloat(), (row * cell).toFloat(), ((i + 1) * cell).toFloat(), ((row + 1) * cell).toFloat()), p)
        }
        p.color = 0xFFB0B0B8.toInt()
        for ((i, b) in SpellTex.smoke.withIndex()) c.drawBitmap(b, null, RectF((i * cell).toFloat(), (books.size * cell).toFloat(), ((i + 1) * cell).toFloat(), ((books.size + 1) * cell).toFloat()), p)
        val dir = File("build/snapshots").apply { mkdirs() }
        File(dir, "spell_textures.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
