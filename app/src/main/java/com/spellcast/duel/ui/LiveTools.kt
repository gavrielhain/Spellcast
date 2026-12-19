package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.game.DuelScene
import com.spellcast.duel.game.LiveOps

/** A gift from a friend: paid at most [LiveOps.GIFTS_PER_DAY] times a day, each capped. True when paid. */
internal suspend fun claimLiveGift(coins: Int): Boolean {
    if (coins !in 1..LiveOps.MAX_GIFT) return false
    val day = java.time.LocalDate.now().toString()
    for (n in 0 until LiveOps.GIFTS_PER_DAY) if (AppGraph.repo.claimWeekly(LiveOps.giftId(day, n), coins, 0)) return true
    return false
}

private fun eventName(kind: Int) = when (kind) {
    LiveOps.METEORS -> "☄ " + Lx.t(Lx.V_METEORS)
    LiveOps.DOUBLE -> "💥 " + Lx.t(Lx.V_DOUBLE)
    LiveOps.MANA -> "💧 " + Lx.t(Lx.V_MANA)
    LiveOps.HEAL -> "💚 " + Lx.t(Lx.V_HEAL)
    LiveOps.PAUSE -> "⏸ " + Lx.t(Lx.V_PAUSE)
    LiveOps.SLOW -> "🐢 " + Lx.t(Lx.V_SLOW)
    LiveOps.GIFT -> "🎁 " + Lx.t(Lx.V_GIFT)
    else -> ""
}

private fun eventColor(kind: Int) = when (kind) {
    LiveOps.METEORS -> 0xFFFF8A2A.toInt()
    LiveOps.DOUBLE -> 0xFFFF4A4A.toInt()
    LiveOps.MANA -> 0xFF5CF0FF.toInt()
    LiveOps.HEAL -> 0xFF5CFF9A.toInt()
    else -> 0xFFFFD54A.toInt()
}

/**
 * Every phone of a duel or group battle: a short banner when a moment arrives (and the scene's
 * flash for an event), and "paused" while everyone is paused.
 */
@Composable
internal fun BoxScope.LiveBanner(scene: DuelScene?) {
    val banner by LiveOps.banner.collectAsState()
    val paused by LiveOps.paused.collectAsState()
    var shown by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(banner) {
        val b = banner ?: return@LaunchedEffect
        if (System.currentTimeMillis() - b.second > 3000) return@LaunchedEffect
        if (b.first in LiveOps.events) scene?.liveMoment(eventColor(b.first))
        shown = b.first
        kotlinx.coroutines.delay(2200)
        shown = null
    }
    val k = shown
    if (paused) Text("⏸", style = glowStyle(Palette.gold, 64), modifier = Modifier.align(Alignment.Center).testTag("livePaused"))
    else if (k != null && k != LiveOps.GIFT) Text(
        eventName(k), style = glowStyle(Color(eventColor(k)), 26), textAlign = TextAlign.Center,
        modifier = Modifier.align(Alignment.Center).padding(24.dp).testTag("liveBanner"),
    )
}

/**
 * The phone with the test tools open, in a duel, a group battle or a group room: a small crown that
 * opens the tools for everyone — match events and time ([inFight]), a gift to a friend ([friends]:
 * member id and name; empty = nobody connected) and, for a spectator, the director.
 */
@Composable
internal fun BoxScope.LiveTools(
    inFight: Boolean,
    friends: List<Pair<Int, String>>,
    onSend: (kind: Int, value: Int, to: Int) -> Unit,
    spectator: Boolean = false,
) {
    val active by Extras.active.collectAsState()
    if (!active) return
    var open by remember { mutableStateOf(false) }
    Column(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 110.dp, end = 8.dp), horizontalAlignment = Alignment.End) {
        XChip("👑", if (open) Palette.gold else Palette.violet, "liveOpen") { open = !open }
        if (!open) return@Column
        Column(
            Modifier.fillMaxWidth(0.86f).clip(RoundedCornerShape(14.dp)).background(Color(0xE00A0618)).padding(10.dp).testTag("livePanel"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (inFight) {
                Text(Lx.t(Lx.V_EVENTS), color = Palette.gold, fontSize = 14.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (k in LiveOps.events) XChip(eventName(k), Color(eventColor(k)), "live_$k") { onSend(k, 0, -1) }
                }
                Text(Lx.t(Lx.V_TIME), color = Palette.gold, fontSize = 14.sp)
                val paused by LiveOps.paused.collectAsState()
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    XChip(if (paused) "▶ " + Lx.t(Lx.V_RESUME) else "⏸ " + Lx.t(Lx.V_PAUSE), Palette.gold, "livePause") { onSend(LiveOps.PAUSE, if (paused) 0 else 1, -1) }
                    for (pct in listOf(50, 25, 100)) XChip("🐢 " + ltr("$pct%"), Palette.cyan, "liveSlow_$pct") { onSend(LiveOps.SLOW, pct, -1) }
                }
            }
            Text(Lx.t(Lx.V_GIFT), color = Palette.gold, fontSize = 14.sp)
            if (friends.isEmpty()) Text(Lx.t(Lx.V_NOBODY), color = Palette.dim, fontSize = 12.sp)
            else {
                var to by remember { mutableIntStateOf(friends.first().first) }
                var coins by remember { mutableIntStateOf(100) }
                var sent by remember { mutableStateOf(false) }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((id, name) in friends) XChip(name, if (id == to) Palette.gold else Palette.violet, "liveTo") { to = id; sent = false }
                }
                Stepper("🪙", null, coins, ltr("$coins"), "liveCoins", 50..LiveOps.MAX_GIFT, big = 50) { coins = (it / 50).coerceAtLeast(1) * 50; sent = false }
                XChip(if (sent) Lx.t(Lx.V_SENT) else "🎁 " + Lx.t(Lx.V_SEND), Palette.gold, "liveGift") { onSend(LiveOps.GIFT, coins, to); sent = true }
            }
            if (spectator) {
                Text(Lx.t(Lx.P_DIRECTOR), color = Palette.gold, fontSize = 14.sp)
                Toggle("🎥 " + Lx.t(Lx.P_AUTO), null, SpectatorDirector.auto, "liveAuto") { SpectatorDirector.auto = it }
                Toggle("▤ " + Lx.t(Lx.P_HIDE_HUD), null, SpectatorDirector.hideBars, "liveHide") { SpectatorDirector.hideBars = it }
            }
            Text(Lx.t(Lx.V_NOTE), color = Palette.dim, fontSize = 11.sp)
        }
    }
}

/** The tools tab "with friends": where the live tools are. */
@Composable
internal fun FriendsToolsNote() {
    Text("👑 " + Lx.t(Lx.V_NOTE), color = Palette.text, fontSize = 14.sp, modifier = Modifier.testTag("liveNote"))
    for (k in LiveOps.events + listOf(LiveOps.PAUSE, LiveOps.SLOW, LiveOps.GIFT)) Text(eventName(k), color = Palette.dim, fontSize = 13.sp)
    Box(Modifier.padding(top = 4.dp)) { Text("🎥 " + Lx.t(Lx.P_DIRECTOR), color = Palette.dim, fontSize = 13.sp) }
}
