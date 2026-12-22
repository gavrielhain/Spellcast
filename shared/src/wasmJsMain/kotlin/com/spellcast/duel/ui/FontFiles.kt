package com.spellcast.duel.ui

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font

/** The bundled fonts: the page downloads them before the first screen (see WebMain). */
internal object FontFiles {
    /** Rubik (letters, Hebrew), Suez One (titles) and the emoji, as files. */
    lateinit var rubik: ByteArray
    lateinit var suez: ByteArray
    lateinit var symbols: ByteArray
    lateinit var emoji: ByteArray

    val display by lazy { FontFamily(Font("suez", suez)) }
    val body by lazy {
        FontFamily(intArrayOf(400, 500, 600, 700, 900).map { w ->
            Font("rubik$w", rubik, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
        })
    }
}
