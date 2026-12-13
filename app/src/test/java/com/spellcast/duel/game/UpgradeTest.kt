package com.spellcast.duel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** "חנות הקסם": upgrade tracks, their caps, and what they do in a fight. */
class UpgradeTest {
    private fun wizard(name: String) = Wizard(name, 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 60)

    private fun fight(up: Map<Spell, Int> = emptyMap()): DuelEngine {
        val e = DuelEngine(wizard("me"), wizard("foe"))
        e.me.upgrades = UpgradeSet(up)
        while (e.phase.value != Phase.FIGHT) e.update(0.1f)
        e.me.mana = 100f; e.foe.mana = 100f
        e.events.clear()
        return e
    }

    private fun DuelEngine.run(seconds: Float) = repeat((seconds * 60).toInt()) { update(1f / 60f) }

    @Test
    fun everySpellHasFiveFittingStepsAndACap() {
        var total = 0
        for (s in Spell.entries) {
            val track = SpellUpgrades.track(s)
            assertEquals(5, track.size)
            val full = UpgradeSet(mapOf(s to 5))
            // Around +25-30% power at level 5: the main stat plus the cheaper cost / cooldown.
            val power = (full.powerK(s) - 1f) + (1f - full.manaK(s)) + (1f - full.cooldownK(s))
            assertTrue("$s: ${SpellUpgrades.summary(s, 5)} = $power", power in 0.24f..0.36f)
            assertTrue("$s main stat ≤ +24%", full.powerK(s) <= 1.241f)
            for (step in track) assertTrue(SpellUpgrades.describe(s, step).isNotBlank())
            total += SpellUpgrades.spent(5)
            if (s.role != Role.ATTACK) assertEquals(1f, full.damageK(s))
        }
        // Costs rise each level, and maxing every spell takes a long time (more than all the XP to level 60).
        val costs = (0 until 5).map { SpellUpgrades.cost(it)!! }
        assertEquals(costs.sorted(), costs)
        assertEquals(null, SpellUpgrades.cost(5))
        assertTrue("total $total", total > com.spellcast.duel.data.Progression.totalXpForLevel(60))
        assertEquals(3250, SpellUpgrades.spent(5))
        assertEquals("ללא שדרוגים", SpellUpgrades.summary(Spell.FIREBALL, 0))
        // Nova needs a full bar: no mana step.
        assertTrue(SpellUpgrades.track(Spell.NOVA).none { it.stat == UpgradeStat.MANA })
        // Round trip.
        val set = UpgradeSet(mapOf(Spell.FIREBALL to 3, Spell.SHIELD to 5, Spell.HEAL to 0))
        assertEquals(set, UpgradeSet(UpgradeSet.decode(set.encode())))
        assertEquals(mapOf(Spell.FIREBALL to 3, Spell.SHIELD to 5), set.levels)
    }

    @Test
    fun upgradesChangeTheFightAndCombosGetHalf() {
        // Fireball level 5: +18% damage, 5% cheaper, 6% shorter cooldown.
        val e = fight(mapOf(Spell.FIREBALL to 5))
        e.castLocal(Spell.FIREBALL, true)
        assertEquals(100f - 20f * 0.95f, e.me.mana, 0.01f)
        assertEquals(0.8f * 0.94f, e.me.cooldowns[Spell.FIREBALL.id], 0.01f)
        e.run(1.6f)
        assertEquals(100f - 14f * 1.18f, e.foe.hp, 0.05f)

        // Shield level 5 lasts 24% longer (2 s → 2.48 s); without upgrades 2 s.
        val s = fight(mapOf(Spell.SHIELD to 5))
        s.castLocal(Spell.SHIELD, true)
        assertEquals(2.48f, s.me.shield, 0.01f)
        val plain = fight()
        plain.castLocal(Spell.SHIELD, true)
        assertEquals(2f, plain.me.shield, 0.01f)

        // Heal level 3: +12%.
        val h = fight(mapOf(Spell.HEAL to 3))
        h.me.hp = 50f
        h.castLocal(Spell.HEAL, true)
        assertEquals(50f + 16f * 1.12f, h.me.hp, 0.05f)

        // Combos: half of the average bonus of their spells.
        val set = UpgradeSet(mapOf(Spell.FIREBALL to 5, Spell.ICE to 5))
        assertEquals(1f + 0.18f * 0.5f, set.comboK(Combo.of(Spell.FIREBALL, Spell.ICE)!!), 0.001f)
        assertEquals(1f + 0.09f * 0.5f, set.comboK(Combo.of(Spell.FIREBALL, Spell.SHIELD)!!), 0.001f)
        assertEquals(1f, UpgradeSet.NONE.comboK(Combo.STEAM), 0f)

        // Stone Wall keeps 2 charges with upgrades (only a dual cast gives a third).
        val w = fight(mapOf(Spell.STONE_WALL to 5))
        w.castLocal(Spell.STONE_WALL, true)
        assertEquals(Spell.WALL_CHARGES, w.me.wallCharges)
        assertEquals(Spell.WALL_TIME * 1.24f, w.me.wall, 0.01f)
    }
}
