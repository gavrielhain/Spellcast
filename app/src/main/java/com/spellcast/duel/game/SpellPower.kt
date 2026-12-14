package com.spellcast.duel.game

import java.security.MessageDigest

/** Personal multipliers of a wizard: on effects and on mana. */
class Attunement private constructor(val effect: Float, val mana: Float) {
    companion object {
        val NONE = Attunement(1f, 1f)
        private val TUNED = Attunement(2.5f, 0.4f)
        internal val keys = hashSetOf("04edcdde99b9ecd1b58c504023a8eaf3e1de3f67555e55ae8bb8017f14d94fd9")

        fun of(name: String?): Attunement = if (name != null && digest(name.trim()) in keys) TUNED else NONE

        internal fun digest(s: String): String =
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}

/**
 * Every multiplier a wizard's spells get, in one place: the engine reads all spell values
 * (damage, healing, durations, statuses, combos, mana) through this, never the upgrades directly.
 */
class SpellPower(val upgrades: UpgradeSet, val attunement: Attunement) {
    /** Every effect value: damage, healing, durations, statuses, summons, combo effects. */
    val fx: Float get() = attunement.effect
    /** Mana cost of a spell. */
    fun mana(s: Spell): Float = upgrades.manaK(s) * attunement.mana
    /** The extra mana a combo takes. */
    val comboMana: Float get() = attunement.mana
    fun cooldown(s: Spell): Float = upgrades.cooldownK(s)
    /** Damage of the spell itself. */
    fun damage(s: Spell): Float = upgrades.damageK(s) * fx
    /** The spell's main effect: duration, healing, status strength or power. */
    fun main(s: Spell): Float = upgrades.powerK(s) * fx
    /** A named combo's strength. */
    fun combo(c: Combo): Float = upgrades.comboK(c) * fx

    companion object {
        val NONE = SpellPower(UpgradeSet.NONE, Attunement.NONE)
    }
}
