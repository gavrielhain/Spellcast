package com.spellcast.duel.net.online

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spellcast.duel.game.GameEvent
import com.spellcast.duel.game.Outcome
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Spell
import com.spellcast.duel.net.LinkState
import com.spellcast.duel.net.NetLog
import com.spellcast.duel.net.NetMsg
import com.spellcast.duel.net.NetStats
import com.spellcast.duel.net.online.NetBattle.Companion.avg
import com.spellcast.duel.net.online.NetBattle.Companion.p
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** Whole duels at a ping of 50, 150 and 300 ms, with jitter and lost packets: quick, equal on both sides, and fair. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NetFairTest {
    private val net = SimNet()
    private lateinit var f: NetBattle
    private val mixed = listOf(Spell.FIREBALL, Spell.LIGHTNING, Spell.SHIELD, Spell.ICE, Spell.VORTEX, Spell.FIREBALL, Spell.SHIELD, Spell.METEOR, Spell.HEAL)

    @After fun tearDown() { f.stop(); SimNet.uninstall() }

    private fun meet(ping: Int, loss: Int = 5, direct: Boolean = true, seed: Int = 3) {
        if (direct) net.direct = SimNet.Leg(ping / 2, ping / 6, loss)
        // Through a broker a round trip is four legs.
        net.broker("one", if (direct) SimNet.Leg(80, 20, loss) else SimNet.Leg(ping / 4, ping / 12, loss))
        net.install()
        f = NetBattle(seed, mixed)
        f.meet()
        if (direct) f.waitFor("direct") { f.both.all { it.link.way.value?.direct == true } }
    }

    private fun duel(ping: Int, direct: Boolean = true) {
        meet(ping, direct = direct, seed = ping)
        for (round in 1..2) {
            f.fight(150_000)
            f.assertAgreed("ping $ping round $round")
            if (round == 1) f.again()
        }
        val line = "ping $ping ${if (direct) "direct" else "server"}: shown avg ${f.shown().avg()} p95 ${f.shown().p(95)}, landing apart avg ${f.landings().map { kotlin.math.abs(it) }.avg()} p95 ${f.landings().map { kotlin.math.abs(it) }.p(95)}, median ${f.landings().map { kotlin.math.abs(it) }.p(50)}, corrected ${f.a.corrected + f.b.corrected} of ${f.a.cast.size + f.b.cast.size}"
        val apart = f.landings().map { kotlin.math.abs(it) }.sorted()
        File("build/net-fair.txt").appendText(line + "\n" + NetLog.lines().lastOrNull { " stats " in it } + "\n")
        assertTrue("both land it together: $line", apart.p(50) <= 32 && apart.avg() < 60)
    }

    @Test fun ping50() = duel(50)
    @Test fun ping150() = duel(150)
    @Test fun ping300() = duel(300)
    @Test fun server150() = duel(150, direct = false)
    @Test fun server300() = duel(300, direct = false)

    /** a's fireball at b, whose shield goes up [after] ms from the moment it lands on b's screen; how it ended for b, and for a. */
    private fun shieldAt(after: Long): Pair<Outcome?, Outcome?> {
        f.again(); f.toFight()
        val a = f.a.engine; val b = f.b.engine
        a.me.mana = 100f; b.me.mana = 100f
        var seenByA: Outcome? = null; var seenByB: Outcome? = null
        assertNull(a.castLocal(Spell.FIREBALL, true))
        assertTrue("my own cast shows in the same moment", a.events.any { it is GameEvent.Cast && it.side == Side.ME })
        val id = a.projectiles.last().id
        // The caster knows when it lands: both screens agree on that moment.
        var left = (a.projectiles.last().duration * 1000).toLong() + after
        var up = false
        repeat(300) {
            if (left <= 0 && !up) { up = true; b.castLocal(Spell.SHIELD, true) }
            left -= 10
            // Events are read here, before the frame clears them.
            for (p in f.both) p.watch = { e -> if (e is GameEvent.Impact && e.p.id == id) { if (p === f.a) seenByA = e.outcome else seenByB = e.outcome } }
            f.frame(10)
        }
        return seenByB to seenByA
    }

    @Test fun aShieldCountsByThePlayersOwnScreen() {
        meet(300, loss = 0)
        assertEquals("raised just in time", Outcome.BLOCK to Outcome.BLOCK, shieldAt(-60))
        assertEquals("raised a moment late, but it was shown late too", Outcome.BLOCK to Outcome.BLOCK, shieldAt(80))
        assertEquals("raised much too late", Outcome.HIT to Outcome.HIT, shieldAt(320))
        assertEquals(100f, f.b.engine.maxHpForTest(), 0f)
        assertTrue(f.both.all { it.jump < 4f })
    }

    @Test fun withAShortWayThereIsAlmostNoSecondChance() {
        meet(30, loss = 0)
        assertEquals(Outcome.BLOCK to Outcome.BLOCK, shieldAt(-60))
        assertEquals(Outcome.HIT to Outcome.HIT, shieldAt(80))
    }

    /** A message that was late from the last round must not count in the next one. */
    @Test fun aRematchStartsClean() {
        meet(300)
        for (i in 1..4) {
            f.toFight()
            f.fight(1500L + i * 250)
            f.a.engine.castLocal(Spell.FIREBALL, true); f.b.engine.castLocal(Spell.FIREBALL, true)
            f.fight(700)
            f.again()
        }
        f.fight(150_000)
        f.assertAgreed("after quick rematches")
    }

    /** The link hears of the next round while the engines are still at the end of the last one: that end is not the new one's. */
    @Test fun theNextRoundBeginsInTheMiddleOfAnEnding() {
        meet(60)
        repeat(6) {
            f.toFight()
            f.b.engine.me.hp = 0.5f; f.a.engine.me.mana = 100f
            f.a.engine.castLocal(Spell.FIREBALL, true)
            f.fight(4000)
            val n = f.a.link.starts.value + 1
            f.a.link.startDuel()
            // Slow screens: a second passes before they begin anew.
            repeat(60) { f.frame(20) }
            assertEquals(n, f.b.link.starts.value)
            for (p in f.both) p.engine.restart()
            f.toFight(); f.fight(400)
            assertTrue("round $n", f.both.all { it.engine.phase.value == Phase.FIGHT && it.engine.foe.hp > 50f })
        }
    }

    /** "It is over" of the last round comes late, after the next one began: that one goes on. */
    @Test fun theEndOfTheLastRoundDoesNotEndTheNext() {
        meet(60)
        f.toFight()
        val late = NetMsg.GameOver(true, f.b.link.round)
        f.again(); f.toFight()
        f.b.glue.receive(late)
        f.fight(500)
        assertTrue(f.both.all { it.engine.phase.value == Phase.FIGHT })
        f.fight(150_000)
        f.assertAgreed("the round after")
    }

    @Test fun anotherNetworkInTheMiddleAndTheDuelGoesOn() {
        meet(60)
        var stage = 0
        var paused = 0
        f.fight(150_000) { t ->
            if (stage == 0 && t > 8000) { stage = 1; net.directCut = true }
            if (stage == 1 && t > 14_000) { stage = 2; net.directCut = false }
            if (f.both.any { it.engine.paused }) paused++
        }
        assertEquals(2, stage)
        f.assertAgreed("after another network")
        assertTrue("it hardly stopped: $paused frames", paused < 60)
        assertTrue(f.both.all { it.link.starts.value == 1 })
    }

    @Test fun everythingGoneForAWhileThenTheSameDuelContinues() {
        meet(60)
        f.toFight()
        f.fight(6000)
        net.directCut = true; net.brokers[0].cut(); net.brokers[0].down = true
        repeat(300) { f.frame(20) }
        assertTrue("both wait", f.both.all { it.engine.paused })
        val hp = f.both.map { it.engine.me.hp }
        repeat(500) { f.frame(20) }
        assertEquals("nothing happens meanwhile", hp, f.both.map { it.engine.me.hp })
        net.directCut = false; net.brokers[0].down = false
        f.waitFor("back", 45_000) { f.both.all { it.link.state.value is LinkState.Connected && !it.engine.paused } }
        f.fight(150_000)
        f.assertAgreed("after a long cut")
        assertTrue(f.both.all { it.link.starts.value == 1 })
        assertEquals(Phase.OVER, f.a.engine.phase.value)
        NetStats.reset()
    }

    private fun com.spellcast.duel.game.DuelEngine.maxHpForTest() = me.maxHp
}
