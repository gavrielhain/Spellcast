package com.spellcast.duel.net.online

import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.khronos.webgl.toInt8Array

private fun jsRandom(b: Int8Array): Unit = js("{ crypto.getRandomValues(b); }")
private fun jsPbkdf2(p: Int8Array, salt: Int8Array, rounds: Int, bytes: Int, done: (JsAny?) -> Unit): Unit = js("window.scSeal.pbkdf2(p, salt, rounds, bytes, done)")
private fun jsPair(done: (JsAny, JsAny) -> Unit): Unit = js("window.scSeal.pair(done)")
private fun jsAgree(pair: JsAny, theirs: Int8Array, salt: Int8Array, info: Int8Array, bytes: Int, done: (JsAny?) -> Unit): Unit = js("window.scSeal.agree(pair, theirs, salt, info, bytes, done)")
private fun jsGcm(seal: Boolean, key: Int8Array, nonce: Int8Array, about: Int8Array, data: Int8Array, done: (JsAny?) -> Unit): Unit = js("window.scSeal.gcm(seal, key, nonce, about, data, done)")
private fun bytes(b: JsAny): Int8Array = js("new Int8Array(b)")

/** The arithmetic behind [Seal], by the browser's own WebCrypto (see page.js). Answers come in order. */
internal object Crypto {
    const val PUBLIC_BYTES = 65

    fun random(n: Int): ByteArray = Int8Array(n).also { jsRandom(it) }.toByteArray()

    class Pair(internal val keys: JsAny, val public: ByteArray)

    fun pbkdf2(password: ByteArray, salt: ByteArray, rounds: Int, bytes: Int, done: (ByteArray) -> Unit) =
        jsPbkdf2(password.toInt8Array(), salt.toInt8Array(), rounds, bytes) { b -> if (b != null) done(bytes(b).toByteArray()) }

    fun newPair(done: (Pair) -> Unit) = jsPair { k, pub -> done(Pair(k, bytes(pub).toByteArray())) }

    fun agree(mine: Pair, theirs: ByteArray, salt: ByteArray, info: ByteArray, size: Int, done: (ByteArray?) -> Unit) =
        jsAgree(mine.keys, theirs.toInt8Array(), salt.toInt8Array(), info.toInt8Array(), size) { b -> done(b?.let { bytes(it).toByteArray() }) }

    fun seal(key: ByteArray, nonce: ByteArray, about: ByteArray, plain: ByteArray, done: (ByteArray) -> Unit) =
        jsGcm(true, key.toInt8Array(), nonce.toInt8Array(), about.toInt8Array(), plain.toInt8Array()) { b -> if (b != null) done(bytes(b).toByteArray()) }

    fun open(key: ByteArray, nonce: ByteArray, about: ByteArray, sealed: ByteArray, done: (ByteArray?) -> Unit) =
        jsGcm(false, key.toInt8Array(), nonce.toInt8Array(), about.toInt8Array(), sealed.toInt8Array()) { b -> done(b?.let { bytes(it).toByteArray() }) }
}
