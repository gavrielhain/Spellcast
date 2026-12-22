package java.security

class MessageDigest private constructor() {
    fun digest(b: ByteArray): ByteArray = Sha256.hash(b)
    companion object {
        fun getInstance(name: String): MessageDigest { require(name == "SHA-256"); return MessageDigest() }
        /** Compares without stopping at the first difference. */
        fun isEqual(a: ByteArray, b: ByteArray): Boolean {
            if (a.size != b.size) return false
            var d = 0
            for (i in a.indices) d = d or (a[i].toInt() xor b[i].toInt())
            return d == 0
        }
    }
}

private fun jsRandomInt(): Int = js("crypto.getRandomValues(new Int32Array(1))[0]")
class SecureRandom {
    fun nextBytes(b: ByteArray) { for (i in b.indices) b[i] = jsRandomInt().toByte() }
    fun nextInt(bound: Int): Int = ((jsRandomInt().toLong() and 0xFFFFFFFFL) % bound).toInt()
    fun nextInt(): Int = jsRandomInt()
}

/** SHA-256, written out so key stretching can reuse half-done states and stay quick. */
object Sha256 {
    private val K = intArrayOf(
        0x428a2f98, 0x71374491, -0x4a3f0431, -0x164a245b, 0x3956c25b, 0x59f111f1, -0x6dc07d5c, -0x54e3a12b,
        -0x27f85568, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, -0x7f214e02, -0x6423f959, -0x3e640e8c,
        -0x1b64963f, -0x1041b87a, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        -0x67c1aeae, -0x57ce3993, -0x4ffcd838, -0x40a68039, -0x391ff40d, -0x2a586eb9, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, -0x7e3d36d2, -0x6d8dd37b,
        -0x5d40175f, -0x57e599b5, -0x3db47490, -0x3893ae5d, -0x2e6d17e7, -0x2966f9dc, -0xbf1ca7b, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, -0x7b3787ec, -0x7338fdf8, -0x6f410006, -0x5baf9315, -0x41065c09, -0x398e870e,
    )
    val INIT = intArrayOf(0x6a09e667, -0x4498517b, 0x3c6ef372, -0x5ab00ac6, 0x510e527f, -0x64fa9774, 0x1f83d9ab, 0x5be0cd19)
    private val w = IntArray(64)

    /** One 64-byte block, already as 16 numbers in the first part of [m]. */
    fun block(h: IntArray, m: IntArray) {
        val w = w; val k = K
        for (i in 0 until 16) w[i] = m[i]
        for (i in 16 until 64) {
            val x = w[i - 15]; val y = w[i - 2]
            w[i] = w[i - 16] + (x.rotateRight(7) xor x.rotateRight(18) xor (x ushr 3)) + w[i - 7] + (y.rotateRight(17) xor y.rotateRight(19) xor (y ushr 10))
        }
        var a = h[0]; var b = h[1]; var c = h[2]; var d = h[3]; var e = h[4]; var f = h[5]; var g = h[6]; var hh = h[7]
        for (i in 0 until 64) {
            val t1 = hh + (e.rotateRight(6) xor e.rotateRight(11) xor e.rotateRight(25)) + ((e and f) xor (e.inv() and g)) + k[i] + w[i]
            val t2 = (a.rotateRight(2) xor a.rotateRight(13) xor a.rotateRight(22)) + ((a and b) xor (a and c) xor (b and c))
            hh = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2
        }
        h[0] += a; h[1] += b; h[2] += c; h[3] += d; h[4] += e; h[5] += f; h[6] += g; h[7] += hh
    }

    /** Continues [h] (with [before] bytes already in it) over [b] to the end. */
    fun finish(h: IntArray, b: ByteArray, before: Int = 0): IntArray {
        val total = (before + b.size).toLong() * 8
        val padded = ByteArray((b.size + 9 + 63) / 64 * 64)
        b.copyInto(padded)
        padded[b.size] = 0x80.toByte()
        for (i in 0 until 8) padded[padded.size - 1 - i] = (total ushr (8 * i)).toByte()
        val m = IntArray(16)
        for (o in padded.indices step 64) { load(padded, o, m); block(h, m) }
        return h
    }
    fun load(b: ByteArray, o: Int, m: IntArray) {
        for (i in 0 until 16) { val j = o + i * 4; m[i] = (b[j].toInt() shl 24) or ((b[j + 1].toInt() and 255) shl 16) or ((b[j + 2].toInt() and 255) shl 8) or (b[j + 3].toInt() and 255) }
    }
    fun bytes(h: IntArray) = ByteArray(32) { (h[it / 4] ushr (24 - 8 * (it % 4))).toByte() }
    fun hash(b: ByteArray): ByteArray = bytes(finish(INIT.copyOf(), b))
}
