package com.spellcast.duel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.remote.Gifts
import com.spellcast.duel.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A QR code as squares: [on] row by row, without the white margin. */
internal class QrGrid(val size: Int, val on: BooleanArray)

/** The code on a white card, with the margin cameras need. */
@Composable
internal fun QrImage(grid: QrGrid, modifier: Modifier) {
    Canvas(modifier.aspectRatio(1f).background(Color.White, RoundedCornerShape(12.dp))) {
        val dot = size.minDimension / (grid.size + 8)
        for (y in 0 until grid.size) {
            var x = 0
            while (x < grid.size) {
                if (!grid.on[y * grid.size + x]) { x++; continue }
                // Whole runs in one piece: no hairlines between the squares.
                val from = x
                while (x < grid.size && grid.on[y * grid.size + x]) x++
                drawRect(Color.Black, Offset((from + 4) * dot, (y + 4) * dot), Size((x - from) * dot, dot + 0.5f))
            }
        }
    }
}

/** What the player is told about a code. */
internal fun giftNote(o: Gifts.Outcome): Pair<String, Color> = when (o) {
    Gifts.Outcome.OK -> tr(R.string.gift_ok) to Palette.green
    Gifts.Outcome.BAD -> tr(R.string.gift_bad) to Palette.red
    Gifts.Outcome.USED -> tr(R.string.gift_used) to Palette.gold
    Gifts.Outcome.EXPIRED -> tr(R.string.gift_expired) to Palette.red
    Gifts.Outcome.WAIT -> tr(R.string.gift_wait) to Palette.red
    Gifts.Outcome.OTHER -> tr(R.string.gift_other) to Palette.red
    Gifts.Outcome.NEWER -> tr(R.string.gift_newer) to Palette.gold
    Gifts.Outcome.OFFLINE -> tr(R.string.gift_offline) to Palette.gold
}

/**
 * "קוד מתנה" in the settings: paste or type a code (a whole message with a code in it is fine too),
 * scan its QR with the camera, or read the QR from a picture. A good one opens the chest.
 */
@Composable
fun GiftCodePanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<Pair<String, Color>?>(null) }

    fun redeem(text: String) {
        if (busy) return
        busy = true
        note = null
        scope.launch {
            val r = withContext(Dispatchers.Default) { Gifts.redeem(AppGraph.repo, text) }
            busy = false
            if (r.outcome == Gifts.Outcome.OK && r.pack != null) { code = ""; GiftShow.now = GiftShow.Open(r.pack, r.given) }
            note = giftNote(r.outcome)
        }
    }
    val picture = rememberQrPicture { text -> if (text == null) note = tr(R.string.gift_no_qr) to Palette.red else { code = text; redeem(text) } }

    Panel(Modifier.fillMaxWidth(), border = Palette.gold) {
        Text("🎁 " + tr(R.string.gift_title), style = glowStyle(Palette.gold, 18, FontWeight.Bold))
        Text(tr(R.string.gift_hint), color = Palette.dim, fontSize = 13.sp)
        VerticalSpace(6.dp)
        OutlinedTextField(
            value = code, onValueChange = { code = it.take(Gifts.MAX_TEXT); note = null },
            label = { Text(tr(R.string.gift_field)) }, minLines = 1, maxLines = 4, enabled = !busy,
            textStyle = TextStyle(fontSize = 14.sp),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth().testTag("giftField"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Palette.gold, unfocusedBorderColor = Palette.panelBorder,
                focusedTextColor = Palette.text, unfocusedTextColor = Palette.text,
            ),
        )
        VerticalSpace(8.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MagicButton(tr(R.string.gift_paste), Modifier.weight(1f).testTag("giftPaste"), color = Palette.cyan, enabled = !busy, height = 48.dp) {
                CodeTools.paste(context) { text -> if (text.isNullOrBlank()) note = tr(R.string.gift_no_paste) to Palette.gold else { code = text.take(Gifts.MAX_TEXT); note = null } }
            }
            MagicButton(tr(R.string.gift_scan), Modifier.weight(1f).testTag("giftScan"), color = Palette.violet, enabled = !busy, height = 48.dp) { note = null; camera = true }
        }
        VerticalSpace(8.dp)
        MagicButton(if (busy) tr(R.string.gift_checking) else tr(R.string.gift_redeem), color = Palette.gold, height = 52.dp, enabled = !busy && code.isNotBlank(), modifier = Modifier.testTag("giftRedeem")) { redeem(code) }
        note?.let { (t, c) -> Text(t, color = c, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("giftNote")) }
    }
    if (camera) QrCamera(onPicture = { camera = false; picture() }, onClose = { camera = false }) { text -> camera = false; code = text; redeem(text) }
}
