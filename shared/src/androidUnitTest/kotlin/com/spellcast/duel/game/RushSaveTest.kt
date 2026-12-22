package com.spellcast.duel.game

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random

/**
 * A Boss Rush run kept with "שמור ויצא": in the middle of a fight it comes back exactly (the run's
 * place, HP carried between fights, the clock, and the fight itself), between two fights it goes on
 * with the next boss, and saves that don't fit are refused.
 */
@RunWith(RobolectricTestRunner::class)
class RushSaveTest {
    @After fun resetRandom() { GameRandom.source = Random.Default }

    private val bosses = Boss.campaign.take(6)

    /** The fight a rush screen builds: the boss on RUSH, the player starting with the HP carried in. */
    private fun rushFight(boss: Boss, hp: Float): Pair<DuelEngine, BossBrain> {
        val engine = DuelEngine(Wizard("me", 0, 0, 20), Wizard(boss.hebrewName, boss.robe, boss.glow, 10))
        engine.me.hp = hp; engine.me.ghostHp = hp
        return engine to BossBrain(engine, boss, BossDifficulty.RUSH)
    }

    private fun play(engine: DuelEngine, brain: BossBrain, seconds: Float) {
        var t = 0f
        var next = 0f
        while (t < seconds && engine.phase.value != Phase.OVER) {
            val dt = 1f / 30f
            t += dt
            engine.me.hp = maxOf(engine.me.hp, 30f)
            if (engine.phase.value == Phase.FIGHT && t > next) {
                next = t + 1.1f
                engine.castLocal(listOf(Spell.FIREBALL, Spell.ICE, Spell.LIGHTNING)[(t * 7).toInt() % 3], true, -1, brain.realLane)
            }
            engine.update(dt); brain.update(dt)
            engine.events.clear()
        }
    }

    private fun comparable(json: String): String {
        val o = JSONObject(json)
        for (k in listOf("me", "foe")) o.getJSONObject(k).remove("Wizard.ghostHp")
        o.remove("summary")
        return o.toString()
    }

    @Test
    fun midFightSaveComesBackExactly() {
        GameRandom.source = Random(7)
        val index = 2
        val boss = bosses[index]
        val (engine, brain) = rushFight(boss, 72f)
        play(engine, brain, 14f)
        assertEquals(Phase.FIGHT, engine.phase.value)
        engine.me.burn = 2f; engine.me.burnDps = 3f
        val fight = FightSave.capture(engine, brain)
        val json = RushSave.capture(RushSave.State(RushMode.FULL, bosses, index, 72f, 150f, fight))

        val s = RushSave.parse(json)
        assertNotNull(s)
        s!!
        assertEquals(RushMode.FULL, s.mode)
        assertEquals(bosses, s.bosses)
        assertEquals(index, s.index)
        assertEquals(2, s.defeated)
        assertEquals(72f, s.hp, 0.001f)
        assertEquals(150f, s.time, 0.001f)

        // The rush screen builds the fight with the carried HP, then puts the saved fight in.
        GameRandom.source = Random(99)
        val (engine2, brain2) = rushFight(s.bosses[s.index], s.hp)
        assertTrue(FightSave.restore(s.fight!!, engine2, brain2))
        assertEquals(comparable(fight), comparable(FightSave.capture(engine2, brain2)))
        assertEquals(engine.me.hp, engine2.me.hp, 0.001f)
        assertEquals(engine.me.mana, engine2.me.mana, 0.001f)
        assertEquals(engine.foe.hp, engine2.foe.hp, 0.001f)
        assertEquals(brain.phase, brain2.phase)
        assertEquals(brain.fightTime, brain2.fightTime, 0.001f)
        assertEquals(engine.me.burn, engine2.me.burn, 0.001f)
        org.junit.Assert.assertArrayEquals(engine.me.cooldowns, engine2.me.cooldowns, 0.001f)
        org.junit.Assert.assertArrayEquals(engine.foe.cooldowns, engine2.foe.cooldowns, 0.001f)

        // The summary on the map: boss 3 of 6, the clock = time before + this fight's time.
        val sum = RushSave.summary(json)!!
        assertEquals(3, sum.bossNumber)
        assertEquals(6, sum.total)
        assertEquals(boss, sum.boss)
        assertTrue(sum.midFight)
        assertEquals((150f + brain.fightTime).toInt(), sum.seconds)
        assertEquals(engine.me.hp / engine.me.maxHp, sum.myHp, 0.001f)

        // It goes on after a countdown, and the clock goes on from the saved time.
        assertEquals(Phase.COUNTDOWN, engine2.phase.value)
        val hpAtSave = engine2.foe.hp
        play(engine2, brain2, 20f)
        assertTrue(brain2.fightTime > brain.fightTime + 10f || engine2.phase.value == Phase.OVER)
        assertTrue(engine2.foe.hp != hpAtSave || engine2.phase.value == Phase.OVER)
    }

    @Test
    fun saveBetweenTwoFightsGoesOnWithTheNextBoss() {
        // Boss 3 beaten: the run is kept with boss 4 next, 64 HP to start it with, 200 s on the clock.
        val json = RushSave.capture(RushSave.State(RushMode.SHORT, bosses, 3, 64f, 200f, null))
        val s = RushSave.parse(json)!!
        assertEquals(RushMode.SHORT, s.mode)
        assertEquals(3, s.index)
        assertEquals(3, s.defeated)
        assertNull(s.fight)
        val (engine, brain) = rushFight(s.bosses[s.index], s.hp)
        assertEquals(64f, engine.me.hp, 0.001f)
        assertEquals(bosses[3].hebrewName, engine.foe.name)
        assertEquals(Phase.COUNTDOWN, engine.phase.value)
        play(engine, brain, 6f)
        assertEquals(Phase.FIGHT, engine.phase.value)
        val sum = RushSave.summary(json)!!
        assertEquals(4, sum.bossNumber)
        assertEquals(200, sum.seconds)
        assertTrue(!sum.midFight)
        assertEquals(64f / DuelEngine.MAX_HP, sum.myHp, 0.001f)
    }

    @Test
    fun badSavesAreRefused() {
        assertNull(RushSave.parse(null))
        assertNull(RushSave.parse(""))
        assertNull(RushSave.parse("not json"))
        assertNull(RushSave.summary("{}"))
        val good = JSONObject(RushSave.capture(RushSave.State(RushMode.MEGA, bosses, 1, 50f, 10f, null)))
        assertNotNull(RushSave.parse(good.toString()))
        // An unknown boss (say, from a newer version), a place outside the run, an unknown mode.
        assertNull(RushSave.parse(JSONObject(good.toString()).put("bosses", org.json.JSONArray(listOf("NO_SUCH_BOSS"))).toString()))
        assertNull(RushSave.parse(JSONObject(good.toString()).put("index", 6).toString()))
        assertNull(RushSave.parse(JSONObject(good.toString()).put("index", -1).toString()))
        assertNull(RushSave.parse(JSONObject(good.toString()).put("mode", "nope").toString()))
        // A fight that belongs to another boss is not this run's.
        val (e, b) = rushFight(bosses[4], 80f)
        assertNull(RushSave.parse(JSONObject(good.toString()).put("fight", FightSave.capture(e, b)).toString()))
        // HP is kept sane.
        assertEquals(1f, RushSave.parse(JSONObject(good.toString()).put("hp", -5).toString())!!.hp, 0.001f)
    }
}
