package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spellcast.duel.diag.Bench
import com.spellcast.duel.diag.Draft
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Gate
import com.spellcast.duel.diag.SpellTune
import com.spellcast.duel.game.Spell
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteConfig
import org.json.JSONObject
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
class ExtrasToolsTest {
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
        Remote.setForTest(RemoteConfig.EMPTY)
        Extras.setDraft("{}")
    }

    @After
    fun tearDown() {
        Remote.preview(null)
        Remote.setForTest(RemoteConfig.EMPTY)
        Extras.gate = Gate.DEFAULT
        Extras.resetForTest(rule.activity)
    }

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test
    fun everyTabOpensItsPages() {
        open()
        var round by mutableStateOf(0)
        rule.setContent { SpellcastTheme { key(round) { DiagnosticsPanel(onBack = {}) } } }
        val pages = listOf<Triple<String, String?, String?>>(
            Triple("tab_player", "pStats", "sSave"),
            Triple("tab_create", "pBossMaker", "new_bosses"),
            Triple("tab_create", "pArenaMaker", "new_arenas"),
            Triple("tab_create", "pLookMaker", "new_looks"),
            Triple("tab_create", "pAchMaker", "new_achievements"),
            Triple("tab_create", "pSched", null),
            Triple("tab_create", "pThemes", null),
            Triple("tab_create", "pSwitches", null),
            Triple("tab_lab", "pSpellLab", "slTry"),
            Triple("tab_data", "pDash", "dashRing"),
            Triple("tab_data", "pCodes", "bcMake"),
            Triple("tab_data", "pExport", "exCopy"),
            Triple("tab_play", "pSandbox", "sbStart"),
            Triple("tab_play", "pAiVsAi", "avWatch"),
            Triple("tab_play", "pBossVsBoss", "bvSim"),
            Triple("tab_play", "pReplays", "rpRecord"),
            Triple("tab_live", null, "liveNote"),
            Triple("tab_lab", "pSound", "slPitch"),
            Triple("tab_lab", "pParticle", "plCanvas"),
            Triple("tab_lab", "pNet", "nlDelay"),
            Triple("tab_lab", "pPerf", "pfRun"),
        )
        for ((tab, page, probe) in pages) {
            round++
            rule.waitForIdle()
            click(tab)
            page?.let { click(it) }
            rule.onNodeWithTag("diagPanel").assertExists()
            probe?.let { t -> rule.waitUntil(5_000) { runCatching { rule.onNodeWithTag(t, useUnmergedTree = true).assertExists() }.isSuccess } }
        }
    }

    @Test
    fun aNewBossIsSavedToTheDraftAndPassesTheSharedCheck() {
        open()
        rule.setContent { SpellcastTheme { DiagnosticsPanel(onBack = {}) } }
        click("tab_create")
        click("pBossMaker")
        click("new_bosses")
        click("save_bosses")
        val parsed = Draft.parsed()
        assertNotNull(parsed)
        assertEquals(1, parsed!!.content.bosses.size)
        // Nothing reaches other phones: the draft is only local, and the live config is unchanged.
        assertTrue(Remote.now.content.bosses.isEmpty() || Remote.previewing)
        click("item_bosses")
        click("remove_bosses")
        assertEquals(0, Draft.parsed()!!.content.bosses.size)
    }

    @Test
    fun batchCodesAreUniqueHashedAndOpenTheirGift() {
        open()
        val codes = BatchCodes.make(4, "spr-ing")
        assertEquals(4, codes.toSet().size)
        assertTrue(codes.all { it.startsWith("SPRING") && it.length == 12 })
        val gifts = Draft.array("gifts")
        for (c in codes) gifts.put(BatchCodes.item(c, 150, 0, ""))
        Draft.put("gifts", gifts)
        val text = Draft.text()
        // Only hashes are written, never a plain code.
        assertTrue(codes.none { text.contains(it) })
        val cfg = RemoteConfig.parse(text)!!
        assertEquals(4, cfg.gifts.size)
        Remote.setForTest(cfg)
        assertEquals(150, Remote.findGift(codes[2].lowercase())?.coins)
        assertNull(Remote.findGift("SPRINGZZZZZZ"))
        // Rewards stay inside the shared limit.
        assertEquals(RemoteConfig.MAX_REWARD, BatchCodes.item("ABCDEF", 99_999, 0, "").getInt("coins"))
    }

    @Test
    fun exportAndImportBringBackTheToolSettings() {
        open()
        Extras.update { it.copy(dummy = true, startWave = 33) }
        Draft.put("news", JSONObject().put("version", "9.9"))
        Bench.setTune(Spell.FIREBALL, SpellTune(2f, 0.5f, 1f))
        val text = ToolsExport.export(tools = true, draft = true, bench = true)
        Extras.update { it.allOff().copy(startWave = 1) }
        Draft.reset()
        Bench.clearTunes()
        assertTrue(ToolsExport.import(text))
        assertTrue(Extras.cfg.value.dummy)
        assertEquals(33, Extras.cfg.value.startWave)
        assertEquals("9.9", Draft.json().optJSONObject("news")?.optString("version"))
        assertEquals(2f, Bench.tunes.value[Spell.FIREBALL]?.damage)
        // Anything else is refused and changes nothing.
        assertFalse(ToolsExport.import("not json"))
        assertFalse(ToolsExport.import("{\"tools\":{}}"))
        assertTrue(Extras.cfg.value.dummy)
    }

    @Test
    fun theSandboxOpensAWatchScreenWithItsControls() {
        open()
        var opened: Screen? = null
        rule.setContent { SpellcastTheme { DiagnosticsPanel(onBack = {}, open = { opened = it }) } }
        click("tab_play")
        click("pSandbox")
        click("sbStill")
        click("sbStart")
        val w = opened as Screen.Watch
        assertEquals(com.spellcast.duel.game.WatchKind.SANDBOX, w.setup.kind)
        assertTrue(w.setup.still)
    }

    @Test
    fun aWatchScreenRunsWithTheTunerAndDirector() {
        open()
        var screen by mutableStateOf<Screen>(Screen.Watch(com.spellcast.duel.game.WatchSetup(com.spellcast.duel.game.WatchKind.AI_VS_AI, seed = 3)))
        rule.setContent {
            SpellcastTheme {
                val s = screen as Screen.Watch
                key(s) { WatchScreen(com.spellcast.duel.data.Profile(created = true), s.setup, s.replay, onExit = {}) { a, r -> screen = Screen.Watch(a, r) } }
            }
        }
        rule.waitForIdle()
        assertTrue(Bench.tuning)
        click("wTuner")
        rule.onNodeWithTag("wTunerPanel").assertExists()
        click("wSpeed")
        click("wAuto")
        click("wHud")
    }

    @Test
    fun theNetworkLabDelaysAndDropsOnlyWhileOpen() {
        open()
        var sent = 0
        com.spellcast.duel.diag.NetShaper.send { sent++ }
        assertEquals("at zero nothing changes", 1, sent)
        Bench.setNet(com.spellcast.duel.diag.NetSim(delayMs = 300))
        com.spellcast.duel.diag.NetShaper.send { sent++ }
        assertEquals(1, sent)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(320, java.util.concurrent.TimeUnit.MILLISECONDS)
        assertEquals(2, sent)
        Bench.setNet(com.spellcast.duel.diag.NetSim(lossPct = 50))
        sent = 0
        repeat(400) { com.spellcast.duel.diag.NetShaper.send { sent++ } }
        assertTrue("about half arrive: $sent", sent in 120..280)
        // Limits hold, and a closed panel sends everything as usual.
        Bench.setNet(com.spellcast.duel.diag.NetSim(99_999, 99_999, 99))
        assertEquals(com.spellcast.duel.diag.NetSim(2000, 1000, 50), Bench.net.value)
        Extras.close()
        sent = 0
        com.spellcast.duel.diag.NetShaper.send { sent++ }
        assertEquals(1, sent)
    }

    @Test
    fun framesAreLoggedOnlyWhileOpenAndTheDrawingTestRuns() {
        com.spellcast.duel.diag.FrameLog.begin()
        com.spellcast.duel.diag.FrameLog.add(16f, 5f)
        assertNull(com.spellcast.duel.diag.FrameLog.summary())
        open()
        for (i in 0 until 9) com.spellcast.duel.diag.FrameLog.add(16f, 4f)
        com.spellcast.duel.diag.FrameLog.add(40f, 30f)
        val s = com.spellcast.duel.diag.FrameLog.summary()!!
        assertEquals(10, s.frames)
        assertEquals(40f, s.slowest)
        assertEquals(10, s.overPct)
        val r = PerfTest.run(frames = 12, w = 200, h = 300)
        assertTrue(r.particles > 0 && r.avgMs >= 0f)
    }

    @Test
    fun everyParticleKindBursts() {
        for (k in listOf(com.spellcast.duel.fx.PK.GLOW, com.spellcast.duel.fx.PK.SPARK, com.spellcast.duel.fx.PK.SMOKE, com.spellcast.duel.fx.PK.FIRE)) {
            val ps = com.spellcast.duel.fx.ParticleSystem(1000)
            labBurst(ps, k, 10f, 10f, 40, 300f, 12f, 500f, -1, -16776961)
            assertTrue("kind $k", ps.count > 0)
            ps.update(5f)
            assertEquals(0, ps.count)
        }
    }
}
