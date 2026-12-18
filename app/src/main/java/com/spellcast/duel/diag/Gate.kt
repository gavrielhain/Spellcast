package com.spellcast.duel.diag

import java.security.MessageDigest
import java.text.Normalizer
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Checks a profile name and an access code against salted hashes only (the values themselves are
 * never stored). The code uses PBKDF2-HMAC-SHA256 with many rounds, compared in constant time; it
 * is slow on purpose, so call [codeMatches] off the main thread.
 */
class Gate(
    private val nameSalt: ByteArray,
    private val nameHash: ByteArray,
    private val codeSalt: ByteArray,
    private val codeHash: ByteArray,
    private val rounds: Int,
) {
    fun nameMatches(name: String): Boolean {
        if (name.isBlank()) return false
        return MessageDigest.isEqual(sha256(nameSalt, name), nameHash)
    }

    fun codeMatches(code: String): Boolean {
        if (code.isEmpty() || code.length > 64) return false
        return MessageDigest.isEqual(derive(code.toCharArray(), codeSalt, rounds, codeHash.size), codeHash)
    }

    companion object {
        val DEFAULT = Gate(
            hex("666651df978af66329341d39c962d477"),
            hex("250609a691265407f88b4d453c29e5ad867633b474f8c780da0f27b603888c8a"),
            hex("3fab470cea803328361f9f03c72e50fa"),
            hex("adf9158ac731b3446dfe768f2ee2fe01fd7d7a6eb65e16798d3163266c0892b6"),
            310_000,
        )

        fun derive(code: CharArray, salt: ByteArray, rounds: Int, bytes: Int): ByteArray {
            val spec = PBEKeySpec(code, salt, rounds, bytes * 8)
            try {
                return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }

        fun sha256(salt: ByteArray, text: String): ByteArray =
            MessageDigest.getInstance("SHA-256").digest(salt + Normalizer.normalize(text.trim(), Normalizer.Form.NFC).toByteArray(Charsets.UTF_8))

        fun hex(s: String): ByteArray = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

        fun toHex(b: ByteArray): String = b.joinToString("") { "%02x".format(it) }
    }
}
