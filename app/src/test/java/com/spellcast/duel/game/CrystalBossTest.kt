package com.spellcast.duel.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The bosses of chapter 11, the Crystal Mountains: each mechanic does what its intro promises. */
class CrystalBossTest {
    @After fun resetRandom() { GameRandom.source = Random.Default }

    private fun setup(boss: Boss): Pair<DuelEngine, BossBrain> {
        GameRandom.source = Random(boss.ordinal)
        val engine = DuelEngine(Wizard("me", 0, 0, 10), Wizard(boss.hebrewName, boss.robe, boss.glow, 10))
        val brain = BossBrain(engine, boss)
        repeat(200) { engine.update(1f / 60f) }
        assertEquals(Phase.FIGHT, engine.phase.value)
        engine.events.clear()
        return engine to brain
    }

    private fun run(engine: DuelEngine, brain: BossBrain, seconds: Float, mana: Boolean = true, until: () -> Boolean = { false }): Boolean {
        var t = 0f
        while (t < seconds) {
            engine.me.hp = 100f
            if (mana) engine.me.mana = 100f
            engine.update(1f / 60f); brain.update(1f / 60f)
            t += 1f / 60f
            if (until()) return true
        }
        return false
    }

    private fun shot(spell: Spell, lane: Float = 0f) = Projectile(1, spell, Side.ME, 1f, 1f, 0f, false).also { it.lane = lane }

    @Test
    fun theChapterIsWired() {
        val c = Chapter.CRYSTAL
        assertEquals(listOf(Boss.MINE_MOLE, Boss.RESONANT_GOLEM, Boss.PRISM_FAIRY, Boss.CRYSTAL_WITCH, Boss.SHARD_LORD, Boss.CRYSTAL_DRAGON), c.bosses)
        assertEquals(Boss.CRYSTAL_DRAGON, c.finalBoss)
        assertEquals(Boss.MEGA_CRYSTAL, c.mega)
        assertEquals(Boss.EXPANSION_COUNT + 6, Boss.MINE_MOLE.index)
        assertEquals(c, Boss.MEGA_CRYSTAL.chapter)
        assertEquals(Chapter.CLOCKWORK, Boss.MEGA_CLOCKWORK.chapter)
        assertEquals(3, Boss.CRYSTAL_DRAGON.phases)
        assertEquals(Arena.CAVE, Arena.forBoss(Boss.CRYSTAL_DRAGON))
    }

    @Test
    fun moleDigsAndPopsUpInAnotherLane() {
        val (engine, brain) = setup(Boss.MINE_MOLE)
        val m = brain.mech as MineMoleMech
        assertTrue("he digs in", run(engine, brain, 10f) { m.hopping })
        val from = m.hopLane
        val to = m.nextLane
        assertTrue(from != to)
        // Underground: out of reach, and spells miss.
        assertTrue(brain.hiddenLeft > 0f)
        assertEquals(Outcome.MISS, m.onPlayerHit(shot(Spell.FIREBALL, to)))
        assertTrue("he comes up", run(engine, brain, 4f) { !m.hopping })
        assertEquals(to, m.hopLane)
        assertEquals(to, brain.realLane)
        assertTrue("comes up throwing rocks", engine.projectiles.any { it.kind == ShotKind.GEODE && it.lane == to })
        // A spell in his lane reaches him (dazed: extra damage); one in another lane misses.
        assertNull(m.onPlayerHit(shot(Spell.FIREBALL, to)))
        assertTrue(m.damageToBoss(shot(Spell.FIREBALL, to), 10f) > 10f)
        assertEquals(Outcome.MISS, m.onPlayerHit(shot(Spell.FIREBALL, if (to == 0f) 1f else 0f)))
        assertEquals(to, m.bestLane())
    }

    @Test
    fun golemResonatesWithOneElement() {
        val (_, brain) = setup(Boss.RESONANT_GOLEM)
        val m = brain.mech as ResonantGolemMech
        val dmg = (1..4).map { m.damageToBoss(shot(Spell.ICE), 10f) }
        assertTrue("the resonance grows: $dmg", dmg.zipWithNext().all { (a, b) -> b > a })
        assertEquals(4, m.streak)
        assertEquals(Spell.ICE, m.counterSpell())
        // Switching elements dulls the hit and resets the resonance.
        assertTrue(m.damageToBoss(shot(Spell.FIREBALL), 10f) < 10f)
        assertEquals(1, m.streak)
    }

    @Test
    fun prismLockOpensInOrder() {
        val (engine, brain) = setup(Boss.PRISM_FAIRY)
        val m = brain.mech as PrismFairyMech
        run(engine, brain, 0.1f)
        assertTrue(m.locked)
        val locked = m.damageToBoss(shot(Spell.HEAL), 10f)
        // A wrong color after a right one resets the lock.
        val first = m.needed()
        m.damageToBoss(shot(first), 10f)
        assertEquals(1, m.step)
        val wrong = ExpansionMech.BASIC.first { it != m.needed() }
        m.damageToBoss(shot(wrong), 10f)
        assertEquals(0, m.step)
        // The three colors in order break it.
        repeat(3) { m.damageToBoss(shot(m.needed()), 10f) }
        assertFalse(m.locked)
        assertTrue(m.damageToBoss(shot(Spell.FIREBALL), 10f) > locked * 1.8f)
        assertNull(m.counterSpell())
        assertTrue("a new lock forms", run(engine, brain, PrismFairyMech.OPEN_TIME + 1f) { m.locked })
        assertEquals(0, m.step)
    }

    @Test
    fun witchCrystalsDrinkManaAndShatterOnShield() {
        val (engine, brain) = setup(Boss.CRYSTAL_WITCH)
        val m = brain.mech as CrystalWitchMech
        assertTrue("crystals grow", run(engine, brain, 30f) { m.crystals >= 2 })
        engine.me.mana = 60f
        run(engine, brain, 1f, mana = false)
        assertTrue("they drink mana: ${engine.me.mana}", engine.me.mana < 60f + DuelEngine.MANA_REGEN * 1f - 2f)
        assertEquals(Spell.SHIELD, m.counterSpell())
        val hp = engine.foe.hp
        m.onPlayerCast(Spell.SHIELD, null, null)
        assertEquals(0, m.crystals)
        assertTrue("the shards cut her", engine.foe.hp < hp)
    }

    @Test
    fun shardLordBuildsShardsThatFireMelts() {
        val (engine, brain) = setup(Boss.SHARD_LORD)
        val m = brain.mech as ShardLordMech
        repeat(14) { m.damageToBoss(shot(Spell.LIGHTNING), 10f) }
        assertTrue("shards form: ${m.shards}", m.shards >= 3)
        val armored = m.damageToBoss(shot(Spell.LIGHTNING), 10f)
        assertTrue(armored < 10f)
        assertEquals(Spell.FIREBALL, m.counterSpell())
        val n = m.shards
        m.onPlayerCast(Spell.FIREBALL, null, null)
        assertEquals(n - 1, m.shards)
        // A volley throws them all back.
        engine.projectiles.clear()
        assertTrue(run(engine, brain, 20f) { brain.special == BossBrain.Special.SHARD_VOLLEY })
        assertTrue(run(engine, brain, 4f) { engine.projectiles.count { it.kind == ShotKind.SPLINTER } >= 2 })
    }

    @Test
    fun dragonChangesPhases() {
        val (engine, brain) = setup(Boss.CRYSTAL_DRAGON)
        val m = brain.mech as CrystalDragonMech
        assertTrue("he perches on another peak", run(engine, brain, 12f) { m.hopping })
        assertTrue(run(engine, brain, 3f) { !m.hopping })
        engine.foe.hp = engine.foe.maxHp * 0.6f
        run(engine, brain, 0.2f)
        assertEquals(2, m.phase)
        assertEquals(0f, m.hopLane)
        assertTrue("crystals grow in phase 2", run(engine, brain, 15f) { m.crystals >= 1 })
        engine.foe.hp = engine.foe.maxHp * 0.3f
        run(engine, brain, 0.2f)
        assertEquals(3, m.phase)
        repeat(6) { m.damageToBoss(shot(Spell.ICE), 10f) }
        assertTrue(m.shards >= 1)
        assertNotNull(m.badge)
    }

    @Test
    fun hoppingBossIsRevealedBySafetyRule() {
        val (engine, brain) = setup(Boss.MINE_MOLE)
        val m = brain.mech as MineMoleMech
        assertTrue(run(engine, brain, 10f) { m.hopping })
        brain.forceReveal()
        assertFalse(m.hopping)
        assertEquals(0f, brain.hiddenLeft)
        assertTrue(brain.figures.single().alive)
    }
}
