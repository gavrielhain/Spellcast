package java.text

import java.util.Date
import java.util.Locale

/** Both of the game's languages group with "," and use "." for decimals. */
class NumberFormat private constructor(max: Int) {
    var isGroupingUsed = true
    var maximumFractionDigits = max
    var minimumFractionDigits = 0
    var roundingMode: java.math.RoundingMode = java.math.RoundingMode.HALF_EVEN

    fun format(n: Long): String = (if (n < 0) "-" else "") + group(n.toString().removePrefix("-"))
    fun format(d: Double): String {
        var f = 1.0
        repeat(maximumFractionDigits) { f *= 10 }
        val scaled = when (roundingMode) {
            java.math.RoundingMode.DOWN -> kotlin.math.truncate(d * f + (if (d >= 0) 1e-9 else -1e-9))
            java.math.RoundingMode.FLOOR -> kotlin.math.floor(d * f + 1e-9)
            java.math.RoundingMode.HALF_EVEN -> kotlin.math.round(d * f)
            else -> kotlin.math.floor(kotlin.math.abs(d) * f + 0.5) * (if (d < 0) -1 else 1)
        }.toLong()
        val s = kotlin.math.abs(scaled).toString().padStart(maximumFractionDigits + 1, '0')
        val whole = s.dropLast(maximumFractionDigits)
        var frac = s.takeLast(maximumFractionDigits)
        while (frac.length > minimumFractionDigits && frac.endsWith('0')) frac = frac.dropLast(1)
        return (if (scaled < 0) "-" else "") + group(whole) + if (frac.isEmpty()) "" else ".$frac"
    }
    private fun group(s: String) = if (!isGroupingUsed) s else s.reversed().chunked(3).joinToString(",").reversed()

    companion object {
        fun getIntegerInstance(l: Locale) = NumberFormat(0)
        fun getNumberInstance(l: Locale) = NumberFormat(3)
    }
}

private fun jsNormalize(s: String): String = js("s.normalize('NFC')")
object Normalizer {
    enum class Form { NFC }
    fun normalize(s: CharSequence, f: Form): String = jsNormalize(s.toString())
}

/** Only the one pattern the game uses: yyyy-MM-dd HH:mm. */
class SimpleDateFormat(pattern: String, l: Locale) {
    fun format(d: Date): String = java.time.Instant.ofEpochMilli(d.time).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
        .let { "${it.toLocalDate()} ${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}" }
}
