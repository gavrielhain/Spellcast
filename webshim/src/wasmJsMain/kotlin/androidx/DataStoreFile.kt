package androidx.datastore.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import webshim.WebStore
import kotlin.properties.ReadOnlyProperty

fun preferencesDataStore(name: String): ReadOnlyProperty<Context, DataStore<Preferences>> {
    val store by lazy { StoredPreferences(name) }
    return ReadOnlyProperty { _, _ -> store }
}

/**
 * The save in the browser: one storage entry holding every value with its type. Each change is
 * written whole at once, with the one before it kept as a spare, so a page closed at a bad moment
 * or a damaged entry never costs more than the last change.
 */
private class StoredPreferences(name: String) : DataStore<Preferences> {
    private val key = "store:$name"
    private val spare = "store:$name:previous"
    private val lock = Mutex()
    private val state = MutableStateFlow(read(key) ?: read(spare) ?: Preferences(LinkedHashMap()))
    override val data = state

    init {
        // Another tab of the game saved: this one goes on from there instead of writing over it.
        WebStore.onChange { k -> if (k == key) read(key)?.let { state.value = it } }
    }

    override suspend fun updateData(f: suspend (Preferences) -> Preferences): Preferences = lock.withLock {
        val next = f(state.value)
        val text = write(next)
        val old = WebStore.get(key)
        if (old != text) {
            if (old != null) WebStore.put(spare, old)
            WebStore.put(key, text)
        }
        state.value = next
        next
    }

    private fun write(p: Preferences) = JSONObject().also { o ->
        for ((k, v) in p.asMap()) o.put(k.name, when (v) {
            is Int -> "i$v"; is Long -> "l$v"; is Float -> "f$v"; is Boolean -> if (v) "b1" else "b0"; else -> "s$v"
        })
    }.toString()

    private fun read(k: String): Preferences? = runCatching {
        val o = JSONObject(WebStore.get(k) ?: return null)
        val m = LinkedHashMap<Preferences.Key<*>, Any>()
        for (n in o.keys()) {
            val s = o.getString(n); val v = s.substring(1)
            m[Preferences.Key<Any>(n) { true }] = when (s[0]) { 'i' -> v.toInt(); 'l' -> v.toLong(); 'f' -> v.toFloat(); 'b' -> v == "1"; else -> v }
        }
        Preferences(m)
    }.getOrNull()
}
