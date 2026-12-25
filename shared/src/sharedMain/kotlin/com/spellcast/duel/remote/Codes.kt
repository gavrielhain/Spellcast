package com.spellcast.duel.remote

import com.spellcast.duel.diag.Gate
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Gift codes that carry the gift itself. The rewards, the last date and the player they are for are
 * packed into the code and signed with Ed25519: the game holds only the public half of the key, so
 * it can check a code with no internet but nobody can make one with it.
 *
 *     SPELL1:  length · version · id (6) · last minute · player (0 or 8 bytes) · rewards · signature (64)
 *
 * The text uses letters, digits, '+' and '-' only (nothing a chat app turns into a link or into
 * bold text). Spaces, line breaks and whatever stands around the code in a message are ignored.
 */
object Codes {
    const val PREFIX = "SPELL1:"
    private const val VERSION = 1
    private const val ID_BYTES = 6
    private const val NAME_BYTES = 8
    private const val SIGNATURE_BYTES = 64
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-"
    private val DOMAIN = "spellcast code 1".encodeToByteArray()
    private const val MINUTE = 60_000L

    /** Checks the signatures (tests use a key of their own). */
    internal var key: ByteArray = Gate.hex("9dd299499d0ae744d1ecbf366cb33eb72dd0fbffa1ca3c32a5ffdfa2f0885781")

    /** A code's content. [expires]: the last moment (ms), or Long.MAX_VALUE; [name]: a mark of the only player it is for. */
    class Body(val id: ByteArray, val expires: Long, val name: ByteArray?, val pack: Pack, val newer: Boolean = false) {
        /** What a redeemed code is remembered by. */
        val key: String get() = "x" + Gate.toHex(id)
        fun isFor(player: String): Boolean = name == null || MessageDigest.isEqual(name, nameMark(id, player))
    }

    fun newId(): ByteArray = ByteArray(ID_BYTES).also { SecureRandom().nextBytes(it) }

    /** A new gift's content; [player] blank = anyone. */
    fun body(pack: Pack, expires: Long?, player: String, id: ByteArray = newId()): Body =
        Body(id, expires ?: Long.MAX_VALUE, if (player.isBlank()) null else nameMark(id, player), pack)

    /** The name isn't in the code, only a mark that this name fits. Capitals and extra spaces don't matter. */
    private fun nameMark(id: ByteArray, player: String): ByteArray =
        Gate.sha256(id, player.filter { it !in INVISIBLE }.trim().lowercase().split(Regex("\\s+")).joinToString(" ")).copyOf(NAME_BYTES)

    // ---------------------------------------------------------------- bytes

    fun bytes(b: Body): ByteArray = PackBytes.Out().apply {
        byte(VERSION)
        bytes(b.id)
        long(if (b.expires == Long.MAX_VALUE) 0L else b.expires / MINUTE)
        byte(if (b.name == null) 0 else 1)
        b.name?.let { bytes(it) }
        bytes(PackBytes.write(b.pack))
    }.done()

    /** Null when these bytes aren't a gift; [Body.newer] when they are from a newer version of the game. */
    fun read(b: ByteArray): Body? = try {
        val r = PackBytes.In(b)
        val version = r.byte()
        val id = r.bytes(ID_BYTES)
        if (version != VERSION) Body(id, Long.MAX_VALUE, null, Pack(), newer = true)
        else {
            val last = r.long()
            val name = if (r.byte() == 0) null else r.bytes(NAME_BYTES)
            PackBytes.read(r.rest())?.let { Body(id, if (last == 0L || last > Long.MAX_VALUE / MINUTE - 1) Long.MAX_VALUE else (last + 1) * MINUTE, name, it.pack, it.newer) }
        }
    } catch (e: IllegalArgumentException) {
        null
    }

    // ---------------------------------------------------------------- signed codes

    /** The whole code as text, signed with [seed] (the secret half; it never leaves the phone it was made on). */
    fun sign(b: Body, seed: ByteArray): String {
        val body = bytes(b)
        val all = PackBytes.Out().apply { int(body.size); bytes(body); bytes(Signer.sign(seed, DOMAIN + body)) }.done()
        return PREFIX + encode(all)
    }

    /** Whether [text] holds something that looks like a signed code (even a damaged one). */
    fun looksSigned(text: String): Boolean = PREFIX in squeeze(text)

    /** The gift in [text], or null when there is none or its signature is wrong. */
    fun open(text: String, publicKey: ByteArray = key): Body? {
        val s = squeeze(text)
        // A message may hold more than one; the first good one counts. Without the start it may still be whole.
        var at = s.indexOf(PREFIX)
        if (at < 0) return openAt(s, publicKey)
        while (at >= 0) { openAt(s.substring(at + PREFIX.length), publicKey)?.let { return it }; at = s.indexOf(PREFIX, at + 1) }
        return null
    }

    private fun openAt(s: String, publicKey: ByteArray): Body? = try {
        // The length comes first, so whatever follows the code in the message is left out.
        val r = PackBytes.In(decode(s.takeWhile { it in ALPHABET }))
        val body = r.bytes(r.int())
        if (Signer.verify(publicKey, DOMAIN + body, r.bytes(SIGNATURE_BYTES))) read(body) else null
    } catch (e: IllegalArgumentException) {
        null
    }

    // ---------------------------------------------------------------- text

    /** Marks that chat apps and keyboards put around text without showing them. */
    private const val INVISIBLE = "\u200B\u200C\u200D\u200E\u200F\u202A\u202B\u202C\u202D\u202E\u2060\u2066\u2067\u2068\u2069\uFEFF"
    private fun squeeze(text: String) = text.filterNot { it.isWhitespace() || it in INVISIBLE }

    fun encode(b: ByteArray): String = buildString {
        var bits = 0; var n = 0
        for (x in b) {
            bits = (bits shl 8) or (x.toInt() and 0xFF); n += 8
            while (n >= 6) { n -= 6; append(ALPHABET[(bits ushr n) and 63]) }
            bits = bits and 0xFFFF
        }
        if (n > 0) append(ALPHABET[(bits shl (6 - n)) and 63])
    }

    fun decode(s: String): ByteArray {
        val out = ByteArray(s.length * 6 / 8)
        var bits = 0; var n = 0; var i = 0
        for (c in s) {
            val v = ALPHABET.indexOf(c)
            require(v >= 0)
            bits = ((bits shl 6) or v) and 0xFFFFF; n += 6
            if (n >= 8) { n -= 8; if (i < out.size) out[i++] = (bits ushr n).toByte() }
        }
        return out
    }
}
