package com.spellcast.duel.game

import org.json.JSONArray
import org.json.JSONObject

/** The three Boss Rush runs; each keeps its own saved run. */
enum class RushMode(val key: String) {
    FULL("full"), SHORT("short"), MEGA("mega");

    val short: Boolean get() = this == SHORT
    val mega: Boolean get() = this == MEGA

    companion object {
        fun of(short: Boolean, mega: Boolean) = if (mega) MEGA else if (short) SHORT else FULL
    }
}

/**
 * "שמור ויצא" for a Boss Rush run: the mode, the run's own boss list (fixed when the run began),
 * how far it got, the player's HP between fights, the run's clock and, in the middle of a fight,
 * that fight exactly as [FightSave] keeps it (both wizards' HP, mana, cooldowns and effects, the
 * boss's phase and mechanics). The clock only counts while the run is played, so a saved run's
 * time stays fair. Bosses are kept by name, so a later version still reads an older save; a run
 * that no longer fits (an unknown boss) is not offered.
 */
object RushSave {
    const val VERSION = 1

    /**
     * [index]: the boss being fought ([fight] = its saved fight) or, with no [fight], the boss the
     * run goes on with (saved between two fights). [hp]: the player's HP for a fight that starts
     * fresh. [time]: the run's seconds before the current fight.
     */
    data class State(
        val mode: RushMode, val bosses: List<Boss>, val index: Int, val hp: Float, val time: Float, val fight: String?,
    ) {
        /** Bosses beaten so far. */
        val defeated: Int get() = index
    }

    /** What the campaign map shows about a saved run. */
    data class Summary(
        val mode: RushMode, val bossNumber: Int, val total: Int, val seconds: Int, val myHp: Float, val boss: Boss, val midFight: Boolean,
    )

    fun capture(s: State): String = JSONObject().apply {
        put("v", VERSION)
        put("mode", s.mode.key)
        put("bosses", JSONArray(s.bosses.map { it.name }))
        put("index", s.index)
        put("hp", s.hp.toDouble())
        put("time", s.time.toDouble())
        s.fight?.let { put("fight", it) }
    }.toString()

    fun parse(json: String?): State? = runCatching {
        if (json.isNullOrBlank()) return null
        val o = JSONObject(json)
        val mode = RushMode.entries.first { it.key == o.getString("mode") }
        val a = o.getJSONArray("bosses")
        val bosses = (0 until a.length()).map { Boss.valueOf(a.getString(it)) }
        val index = o.getInt("index")
        if (bosses.isEmpty() || index !in bosses.indices) return null
        val fight = o.optString("fight").takeIf { it.isNotEmpty() }
        // A fight that belongs to another boss is not this run's.
        if (fight != null && FightSave.summary(fight)?.boss != bosses[index]) return null
        State(
            mode, bosses, index,
            o.optDouble("hp", DuelEngine.MAX_HP.toDouble()).toFloat().coerceIn(1f, DuelEngine.MAX_HP),
            o.optDouble("time", 0.0).toFloat().coerceAtLeast(0f), fight,
        )
    }.getOrNull()

    fun summary(json: String?): Summary? {
        val s = parse(json) ?: return null
        val f = s.fight?.let { FightSave.summary(it) }
        return Summary(
            s.mode, s.index + 1, s.bosses.size, (s.time + (f?.fightTime ?: 0f)).toInt(),
            f?.myHp ?: (s.hp / DuelEngine.MAX_HP), s.bosses[s.index], f != null,
        )
    }
}
