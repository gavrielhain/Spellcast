package com.spellcast.duel.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.spellcast.duel.data.Profile
import com.spellcast.duel.net.Links
import com.spellcast.duel.net.online.OnlineDuel
import com.spellcast.duel.net.online.SimNet
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The multiplayer menu and the online screens: online first, and nothing of Nearby near them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1500dp-hdpi")
class OnlineScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val nav = Navigator(Screen.Menu)
    private val profile = Profile(created = true, name = "גבריאל")

    @After fun tearDown() { AppGraph.online = true; AppGraph.leaveGroup(); AppGraph.duelLink(rule.activity).stop(); pump(1000); SimNet.uninstall() }

    private fun pump(ms: Long) { var t = 0L; while (t < ms) { rule.mainClock.advanceTimeBy(96); shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(96)); t += 96 } }
    private fun waitFor(what: String, until: () -> Boolean) {
        val end = System.currentTimeMillis() + 25_000
        while (!until() && System.currentTimeMillis() < end) pump(48)
        assertTrue(what, until())
    }

    private fun shot(name: String) {
        pump(600)
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File("build/snapshots").mkdirs()
        java.io.FileOutputStream(File("build/snapshots/$name.png")).use { Bitmap.createScaledBitmap(bmp, bmp.width * 2 / 3, bmp.height * 2 / 3, true).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(content: @Composable () -> Unit) {
        AppGraph.init(rule.activity)
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { SpellcastTheme { content() } } }
    }

    @Composable private fun Screens() = when (val s = nav.current) {
        is Screen.Lobby -> LobbyScreen(profile, onBack = {}, onStart = { nav.push(Screen.NetDuel) }, near = s.near, code = s.code, onNear = { nav.replace(Screen.Lobby(near = it)) }, onCode = { nav.replace(nav.room(it)) })
        is Screen.GroupLobby -> GroupLobbyScreen(profile, {}, {}, {}, near = s.near, code = s.code, watch = s.watch, onNear = { nav.replace(Screen.GroupLobby(near = it)) }, onCode = { nav.replace(nav.room(it)) })
        else -> HubScreen(HubKind.MULTI, profile, nav)
    }

    private fun nearby() = listOf("duel", "group").map { f -> Links::class.java.getDeclaredField(f).run { isAccessible = true; get(Links) } }
    private val before = nearby()

    private fun noNearby() {
        assertEquals("Nearby was started", before, nearby())
        assertNull("a permission was asked for", shadowOf(rule.activity).lastRequestedPermission)
    }

    @Test fun onlineComesFirstAndLeavesNearbyAlone() {
        val net = SimNet(); net.broker("one", SimNet.Leg(20)); net.install()
        show { Screens() }
        rule.onNodeWithTag("wayFar").assertIsDisplayed()
        rule.onNodeWithTag("farDuel").assertIsDisplayed()
        assertTrue(rule.onNodeWithTag("farDuel").fetchSemanticsNode().positionInRoot.y < rule.onNodeWithTag("nearDuel").fetchSemanticsNode().positionInRoot.y)
        shot("online_menu")
        rule.onNodeWithTag("farDuel").performClick(); pump(200)
        assertEquals(Screen.Lobby(), nav.current)
        shot("online_lobby")
        rule.onNodeWithTag("openArena").performClick(); pump(100)
        waitFor("the room is open") { (AppGraph.duelLink(rule.activity) as OnlineDuel).ready.value }
        shot("online_room")
        noNearby()
    }

    @Test fun withoutInternetItSaysSoAndOffersNearby() {
        val net = SimNet(); net.broker("one", SimNet.Leg(20)).down = true; net.install()
        show { Screens() }
        nav.push(Screen.Lobby()); pump(200)
        rule.onNodeWithTag("openArena").performClick(); pump(100)
        waitFor("trouble") { (AppGraph.duelLink(rule.activity) as OnlineDuel).trouble.value }
        pump(300)
        rule.onNodeWithTag("goNear").assertExists()
        shot("online_no_net")
        noNearby()
        rule.onNodeWithTag("goNear").performClick(); pump(200)
        assertEquals(Screen.Lobby(near = true), nav.current)
        assertFalse(AppGraph.online)
        shot("near_gate")
        // The explanation comes first; Android is asked only after "allow".
        noNearby()
    }
}
