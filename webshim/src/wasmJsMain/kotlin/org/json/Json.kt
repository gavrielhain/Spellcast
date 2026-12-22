package org.json

/** org.json as Android has it: insertion order kept, whole doubles written as "1", loose conversions. */
class JSONException(m: String) : RuntimeException(m)

private fun strOf(v: Any?): String = when (v) {
    is Double -> num(v)
    is Float -> num(v.toDouble())
    null -> "null"
    else -> v.toString()
}

private fun num(d: Double): String {
    if (!d.isFinite()) throw JSONException("Forbidden numeric value: $d")
    if (d == 0.0 && 1.0 / d < 0) return "-0"
    val l = d.toLong()
    return if (l.toDouble() == d) l.toString() else d.toString()
}

private fun toD(v: Any?): Double? = when (v) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull(); else -> null }
private fun toI(v: Any?): Int? = when (v) { is Int -> v; is Number -> v.toDouble().toInt(); is String -> v.toDoubleOrNull()?.toInt(); else -> null }
private fun toL(v: Any?): Long? = when (v) { is Long -> v; is Int -> v.toLong(); is Number -> v.toDouble().toLong(); is String -> v.toLongOrNull() ?: v.toDoubleOrNull()?.toLong(); else -> null }
private fun toB(v: Any?): Boolean? = when (v) { is Boolean -> v; is String -> when { v.equals("true", true) -> true; v.equals("false", true) -> false; else -> null }; else -> null }

private fun quote(s: String, sb: StringBuilder) {
    sb.append('"')
    for (c in s) when (c) {
        '"', '\\' -> sb.append('\\').append(c)
        '/' -> sb.append("\\/")
        '\t' -> sb.append("\\t")
        '\b' -> sb.append("\\b")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\u000C' -> sb.append("\\f")
        else -> if (c <= '\u001F') sb.append("\\u").append(c.code.toString(16).padStart(4, '0')) else sb.append(c)
    }
    sb.append('"')
}

private fun write(v: Any?, sb: StringBuilder, indent: Int, level: Int) {
    when (v) {
        null, JSONObject.NULL -> sb.append("null")
        is JSONObject -> v.write(sb, indent, level)
        is JSONArray -> v.write(sb, indent, level)
        is Boolean -> sb.append(v.toString())
        is Double, is Float -> sb.append(strOf(v))
        is Number -> sb.append(v.toString())
        else -> quote(v.toString(), sb)
    }
}

private fun newline(sb: StringBuilder, indent: Int, level: Int) {
    if (indent == 0) return
    sb.append('\n')
    repeat(indent * level) { sb.append(' ') }
}

private fun wrap(v: Any?): Any = when (v) {
    null -> JSONObject.NULL
    is Map<*, *> -> JSONObject(v)
    is Collection<*> -> JSONArray(v)
    else -> v
}

class JSONObject() {
    private val map = LinkedHashMap<String, Any>()

    constructor(text: String) : this() {
        val v = JSONTokener(text).nextValue()
        if (v !is JSONObject) throw JSONException("Value cannot be converted to JSONObject")
        map.putAll(v.map)
    }
    constructor(src: Map<*, *>) : this() { for ((k, v) in src) map[k.toString()] = wrap(v) }

    fun put(k: String, v: Any?): JSONObject {
        if (v == null) map.remove(k)
        else {
            if (v is Double) num(v)
            map[k] = if (v is Float) v.toDouble() else v
        }
        return this
    }
    fun putOpt(k: String, v: Any?): JSONObject = if (v == null) this else put(k, v)
    fun remove(k: String): Any? = map.remove(k)
    fun has(k: String) = map.containsKey(k)
    fun isNull(k: String) = map[k].let { it == null || it === NULL }
    fun opt(k: String): Any? = map[k]
    fun get(k: String): Any = map[k] ?: throw JSONException("No value for $k")
    fun length() = map.size
    fun keys(): Iterator<String> = map.keys.toList().iterator()
    fun names(): JSONArray? = if (map.isEmpty()) null else JSONArray(map.keys)

    private fun <T> need(k: String, what: String, f: (Any?) -> T?): T = f(get(k)) ?: throw JSONException("Value at $k cannot be converted to $what")
    fun getString(k: String): String = strOf(get(k))
    fun getInt(k: String): Int = need(k, "int", ::toI)
    fun getLong(k: String): Long = need(k, "long", ::toL)
    fun getDouble(k: String): Double = need(k, "double", ::toD)
    fun getBoolean(k: String): Boolean = need(k, "boolean", ::toB)
    fun getJSONObject(k: String): JSONObject = need(k, "JSONObject") { it as? JSONObject }
    fun getJSONArray(k: String): JSONArray = need(k, "JSONArray") { it as? JSONArray }

    fun optString(k: String, d: String = ""): String = map[k]?.let(::strOf) ?: d
    fun optInt(k: String, d: Int = 0): Int = toI(map[k]) ?: d
    fun optLong(k: String, d: Long = 0L): Long = toL(map[k]) ?: d
    fun optDouble(k: String, d: Double = Double.NaN): Double = toD(map[k]) ?: d
    fun optBoolean(k: String, d: Boolean = false): Boolean = toB(map[k]) ?: d
    fun optJSONObject(k: String): JSONObject? = map[k] as? JSONObject
    fun optJSONArray(k: String): JSONArray? = map[k] as? JSONArray

    internal fun write(sb: StringBuilder, indent: Int, level: Int) {
        sb.append('{')
        var first = true
        for ((k, v) in map) {
            if (!first) sb.append(',')
            first = false
            newline(sb, indent, level + 1)
            quote(k, sb)
            sb.append(if (indent > 0) ": " else ":")
            write(v, sb, indent, level + 1)
        }
        if (map.isNotEmpty()) newline(sb, indent, level)
        sb.append('}')
    }
    override fun toString(): String = StringBuilder().also { write(it, 0, 0) }.toString()
    fun toString(indent: Int): String = StringBuilder().also { write(it, indent, 0) }.toString()

    companion object {
        val NULL: Any = object { override fun toString() = "null" }
        fun quote(s: String?): String = StringBuilder().also { quote(s ?: "", it) }.toString()
    }
}

class JSONArray() {
    private val list = ArrayList<Any>()

    constructor(text: String) : this() {
        val v = JSONTokener(text).nextValue()
        if (v !is JSONArray) throw JSONException("Value cannot be converted to JSONArray")
        list.addAll(v.list)
    }
    constructor(src: Collection<*>) : this() { for (v in src) list.add(wrap(v)) }

    fun put(v: Any?): JSONArray { if (v is Double) num(v); list.add(if (v is Float) v.toDouble() else v ?: JSONObject.NULL); return this }
    fun put(i: Int, v: Any?): JSONArray { while (list.size <= i) list.add(JSONObject.NULL); list[i] = v ?: JSONObject.NULL; return this }
    fun remove(i: Int): Any? = if (i in list.indices) list.removeAt(i) else null
    fun length() = list.size
    fun opt(i: Int): Any? = list.getOrNull(i)
    fun isNull(i: Int) = opt(i).let { it == null || it === JSONObject.NULL }
    fun get(i: Int): Any = list.getOrNull(i) ?: throw JSONException("Index $i out of range [0..${list.size})")
    private fun <T> need(i: Int, what: String, f: (Any?) -> T?): T = f(get(i)) ?: throw JSONException("Value at $i cannot be converted to $what")
    fun getString(i: Int): String = strOf(get(i))
    fun getInt(i: Int): Int = need(i, "int", ::toI)
    fun getLong(i: Int): Long = need(i, "long", ::toL)
    fun getDouble(i: Int): Double = need(i, "double", ::toD)
    fun getBoolean(i: Int): Boolean = need(i, "boolean", ::toB)
    fun getJSONObject(i: Int): JSONObject = need(i, "JSONObject") { it as? JSONObject }
    fun getJSONArray(i: Int): JSONArray = need(i, "JSONArray") { it as? JSONArray }
    fun optString(i: Int, d: String = ""): String = opt(i)?.let(::strOf) ?: d
    fun optInt(i: Int, d: Int = 0): Int = toI(opt(i)) ?: d
    fun optLong(i: Int, d: Long = 0L): Long = toL(opt(i)) ?: d
    fun optDouble(i: Int, d: Double = Double.NaN): Double = toD(opt(i)) ?: d
    fun optBoolean(i: Int, d: Boolean = false): Boolean = toB(opt(i)) ?: d
    fun optJSONObject(i: Int): JSONObject? = opt(i) as? JSONObject
    fun optJSONArray(i: Int): JSONArray? = opt(i) as? JSONArray

    internal fun write(sb: StringBuilder, indent: Int, level: Int) {
        sb.append('[')
        for ((i, v) in list.withIndex()) {
            if (i > 0) sb.append(',')
            newline(sb, indent, level + 1)
            write(v, sb, indent, level + 1)
        }
        if (list.isNotEmpty()) newline(sb, indent, level)
        sb.append(']')
    }
    override fun toString(): String = StringBuilder().also { write(it, 0, 0) }.toString()
    fun toString(indent: Int): String = StringBuilder().also { write(it, indent, 0) }.toString()
}

/** A lenient reader, like Android's: comments, single quotes and bare words are accepted. */
class JSONTokener(private val s: String) {
    private var i = 0
    private var depth = 0

    private fun skip(): Char {
        while (i < s.length) {
            val c = s[i]
            when {
                c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\uFEFF' -> i++
                c == '/' && s.getOrNull(i + 1) == '*' -> { val e = s.indexOf("*/", i + 2); if (e < 0) fail("Unterminated comment"); i = e + 2 }
                c == '/' && s.getOrNull(i + 1) == '/' || c == '#' -> { val e = s.indexOf('\n', i); i = if (e < 0) s.length else e }
                else -> return c
            }
        }
        return '\u0000'
    }
    private fun fail(m: String): Nothing = throw JSONException("$m at character $i")

    fun nextValue(): Any {
        val c = skip()
        if (i >= s.length) fail("End of input")
        return when (c) {
            '{' -> { i++; obj() }
            '[' -> { i++; arr() }
            '"', '\'' -> { i++; string(c) }
            else -> literal()
        }
    }

    private fun obj(): JSONObject {
        if (++depth > 200) fail("Nested too deeply")
        val o = JSONObject()
        if (skip() == '}') { i++; depth--; return o }
        while (true) {
            val k = nextValue()
            if (k === JSONObject.NULL || k is JSONObject || k is JSONArray) fail("Names cannot be this")
            val sep = skip()
            if (sep != ':' && sep != '=') fail("Expected ':' after $k")
            i++
            if (sep == '=' && s.getOrNull(i) == '>') i++
            o.put(if (k is String) k else strOf(k), nextValue())
            when (skip()) {
                '}' -> { i++; depth--; return o }
                ',', ';' -> { i++; if (skip() == '}') { i++; depth--; return o } }
                else -> fail("Unterminated object")
            }
        }
    }

    private fun arr(): JSONArray {
        if (++depth > 200) fail("Nested too deeply")
        val a = JSONArray()
        if (skip() == ']') { i++; depth--; return a }
        while (true) {
            a.put(nextValue())
            when (skip()) {
                ']' -> { i++; depth--; return a }
                ',', ';' -> { i++; if (skip() == ']') { i++; depth--; return a } }
                else -> fail("Unterminated array")
            }
        }
    }

    private fun string(q: Char): String {
        var start = i
        var sb: StringBuilder? = null
        while (i < s.length) {
            val c = s[i++]
            if (c == q) return if (sb == null) s.substring(start, i - 1) else sb.append(s, start, i - 1).toString()
            if (c == '\\') {
                if (i >= s.length) break
                val b = sb ?: StringBuilder().also { sb = it }
                b.append(s, start, i - 1)
                when (val e = s[i++]) {
                    'u' -> { if (i + 4 > s.length) fail("Unterminated escape"); b.append((s.substring(i, i + 4).toIntOrNull(16) ?: fail("Invalid escape")).toChar()); i += 4 }
                    't' -> b.append('\t'); 'b' -> b.append('\b'); 'n' -> b.append('\n'); 'r' -> b.append('\r'); 'f' -> b.append('\u000C')
                    else -> b.append(e)
                }
                start = i
            }
        }
        fail("Unterminated string")
    }

    private fun literal(): Any {
        val start = i
        while (i < s.length && s[i] !in "{}[]/\\:,=;# \t\n\r\u000C") i++
        val w = s.substring(start, i)
        if (w.isEmpty()) fail("Expected literal value")
        if (w.equals("null", true)) return JSONObject.NULL
        if (w.equals("true", true)) return true
        if (w.equals("false", true)) return false
        if ('.' !in w) {
            (if (w.startsWith("0x") || w.startsWith("0X")) w.substring(2).toLongOrNull(16) else w.toLongOrNull())
                ?.let { return if (it in Int.MIN_VALUE..Int.MAX_VALUE) it.toInt() else it }
        }
        if (w[0].isDigit() || w[0] == '-' || w[0] == '+' || w[0] == '.') w.toDoubleOrNull()?.let { return it }
        return w
    }
}
