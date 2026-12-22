package webshim

private fun jsGet(k: String): String? = js("{ try { return localStorage.getItem(k); } catch (e) { return null; } }")
private fun jsPut(k: String, v: String): Boolean = js("{ try { localStorage.setItem(k, v); return true; } catch (e) { return false; } }")
private fun jsRemove(k: String): Unit = js("{ try { localStorage.removeItem(k); } catch (e) {} }")
private fun jsCount(): Int = js("{ try { return localStorage.length; } catch (e) { return 0; } }")
private fun jsKey(i: Int): String? = js("localStorage.key(i)")
private fun jsListen(f: (String) -> Unit): Unit = js("window.addEventListener('storage', function (e) { if (e.key) f(e.key); })")

/** The browser's storage for this site, under the game's own prefix. */
object WebStore {
    private const val P = "spellcast/"
    /** Values that could not be written (private browsing, storage full) still last until the page closes. */
    private val memory = HashMap<String, String>()
    /** False once a write failed: the player is told that progress won't be kept. */
    var works = true
        private set

    fun get(k: String): String? = memory[k] ?: jsGet(P + k)
    fun put(k: String, v: String) { if (jsPut(P + k, v)) memory.remove(k) else { works = false; memory[k] = v } }
    fun remove(k: String) { memory.remove(k); jsRemove(P + k) }
    fun keys(): List<String> = ((0 until jsCount()).mapNotNull(::jsKey).filter { it.startsWith(P) }.map { it.removePrefix(P) } + memory.keys).distinct()
    fun onChange(f: (String) -> Unit) = jsListen { if (it.startsWith(P)) f(it.removePrefix(P)) }
}
