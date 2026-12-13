package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.LayoutDirection
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossSignatures
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** "ספר המפלצות": met bosses open with their signature attacks; the rest are shadows. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class BestiaryTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        val small = android.graphics.Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        val dir = File("build/snapshots").apply { mkdirs() }
        java.io.FileOutputStream(File(dir, "$name.png")).use { small.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun metBossesShowTheirAttacks() {
        // The first chapter beaten: its six bosses and its mega boss are met; chapter 2's second boss isn't.
        val p = Profile(created = true, campaignProgress = Boss.BOSSES_PER_CHAPTER)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpellcastTheme { BestiaryScreen(p, start = Boss.DRAGON) {} }
            }
        }
        val first = BossSignatures.of(Boss.DRAGON).first().name
        rule.onNodeWithText("• $first").performScrollTo().assertIsDisplayed()
        shot("bestiary_dragon")
        rule.onNodeWithTag("beast_MEGA_TITAN").performScrollTo().performClick()
        rule.onNodeWithText("טיטאן היסודות", substring = true).assertExists()
        rule.onNodeWithText("ממלכת הצללים", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithTag("beast_PUPPETEER").performScrollTo()
        // The chapter's first boss is open; the other five are shadows.
        assertEquals(5, rule.onAllNodesWithText("עוד לא פגשת את הבוס הזה").fetchSemanticsNodes().size)
        shot("bestiary_locked")
    }
}
