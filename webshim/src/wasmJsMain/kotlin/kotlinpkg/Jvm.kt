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
