package com.spellcast.duel.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

/** Every spell and every combo goes through [SpellPower]: an attuned wizard's values change, nobody else's. */
class SpellPowerTest {
    private val tunedName = "Tester"
    private val key = Attunement.digest(tunedName)

    @Before fun addKey() { Attunement.keys.add(key) }
    @After fun removeKey() { Attunement.keys.remove(key); GameRandom.source = Random.Default }

    private fun fight(meName: String, foeName: String = "Foe", seed: Int = 1): DuelEngine {
        GameRandom.source = Random(seed)
        val e = DuelEngine(Wizard(meName, 0, 0, 60), Wizard(foeName, 0, 0, 60))
        while (e.phase.value != Phase.FIGHT) e.update(0.1f)
        e.me.maxMana = 200f; e.me.mana = 200f; e.foe.mana = 100f
        e.me.hp = 50f
        e.events.clear()
        return e
    }

    private val skip = setOf("mana", "cooldowns", "comboCooldowns", "lastCastAt", "prevCastAt", "name", "power", "attunement", "upgrades", "maxMana")

    /** Every number the fight produced: both wizards, the projectiles in the air and the events so far. */
    /** [paid]: the cast's mana, added back so only mana the spell gives or takes shows. */
    private fun DuelEngine.state(log: MutableList<String>, paid: Float): String {
        fun fields(o: Any): String = o.javaClass.declaredFields.filter { it.name !in skip }.mapNotNull { f ->
            f.isAccessible = true
            when (val v = f.get(o)) {
                is Float, is Int, is Boolean -> "${f.name}=$v"
                else -> null
            }
        }.joinToString(",")
        for (ev in events) log += ev.javaClass.simpleName + ":" + fields(ev)
        events.clear()
        return "mana=${me.mana + paid},${foe.mana}|" + fields(me) + "|" + fields(foe) + "|" + projectiles.joinToString(";") { "${it.spell}:${it.baseDamage * it.power}:${it.statusK}:${it.fx}:${it.comboK}" } +
            "|" + log.joinToString(";")
    }

    private fun DuelEngine.play(seconds: Float, log: MutableList<String>, paid: Float = 0f): List<String> {
        val states = ArrayList<String>()
        repeat((seconds * 30).toInt()) { i -> update(1f / 30f); if (i % 15 == 0) states += state(log, paid) }
        return states
    }

    /** Casts [spell] and records what happened over the next seconds, plus the mana it took. */
    private fun castOne(meName: String, spell: Spell, foeName: String = "Foe"): Pair<Float, List<String>> {
        val e = fight(meName, foeName)
        e.me.mana = 100f // room for mana a spell gives
        if (spell == Spell.NOVA) e.me.maxMana = 100f
        val paid = e.costOf(e.me, spell)
        val before = e.me.mana
        assertNull("$spell", e.castLocal(spell, true))
        // Spells that give mana back right away (Mana Magnet, Blood Pact) show the cost in costOf only.
        if (spell != Spell.MANA_MAGNET && spell != Spell.BLOOD_PACT) assertEquals("$spell", paid, before - e.me.mana, 0.01f)
        val log = ArrayList<String>()
        return paid to e.play(5f, log, paid)
    }

    @Test
    fun theNameDecidesAndOnlyByItsHash() {
        assertSame(Attunement.NONE, Attunement.of("Someone"))
        assertNotEquals(Attunement.NONE, Attunement.of(tunedName))
        assertNotEquals(Attunement.NONE, Attunement.of("  $tunedName "))
        assertSame(Attunement.NONE, Attunement.of(tunedName.lowercase()))
        assertSame(Attunement.NONE, Attunement.of(null))
        assertEquals(2.5f, Wizard(tunedName, 0, 0, 1).power.fx)
        assertEquals(1f, Wizard("Foe", 0, 0, 1).power.fx)
    }

    @Test
    fun everySpellIsCheaperAndStrongerForTheAttunedWizardOnly() {
        for (spell in Spell.entries) {
            val (plainPaid, plain) = castOne("Plain", spell)
            val (tunedPaid, tuned) = castOne(tunedName, spell)
            // The other wizard being attuned changes nothing about this wizard's spell.
            val (otherPaid, other) = castOne("Plain", spell, foeName = tunedName)
            assertTrue("$spell costs mana", plainPaid > 0f || spell.manaCost == 0f)
            assertEquals("$spell mana", plainPaid * 0.4f, tunedPaid, 0.01f)
            assertNotEquals("$spell has a stronger effect", plain, tuned)
            assertEquals("$spell for someone else", plainPaid, otherPaid, 0.0001f)
            assertEquals("$spell for someone else", plain, other)
        }
    }

    /** Casts the spells of [c] (the last one completes it) and returns its strength and the mana the combo took. */
    private fun castCombo(meName: String, c: Combo, foeName: String = "Foe"): Triple<Float, Float, List<String>> {
        val e = fight(meName, foeName)
        var k = -1f
        var manaThen = 0f
        // The combo's mana is paid just before it starts (its own effects may give mana back after).
        e.comboProbe = { combo, strength -> if (combo == c) { k = strength; manaThen = e.me.mana } }
        for ((i, s) in c.spells.withIndex()) {
            e.me.mana = 200f
            if (i == c.spells.lastIndex) {
                val cost = e.costOf(e.me, s)
                assertNull("$c $s", e.castLocal(s, true))
                val comboMana = 200f - manaThen - cost
                assertTrue("$c triggered", k > 0f)
                return Triple(k, comboMana, e.play(4f, ArrayList(), 1000f - e.me.mana))
            }
            assertNull("$c $s", e.castLocal(s, true))
            repeat(6) { e.update(1f / 30f) }
        }
        error("no spells")
    }

    @Test
    fun everyComboIsCheaperAndStrongerForTheAttunedWizardOnly() {
        for (c in Combo.entries) {
            val (plainK, plainMana, plain) = castCombo("Plain", c)
            val (tunedK, tunedMana, tuned) = castCombo(tunedName, c)
            val (otherK, otherMana, other) = castCombo("Plain", c, foeName = tunedName)
            assertEquals("$c strength", plainK * 2.5f, tunedK, 0.001f)
            // Blood Pact and Mana Magnet give mana before the combo starts.
            if (Spell.BLOOD_PACT !in c.spells && Spell.MANA_MAGNET !in c.spells) assertEquals("$c extra mana", plainMana * 0.4f, tunedMana, 0.01f)
            assertNotEquals("$c plays out stronger", plain, tuned)
            assertEquals("$c for someone else", plainK, otherK)
            assertEquals("$c for someone else", plainMana, otherMana, 0.0001f)
            assertEquals("$c for someone else", plain, other)
        }
    }

    @Test
    fun itStacksWithUpgrades() {
        val ups = UpgradeSet(mapOf(Spell.FIREBALL to 10))
        val p = SpellPower(ups, Attunement.of(tunedName))
        assertEquals(ups.damageK(Spell.FIREBALL) * 2.5f, p.damage(Spell.FIREBALL), 1e-5f)
        assertEquals(ups.manaK(Spell.FIREBALL) * 0.4f, p.mana(Spell.FIREBALL), 1e-5f)
        val c = Combo.of(Spell.FIREBALL, Spell.ICE)!!
        assertEquals(ups.comboK(c) * 2.5f, p.combo(c), 1e-5f)
    }
}
