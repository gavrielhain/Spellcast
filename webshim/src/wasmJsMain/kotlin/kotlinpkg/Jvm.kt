package kotlin

// What the JVM always has at hand (java.lang), for the shared code. This package is always imported.

private fun jsNowMs(): Double = js("Date.now()")
private fun jsPerf(): Double = js("performance.now()")

object System {
    fun currentTimeMillis(): Long = jsNowMs().toLong()
    fun nanoTime(): Long = (jsPerf() * 1e6).toLong()
    fun getProperty(k: String): String? = null
    fun arraycopy(src: FloatArray, s: Int, dst: FloatArray, d: Int, n: Int) { src.copyInto(dst, d, s, s + n) }
    fun arraycopy(src: IntArray, s: Int, dst: IntArray, d: Int, n: Int) { src.copyInto(dst, d, s, s + n) }
    fun arraycopy(src: ByteArray, s: Int, dst: ByteArray, d: Int, n: Int) { src.copyInto(dst, d, s, s + n) }
}

object Math {
    const val PI = kotlin.math.PI
    fun toRadians(d: Double) = d / 180.0 * PI
    fun toDegrees(r: Double) = r * 180.0 / PI
    fun round(v: Float): Int = kotlin.math.floor(v + 0.5f).toInt()
    fun round(v: Double): Long = kotlin.math.floor(v + 0.5).toLong()
    fun pow(a: Double, b: Double) = powOf(a, b)
    fun floorMod(a: Int, b: Int) = a.mod(b)
    fun floorMod(a: Long, b: Int) = a.mod(b)
    fun floorMod(a: Long, b: Long) = a.mod(b)
    fun floorDiv(a: Int, b: Int) = a.floorDiv(b)
    fun floorDiv(a: Long, b: Long) = a.floorDiv(b)
    fun floor(d: Double) = kotlin.math.floor(d)
    fun random() = kotlin.random.Random.nextDouble()
}
private fun powOf(a: Double, b: Double): Double = js("Math.pow(a, b)")

fun interface Runnable { fun run() }

/** One thread: nothing to wait for. */
inline fun <R> synchronized(lock: Any, block: () -> R): R = block()
annotation class Synchronized

val kotlinx.coroutines.Dispatchers.IO: kotlinx.coroutines.CoroutineDispatcher get() = Default

annotation class Volatile

private fun jsLater(f: () -> Unit): Unit = js("{ setTimeout(f, 0); }")

/** The page has one thread: a "thread" is work done a moment later, after the current frame. */
class Thread(private val work: () -> Unit, val name: String = "main") {
    var priority = NORM_PRIORITY
    var isDaemon = false
    fun start() = jsLater(work)

    companion object {
        const val MIN_PRIORITY = 1
        const val NORM_PRIORITY = 5
        const val MAX_PRIORITY = 10
        private var handler: ((Thread, Throwable) -> Unit)? = null
        fun getDefaultUncaughtExceptionHandler(): UncaughtHandler? = null
        fun setDefaultUncaughtExceptionHandler(h: (Thread, Throwable) -> Unit) { handler = h }
        /** The page reports an error nobody caught. */
        fun uncaught(e: Throwable) { handler?.invoke(Thread({}), e) }
    }
}
fun interface UncaughtHandler { fun uncaughtException(t: Thread, e: Throwable) }

/** What the logs ask of a class. */
class JavaClass(val name: String) { val simpleName: String get() = name.substringAfterLast('.') }
val Any.javaClass: JavaClass get() = JavaClass(this::class.simpleName ?: "?")
val Throwable.stackTrace: List<String> get() = stackTraceToString().lines().drop(1)
fun Throwable.printStackTrace(w: java.io.PrintWriter) = w.println(stackTraceToString())

annotation class JvmStatic

class ThreadLocal<T> {
    private var v: T? = null
    fun get(): T? = v
    fun set(x: T?) { v = x }
}
