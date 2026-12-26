package com.spellcast.duel.net

import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.DuelNet
import com.spellcast.duel.game.Outcome
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Wizard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The handshake fields and the host's snapshots, which repair whatever plain messages lose. */
class NetReliabilityTest {
    private fun wizard(name: String) = Wizard(name, 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 30)

    @Test fun helloCarriesTheBuildNumber() {
        val h = NetMsg.Hello("מיה", 1, 2, 30, NearbyDuel.PROTOCOL_VERSION, 3, 4, 5, "c", "u", NetMsg.FAIR_ON, appVersion = 321)
        assertEquals(h, NetMsg.decode(h.encode()))
        // A hello from an older version (no build number) still reads, with build 0.
        val old = h.encode().copyOf(h.encode().size - 4)
        assertEquals(h.copy(appVersion = 0), NetMsg.decode(old))
    }

    @Test fun stateRoundTrip() {
        for (m in listOf(
            NetMsg.State(4, 65535, 12.5f, 7, 77f, NetMsg.HOST_WON), NetMsg.State(255, 1, 0f, 65000), NetMsg.State(0, 2, mana = 100f), NetMsg.State(1, 3),
            NetMsg.StateReq, NetMsg.Start(123456789), NetMsg.Cast(9, 3, NetMsg.NO_SPELL, -5, 300), NetMsg.Impact(9, 1, 3.5f, -1, 77),
        )) assertEquals(m, NetMsg.decode(m.encode()))
        assertTrue("small", NetMsg.State(4, 9, 50f, 3).encode().size <= 9)
    }

    /**
     * A duel where the game over is lost on the way to the guest and so are a third of the state
     * updates: the rest must bring both to the same HP and the same winner.
     */
    @Test fun statesRepairLostMessages() {
        val latency = 0.06f
        val toGuest = ArrayList<Pair<Float, () -> Unit>>()
        val toHost = ArrayList<Pair<Float, () -> Unit>>()
        var now = 0f
        lateinit var host: DuelEngine
        lateinit var guest: DuelEngine
        val rnd = Random(11)
        fun bridge(isHost: Boolean, out: ArrayList<Pair<Float, () -> Unit>>, peer: () -> DuelEngine) = object : DuelNet {
            override val isHost = isHost
            override fun sendCast(projId: Int, spell: Spell, partner: Spell?, comboCode: Int) {
                out.add(now + latency to { peer().remoteCast(projId, spell, partner, comboCode, latency) })
            }
            override fun sendImpact(projId: Int, outcome: Outcome, damage: Float, newProjId: Int) {
                out.add(now + latency to { peer().remoteImpact(projId, outcome, damage, newProjId, latency) })
            }
            override fun sendGameOver(hostWon: Boolean) = Unit // lost
            var n = 0
            override fun frame(dt: Float) {
                if (++n % 5 != 0 || rnd.nextFloat() < 0.3f) return
                val e = if (isHost) host else guest
                val hp = e.me.hp; val impacts = e.impactsSent; val mana = e.me.mana
                val over = isHost && (e.phase.value == Phase.KO || e.phase.value == Phase.OVER); val won = e.winner.value == Side.ME
                out.add(now + latency to { peer().remoteState(hp, impacts, mana); if (over) peer().remoteGameOver(iWon = !won) })
            }
        }
        host = DuelEngine(wizard("host"), wizard("guest"), bridge(true, toGuest) { guest })
        guest = DuelEngine(wizard("guest"), wizard("host"), bridge(false, toHost) { host })

        fun deliver() {
            for (w in listOf(toGuest, toHost)) {
                val due = w.filter { it.first <= now }
                w.removeAll(due)
                due.forEach { it.second() }
            }
        }
        var hostNext = 1f
        var guestNext = 1.3f
        val spells = listOf(Spell.FIREBALL, Spell.LIGHTNING, Spell.ICE, Spell.METEOR, Spell.SHIELD)
        while (now < 300f && !(host.phase.value == Phase.OVER && guest.phase.value == Phase.OVER)) {
            val dt = 1f / 60f
            now += dt
            deliver()
            if (host.phase.value == Phase.FIGHT && now > hostNext) {
                hostNext = now + 0.6f + rnd.nextFloat()
                host.castLocal(spells[rnd.nextInt(spells.size)], true)
            }
            if (guest.phase.value == Phase.FIGHT && now > guestNext) {
                guestNext = now + 0.9f + rnd.nextFloat()
                guest.castLocal(spells[rnd.nextInt(spells.size)], true)
            }
            host.update(dt); guest.update(dt)
            host.events.clear(); guest.events.clear()
        }
        assertEquals(Phase.OVER, host.phase.value)
        assertEquals("the guest learns of the end from a state update", Phase.OVER, guest.phase.value)
        assertEquals(host.winner.value, guest.winner.value?.other)
        assertTrue(host.me.hp <= 0f || host.foe.hp <= 0f)
    }
}
