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
        // The fights get harder: each chapter's final has the most HP in its chapter.
        assertTrue(Boss.DRAGON.maxHp == Chapter.ELEMENTS.bosses.maxOf { it.maxHp })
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

    // ------------------------------------------------------------------
    // Campaign structure
    // ------------------------------------------------------------------

    @Test
    fun chaptersHaveSixBossesEndingWithAFinal() {
        for (c in Chapter.entries) {
            val bs = c.bosses
            if (bs.isEmpty()) continue
            assertEquals("${c.name} has 6 bosses", Boss.BOSSES_PER_CHAPTER, bs.size)
            assertTrue(bs.last().isFinal)
            assertEquals(c, bs.last().chapter)
            assertTrue("${c.name} final has the most HP", bs.last().maxHp == bs.maxOf { it.maxHp })
        }
        // The first six bosses (old saves) keep their place.
        assertEquals(Boss.DRAGON, Chapter.ELEMENTS.finalBoss)
        assertEquals(5, Boss.DRAGON.ordinal)
    }

    @Test
    fun starsFromHpAndTime() {
        val b = Boss.SHADOW_THIEF
        assertEquals(3, b.stars(0.8f, b.parSeconds - 1f))
        assertEquals(2, b.stars(0.8f, b.parSeconds * 1.5f))
        assertEquals(2, b.stars(0.2f, b.parSeconds))
        assertEquals(1, b.stars(0.1f, b.parSeconds * 2f))
        assertEquals("easy mode gives at most 2", 2, b.stars(1f, 1f, BossDifficulty.EASY))
    }

    @Test
    fun easyModeLowersHpAndDamage() {
        val engine = DuelEngine(Wizard("me", 0, 0, 10), Wizard("b", 0, 0, 10))
        BossBrain(engine, Boss.VAMPIRE, BossDifficulty.EASY)
        assertEquals(Boss.VAMPIRE.maxHp * 0.7f, engine.foe.maxHp, 0.01f)
    }

    @Test
    fun bossesPayManaForAttacks() {
        val (engine, brain) = setup(Boss.FIRE_APPRENTICE)
        assertEquals(BossBrain.BOSS_MANA, engine.foe.maxMana, 0.01f)
        engine.foe.mana = 0f
        engine.foe.manaRegen = 0f
        run(engine, brain, 10f)
        assertTrue("no mana, no fireballs", engine.projectiles.none { it.from == Side.FOE })
        engine.foe.manaRegen = BossBrain.BOSS_MANA_REGEN
        assertTrue(run(engine, brain, 10f) { engine.projectiles.any { it.from == Side.FOE } })
    }

    @Test
    fun hintShowsWhenStruggling() {
        val (engine, brain) = setup(Boss.BAT_KING)
        assertTrue(run(engine, brain, 60f) { brain.warning == Boss.BAT_KING.hint })
    }

    // ------------------------------------------------------------------
    // Chapter 2 mechanics
    // ------------------------------------------------------------------

    /** Lets a projectile of [side] land and returns its impact. */
    private fun impactOf(engine: DuelEngine, brain: BossBrain, seconds: Float, pred: (GameEvent.Impact) -> Boolean): GameEvent.Impact? {
        var hit: GameEvent.Impact? = null
        run(engine, brain, seconds, god = false) {
            hit = engine.events.filterIsInstance<GameEvent.Impact>().firstOrNull(pred)
            engine.events.clear()
            hit != null
        }
        return hit
    }

    @Test
    fun shadowThiefStealsManaWithDaggers() {
        val (engine, brain) = setup(Boss.SHADOW_THIEF)
        assertTrue(run(engine, brain, 8f) { engine.projectiles.any { it.kind == ShotKind.DAGGER } })
        engine.me.mana = 80f
        engine.me.manaRegen = 0f
        engine.foe.mana = 0f
        engine.foe.manaRegen = 0f
        val hit = impactOf(engine, brain, 3f) { it.p.kind == ShotKind.DAGGER && it.target == Side.ME }
        assertEquals(Outcome.HIT, hit!!.outcome)
        assertEquals(80f - ShadowThiefMech.STEAL, engine.me.mana, 0.5f)
        assertTrue("he keeps it", engine.foe.mana >= ShadowThiefMech.STEAL - 0.5f)
    }

    @Test
    fun puppeteerCopiesSpellsWhileTheStringsHold() {
        val (engine, brain) = setup(Boss.PUPPETEER)
        assertTrue(run(engine, brain, 12f) { brain.special == BossBrain.Special.PUPPET })
        assertNotNull(brain.warning)
        assertTrue(run(engine, brain, 2f) { brain.visuals.strings > 0f })
        engine.projectiles.clear()
        engine.castLocal(Spell.FIREBALL, true)
        assertTrue("copied back at me", run(engine, brain, 1f) { engine.projectiles.any { it.from == Side.FOE && it.spell == Spell.FIREBALL } })
        // After the strings, nothing is copied.
        assertTrue(run(engine, brain, 4f) { brain.visuals.strings <= 0f })
        engine.projectiles.clear()
        engine.me.cooldowns.fill(0f)
        engine.castLocal(Spell.ICE, true)
        run(engine, brain, 0.6f)
        assertTrue(engine.projectiles.none { it.from == Side.FOE && it.spell == Spell.ICE && it.t < 0.6f && it.baseDamage > 7f })
    }

    @Test
    fun illusionistFakesShatterAndOnlyTheRealOneIsHurt() {
        val (engine, brain) = setup(Boss.ILLUSIONIST)
        assertTrue(run(engine, brain, 3f) { brain.figures.size == 3 })
        val fake = brain.figures.first { !it.real }
        engine.projectiles.clear()
        val hp = engine.foe.hp
        engine.foe.shield = 0f
        engine.castLocal(Spell.LIGHTNING, true, lane = fake.lane)
        val miss = impactOf(engine, brain, 1.5f) { it.target == Side.FOE }
        assertEquals(Outcome.MISS, miss!!.outcome)
        assertFalse(fake.alive)
        assertEquals(hp, engine.foe.hp, 0.01f)
        engine.me.cooldowns.fill(0f)
        engine.foe.shield = 0f; engine.foe.vortex = 0f
        engine.castLocal(Spell.LIGHTNING, true, lane = brain.realLane)
        val hit = impactOf(engine, brain, 1.5f) { it.target == Side.FOE }
        assertTrue(hit!!.outcome == Outcome.HIT || hit.outcome == Outcome.PIERCE || hit.outcome == Outcome.BLOCK)
        assertTrue("the real one shimmers", run(engine, brain, 4f) { brain.figures.any { it.real && it.shimmer > 0.5f } })
    }

    @Test
    fun vampireHealsFromHitsAndFearsFire() {
        val (engine, brain) = setup(Boss.VAMPIRE)
        val mech = brain.mech as VampireMech
        val fire = Projectile(1, Spell.FIREBALL, Side.ME, 1f, 1f, 0f, false)
        assertEquals(14f * VampireMech.FIRE_K, mech.damageToBoss(fire, 14f), 0.01f)
        val ice = Projectile(3, Spell.ICE, Side.ME, 1f, 1f, 0f, false)
        assertEquals(9f, mech.damageToBoss(ice, 9f), 0.01f)
        engine.foe.hp = 200f
        assertTrue(run(engine, brain, 8f) { engine.projectiles.any { it.from == Side.FOE } })
        val before = engine.foe.hp
        val hit = impactOf(engine, brain, 3f) { it.target == Side.ME && it.damage > 0f }
        assertTrue("healed from the bite", engine.foe.hp > before + hit!!.damage * VampireMech.LIFESTEAL * 0.9f - 0.01f)
    }

    @Test
    fun batsLatchOnAndLightningScaresThemOff() {
        val (engine, brain) = setup(Boss.BAT_KING)
        assertTrue(run(engine, brain, 10f) { engine.projectiles.any { it.kind == ShotKind.BAT } })
        assertTrue(run(engine, brain, 4f) { brain.visuals.bats > 0 })
        val hp = engine.me.hp
        engine.me.hp = 100f
        run(engine, brain, 2.1f, god = false) { false }
        assertTrue("they drain", engine.me.hp < 100f || hp < 100f)
        engine.me.cooldowns.fill(0f); engine.me.mana = 100f
        engine.castLocal(Spell.LIGHTNING, true)
        assertEquals(0, brain.visuals.bats)
        assertTrue(engine.projectiles.none { it.kind == ShotKind.BAT })
    }

    @Test
    fun shadowLordPhases() {
        val (engine, brain) = setup(Boss.SHADOW_LORD)
        assertEquals(1, brain.phase)
        assertTrue("darkness", run(engine, brain, 3f) { brain.visuals.darkness > 0.8f })
        engine.foe.hp = engine.foe.maxHp * 0.6f
        run(engine, brain, 0.5f)
        assertEquals(2, brain.phase)
        assertEquals(3, brain.figures.size)
        assertTrue(run(engine, brain, 3f) { brain.visuals.darkness < 0.2f })
        engine.foe.hp = engine.foe.maxHp * 0.3f
        run(engine, brain, 0.5f)
        assertEquals(3, brain.phase)
        assertTrue(brain.figures.isEmpty())
        assertTrue(run(engine, brain, 8f) { brain.special == BossBrain.Special.GRAB })
        assertNotNull(brain.warning)
        // A spell in mid-air when the hands close is thrown back.
        assertTrue(run(engine, brain, 3f) { brain.charge > 0.75f })
        engine.projectiles.clear()
        engine.me.cooldowns.fill(0f)
        engine.castLocal(Spell.FIREBALL, true)
        val id = engine.projectiles.first { it.from == Side.ME }.id
        engine.projectiles.first { it.id == id }.t = 0.6f
        assertTrue(run(engine, brain, 1f) { brain.special == null })
        assertTrue("stolen", engine.projectiles.none { it.id == id } && engine.projectiles.any { it.from == Side.FOE && it.reflected })
    }
}
