package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.Progression
import com.spellcast.duel.game.Spell
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** "חנות הקסם": buying from the screen, the daily reset, and a snapshot for review. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ShopScreenTest {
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
    fun buyAndResetFromTheShop() {
        AppGraph.init(rule.activity)
        val repo = AppGraph.repo
        runBlocking {
            repo.clearForTest()
            repo.writeRaw("xp", Progression.totalXpForLevel(30))
            repo.writeRaw("magic_points", 1200)
            repo.writeRaw("spell_upgrades", "${Spell.SHIELD.id}:5,${Spell.ICE.id}:2")
        }
        rule.setContent {
            val p by repo.profile.collectAsState(initial = Profile(created = true))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpellcastTheme { ShopScreen(p) {} }
            }
        }
        rule.onNodeWithTag("magicPoints").assertIsDisplayed()
        rule.onNodeWithText("✨ ⁦1,200⁩ נקודות קסם").assertIsDisplayed()
        rule.onNodeWithText("כדור אש").performClick() // open the next levels
        rule.onNodeWithTag("level_FIREBALL", useUnmergedTree = true).assertTextEquals("רמה ⁦0⁩")
        rule.onNodeWithTag("next_FIREBALL").assertExists()
        shot("shop")

        rule.onNodeWithTag("buy_FIREBALL").performScrollTo().performClick()
        rule.waitUntil(5000) { runBlocking { repo.profile.first().upgradeLevel(Spell.FIREBALL) == 1 } }
        rule.onNodeWithText("✨ ⁦1,100⁩ נקודות קסם").assertExists()
        rule.onNodeWithTag("level_FIREBALL", useUnmergedTree = true).assertTextEquals("רמה ⁦1⁩")

        // Reset: Shield 5 (910), Ice 2 (230) and Fireball 1 (100) come back.
        rule.onNodeWithTag("resetUpgrades").performScrollTo().performClick()
        rule.waitUntil(5000) { runBlocking { repo.profile.first().upgradeLevels.isEmpty() } }
        assertEquals(1100 + 910 + 230 + 100, runBlocking { repo.profile.first().magicPoints })
        shot("shop_after_reset")
    }
}
