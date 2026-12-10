package com.spellcast.duel

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onFirst
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** Clicks through every screen of the real app to catch runtime crashes. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class UiFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun waitText(text: String, timeoutMs: Long = 10_000) {
        println("STEP wait '$text' t=${System.currentTimeMillis() % 100000}")
        rule.waitUntil(timeoutMs) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun click(text: String) {
        waitText(text)
        println("STEP click '$text'")
        rule.onAllNodesWithText(text)[0].performClick()
        rule.waitForIdle()
    }

    private fun runFrames(seconds: Long) {
        repeat((seconds * 10).toInt()) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            rule.mainClock.advanceTimeBy(100)
        }
    }

    private fun shot(name: String) {
        try {
            rule.waitForIdle()
            val view = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bmp))
            val small = android.graphics.Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
            val dir = java.io.File("build/snapshots").apply { mkdirs() }
            java.io.FileOutputStream(java.io.File(dir, "ui_$name.png")).use { small.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        } catch (t: Throwable) {
            println("shot failed: $t")
        }
    }

    private fun back() {
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun clickThroughAllScreens() {
        // Splash -> first-time profile.
        waitText("צא להרפתקה!", 15_000)
        shot("profile_first")
        rule.onNode(hasText("שם הקוסם")).performTextReplacement("מרלין")
        click("צא להרפתקה!")

        // Menu.
        waitText("אימון")
        runFrames(1)
        shot("menu")

        // Training: the camera explanation appears; choose touch.
        click("אימון")
        if (rule.onAllNodesWithText("שחק עם מגע").fetchSemanticsNodes().isNotEmpty()) click("שחק עם מגע")
        runFrames(2)
        click("ברק")
        runFrames(1)
        shot("training")
        back()

        // Spellbook.
        click("ספר לחשים")
        waitText("כדור אש")
        shot("spellbook")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("ספר השילובים", substring = true))
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("גילית 0 מתוך 27"))
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("שילוב סודי"))
        shot("combo_book")
        back()

        // Settings.
        click("הגדרות")
        click("מגע")
        click("מצב דיבאג (FPS, השהיה)")
        click("בינונית")
        shot("settings")
        back()

        // Daily challenge: today's challenge, the streak and its rewards.
        click("אתגר יומי")
        waitText("פרסי רצף")
        runFrames(1)
        shot("daily")
        back()

        // Profile with stats.
        click("מרלין")
        waitText("סטטיסטיקות")
        shot("profile")
        click("שמור")

        // AI duel: countdown, a bit of fighting, pause, exit.
        click("קרב נגד מחשב")
        waitText("מורבק")
        shot("ai_select")
        // Arena picker: locked arenas say when they open; pick one and come back.
        click("החלף ›")
        waitText("בחירת זירה")
        runFrames(1)
        shot("arenas")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("נפתח ברמה 15", substring = true))
        click("🔒 נפתח ברמה 15")
        waitText("בחירת זירה")
        click("✓ הזירה שנבחרה")
        waitText("מורבק")
        click("מורבק")
        runFrames(8)
        shot("ai_duel")
        click("II")
        waitText("המשחק מושהה")
        shot("paused")
        click("המשך")
        runFrames(2)
        click("II")
        click("יציאה לתפריט")
        waitText("דו־קרב מקומי")

        // Campaign: map, a locked boss, the intro, a few seconds of the fight, pause, back to the map.
        click("מסע הקוסם")
        waitText("שוליית האש")
        runFrames(1)
        shot("campaign_map")
        click("???")
        click("שוליית האש")
        waitText("הילחם!")
        runFrames(1)
        shot("boss_intro")
        click("הילחם!")
        runFrames(8)
        shot("boss_fight")
        click("II")
        click("חזרה למפה")
        waitText("מסע הקוסם")
        // Progress is saved: beat a few bosses and the map opens up.
        kotlinx.coroutines.runBlocking {
            for (b in com.spellcast.duel.game.Boss.entries.take(5)) com.spellcast.duel.ui.AppGraph.repo.recordBossWin(b)
        }
        waitText("הדרקון הקדום")
        runFrames(1)
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("הדרקון הקדום"))
        shot("campaign_map_progress")
        click("הדרקון הקדום")
        waitText("הילחם!")
        runFrames(1)
        shot("boss_intro_dragon")
        back()
        kotlinx.coroutines.runBlocking { com.spellcast.duel.ui.AppGraph.repo.recordBossWin(com.spellcast.duel.game.Boss.DRAGON) }
        waitText("🐉 קוטל הדרקון 🐉")
        shot("campaign_done")
        back()
        waitText("דו־קרב מקומי")
        waitText("🐉 קוטל הדרקון")
        shot("menu_title")

        // Survival: the lobby, a few seconds of the first wave, pause and leave.
        click("הישרדות")
        waitText("התחל!")
        shot("survival_lobby")
        click("התחל!")
        runFrames(8)
        shot("survival")
        click("II")
        waitText("ההישרדות מושהית")
        click("סיום הריצה")
        waitText("התחל!")
        back()
        waitText("דו־קרב מקומי")

        // All 30 bosses beaten: Hard Mode and the Boss Rush open on the map.
        kotlinx.coroutines.runBlocking {
            for (b in com.spellcast.duel.game.Boss.entries) com.spellcast.duel.ui.AppGraph.repo.recordBossWin(b)
        }
        click("מסע הקוסם")
        waitText("⚔ קרב בוסים")
        runFrames(1)
        shot("campaign_complete")
        rule.onAllNodesWithText("💀 מצב קשה", substring = true)[0].performClick()
        rule.waitForIdle()
        click("שוליית האש")
        waitText("💀 הילחם במצב קשה")
        runFrames(1)
        shot("boss_intro_hard")
        back()
        click("⚔ קרב בוסים")
        runFrames(8)
        shot("boss_rush")
        click("II")
        waitText("קרב הבוסים מושהה")
        click("פרישה (הריצה תאבד)")
        waitText("⚔ קרב בוסים")
        back()
        waitText("דו־קרב מקומי")

        // Local duel: permission explanation first, then the lobby.
        click("דו־קרב מקומי")
        waitText("אשר הרשאות")
        shot("permissions")
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(
            Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.NEARBY_WIFI_DEVICES,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
        // Re-check happens on resume.
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        waitText("פתח זירה")
        shot("lobby")
        back()
        waitText("קרב נגד מחשב")
    }
}
