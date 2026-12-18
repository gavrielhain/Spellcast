package com.spellcast.duel.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.diag.ErrorLog
import com.spellcast.duel.tr

/** Puts a crash report on the clipboard (nothing is sent anywhere by the app itself). */
internal fun copyReport(context: Context, entry: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Spellcast report", ErrorLog.report(entry)))
}

/** A dark panel over the screen: what happened, "send report" (copies it) and a way on. */
@Composable
internal fun CrashPanel(title: String, body: String, entry: String, onDone: () -> Unit, doneLabel: String, tag: String) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xE005020C)).testTag(tag), contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth(), border = Palette.red) {
            Text(title, style = glowStyle(Palette.red, 24), modifier = Modifier.fillMaxWidth())
            VerticalSpace(10.dp)
            Text(body, color = Palette.text, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            VerticalSpace(14.dp)
            MagicButton("📋 " + tr(R.string.crash_send), color = Palette.cyan, height = 54.dp, modifier = Modifier.testTag("crashSend")) {
                copyReport(context, entry); copied = true
            }
            if (copied) {
                VerticalSpace(6.dp)
                Text(tr(R.string.crash_copied), color = Palette.green, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            VerticalSpace(10.dp)
            MagicButton(doneLabel, color = Palette.violet, height = 50.dp, modifier = Modifier.testTag("crashDone"), onClick = onDone)
        }
    }
}

/** After the app closed by a crash: offered once on the next start. */
@Composable
internal fun PendingCrashDialog() {
    var entry by remember { mutableStateOf(ErrorLog.pendingCrash()) }
    val e = entry ?: return
    CrashPanel(
        tr(R.string.crash_last_title), tr(R.string.crash_last_body), e,
        onDone = { ErrorLog.dismissPending(); entry = null }, doneLabel = tr(R.string.remote_close), tag = "pendingCrash",
    )
}
