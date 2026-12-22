package com.spellcast.duel.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WatchTest {
    @After
    fun tearDown() { Replays.clear(); GameRandom.source = kotlin.random.Random.Default }

    private fun run(engine: DuelEngine, brain: FoeBrain, limit: Float = 600f) {
        var t = 0f
        val dt = 1f / 30f
        while (engine.phase.value != Phase.OVER && t < limit) {
            t += dt
            engine.update(dt); brain.update(dt)
            engine.events.clear()
        }
    }

    @Test
    fun theComputerPlaysEitherSide() {
        for (seed in 1..4) {
            val (w, secs) = WatchSim.aiMatch(Difficulty.HARD, Difficulty.EASY, seed)
            assertNotNull("fight $seed ended", w)
            assertTrue(secs > 3f)
        }
        // The same pair with the sides swapped comes out about the same: neither side is favored.
        val t1 = WatchSim.aiTally(Difficulty.HARD, Difficulty.MEDIUM, 12)
        val t2 = WatchSim.aiTally(Difficulty.MEDIUM, Difficulty.HARD, 12)
        assertEquals(12, t1.aWins + t1.bWins + t1.draws)
        assertTrue("${t1.aWins} vs ${t2.bWins}", kotlin.math.abs(t1.aWins - t2.bWins) <= 5)
    }

    @Test
    fun recordingsKeepEveryCastAndRefuseJunk() {
        val r = Recording(
            WatchSetup(WatchKind.BOSS, Boss.DRAGON, Difficulty.HARD, seed = 42),
            listOf(Rec(1.5f, Side.ME, Spell.FIREBALL, lane = 0.4f), Rec(2.25f, Side.FOE, Spell.ICE, Spell.LIGHTNING)), 30f, Side.ME,
        )
        val back = Recording.fromJson(r.toJson())!!
        assertEquals(r.setup, back.setup)
        assertEquals(r.casts, back.casts)
        assertEquals(Side.ME, back.winner)
        assertNull(Recording.fromJson("nope"))
        assertNull(Recording.fromJson("{\"setup\":{\"kind\":\"OTHER\"},\"casts\":[]}"))
        // Unknown spells are skipped, the rest kept.
        val odd = Recording.fromJson("{\"setup\":{\"kind\":\"SANDBOX\"},\"casts\":[[100,0,\"NOPE\",\"\",0],[200,1,\"ICE\",\"\",0]]}")!!
        assertEquals(listOf(Rec(2f, Side.FOE, Spell.ICE)), odd.casts)
    }

    @Test
    fun aWatchedFightIsRecordedAndPlaysBack() {
        val setup = WatchSetup(WatchKind.AI_VS_AI, null, Difficulty.HARD, Difficulty.MEDIUM, seed = 7)
        fun engine() = DuelEngine(Wizard("a", 0, 0, setup.a.level), Wizard("b", 0, 0, setup.b.level))
        val e1 = engine()
        val live = WatchBrain(e1, setup, AiWizard(e1, setup.b), AiWizard(e1, setup.a, Side.ME), recording = true)
        run(e1, live)
        assertEquals(Phase.OVER, e1.phase.value)
        val rec = Replays.all.single()
        assertTrue(rec.casts.size > 5)
        assertTrue(rec.casts.any { it.side == Side.ME } && rec.casts.any { it.side == Side.FOE })
        assertEquals(rec.casts.sortedBy { it.t }, rec.casts)
        // Played back: no brains, only the recorded casts at their times.
        val e2 = engine()
        val again = WatchBrain(e2, setup, AiWizard(e2, setup.b), null, replay = rec)
        run(e2, again, limit = rec.seconds + 30f)
        assertTrue("played ${again.count} of ${rec.casts.size}", again.count >= rec.casts.size * 0.8f)
        assertEquals("a replay is never recorded again", 1, Replays.all.size)
        again.close()
    }

    @Test
    fun aBossStaysVisibleThroughTheWrapperAndStandsStill() {
        val e = DuelEngine(Wizard("me", 0, 0, 20), Wizard("b", 0, 0, 10))
        val boss = BossBrain(e, Boss.DRAGON)
        val w = WatchBrain(e, WatchSetup(WatchKind.SANDBOX, Boss.DRAGON, still = true), boss, null)
        assertSame(boss, w.asBoss)
        run(e, w, limit = 25f)
        assertTrue("a boss that stands still never hurts", e.me.hp >= e.me.maxHp)
        w.close()
    }

    @Test
    fun bossComparisonGivesPercents() {
        val l = WatchSim.bossLine(Boss.DRAGON, 2)
        assertTrue(l.winPct in 0..100 && l.avgSeconds > 0f && l.avgLeftPct in 0..100)
    }
}
