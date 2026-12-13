package com.spellcast.duel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.BuildConfig
import com.spellcast.duel.update.ReleaseInfo
import com.spellcast.duel.update.UpdateState
import com.spellcast.duel.update.Updater
import kotlinx.coroutines.delay
import java.util.Locale

/** Screens where an update dialog may appear: menus only, never a duel, a lobby or training. */
fun Screen.isMenu(): Boolean = when (this) {
    Screen.Menu, Screen.Settings, Screen.Spellbook, Screen.Loadout, Screen.Shop, Screen.Wardrobe, Screen.SpellColors,
    Screen.AiSelect, Screen.ArenaSelect, Screen.Campaign, Screen.SurvivalLobby, Screen.Daily -> true
    else -> false
}

private fun mb(bytes: Long) = String.format(Locale.US, "%.1f", bytes / (1024f * 1024f))

/** "גרסה חדשה זמינה!" and the steps after it: download, permission, install. */
@Composable
fun UpdateDialog(state: UpdateState, updater: Updater) {
    val context = LocalContext.current
    val info: ReleaseInfo = when (state) {
        is UpdateState.Available -> state.info
        is UpdateState.Downloading -> state.info
        is UpdateState.NeedsPermission -> state.info
        is UpdateState.ReadyToInstall -> state.info
        is UpdateState.Failed -> state.info
        else -> return
    }
    // Back = the secondary button.
    BackHandler {
        if (state is UpdateState.Downloading) updater.cancelDownload() else updater.later()
    }
    Box(
        Modifier.fillMaxSize().background(Color(0xE605020C))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .testTag("updateDialog"),
        contentAlignment = Alignment.Center,
    ) {
        Panel(Modifier.padding(20.dp).fillMaxWidth(), border = Palette.gold) {
            val title = when (state) {
                is UpdateState.Downloading -> "מוריד את העדכון…"
                is UpdateState.NeedsPermission -> "עוד אישור אחד"
                is UpdateState.ReadyToInstall -> "העדכון מוכן!"
                is UpdateState.Failed -> "העדכון לא הצליח"
                else -> "✨ גרסה חדשה זמינה! ✨"
            }
            Text(title, style = glowStyle(Palette.gold, 26), modifier = Modifier.fillMaxWidth())
            VerticalSpace(6.dp)
            Text(
                "גרסה ${ltr(info.versionName)} · בנייה ${info.versionCode}",
                color = Palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            )
            Text(
                "הגרסה שלך: ${ltr(BuildConfig.VERSION_NAME)} · בנייה ${updater.installedCode}",
                color = Palette.dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            )
            VerticalSpace(12.dp)
            when (state) {
                is UpdateState.Available -> {
                    Notes(info)
                    VerticalSpace(14.dp)
                    MagicButton("עדכן עכשיו", color = Palette.green, height = 54.dp, modifier = Modifier.testTag("updateNow")) { updater.startDownload() }
                    VerticalSpace(8.dp)
                    MagicButton("אחר כך", color = Palette.violet, height = 46.dp, modifier = Modifier.testTag("updateLater")) { updater.later() }
                }
                is UpdateState.Downloading -> {
                    XpBar(state.fraction, Modifier.fillMaxWidth().testTag("updateProgress"))
                    VerticalSpace(6.dp)
                    Text(
                        if (state.total > 0) "הורדו ${ltr("${mb(state.bytes)} / ${mb(state.total)} MB")} (${(state.fraction * 100).toInt()}%)"
                        else "הורדו ${ltr("${mb(state.bytes)} MB")}",
                        color = Palette.text, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    )
                    VerticalSpace(14.dp)
                    MagicButton("ביטול", color = Palette.violet, height = 46.dp) { updater.cancelDownload() }
                }
                is UpdateState.NeedsPermission -> {
                    Text(
                        "כדי לעדכן, אנדרואיד צריך לאשר ל־Spellcast להתקין אפליקציות.",
                        color = Palette.text, fontSize = 15.sp, modifier = Modifier.fillMaxWidth(),
                    )
                    VerticalSpace(6.dp)
                    Text(
                        "1. לחץ על הכפתור \"פתח הגדרות\" למטה.\n" +
                            "2. הפעל את המתג \"אפשר מהמקור הזה\" (בחלק מהטלפונים: \"התר התקנה ממקור זה\").\n" +
                            "3. חזור למשחק (כפתור החזרה) – ההתקנה תמשיך לבד.",
                        color = Palette.dim, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(),
                    )
                    VerticalSpace(14.dp)
                    MagicButton("פתח הגדרות", color = Palette.cyan, height = 54.dp, modifier = Modifier.testTag("updateSettings")) { updater.openInstallSettings(context) }
                    VerticalSpace(8.dp)
                    MagicButton("אחר כך", color = Palette.violet, height = 46.dp) { updater.later() }
                }
                is UpdateState.ReadyToInstall -> {
                    Text(
                        "במסך ההתקנה של אנדרואיד לחץ \"עדכן\". המשחק ייסגר – פתח אותו שוב והגרסה החדשה תחכה לך. ההתקדמות שלך נשמרת.",
                        color = Palette.text, fontSize = 15.sp, modifier = Modifier.fillMaxWidth(),
                    )
                    VerticalSpace(14.dp)
                    MagicButton("התקן עכשיו", color = Palette.green, height = 54.dp, modifier = Modifier.testTag("updateInstall")) { updater.install(context) }
                    VerticalSpace(8.dp)
                    MagicButton("אחר כך", color = Palette.violet, height = 46.dp) { updater.later() }
                }
                is UpdateState.Failed -> {
                    Text(state.message, color = Palette.red, fontSize = 15.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    VerticalSpace(14.dp)
                    MagicButton("נסה שוב", color = Palette.green, height = 54.dp) { updater.startDownload() }
                    VerticalSpace(8.dp)
                    MagicButton("סגור", color = Palette.violet, height = 46.dp) { updater.later() }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun Notes(info: ReleaseInfo) {
    if (info.notes.isBlank()) return
    Text("מה חדש:", color = Palette.cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    VerticalSpace(4.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(12.dp))
            .background(Color(0x33000000)).padding(10.dp)
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            for (line in info.notes.lines()) {
                // Each line in its own direction: release notes may be English.
                Text(
                    line, color = Palette.text, fontSize = 13.sp,
                    style = TextStyle(textDirection = TextDirection.Content),
                    modifier = Modifier.fillMaxWidth().testTag("updateNotes"),
                )
            }
        }
    }
}

/** "בדוק עדכונים" in Settings, with the result of a manual check. */
@Composable
fun UpdateSettingsPanel(state: UpdateState, updater: Updater) {
    Panel(Modifier.fillMaxWidth()) {
        Text("עדכונים", color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        VerticalSpace(8.dp)
        MagicButton(
            if (state is UpdateState.Checking) "בודק…" else "בדוק עדכונים",
            color = Palette.cyan, height = 52.dp, enabled = state !is UpdateState.Checking,
            modifier = Modifier.testTag("checkUpdates"),
        ) { updater.checkNow() }
        VerticalSpace(6.dp)
        val status = when (state) {
            UpdateState.UpToDate -> "✓ יש לך את הגרסה העדכנית ביותר."
            UpdateState.Offline -> "אין חיבור לאינטרנט – נסה שוב מאוחר יותר."
            else -> "המשחק בודק לבד אם יש גרסה חדשה כשהוא נפתח (פעם בכמה שעות)."
        }
        Text(
            status, fontSize = 13.sp, modifier = Modifier.testTag("updateStatus"),
            color = when (state) { UpdateState.UpToDate -> Palette.green; UpdateState.Offline -> Palette.red; else -> Palette.dim },
        )
        if (state is UpdateState.UpToDate || state is UpdateState.Offline) {
            LaunchedEffect(state) { delay(6000); updater.clearStatus() }
        }
    }
}
