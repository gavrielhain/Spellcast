package androidx.datastore.preferences.core

import androidx.datastore.core.DataStore

/** DataStore preferences with their types, as on Android. */
open class Preferences internal constructor(internal val map: LinkedHashMap<Key<*>, Any>) {
    class Key<T> internal constructor(val name: String, internal val fits: (Any) -> Boolean) {
        override fun equals(other: Any?) = other is Key<*> && other.name == name
        override fun hashCode() = name.hashCode()
        override fun toString() = name
    }
    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(k: Key<T>): T? {
        val v = map[k] ?: return null
        // As on Android, a value of another type is an error that can be caught.
        if (!k.fits(v)) throw ClassCastException("${k.name} is not of the asked type")
        return v as T
    }
    operator fun <T> contains(k: Key<T>) = map.containsKey(k)
    fun asMap(): Map<Key<*>, Any> = LinkedHashMap(map)
    fun toMutablePreferences() = MutablePreferences(LinkedHashMap(map))
}

class MutablePreferences internal constructor(map: LinkedHashMap<Preferences.Key<*>, Any>) : Preferences(map) {
    operator fun <T> set(k: Key<T>, v: T) { if (v == null) map.remove(k) else map[k] = v as Any }
    @Suppress("UNCHECKED_CAST")
    fun <T> remove(k: Key<T>): T? = map.remove(k) as T?
    fun clear() = map.clear()
}

fun mutablePreferencesOf() = MutablePreferences(LinkedHashMap())

fun stringPreferencesKey(n: String) = Preferences.Key<String>(n) { it is String }
fun intPreferencesKey(n: String) = Preferences.Key<Int>(n) { it is Int }
fun longPreferencesKey(n: String) = Preferences.Key<Long>(n) { it is Long }
fun floatPreferencesKey(n: String) = Preferences.Key<Float>(n) { it is Float }
fun booleanPreferencesKey(n: String) = Preferences.Key<Boolean>(n) { it is Boolean }

suspend fun DataStore<Preferences>.edit(f: suspend (MutablePreferences) -> Unit): Preferences =
    updateData { p -> p.toMutablePreferences().also { f(it) } }
