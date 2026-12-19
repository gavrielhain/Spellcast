package com.spellcast.duel.game

import androidx.test.core.app.ApplicationProvider
import com.spellcast.duel.net.GroupMember
import com.spellcast.duel.net.GroupMsg
import com.spellcast.duel.net.GroupSession
import com.spellcast.duel.net.NetMsg
import com.spellcast.duel.ui.AppGraph
import com.spellcast.duel.ui.claimLiveGift
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LiveOpsTest {
    @After
    fun tearDown() = LiveOps.reset()

    private fun fighting(): DuelEngine {
        val e = DuelEngine(Wizard("a", 0, 0, 20), Wizard("b", 0, 0, 20))
        while (e.phase.value != Phase.FIGHT) e.update(0.1f)
        return e
    }

    @Test
    fun messagesTravelBothWays() {
        assertEquals(NetMsg.Live(LiveOps.SLOW, 50), NetMsg.decode(NetMsg.Live(LiveOps.SLOW, 50).encode()))
        val g = GroupMsg.Live(2, -1, LiveOps.GIFT, 500)
        assertEquals(g, GroupMsg.decode(g.encode()))
        assertEquals(GroupMsg.Live(0, 3, LiveOps.METEORS, 0), GroupMsg.decode(GroupMsg.Live(0, 3, LiveOps.METEORS, 0).encode()))
    }

    @Test
    fun onlyCheckedValuesCount() {
        assertTrue(LiveOps.valid(LiveOps.METEORS, 0))
        assertFalse(LiveOps.valid(99, 0))
        assertFalse(LiveOps.valid(LiveOps.SLOW, 5))
        assertFalse(LiveOps.valid(LiveOps.GIFT, 5000))
        assertFalse(LiveOps.valid(LiveOps.PAUSE, 2))
        LiveOps.receive(LiveOps.SLOW, 5, null, true)
        assertEquals(1f, LiveOps.slowK)
        LiveOps.receive(LiveOps.SLOW, 50, null, true)
        assertEquals(0.5f, LiveOps.slowK)
        LiveOps.tick(LiveOps.SLOW_SECONDS + 0.1f)
        assertEquals("the slow ends by itself", 1f, LiveOps.slowK)
    }

    @Test
    fun eventsReachBothWizardsAndEnd() {
        val e = fighting()
        LiveOps.receive(LiveOps.METEORS, 0, e, both = true)
        assertEquals(e.me.maxHp - LiveOps.METEOR_DAMAGE, e.me.hp, 0.01f)
        assertEquals(e.foe.maxHp - LiveOps.METEOR_DAMAGE, e.foe.hp, 0.01f)
        LiveOps.receive(LiveOps.HEAL, 0, e, both = true)
        assertEquals(e.me.maxHp, e.me.hp, 0.01f)
        e.me.mana = 0f
        LiveOps.receive(LiveOps.MANA, 0, e, both = false)
        assertEquals(e.me.maxMana, e.me.mana, 0.01f)
        LiveOps.receive(LiveOps.DOUBLE, 0, e, both = true)
        LiveOps.receive(LiveOps.DOUBLE, 0, e, both = true)
        assertEquals("never stacks", 2f, e.me.tweak.damageK)
        repeat(220) { e.update(0.1f) }
        assertEquals(1f, e.me.tweak.damageK)
        assertEquals(1f, e.foe.tweak.damageK)
        // A new round in the middle of double damage starts clean.
        while (e.phase.value != Phase.FIGHT) e.update(0.1f)
        LiveOps.receive(LiveOps.DOUBLE, 0, e, both = false)
        e.restart()
        assertEquals(1f, e.me.tweak.damageK)
    }

    @Test
    fun theRoomHostPassesMomentsOnAndPausesTheBots() {
        val s = GroupSession.host(GroupMember(0, "me", 0, 0, 10), code = "")
        s.client.send(GroupMsg.Live(0, -1, LiveOps.PAUSE, 1))
        assertTrue(LiveOps.paused.value)
        s.client.send(GroupMsg.Live(0, -1, 77, 1))
        s.client.send(GroupMsg.Live(0, -1, LiveOps.PAUSE, 0))
        assertFalse(LiveOps.paused.value)
        var gift = 0
        s.client.onGift = { gift = it }
        s.client.send(GroupMsg.Live(0, 0, LiveOps.GIFT, 300))
        assertEquals(300, gift)
    }

    @Test
    fun giftsArePaidAFewTimesADayAndCapped() {
        AppGraph.init(ApplicationProvider.getApplicationContext())
        runBlocking {
            AppGraph.repo.clearForTest()
            val before = AppGraph.repo.savedProfile.first().goldCoins
            assertFalse(claimLiveGift(LiveOps.MAX_GIFT + 1))
            repeat(LiveOps.GIFTS_PER_DAY) { assertTrue(claimLiveGift(100)) }
            assertFalse(claimLiveGift(100))
            assertEquals(before + 100 * LiveOps.GIFTS_PER_DAY, AppGraph.repo.savedProfile.first().goldCoins)
        }
    }
}
