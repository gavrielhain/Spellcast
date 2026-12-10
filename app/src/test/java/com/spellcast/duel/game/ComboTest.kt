package com.spellcast.duel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComboTest {
    private fun wizard(name: String) = Wizard(name, 0, 0, 30)

    private fun fight(): DuelEngine {
        val e = DuelEngine(wizard("me"), wizard("foe"))
        while (e.phase.value != Phase.FIGHT) e.update(0.1f)
        return e
    }

    private fun DuelEngine.run(seconds: Float) { repeat((seconds * 60).toInt()) { update(1f / 60f) } }
    private fun DuelEngine.refill() { me.mana = 100f; foe.mana = 100f }

    @Test
    fun pairsAreDetected() {
        assertEquals(Combo.STEAM, Combo.of(Spell.ICE, Spell.FIREBALL))
        assertEquals(Combo.SANCTUARY, Combo.of(Spell.SHIELD, Spell.HEAL))
        assertNull("same spell twice is not a combo", Combo.of(Spell.ICE, Spell.ICE))
        assertNull(Combo.of(Spell.METEOR, Spell.HEAL))
        for (c in Combo.entries) assertEquals(c, Combo.byCode(c.code))
    }

    @Test
    fun steamCoversTheOpponent() {
        val e = fight(); e.refill()
        e.castLocal(Spell.FIREBALL, true)
        e.run(0.3f)
        e.castLocal(Spell.ICE, true)
        val cast = e.events.filterIsInstance<GameEvent.Cast>().last()
        assertEquals(Combo.STEAM, cast.named)
        assertEquals(Combo.STEAM_TIME, e.foe.steam, 0.01f)
        e.run(3.1f)
        assertEquals(0f, e.foe.steam, 0.01f)
    }

    @Test
    fun iceThenLightningShatters() {
        val e = fight(); e.refill()
        e.castLocal(Spell.ICE, true)
        e.run(0.2f)
        e.castLocal(Spell.LIGHTNING, true)
        e.run(2.5f)
        val impacts = e.events.filterIsInstance<GameEvent.Impact>()
        val bolt = impacts.first { it.p.spell == Spell.LIGHTNING }
        assertTrue("lightning should land after the ice and shatter: ${impacts.map { it.p.spell to it.damage }}", bolt.shatter)
        assertEquals(Spell.LIGHTNING.damage * 2f, bolt.damage, 0.01f)
        assertEquals(100f - Spell.ICE.damage - Spell.LIGHTNING.damage * 2f, e.foe.hp, 0.01f)
    }

    @Test
    fun firestormRainsDamage() {
        val e = fight(); e.refill()
        e.foe.hp = 100f
        e.castLocal(Spell.FIREBALL, true)
        e.run(0.2f)
        e.castLocal(Spell.LIGHTNING, true)
        assertTrue(e.foe.firestorm > 0f)
        e.run(4f)
        val ticks = e.events.filterIsInstance<GameEvent.Tick>().filter { it.side == Side.FOE && !it.heal }
        assertEquals(Combo.FIRESTORM_TIME * Combo.FIRESTORM_DPS, ticks.sumOf { it.amount.toDouble() }.toFloat(), 0.5f)
    }

    @Test
    fun mirrorWallReflectsTwo() {
        val e = fight(); e.refill()
        e.castFoe(Spell.SHIELD)
        e.run(0.2f)
        e.castFoe(Spell.VORTEX)
        assertEquals(Combo.MIRROR_CHARGES, e.foe.mirrorCharges)
        e.run(0.1f)
        e.castLocal(Spell.FIREBALL, true)
        e.run(0.1f)
        e.castLocal(Spell.ICE, true)
        e.run(1.6f)
        val reflects = e.events.filterIsInstance<GameEvent.Impact>().count { it.target == Side.FOE && it.outcome == Outcome.REFLECT }
        assertEquals(2, reflects)
        assertEquals(0, e.foe.mirrorCharges)
    }

    @Test
    fun sanctuaryHealsOverTimeAndShields() {
        val e = fight(); e.refill()
        e.me.hp = 40f
        e.castLocal(Spell.HEAL, true)
        e.run(0.2f)
        e.castLocal(Spell.SHIELD, true)
        assertTrue(e.me.shield >= Combo.SANCTUARY_TIME - 0.01f)
        e.run(4.2f)
        val expected = 40f + Spell.HEAL_AMOUNT + Combo.SANCTUARY_TIME * Combo.SANCTUARY_HPS
        assertEquals(expected, e.me.hp, 0.5f)
    }

    @Test
    fun genericComboStillWorks() {
        val e = fight(); e.refill()
        e.castLocal(Spell.ICE, true)
        e.run(0.2f)
        e.castLocal(Spell.HEAL, true)
        val cast = e.events.filterIsInstance<GameEvent.Cast>().last()
        assertTrue(cast.combo)
        assertNull(cast.named)
    }
}

class DualCastTest {
    private fun fight(): DuelEngine {
        val e = DuelEngine(Wizard("me", 0, 0, 30), Wizard("foe", 0, 0, 30))
        while (e.phase.value != Phase.FIGHT) e.update(0.1f)
        e.me.mana = 100f; e.foe.mana = 100f
        return e
    }

    private fun DuelEngine.run(seconds: Float) { repeat((seconds * 60).toInt()) { update(1f / 60f) } }

    @Test
    fun dualFireballsMergeWithBonusDamage() {
        val e = fight()
        assertEquals(null, e.castDualLocal(Spell.FIREBALL, Spell.FIREBALL, true, true))
        assertEquals(100f - 2 * Spell.FIREBALL.manaCost, e.me.mana, 0.01f)
        assertEquals(1, e.projectiles.size)
        e.run(2f)
        val hit = e.events.filterIsInstance<GameEvent.Impact>().single()
        assertEquals(Spell.FIREBALL.damage * 2 * DuelEngine.DUAL_MULTIPLIER, hit.damage, 0.01f)
        assertTrue(hit.p.dual)
    }

    @Test
    fun dualComboIsStrongerAndHasSharedCooldown() {
        val e = fight()
        assertEquals(null, e.castDualLocal(Spell.FIREBALL, Spell.ICE, true, true))
        assertEquals(Combo.STEAM_TIME * DuelEngine.DUAL_COMBO_K, e.foe.steam, 0.01f)
        e.me.mana = 100f
        e.me.cooldowns.fill(0f)
        assertEquals(CastFail.DUAL_COOLDOWN, e.castDualLocal(Spell.SHIELD, Spell.HEAL, true, true))
        e.run(DuelEngine.DUAL_COOLDOWN + 0.1f)
        e.me.mana = 100f
        assertEquals(null, e.castDualLocal(Spell.SHIELD, Spell.HEAL, true, true))
        assertTrue(e.me.sanctuary > 0f && e.me.sanctuaryHps > Combo.SANCTUARY_HPS)
    }

    @Test
    fun dualNeedsManaForBothAndNoMeteor() {
        val e = fight()
        e.me.mana = 30f
        assertEquals(CastFail.NO_MANA, e.castDualLocal(Spell.FIREBALL, Spell.ICE, true, true))
        e.me.mana = 100f
        assertEquals(CastFail.DUAL_METEOR, e.castDualLocal(Spell.METEOR, Spell.ICE, true, true))
    }

    @Test
    fun dualLightningIcePiercesAndShatters() {
        val e = fight()
        e.castDualLocal(Spell.LIGHTNING, Spell.ICE, true, true)
        e.run(1.5f)
        val hit = e.events.filterIsInstance<GameEvent.Impact>().single()
        assertTrue(hit.shatter)
        val expected = (Spell.LIGHTNING.damage + Spell.ICE.damage) * DuelEngine.DUAL_MULTIPLIER * (1f + Combo.SHATTER_BONUS * DuelEngine.DUAL_COMBO_K)
        assertEquals(expected, hit.damage, 0.01f)
    }

    @Test
    fun casterHoldsSpellForTheOtherHand() {
        val d = DualCaster()
        assertEquals(0, d.stroke(Spell.FIREBALL, 0, otherDrawing = true).size)
        val r = d.stroke(Spell.ICE, 1, otherDrawing = false)
        assertTrue(r.single() is DualCaster.Action.Dual)
        // The other hand never finishes: released as a single after the window.
        assertEquals(0, d.stroke(Spell.SHIELD, 1, otherDrawing = true).size)
        var out = emptyList<DualCaster.Action>()
        repeat(60) { if (out.isEmpty()) out = d.update(1f / 60f) { true } }
        assertTrue((out.single() as DualCaster.Action.Single).spell == Spell.SHIELD)
        // One hand only: no delay at all.
        assertTrue(d.stroke(Spell.HEAL, 0, otherDrawing = false).single() is DualCaster.Action.Single)
    }
}
