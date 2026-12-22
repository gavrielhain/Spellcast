package kotlin.text

import java.util.Locale

/** %s, %d, %f, %x and %%, with positions (%1$s), a width and a precision: all the game's texts use. */
fun String.format(vararg args: Any?): String = formatImpl(this, args)
fun String.format(l: Locale, vararg args: Any?): String = formatImpl(this, args)
fun String.Companion.format(f: String, vararg args: Any?): String = formatImpl(f, args)
fun String.Companion.format(l: Locale, f: String, vararg args: Any?): String = formatImpl(f, args)

private fun formatImpl(f: String, args: Array<out Any?>): String {
    if ('%' !in f) return f
    val sb = StringBuilder(f.length + 16)
    var i = 0
    var next = 0
    while (i < f.length) {
        val c = f[i++]
        if (c != '%') { sb.append(c); continue }
        var j = i
        while (j < f.length && f[j].let { it.isDigit() || it in "$-+ ,.0#" }) j++
        if (j >= f.length) throw IllegalArgumentException("Bad format: $f")
        var spec = f.substring(i, j)
        val conv = f[j]
        i = j + 1
        if (conv == '%') { sb.append('%'); continue }
        if (conv == 'n') { sb.append('\n'); continue }
        val at = spec.indexOf('$')
        val arg: Any? = if (at > 0) { val k = spec.substring(0, at).toInt(); spec = spec.substring(at + 1); args.getOrElse(k - 1) { throw IllegalArgumentException("Missing argument: $f") } }
            else args.getOrElse(next++) { throw IllegalArgumentException("Missing argument: $f") }
        val flags = spec.takeWhile { it in "-+ ,0#" }
        val rest = spec.drop(flags.length)
        val width = rest.substringBefore('.').toIntOrNull() ?: 0
        val prec = rest.substringAfter('.', "").toIntOrNull()
        var s = when (conv) {
            's', 'S' -> arg.toString().let { if (prec != null) it.take(prec) else it }.let { if (conv == 'S') it.uppercase() else it }
            'd' -> sign((arg as Number).toLong().toString(), flags)
            'x', 'X' -> when (arg) {
                is Byte -> (arg.toInt() and 0xFF).toString(16)
                is Int -> arg.toUInt().toString(16)
                else -> (arg as Long).toULong().toString(16)
            }.let { if (conv == 'X') it.uppercase() else it }
            'f' -> sign(fixed((arg as Number).toDouble(), prec ?: 6), flags)
            'c' -> arg.toString()
            else -> throw IllegalArgumentException("Bad format: $f")
        }
        if (s.length < width) s = when {
            '-' in flags -> s.padEnd(width)
            '0' in flags -> if (s[0] == '-' || s[0] == '+') s[0] + s.substring(1).padStart(width - 1, '0') else s.padStart(width, '0')
            else -> s.padStart(width)
        }
        sb.append(s)
    }
    return sb.toString()
}

private fun sign(s: String, flags: String): String {
    val neg = s.startsWith('-')
    var body = s.removePrefix("-")
    if (',' in flags) { val w = body.substringBefore('.'); body = w.reversed().chunked(3).joinToString(",").reversed() + body.substring(w.length) }
    return (if (neg) "-" else if ('+' in flags) "+" else if (' ' in flags) " " else "") + body
}

private operator fun Char.plus(s: String) = this.toString() + s

private fun fixed(d: Double, p: Int): String {
    if (d.isNaN()) return "NaN"
    if (d.isInfinite()) return if (d > 0) "Infinity" else "-Infinity"
    var f = 1.0
    repeat(p) { f *= 10 }
    // Half up, as Java does.
    val v = kotlin.math.floor(kotlin.math.abs(d) * f + 0.5)
    val s = v.toLong().toString().padStart(p + 1, '0')
    val out = if (p == 0) s else s.dropLast(p) + "." + s.takeLast(p)
    return if (d < 0) "-$out" else out
}

object Charsets { val UTF_8 = "UTF-8" }
fun String.toByteArray(charset: String = Charsets.UTF_8): ByteArray = encodeToByteArray()
fun String(b: ByteArray, charset: String): String = b.decodeToString()
fun String(b: ByteArray): String = b.decodeToString()
