package com.spellcast.duel.net.online

/**
 * What keeps an online room private. Everything that passes through a broker is sealed:
 *
 * - The room code makes (with many rounds of PBKDF2) the name of the meeting place and a key that
 *   seals the greeting, so only someone who was given the code can even say hello.
 * - In the greeting both sides swap one-time public keys (ECDH P-256). Together with the code's key
 *   they make a new random key for each direction, known only to these two devices. Even someone
 *   who recorded everything and learned the code later cannot read the game.
 * - Every message is sealed with AES-256-GCM under a counter that never repeats: nothing can be
 *   read, changed, or played again.
 *
 * The arithmetic is the platform's own ([Crypto]: Android's javax.crypto, the browser's WebCrypto).
 */
internal object Seal {
    /** No letters or digits that look alike (0/O, 1/I/L, 5/S, 2/Z, 8/B). */
    const val ALPHABET = "3467ACDEFGHJKMNPQRTUVWXY9"
    const val CODE_LENGTH = 7
    const val ROUNDS = 100_000
    private val SALT = "spellcast online room v1".encodeToByteArray()

    fun random(n: Int): ByteArray = Crypto.random(n)
    fun hex(b: ByteArray) = b.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    /** What a code leads to, told by its first letter, so a code typed or tapped anywhere opens the right screen. */
    fun isGroup(code: String) = code.isNotEmpty() && ALPHABET.indexOf(code[0]) % 2 == 1

    fun newCode(group: Boolean = false): String {
        val out = StringBuilder()
        // Bytes past the last whole multiple are thrown away, so every letter is as likely.
        while (out.length < CODE_LENGTH) for (b in random(16)) {
            val v = b.toInt() and 0xFF
            if (v >= 256 / ALPHABET.length * ALPHABET.length || out.length >= CODE_LENGTH) continue
            if (out.isNotEmpty() || (v % ALPHABET.length) % 2 == (if (group) 1 else 0)) out.append(ALPHABET[v % ALPHABET.length])
        }
        return out.toString()
    }

    /** What the player typed as a code: capitals, no spaces or dashes, whatever language the keyboard is in. */
    fun clean(typed: String): String = typed.uppercase().map { c -> HEBREW_KEYS.indexOf(c).let { if (it >= 0) LATIN_KEYS[it] else c } }
        .filter { it in ALPHABET }.joinToString("").take(CODE_LENGTH)
    /** The same keys on a Hebrew and on an English keyboard. */
    private const val HEBREW_KEYS = "קראטוןםפשדגכעיחלךזסבהנמצ"
    private const val LATIN_KEYS = "ERTYUIOPASDFGHJKLZXCVBNM"

    class Room(val key: ByteArray, val place: String) {
        val hostTopic get() = "spellcast/v1/$place/h"
        /** Where a player hears calls from friends (see [Invites]). */
        val inbox get() = "spellcast/v1/$place/i"
        fun guestTopic(id: String) = "spellcast/v1/$place/g/$id"
    }

    fun room(code: String, done: (Room) -> Unit) = Crypto.pbkdf2(code.encodeToByteArray(), SALT, ROUNDS, 48) { k ->
        done(Room(k.copyOf(32), hex(k.copyOfRange(32, 48))))
    }

    /** The two one-way keys of a pair of devices, from their greeting. */
    fun sessionKeys(pair: Crypto.Pair, theirs: ByteArray, room: Room, guestPub: ByteArray, hostPub: ByteArray, guestNonce: ByteArray, hostNonce: ByteArray, done: (toHost: ByteArray, toGuest: ByteArray) -> Unit, failed: () -> Unit) =
        Crypto.agree(pair, theirs, salt = room.key, info = guestPub + hostPub + guestNonce + hostNonce, size = 64) { k ->
            if (k == null) failed() else done(k.copyOf(32), k.copyOfRange(32, 64))
        }

    /** A greeting: a random nonce, then the sealed text. */
    fun sealHello(room: Room, kind: Int, about: ByteArray, plain: ByteArray, done: (ByteArray) -> Unit) {
        val nonce = random(12)
        Crypto.seal(room.key, nonce, byteArrayOf(kind.toByte()) + about, plain) { done(byteArrayOf(kind.toByte()) + nonce + it) }
    }

    fun openHello(room: Room, data: ByteArray, about: ByteArray, done: (ByteArray?) -> Unit) {
        if (data.size < 1 + 12 + 16) { done(null); return }
        Crypto.open(room.key, data.copyOfRange(1, 13), byteArrayOf(data[0]) + about, data.copyOfRange(13, data.size), done)
    }

    /** Seals what goes one way, numbering every message. */
    class Out(private val key: ByteArray) {
        private var n = 0L
        fun seal(head: ByteArray, plain: ByteArray, done: (ByteArray) -> Unit) {
            val count = number(++n)
            Crypto.seal(key, ByteArray(4) + count, head, plain) { done(head + count + it) }
        }
    }

    /** Opens what comes one way; a message that was already seen, or is too old to tell, is dropped. */
    class In(private val key: ByteArray) {
        private var top = 0L
        private var seen = 0L // Bit i: number top-i was seen.

        fun open(headSize: Int, data: ByteArray, done: (ByteArray) -> Unit) {
            if (data.size < headSize + 8 + 16) return
            val count = data.copyOfRange(headSize, headSize + 8)
            var n = 0L
            for (b in count) n = (n shl 8) or (b.toLong() and 0xFF)
            if (!fresh(n)) return
            Crypto.open(key, ByteArray(4) + count, data.copyOf(headSize), data.copyOfRange(headSize + 8, data.size)) { p ->
                if (p != null && fresh(n)) { mark(n); done(p) }
            }
        }

        private fun fresh(n: Long) = n > top || (n > 0 && top - n < 64 && seen and (1L shl (top - n).toInt()) == 0L)
        private fun mark(n: Long) {
            if (n > top) {
                val by = n - top
                seen = if (by >= 64) 0L else seen shl by.toInt()
                top = n
            }
            seen = seen or (1L shl (top - n).toInt())
        }
    }

    private fun number(n: Long) = ByteArray(8) { (n shr (56 - 8 * it)).toByte() }
}
