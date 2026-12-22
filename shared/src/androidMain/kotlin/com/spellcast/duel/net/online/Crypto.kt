package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.spec.ECFieldFp
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.concurrent.thread

/** The arithmetic behind [Seal], by Android's own libraries. Answers come on the main thread, in order. */
internal object Crypto {
    const val PUBLIC_BYTES = 65
    private val rng = SecureRandom()
    private val main = Handler(Looper.getMainLooper())

    fun random(n: Int) = ByteArray(n).also { rng.nextBytes(it) }

    /** [public]: the point as 4, x, y (as browsers write it). */
    class Pair(internal val keys: KeyPair, val public: ByteArray)

    private fun <T> background(work: () -> T, done: (T) -> Unit) {
        thread(name = "seal") { val r = work(); main.post { done(r) } }
    }

    fun pbkdf2(password: ByteArray, salt: ByteArray, rounds: Int, bytes: Int, done: (ByteArray) -> Unit) = background({
        // Room codes are plain ASCII, so characters and bytes are the same.
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(password.decodeToString().toCharArray(), salt, rounds, bytes * 8)).encoded
    }, done)

    fun newPair(done: (Pair) -> Unit) = background({
        val k = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1"), rng) }.generateKeyPair()
        val w = (k.public as ECPublicKey).w
        Pair(k, byteArrayOf(4) + fixed(w.affineX) + fixed(w.affineY))
    }, done)

    /** The secret both sides reach (ECDH), stretched to [size] bytes (HKDF-SHA256); null for a bad key. */
    fun agree(mine: Pair, theirs: ByteArray, salt: ByteArray, info: ByteArray, size: Int, done: (ByteArray?) -> Unit) = background({
        try {
            val secret = KeyAgreement.getInstance("ECDH").run {
                init(mine.keys.private)
                doPhase(KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(point(theirs), curve)), true)
                generateSecret()
            }
            hkdf(secret, salt, info, size)
        } catch (e: Exception) {
            null
        }
    }, done)

    private val curve: ECParameterSpec by lazy {
        AlgorithmParameters.getInstance("EC").run { init(ECGenParameterSpec("secp256r1")); getParameterSpec(ECParameterSpec::class.java) }
    }

    /** Refuses anything that is not a point of the curve. */
    private fun point(b: ByteArray): ECPoint {
        require(b.size == PUBLIC_BYTES && b[0].toInt() == 4)
        val x = BigInteger(1, b.copyOfRange(1, 33))
        val y = BigInteger(1, b.copyOfRange(33, 65))
        val c = curve.curve
        val p = (c.field as ECFieldFp).p
        require(x < p && y < p)
        require(y.multiply(y).mod(p) == x.multiply(x).add(c.a).multiply(x).add(c.b).mod(p))
        return ECPoint(x, y)
    }

    private fun fixed(n: BigInteger): ByteArray {
        val b = n.toByteArray()
        return if (b.size >= 32) b.copyOfRange(b.size - 32, b.size) else ByteArray(32 - b.size) + b
    }

    private fun hkdf(secret: ByteArray, salt: ByteArray, info: ByteArray, size: Int): ByteArray {
        fun mac(key: ByteArray, data: ByteArray) = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "HmacSHA256")); doFinal(data) }
        val prk = mac(salt, secret)
        var out = ByteArray(0)
        var t = ByteArray(0)
        var i = 1
        while (out.size < size) { t = mac(prk, t + info + byteArrayOf(i.toByte())); out += t; i++ }
        return out.copyOf(size)
    }

    private fun gcm(mode: Int, key: ByteArray, nonce: ByteArray, about: ByteArray, data: ByteArray) =
        Cipher.getInstance("AES/GCM/NoPadding").run {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
            updateAAD(about)
            doFinal(data)
        }

    fun seal(key: ByteArray, nonce: ByteArray, about: ByteArray, plain: ByteArray, done: (ByteArray) -> Unit) =
        done(gcm(Cipher.ENCRYPT_MODE, key, nonce, about, plain))

    /** Null when it was not sealed with this key, or was changed on the way. */
    fun open(key: ByteArray, nonce: ByteArray, about: ByteArray, sealed: ByteArray, done: (ByteArray?) -> Unit) =
        done(try { gcm(Cipher.DECRYPT_MODE, key, nonce, about, sealed) } catch (e: java.security.GeneralSecurityException) { null })
}
