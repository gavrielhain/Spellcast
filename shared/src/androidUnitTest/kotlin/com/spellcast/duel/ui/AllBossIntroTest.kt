package com.spellcast.duel.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter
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
 * Opens the intro screen of every boss and mega boss of every world (normal and hard), its
 * bestiary page and every world's map, in three saves: a new one, one with the whole campaign
 * beaten but no mega boss (the intro then promises the mega boss's glow: the line that crashed from
 * world 10 on), and one with everything beaten. Collects every exception.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AllBossIntroTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private sealed class Show {
        data class Intro(val boss: Boss, val hard: Boolean) : Show()
        data class Bestiary(val boss: Boss) : Show()
        data class Map(val chapter: Chapter) : Show()
        object Nothing : Show()
    }

    private var show by mutableStateOf<Show>(Show.Nothing)

    private fun frames(seconds: Float) {
        repeat((seconds * 10).toInt()) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            rule.mainClock.advanceTimeBy(100)
        }
        rule.waitForIdle()
    }

    private fun step(crashes: MutableList<String>, what: String, s: Show, then: () -> Unit = {}) {
        try {
            show = s
            frames(0.3f)
            then()
        } catch (e: Throwable) {
            val at = e.stackTrace.filter { it.className.startsWith("com.spellcast") }.take(6).joinToString(" < ") { "${it.fileName}:${it.lineNumber} ${it.methodName}" }
            crashes += "$what: $e @ $at"
            show = Show.Nothing
            runCatching { frames(0.2f) }
        }
    }

    @Test
    fun everyBossIntroOpens() {
        AppGraph.init(rule.activity)
        com.spellcast.duel.diag.ErrorLog.resetForTest(rule.activity)
        val repo = AppGraph.repo
        rule.setContent {
            val p by repo.profile.collectAsState(initial = Profile(created = true))
            SpellcastTheme {
                val s = show
                androidx.compose.runtime.key(s) {
                    when (s) {
                        is Show.Intro -> BossIntroScreen(p, s.boss, s.hard, onBack = {}) {}
                        is Show.Bestiary -> BestiaryScreen(p, s.boss) {}
                        is Show.Map -> CampaignMapScreen(p, onBack = {}) { _, _ -> }
                        Show.Nothing -> Unit
                    }
                }
            }
        }
        val saves = listOf<Pair<String, suspend () -> Unit>>(
            "new save" to { repo.clearForTest() },
            "campaign beaten" to {
                repo.clearForTest()
                repo.writeRaw("campaign_progress", Boss.campaign.size)
                repo.writeRaw("hard_progress", Boss.campaign.size / 2)
            },
            "everything beaten" to {
                repo.clearForTest()
                repo.writeRaw("campaign_progress", Boss.campaign.size)
                repo.writeRaw("hard_progress", Boss.campaign.size)
                repo.writeRaw("boss_stars", Boss.entries.joinToString(",") { "${it.name}:3" })
            },
        )
        val crashes = ArrayList<String>()
        var opened = 0
        for ((name, write) in saves) {
            runBlocking { write() }
            frames(0.3f)
            for (c in Chapter.entries) {
                step(crashes, "$name: map ${c.name}", Show.Map(c))
                for (b in c.bosses + c.mega) {
                    step(crashes, "$name: intro ${b.name}", Show.Intro(b, false)) {
                        opened++
                        // Before its first defeat a mega boss's intro names the glow it gives.
                        if (name == "campaign beaten" && b.isMega) {
                            assertTrue("${b.name}: glow line", rule.onAllNodesWithTag("bossMegaGlow", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
                        }
                    }
                    if (!b.isMega) step(crashes, "$name: hard intro ${b.name}", Show.Intro(b, true))
                    if (name == "everything beaten") step(crashes, "$name: bestiary ${b.name}", Show.Bestiary(b))
                }
            }
        }
        val log = com.spellcast.duel.diag.ErrorLog
        if (log.written > 0) crashes += "logged ${log.written} errors, last:\n${log.lastEntry}"
        assertTrue("crashes:\n" + crashes.joinToString("\n"), crashes.isEmpty())
        assertTrue("every intro opened in every save ($opened)", opened == saves.size * Boss.entries.size)
    }
}
