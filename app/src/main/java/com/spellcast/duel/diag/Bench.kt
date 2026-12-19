package com.spellcast.duel.diag

import com.spellcast.duel.game.Spell
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Multipliers for one spell on the bench (spell lab and live tuner). */
data class SpellTune(val damage: Float = 1f, val mana: Float = 1f, val cooldown: Float = 1f) {
    val isNeutral: Boolean get() = damage == 1f && mana == 1f && cooldown == 1f

    companion object {
        val NONE = SpellTune()
        val RANGE = 0.25f..4f
    }
}

/** The network lab: delay, jitter and lost messages added to games with other phones. */
data class NetSim(val delayMs: Int = 0, val jitterMs: Int = 0, val lossPct: Int = 0) {
    val isOff: Boolean get() = delayMs == 0 && jitterMs == 0 && lossPct == 0
}

/**
 * Local settings of the play and lab tools (never part of the save, never sent): spell tuning,
 * applied only while a bench screen runs ([tuning]), and the network lab.
 */
object Bench {
    private val _tunes = MutableStateFlow<Map<Spell, SpellTune>>(emptyMap())
    val tunes: StateFlow<Map<Spell, SpellTune>> = _tunes
    private val _net = MutableStateFlow(NetSim())
    val net: StateFlow<NetSim> = _net

    /** True only while a sandbox or watch screen is open: the tuning never reaches a real game. */
    @Volatile var tuning = false

    /** The tune the engine applies to [s] now. */
    fun tune(s: Spell): SpellTune = if (tuning && Extras.active.value) _tunes.value[s] ?: SpellTune.NONE else SpellTune.NONE

    /** The network lab's numbers for games with other phones (zero unless the extras are open). */
    val liveNet: NetSim get() = if (Extras.active.value) _net.value else NetSim()

    fun setTune(s: Spell, t: SpellTune) {
        val clean = SpellTune(t.damage.coerceIn(SpellTune.RANGE), t.mana.coerceIn(SpellTune.RANGE), t.cooldown.coerceIn(SpellTune.RANGE))
        _tunes.value = if (clean.isNeutral) _tunes.value - s else _tunes.value + (s to clean)
        save()
    }

    fun clearTunes() { _tunes.value = emptyMap(); save() }

    fun setNet(n: NetSim) {
        _net.value = NetSim(n.delayMs.coerceIn(0, 2000), n.jitterMs.coerceIn(0, 1000), n.lossPct.coerceIn(0, 50))
        save()
    }

    fun reset() { _tunes.value = emptyMap(); _net.value = NetSim(); tuning = false; save() }

    fun toJson(): String = JSONObject().apply {
        put("t", JSONObject().apply { for ((s, t) in _tunes.value) put(s.name, JSONArray(listOf(t.damage.toDouble(), t.mana.toDouble(), t.cooldown.toDouble()))) })
        put("n", JSONArray(listOf(_net.value.delayMs, _net.value.jitterMs, _net.value.lossPct)))
    }.toString()

    /** Reads [toJson]; anything unreadable is left at its default. */
    fun load(json: String?) {
        val o = json?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return
        val tunes = HashMap<Spell, SpellTune>()
        o.optJSONObject("t")?.let { t ->
            for (s in Spell.entries) t.optJSONArray(s.name)?.let { a ->
                val v = SpellTune(a.optDouble(0, 1.0).toFloat(), a.optDouble(1, 1.0).toFloat(), a.optDouble(2, 1.0).toFloat())
                if (listOf(v.damage, v.mana, v.cooldown).all { !it.isNaN() } && !v.isNeutral) {
                    tunes[s] = SpellTune(v.damage.coerceIn(SpellTune.RANGE), v.mana.coerceIn(SpellTune.RANGE), v.cooldown.coerceIn(SpellTune.RANGE))
                }
            }
        }
        _tunes.value = tunes
        o.optJSONArray("n")?.let { a -> _net.value = NetSim(a.optInt(0).coerceIn(0, 2000), a.optInt(1).coerceIn(0, 1000), a.optInt(2).coerceIn(0, 50)) }
    }

    private fun save() = Extras.saveBench(toJson())
}

/**
 * The shared config being prepared on this phone: one JSON file that every creator edits a part of.
 * Publishing copies it whole; [preview] shows it on this phone only.
 */
object Draft {
    /** The draft as JSON (the published file until the first change). */
    fun json(): JSONObject = runCatching { JSONObject(Extras.draft.value ?: Remote.rawText) }.getOrElse { JSONObject() }

    fun text(): String = json().toString(2)

    /** Replaces the part [key] (an array or an object; null removes it). */
    fun put(key: String, value: Any?) {
        val o = json()
        if (value == null) o.remove(key) else o.put(key, value)
        Extras.setDraft(o.toString(2))
    }

    fun array(key: String): JSONArray = json().optJSONArray(key) ?: JSONArray()

    /** Starts again from the published file. */
    fun reset() = Extras.setDraft(null)

    /** The draft as every phone would read it (null when it is not JSON at all). */
    fun parsed(): RemoteConfig? = RemoteConfig.parse(text())

    /** Shows the draft on this phone (or the published file again). */
    fun preview(on: Boolean) = Remote.preview(if (on) parsed() else null)

    /** Replaces the item with the same "id" in the list [key], or adds it. */
    fun upsert(key: String, item: JSONObject) {
        val a = array(key)
        val out = JSONArray()
        var replaced = false
        for (i in 0 until a.length()) {
            val x = a.optJSONObject(i) ?: continue
            if (x.optString("id") == item.optString("id")) { out.put(item); replaced = true } else out.put(x)
        }
        if (!replaced) out.put(item)
        put(key, out)
    }

    fun remove(key: String, id: String) {
        val a = array(key)
        val out = JSONArray()
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { if (it.optString("id") != id) out.put(it) }
        put(key, out)
    }

    /** The items of the list [key] (objects only). */
    fun items(key: String): List<JSONObject> {
        val a = array(key)
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    }
}
