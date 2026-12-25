package com.spellcast.duel.remote

import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.khronos.webgl.set

private fun js(b: ByteArray) = Uint8Array(b.size).also { a -> for (i in b.indices) a[i] = b[i] }
private fun kt(a: Uint8Array) = ByteArray(a.length) { a[it] }
private fun jsVerify(c: Curve, s: Uint8Array, m: Uint8Array, k: Uint8Array): Boolean = js("{ try { return c.verify(s, m, k); } catch (e) { return false; } }")

/** Ed25519 signatures in the browser. */
internal object Signer {
    fun publicKey(seed: ByteArray): ByteArray = kt(ed25519.getPublicKey(js(seed)))
    fun sign(seed: ByteArray, message: ByteArray): ByteArray = kt(ed25519.sign(js(message), js(seed)))
    fun verify(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean =
        jsVerify(ed25519, js(signature), js(message), js(publicKey))
}
