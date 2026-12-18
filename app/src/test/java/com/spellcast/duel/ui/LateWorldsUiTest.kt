package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Wizard
import kotlinx.coroutines.runBlocking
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
 * The screens around every boss from world 10 on: the map of each world (and its story card),
 * every boss's intro, a few seconds of the real fight screen, and the results after a win and a
 * loss. Collects every exception.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class LateWorldsUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private sealed class Show {
        data class Map(val chapter: Chapter) : Show()
        data class Story(val chapter: Chapter) : Show()
        data class Intro(val boss: Boss) : Show()
        data class Fight(val boss: Boss, val resume: String? = null) : Show()
        data class Results(val boss: Boss, val won: Boolean) : Show()
        object Nothing : Show()
    }

    private var show by mutableStateOf<Show>(Show.Nothing)
    private val late = Chapter.entries.filter { it.ordinal >= Chapter.CLOCKWORK.ordinal }

    private fun frames(seconds: Float) {
        repeat((seconds * 10).toInt()) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            rule.mainClock.advanceTimeBy(100)
        }
        rule.waitForIdle()
    }

    private fun step(crashes: MutableList<String>, what: String, s: Show, seconds: Float = 0.6f, then: () -> Unit = {}) {
        try {
            show = s
            frames(seconds)
            then()
        } catch (e: Throwable) {
            val at = e.stackTrace.filter { it.className.startsWith("com.spellcast") }.take(6).joinToString(" < ") { "${it.fileName}:${it.lineNumber} ${it.methodName}" }
            crashes += "$what: $e @ $at"
            e.printStackTrace()
            show = Show.Nothing
            runCatching { frames(0.2f) }
        }
    }

    /** A fight played for a while off screen and saved, as "save and exit" does. */
    private fun saveOf(b: Boss): String {
        val engine = DuelEngine(Wizard("A", 0, 0, 60), Wizard(b.hebrewName, b.robe, b.glow, 10))
        val brain = BossBrain(engine, b, BossDifficulty.NORMAL)
        repeat(30 * 15) { engine.me.hp = engine.me.maxHp; brain.update(1f / 30f); engine.update(1f / 30f) }
        engine.foe.hp = engine.foe.maxHp * 0.55f
        return com.spellcast.duel.game.FightSave.capture(engine, brain)
    }

    @Test
    fun lateWorldScreens() {
        AppGraph.init(rule.activity)
        com.spellcast.duel.diag.ErrorLog.resetForTest(rule.activity)
        val repo = AppGraph.repo
        runBlocking {
            repo.clearForTest()
            repo.writeRaw("campaign_progress", Boss.campaign.size)
        }
        rule.setContent {
            val p by repo.profile.collectAsState(initial = Profile(created = true))
            SpellcastTheme {
                // Each step is a fresh screen (as navigating to it is), not the last one recomposed.
                val s = show
                androidx.compose.runtime.key(s) { when (s) {
                    is Show.Map -> CampaignMapScreen(p, onBack = {}) { _, _ -> }
                    is Show.Story -> WorldStoryCard(s.chapter) {}
                    is Show.Intro -> BossIntroScreen(p, s.boss, onBack = {}) {}
                    is Show.Fight -> BossFightScreen(p, s.boss, BossDifficulty.NORMAL, onExit = {}, onRetryEasy = {}, resume = s.resume)
                    is Show.Results -> {
                        val engine = androidx.compose.runtime.remember(s) {
                            DuelEngine(Wizard(p.name, p.robeColor, p.glowColor, p.level, p.gear), Wizard(s.boss.hebrewName, s.boss.robe, s.boss.glow, 10))
                        }
                        val brain = androidx.compose.runtime.remember(s) { BossBrain(engine, s.boss, BossDifficulty.NORMAL) }
                        androidx.compose.runtime.LaunchedEffect(s) {
                            repeat(400) { if (engine.phase.value != Phase.FIGHT) engine.update(1f / 30f) }
                            engine.forceKnockout(if (s.won) Side.FOE else Side.ME)
                        }
                        BossResults(engine, brain, p, onRetry = {}, onRetryEasy = {}, onExit = {})
                    }
                    Show.Nothing -> Unit
                } }
            }
        }
        val crashes = ArrayList<String>()
        for (c in late) {
            step(crashes, "story ${c.name}", Show.Story(c))
            step(crashes, "map ${c.name}", Show.Map(c)) {
                // Open the world's tab (its name is on the tab and the banner).
                rule.onAllNodesWithText(c.hebrewName, substring = true)[0].performScrollTo().performClick()
                frames(0.5f)
            }
            for (b in c.bosses + c.mega) {
                step(crashes, "intro ${b.name}", Show.Intro(b))
                step(crashes, "fight ${b.name}", Show.Fight(b), seconds = 6f) {
                    // The fight screen is really up: crash reports can say where the fight was.
                    val where = com.spellcast.duel.diag.ErrorLog.fight?.invoke()
                    assertTrue("fight ${b.name} not running: $where", where != null && "boss=${b.name}" in where)
                }
                // "Save and exit", then resume from the save on a fresh screen.
                step(crashes, "resume ${b.name}", Show.Fight(b, resume = saveOf(b)), seconds = 4f) {
                    val where = com.spellcast.duel.diag.ErrorLog.fight?.invoke().orEmpty()
                    // It goes on from the save's health (some bosses heal a little meanwhile), not from full.
                    val hp = Regex("bossHp=(\\d+)/(\\d+)").find(where)?.groupValues
                    assertTrue("resume ${b.name}: $where", "boss=${b.name}" in where && hp != null && hp[1].toFloat() < hp[2].toFloat() * 0.75f)
                }
                step(crashes, "won ${b.name}", Show.Results(b, true), seconds = 1.5f)
                step(crashes, "lost ${b.name}", Show.Results(b, false), seconds = 1.5f)
            }
        }
        // Errors a fight caught and got past count too.
        val log = com.spellcast.duel.diag.ErrorLog
        if (log.written > 0) crashes += "logged ${log.written} errors, last:\n${log.lastEntry}"
        assertTrue("crashes:\n" + crashes.joinToString("\n"), crashes.isEmpty())
    }
}
