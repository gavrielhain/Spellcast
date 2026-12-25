package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.spellcast.duel.Lang
import kotlinx.coroutines.withTimeoutOrNull
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Numbers on screen. Every amount is formatted here: grouped by the app language's own separators
 * and wrapped in a left-to-right isolate ([ltr]), so in Hebrew the digits and the commas never
 * swap places and a number never breaks over lines.
 */
object Num {
    private fun locale(): Locale = Locale.forLanguageTag(Lang.current.tag)

    /** "29,084": the whole number, grouped. Not isolated (for canvases and joins). */
    fun plain(n: Long): String = clean(NumberFormat.getIntegerInstance(locale()).apply { isGroupingUsed = true }.format(n))

    /** Hebrew formats put direction marks around a minus sign; the isolate already does their job. */
    private fun clean(s: String): String = s.replace("\u200E", "").replace("\u200F", "")

    /** "29.1K", "1.2M", "1B" (then T, Qa and Qi, up to the largest number there is): short, for tight spots; the whole number below [from]. */
    fun compactPlain(n: Long, from: Long = 10_000): String {
        val a = abs(n)
        if (a < from) return plain(n)
        val units = listOf(1e3 to "K", 1e6 to "M", 1e9 to "B", 1e12 to "T", 1e15 to "Qa", 1e18 to "Qi")
        var u = 0
        while (u < units.lastIndex && a >= units[u + 1].first) u++
        // 999,999 rounds to "1,000K": say "1M" instead.
        val digits = { i: Int -> if (abs(n / units[i].first) >= 100) 0 else 1 }
        while (u < units.lastIndex && Math.round(abs(n / units[u].first) * Math.pow(10.0, digits(u).toDouble())) / Math.pow(10.0, digits(u).toDouble()) >= 1000.0) u++
        val (div, suffix) = units[u]
        val v = n / div
        val f = NumberFormat.getNumberInstance(locale()).apply {
            maximumFractionDigits = if (abs(v) >= 100) 0 else 1
            minimumFractionDigits = 0
            isGroupingUsed = true
        }
        return clean(f.format(v)) + suffix
    }

    /** The whole number, isolated left to right: safe to put in any Hebrew or English text. */
    fun full(n: Long): String = ltr(plain(n))
    fun full(n: Int): String = full(n.toLong())

    /** The short form, isolated. */
    fun compact(n: Long, from: Long = 10_000): String = ltr(compactPlain(n, from))
    fun compact(n: Int, from: Long = 10_000): String = compact(n.toLong(), from)

    /** Whether [compact] would shorten [n]. */
    fun isCompacted(n: Long, from: Long = 10_000): Boolean = abs(n) >= from
}

/**
 * A number in a [Text] that stays on one line, left to right. With [compactFrom] a big number is
 * shortened (29.1K) and a long press shows it whole.
 */
@Composable
fun NumberText(
    value: Long, style: TextStyle, modifier: Modifier = Modifier, prefix: String = "", suffix: String = "",
    compactFrom: Long? = null,
) {
    val short = compactFrom != null && Num.isCompacted(value, compactFrom)
    val text = prefix + (if (short) Num.compactPlain(value, compactFrom!!) else Num.plain(value)) + suffix
    var showFull by remember { mutableStateOf(false) }
    Box(if (short) modifier.longPressReveal { showFull = it } else modifier) {
        Text(ltr(text), style = style.copy(textDirection = TextDirection.Ltr), maxLines = 1, softWrap = false)
        if (showFull) {
            Popup(alignment = Alignment.BottomCenter, offset = IntOffset(0, -90), onDismissRequest = { showFull = false }) {
                Text(
                    ltr(prefix + Num.plain(value) + suffix), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xEE1A1030))
                        .border(1.dp, Palette.gold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp).testTag("numberFull"),
                )
            }
        }
    }
}

/**
 * Shows something while a finger rests on this element (a long press), and hides it when the finger
 * lifts. A short tap passes through to whatever is under it (the header's own click).
 */
fun Modifier.longPressReveal(onChange: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    val timeout = viewConfiguration.longPressTimeoutMillis
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val up = withTimeoutOrNull(timeout) { waitForUpOrCancellation() }
        if (up == null) {
            onChange(true)
            // The lift after a long press is ours: the header doesn't also open.
            val end = waitForUpOrCancellation()
            end?.consume()
            onChange(false)
        }
    }
}

/**
 * A balance pill (gold coins, magic points): the same height, frame and spacing for every currency,
 * the icon and the number centered on one line, and the pill as wide as its content.
 */
@Composable
fun AmountPill(
    amount: Long, tint: Color, modifier: Modifier = Modifier, compactFrom: Long? = 100_000,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier.height(PILL_HEIGHT).clip(RoundedCornerShape(50)).background(Color(0xAA000000))
            .border(1.dp, tint.copy(alpha = 0.75f), RoundedCornerShape(50))
            .padding(start = 4.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Box(Modifier.size(PILL_ICON), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(4.dp))
        NumberText(amount, TextStyle(color = tint, fontWeight = FontWeight.Bold, fontSize = 13.sp), compactFrom = compactFrom)
    }
}

val PILL_HEIGHT = 28.dp
val PILL_ICON = 18.dp
