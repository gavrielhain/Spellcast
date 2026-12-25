package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.spellcast.duel.data.Progression
import com.spellcast.duel.data.SaveDump
import com.spellcast.duel.data.everythingOpen
import com.spellcast.duel.diag.ErrorLog
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Gate
import com.spellcast.duel.diag.SaveKeep
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Gear
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ExtrasPanelTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val testGate = Gate(
        ByteArray(16) { (16 + it).toByte() },
        Gate.hex("1520ee7da30bbf7b38b727ec4c8d54334adc792d6687ea8be00f6264c68e462c"),
        ByteArray(16) { it.toByte() },
        Gate.hex("4e0631143aa57660396acce6cd19174630e94e66d7376ffbcc8c2ef6f1822a59"),
        1000,
    )

    private fun open() {
        AppGraph.init(rule.activity)
        Extras.resetForTest(rule.activity)
        Extras.gate = testGate
        assertEquals(Extras.Result.OPENED, Extras.tryCode("test-code-42"))
    }

    @After
    fun tearDown() {
        Extras.gate = Gate.DEFAULT
        Extras.resetForTest(rule.activity)
    }

    @Test
    fun switchesTurnToolsOnAndTheFriendsSwitchIsPerTool() {
        open()
        rule.setContent { SpellcastTheme { DiagnosticsPanel(onBack = {}) } }
        rule.onNodeWithTag("tNoHp").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(Extras.live.noHpLoss.on)
        assertFalse(Extras.live.noHpLoss.shared)
        rule.onNodeWithTag("tNoHpShared").performScrollTo().performClick()
        rule.onNodeWithTag("tDummy").performScrollTo().performClick()
        rule.onNodeWithTag("tWave_pp").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(Extras.live.noHpLoss.shared)
        assertTrue(Extras.live.dummy)
        assertEquals(11, Extras.live.startWave)
        rule.onNodeWithTag("diagAllOff").performScrollTo().performClick()
        rule.waitForIdle()
        assertFalse(Extras.cfg.value.anyOn)
    }

    @Test
    fun statsAreWrittenToTheSave() {
        open()
        val repo = AppGraph.repo
        runBlocking { repo.clearForTest() }
        rule.setContent { SpellcastTheme { DiagnosticsPanel(onBack = {}) } }
        rule.onNodeWithTag("pStats").performScrollTo().performClick()
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithTag("sCoins").assertExists() }.isSuccess }
        rule.onNodeWithTag("sCoins").performScrollTo().performTextReplacement("1234")
        rule.onNodeWithTag("sLevel_pp").performScrollTo().performClick()
        rule.onNodeWithTag("sSave").performScrollTo().performClick()
        rule.waitUntil(5_000) { runBlocking { repo.savedProfile.first().goldCoins } == 1234L }
        val p = runBlocking { repo.savedProfile.first() }
        assertEquals(11, p.level)
    }

    @Test
    fun theOpenViewNeverReachesTheSave() {
        open()
        val repo = AppGraph.repo
        runBlocking { repo.clearForTest() }
        Extras.update { it.copy(allOpen = com.spellcast.duel.diag.Tool(on = true)) }
        val shown = runBlocking { repo.profile.first() }
        assertEquals(Progression.MAX_LEVEL, shown.level)
        assertTrue(Boss.entries.all { shown.bossDefeated(it) })
        assertTrue(Gear.all.all { shown.gearUnlocked(it) })
        val saved = runBlocking { repo.savedProfile.first() }
        assertEquals(1, saved.level)
        Extras.update { it.copy(allOpen = com.spellcast.duel.diag.Tool()) }
        assertEquals(1, runBlocking { repo.profile.first() }.level)
        // The view is a pure function of the profile.
        assertEquals(saved.everythingOpen(), saved.everythingOpen())
    }

    @Test
    fun backupsRestoreTheSaveExactly() {
        AppGraph.init(rule.activity)
        val repo = AppGraph.repo
        runBlocking {
            repo.clearForTest()
            repo.setStats(xp = 5000, magicPoints = 77, goldCoins = 12)
            val dump = repo.exportSave()
            assertNotNull(SaveDump.read(dump))
            assertNull(SaveDump.read("{\"v\":2}"))
            assertNull(SaveDump.read("hello"))
            repo.resetSave()
            assertEquals(0, repo.savedProfile.first().goldCoins)
            assertTrue(repo.importSave(dump))
            val p = repo.savedProfile.first()
            assertEquals(5000, p.xp); assertEquals(77, p.magicPoints); assertEquals(12, p.goldCoins)
            assertFalse(repo.importSave("{broken"))
            assertEquals(12, repo.savedProfile.first().goldCoins)
        }
        val ctx = rule.activity
        SaveKeep.list(ctx).forEach { SaveKeep.delete(it) }
        repeat(SaveKeep.MAX + 3) { SaveKeep.add(ctx, "{\"v\":1,\"d\":{}}", 1000L + it) }
        val copies = SaveKeep.list(ctx)
        assertEquals(SaveKeep.MAX, copies.size)
        assertEquals(1000L + SaveKeep.MAX + 2, copies.first().time)
    }

    @Test
    fun errorsAreLoggedAndCleared() {
        AppGraph.init(rule.activity)
        ErrorLog.clear()
        ErrorLog.note("test", IllegalStateException("boom"))
        assertTrue(ErrorLog.text().contains("IllegalStateException: boom"))
        ErrorLog.clear()
        assertEquals("", ErrorLog.text())
    }
    @Test
    fun theEditorWritesAFileThatReadsTheSameAndHashesNewCodes() {
        val json = """{"messages":[{"id":"m1","title":{"he":"שלום","en":"Hi"},"text":"x","style":"gold","start":"2026-12-20","end":"2026-12-30"}],
            "events":[{"id":"e1","type":"shop_sale","sale":40},{"id":"e2","type":"featured_boss","boss":"DRAGON","end":"2027-01-01T20:00"}],
            "weekly":{"id":"w1","boss":"DRAGON","difficulty":"hard","coins":300},
            "balance":{"spellDamage":{"FIREBALL":1.1}},"minVersion":12,"featuredSkin":"SAKURA_MYSTIC"}"""
        val draft = com.spellcast.duel.ui.ConfigDraft.from(json)
        val again = com.spellcast.duel.remote.RemoteConfig.parse(draft.toJson())
        assertEquals(com.spellcast.duel.remote.RemoteConfig.parse(json), again)
        // A new code: only salt and hash reach the file, and the code opens it.
        val g = com.spellcast.duel.ui.GiftDraft(coins = 50, code = "HELLO42")
        g.salt = com.spellcast.duel.ui.ConfigDraft.newSalt()
        g.hash = com.spellcast.duel.remote.Remote.giftHash(g.salt, g.code)
        draft.gifts.add(g)
        val text = draft.toJson()
        assertFalse(text.contains("HELLO42"))
        com.spellcast.duel.remote.Remote.setForTest(com.spellcast.duel.remote.RemoteConfig.parse(text)!!)
        assertNotNull(com.spellcast.duel.remote.Remote.findGift("hello42"))
        com.spellcast.duel.remote.Remote.setForTest(com.spellcast.duel.remote.RemoteConfig.EMPTY)
    }

    @Test
    fun theEditorPreviewsAMessage() {
        open()
        rule.setContent { SpellcastTheme { DiagnosticsPanel(onBack = {}) } }
        rule.onNodeWithTag("tab_create").performScrollTo().performClick()
        rule.onNodeWithTag("pEditor").performScrollTo().performClick()
        rule.onNodeWithTag("eAddMsg").performScrollTo().performClick()
        rule.onNodeWithTag("ePreview").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("eNote").assertExists()
    }

    @Test
    fun whatsNewTextAndMessage() {
        val lines = listOf(
            NewsText.Line(NewsText.Kind.NEW, "סקינים חדשים", "New skins"),
            NewsText.Line(NewsText.Kind.FIX, "תיקון בהישרדות", ""),
        )
        val text = NewsText.build("1.0.80", lines)
        // Hebrew first (both lines), then English (only the line that has English).
        assertTrue(text.startsWith("עדכון 1.0.80"))
        assertTrue(text.contains("✨ חדש: סקינים חדשים") && text.contains("🐞 תיקון: תיקון בהישרדות"))
        assertTrue(text.indexOf("Update 1.0.80") > text.indexOf("תיקון בהישרדות"))
        assertTrue(text.contains("✨ New: New skins") && !text.contains("Fixed:"))
        assertEquals("", NewsText.build("1", listOf(NewsText.Line(NewsText.Kind.NEW, " ", ""))))
        val m = NewsText.message("1.0.80", lines)
        assertEquals("news-1080", m.id)
        assertTrue(m.titleHe.contains("1.0.80") && m.textEn == "✨ New skins")
        // Kept between visits.
        NewsText.save(rule.activity, "1.0.80", lines)
        assertEquals("1.0.80" to lines, NewsText.load(rule.activity))
        rule.activity.getSharedPreferences("ux_news", 0).edit().clear().commit()
    }

    @Test
    fun whatsNewGoesToTheSharedSettings() {
        open()
        NewsText.save(rule.activity, "1.0.81", listOf(NewsText.Line(NewsText.Kind.BETTER, "מהיר יותר", "Faster")))
        var page by mutableStateOf(0)
        rule.setContent { SpellcastTheme { key(page) { DiagnosticsPanel(onBack = {}) } } }
        rule.onNodeWithTag("tab_create").performScrollTo().performClick()
        rule.onNodeWithTag("pNews").performScrollTo().performClick()
        rule.onNodeWithTag("nText").assertExists()
        rule.onNodeWithTag("nToCfg").performScrollTo().performClick()
        assertEquals("news-1081", NewsText.handoff?.id)
        page = 1
        rule.waitForIdle()
        rule.onNodeWithTag("tab_create").performScrollTo().performClick()
        rule.onNodeWithTag("pEditor").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(null, NewsText.handoff)
        rule.onNodeWithTag("ePreview").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("eNote").assertExists()
        rule.activity.getSharedPreferences("ux_news", 0).edit().clear().commit()
    }
}
