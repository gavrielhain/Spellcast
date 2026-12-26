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
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.net.DuelGlue
import com.spellcast.duel.net.DuelLink
import com.spellcast.duel.net.LinkState
import com.spellcast.duel.net.NetMsg
import com.spellcast.duel.net.online.Friend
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
    private val friend = Friend("0123456789abcdef0123456789abcdef", "נועה", 1)
    private val profile = Profile(created = true, name = "גבריאל", friendCard = "f".repeat(32), friends = listOf(friend, Friend("a".repeat(32), "Merlin the Great", 1)))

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
        Screen.NetDuel -> NetDuelScreen(profile, onExit = { nav.home() })
        is Screen.Lobby -> LobbyScreen(profile, onBack = {}, onStart = { nav.push(Screen.NetDuel) }, near = s.near, code = s.code, invite = s.invite, onNear = { nav.replace(Screen.Lobby(near = it)) }, onCode = { nav.replace(nav.room(it)) })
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

    @Test fun theConnectionCheckIsOnlyAboutTheInternet() {
        val net = SimNet(); net.broker("one", SimNet.Leg(20)); net.install()
        show { Screens() }
        nav.push(Screen.Lobby()); pump(200)
        rule.onNodeWithTag("netCheck").performClick(); pump(200)
        waitFor("checked: " + com.spellcast.duel.net.NetLog.lines().takeLast(3)) { com.spellcast.duel.net.NetLog.lines().any { "check" in it && "internet" in it } }
        pump(300)
        shot("online_check")
        noNearby()
    }

    /** Room, battle, end and rematch through the real screens: the player is never asked for anything. */
    @Test fun aWholeOnlineDuelNeedsOnlyTheInternet() {
        val net = SimNet(); net.broker("one", SimNet.Leg(20)); net.direct = SimNet.Leg(20); net.install()
        show { Screens() }
        nav.push(Screen.Lobby()); pump(200)
        rule.onNodeWithTag("openArena").performClick(); pump(100)
        val mine = AppGraph.duelLink(rule.activity) as OnlineDuel
        waitFor("the room is open") { mine.ready.value }
        val pal = OnlineDuel()
        try {
            pal.enter(NetMsg.Hello("Morgana", 3, 1, 20, DuelLink.PROTOCOL_VERSION, extras = Friend.wire("b".repeat(32))), mine.code.value)
            waitFor("the battle opened") { nav.current == Screen.NetDuel && pal.starts.value == 1 }
            val glue = DuelGlue(pal)
            val foe = DuelEngine(Wizard("Morgana", 0, 0, 30), Wizard("me", 0, 0, 30), glue).also { glue.engine = it }
            var rematch = false
            pal.listener = { if (!glue.receive(it) && it is NetMsg.Rematch) rematch = true }
            pal.inDuel = true
            fun play(ms: Long, until: () -> Boolean) { var t = 0L; while (t < ms && !until()) { pump(96); repeat(6) { foe.update(0.016f) }; foe.events.clear(); t += 96
                if (foe.phase.value == Phase.FIGHT) { foe.me.mana = 100f; foe.castLocal(if (t / 960 % 2 == 0L) Spell.FIREBALL else Spell.METEOR, true) } } }
            play(8000) { false }
            rule.onNodeWithTag("netWay").assertExists()
            assertTrue("directly", mine.way.value!!.direct)
            shot("online_battle")
            play(90_000) { foe.phase.value == Phase.OVER }
            assertEquals(Side.ME, foe.winner.value)
            play(3000) { false }
            shot("online_over")
            pal.send(NetMsg.Rematch); pump(500)
            rule.onNodeWithTag("rematch").performClick()
            waitFor("another round") { rematch && pal.starts.value == 2 }
            foe.restart(); play(6000) { false }
            assertEquals(Phase.FIGHT, foe.phase.value)
            assertTrue(mine.state.value is LinkState.Connected)
            noNearby()
        } finally { pal.stop() }
    }
}
