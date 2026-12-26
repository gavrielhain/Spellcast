package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Boss
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pictures of the real menus over their scenery, to check that every text stays easy to read (build/bg/menus). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class MenuShotsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()
    private val p = Profile(created = true, name = "מרלין", xp = 250_000, seenStories = setOf("prologue") + com.spellcast.duel.game.Chapter.entries.map { StoryKeys.of(it) })

    private fun shot(name: String, content: @Composable () -> Unit) {
        AppGraph.init(rule.activity)
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { SpellcastTheme { content() } } }
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        File("build/bg/menus").apply { mkdirs() }.let { d -> File(d, "$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        assert(bmp.getPixel(view.width / 2, view.height / 2) != 0)
    }

    @Test fun menu() = shot("menu") { MenuScreen(p, Navigator(Screen.Menu)) }
    @Test fun hub() = shot("hub") { HubScreen(HubKind.PLAY, p, Navigator(Screen.Menu)) }
    @Test fun map() = shot("map") { CampaignMapScreen(p, {}) { _, _ -> } }
    @Test fun shop() = shot("shop") { ShopScreen(p) {} }
    @Test fun wardrobe() = shot("wardrobe") { WardrobeScreen(p) {} }
    @Test fun spellbook() = shot("spellbook") { SpellbookScreen(p) {} }
    @Test fun intro() = shot("intro") { BossIntroScreen(p, Boss.entries.first { !it.isMega && it.ordinal > 14 }, onBack = {}) {} }
    @Test fun settings() = shot("settings") { SettingsScreen(p) {} }
}
