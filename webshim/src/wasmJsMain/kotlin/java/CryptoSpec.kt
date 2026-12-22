package javax.crypto.spec

class PBEKeySpec(val password: CharArray, val salt: ByteArray, val iterationCount: Int, val keyLength: Int) {
    fun clearPassword() { password.fill(' ') }
}
