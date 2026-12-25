package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.spellcast.duel.Lang
import com.spellcast.duel.data.Profile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Balances in the player header (and numbers everywhere): one line, left to right, compact when
 * huge, and the two pills never overlap, in Hebrew and in English.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp-xxhdpi")
class NumberDisplayTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val values = listOf(0L, 999L, 29_084L, 1_250_000L, 999_999_999L, 3_400_000_000_000L, Long.MAX_VALUE)

    @After
    fun back() = Lang.setForTest(rule.activity, Lang.Code.HE)

    @Test
    fun formatting() {
        Lang.setForTest(null, Lang.Code.HE)
        assertEquals("0", Num.plain(0))
        assertEquals("999", Num.plain(999))
        assertEquals("29,084", Num.plain(29_084))
        assertEquals("29,084", Num.compactPlain(29_084, 100_000))
        assertEquals("29.1K", Num.compactPlain(29_084))
        assertEquals("1.2M", Num.compactPlain(1_250_000))
        assertEquals("1B", Num.compactPlain(999_999_999))
        assertEquals("1M", Num.compactPlain(999_999))
        assertEquals("1T", Num.compactPlain(999_999_999_999))
        assertEquals("5.2T", Num.compactPlain(5_230_000_000_000))
        assertEquals("740Qa", Num.compactPlain(740_000_000_000_000_000))
        assertEquals("9.2Qi", Num.compactPlain(Long.MAX_VALUE))
        assertEquals("9,223,372,036,854,775,807", Num.plain(Long.MAX_VALUE))
        assertEquals("150K", Num.compactPlain(150_000))
        assertEquals("-29.1K", Num.compactPlain(-29_084))
        // Isolated left to right, so Hebrew text around it can't reorder the digits.
        assertTrue(Num.full(29_084).startsWith("\u2066") && Num.full(29_084).endsWith("\u2069"))
        Lang.setForTest(null, Lang.Code.EN)
        assertEquals("1,250,000", Num.plain(1_250_000))
    }

    private fun lines(n: SemanticsNode): Int {
        val out = ArrayList<TextLayoutResult>()
        n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
        return out.firstOrNull()?.lineCount ?: 1
    }

    private fun texts(n: SemanticsNode): List<SemanticsNode> =
        listOf(n).filter { it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null } + n.children.flatMap { texts(it) }

    private fun check(lang: Lang.Code) {
        Lang.setForTest(rule.activity, lang)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (lang == Lang.Code.HE) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                SpellcastTheme {
                    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (v in values) PlayerHeader(Profile(created = true).copy(name = "Gavri", goldCoins = v, magicPoints = v)) {}
                    }
                }
            }
        }
        rule.waitForIdle()
        val coins = rule.onAllNodesWithTag("coinChip", useUnmergedTree = true).fetchSemanticsNodes()
        val points = rule.onAllNodesWithTag("pointsChip", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(values.size, coins.size)
        assertEquals(values.size, points.size)
        for (i in values.indices) {
            for (chip in listOf(coins[i], points[i])) {
                val t = texts(chip)
                assertTrue("${lang.name} ${values[i]}: no text in the pill", t.isNotEmpty())
                for (n in t) assertEquals("${lang.name} ${values[i]}: one line", 1, lines(n))
                // The number fits inside its pill.
                for (n in t) assertTrue("${lang.name} ${values[i]}: number inside the pill", n.boundsInRoot.right <= chip.boundsInRoot.right + 1f && n.boundsInRoot.left >= chip.boundsInRoot.left - 1f)
            }
            val a = coins[i].boundsInRoot
            val b = points[i].boundsInRoot
            assertFalse("${lang.name} ${values[i]}: the pills overlap ($a, $b)", a.overlaps(b))
            assertEquals("${lang.name} ${values[i]}: same height", a.height, b.height, 0.5f)
        }
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        val dir = File("build/snapshots").apply { mkdirs() }
        java.io.FileOutputStream(File(dir, "numbers_${lang.tag}.png")).use {
            android.graphics.Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun hebrewHeader() = check(Lang.Code.HE)

    @Test
    fun englishHeader() = check(Lang.Code.EN)
}
