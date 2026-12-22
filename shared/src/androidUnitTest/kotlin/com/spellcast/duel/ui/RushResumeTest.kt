package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.FightSave
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.RushMode
import com.spellcast.duel.game.RushSave
import com.spellcast.duel.game.Wizard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/**
 * The Boss Rush screen resumes a saved run (in the middle of a fight and between two fights), keeps
 * it again with "שמור ויצא", ends it with "פרוש", and the map offers "המשך ריצה" and warns before a
 * new run would delete the saved one. Each mode has its own slot, apart from the single fight's.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class RushResumeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val bosses = Boss.campaign.take(6)
    private var resume by mutableStateOf<String?>(null)
    private var screen by mutableStateOf(0)
    private var exits = 0

    private fun frames(seconds: Float) {
        repeat((seconds * 10).toInt()) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            rule.mainClock.advanceTimeBy(100)
        }
        rule.waitForIdle()
    }

    private fun fightInfo() = com.spellcast.duel.diag.ErrorLog.fight?.invoke().orEmpty()
    private fun num(info: String, key: String) = Regex("$key=(\\d+)").find(info)?.groupValues?.get(1)?.toInt() ?: -1

    /** A run's fight played for a while off screen and saved, as the pause's "שמור ויצא" does. */
    private fun midFightSave(index: Int, hp: Float, time: Float): Pair<String, Float> {
        val b = bosses[index]
        val engine = DuelEngine(Wizard("A", 0, 0, 20), Wizard(b.hebrewName, b.robe, b.glow, 10)).also { it.me.hp = hp }
        val brain = BossBrain(engine, b, BossDifficulty.RUSH)
        repeat(30 * 12) { engine.me.hp = maxOf(engine.me.hp, 40f); brain.update(1f / 30f); engine.update(1f / 30f) }
        engine.foe.hp = engine.foe.maxHp * 0.5f
        assertEquals(Phase.FIGHT, engine.phase.value)
        val json = RushSave.capture(RushSave.State(RushMode.FULL, bosses, index, hp, time, FightSave.capture(engine, brain)))
        return json to brain.fightTime
    }

    private fun setUp() {
        AppGraph.init(rule.activity)
        runBlocking {
            AppGraph.repo.clearForTest()
            AppGraph.repo.writeRaw("campaign_progress", Boss.campaign.size)
            AppGraph.repo.markStoriesSeen(listOf(StoryKeys.PROLOGUE) + Chapter.entries.map { StoryKeys.of(it) })
        }
    }

    private fun profile() = runBlocking { AppGraph.repo.profile.first() }

    private fun pauseAndSave() {
        rule.onNodeWithText("II").performClick()
        frames(0.3f)
        rule.onNodeWithTag("rushPause").assertExists()
        rule.onNodeWithTag("rushSaveExit").performClick()
        rule.waitUntil(5_000) { frames(0.1f); exits > 0 }
        frames(0.3f)
    }

    @Test
    fun resumeMidFightAndBetweenFights() {
        setUp()
        val repo = AppGraph.repo
        rule.setContent {
            val p by repo.profile.collectAsState(initial = Profile(created = true))
            SpellcastTheme {
                androidx.compose.runtime.key(screen) {
                    resume?.let { BossRushScreen(p, short = false, onExit = { exits++; resume = null }, resume = it) }
                }
            }
        }

        // 1. In the middle of the fight against boss 3 of 6, 150 s on the clock before it.
        val (mid, fightTime) = midFightSave(2, 72f, 150f)
        resume = mid; screen++
        frames(1f)
        var info = fightInfo()
        assertTrue(info, "rush=full at=3/6 boss=${bosses[2].name} " in info)
        // The boss's HP is the saved one, not full; the clock goes on from the saved time.
        val hp = Regex("bossHp=(\\d+)/(\\d+)").find(info)!!.groupValues
        assertTrue(info, hp[1].toInt() * 2 <= hp[2].toInt() + 2)
        assertEquals(info, (150 + fightTime).toInt(), num(info, "time"))
        frames(6f)
        info = fightInfo()
        assertTrue(info, num(info, "time") > (150 + fightTime).toInt())
        pauseAndSave()
        val kept = profile().rushSaves[RushMode.FULL]
        assertNotNull(kept)
        kept!!
        assertEquals(3, kept.bossNumber)
        assertEquals(6, kept.total)
        assertTrue(kept.midFight)
        assertTrue("${kept.seconds}", kept.seconds in (150 + fightTime).toInt() + 1..(150 + fightTime).toInt() + 8)
        // While the run is saved its clock stands still.
        frames(3f)
        assertEquals(kept.seconds, profile().rushSaves[RushMode.FULL]!!.seconds)

        // 2. Saved between two fights: the run goes on with boss 4, with the carried HP.
        exits = 0
        val between = RushSave.capture(RushSave.State(RushMode.FULL, bosses, 3, 64f, 200f, null))
        runBlocking { repo.clearRushSave(RushMode.FULL) }
        resume = between; screen++
        frames(1f)
        info = fightInfo()
        assertTrue(info, "at=4/6 boss=${bosses[3].name} " in info && num(info, "playerHp") == 64 && num(info, "time") == 200)
        pauseAndSave()
        val kept2 = profile().rushSaves[RushMode.FULL]!!
        assertEquals(4, kept2.bossNumber)
        assertTrue(kept2.seconds in 200..203)

        // 3. "פרוש": the run ends, its slot is empty, and the bosses beaten count.
        exits = 0
        val before = profile()
        val json = runBlocking { repo.takeRushSave(RushMode.FULL) }
        resume = json; screen++
        frames(1f)
        rule.onNodeWithText("II").performClick()
        frames(0.3f)
        rule.onNodeWithTag("rushGiveUp").performClick()
        rule.waitUntil(5_000) { frames(0.1f); exits > 0 }
        // The run's record and its XP (written one after the other).
        rule.waitUntil(5_000) { frames(0.1f); profile().let { it.rushBest >= 3 && (it.xp != before.xp || it.level > before.level) } }
        assertNull(profile().rushSaves[RushMode.FULL])
    }

    @Test
    fun slotsAreSeparateAndTheMapWarnsBeforeOverwriting() {
        setUp()
        val repo = AppGraph.repo
        val full = RushSave.capture(RushSave.State(RushMode.FULL, bosses, 2, 80f, 95f, null))
        val short = RushSave.capture(RushSave.State(RushMode.SHORT, Boss.finals.take(4), 1, 90f, 40f, null))
        val b = Boss.campaign[3]
        val single = DuelEngine(Wizard("A", 0, 0, 10), Wizard(b.hebrewName, b.robe, b.glow, 10)).let { FightSave.capture(it, BossBrain(it, b, BossDifficulty.NORMAL)) }
        runBlocking {
            repo.saveRush(RushMode.FULL, full)
            repo.saveRush(RushMode.SHORT, short)
            repo.saveFight(single)
        }
        var p = profile()
        assertEquals(setOf(RushMode.FULL, RushMode.SHORT), p.rushSaves.keys)
        assertNotNull(p.savedFight)
        assertEquals(3, p.rushSaves[RushMode.FULL]!!.bossNumber)
        assertEquals(2, p.rushSaves[RushMode.SHORT]!!.bossNumber)
        // Taking one slot leaves the others alone.
        assertEquals(short, runBlocking { repo.takeRushSave(RushMode.SHORT) })
        p = profile()
        assertEquals(setOf(RushMode.FULL), p.rushSaves.keys)
        assertNotNull(p.savedFight)

        val started = ArrayList<Boolean>()
        val continued = ArrayList<RushMode>()
        rule.setContent {
            val pr by repo.profile.collectAsState(initial = Profile(created = true))
            SpellcastTheme {
                CampaignMapScreen(pr, onBack = {}, onRush = { started += it }, onContinueRush = { continued += it }) { _, _ -> }
            }
        }
        frames(1f)
        rule.onNodeWithTag("savedRun_full").assertExists()
        assertEquals(0, rule.onAllNodesWithTag("savedRun_short").fetchSemanticsNodes().size)
        rule.onNodeWithTag("continueRun_full").performScrollTo().performClick()
        assertEquals(listOf(RushMode.FULL), continued)
        // No saved short run: it just starts.
        rule.onNodeWithTag("shortRush").performScrollTo().performClick()
        frames(0.3f)
        assertEquals(listOf(true), started)
        // A saved full run: ask first. "Cancel" keeps it...
        rule.onNodeWithTag("fullRush").performScrollTo().performClick()
        frames(0.3f)
        rule.onNodeWithTag("rushOverwrite").assertExists()
        rule.onNodeWithTag("rushOverwriteNo").performClick()
        frames(0.3f)
        assertEquals(0, rule.onAllNodesWithTag("rushOverwrite").fetchSemanticsNodes().size)
        assertNotNull(profile().rushSaves[RushMode.FULL])
        assertEquals(listOf(true), started)
        // ...and "delete it and start" drops it and starts a new run.
        rule.onNodeWithTag("fullRush").performScrollTo().performClick()
        frames(0.3f)
        rule.onNodeWithTag("rushOverwriteYes").performClick()
        rule.waitUntil(5_000) { frames(0.1f); started.size == 2 }
        assertEquals(listOf(true, false), started)
        assertNull(profile().rushSaves[RushMode.FULL])
        assertNotNull(profile().savedFight)
    }
}
