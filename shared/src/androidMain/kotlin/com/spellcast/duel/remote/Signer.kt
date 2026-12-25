package com.spellcast.duel.remote

import com.google.crypto.tink.subtle.Ed25519Sign
import com.google.crypto.tink.subtle.Ed25519Verify
import java.security.GeneralSecurityException

/** Ed25519 signatures, by Google's Tink library (Android itself only has them from version 13). */
internal object Signer {
    fun publicKey(seed: ByteArray): ByteArray = Ed25519Sign.KeyPair.newKeyPairFromSeed(seed).publicKey
    fun sign(seed: ByteArray, message: ByteArray): ByteArray = Ed25519Sign(seed).sign(message)
    fun verify(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean = try {
        Ed25519Verify(publicKey).verify(signature, message)
        true
    } catch (e: GeneralSecurityException) {
        false
    }
}
