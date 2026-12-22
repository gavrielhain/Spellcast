package kotlin.collections

/** Sorted by key (a snapshot, which is all the game needs). */
fun <K : Comparable<K>, V> Map<K, V>.toSortedMap(): Map<K, V> = LinkedHashMap<K, V>().also { m -> entries.sortedBy { it.key }.forEach { m[it.key] = it.value } }

/** Only looked up by key, so the order does not matter. */
fun <K : Comparable<K>, V> sortedMapOf(): MutableMap<K, V> = LinkedHashMap()

fun <T> MutableList<T>.replaceAll(f: (T) -> T) { for (i in indices) this[i] = f(this[i]) }
