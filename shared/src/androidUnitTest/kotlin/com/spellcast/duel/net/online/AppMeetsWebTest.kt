package com.spellcast.duel.net.online

import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spellcast.duel.net.DuelLink
import com.spellcast.duel.net.LinkState
import com.spellcast.duel.net.NetMsg
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration

/**
 * The app's side of web/test/meet.js: a duel between the app's own code (socket, encryption,
 * protocol) and the real website in a browser, both ways round. Runs only when that script starts it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AppMeetsWebTest {
    private val port = System.getProperty("meet.port")
    private val dir = File(System.getProperty("meet.dir") ?: ".")

    private fun waitFor(what: String, seconds: Int = 90, until: () -> Boolean) {
        val end = System.currentTimeMillis() + seconds * 1000
        while (!until() && System.currentTimeMillis() < end) {
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
        }
        assertTrue(what, until())
    }

    private fun duel(name: String, enter: String?) {
        val link = OnlineDuel()
        val casts = ArrayList<NetMsg.Cast>()
        val hello = NetMsg.Hello(name, 1, 2, 30, DuelLink.PROTOCOL_VERSION, 3, 4, 5, "", "", NetMsg.FAIR_ON, appVersion = 1)
        if (enter == null) {
            link.open(hello)
            waitFor("the room is ready") { link.ready.value }
            File(dir, "app-code").writeText(link.code.value)
        } else link.enter(hello, enter)
        waitFor("connected to the website") { link.state.value is LinkState.Connected && link.starts.value == 1 }
        link.listener = { if (it is NetMsg.Cast) casts.add(it) }
        val began = System.currentTimeMillis()
        // After the countdown: a spell that the website must show.
        waitFor("countdown", 20) { System.currentTimeMillis() - began > 6000 }
        link.send(NetMsg.Cast(1, 0, NetMsg.NO_SPELL, link.stamp(), 0, link.round))
        waitFor("the spell drawn on the website arrives", 40) { casts.isNotEmpty() }
        File(dir, "$name-ok").writeText("${link.peer.value!!.name} cast ${casts.first().spellId}")
        val met = System.currentTimeMillis()
        waitFor("a moment for a picture", 20) { System.currentTimeMillis() - met > 3000 }
        link.stop()
        val left = System.currentTimeMillis()
        waitFor("goodbye", 20) { System.currentTimeMillis() - left > 1000 }
    }

    @Test fun theAppAndTheWebsiteFightBothWaysRound() {
        assumeTrue(port != null)
        Brokers.list = listOf(Broker("local", "ws://127.0.0.1:$port/"))
        try {
            duel("app-host", null)
            val code = File(dir, "web-code")
            waitFor("the website's code") { code.exists() && code.length() > 0 }
            duel("app-guest", code.readText())
        } finally {
            Brokers.list = Brokers.PUBLIC
        }
    }
}
