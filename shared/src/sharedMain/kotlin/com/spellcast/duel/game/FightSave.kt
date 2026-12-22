package com.spellcast.duel.game

import org.json.JSONArray
import org.json.JSONObject

/**
 * "שמור ויצא": a boss fight frozen so it can go on later. It holds both wizards (HP, mana,
 * cooldowns and every effect on them), the fight clock, the boss's phase and its mechanic's own
 * state (timers, counters, twin HP...), the shared boss visuals (darkness, tentacles, copies) and
 * the triple combos already used. Spells in mid-air and a special being charged are not kept: the
 * fight goes on after a short countdown.
 *
 * Fields are found by themselves ([SavedFields]), so new effects and new bosses are saved without extra code. Only
 * numbers, booleans, enums and number arrays are kept; anything else starts fresh. A field that a
 * later version renamed or removed is skipped, so an old save still loads.
 */
object FightSave {
    const val VERSION = 1

    /** What the campaign map shows about a saved fight, without rebuilding it. */
    data class Summary(
        val boss: Boss, val difficulty: BossDifficulty,
        val myHp: Float, val bossHp: Float, val phase: Int, val fightTime: Float,
    )

    /** The fight as JSON text. */
    fun capture(engine: DuelEngine, brain: BossBrain): String {
        val o = JSONObject()
        o.put("v", VERSION)
        o.put("boss", brain.boss.name)
        o.put("difficulty", brain.difficulty.name)
        o.put("time", engine.time.toDouble())
        o.put("me", SavedFields.of(engine.me))
        o.put("foe", SavedFields.of(engine.foe))
        o.put("meExtra", extra(engine.me))
        o.put("foeExtra", extra(engine.foe))
        o.put("brainState", SavedFields.of(brain, BRAIN_FIELDS))
        o.put("brain", JSONObject().apply {
            put("fightTime", brain.fightTime.toDouble())
            put("dragonPhase", brain.dragonPhase)
            put("altitude", brain.altitude.toDouble())
            put("signaturesUsed", brain.signaturesUsed)
            put("phase", brain.phase)
        })
        brain.mech?.let { o.put("mech", SavedFields.of(it)) }
        o.put("visuals", SavedFields.of(brain.visuals))
        o.put("tentacles", JSONArray().apply {
            for (t in brain.visuals.tentacles) put(JSONObject().put("lane", t.lane.toDouble()).put("max", t.maxHp.toDouble()).put("hp", t.hp.toDouble()))
        })
        o.put("figures", JSONArray().apply {
            for (f in brain.figures) put(JSONObject().put("lane", f.lane.toDouble()).put("real", f.real).put("alive", f.alive))
        })
        o.put("summary", JSONObject().apply {
            put("myHp", (engine.me.hp / engine.me.maxHp).toDouble())
            put("bossHp", (engine.foe.hp / engine.foe.maxHp).toDouble())
        })
        return o.toString()
    }

    /** Reads only what the map needs; null for a missing or broken save. */
    fun summary(json: String?): Summary? = runCatching {
        if (json.isNullOrBlank()) return null
        val o = JSONObject(json)
        val s = o.getJSONObject("summary")
        val b = o.getJSONObject("brain")
        Summary(
            Boss.valueOf(o.getString("boss")), BossDifficulty.valueOf(o.getString("difficulty")),
            s.getDouble("myHp").toFloat(), s.getDouble("bossHp").toFloat(), b.optInt("phase", 1), b.optDouble("fightTime", 0.0).toFloat(),
        )
    }.getOrNull()

    /**
     * Puts a saved fight into a freshly made [engine] and [brain] for the same boss. The engine
     * stays in its countdown, so the player gets ready before it goes on. Returns false (and
     * changes nothing that matters) if the save doesn't fit this fight.
     */
    fun restore(json: String, engine: DuelEngine, brain: BossBrain): Boolean {
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return false
        if (o.optString("boss") != brain.boss.name || o.optString("difficulty") != brain.difficulty.name) return false
        return runCatching {
            engine.time = o.optDouble("time", 0.0).toFloat()
            SavedFields.put(engine.me, o.optJSONObject("me"))
            SavedFields.put(engine.foe, o.optJSONObject("foe"))
            applyExtra(engine.me, o.optJSONObject("meExtra"))
            applyExtra(engine.foe, o.optJSONObject("foeExtra"))
            o.optJSONObject("brain")?.let { b ->
                brain.fightTime = b.optDouble("fightTime", 0.0).toFloat()
                brain.dragonPhase = b.optInt("dragonPhase", 1)
                brain.altitude = b.optDouble("altitude", 0.0).toFloat()
                brain.signaturesUsed = b.optInt("signaturesUsed", 0)
            }
            SavedFields.put(brain, o.optJSONObject("brainState"), BRAIN_FIELDS)
            brain.mech?.let { SavedFields.put(it, o.optJSONObject("mech")) }
            SavedFields.put(brain.visuals, o.optJSONObject("visuals"))
            brain.visuals.tentacles.clear()
            o.optJSONArray("tentacles")?.let { a ->
                for (i in 0 until a.length()) {
                    val t = a.getJSONObject(i)
                    brain.visuals.tentacles.add(Tentacle(t.getDouble("lane").toFloat(), t.getDouble("max").toFloat()).also {
                        it.hp = t.getDouble("hp").toFloat(); it.appear = 1f
                    })
                }
            }
            brain.figures.clear()
            o.optJSONArray("figures")?.let { a ->
                for (i in 0 until a.length()) {
                    val f = a.getJSONObject(i)
                    brain.figures.add(BossFigure(f.getDouble("lane").toFloat(), f.getBoolean("real")).also { it.alive = f.getBoolean("alive"); it.appear = 1f })
                }
            }
            // The bars start where the fight was, not sliding down from full.
            engine.me.ghostHp = engine.me.hp
            engine.foe.ghostHp = engine.foe.hp
            true
        }.getOrDefault(false)
    }

    /** The brain's own pacing kept across a save (its special in progress is not). */
    internal val BRAIN_FIELDS = setOf(
        "attackTimer", "specialTimer", "attacksSinceSignature", "saidLowHp", "ritualHp",
        "lineCooldown", "hintTimer", "landedTimer", "flyTimer", "mirrored",
    )

    // ------------------------------------------------------------------

    private fun extra(w: Wizard) = JSONObject().apply {
        put("usedTriples", JSONArray(w.usedTriples.map { it.name }))
        w.sealedSpell?.let { put("sealedSpell", it.name) }
    }

    private fun applyExtra(w: Wizard, o: JSONObject?) {
        o ?: return
        w.usedTriples.clear()
        o.optJSONArray("usedTriples")?.let { a ->
            for (i in 0 until a.length()) Combo.entries.firstOrNull { it.name == a.getString(i) }?.let { w.usedTriples.add(it) }
        }
        w.sealedSpell = o.optString("sealedSpell").takeIf { it.isNotEmpty() }?.let { n -> Spell.entries.firstOrNull { it.name == n } }
        if (w.sealedSpell == null) w.sealed = 0f
    }
}
