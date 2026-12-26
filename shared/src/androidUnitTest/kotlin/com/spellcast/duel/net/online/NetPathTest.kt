package com.spellcast.duel.net.online

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spellcast.duel.net.LinkState
import com.spellcast.duel.net.NetMsg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Which way an online battle takes: straight, through the quickest broker, and back again when a way breaks. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NetPathTest {
    private val net = SimNet()
    private val f = NetBattle()
    private val got = ArrayList<NetMsg>()

    @After fun tearDown() { f.stop(); SimNet.uninstall() }

    private fun ways() = f.both.map { it.link.way.value }
    private fun direct() = ways().all { it?.direct == true }
    private fun server() = ways().all { it?.direct == false }
    private fun time(ms: Int) = repeat(ms / 20) { f.link() }

    /** A message sent now arrives within [ms]. */
    private fun arrives(what: String, ms: Long) {
        val n = 1000f + got.size
        f.b.link.listener = { got.add(it) }
        f.a.link.send(NetMsg.HpSync(n, 1f))
        val from = SystemClock.elapsedRealtime()
        while (SystemClock.elapsedRealtime() - from < ms && NetMsg.HpSync(n, 1f) !in got) f.link(10)
        assertTrue("$what: not after $ms ms", NetMsg.HpSync(n, 1f) in got)
    }

    private fun meet(direct: SimNet.Leg?, vararg legs: SimNet.Leg) {
        net.direct = direct
        legs.forEachIndexed { i, l -> net.broker("b$i", l) }
        net.install()
        f.meet()
    }

    @Test fun withoutADirectWayTheQuickestBrokerCarriesIt() {
        meet(null, SimNet.Leg(120), SimNet.Leg(30), SimNet.Leg(80))
        time(4000)
        assertEquals(listOf("b1", "b1"), ways().map { it!!.server })
        assertTrue("still looking for a direct way", ways().first()!!.trying)
        time(6000)
        assertFalse(ways().any { it!!.trying })
        arrives("through the near broker", 110)
        // The near one grows slow: the next one takes over.
        net.brokers[1].leg.ms = 300
        time(8000)
        assertEquals(listOf("b2", "b2"), ways().map { it!!.server })
        // And that one dies.
        net.brokers[2].cut(); net.brokers[2].down = true
        arrives("after a broker died", 2500)
        time(3000)
        assertEquals(listOf("b0", "b0"), ways().map { it!!.server })
        assertTrue(f.both.all { it.link.state.value is LinkState.Connected && it.link.starts.value == 1 })
    }

    @Test fun aDirectWayComesGoesAndComesBack() {
        meet(SimNet.Leg(20), SimNet.Leg(60))
        f.waitFor("direct") { direct() }
        arrives("straight", 40)
        // Another network in the middle of the battle: the old way is dead, and nobody says so.
        net.directCut = true
        arrives("at once, by the broker", 1500)
        time(3000)
        assertTrue("$" + ways(), server())
        net.directCut = false
        f.waitFor("direct again", 40_000) { direct() }
        arrives("straight again", 40)
        assertTrue(f.both.all { it.link.state.value is LinkState.Connected && it.link.starts.value == 1 })
    }

    @Test fun aDirectWayIsTriedAgainInTheBackground() {
        meet(SimNet.Leg(20), SimNet.Leg(60))
        net.directCut = true
        time(10_000)
        assertTrue(server())
        net.directCut = false
        f.waitFor("direct at the second or third try", 60_000) { direct() }
    }

    @Test fun theDirectWaySurvivesWithoutAnyBroker() {
        meet(SimNet.Leg(20), SimNet.Leg(60))
        f.waitFor("direct") { direct() }
        net.brokers[0].cut(); net.brokers[0].down = true
        time(20_000)
        assertTrue(direct())
        arrives("without a broker", 40)
        assertTrue(f.both.all { it.link.state.value is LinkState.Connected && it.link.starts.value == 1 })
    }
}
