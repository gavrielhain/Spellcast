package com.spellcast.duel.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.spellcast.duel.data.Opened
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.Titles
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Spell
import com.spellcast.duel.remote.Codes
import com.spellcast.duel.remote.Gifts
import com.spellcast.duel.remote.Pack
import com.spellcast.duel.remote.Reward
import com.spellcast.duel.remote.Signer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Redeeming a gift as a player does it: pasting, the chest, its messages, and QR codes there and back. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class GiftUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()
    private val seed = ByteArray(32) { (it * 3).toByte() }
    private val realKey = Codes.key

    @After fun tearDown() { Codes.key = realKey; GiftShow.now = null; Gifts.resetForTest(rule.activity) }

    private fun shot(name: String) {
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File("build/snapshots").apply { mkdirs() }.let { dir -> File(dir, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    private fun code(pack: Pack) = Codes.sign(Codes.body(pack, null, ""), seed)

    private fun start() {
        Codes.key = Signer.publicKey(seed)
        AppGraph.init(rule.activity)
        Gifts.resetForTest(rule.activity)
        runBlocking { AppGraph.repo.clearForTest(); AppGraph.repo.saveIdentity("הארי", 1, 2) }
        rule.setContent {
            val p by AppGraph.repo.profile.collectAsState(initial = Profile(created = true))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpellcastTheme {
                    Box(Modifier.fillMaxSize()) {
                        FullScreenBox { Column(Modifier.padding(16.dp)) { GiftCodePanel() } }
                        GiftShow.now?.let { GiftOpening(it, p) { GiftShow.now = null } }
                        RewardLayer()
                    }
                }
            }
        }
    }

    private fun wait(tag: String) = rule.waitUntil(15_000) { rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    private fun advance(ms: Long) { rule.mainClock.autoAdvance = false; rule.mainClock.advanceTimeBy(ms); rule.mainClock.autoAdvance = true }

    @Test fun pasteOpenAndCollect() {
        start()
        val gift = Pack(
            coins = Long.MAX_VALUE, points = 1_234_567, xp = 5_000, addLevels = 3, items = setOf("p5", "p5v1", "k2", "h3", "e1"),
            opened = setOf(Opened.HARD, Opened.boss(Boss.campaign[0]), Opened.boss(Boss.campaign[9]), Opened.spell(Spell.METEOR), Opened.title(Titles.RUSH)),
            upgrades = mapOf(Spell.FIREBALL to 5), message = "יום הולדת שמח דני! 🎉 תיהנה מהמתנה",
        )
        val text = code(gift)
        (rule.activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("", "היי, יש לך מתנה:\n$text\nלהתראות"))
        rule.onNodeWithTag("giftPaste").performClick()
        rule.onNodeWithTag("giftField").assertTextContains(text, substring = true)
        rule.waitForIdle(); shot("gift_panel")
        rule.onNodeWithTag("giftRedeem").performClick()
        wait("giftOpening")
        advance(700); shot("gift_closed")
        // Everything is already in the save, whatever happens to the show.
        val p = runBlocking { AppGraph.repo.savedProfile.first() }
        assertEquals(Long.MAX_VALUE, p.goldCoins); assertTrue(p.isUnlocked(Spell.METEOR))
        rule.onNodeWithTag("giftTap").performClick()
        advance(900); shot("gift_open")
        wait("giftReward")
        advance(600); shot("gift_reward_1")
        repeat(5) { rule.onNodeWithTag("giftTap").performClick(); advance(100) }
        advance(450); shot("gift_reward_2")
        rule.onNodeWithTag("giftSkip").performClick()
        wait("giftList")
        advance(600); shot("gift_list")
        assertTrue(rule.onAllNodesWithTag("reward").fetchSemanticsNodes().size >= 9)
        assertEquals("the first boss was open before", 1, runBlocking { gift.rewards().count { it is Reward.BossOpen && it.owned(Profile()) } })
        rule.onNodeWithTag("giftDone").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("giftOpening").fetchSemanticsNodes().isEmpty() }
        // Again: used.
        rule.onNodeWithTag("giftField").performTextInput(text)
        rule.onNodeWithTag("giftRedeem").performClick()
        wait("giftNote")
        rule.waitUntil(10_000) { runCatching { rule.onNodeWithTag("giftNote").assertTextContains("כבר מומש", substring = true) }.isSuccess }
        shot("gift_used")
    }

    @Test fun theWholeShowEndsByItself() {
        start()
        val all = Pack(coins = 5, items = Pack.allGear.map { it.key }.toSet(), opened = Opened.everything)
        val given = all.rewards().map { Gifts.Given(it, false) }
        assertTrue(given.size > 200)
        assertEquals(16, jumps(given).size); assertEquals(16, jumps(given).distinct().size)
        rule.runOnUiThread { GiftShow.now = GiftShow.Open(all, given) }
        repeat(60) { advance(500) }
        wait("giftList")
        advance(300); shot("gift_everything")
        rule.onNodeWithTag("giftDone").performClick()
        rule.runOnIdle { assertNull(GiftShow.now) }
    }

    @Test fun qrThereAndBack() {
        val long = code(Pack(coins = Long.MAX_VALUE, items = (Pack.allGear.map { it.key } + Pack.allHeroKeys).toSet(), opened = Opened.everything, upgrades = Spell.entries.associateWith { 999 }, message = "ש".repeat(Pack.MAX_MESSAGE)))
        for (text in listOf(code(Pack(coins = 5)), long)) {
            val grid = CodeTools.qr(text)!!
            println("QR of ${text.length} letters: ${grid.size} squares")
            val picture = CodeTools.picture(grid)
            assertEquals(text, CodeTools.read(picture))
            // As a screenshot on a dark page, smaller and a little turned.
            val page = Bitmap.createBitmap(1400, 1700, Bitmap.Config.ARGB_8888)
            Canvas(page).apply { drawColor(Color.DKGRAY); drawBitmap(picture, Matrix().apply { postScale(0.9f, 0.9f); postRotate(4f); postTranslate(160f, 120f) }, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) }
            assertEquals(text, CodeTools.read(page))
            assertNotNull(Codes.PREFIX in text)
        }
        assertNull(CodeTools.read(Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)))
        assertNull("too long for any QR", CodeTools.qr("a".repeat(4000)))
        CodeTools.picture(CodeTools.qr(long)!!).let { b -> File("build/snapshots").apply { mkdirs() }.let { d -> File(d, "gift_qr.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    }
}
