package com.spellcast.duel.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The bosses of chapter 10, the Clockwork Factory: each mechanic does what its intro promises. */
class ClockworkBossTest {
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

    private fun shot(spell: Spell, lane: Float = 0f) = Projectile(1, spell, Side.ME, 1f, 1f, 0f, false).also { it.lane = lane }

    @Test
    fun theChapterIsWired() {
        val c = Chapter.CLOCKWORK
        assertEquals(listOf(Boss.TINKER, Boss.STEAM_GOLEM, Boss.MUSIC_BOX, Boss.FORGEMASTER, Boss.CUCKOO_OWL, Boss.GRAND_CLOCKMAKER), c.bosses)
        assertEquals(Boss.GRAND_CLOCKMAKER, c.finalBoss)
        assertEquals(Boss.MEGA_CLOCKWORK, c.mega)
        assertEquals(Boss.EXPANSION_COUNT, Boss.TINKER.index)
        assertEquals(c, Boss.MEGA_CLOCKWORK.chapter)
        assertEquals(3, Boss.GRAND_CLOCKMAKER.phases)
        // The older bosses keep their places in the campaign (saved progress counts by place).
        assertEquals(53, Boss.THE_VOID.index)
        assertEquals(-1, Boss.MEGA_TWILIGHT.index)
        assertEquals(Chapter.STARS, Boss.MEGA_TWILIGHT.chapter)
    }

    @Test
    fun tinkerToysExplodeUnlessBroken() {
        val (engine, brain) = setup(Boss.TINKER)
        val m = brain.mech as TinkerMech
        assertTrue("a toy is wound up", run(engine, brain, 12f) { m.laneTargets.any { it.alive } })
        val toy = m.laneTargets.first { it.alive }
        // A spell drawn above the toy hits it, not the Tinker.
        assertEquals(Outcome.MISS, m.onPlayerHit(Projectile(2, Spell.FIREBALL, Side.ME, 1f, 1f, 0f, false, baseDamage = 30f).also { it.lane = toy.lane }))
        assertTrue(!toy.alive)
        // A toy left alone charges at the player when its fuse runs out.
        engine.projectiles.clear()
        assertTrue(run(engine, brain, 25f) { m.laneTargets.any { it.alive } })
        assertTrue("the toy charges", run(engine, brain, TinkerMech.FUSE + 1f) { engine.projectiles.any { it.kind == ShotKind.SPRING } })
    }

    @Test
    fun steamGolemHeatsUpWithFireAndVents() {
        val (engine, brain) = setup(Boss.STEAM_GOLEM)
        val m = brain.mech as SteamGolemMech
        val cold = m.damageToBoss(shot(Spell.FIREBALL), 10f)
        repeat(3) { m.onPlayerCast(Spell.FIREBALL, null, null) }
        val hot = m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertTrue("hotter is weaker: $cold -> $hot", hot > cold * 1.5f)
        // Ice cools him down.
        val before = m.heat
        m.onPlayerCast(Spell.ICE, null, null)
        assertTrue(m.heat < before)
        // At full pressure: a telegraphed steam blast.
        repeat(8) { m.onPlayerCast(Spell.FIREBALL, null, null) }
        assertTrue(run(engine, brain, 2f) { brain.special == BossBrain.Special.STEAM_VENT })
        assertNotNull(brain.warning)
        assertTrue(run(engine, brain, 3f) { engine.projectiles.any { it.kind == ShotKind.STEAM && it.baseDamage >= SteamGolemMech.VENT_DAMAGE } })
        assertNotNull(m.gauge)
    }

    @Test
    fun musicBoxDancerTakesMoreOnTheBeat() {
        val (engine, brain) = setup(Boss.MUSIC_BOX)
        val m = brain.mech as MusicBoxMech
        assertTrue(run(engine, brain, 3f) { m.open() })
        val onBeat = m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertTrue(run(engine, brain, 3f) { !m.open() })
        val offBeat = m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertTrue("$onBeat vs $offBeat", onBeat > offBeat * 2f)
        // A smart player holds a spell that would land off the beat.
        assertEquals(!m.open(brain.fightTime + MusicBoxMech.ARRIVAL), m.holdFire())
    }

    @Test
    fun forgemasterForgesPlatesAndLightningCracksThem() {
        val (engine, brain) = setup(Boss.FORGEMASTER)
        val m = brain.mech as ForgemasterMech
        assertTrue(run(engine, brain, 30f) { m.plates >= 2 })
        val armored = m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertTrue(armored < 10f * 0.6f)
        val plates = m.plates
        m.damageToBoss(shot(Spell.LIGHTNING), 10f)
        assertEquals(plates - 1, m.plates)
        assertEquals(Spell.LIGHTNING, m.counterSpell())
        assertNotNull(m.badge)
        // Never more than three plates.
        run(engine, brain, 60f)
        assertTrue(m.plates <= ForgemasterMech.MAX_PLATES)
    }

    @Test
    fun cuckooStrikesMoreHoursUnlessTheDoorIsHit() {
        val (engine, brain) = setup(Boss.CUCKOO_OWL)
        val m = brain.mech as CuckooOwlMech
        // Left alone, the door closes and it strikes the hour: one bell per hour, then the hour grows.
        assertTrue(run(engine, brain, 12f) { brain.special == BossBrain.Special.CLOCK_DOOR })
        assertEquals(1, m.hour)
        engine.projectiles.clear()
        assertTrue(run(engine, brain, 6f) { m.hour == 2 })
        run(engine, brain, 0.5f)
        assertTrue(engine.projectiles.count { it.kind == ShotKind.CHIME } >= 1)
        assertTrue(run(engine, brain, 15f) { m.hour == 3 })
        // Hit while the door is open: stunned, hurt more, and the hour resets.
        assertTrue(run(engine, brain, 15f) { brain.special == BossBrain.Special.CLOCK_DOOR })
        assertEquals(Spell.FIREBALL, m.counterSpell())
        val dmg = m.damageToBoss(shot(Spell.FIREBALL), 10f)
        assertTrue(dmg > 10f)
        assertEquals(1, m.hour)
        assertNull(brain.special)
    }

    @Test
    fun clockmakerGearsGuardThenOverclockAndIce() {
        val (engine, brain) = setup(Boss.GRAND_CLOCKMAKER)
        val m = brain.mech as GrandClockmakerMech
        run(engine, brain, 1f)
        assertEquals(2, m.laneTargets.count { it.alive && it.kind == MechTarget.Kind.COG })
        assertTrue(m.damageToBoss(shot(Spell.FIREBALL), 10f) < 6f)
        m.laneTargets.forEach { it.hp = 0f }
        assertEquals(10f, m.damageToBoss(shot(Spell.FIREBALL), 10f), 0.01f)
        // Phase 2: he speeds up, and ice slows him down.
        engine.foe.hp = engine.foe.maxHp * 0.6f
        run(engine, brain, 6f)
        assertEquals(2, brain.phase)
        assertTrue(m.overclock > 0.3f)
        val fast = m.overclock
        m.onPlayerCast(Spell.ICE, null, null)
        assertTrue(m.overclock < fast)
        assertNotNull(m.gauge)
        // Left alone, the overclock bursts.
        assertTrue(run(engine, brain, 20f) { brain.special == BossBrain.Special.OVERCLOCK })
        // Phase 3: a gear comes back.
        engine.foe.hp = engine.foe.maxHp * 0.3f
        run(engine, brain, 2f)
        assertEquals(3, brain.phase)
        assertTrue(m.laneTargets.any { it.alive })
    }
}
