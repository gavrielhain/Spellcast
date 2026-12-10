package com.spellcast.duel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BossTest {
    private fun setup(boss: Boss): Pair<DuelEngine, BossBrain> {
        val engine = DuelEngine(Wizard("me", 0, 0, 10), Wizard(boss.hebrewName, boss.robe, boss.glow, 10))
        val brain = BossBrain(engine, boss)
        // Skip the countdown.
        repeat(200) { engine.update(1f / 60f) }
        assertEquals(Phase.FIGHT, engine.phase.value)
        engine.events.clear()
        return engine to brain
    }

    /** Runs both engine and brain; keeps the player alive and full of mana when [god]. */
    private fun run(engine: DuelEngine, brain: BossBrain, seconds: Float, god: Boolean = true, until: () -> Boolean = { false }): Boolean {
        var t = 0f
        while (t < seconds) {
            if (god) { engine.me.hp = 100f; engine.me.mana = 100f }
            engine.update(1f / 60f); brain.update(1f / 60f)
            t += 1f / 60f
            if (until()) return true
        }
        return false
    }

    @Test
    fun bossesHaveMoreHpThanNormalWizards() {
        for (b in Boss.entries) {
            val (engine, _) = setup(b)
            assertTrue(b.maxHp > DuelEngine.MAX_HP * 2)
            assertEquals(b.maxHp, engine.foe.hp, 0.01f)
            assertEquals(b.maxHp, engine.foe.maxHp, 0.01f)
        }
        // The fights get harder: more HP further along (the Ice Witch trades HP for her slow).
        assertTrue(Boss.DRAGON.maxHp == Boss.entries.maxOf { it.maxHp })
    }

    @Test
    fun restartKeepsBossHp() {
        val (engine, brain) = setup(Boss.NECROMANCER)
        engine.foe.hp = 10f
        brain.reset(); engine.restart()
        assertEquals(Boss.NECROMANCER.maxHp, engine.foe.hp, 0.01f)
    }

    @Test
    fun apprenticeOnlyCastsFire() {
        val (engine, brain) = setup(Boss.FIRE_APPRENTICE)
        val spells = HashSet<Spell>()
        run(engine, brain, 40f) { engine.projectiles.forEach { if (it.from == Side.FOE) spells.add(it.spell) }; false }
        assertEquals(setOf(Spell.FIREBALL), spells)
    }

    @Test
    fun iceWitchFiresBurstsOfThree() {
        val (engine, brain) = setup(Boss.ICE_WITCH)
        val burst = run(engine, brain, 60f) { engine.projectiles.count { it.from == Side.FOE && it.spell == Spell.ICE } >= 3 }
        assertTrue("no burst of 3 ice spikes", burst)
        // Her ice slows my mana.
        engine.projectiles.clear()
        run(engine, brain, 20f) { engine.me.slow > 0f }
        assertTrue(engine.me.slow > 0f)
    }

    @Test
    fun bigLightningStrikeIsTelegraphedAndBlockedByShield() {
        val (engine, brain) = setup(Boss.LIGHTNING_LORD)
        assertTrue(run(engine, brain, 16f) { brain.special == BossBrain.Special.BIG_STRIKE })
        assertNotNull(brain.warning)
        // About 15 s apart: the first one comes after ~12 s, charging for 3 s.
        assertTrue(run(engine, brain, 3.5f) { engine.projectiles.any { it.kind == ShotKind.BIG_STRIKE } })
        engine.castLocal(Spell.SHIELD, true)
        val before = engine.me.hp
        var impact: GameEvent.Impact? = null
        run(engine, brain, 2f, god = false) {
            impact = engine.events.filterIsInstance<GameEvent.Impact>().firstOrNull { it.p.kind == ShotKind.BIG_STRIKE }
            engine.events.clear()
            impact != null
        }
        assertEquals(Outcome.BLOCK, impact!!.outcome)
        assertEquals(before, engine.me.hp, 0.01f)
    }

    @Test
    fun bigLightningStrikeHurtsWithoutShield() {
        val (engine, brain) = setup(Boss.LIGHTNING_LORD)
        assertTrue(run(engine, brain, 16f) { engine.projectiles.any { it.kind == ShotKind.BIG_STRIKE } })
        var dmg = 0f
        run(engine, brain, 2f, god = false) {
            dmg = engine.events.filterIsInstance<GameEvent.Impact>().firstOrNull { it.p.kind == ShotKind.BIG_STRIKE }?.damage ?: 0f
            engine.events.clear()
            dmg > 0f
        }
        assertEquals(BossBrain.BIG_STRIKE_DAMAGE, dmg, 0.01f)
    }

    @Test
    fun mirrorSpiritReflectsDuringItsMirrorState() {
        val (engine, brain) = setup(Boss.MIRROR_SPIRIT)
        assertTrue(run(engine, brain, 10f) { brain.special == BossBrain.Special.MIRROR })
        assertNotNull("the mirror state is announced first", brain.warning)
        assertTrue(run(engine, brain, 2f) { brain.mirrored > 0f })
        engine.castLocal(Spell.FIREBALL, true)
        val hp = engine.foe.hp
        var outcome: Outcome? = null
        run(engine, brain, 2f) {
            outcome = engine.events.filterIsInstance<GameEvent.Impact>().firstOrNull { it.target == Side.FOE }?.outcome
            engine.events.clear()
            outcome != null
        }
        assertEquals(Outcome.REFLECT, outcome)
        assertEquals(hp, engine.foe.hp, 0.01f)
        // Once the glow is gone, spells hit again.
        assertTrue(run(engine, brain, 5f) { brain.mirrored <= 0f && brain.special == null })
        engine.me.cooldowns.fill(0f)
        engine.castLocal(Spell.LIGHTNING, true)
        outcome = null
        run(engine, brain, 1f) {
            outcome = engine.events.filterIsInstance<GameEvent.Impact>().firstOrNull { it.target == Side.FOE && it.p.from == Side.ME }?.outcome
            engine.events.clear()
            outcome != null
        }
        assertTrue(outcome == Outcome.HIT || outcome == Outcome.PIERCE)
    }

    @Test
    fun skullsCanBeSmashedByAimedSpells() {
        val (engine, brain) = setup(Boss.NECROMANCER)
        assertTrue(run(engine, brain, 10f) { engine.projectiles.any { it.kind == ShotKind.SKULL } })
        val skull = engine.projectiles.first { it.kind == ShotKind.SKULL }
        assertNull(engine.castLocal(Spell.FIREBALL, true, skull.id))
        var smashed = false
        run(engine, brain, 1f) {
            smashed = engine.events.any { it is GameEvent.SkullSmashed && it.skull.id == skull.id }
            engine.events.clear()
            smashed
        }
        assertTrue(smashed)
        assertFalse(engine.projectiles.any { it.id == skull.id })
    }

    @Test
    fun necromancerHealsUnlessInterrupted() {
        val (engine, brain) = setup(Boss.NECROMANCER)
        engine.foe.hp = 150f
        assertTrue(run(engine, brain, 40f) { brain.special == BossBrain.Special.HEAL })
        val hp = engine.foe.hp
        run(engine, brain, 2.5f) { brain.special == null }
        assertTrue("healed", engine.foe.hp > hp + BossBrain.NECRO_HEAL - 1f)
        // Interrupt the next ritual with a hit.
        assertTrue(run(engine, brain, 40f) { brain.special == BossBrain.Special.HEAL })
        val before = engine.foe.hp
        engine.foe.hp -= 5f // a hit lands during the ritual
        run(engine, brain, 2.5f) { brain.special == null }
        assertTrue("ritual broken", engine.foe.hp < before)
    }

    @Test
    fun dragonPhases() {
        val (engine, brain) = setup(Boss.DRAGON)
        assertEquals(1, brain.dragonPhase)
        assertEquals(listOf(BossBrain.PHASE2, BossBrain.PHASE3), brain.phaseMarkers)
        // Phase 1: fire breath, blocked by a shield.
        assertTrue(run(engine, brain, 12f) { brain.special == BossBrain.Special.BREATH })
        assertTrue(run(engine, brain, 2f) { engine.projectiles.any { it.kind == ShotKind.BREATH } })
        engine.castLocal(Spell.SHIELD, true)
        var outcome: Outcome? = null
        run(engine, brain, 1.5f) {
            outcome = engine.events.filterIsInstance<GameEvent.Impact>().firstOrNull { it.p.kind == ShotKind.BREATH }?.outcome
            engine.events.clear()
            outcome != null
        }
        assertEquals(Outcome.BLOCK, outcome)

        // Phase 2: takes off; only lightning hits while flying.
        engine.foe.hp = engine.foe.maxHp * 0.6f
        assertTrue(run(engine, brain, 5f) { brain.flying })
        assertEquals(2, brain.dragonPhase)
        engine.me.cooldowns.fill(0f)
        engine.castLocal(Spell.FIREBALL, true)
        outcome = null
        run(engine, brain, 2f) {
            outcome = engine.events.filterIsInstance<GameEvent.Impact>().firstOrNull { it.target == Side.FOE && it.p.spell == Spell.FIREBALL }?.outcome
            engine.events.clear()
            outcome != null || !brain.flying
        }
        if (brain.flying || outcome != null) assertEquals(Outcome.MISS, outcome)
        // It dives, then lands for a while.
        assertTrue(run(engine, brain, 15f) { engine.projectiles.any { it.kind == ShotKind.DIVE } })
        assertTrue(run(engine, brain, 3f) { !brain.flying })

        // Phase 3 below 30%: enraged.
        engine.foe.hp = engine.foe.maxHp * 0.25f
        run(engine, brain, 0.5f)
        assertEquals(3, brain.dragonPhase)
        assertTrue(brain.enraged)
        assertTrue(run(engine, brain, 4f) { !brain.flying })
    }

    @Test
    fun bossLinesExistForEveryMoment() {
        for (b in Boss.entries) for (m in AiLines.Moment.entries) {
            if (m.name in setOf("START", "HIT_YOU", "GOT_HIT", "BLOCKED", "LOW_HP", "WIN", "LOSE")) {
                assertTrue("$b $m", BossLines.pick(b, m).isNotBlank())
            }
        }
    }
}
