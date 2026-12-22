package com.spellcast.duel.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.net.Links
import com.spellcast.duel.net.online.OnlineDuel
import com.spellcast.duel.net.online.Seal
import com.spellcast.duel.tr

/** Side by side or over the internet (only where both exist). */
@Composable
internal fun WhereTabs() {
    if (!Links.HAS_LOCAL) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (net in listOf(false, true)) {
            val sel = AppGraph.online == net
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).tabFrame(sel, Palette.gold, 16.dp)
                    .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); AppGraph.online = net }
                    .padding(vertical = 10.dp, horizontal = 6.dp).testTag(if (net) "whereOnline" else "whereLocal"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(if (net) "🌐" else "📡", fontSize = 22.sp)
                Text(tr(if (net) R.string.online_tab_net else R.string.online_tab_local), color = if (sel) Palette.gold else Palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(tr(if (net) R.string.online_tab_net_sub else R.string.online_tab_local_sub), color = Palette.dim, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Where the friend's room code is typed. */
@Composable
internal fun CodeEntry(title: String, onEnter: (String) -> Unit) {
    var typed by remember { mutableStateOf("") }
    val full = typed.length == Seal.CODE_LENGTH
    Panel(Modifier.fillMaxWidth(), border = Palette.cyan) {
        Text(title, color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(tr(R.string.online_join_sub), color = Palette.dim, fontSize = 13.sp)
        VerticalSpace(8.dp)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = Seal.clean(it) },
                singleLine = true,
                textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, letterSpacing = 4.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (full) onEnter(typed) }),
                modifier = Modifier.fillMaxWidth().testTag("codeField"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.cyan, unfocusedBorderColor = Palette.panelBorder,
                    focusedTextColor = Palette.gold, unfocusedTextColor = Palette.gold,
                ),
            )
        }
        if (!full) Text(tr(R.string.online_code_hint), color = Palette.dim, fontSize = 12.sp)
        VerticalSpace(8.dp)
        MagicButton(tr(R.string.online_enter), color = Palette.cyan, height = 54.dp, enabled = full, modifier = Modifier.testTag("codeEnter")) { onEnter(typed) }
    }
}

/** Host: the code of the open arena, big enough to read out loud. */
@Composable
internal fun RoomCodeCard(link: OnlineDuel) {
    val code by link.code.collectAsState()
    val ready by link.ready.collectAsState()
    val trouble by link.trouble.collectAsState()
    Panel(Modifier.fillMaxWidth(), border = Palette.gold) {
        Text(tr(R.string.grouplobbyscreen_room_code), color = Palette.dim, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(ltr(code), style = glowStyle(Palette.gold, 44).copy(fontFamily = null, letterSpacing = 3.sp), modifier = Modifier.fillMaxWidth().testTag("roomCode"))
        if (!ready && !trouble) Text(tr(R.string.online_opening), color = Palette.dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().testTag("roomOpening"), textAlign = TextAlign.Center)
        CopyCode(code, tr(R.string.online_share))
        if (trouble) Trouble()
    }
}

/** The same under a group room's code. */
@Composable
internal fun OnlineRoomNotes(code: String) = CopyCode(code, tr(R.string.online_group_share))

@Composable
private fun CopyCode(code: String, note: String) {
    val context = LocalContext.current
    Text(note, color = Palette.text, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    VerticalSpace(8.dp)
    MagicButton(tr(R.string.online_copy), color = Palette.violet, height = 46.dp) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@MagicButton
        cm.setPrimaryClip(ClipData.newPlainText("code", code))
        Toast.makeText(context, tr(R.string.online_copied), Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun Trouble() = Text(
    tr(R.string.online_trouble), color = Palette.red, fontSize = 14.sp, textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth().testTag("onlineTrouble"),
)

@Composable
internal fun LookingForRoom(link: OnlineDuel) = LookingForRoom(link.code.collectAsState().value, link.trouble.collectAsState().value)

/** Guest: waiting for the host to answer. */
@Composable
internal fun LookingForRoom(code: String, trouble: Boolean) {
    var late by remember(code) { mutableStateOf(false) }
    LaunchedEffect(code) { kotlinx.coroutines.delay(12_000); late = true }
    Searching(tr(R.string.online_looking, ltr(code)), tr(R.string.online_looking_sub))
    if (trouble) Trouble()
    else if (late) Text(tr(R.string.online_not_found), color = Palette.gold, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}
