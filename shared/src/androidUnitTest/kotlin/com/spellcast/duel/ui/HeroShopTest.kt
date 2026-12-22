package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.Hero
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.TimeUnit

/** "דמויות": choosing, buying with coins and points, color sets, the collection, and the practice fight. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class HeroShopTest {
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

    private fun profile() = runBlocking { AppGraph.repo.profile.first() }

    private fun card(h: Hero) {
        rule.onNodeWithTag("heroShop").performScrollToNode(hasTestTag("heroCard_${h.key}"))
        rule.onNodeWithTag("heroCard_${h.key}").performClick()
        rule.onNodeWithTag("heroShop").performScrollToNode(hasTestTag("heroPanel"))
    }

    @Test
    fun chooseBuyAndCollect() {
        AppGraph.init(rule.activity)
        val repo = AppGraph.repo
        runBlocking {
            repo.clearForTest()
            repo.writeRaw("gold_coins", 2000)
            repo.writeRaw("magic_points", 4000)
        }
        rule.setContent {
            val p by repo.profile.collectAsState(initial = Profile(created = true))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpellcastTheme { HeroesScreen(p, onTrial = { _, _ -> }) {} }
            }
        }
        rule.waitForIdle()
        shot("heroes_top")
        // The free young mage: chosen at once.
        assertEquals(Hero.YOUNG_MAGE, Hero.characters.first())
        rule.onNodeWithTag("heroChoose").performScrollTo().performClick()
        rule.waitUntil(5000) { profile().gear.hero == Hero.YOUNG_MAGE }

        // The elf for gold coins, then its moonlit colors.
        card(Hero.ELF_SORCERESS)
        rule.onNodeWithTag("heroBuyCoins").performScrollTo().performClick()
        rule.waitUntil(5000) { profile().gear.hero == Hero.ELF_SORCERESS }
        assertEquals(2000 - 900, profile().goldCoins)
        rule.onNodeWithTag("heroColor_1").performScrollTo().performClick()
        rule.onNodeWithTag("heroBuyCoins").performScrollTo().performClick()
        rule.waitUntil(5000) { profile().gear.heroVariant == 1 }
        assertEquals(2000 - 900 - 450, profile().goldCoins)

        // The dwarf for magic points.
        card(Hero.DWARF_RUNESMITH)
        rule.onNodeWithTag("heroBuyPoints").performScrollTo().performClick()
        rule.waitUntil(5000) { profile().gear.hero == Hero.DWARF_RUNESMITH }
        assertEquals(4000 - 3500, profile().magicPoints)

        // Too expensive now: the button is there but off.
        card(Hero.ROYAL_LICH)
        rule.onNodeWithTag("heroBuyCoins").performScrollTo().assertIsNotEnabled()
        // An event gift with no event on: how to get it.
        card(Hero.LANTERN_SPIRIT)
        rule.onNodeWithTag("heroHowToGet").performScrollTo()

        val p = profile()
        val owned = Hero.shown.count { p.heroUnlocked(it) }
        assertTrue("classic, young mage, elf, dwarf and maybe other free ones: $owned", owned >= 4)
        rule.onNodeWithTag("heroShop").performScrollToNode(hasTestTag("heroCollected"))
        shot("heroes_grid")
        // Choosing an earlier one again keeps its owned colors.
        card(Hero.ELF_SORCERESS)
        rule.onNodeWithTag("heroColor_1").performScrollTo().performClick()
        rule.onNodeWithTag("heroChoose").performScrollTo().performClick()
        rule.waitUntil(5000) { profile().gear.let { it.hero == Hero.ELF_SORCERESS && it.heroVariant == 1 } }
        // It is carried to friends' phones.
        val wire = profile().gear.encodeExtras()
        assertEquals(Hero.ELF_SORCERESS, Gear().withExtras(wire).hero)
        assertEquals(1, Gear().withExtras(wire).heroVariant)
    }

    @Test
    fun practiceFightAsACharacter() {
        AppGraph.init(rule.activity)
        com.spellcast.duel.diag.ErrorLog.resetForTest(rule.activity)
        runBlocking { AppGraph.repo.clearForTest() }
        rule.setContent {
            val p by AppGraph.repo.profile.collectAsState(initial = Profile(created = true))
            SpellcastTheme { HeroTrialScreen(p, Hero.FOX_SPIRIT, 2) {} }
        }
        repeat(30) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            rule.mainClock.advanceTimeBy(100)
        }
        rule.onNodeWithTag("trialTitle").assertExists()
        val first = profile().equipped.first()
        repeat(3) {
            rule.onNodeWithTag("trialSpell_${first.name}").performClick()
            repeat(10) { ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS); rule.mainClock.advanceTimeBy(100) }
        }
        shot("hero_trial")
        assertEquals("no errors", 0, com.spellcast.duel.diag.ErrorLog.written)
        // Nothing was bought or chosen by trying.
        assertEquals(Hero.CLASSIC, profile().gear.hero)
    }

    @Test
    fun characterShowsOnTheMapAndResults() {
        AppGraph.init(rule.activity)
        val repo = AppGraph.repo
        runBlocking {
            repo.clearForTest()
            repo.writeRaw("campaign_progress", 3)
            repo.markStoriesSeen(listOf(StoryKeys.PROLOGUE) + com.spellcast.duel.game.Chapter.entries.map { StoryKeys.of(it) })
            repo.writeRaw("gold_coins", 5000)
            repo.buyHero(Hero.FOX_SPIRIT)
            repo.setHero(Hero.FOX_SPIRIT, 0)
        }
        assertEquals(Hero.FOX_SPIRIT, profile().gear.hero)
        var results by androidx.compose.runtime.mutableStateOf(false)
        rule.setContent {
            val p by repo.profile.collectAsState(initial = Profile(created = true))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpellcastTheme {
                    if (!results) CampaignMapScreen(p, onBack = {}) { _, _ -> }
                    else {
                        val b = com.spellcast.duel.game.Boss.campaign[3]
                        val engine = androidx.compose.runtime.remember {
                            com.spellcast.duel.game.DuelEngine(com.spellcast.duel.game.Wizard(p.name, p.robeColor, p.glowColor, p.level, p.gear), com.spellcast.duel.game.Wizard(b.hebrewName, b.robe, b.glow, 10))
                        }
                        val brain = androidx.compose.runtime.remember { com.spellcast.duel.game.BossBrain(engine, b, com.spellcast.duel.game.BossDifficulty.NORMAL) }
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            repeat(400) { if (engine.phase.value != com.spellcast.duel.game.Phase.FIGHT) engine.update(1f / 30f) }
                            engine.forceKnockout(com.spellcast.duel.game.Side.FOE)
                            repeat(300) { if (engine.phase.value != com.spellcast.duel.game.Phase.OVER) engine.update(1f / 30f) }
                        }
                        BossResults(engine, brain, p, onRetry = {}, onRetryEasy = {}, onExit = {})
                    }
                }
            }
        }
        repeat(10) { ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS); rule.mainClock.advanceTimeBy(100) }
        rule.onNodeWithTag("mapHero").performScrollTo()
        shot("hero_map")
        results = true
        var n = 0
        while (n++ < 100 && rule.onAllNodesWithTag("resultHero").fetchSemanticsNodes().isEmpty()) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS); rule.mainClock.advanceTimeBy(100); rule.waitForIdle()
        }
        rule.onNodeWithTag("resultHero").assertExists()
        shot("hero_results")
    }
}
