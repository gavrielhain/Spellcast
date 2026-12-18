package com.spellcast.duel.diag

import com.spellcast.duel.Lang

/**
 * Texts of the profile extras, kept encoded (not as readable resources) and decoded when shown.
 * Each entry is English then Hebrew.
 */
object Lx {
    const val CODE_LABEL = 0
    const val CODE_CHECK = 1
    const val CODE_WRONG = 2
    const val CODE_LOCKED = 3
    const val CODE_OK = 4
    const val PANEL_TITLE = 5
    const val ALL_OFF = 6
    const val CLOSE = 7
    const val CLOSE_SUB = 8
    const val ACTIVE_HINT = 9

    private val D = arrayOf(
        "MlhHPw==", "ppD0z6ey",
        "NFlXPwI=", "pqz0+qe4upib/w==",
        "JkVMNBcBDlYoDhwEAgpRJQIXTz8WVVcZaVoWVw==", "ppD0z6eyTe7lvKDzw6+hblHgg43p9szu1byn8/avrZfbF/Tzp4G6rJvB5YyB7QJgVAYHKQ==",
        "JVhMeh1AA0BsH0BNMwsWYCVfRnoWSAhVKEtdVDMWS2AQUEIzHgEEV2xOAwAlWFUpHw==", "pq70z6eLupFsvKzzxa+hYKaX9MOngLqgm/7lhIHt7+pfF/TOp4i6qpv/EvPPr6GX1eCJjecBupCb/uW1dq+pl9Pgto3jAUgIaBgS88Wvn5fC",
        "PkdGNBVFQxkABF1Pdh5XMlFDSz9QQh9WOwUSTThYTCgUF047GU9NVCkFRw==", "ppf0/qeLuq5iS+WwgePv6qafA43u9vru17ymBIHp7+qmk/Typ7i6oWy8pvP+r6iX2OC6",
        "MFNOMx4BAFwiHg==", "pp30/qeJuqCb8xLz9q+hl+Xgto3s",
        "JUJRNFBEG1w+EkZMPxZfYB5RRQ==", "pqz0y6e1Te7YvKnzyg==",
        "M1ZAMVBVAhktS1xLJBVZLFFHTzsJRB8=", "pqD0zKeJuq1svK7z/6+vl9bgvHqnibqrm/LluA==",
        "OV5HPwMBGVEpS1FWOQ9WYBBZR3oESQRKbAZXSiNYVy5RQ0szAwEdUSMFVx92DFAlUVRMPhUBAkkpBUEEIhBdLVFWRDsZTw==", "pqn0+6eLuqCbwxLzxq+SYKaj9MGni7qRbLyn88avkmCmo/Twp4W6kZvy5bx2r6mX6eC/jdT2+O7TS+Wwge7v1EoX9M6nhrqsm/gS8/KvrZfb4LR6p7G6rJvB5bl2r5GX5OCy",
        "JVhMNgMBAld2SxcVcgs=", "pqz0xqe4uqRsvJbz9K+hl+3guo3tG00cfU9B",
    )

    private val K = byteArrayOf(113, 55, 35, 90, 112, 33, 109, 57, 76, 107, 50, 36, 86, 120, 56, 64)
    private val cache = HashMap<Int, String>()

    /** The text [id] in the app's language; [args] fill its %1$s, %2$s… */
    fun t(id: Int, vararg args: Any?): String {
        val i = id * 2 + if (Lang.isHebrew) 1 else 0
        val s = cache.getOrPut(i) { decode(D[i]) }
        return if (args.isEmpty()) s else String.format(java.util.Locale.ROOT, s, *args)
    }

    private fun decode(s: String): String {
        val b = java.util.Base64.getDecoder().decode(s)
        for (j in b.indices) b[j] = (b[j].toInt() xor K[j % K.size].toInt()).toByte()
        return String(b, Charsets.UTF_8)
    }

    /** How many texts there are (for tests). */
    val size: Int get() = D.size / 2
}
