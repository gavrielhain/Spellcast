package javax.crypto

import java.security.Sha256
import javax.crypto.spec.PBEKeySpec

class SecretKey(val encoded: ByteArray)

/** PBKDF2 with HMAC-SHA256, giving the same bytes as Java's. */
class SecretKeyFactory private constructor() {
    fun generateSecret(s: PBEKeySpec): SecretKey {
        var key = s.password.concatToString().encodeToByteArray()
        if (key.size > 64) key = Sha256.hash(key)
        val m = IntArray(16)
        fun pad(x: Int): IntArray { Sha256.load(ByteArray(64) { ((if (it < key.size) key[it].toInt() else 0) xor x).toByte() }, 0, m); return Sha256.INIT.copyOf().also { Sha256.block(it, m) } }
        val inner = pad(0x36); val outer = pad(0x5c)
        // An 8-number hash as the last block of a 96-byte message.
        fun last(d: IntArray) { for (i in 0 until 8) m[i] = d[i]; m[8] = 1 shl 31; for (i in 9 until 15) m[i] = 0; m[15] = 96 * 8 }
        val out = ByteArray(s.keyLength / 8)
        var done = 0; var n = 1
        val u = IntArray(8); val h = IntArray(8)
        while (done < out.size) {
            val first = Sha256.finish(inner.copyOf(), s.salt + ByteArray(4) { (n ushr (24 - 8 * it)).toByte() }, 64)
            last(first); outer.copyInto(u); Sha256.block(u, m)
            val t = u.copyOf()
            for (r in 1 until s.iterationCount) {
                last(u); inner.copyInto(h); Sha256.block(h, m)
                last(h); outer.copyInto(u); Sha256.block(u, m)
                for (i in 0 until 8) t[i] = t[i] xor u[i]
            }
            val b = Sha256.bytes(t)
            val take = minOf(32, out.size - done)
            b.copyInto(out, done, 0, take); done += take; n++
        }
        return SecretKey(out)
    }
    companion object { fun getInstance(name: String): SecretKeyFactory { require(name == "PBKDF2WithHmacSHA256"); return SecretKeyFactory() } }
}
