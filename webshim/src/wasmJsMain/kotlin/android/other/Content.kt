package android.content

import webshim.WebStore

private fun jsOpen(u: String): Unit = js("{ window.open(u, '_blank', 'noopener'); }")
private fun jsCopy(t: String): Unit = js("{ if (navigator.clipboard) navigator.clipboard.writeText(t).catch(function () {}); }")

private fun jsPrompt(): String? = js("window.prompt('Ctrl+V')")

/** The page. */
open class Context {
    val applicationContext: Context get() = this
    val filesDir: java.io.File = java.io.File("files")
    val resources = Resources()
    val packageName = "com.spellcast.duel"
    fun getSharedPreferences(name: String, mode: Int): SharedPreferences = SharedPreferences(name)
    fun getSystemService(name: String): Any? = if (name == CLIPBOARD_SERVICE) ClipboardManager else null
    fun startActivity(i: Intent) { i.data?.let { jsOpen(it.toString()) } }

    companion object { const val MODE_PRIVATE = 0; const val CLIPBOARD_SERVICE = "clipboard" }
}

class Resources { val displayMetrics = DisplayMetrics }
object DisplayMetrics { var density = 1f; var widthPixels = 0; var heightPixels = 0 }

class Intent(val action: String, val data: android.net.Uri? = null) {
    fun addFlags(f: Int) = this
    companion object { const val ACTION_VIEW = "view"; const val FLAG_ACTIVITY_NEW_TASK = 1 }
}

class ClipData(internal val text: String) {
    class Item(private val text: String) { fun coerceToText(c: Context): CharSequence = text }
    val itemCount = 1
    fun getItemAt(i: Int) = Item(text)
    companion object { fun newPlainText(label: String, text: String) = ClipData(text) } }

object ClipboardManager {
    /** A browser lets a page read what was copied elsewhere only when the person pastes it: this asks for it. */
    val primaryClip: ClipData? get() = jsPrompt()?.let(::ClipData)
    fun setPrimaryClip(c: ClipData) = jsCopy(c.text)
}

/** Small settings, one storage entry per value: "prefs:file:key" = type letter + value. */
class SharedPreferences(private val name: String) {
    private fun k(key: String) = "prefs:$name:$key"
    private fun raw(key: String, type: Char): String? = WebStore.get(k(key))?.takeIf { it.isNotEmpty() && it[0] == type }?.substring(1)
    fun contains(key: String) = WebStore.get(k(key)) != null
    fun getString(key: String, d: String?): String? = raw(key, 's') ?: d
    fun getInt(key: String, d: Int): Int = raw(key, 'i')?.toIntOrNull() ?: d
    fun getLong(key: String, d: Long): Long = raw(key, 'l')?.toLongOrNull() ?: d
    fun getFloat(key: String, d: Float): Float = raw(key, 'f')?.toFloatOrNull() ?: d
    fun getBoolean(key: String, d: Boolean): Boolean = raw(key, 'b')?.let { it == "1" } ?: d
    fun getStringSet(key: String, d: Set<String>?): Set<String>? = raw(key, 'x')?.let { t -> if (t.isEmpty()) emptySet() else t.split('\n').toSet() } ?: d
    val all: Map<String, *> get() = WebStore.keys().filter { it.startsWith(k("")) }.associate { it.removePrefix(k("")) to WebStore.get(it) }
    fun edit() = Editor()

    inner class Editor {
        private val put = LinkedHashMap<String, String?>()
        private var clear = false
        fun putString(key: String, v: String?): Editor { put[key] = v?.let { "s$it" }; return this }
        fun putInt(key: String, v: Int): Editor { put[key] = "i$v"; return this }
        fun putLong(key: String, v: Long): Editor { put[key] = "l$v"; return this }
        fun putFloat(key: String, v: Float): Editor { put[key] = "f$v"; return this }
        fun putBoolean(key: String, v: Boolean): Editor { put[key] = if (v) "b1" else "b0"; return this }
        fun putStringSet(key: String, v: Set<String>?): Editor { put[key] = v?.let { "x" + it.joinToString("\n") }; return this }
        fun remove(key: String): Editor { put[key] = null; return this }
        fun clear(): Editor { clear = true; return this }
        fun apply() { commit() }
        fun commit(): Boolean {
            if (clear) WebStore.keys().filter { it.startsWith(k("")) }.forEach(WebStore::remove)
            for ((key, v) in put) if (v == null) WebStore.remove(k(key)) else WebStore.put(k(key), v)
            return true
        }
    }
}
