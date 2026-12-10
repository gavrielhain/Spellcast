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
