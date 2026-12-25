package com.spellcast.duel

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * A browser has no fonts to lend the game: a symbol that none of the page's own fonts has would be
 * an empty box. When this fails, run tools/webfonts.py again (it takes every symbol from the texts).
 */
class WebFontsTest {
    @Test fun everySymbolInTheTextsHasAFont() {
        val fonts = listOf("rubik", "symbols", "emoji").flatMap { letters(File("../web/src/wasmJsMain/resources/fonts/$it.ttf")) }.toSet()
        val missing = sortedSetOf<Int>()
        val texts = listOf("src/androidMain/res/values", "src/androidMain/res/values-iw", "src/sharedMain", "src/wasmJsMain", "../remote")
        fun look(text: String) = text.codePoints().forEach { c ->
            // Marks for direction and joining have no picture.
            if (c > 0x7F && c !in fonts && c !in 0x2060..0x206F && c !in 0x200B..0x200F && c != 0xFE0F) missing.add(c)
        }
        for (f in texts.flatMap { File(it).walkTopDown().toList() }.filter { it.extension in listOf("xml", "kt", "json") }) {
            look(f.readText())
        }
        // Texts that aren't kept as readable resources.
        for (code in Lang.Code.entries) { Lang.setForTest(null, code); for (k in 0 until com.spellcast.duel.diag.Lx.size) look(com.spellcast.duel.diag.Lx.t(k)) }
        Lang.setForTest(null, Lang.Code.HE)
        assertEquals("no font has: " + missing.joinToString("") { String(Character.toChars(it)) }, emptySet<Int>(), missing)
    }

    /** The characters of a font file (its "cmap" table, formats 4 and 12). */
    private fun letters(file: File): Set<Int> {
        val b = file.readBytes()
        fun u16(i: Int) = (b[i].toInt() and 255 shl 8) or (b[i + 1].toInt() and 255)
        fun u32(i: Int) = (u16(i) shl 16) or u16(i + 2)
        val table = (0 until u16(4)).map { 12 + 16 * it }.first { String(b, it, 4, Charsets.US_ASCII) == "cmap" }.let { u32(it + 8) }
        val out = HashSet<Int>()
        for (k in 0 until u16(table + 2)) {
            val t = table + u32(table + 4 + 8 * k + 4)
            when (u16(t)) {
                4 -> {
                    val n = u16(t + 6) / 2
                    for (s in 0 until n) {
                        val end = u16(t + 14 + 2 * s)
                        val start = u16(t + 16 + 2 * n + 2 * s)
                        if (start != 0xFFFF) for (c in start..end) out.add(c)
                    }
                }
                12 -> for (g in 0 until u32(t + 12)) for (c in u32(t + 16 + 12 * g)..u32(t + 20 + 12 * g)) out.add(c)
            }
        }
        return out
    }
}
