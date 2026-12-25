@file:JsModule("@noble/curves/ed25519.js")

package com.spellcast.duel.remote

import org.khronos.webgl.Uint8Array

/** The curve from the "noble" library (browsers have it built in only since 2025). */
internal external val ed25519: Curve

internal external interface Curve : JsAny {
    fun getPublicKey(seed: Uint8Array): Uint8Array
    fun sign(message: Uint8Array, seed: Uint8Array): Uint8Array
    fun verify(signature: Uint8Array, message: Uint8Array, publicKey: Uint8Array): Boolean
}
