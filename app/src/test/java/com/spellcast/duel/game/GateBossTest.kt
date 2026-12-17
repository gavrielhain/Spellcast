package com.spellcast.duel.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The bosses of chapter 14, the Celestial Gate: each mechanic does what its intro promises. */
class GateBossTest {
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

    private fun arrow(damage: Float = GateMech.ARROW_DAMAGE) =
        Projectile(2, Spell.FIREBALL, Side.FOE, 1f, 1f, 0f, false, baseDamage = damage, kind = ShotKind.STAR_ARROW)

    @Test
    fun theChapterIsWired() {
        val c = Chapter.GATE
        assertEquals(listOf(Boss.STAR_WEAVER, Boss.CELESTIAL_ARCHER, Boss.SCALES_JUDGE, Boss.NOVA, Boss.GATE_GUARDIAN, Boss.ARCHON), c.bosses)
        assertEquals(Boss.ARCHON, c.finalBoss)
        assertEquals(Boss.MEGA_STAR, c.mega)
        assertEquals(Boss.EXPANSION_COUNT + 24, Boss.STAR_WEAVER.index)
        assertEquals(Boss.EXPANSION_COUNT + 23, Boss.NIGHTMARE_KING.index)
        assertEquals(c, Boss.MEGA_STAR.chapter)
        assertEquals(Chapter.DREAMS, Boss.MEGA_DREAM.chapter)
        assertEquals(3, Boss.ARCHON.phases)
        assertEquals(Arena.SKY, Arena.forBoss(Boss.ARCHON))
    }

    @Test
    fun twoStarsGrowALineThatStrikesUnlessOneIsShot() {
        val (engine, brain) = setup(Boss.STAR_WEAVER)
        val m = brain.mech as WeaverMech
        val stars = { m.laneTargets.filter { it.alive && it.kind == MechTarget.Kind.STAR_NODE } }
        assertTrue("two stars", run(engine, brain, 15f) { stars().size == 2 })
        run(engine, brain, 1f)
        assertTrue(m.line > 0f)
        assertNotNull(m.bestLane())
        val hp = engine.foe.hp
        assertEquals(Outcome.MISS, m.onPlayerHit(shot(Spell.FIREBALL, stars()[0].lane)))
        assertTrue("the line breaks and both stars go dark", stars().isEmpty())
        assertEquals(0f, m.line, 0.001f)
        assertEquals(hp, engine.foe.hp, 0.001f)
        // Left alone, the next constellation strikes.
        assertTrue(run(engine, brain, 20f) { stars().size == 2 })
        engine.projectiles.clear()
        assertTrue(run(engine, brain, GateMech.LINE_TIME + 1f) { engine.projectiles.any { it.kind == ShotKind.COMET && it.from == Side.FOE && it.lane != 0f } })
    }

    @Test
    fun aLateShieldSendsTheArrowBack() {
        val (engine, brain) = setup(Boss.CELESTIAL_ARCHER)
        val m = brain.mech as ArcherMech
        val great = { engine.projectiles.firstOrNull { it.kind == ShotKind.STAR_ARROW && it.from == Side.FOE && it.curve == 0f } }
        // An early shield only blocks.
        assertTrue("she aims", run(engine, brain, 12f) { brain.special == BossBrain.Special.AIM })
        m.onPlayerCast(Spell.SHIELD, null, null)
        assertTrue(run(engine, brain, 3f) { great() != null })
        val first = great()!!
        run(engine, brain, 1f)
        var hp = engine.foe.hp
        m.onPlayerDamaged(first, 0f, Outcome.BLOCK)
        run(engine, brain, 0.5f)
        assertEquals(0, m.parries)
        assertTrue(engine.foe.hp >= hp - 0.01f)
        // A late one sends it back into her.
        engine.projectiles.clear()
        assertTrue(run(engine, brain, 15f) { great() != null })
        val second = great()!!
        m.onPlayerCast(Spell.SHIELD, null, null)
        run(engine, brain, 0.3f)
        hp = engine.foe.hp
        m.onPlayerDamaged(second, 0f, Outcome.BLOCK)
        run(engine, brain, 0.5f)
        assertEquals(1, m.parries)
        assertTrue("parried", engine.foe.hp < hp - 10f)
        // Small arrows can't be parried.
        m.onPlayerCast(Spell.SHIELD, null, null)
        m.onPlayerDamaged(arrow(9f), 0f, Outcome.BLOCK)
        assertEquals(1, m.parries)
    }

    @Test
    fun scalesRewardBalanceAndFallWhenTipped() {
        val (engine, brain) = setup(Boss.SCALES_JUDGE)
        val m = brain.mech as JudgeMech
        engine.foe.hp = engine.foe.maxHp - 60f
        assertEquals(10f, m.damageToBoss(shot(Spell.FIREBALL), 10f), 0.001f)
        assertEquals(10f, m.damageToBoss(shot(Spell.LIGHTNING), 10f), 0.001f)
        assertEquals(1, m.tilt)
        assertEquals(Spell.ICE, m.counterSpell())
        assertTrue("evening the scales hits harder", m.damageToBoss(shot(Spell.ICE), 10f) > 12f)
        assertEquals(0, m.tilt)
        m.damageToBoss(shot(Spell.FIREBALL), 10f)
        m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertTrue(Spell.FIREBALL in m.avoid())
        val hp = engine.foe.hp
        m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertEquals("the scales fell", 0, m.tilt)
        assertTrue("and he healed", engine.foe.hp > hp)
        engine.projectiles.clear()
        assertTrue(run(engine, brain, 1f) { engine.projectiles.any { it.kind == ShotKind.WEIGHT && it.from == Side.FOE } })
    }

    @Test
    fun novaHeatsUpIceCoolsHerAndFullHeatBursts() {
        val (engine, brain) = setup(Boss.NOVA)
        val m = brain.mech as NovaMech
        m.damageToBoss(shot(Spell.FIREBALL), 10f)
        m.damageToBoss(shot(Spell.LIGHTNING), 10f)
        val h = m.heat
        assertTrue(h > 0.2f)
        m.damageToBoss(shot(Spell.ICE), 10f)
        assertTrue("ice cools", m.heat < h)
        repeat(10) { m.damageToBoss(shot(Spell.FIREBALL), 10f) }
        assertEquals(1f, m.heat, 0.001f)
        assertEquals(Spell.ICE, m.counterSpell())
        assertTrue("supernova", run(engine, brain, 2f) { brain.special == BossBrain.Special.NOVA_BURST })
        engine.projectiles.clear()
        assertTrue(run(engine, brain, 3f) { engine.projectiles.any { it.kind == ShotKind.SOLAR && it.curve == 0f } })
        assertTrue(m.heat < 0.2f)
    }

    @Test
    fun theBarrierTakesEverySpellUntilItBreaks() {
        val (engine, brain) = setup(Boss.GATE_GUARDIAN)
        val m = brain.mech as GuardianMech
        run(engine, brain, 0.5f)
        assertTrue(m.barrierOn)
        assertEquals(0f, m.damageToBoss(shot(Spell.FIREBALL), 10f), 0.001f)
        assertTrue(m.barrier < m.barrierMax)
        // A combo cracks it harder.
        val b = m.barrier
        m.damageToBoss(shot(Spell.FIREBALL).also { it.combo = Combo.of(Spell.FIREBALL, Spell.ICE) }, 10f)
        assertTrue(b - m.barrier > 12f)
        while (m.barrierOn) m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertTrue(m.exposed > 0f)
        assertFalse(m.defends)
        assertTrue("exposed, he takes more", m.damageToBoss(shot(Spell.FIREBALL), 10f) > 12f)
        assertTrue("it grows back", run(engine, brain, GateMech.EXPOSED_TIME + 1f) { m.barrierOn })
        assertEquals(m.barrierMax, m.barrier, 0.5f)
    }

    @Test
    fun archonWalksThroughThreeTrials() {
        val (engine, brain) = setup(Boss.ARCHON)
        val m = brain.mech as ArchonMech
        run(engine, brain, 0.5f)
        m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertEquals("phase 1: the scales", 1, m.tilt)
        engine.foe.hp = engine.foe.maxHp * 0.6f
        run(engine, brain, 0.5f)
        assertEquals(2, m.phase)
        assertTrue("phase 2: the barrier", m.barrierOn)
        assertEquals(0f, m.damageToBoss(shot(Spell.FIREBALL), 10f), 0.001f)
        engine.foe.hp = engine.foe.maxHp * 0.3f
        run(engine, brain, 0.5f)
        assertEquals(3, m.phase)
        assertFalse(m.barrierOn)
        assertTrue("phase 3: stars", run(engine, brain, 4f) { m.laneTargets.count { it.alive && it.kind == MechTarget.Kind.STAR_NODE } == 2 })
        assertTrue("and arrows", run(engine, brain, 10f) { brain.special == BossBrain.Special.AIM })
    }
}
