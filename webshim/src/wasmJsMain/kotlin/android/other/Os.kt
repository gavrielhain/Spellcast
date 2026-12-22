package android.os

private fun jsPerf(): Double = js("performance.now()")
private fun later(f: () -> Unit, ms: Int): Int = js("setTimeout(f, ms)")
private fun cancel(id: Int): Unit = js("clearTimeout(id)")
private fun agent(): String = js("navigator.userAgent")

object SystemClock {
    fun uptimeMillis(): Long = jsPerf().toLong()
    fun elapsedRealtime(): Long = jsPerf().toLong()
}

class Looper private constructor() { companion object { private val main = Looper(); fun getMainLooper() = main; fun myLooper() = main } }

class Handler(l: Looper = Looper.getMainLooper()) {
    private val waiting = HashMap<Runnable, MutableList<Int>>()
    fun post(r: Runnable): Boolean = postDelayed(r, 0)
    fun postDelayed(r: Runnable, ms: Long): Boolean {
        var id = 0
        id = later({ waiting[r]?.remove(id); if (waiting[r]?.isEmpty() == true) waiting.remove(r); r.run() }, ms.toInt())
        waiting.getOrPut(r) { ArrayList() }.add(id)
        return true
    }
    fun removeCallbacks(r: Runnable) { waiting.remove(r)?.forEach { cancel(it) } }
    fun removeCallbacksAndMessages(t: Any?) { for (l in waiting.values) l.forEach { cancel(it) }; waiting.clear() }
}

object Build {
    const val FINGERPRINT = "web"
    const val MANUFACTURER = "Browser"
    val MODEL: String get() = agent()
    object VERSION { const val SDK_INT = 0; const val RELEASE = "web" }
    object VERSION_CODES { const val S = 31; const val TIRAMISU = 33 }
}
