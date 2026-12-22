package com.spellcast.duel.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.spellcast.duel.R

/** The bundled fonts (from the app's resources). */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
internal object FontFiles {
    val display = FontFamily(Font(R.font.suez_one))
    val body = FontFamily(
        Font(R.font.rubik, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.rubik, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.rubik, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.rubik, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.rubik, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
    )
}
