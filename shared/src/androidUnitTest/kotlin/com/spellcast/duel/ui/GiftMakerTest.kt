package com.spellcast.duel.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.LayoutDirection
import com.spellcast.duel.data.Opened
import com.spellcast.duel.data.Profile
import com.spellcast.duel.diag.Draft
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Gate
import com.spellcast.duel.diag.GiftBook
import com.spellcast.duel.diag.SignKey
import com.spellcast.duel.game.Skin
import com.spellcast.duel.game.Spell
import com.spellcast.duel.remote.Codes
import com.spellcast.duel.remote.Gifts
import com.spellcast.duel.remote.Pack
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteConfig
import com.spellcast.duel.remote.Signer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Making codes: the gallery, amounts, both kinds of code, and what is kept. Everything here uses a key of its own. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class GiftMakerTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()
    private val realKey = Codes.key
    private val word = "test-code-42"

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val small = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
        File("build/snapshots").apply { mkdirs() }.let { d -> File(d, "$name.png").outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    private fun start() {
        AppGraph.init(rule.activity)
        Extras.resetForTest(rule.activity)
        SignKey.rounds = 1000
        Codes.key = Signer.publicKey(SignKey.derive(word))
        Remote.http = { throw java.io.IOException("offline") }
        rule.runOnUiThread { GiftForm.clear() }
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpellcastTheme { Box(Modifier.fillMaxSize()) { DiagnosticsPanel(onBack = {}, profile = Profile(created = true, name = "הארי")); RewardLayer() } }
            }
        }
        rule.onNodeWithTag("tab_create").performScrollTo().performClick()
        tap("pMaker")
    }

    @After fun tearDown() {
        Codes.key = realKey
        SignKey.rounds = 310_000; SignKey.forget()
        Extras.gate = Gate.DEFAULT
        Extras.resetForTest(rule.activity)
        Remote.setForTest(RemoteConfig.EMPTY)
        Remote.clock = { System.currentTimeMillis() }
        GiftForm.clear()
    }

    /** Through the node's own click action: chips sit in rows that scroll inside a page that scrolls. */
    private fun tap(tag: String) { rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick); rule.waitForIdle() }
    private fun wait(tag: String) = rule.waitUntil(15_000) { rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    private fun clip() = (rule.activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip!!.getItemAt(0).text.toString()

    @Test fun aGiftFromTheGalleryToTheShareSheet() {
        start()
        shot("maker_form")
        rule.onNodeWithTag("mCoins").performScrollTo().performTextInput("99999999999999999999999")
        rule.onNodeWithTag("mPoints").performScrollTo().performTextInput("2500")
        rule.onNodeWithTag("mAddLevels").performScrollTo().performTextInput("3")
        assertEquals(Long.MAX_VALUE, GiftForm.pack.coins)
        // The gallery: two skins, a character's colors (the character comes along), a spell and upgrades.
        tap("mShelf_SKINS")
        rule.waitForIdle(); shot("maker_gallery")
        val skins = Skin.entries.filter { it in Pack.allGear }.take(2)
        for (k in skins.map { it.key } + "p5v1") { rule.onNodeWithTag("mGrid").performScrollToNode(hasTestTag("m_$k")); rule.onNodeWithTag("m_$k").performClick() }
        assertEquals(skins.map { it.key }.toSet() + "p5v1" + "p5", GiftForm.pack.items)
        tap("mTab_UPGRADES")
        tap("mLevels_p")
        rule.onNodeWithTag("m_up${Spell.FIREBALL.id}").performClick()
        shot("maker_upgrades")
        tap("mTab_SPELLS")
        rule.onNodeWithTag("mSearch").performTextInput(rewardNameOf(Spell.METEOR))
        rule.onNodeWithTag("m_spell${Spell.METEOR.id}").performClick()
        rule.onNodeWithTag("mGalleryDone").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("mMessage").performScrollTo().performTextInput("יום הולדת שמח!")
        rule.onNodeWithTag("mPlayer").performScrollTo().performTextInput("דני")
        tap("mDays_7")
        shot("maker_form_full")
        // The preview is the player's own screen, and gives nothing.
        tap("mShow")
        wait("giftOpening")
        rule.onNodeWithTag("giftSkip").performClick()
        wait("giftList"); shot("maker_preview")
        rule.onNodeWithTag("giftDone").performClick()
        rule.waitForIdle()
        // A pattern of it.
        rule.onNodeWithTag("mPatternName").performScrollTo().performTextInput("יום הולדת")
        tap("mPatternSave")

        // Signing asks for the code; a wrong one counts.
        tap("mCreate")
        rule.onNodeWithTag("mKey").performScrollTo().performTextInput("wrong")
        tap("mSign")
        wait("mNote")
        assertEquals(Extras.MAX_FAILS - 1, Extras.triesLeft()); assertTrue(GiftBook.made.value.isEmpty())
        rule.onNodeWithTag("mKey").performScrollTo().performTextReplacement(word)
        tap("mSign")
        wait("makerResult")
        shot("maker_result")
        val made = GiftBook.made.value.single()
        val body = Codes.open(made.text)!!
        assertEquals(Pack(coins = Long.MAX_VALUE, points = 2500, addLevels = 3, items = skins.map { it.key }.toSet() + "p5v1" + "p5", opened = setOf(Opened.spell(Spell.METEOR)), upgrades = mapOf(Spell.FIREBALL to 6), message = "יום הולדת שמח!"), body.pack)
        assertTrue(body.isFor("דני")); assertFalse(body.isFor("הארי"))
        assertEquals(java.time.LocalDate.now().plusDays(7), java.time.Instant.ofEpochMilli(body.expires - 1).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
        // The copied message opens as it is.
        tap("mCopy")
        assertEquals(made.text, Codes.PREFIX + clip().substringAfter(Codes.PREFIX).substringBefore("\n")); assertEquals(body.pack, Codes.open(clip())!!.pack)
        tap("mShare")
        val sent = shadowOf(rule.activity).nextStartedActivity ?: shadowOf(rule.activity.application).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, sent.action)
        @Suppress("DEPRECATION") val inner = sent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(body.pack, Codes.open(inner.getStringExtra(Intent.EXTRA_TEXT)!!)!!.pack)

        // The history, also after a restart; a copy of a gift is a new code, and the key is still open.
        rule.runOnUiThread { GiftBook.load(GiftBook.toJson()) }
        assertEquals(made, GiftBook.made.value.single()); assertEquals("יום הולדת", GiftBook.patterns.value.single().name)
        tap("mNew")
        assertTrue(GiftForm.pack.isEmpty)
        tap("mPattern_יום הולדת")
        assertEquals(made.pack, GiftForm.pack.copy(message = made.pack.message))
        tap("mBook")
        shot("maker_book")
        rule.onAllNodesWithTag("mDuplicate").onFirst().performSemanticsAction(SemanticsActions.OnClick); rule.waitForIdle()
        assertEquals("דני", GiftForm.player)
        tap("mCreate")
        rule.waitUntil(15_000) { GiftBook.made.value.size == 2 }
        val again = Codes.open(GiftBook.made.value.first().text)!!
        assertEquals(body.pack, again.pack); assertFalse(again.key == body.key)
        // The code itself was never written anywhere.
        assertFalse(rule.activity.getSharedPreferences("ux_state", Context.MODE_PRIVATE).all.values.any { "$it".contains(word) })
    }

    private fun rewardNameOf(s: Spell) = s.hebrewName

    @Test fun quickButtonsAndAShortWord() {
        start()
        tap("mCreate"); wait("mNote")
        tap("mAllSkins"); assertEquals(Pack.skins.items, GiftForm.pack.items)
        tap("mAllSpells"); assertEquals(Pack.spells.opened, GiftForm.pack.opened)
        tap("mEverything"); assertEquals(Pack.everything, GiftForm.pack)
        assertEquals(emptyList<String>(), Shelf.entries.filter { it.things.isEmpty() }.map { it.name })
        assertEquals("every shelf is full", emptyList<String>(), Shelf.entries.filter { it != Shelf.UPGRADES }.flatMap { s -> s.things.filter { !(it is com.spellcast.duel.remote.Reward.BossOpen && !it.boss.isMega) && !GiftForm.pack.has(it) } }.map { "$it" })
        assertEquals(Pack.everything, Shelf.entries.filter { it != Shelf.UPGRADES }.flatMap { it.things }.filter { it !is com.spellcast.duel.remote.Reward.BossOpen || it.boss.isMega }.fold(Pack()) { p, r -> p.with(r, true) })
        tap("mClear"); assertTrue(GiftForm.pack.isEmpty)

        rule.onNodeWithTag("mCoins").performScrollTo().performTextInput("9000000000")
        tap("mShort")
        rule.onNodeWithTag("mWord").performScrollTo().performTextInput("wizard 2026")
        // Without the published file nothing is made: the new file would erase it.
        tap("mCreate"); wait("mNote")
        assertTrue(GiftBook.made.value.isEmpty())
        val published = """{"messages": [{"id": "m1", "title": "שלום", "text": "עולם"}], "gifts": [{"salt": "00112233445566778899aabbccddeeff", "hash": "${Remote.giftHash("00112233445566778899aabbccddeeff", "OLD1")}", "coins": 50}], "minVersion": 3}"""
        Remote.http = { published }
        tap("mCreate")
        wait("makerResult"); shot("maker_short")
        tap("mCopyFile")
        val file = clip()
        assertFalse("the word isn't in the file", file.contains("WIZARD", ignoreCase = true))
        val c = RemoteConfig.parse(file)!!
        assertEquals(1, c.messages.size); assertEquals(3, c.minVersion); assertEquals(2, c.gifts.size)
        tap("mOpenSite")
        assertEquals(Remote.EDIT_URL, (shadowOf(rule.activity).nextStartedActivity ?: shadowOf(rule.activity.application).nextStartedActivity).dataString)

        // Published; a player who hasn't seen the new file yet types the word.
        Gifts.resetForTest(rule.activity)
        runBlocking {
            AppGraph.repo.clearForTest()
            Remote.http = { file }
            assertEquals(Gifts.Outcome.OK, Gifts.redeem(AppGraph.repo, "Wizard2026").outcome)
            assertEquals(Gifts.Outcome.OK, Gifts.redeem(AppGraph.repo, "old1").outcome)
            assertEquals(9_000_000_050, AppGraph.repo.savedProfile.first().goldCoins)
            AppGraph.repo.clearForTest()
        }
        assertTrue(Draft.text().contains("pack"))
    }
}
