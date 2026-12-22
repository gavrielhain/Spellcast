package com.spellcast.duel.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/** The bosses of chapter 12, the Cursed Circus: each mechanic does what its intro promises. */
class CircusBossTest {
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

    private fun run(engine: DuelEngine, brain: BossBrain, seconds: Float, until: () -> Boolean = { false }): Boolean {
        var t = 0f
        while (t < seconds) {
            engine.me.hp = 100f; engine.me.mana = 100f
            engine.update(1f / 60f); brain.update(1f / 60f)
            t += 1f / 60f
            if (until()) return true
        }
        return false
    }

    private fun shot(spell: Spell, lane: Float = 0f, damage: Float = 14f) =
        Projectile(1, spell, Side.ME, 1f, 1f, 0f, false, baseDamage = damage).also { it.lane = lane }

    @Test
    fun theChapterIsWired() {
        val c = Chapter.CIRCUS
        assertEquals(listOf(Boss.TIGHTROPE_WALKER, Boss.FIRE_EATER, Boss.BALLOON_CLOWN, Boss.STRONGMAN, Boss.KNIFE_THROWER, Boss.RINGMASTER), c.bosses)
        assertEquals(Boss.RINGMASTER, c.finalBoss)
        assertEquals(Boss.MEGA_CIRCUS, c.mega)
        assertEquals(Boss.EXPANSION_COUNT + 12, Boss.TIGHTROPE_WALKER.index)
        assertEquals(c, Boss.MEGA_CIRCUS.chapter)
        assertEquals(Chapter.CRYSTAL, Boss.MEGA_CRYSTAL.chapter)
        assertEquals(3, Boss.RINGMASTER.phases)
    }

    @Test
    fun tightropeWalkerKeepsMovingAndWobblesWhenHit() {
        val (engine, brain) = setup(Boss.TIGHTROPE_WALKER)
        val m = brain.mech as TightropeMech
        run(engine, brain, 0.5f)
        assertTrue(m.swaying)
        val a = brain.realLane
        run(engine, brain, 1f)
        assertTrue("she moves", abs(brain.realLane - a) > 0.2f)
        // Aiming ahead: where she will be after a spell's flight.
        val ahead = m.laneIn(1f)
        run(engine, brain, 1f)
        assertEquals(ahead, brain.realLane, 0.05f)
        // A spell where she isn't misses; one on her lands and makes her wobble.
        val far = if (brain.realLane > 0f) -1f else 1f
        assertEquals(Outcome.MISS, m.onPlayerHit(shot(Spell.FIREBALL, far)))
        assertNull(m.onPlayerHit(shot(Spell.FIREBALL, brain.realLane)))
        m.damageToBoss(shot(Spell.FIREBALL, brain.realLane), 10f)
        assertTrue(m.wobble > 0f)
        val still = brain.realLane
        run(engine, brain, 1f)
        assertEquals(still, brain.realLane, 0.001f)
    }

    @Test
    fun fireEaterSwallowsFireAndIceDousesHim() {
        val (engine, brain) = setup(Boss.FIRE_EATER)
        val m = brain.mech as FireEaterMech
        engine.foe.hp = engine.foe.maxHp - 30f
        val hp = engine.foe.hp
        assertEquals(0f, m.damageToBoss(shot(Spell.FIREBALL), 10f), 0.001f)
        assertTrue("fire heals him", engine.foe.hp > hp)
        assertTrue(Spell.FIREBALL in m.avoid())
        assertEquals(Spell.ICE, m.counterSpell())
        m.damageToBoss(shot(Spell.ICE), 10f)
        assertTrue(m.doused > 0f)
        assertTrue("doused, he takes more", m.damageToBoss(shot(Spell.LIGHTNING), 10f) > 10f)
        // Fire relights the torches.
        m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertEquals(0f, m.doused, 0.001f)
    }

    @Test
    fun redBalloonsHurtTheClownBlackOnesTheCaster() {
        val (engine, brain) = setup(Boss.BALLOON_CLOWN)
        val m = brain.mech as BalloonClownMech
        assertTrue("balloons float up", run(engine, brain, 30f) {
            m.laneTargets.any { it.alive && it.kind == MechTarget.Kind.BALLOON_RED } && m.laneTargets.any { it.alive && it.kind == MechTarget.Kind.BALLOON_BLACK }
        })
        val red = m.laneTargets.first { it.alive && it.kind == MechTarget.Kind.BALLOON_RED }
        assertEquals(red.lane, m.bestLane())
        val hp = engine.foe.hp
        assertEquals(Outcome.MISS, m.onPlayerHit(shot(Spell.FIREBALL, red.lane)))
        assertTrue("the red balloon blows up on him", engine.foe.hp < hp)
        val black = m.laneTargets.first { it.alive && it.kind == MechTarget.Kind.BALLOON_BLACK }
        engine.projectiles.clear()
        m.onPlayerHit(shot(Spell.FIREBALL, black.lane))
        assertTrue("the trap bursts at the caster", engine.projectiles.any { it.kind == ShotKind.CONFETTI && it.lane == black.lane })
    }

    @Test
    fun redBalloonLeftAloneHealsTheClown() {
        val (engine, brain) = setup(Boss.BALLOON_CLOWN)
        val m = brain.mech as BalloonClownMech
        engine.foe.hp = engine.foe.maxHp - 40f
        assertTrue(run(engine, brain, 40f) { m.laneTargets.any { it.alive && it.kind == MechTarget.Kind.BALLOON_RED } })
        val red = m.laneTargets.first { it.alive && it.kind == MechTarget.Kind.BALLOON_RED }
        val hp = engine.foe.hp
        run(engine, brain, CircusMech.BALLOON_LIFE + 0.5f) { !red.alive }
        assertFalse(red.alive)
        assertTrue("he grabbed it", engine.foe.hp > hp)
    }

    @Test
    fun strongmanDropsTheDumbbellWhenHitHard() {
        val (engine, brain) = setup(Boss.STRONGMAN)
        val m = brain.mech as StrongmanMech
        assertTrue("he lifts", run(engine, brain, 15f) { m.lifting })
        assertTrue(m.gauge != null)
        assertTrue(m.damageToBoss(shot(Spell.LIGHTNING), 10f) > 10f)
        repeat(3) { m.damageToBoss(shot(Spell.LIGHTNING), 10f) }
        assertFalse("dropped", m.lifting)
        assertTrue(m.stunned > 0f)
        // Left alone, the lift ends in a slam.
        assertTrue(run(engine, brain, 25f) { m.lifting })
        engine.projectiles.clear()
        assertTrue(run(engine, brain, StrongmanMech.LIFT_TIME + 1f) { engine.projectiles.any { it.kind == ShotKind.DUMBBELL && it.from == Side.FOE } })
    }

    @Test
    fun knifeThrowerHearsSpellsWhileBlindfolded() {
        val (engine, brain) = setup(Boss.KNIFE_THROWER)
        val m = brain.mech as KnifeThrowerMech
        assertTrue("blindfold on", run(engine, brain, 12f) { m.blind > 0f })
        assertTrue(m.holdFire())
        engine.projectiles.clear()
        m.onPlayerCast(Spell.FIREBALL, null, null)
        assertTrue("a knife answers the sound", run(engine, brain, 0.5f) { engine.projectiles.any { it.kind == ShotKind.KNIFE } })
        assertTrue("blindfold off", run(engine, brain, 10f) { m.blind <= 0f })
        assertTrue(m.dazzled > 0f)
        assertTrue(m.damageToBoss(shot(Spell.FIREBALL), 10f) > 10f)
    }

    @Test
    fun ringmasterRunsThreeActs() {
        val (engine, brain) = setup(Boss.RINGMASTER)
        val m = brain.mech as RingmasterMech
        run(engine, brain, 0.5f)
        assertTrue(m.swaying)
        engine.foe.hp = engine.foe.maxHp * 0.6f
        run(engine, brain, 0.2f)
        assertEquals(2, m.phase)
        assertFalse(m.swaying)
        assertTrue(Spell.FIREBALL in m.avoid())
        assertTrue("balloons", run(engine, brain, 12f) { m.laneTargets.any { it.alive } })
        engine.foe.hp = engine.foe.maxHp * 0.3f
        run(engine, brain, 0.2f)
        assertEquals(3, m.phase)
        assertTrue(m.swaying)
        assertTrue("the great lift", run(engine, brain, 15f) { m.lifting })
    }
}
