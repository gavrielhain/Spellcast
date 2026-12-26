package com.spellcast.duel.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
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
import com.spellcast.duel.net.Links
import com.spellcast.duel.net.online.OnlineDuel
import com.spellcast.duel.net.online.RoomLink
import com.spellcast.duel.net.online.Seal
import com.spellcast.duel.tr

/** Where the friend's room code is typed. */
@Composable
internal fun CodeEntry(title: String, onEnter: (String) -> Unit) {
    var typed by remember { mutableStateOf("") }
    val context = LocalContext.current
    val full = typed.length == Seal.CODE_LENGTH
    Panel(Modifier.fillMaxWidth(), border = Palette.cyan) {
        Text(title, color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(tr(R.string.online_join_sub), color = Palette.dim, fontSize = 13.sp)
        VerticalSpace(8.dp)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = typed,
                // A whole link or message may land here too.
                onValueChange = { typed = (if (it.length > Seal.CODE_LENGTH + 3) RoomLink.find(it) else null) ?: Seal.clean(it) },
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
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MagicButton(tr(R.string.online_enter), color = Palette.cyan, height = 54.dp, enabled = full, modifier = Modifier.weight(1f).testTag("codeEnter")) { onEnter(typed) }
            MagicButton(tr(R.string.online_paste), color = Palette.violet, height = 54.dp, modifier = Modifier.weight(1f).testTag("codePaste")) {
                CodeTools.paste(context) { t ->
                    val found = RoomLink.find(t)
                    if (found != null) { typed = found; onEnter(found) } else Toast.makeText(context, tr(R.string.online_paste_none), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

/** Host: the code of the open arena, big enough to read out loud. */
@Composable
internal fun RoomCodeCard(link: OnlineDuel, onNear: () -> Unit) {
    val code by link.code.collectAsState()
    val ready by link.ready.collectAsState()
    val trouble by link.trouble.collectAsState()
    Panel(Modifier.fillMaxWidth(), border = Palette.gold) {
        Text(tr(R.string.grouplobbyscreen_room_code), color = Palette.dim, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(ltr(code), style = glowStyle(Palette.gold, 44).copy(fontFamily = null, letterSpacing = 3.sp), modifier = Modifier.fillMaxWidth().testTag("roomCode"))
        if (!ready && !trouble) Text(tr(R.string.online_opening), color = Palette.dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().testTag("roomOpening"), textAlign = TextAlign.Center)
        CopyCode(code, tr(R.string.online_share))
        if (trouble) Trouble(onNear)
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
    ShareRoom(code)
    VerticalSpace(8.dp)
    MagicButton(tr(R.string.online_copy), color = Palette.violet, height = 46.dp) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@MagicButton
        cm.setPrimaryClip(ClipData.newPlainText("code", code))
        Toast.makeText(context, tr(R.string.online_copied), Toast.LENGTH_SHORT).show()
    }
}

/** No internet: says so, and offers to play side by side where that exists. */
@Composable
internal fun Trouble(onNear: () -> Unit) = Panel(Modifier.fillMaxWidth().testTag("onlineTrouble"), border = Palette.red) {
    Text(tr(R.string.online_no_net), color = Palette.red, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text(tr(R.string.online_no_net_sub), color = Palette.text, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    if (Links.HAS_LOCAL) {
        VerticalSpace(8.dp)
        MagicButton(tr(R.string.online_go_near), color = Palette.violet, height = 48.dp, modifier = Modifier.testTag("goNear"), onClick = onNear)
    }
}

@Composable
internal fun LookingForRoom(link: OnlineDuel, onNear: () -> Unit) = LookingForRoom(link.code.collectAsState().value, link.trouble.collectAsState().value, onNear)

/** Guest: waiting for the host to answer. */
@Composable
internal fun LookingForRoom(code: String, trouble: Boolean, onNear: () -> Unit) {
    var late by remember(code) { mutableStateOf(false) }
    LaunchedEffect(code) { kotlinx.coroutines.delay(12_000); late = true }
    Searching(tr(R.string.online_looking, ltr(code)), tr(R.string.online_looking_sub))
    if (trouble) Trouble(onNear)
    else if (late) Text(tr(R.string.online_not_found), color = Palette.gold, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}
