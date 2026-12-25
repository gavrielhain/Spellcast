package com.spellcast.duel.diag

import com.spellcast.duel.remote.Codes
import com.spellcast.duel.remote.Signer
import java.security.MessageDigest

/**
 * The secret half of the key that signs codes. It is worked out on this device from the access code
 * (slowly, with a salt of its own), kept only in memory while the app is open, and never stored.
 */
object SignKey {
    private val SALT = Gate.hex("a2ec11be8278768765d35c8fb4bb7abd")
    /** Tests use fewer. */
    internal var rounds = 310_000
    @Volatile private var seed: ByteArray? = null

    val ready: Boolean get() = seed != null

    internal fun derive(code: String): ByteArray = Gate.derive(code.toCharArray(), SALT, rounds, 32)

    /** Works out the key (slow: off the main thread). A wrong code counts toward the same lock as the first field. */
    fun open(code: String): Extras.Result {
        if (Extras.lockedFor() > 0) return Extras.Result.LOCKED
        if (code.isEmpty() || code.length > 64) return Extras.Result.WRONG
        val s = derive(code)
        if (!MessageDigest.isEqual(Signer.publicKey(s), Codes.key)) { s.fill(0); return Extras.failed() }
        seed = s
        return Extras.Result.OPENED
    }

    /** The signed code of [b], or null while the key isn't open. */
    fun sign(b: Codes.Body): String? = seed?.let { Codes.sign(b, it) }

    fun forget() { seed?.fill(0); seed = null }
}
