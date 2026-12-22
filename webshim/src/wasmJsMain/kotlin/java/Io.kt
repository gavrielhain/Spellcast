package java.io

import webshim.WebStore

open class IOException(m: String? = null, cause: Throwable? = null) : Exception(m, cause)
class EOFException(m: String? = null) : IOException(m)
interface Closeable { fun close() }

open class ByteArrayInputStream(private val b: ByteArray, private var pos: Int = 0, len: Int = b.size - pos) {
    private val end = minOf(b.size, pos + len)
    fun read(): Int = if (pos < end) b[pos++].toInt() and 0xFF else -1
    fun available() = end - pos
}

class ByteArrayOutputStream(size: Int = 32) {
    private var b = ByteArray(maxOf(size, 16))
    private var n = 0
    fun write(v: Int) { if (n == b.size) b = b.copyOf(n * 2); b[n++] = v.toByte() }
    fun write(src: ByteArray) = write(src, 0, src.size)
    fun write(src: ByteArray, off: Int, len: Int) { for (i in off until off + len) write(src[i].toInt()) }
    fun size() = n
    fun toByteArray(): ByteArray = b.copyOf(n)
}

class DataOutputStream(private val o: ByteArrayOutputStream) {
    fun write(b: ByteArray) = o.write(b)
    fun write(b: ByteArray, off: Int, len: Int) = o.write(b, off, len)
    fun writeByte(v: Int) = o.write(v)
    fun writeBoolean(v: Boolean) = o.write(if (v) 1 else 0)
    fun writeShort(v: Int) { o.write(v ushr 8); o.write(v) }
    fun writeInt(v: Int) { writeShort(v ushr 16); writeShort(v) }
    fun writeLong(v: Long) { writeInt((v ushr 32).toInt()); writeInt(v.toInt()) }
    fun writeFloat(v: Float) = writeInt(v.toBits())
    fun writeDouble(v: Double) = writeLong(v.toBits())
    /** Java's own "modified UTF-8", so both sides read the same names. */
    fun writeUTF(s: String) {
        val t = ByteArrayOutputStream(s.length * 2)
        for (c in s) {
            val v = c.code
            when {
                v in 1..0x7F -> t.write(v)
                v <= 0x7FF -> { t.write(0xC0 or (v shr 6)); t.write(0x80 or (v and 0x3F)) }
                else -> { t.write(0xE0 or (v shr 12)); t.write(0x80 or ((v shr 6) and 0x3F)); t.write(0x80 or (v and 0x3F)) }
            }
        }
        if (t.size() > 65535) throw IOException("encoded string too long")
        writeShort(t.size()); o.write(t.toByteArray())
    }
    fun flush() {}
    fun close() {}
}

class DataInputStream(private val i: ByteArrayInputStream) {
    fun available() = i.available()
    fun readUnsignedByte(): Int = i.read().also { if (it < 0) throw EOFException() }
    fun readByte(): Byte = readUnsignedByte().toByte()
    fun readBoolean() = readUnsignedByte() != 0
    fun readUnsignedShort() = (readUnsignedByte() shl 8) or readUnsignedByte()
    fun readShort(): Short = readUnsignedShort().toShort()
    fun readInt() = (readUnsignedShort() shl 16) or readUnsignedShort()
    fun readLong() = (readInt().toLong() shl 32) or (readInt().toLong() and 0xFFFFFFFFL)
    fun readFloat() = Float.fromBits(readInt())
    fun readDouble() = Double.fromBits(readLong())
    fun readFully(b: ByteArray) { for (k in b.indices) b[k] = readByte() }
    fun readBytes(): ByteArray = ByteArray(available()).also { readFully(it) }
    fun readUTF(): String {
        val end = readUnsignedShort()
        val b = ByteArray(end); readFully(b)
        val sb = StringBuilder()
        var k = 0
        while (k < end) {
            val c = b[k].toInt() and 0xFF
            fun next(d: Int): Int = if (k + d < end) b[k + d].toInt() and 0x3F else throw IOException("malformed input")
            when {
                c < 0x80 -> { sb.append(c.toChar()); k++ }
                c shr 5 == 6 -> { sb.append((((c and 0x1F) shl 6) or next(1)).toChar()); k += 2 }
                c shr 4 == 14 -> { sb.append((((c and 0x0F) shl 12) or (next(1) shl 6) or next(2)).toChar()); k += 3 }
                else -> throw IOException("malformed input")
            }
        }
        return sb.toString()
    }
}

/** A "file" kept in the browser's storage, under its path. */
class File(path: String) {
    constructor(dir: File, name: String) : this(dir.path + "/" + name)
    val path: String = path
    val name: String get() = path.substringAfterLast('/')
    private val key get() = PREFIX + path
    fun exists(): Boolean = WebStore.get(key) != null
    fun mkdirs() = true
    fun length(): Long = WebStore.get(key)?.encodeToByteArray()?.size?.toLong() ?: 0L
    fun delete(): Boolean = exists().also { WebStore.remove(key) }
    fun readText(): String = WebStore.get(key) ?: throw IOException("No such file: $path")
    fun writeText(s: String) { WebStore.put(key, s) }
    fun listFiles(): Array<File>? = listFiles { true }
    fun listFiles(filter: (File) -> Boolean): Array<File>? =
        WebStore.keys().filter { it.startsWith("$key/") && '/' !in it.substring(key.length + 1) }.map { File(it.removePrefix(PREFIX)) }.filter(filter).toTypedArray()
    override fun equals(other: Any?) = other is File && other.path == path
    override fun hashCode() = path.hashCode()

    private companion object { const val PREFIX = "file:" }
}

class StringWriter {
    private val sb = StringBuilder()
    fun append(s: CharSequence?): StringWriter { sb.append(s); return this }
    fun append(c: Char): StringWriter { sb.append(c); return this }
    override fun toString() = sb.toString()
}
class PrintWriter(private val w: StringWriter) { fun println(s: String) { w.append(s).append('\n') } }
fun Throwable.printStackTrace(w: PrintWriter) = w.println(stackTraceToString())
