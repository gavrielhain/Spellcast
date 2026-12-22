package java.util

object Arrays {
    fun fill(a: FloatArray, v: Float) = a.fill(v)
    fun fill(a: FloatArray, from: Int, to: Int, v: Float) = a.fill(v, from, to)
    fun fill(a: IntArray, v: Int) = a.fill(v)
    fun fill(a: BooleanArray, v: Boolean) = a.fill(v)
}

class Locale private constructor(val language: String) {
    fun toLanguageTag() = language
    companion object {
        val ROOT = Locale(""); val US = Locale("en"); val ENGLISH = US
        fun forLanguageTag(t: String) = Locale(t)
        fun getDefault() = US
    }
}

/** The same numbers as Java's Random, so drawings made from a seed look the same everywhere. */
class Random(seed: Long) {
    private var s = (seed xor 0x5DEECE66DL) and ((1L shl 48) - 1)
    private fun next(bits: Int): Int { s = (s * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1); return (s ushr (48 - bits)).toInt() }
    fun nextInt() = next(32)
    fun nextInt(bound: Int): Int {
        require(bound > 0)
        if (bound and -bound == bound) return ((bound * next(31).toLong()) shr 31).toInt()
        while (true) { val b = next(31); val v = b % bound; if (b - v + (bound - 1) >= 0) return v }
    }
    fun nextFloat() = next(24) / (1 shl 24).toFloat()
    fun nextDouble() = ((next(26).toLong() shl 27) + next(27)) * (1.0 / (1L shl 53).toDouble())
    fun nextBoolean() = next(1) != 0
}

class Date(val time: Long = kotlin.System.currentTimeMillis())

@OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
object Base64 {
    class Decoder { fun decode(s: String): ByteArray = kotlin.io.encoding.Base64.decode(s) }
    class Encoder { fun encodeToString(b: ByteArray): String = kotlin.io.encoding.Base64.encode(b) }
    fun getDecoder() = Decoder()
    fun getEncoder() = Encoder()
}
