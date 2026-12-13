package com.spellcast.duel.game


import com.spellcast.duel.R
import com.spellcast.duel.tr
/**
 * "חנות הקסם": every unlocked spell can be upgraded 5 times with magic points.
 *
 * Each spell has a track of five small steps that fit what it does: its main stat (damage,
 * duration, healing, effect or power) three times, plus one cheaper mana cost and one shorter
 * cooldown. A fully upgraded spell is about a quarter to 30% stronger in total, so skill still
 * matters more than upgrades:
 *
 * | Role     | Steps (level 1 → 5)                                  | Level 5 total                        |
 * |----------|------------------------------------------------------|--------------------------------------|
 * | Attack   | +6% damage, −5% mana, +6% damage, −6% cooldown, +6%  | +18% damage, −5% mana, −6% cooldown  |
 * | Defense  | +8% duration, −5% mana, +8%, −6% cooldown, +8%       | +24% duration (Shield 2 s → 2.5 s)   |
 * | Heal     | +6% healing, −5% mana, +6%, −6% cooldown, +6%        | +18% healing                         |
 * | Control  | +8% effect, −5% mana, +8%, −6% cooldown, +8%         | +24% effect (stun, roots, slow...)   |
 * | Utility  | +8% power, −5% cooldown, +8%, −5% cooldown, +8%      | +24% power, −10% cooldown            |
 *
 * Nova always needs a full mana bar, so its mana step becomes a second cooldown step.
 * The main stat never goes above +24%; with the cheaper cost and shorter cooldown that is about
 * +30% power in total. Combos
 * get half of the bonus of their spells (see [UpgradeSet.comboK]).
 */
enum class UpgradeStat(val hebrew: String) {
    DAMAGE(tr(R.string.groupbattlescreen_damage)), DURATION(tr(R.string.upgrades_duration)), HEAL(tr(R.string.spell_heal)), EFFECT(tr(R.string.upgrades_effect_strength)), POWER(tr(R.string.spellcolorsscreen_intensity)),
    MANA(tr(R.string.upgrades_mana_cost)), COOLDOWN(tr(R.string.upgrades_cooldown)),
}

data class UpgradeStep(val stat: UpgradeStat, val percent: Int) {
    /** Lowers something (mana cost, cooldown) instead of raising it. */
    val lowers: Boolean get() = stat == UpgradeStat.MANA || stat == UpgradeStat.COOLDOWN
}

object SpellUpgrades {
    const val MAX_LEVEL = 5

    /** Magic points for level 1..5 of one spell. Everything maxed costs about 84,500. */
    private val COSTS = intArrayOf(100, 250, 500, 900, 1500)

    /** Cost of going from [level] to level + 1 (null when maxed). */
    fun cost(level: Int): Int? = COSTS.getOrNull(level)

    /** Points spent on a spell at [level] (what a reset gives back). */
    fun spent(level: Int): Int = COSTS.take(level.coerceIn(0, MAX_LEVEL)).sum()

    /** The stat a spell's upgrades mostly raise. */
    fun mainStat(s: Spell): UpgradeStat = when (s.role) {
        Role.ATTACK -> UpgradeStat.DAMAGE
        Role.DEFENSE -> UpgradeStat.DURATION
        Role.HEAL -> UpgradeStat.HEAL
        Role.CONTROL -> UpgradeStat.EFFECT
        Role.UTILITY -> UpgradeStat.POWER
    }

    /** The five steps of [s], in order. */
    fun track(s: Spell): List<UpgradeStep> {
        val main = mainStat(s)
        val p = when (s.role) {
            Role.ATTACK, Role.HEAL -> 6
            Role.DEFENSE, Role.CONTROL, Role.UTILITY -> 8
        }
        val cd = if (s.role == Role.UTILITY) 5 else 6
        val second = if (s.role == Role.UTILITY || s == Spell.NOVA) UpgradeStep(UpgradeStat.COOLDOWN, cd) else UpgradeStep(UpgradeStat.MANA, 5)
        return listOf(UpgradeStep(main, p), second, UpgradeStep(main, p), UpgradeStep(UpgradeStat.COOLDOWN, cd), UpgradeStep(main, p))
    }

    /** "נזק +6%" / "עלות מאנה −5% (19 במקום 20)", with a concrete example where it helps. */
    fun describe(s: Spell, step: UpgradeStep): String {
        val sign = if (step.lowers) "−" else "+"
        // The stat comes first: a Hebrew line must not start with a left-to-right fragment.
        val base = "${step.stat.hebrew} ⁦$sign${step.percent}%⁩"
        val extra = when {
            s == Spell.SHIELD && step.stat == UpgradeStat.DURATION -> tr(R.string.upgrades_x_s_of_shield, fmt(Spell.SHIELD_DURATION * step.percent / 100f))
            s == Spell.HEAL && step.stat == UpgradeStat.HEAL -> tr(R.string.upgrades_x_hp, fmt(Spell.HEAL_AMOUNT * step.percent / 100f))
            s == Spell.ICE && step.stat == UpgradeStat.DAMAGE -> tr(R.string.upgrades_also_a_longer_slow)
            step.stat == UpgradeStat.MANA -> tr(R.string.upgrades_x_instead_of_x, fmt(s.manaCost * (1f - step.percent / 100f)), fmt(s.manaCost))
            step.stat == UpgradeStat.COOLDOWN -> tr(R.string.upgrades_x_seconds, fmt(s.cooldown * (1f - step.percent / 100f)))
            else -> ""
        }
        return base + extra
    }

    /** What all levels up to [level] add up to, e.g. "נזק +12% · עלות מאנה −5%". */
    fun summary(s: Spell, level: Int): String {
        if (level <= 0) return tr(R.string.upgrades_no_upgrades)
        val sums = LinkedHashMap<UpgradeStat, Int>()
        for (st in track(s).take(level)) sums[st.stat] = (sums[st.stat] ?: 0) + st.percent
        return sums.entries.joinToString(" · ") { (stat, pct) ->
            val sign = if (stat == UpgradeStat.MANA || stat == UpgradeStat.COOLDOWN) "−" else "+"
            "${stat.hebrew} ⁦$sign$pct%⁩"
        }
    }

    private fun fmt(v: Float): String = when {
        kotlin.math.abs(v - Math.round(v)) < 0.05f -> "${Math.round(v)}"
        v < 1f -> String.format(java.util.Locale.US, "%.2f", v)
        else -> String.format(java.util.Locale.US, "%.1f", v)
    }
}

/** The upgrade levels a wizard fights with (empty for AI, bosses and fair PvP). */
class UpgradeSet(levels: Map<Spell, Int>) {
    private val main = FloatArray(Spell.ID_SLOTS) { 1f }
    private val mana = FloatArray(Spell.ID_SLOTS) { 1f }
    private val cooldown = FloatArray(Spell.ID_SLOTS) { 1f }
    val levels: Map<Spell, Int> = levels.filterValues { it > 0 }.mapValues { it.value.coerceAtMost(SpellUpgrades.MAX_LEVEL) }

    init {
        for ((s, lv) in this.levels) for (step in SpellUpgrades.track(s).take(lv)) {
            val f = step.percent / 100f
            when (step.stat) {
                UpgradeStat.MANA -> mana[s.id] -= f
                UpgradeStat.COOLDOWN -> cooldown[s.id] -= f
                else -> main[s.id] += f
            }
        }
    }

    val isEmpty: Boolean get() = levels.isEmpty()
    fun level(s: Spell): Int = levels[s] ?: 0

    /** The spell's main stat multiplier: damage, duration, healing, effect or power. */
    fun powerK(s: Spell): Float = main[s.id]
    /** Damage multiplier: only attack spells upgrade their damage. */
    fun damageK(s: Spell): Float = if (s.role == Role.ATTACK) main[s.id] else 1f
    fun manaK(s: Spell): Float = mana[s.id]
    fun cooldownK(s: Spell): Float = cooldown[s.id]

    /** Combos get half of the bonus of their spells (on average), so they don't get out of hand. */
    fun comboK(c: Combo): Float {
        if (isEmpty) return 1f
        val avg = c.spells.map { main[it.id] - 1f }.average().toFloat()
        return 1f + avg * COMBO_SHARE
    }

    /** "id:level,id:level". */
    fun encode(): String = levels.entries.joinToString(",") { "${it.key.id}:${it.value}" }

    override fun equals(other: Any?) = other is UpgradeSet && other.levels == levels
    override fun hashCode() = levels.hashCode()

    companion object {
        const val COMBO_SHARE = 0.5f
        val NONE = UpgradeSet(emptyMap())

        /** An [encode]d set (from another phone). */
        fun parse(s: String?): UpgradeSet = decode(s).let { if (it.isEmpty()) NONE else UpgradeSet(it) }

        fun decode(s: String?): Map<Spell, Int> {
            if (s.isNullOrBlank()) return emptyMap()
            val out = HashMap<Spell, Int>()
            for (part in s.split(",")) {
                val kv = part.split(":")
                if (kv.size != 2) continue
                val sp = kv[0].toIntOrNull()?.let { Spell.byId(it) } ?: continue
                val lv = kv[1].toIntOrNull()?.coerceIn(0, SpellUpgrades.MAX_LEVEL) ?: continue
                if (lv > 0) out[sp] = lv
            }
            return out
        }
    }
}
