package com.spellcast.duel.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.data.Profile
import com.spellcast.duel.remote.EventKind
import com.spellcast.duel.remote.MessageStyle
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteEvent
import com.spellcast.duel.remote.RemoteMessage
import com.spellcast.duel.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.spellcast.duel.audio.SoundEngine

/** The reward line of a weekly challenge: "💰 120 · ✨ 50". */
fun weeklyRewardText(coins: Int, points: Int): String =
    listOfNotNull(if (coins > 0) "💰 " + ltr("$coins") else null, if (points > 0) "✨ " + ltr("$points") else null).joinToString(" · ")

private fun styleColor(s: MessageStyle): Color = when (s) {
    MessageStyle.INFO -> Palette.cyan
    MessageStyle.GOLD -> Palette.gold
    MessageStyle.WARNING -> Palette.red
    MessageStyle.CELEBRATE -> Palette.violet
}

private fun styleEmoji(s: MessageStyle): String = when (s) {
    MessageStyle.INFO -> "📜"
    MessageStyle.GOLD -> "🏆"
    MessageStyle.WARNING -> "⚠"
    MessageStyle.CELEBRATE -> "🎉"
}

/** The title an event shows (its own, or one that says what it does). */
fun eventTitle(e: RemoteEvent): String = e.title.text.ifBlank {
    when (e.kind) {
        EventKind.DOUBLE_XP -> tr(R.string.event_double_xp)
        EventKind.DOUBLE_COINS -> tr(R.string.event_double_coins)
        EventKind.SHOP_SALE -> tr(R.string.event_sale, ltr("${e.salePct}%"))
        EventKind.FEATURED_BOSS -> tr(R.string.event_featured_boss, e.boss?.hebrewName ?: "")
    }
}

private fun eventEmoji(k: EventKind) = when (k) {
    EventKind.DOUBLE_XP -> "⭐"
    EventKind.DOUBLE_COINS -> "💰"
    EventKind.SHOP_SALE -> "🛍"
    EventKind.FEATURED_BOSS -> "🐉"
}

/** "Ends in 2 d 5 h" / "Ends in 3 h 20 min". */
fun endsIn(ms: Long): String {
    val min = (ms / 60_000L).coerceAtLeast(0)
    val d = min / (60 * 24); val h = (min / 60) % 24; val m = min % 60
    return if (d > 0) tr(R.string.event_ends_dh, ltr("$d"), ltr("$h")) else tr(R.string.event_ends_hm, ltr("${min / 60}"), ltr("$m"))
}

private fun dismissed(context: Context) = context.getSharedPreferences("remote_seen", Context.MODE_PRIVATE)

/**
 * The main menu's banners from the shared config: messages (each can be closed), running events
 * with a countdown, and the weekly challenge. Nothing shows when the config is empty.
 */
@Composable
fun RemoteBanners(profile: Profile, preview: com.spellcast.duel.remote.RemoteConfig? = null, onWeekly: (com.spellcast.duel.remote.WeeklyChallenge) -> Unit) {
    val live by Remote.config.collectAsState()
    val cfg = preview ?: live
    var t by remember { mutableLongStateOf(Remote.clock()) }
    LaunchedEffect(cfg) { while (true) { t = Remote.clock(); delay(30_000) } }
    val context = LocalContext.current
    var closed by remember { mutableStateOf(dismissed(context).getStringSet("ids", emptySet()).orEmpty()) }
    val messages = remember(cfg, t, closed) { Remote.messages(t, cfg).filter { preview != null || it.id !in closed } }
    val events = remember(cfg, t) { Remote.events(t, cfg) }
    val weekly = remember(cfg, t) { Remote.weekly(t, cfg) }
    if (messages.isEmpty() && events.isEmpty() && weekly == null) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().testTag("remoteBanners")) {
        for (m in messages) MessageCard(m) {
            closed = closed + m.id
            dismissed(context).edit().putStringSet("ids", closed.toList().takeLast(50).toSet()).apply()
        }
        for (e in events) EventStrip(e, t)
        weekly?.let { w ->
            val done = w.id in profile.weeklyDone
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x55301A00))
                    .border(1.5.dp, Palette.gold, RoundedCornerShape(16.dp))
                    .clickable(enabled = !done) { onWeekly(w) }.padding(12.dp).testTag("weeklyCard"),
            ) {
                Text("🗓 " + (w.title.text.ifBlank { tr(R.string.weekly_title) }), style = glowStyle(Palette.gold, 18, FontWeight.Bold))
                if (!w.text.isBlank) Text(w.text.text, color = Palette.text, fontSize = 13.sp)
                Text(tr(R.string.weekly_goal, w.boss.hebrewName, w.difficulty.hebrew), color = Palette.text, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (done) tr(R.string.weekly_done) else tr(R.string.weekly_reward, weeklyRewardText(w.coins, w.points)),
                        color = if (done) Palette.green else Palette.gold, fontSize = 13.sp, modifier = Modifier.weight(1f),
                    )
                    if (w.window.end != Long.MAX_VALUE) Text(endsIn(w.window.end - t), color = Palette.dim, fontSize = 12.sp)
                }
                if (!done) Text(tr(R.string.weekly_go) + " ›", color = Palette.cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MessageCard(m: RemoteMessage, onClose: () -> Unit) {
    val c = styleColor(m.style)
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.copy(alpha = 0.18f))
            .border(1.5.dp, c, RoundedCornerShape(16.dp)).padding(12.dp).testTag("remoteMessage"),
    ) {
        Column(Modifier.padding(end = 28.dp)) {
            if (!m.title.isBlank) Text(styleEmoji(m.style) + " " + m.title.text, style = glowStyle(c, 17, FontWeight.Bold))
            if (!m.text.isBlank) Text(m.text.text, color = Palette.text, fontSize = 14.sp)
        }
        Text(
            "✕", color = Palette.dim, fontSize = 16.sp,
            modifier = Modifier.align(Alignment.TopEnd).clickable(onClickLabel = tr(R.string.remote_close)) { onClose() }.padding(4.dp).testTag("remoteMessageClose"),
        )
    }
}

@Composable
private fun EventStrip(e: RemoteEvent, t: Long) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x553A1060))
            .border(1.dp, Palette.violet, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp).testTag("eventStrip"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(eventEmoji(e.kind) + " " + eventTitle(e), color = Palette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (e.window.end != Long.MAX_VALUE) Text(endsIn(e.window.end - t), color = Palette.gold, fontSize = 12.sp)
    }
}

/**
 * Shown over the menus when the config asks for a newer version: the only way on is the update
 * (the updater's own dialog opens on top of this).
 */
@Composable
fun UpdateRequiredOverlay() {
    Box(
        Modifier.fillMaxSize().background(Color(0xF205020C))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .testTag("updateRequired"),
        contentAlignment = Alignment.Center,
    ) {
        Panel(Modifier.padding(24.dp).fillMaxWidth(), border = Palette.gold) {
            Text("⬆ " + tr(R.string.remote_update_required_title), style = glowStyle(Palette.gold, 22, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
            VerticalSpace(8.dp)
            Text(tr(R.string.remote_update_required_text), color = Palette.text, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            VerticalSpace(16.dp)
            MagicButton(tr(R.string.remote_update_now), color = Palette.gold, height = 54.dp, modifier = Modifier.testTag("updateRequiredGo")) {
                AppGraph.updater.checkNow()
            }
        }
    }
}

/** "קוד מתנה" in the settings: a code from a message or an event, redeemed once on this phone. */
@Composable
fun GiftCodePanel() {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<Pair<String, Color>?>(null) }
    Panel(Modifier.fillMaxWidth()) {
        Text("🎁 " + tr(R.string.gift_title), style = glowStyle(Palette.gold, 18, FontWeight.Bold))
        Text(tr(R.string.gift_hint), color = Palette.dim, fontSize = 13.sp)
        VerticalSpace(6.dp)
        androidx.compose.material3.OutlinedTextField(
            value = code, onValueChange = { code = it.take(40) },
            label = { Text(tr(R.string.gift_field)) }, singleLine = true, enabled = !busy,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth().testTag("giftField"),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Palette.gold, unfocusedBorderColor = Palette.panelBorder,
                focusedTextColor = Palette.text, unfocusedTextColor = Palette.text,
            ),
        )
        VerticalSpace(6.dp)
        MagicButton(if (busy) tr(R.string.gift_checking) else tr(R.string.gift_redeem), color = Palette.gold, height = 48.dp, enabled = !busy && code.isNotBlank(), modifier = Modifier.testTag("giftRedeem")) {
            busy = true
            val attempt = code
            scope.launch {
                val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.spellcast.duel.remote.Gifts.check(context, attempt) }
                note = when (r.outcome) {
                    com.spellcast.duel.remote.Gifts.Outcome.OK -> {
                        val g = r.gift!!
                        AppGraph.repo.redeemGift(g.coins, g.points, r.skin?.key)
                        SoundEngine.play(com.spellcast.duel.audio.Sfx.LEVEL_UP)
                        code = ""
                        val parts = listOfNotNull(weeklyRewardText(g.coins, g.points).ifBlank { null }, r.skin?.let { tr(R.string.gift_skin, it.hebrewName) })
                        tr(R.string.gift_ok, parts.joinToString(" · ")) to Palette.green
                    }
                    com.spellcast.duel.remote.Gifts.Outcome.BAD -> tr(R.string.gift_bad) to Palette.red
                    com.spellcast.duel.remote.Gifts.Outcome.USED -> tr(R.string.gift_used) to Palette.gold
                    com.spellcast.duel.remote.Gifts.Outcome.EXPIRED -> tr(R.string.gift_expired) to Palette.red
                    com.spellcast.duel.remote.Gifts.Outcome.WAIT -> tr(R.string.gift_wait) to Palette.red
                }
                busy = false
            }
        }
        note?.let { (t, c) -> Text(t, color = c, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("giftNote")) }
    }
}
