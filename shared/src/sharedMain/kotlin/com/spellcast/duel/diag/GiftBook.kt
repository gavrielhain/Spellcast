package com.spellcast.duel.diag

import com.spellcast.duel.remote.Codes
import com.spellcast.duel.remote.Pack
import com.spellcast.duel.remote.PackBytes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** The codes made on this device and the saved patterns for new ones (kept apart from the save). */
object GiftBook {
    /** A code that was made: [text] is the whole code, or the short word ([short]). [expires] Long.MAX_VALUE = never. */
    data class Made(val text: String, val short: Boolean, val at: Long, val expires: Long, val player: String, val pack: Pack)
    data class Pattern(val name: String, val pack: Pack)

    private const val MAX_MADE = 500
    private const val MAX_PATTERNS = 100
    private val _made = MutableStateFlow<List<Made>>(emptyList())
    private val _patterns = MutableStateFlow<List<Pattern>>(emptyList())
    /** The newest first. */
    val made: StateFlow<List<Made>> = _made
    val patterns: StateFlow<List<Pattern>> = _patterns

    fun add(m: Made) { _made.value = (listOf(m) + _made.value).take(MAX_MADE); save() }
    fun remove(m: Made) { _made.value = _made.value - m; save() }
    /** The same name replaces. */
    fun keep(p: Pattern) { _patterns.value = (listOf(p) + _patterns.value.filter { it.name != p.name }).take(MAX_PATTERNS); save() }
    fun remove(p: Pattern) { _patterns.value = _patterns.value - p; save() }

    private fun save() = Extras.saveBook(toJson())

    private fun text(p: Pack) = Codes.encode(PackBytes.write(p))
    private fun pack(s: String): Pack? = runCatching { PackBytes.read(Codes.decode(s)) }.getOrNull()?.pack

    internal fun toJson(): String = JSONObject()
        .put("h", JSONArray(_made.value.map { JSONObject().put("c", it.text).put("s", it.short).put("a", it.at).put("e", it.expires).put("w", it.player).put("p", text(it.pack)) }))
        .put("t", JSONArray(_patterns.value.map { JSONObject().put("n", it.name).put("p", text(it.pack)) }))
        .toString()

    internal fun load(json: String?) {
        val o = json?.let { runCatching { JSONObject(it) }.getOrNull() }
        fun <T> list(key: String, f: (JSONObject) -> T?): List<T> = o?.optJSONArray(key)?.let { a -> (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let(f) } }.orEmpty()
        _made.value = list("h") { x -> pack(x.optString("p"))?.let { Made(x.optString("c"), x.optBoolean("s"), x.optLong("a"), x.optLong("e"), x.optString("w"), it) } }
        _patterns.value = list("t") { x -> pack(x.optString("p"))?.let { Pattern(x.optString("n"), it) } }
    }
}
