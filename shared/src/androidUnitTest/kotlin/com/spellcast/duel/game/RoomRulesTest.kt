package com.spellcast.duel.game

import com.spellcast.duel.net.GroupMember
import com.spellcast.duel.net.GroupMsg
import com.spellcast.duel.net.GroupSession
import com.spellcast.duel.net.GroupTransport
import com.spellcast.duel.net.MemberRole
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

class RoomRulesTest {
    @Before fun seed() { GameRandom.source = Random(11) }
    @After fun unseed() { GameRandom.source = Random.Default }

    private fun member(name: String) = GroupMember(0, name, 1, 2, 12)
    private fun join(name: String) = GroupMsg.Join(name, 3, 1, 9, 2, 3, 1, "", false, GroupHost.PROTOCOL_VERSION)

    /** A host with guests linked in memory; [dropped] records the links the host ended. */
    private class Net {
        lateinit var host: GroupSession
        val guests = HashMap<Int, GroupSession>()
        val dropped = ArrayList<Int>()
        private var joining: GroupSession? = null

        val hostLink = object : GroupTransport {
            override fun sendTo(member: Int, bytes: ByteArray) { (guests[member] ?: joining)?.fromHost(bytes) }
            override fun sendAll(bytes: ByteArray) { guests.values.toList().forEach { it.fromHost(bytes) } }
            override fun sendHost(bytes: ByteArray) = Unit
            override fun close() = Unit
            override fun drop(member: Int) { dropped.add(member); guests.remove(member) }
        }

        fun guest(j: GroupMsg.Join): GroupSession {
            var id = -1
            lateinit var me: GroupSession
            val link = object : GroupTransport {
                override fun sendTo(member: Int, bytes: ByteArray) = Unit
                override fun sendAll(bytes: ByteArray) = Unit
                override fun sendHost(bytes: ByteArray) {
                    if (id < 0) {
                        joining = me
                        id = host.guestJoined(bytes) { refusal -> me.fromHost(refusal) }
                        joining = null
                        if (id >= 0) { guests[id] = me; me.fromHost(host.host!!.roster().encode()) }
                    } else host.fromGuest(id, bytes)
                }
                override fun close() = Unit
            }
            me = GroupSession.guest(j, link)
            me.hello()
            return me
        }
    }

    private fun room(): Net {
        val net = Net()
        net.host = GroupSession.host(member("מארח"), code = "1234", transport = net.hostLink)
        return net
    }

    @Test
    fun rulesTravelWithTheRoom() {
        val all = RoomRules(fireOnly = true, doubleHp = true, noCombos = true, timeLimit = 90, randomArena = true, locked = true)
        assertEquals(all, RoomRules.parse(all.encode()))
        assertEquals(RoomRules.NONE, RoomRules.parse(""))
        assertEquals(RoomRules.NONE, RoomRules.parse("garbage;;x"))
        assertEquals(RoomRules.MAX_TIME, RoomRules.parse("r0;t99999").timeLimit)
        val roster = GroupMsg.Roster("1234", 0, listOf(member("א")), rules = all.encode())
        assertEquals(roster, GroupMsg.decode(roster.encode()))
        // A roster from a host that doesn't send rules still reads (no rules).
        val old = GroupMsg.Roster("1234", 0, listOf(member("א")))
        val bytes = old.encode()
        val trimmed = bytes.copyOf(bytes.size - 2) // the empty rules string is a 2-byte length
        assertEquals("", (GroupMsg.decode(trimmed) as GroupMsg.Roster).rules)
        // Every guest sees the host's rules.
        val net = room()
        val g = net.guest(join("דנה"))
        net.host.hostAction { setRules(RoomRules(fireOnly = true, timeLimit = 60)) }
        assertTrue(g.client.rules.fireOnly)
        assertEquals(60, g.client.rules.timeLimit)
    }

    @Test
    fun lockedRoomTurnsNewPhonesAway() {
        val net = room()
        val a = net.guest(join("דנה"))
        assertEquals(1, a.client.myId)
        net.host.hostAction { setRules(RoomRules(locked = true)) }
        val b = net.guest(join("יואב"))
        assertEquals(-1, b.client.welcome)
        assertEquals(2, net.host.host!!.members.size)
        net.host.hostAction { setRules(RoomRules.NONE) }
        val c = net.guest(join("נועה"))
        assertTrue(c.client.welcome >= 0)
    }

    @Test
    fun hostRemovesAGuest() {
        val net = room()
        val a = net.guest(join("דנה"))
        val b = net.guest(join("יואב"))
        val h = net.host.host!!
        assertFalse("not the host itself", h.kick(0))
        h.addBot()
        val bot = h.members.first { it.role == MemberRole.BOT }.id
        assertFalse("bots are removed another way", h.kick(bot))
        net.host.kick(a.client.myId)
        assertTrue(a.client.kicked)
        assertTrue(a.client.hostLost)
        assertEquals(listOf(1), net.dropped)
        assertNull(h.member(1))
        assertFalse(b.client.kicked)
        assertNull(b.client.member(1))
        // Mid-battle it counts as leaving the fight.
        net.host.hostAction { start() }
        net.host.kick(b.client.myId)
        assertTrue(b.client.kicked)
        assertFalse(h.isAlive(2))
    }

    @Test
    fun timeLimitEndsTheBattleByHp() {
        val s = GroupSession.host(member("מארח"))
        val h = s.host!!
        repeat(2) { h.addBot() }
        s.hostAction { setRules(RoomRules(timeLimit = 60)) }
        s.hostAction { start() }
        var t = 0f
        while (t < 120f && s.client.phase != GroupClient.Phase.OVER) {
            s.tick(1f / 30f)
            t += 1f / 30f
        }
        val over = s.client.over!!
        assertTrue("ends at the limit, not before (t=$t)", t in 60f..(60f + GroupRules.COUNTDOWN + 1f))
        // The host's player had no engine, so it kept full HP and wins.
        assertEquals(0, over.rows.first().id)
        assertEquals(listOf(1, 2, 3), over.rows.map { it.place })
    }

    @Test
    fun randomArenaIsPickedAtTheStart() {
        val s = GroupSession.host(member("מארח"))
        val h = s.host!!
        repeat(2) { h.addBot() }
        s.hostAction { setRules(RoomRules(randomArena = true)) }
        val seen = HashSet<Int>()
        repeat(12) {
            s.hostAction { arena = 0; start() }
            seen.add(s.client.arena)
            s.hostAction { toLobby() }
        }
        assertTrue(seen.size > 2)
    }

    private fun fighting(rules: RoomRules): DuelEngine {
        val e = DuelEngine(Wizard("a", 0, 0, 60), Wizard("b", 0, 0, 60))
        e.room = rules
        var t = 0f
        while (e.phase.value != Phase.FIGHT && t < 10f) { e.update(1f / 30f); t += 1f / 30f }
        return e
    }

    @Test
    fun engineFollowsTheRules() {
        val fire = fighting(RoomRules(fireOnly = true))
        assertEquals(CastFail.RULE, fire.castLocal(Spell.ICE, true))
        assertEquals(CastFail.RULE, fire.dualFailure(Spell.FIREBALL, Spell.ICE, true, true))
        assertNull(fire.castLocal(Spell.FIREBALL, true))

        fun hitOnce(rules: RoomRules): Float {
            val e = fighting(rules)
            assertNull(e.castLocal(Spell.FIREBALL, true))
            var t = 0f
            while (t < 4f) { e.update(1f / 30f); t += 1f / 30f }
            return DuelEngine.MAX_HP - e.foe.hp
        }
        val normal = hitOnce(RoomRules.NONE)
        val tough = hitOnce(RoomRules(doubleHp = true))
        assertTrue(normal > 0f)
        assertEquals(normal / 2f, tough, 0.01f)

        val plain = fighting(RoomRules(noCombos = true))
        val rnd = Random(3)
        var combos = 0
        var t = 0f
        var next = 0f
        while (t < 60f && plain.phase.value == Phase.FIGHT) {
            if (t > next) { next = t + 0.6f; plain.castLocal(Spell.entries[rnd.nextInt(Spell.entries.size)], true) }
            plain.update(1f / 30f)
            for (ev in plain.events) if (ev is GameEvent.Cast && ev.named != null) combos++
            plain.events.clear()
            t += 1f / 30f
        }
        assertEquals(0, combos)
    }
}
