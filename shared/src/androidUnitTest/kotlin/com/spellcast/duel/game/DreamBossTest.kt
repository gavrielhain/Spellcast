package com.spellcast.duel.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The bosses of chapter 13, the Kingdom of Dreams: each mechanic does what its intro promises. */
class DreamBossTest {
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

    private fun foeShot(kind: ShotKind, damage: Float = 10f) =
        Projectile(2, Spell.FIREBALL, Side.FOE, 1f, 1f, 0f, false, baseDamage = damage, kind = kind)

    @Test
    fun theChapterIsWired() {
        val c = Chapter.DREAMS
        assertEquals(listOf(Boss.SANDMAN, Boss.SHEPHERDESS, Boss.GIANT_TEDDY, Boss.DAY_NIGHT_DANCER, Boss.UNDER_BED, Boss.NIGHTMARE_KING), c.bosses)
        assertEquals(Boss.NIGHTMARE_KING, c.finalBoss)
        assertEquals(Boss.MEGA_DREAM, c.mega)
        assertEquals(Boss.EXPANSION_COUNT + 18, Boss.SANDMAN.index)
        assertEquals(c, Boss.MEGA_DREAM.chapter)
        assertEquals(Chapter.CIRCUS, Boss.MEGA_CIRCUS.chapter)
        assertEquals(Boss.EXPANSION_COUNT + 17, Boss.RINGMASTER.index)
        assertEquals(3, Boss.NIGHTMARE_KING.phases)
    }

    @Test
    fun sandmakesThePlayerDozeAndLightningWakes() {
        val (engine, brain) = setup(Boss.SANDMAN)
        val m = brain.mech as SandmanMech
        // Drowsiness creeps up by itself.
        run(engine, brain, 3f)
        assertTrue(m.drowsy > 0.03f)
        // His sand hits make it climb; a shielded one doesn't.
        val d = m.drowsy
        m.onPlayerDamaged(foeShot(ShotKind.DREAM_SAND), 10f, Outcome.BLOCK)
        assertEquals(d, m.drowsy, 0.001f)
        repeat(7) { m.onPlayerDamaged(foeShot(ShotKind.DREAM_SAND), 10f, Outcome.HIT) }
        assertTrue("asleep", m.dozing > 0f)
        assertTrue("mana slows down", engine.me.slow > 0f)
        assertEquals(Spell.LIGHTNING, m.counterSpell())
        assertTrue(m.gauge != null)
        // Lightning wakes the player at once.
        m.onPlayerCast(Spell.LIGHTNING, null, null)
        assertEquals(0f, m.dozing, 0.001f)
        assertEquals(0f, m.drowsy, 0.001f)
        assertEquals(0f, engine.me.slow, 0.001f)
    }

    @Test
    fun aDozeEndsOnItsOwn() {
        val (engine, brain) = setup(Boss.SANDMAN)
        val m = brain.mech as SandmanMech
        repeat(7) { m.onPlayerDamaged(foeShot(ShotKind.DREAM_SAND), 10f, Outcome.HIT) }
        assertTrue(m.dozing > 0f)
        assertTrue(run(engine, brain, DreamMech.DOZE_TIME + 0.5f) { m.dozing <= 0f })
        assertTrue(m.drowsy < 0.1f)
    }

    @Test
    fun sheepLeapTheFenceAndFiveSendThePlayerToSleep() {
        val (engine, brain) = setup(Boss.SHEPHERDESS)
        val m = brain.mech as ShepherdessMech
        assertTrue("sheep come", run(engine, brain, 10f) { m.laneTargets.any { it.alive && it.kind == MechTarget.Kind.SHEEP } })
        val sheep = m.laneTargets.first { it.alive && it.kind == MechTarget.Kind.SHEEP }
        assertEquals(sheep.lane, m.bestLane())
        // Shooting a sheep stops it (and doesn't touch her).
        val hp = engine.foe.hp
        assertEquals(Outcome.MISS, m.onPlayerHit(shot(Spell.FIREBALL, sheep.lane)))
        assertFalse(sheep.alive)
        assertEquals(hp, engine.foe.hp, 0.001f)
        assertEquals(0, m.sheepJumped)
        // Left alone, they leap; lightning doesn't stop the count.
        assertTrue(run(engine, brain, 20f) { m.sheepJumped >= 1 })
        val d = m.drowsy
        assertTrue(d > 0f)
        m.onPlayerCast(Spell.LIGHTNING, null, null)
        assertEquals(d, m.drowsy, 0.001f)
        assertTrue("five leaps: asleep", run(engine, brain, 60f) { m.dozing > 0f })
        assertTrue(m.sheepJumped >= 5)
    }

    @Test
    fun teddyIsCushionedUntilTwoHitsLandTogether() {
        val (engine, brain) = setup(Boss.GIANT_TEDDY)
        val m = brain.mech as TeddyMech
        assertTrue("one hit barely dents him", m.damageToBoss(shot(Spell.FIREBALL), 10f) < 7.5f)
        assertTrue(m.pairWindow > 0f)
        assertTrue("the second tears the seams", m.damageToBoss(shot(Spell.ICE), 10f) > 14f)
        // A slow follow-up is cushioned again.
        m.damageToBoss(shot(Spell.FIREBALL), 10f)
        run(engine, brain, TeddyMech.PAIR_WINDOW + 0.3f)
        assertTrue(m.damageToBoss(shot(Spell.FIREBALL), 10f) < 7.5f)
        // A combo tears on its own.
        assertTrue(m.damageToBoss(shot(Spell.FIREBALL).also { it.combo = Combo.of(Spell.FIREBALL, Spell.ICE) }, 10f) > 12f)
    }

    @Test
    fun dancerSwapsHerWeaknessWithTheSky() {
        val (engine, brain) = setup(Boss.DAY_NIGHT_DANCER)
        val m = brain.mech as DayNightMech
        run(engine, brain, 0.5f)
        assertTrue(m.skyOn)
        assertFalse(m.night)
        assertEquals(Spell.ICE, m.counterSpell())
        assertTrue(Spell.FIREBALL in m.avoid())
        assertTrue("day: ice hurts", m.damageToBoss(shot(Spell.ICE), 10f) > 13f)
        assertTrue("day: fire is shrugged off", m.damageToBoss(shot(Spell.FIREBALL), 10f) < 7.5f)
        assertEquals(10f, m.damageToBoss(shot(Spell.LIGHTNING), 10f), 0.001f)
        assertTrue("night falls", run(engine, brain, DreamMech.SKY_EVERY + 1f) { m.night })
        assertTrue("night: fire hurts", m.damageToBoss(shot(Spell.FIREBALL), 10f) > 13f)
        assertTrue(m.damageToBoss(shot(Spell.ICE), 10f) < 7.5f)
        assertTrue("and day returns", run(engine, brain, DreamMech.SKY_EVERY + 1f) { !m.night })
    }

    @Test
    fun theShadowFeedsOnQuietAndCastingKeepsHimBack() {
        val (engine, brain) = setup(Boss.UNDER_BED)
        val m = brain.mech as UnderBedMech
        run(engine, brain, 3f)
        val f = m.fear
        assertTrue(f > 0.3f)
        m.onPlayerCast(Spell.FIREBALL, null, null)
        assertTrue("a spell pushes the fear back", m.fear < f)
        // Silence fills it, and he leaps out with a scare.
        assertTrue(run(engine, brain, 12f) { brain.special == BossBrain.Special.SCARE })
        engine.projectiles.clear()
        assertTrue(run(engine, brain, 3f) { engine.projectiles.any { it.kind == ShotKind.DREAD && it.from == Side.FOE } })
        assertTrue(m.fear < 0.2f)
    }

    @Test
    fun nightmareKingWalksThroughThreeDreams() {
        val (engine, brain) = setup(Boss.NIGHTMARE_KING)
        val m = brain.mech as NightmareKingMech
        run(engine, brain, 2f)
        assertTrue("phase 1: sleep creeps", m.drowsy > 0f)
        assertFalse(m.skyOn)
        engine.foe.hp = engine.foe.maxHp * 0.6f
        run(engine, brain, 0.5f)
        assertEquals(2, m.phase)
        assertTrue("phase 2: day and night", m.skyOn)
        assertTrue(m.damageToBoss(shot(Spell.ICE), 10f) > 13f)
        engine.foe.hp = engine.foe.maxHp * 0.3f
        run(engine, brain, 0.5f)
        assertEquals(3, m.phase)
        assertFalse(m.skyOn)
        val f = m.fear
        run(engine, brain, 2f)
        assertTrue("phase 3: fear grows", m.fear > f)
        assertNull(m.onPlayerHit(shot(Spell.FIREBALL)))
    }
}
