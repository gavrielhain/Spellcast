package com.spellcast.duel.net.online

import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.GroupBridge
import com.spellcast.duel.game.GroupClient
import com.spellcast.duel.game.GroupHost
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.net.GroupMember
import com.spellcast.duel.net.GroupMode
import com.spellcast.duel.net.GroupMsg
import com.spellcast.duel.net.GroupSession
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Whole group battles over the internet, with a spectator: straight to the host or through a broker, on a network that loses packets. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NetGroupTest {
    private val net = SimNet()
    private val links = ArrayList<OnlineGroup>()
    private var sessions = listOf<GroupSession>()
    private var engines = listOf<DuelEngine>()
    private var still = false

    @After fun tearDown() { links.forEach { it.stop() }; shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1)); SimNet.uninstall() }

    private fun group() = OnlineGroup().also { links.add(it) }

    private fun step() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
        for (e in engines) if (!still) { e.update(0.016f); e.events.clear() }
        for (s in sessions) s.tick(0.016f)
    }

    /** Keys are made on another thread, in real time. */
    private fun waitFor(what: String, seconds: Int = 60, until: () -> Boolean) {
        val end = System.currentTimeMillis() + 20_000
        var t = 0
        while (!until() && t < seconds * 1000 && System.currentTimeMillis() < end) { step(); if (engines.isEmpty()) Thread.sleep(1); t += 16 }
        assertTrue(what, until())
    }

    private fun battle(mode: GroupMode, direct: SimNet.Leg?) {
        net.broker("one", SimNet.Leg(40, jitter = 10)); net.direct = direct; net.install()
        val h = group()
        val hs = h.host(GroupMember(0, "Host", 1, 2, 10))
        val names = listOf("Ann", "Ben", "Cid", "Watcher")
        val guests = names.map { n ->
            group().also { it.search(GroupMsg.Join(n, 1, 2, 10, 0, 0, 0, "", n == "Watcher", GroupHost.PROTOCOL_VERSION, "", "")); it.enter(hs.host!!.code) }
        }
        waitFor("everyone is in") { guests.all { it.session.value?.client?.members?.size == 5 } }
        sessions = listOf(hs) + guests.map { it.session.value!! }
        hs.hostAction { setMode(mode) }
        waitFor("the way to everyone is ${if (direct != null) "direct" else "known"}") {
            h.ways.value.size == 4 && (h.ways.value.values + guests.mapNotNull { it.ways.value[0] }).let { w -> w.size == 8 && w.all { it.direct == (direct != null) && it.ping >= 0 } }
        }
        val fighters = sessions.filter { !it.client.spectating }
        assertEquals(4, fighters.size)
        engines = fighters.map { s ->
            val bridge = GroupBridge(s.client)
            DuelEngine(Wizard("w${s.client.myId}", 0, 0, 20), Wizard("?", 0, 0, 1), bridge).also { bridge.attach(it); s.client.bridge = bridge }
        }
        hs.hostAction { start() }
        waitFor("it starts everywhere") { sessions.all { it.client.phase == GroupClient.Phase.FIGHT } }
        var t = 0
        var checked = 0
        while (t < 240_000 && sessions.any { it.client.over == null }) {
            step(); t += 16
            still = hs.client.over != null
            // Twice in the battle everyone holds fire, and every device must show the HP each player really has.
            if ((t / 16) % 1000 == 999 && !still) {
                val real = engines.map { maxOf(0f, it.me.hp) }
                for (s in sessions) for ((i, f) in fighters.withIndex()) assertEquals("HP of ${f.client.myId} on ${s.client.myId} after ${t / 1000} s", real[i], s.client.hp[f.client.myId], 1f)
                checked++
            }
            if (t > 4500 && (t / 16) % 1000 < 600 && t / 16 % 150 == 0) fighters.forEachIndexed { i, s ->
                if (engines[i].me.hp > 0f && s.client.alive(s.client.myId)) { engines[i].me.mana = 100f; engines[i].castLocal(if ((t / 2400 + i) % 3 == 0) Spell.METEOR else Spell.FIREBALL, true) }
            }
        }
        val overs = sessions.map { it.client.over }
        assertTrue("everybody saw the end after ${t / 1000} s", overs.all { it != null })
        assertEquals("one result for all", 1, overs.map { o -> Triple(o!!.winnerTeam, o.rows.map { it.id to it.place }, o.mvp) }.toSet().size)
        assertEquals((0..3).toSet(), overs[0]!!.rows.map { it.id }.toSet())
        assertEquals("the same bars at the end", 1, sessions.map { it.client.hp.toList() }.toSet().size)
        assertTrue("looked in the middle", checked > 0)
        println("$mode ${if (direct != null) "direct" else "server"}: ${t / 1000} s, HP ${hs.client.hp.toList()}, checked $checked")
        assertTrue(sessions.all { !it.client.hostLost })
    }

    @Test fun twoAgainstTwoStraight() = battle(GroupMode.TEAMS, SimNet.Leg(40, jitter = 15, lossPct = 5))
    @Test fun freeForAllStraight() = battle(GroupMode.FFA, SimNet.Leg(75, jitter = 25, lossPct = 5))
    @Test fun twoAgainstTwoThroughAServer() = battle(GroupMode.TEAMS, null)
    @Test fun freeForAllThroughAServer() = battle(GroupMode.FFA, null)
}
