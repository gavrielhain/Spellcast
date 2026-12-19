package com.spellcast.duel.game

/**
 * Every multiplier a wizard's spells get, in one place: the engine reads all spell values
 * (damage, healing, durations, statuses, combos, mana) through this, never the upgrades directly.
 * Only "חנות הקסם" upgrades change it: every player plays by the same rules.
 */
class SpellPower(
    val upgrades: UpgradeSet,
    /** Test multipliers ([Tweak]); 1 in every normal game. */
    private val damageMul: Float = 1f,
    private val cooldownMul: Float = 1f,
) {
    /** Every effect value: damage, healing, durations, statuses, summons, combo effects. */
    val fx: Float get() = 1f
    /** Mana cost of a spell. */
    fun mana(s: Spell): Float = upgrades.manaK(s) * com.spellcast.duel.remote.Remote.balance.mana(s) * com.spellcast.duel.diag.Bench.tune(s).mana
    /** The extra mana a combo takes. */
    val comboMana: Float get() = 1f
    fun cooldown(s: Spell): Float = upgrades.cooldownK(s) * cooldownMul * com.spellcast.duel.remote.Remote.balance.cool(s) * com.spellcast.duel.diag.Bench.tune(s).cooldown
    /** Damage of the spell itself. */
    fun damage(s: Spell): Float = upgrades.damageK(s) * damageMul * com.spellcast.duel.remote.Remote.balance.damage(s) * com.spellcast.duel.diag.Bench.tune(s).damage
    /** The spell's main effect: duration, healing, status strength or power. */
    fun main(s: Spell): Float = upgrades.powerK(s)
    /** A named combo's strength. */
    fun combo(c: Combo): Float = upgrades.comboK(c) * damageMul

    companion object {
        val NONE = SpellPower(UpgradeSet.NONE)
    }
}

/**
 * Test settings for one wizard (the profile extras): no HP loss, endless mana, and damage and
 * cooldown multipliers. [NONE] in every normal game.
 */
data class Tweak(
    val noHpLoss: Boolean = false,
    val freeMana: Boolean = false,
    val damageK: Float = 1f,
    val cooldownK: Float = 1f,
) {
    val isNone: Boolean get() = this == NONE

    companion object {
        val NONE = Tweak()
    }
}
