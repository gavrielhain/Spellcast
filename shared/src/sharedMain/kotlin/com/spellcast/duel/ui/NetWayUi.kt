package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.net.NetWay
import com.spellcast.duel.net.online.NetCheck
import com.spellcast.duel.tr

/** Green is as good as playing side by side; red can be felt. */
internal fun pingColor(ms: Int): Color = when { ms < 0 -> Palette.dim; ms < 100 -> Palette.green; ms < 200 -> Palette.gold; else -> Palette.red }
private const val HIGH = 200

/** How the other player is reached and how quickly: "● חיבור ישיר · 45 ms". */
@Composable
internal fun WayChip(way: NetWay?, modifier: Modifier = Modifier, size: Int = 12) {
    if (way == null) return
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x99090414)).padding(horizontal = 8.dp, vertical = 3.dp).testTag("netWay"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val c = if (way.stalled) Palette.red else pingColor(way.ping)
        Box(Modifier.size((size * 0.75f).dp).clip(CircleShape).background(c))
        Text(if (way.ping < 0) "…" else tr(R.string.net_ms, ltr("${way.ping}")), color = c, fontSize = size.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(tr(if (way.direct) R.string.net_direct else R.string.net_server), color = Palette.text, fontSize = size.sp, maxLines = 1)
    }
}

/** In a battle: the chip, a word when the line is stuck, and a short tip once the ping stays high. */
@Composable
internal fun BattleWay(way: NetWay?, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        WayChip(way, size = 11)
        val high = way != null && way.ping >= HIGH
        var tip by remember { mutableStateOf(false) }
        // Long enough to be no hiccup, and shown for a few seconds only.
        LaunchedEffect(high) { tip = false; if (high) { kotlinx.coroutines.delay(5000); tip = true; kotlinx.coroutines.delay(7000); tip = false } }
        val note = if (way?.stalled == true) R.string.net_stalled else if (tip) R.string.net_tip else null
        if (note != null) Text(
            tr(note), color = Palette.gold, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, start = 40.dp, end = 40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xCC090414)).padding(horizontal = 10.dp, vertical = 5.dp).testTag("netNote"),
        )
    }
}

/** In a lobby: the chip, and the tip under it while the ping is high. */
@Composable
internal fun LobbyWay(way: NetWay?) {
    if (way == null) return
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { WayChip(way, size = 15) }
    if (way.ping >= HIGH) Text(tr(R.string.net_tip), color = Palette.gold, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

/** The online connection check: internet, meeting server, direct connection and ping. Nothing about radios or permissions. */
@Composable
internal fun ConnectionCheck() {
    var check by remember { mutableStateOf<NetCheck?>(null) }
    val c = check
    DisposableEffect(c) { c?.start(); onDispose { c?.close() } }
    if (c == null) {
        MagicButton(tr(R.string.net_check), color = Palette.violet, height = 48.dp, modifier = Modifier.testTag("netCheck")) { check = NetCheck() }
        return
    }
    val r by c.result.collectAsState()
    Panel(Modifier.fillMaxWidth().testTag("netCheckResult"), border = Palette.cyan) {
        Text(tr(R.string.net_check), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        VerticalSpace(6.dp)
        CheckLine(tr(R.string.net_check_internet), r.internet, tr(if (r.internet == false) R.string.net_check_none else R.string.net_check_ok))
        CheckLine(tr(R.string.net_check_server), r.server, tr(if (r.server == false) R.string.net_check_blocked else R.string.net_check_ok))
        // A direct connection that is not allowed is no fault: the server carries the battle then.
        CheckLine(tr(R.string.net_check_direct), r.direct, tr(if (r.direct == false) R.string.net_check_by_server else R.string.net_check_ok), soft = true)
        CheckLine(tr(R.string.net_check_ping), if (r.ping >= 0) r.ping < HIGH else if (r.done) false else null, if (r.ping >= 0) tr(R.string.net_ms, ltr("${r.ping}")) else "–", color = pingColor(r.ping))
        if (r.done) {
            if (r.internet == true && (r.ping >= HIGH || r.server == false)) Text(tr(R.string.net_tip), color = Palette.gold, fontSize = 13.sp)
            VerticalSpace(6.dp)
            MagicButton(tr(R.string.net_check_again), color = Palette.violet, height = 42.dp) { check = NetCheck() }
        }
    }
}

@Composable
private fun CheckLine(what: String, ok: Boolean?, text: String, soft: Boolean = false, color: Color? = null) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
    val c = color ?: if (ok == null) Palette.dim else if (ok) Palette.green else if (soft) Palette.gold else Palette.red
    Box(Modifier.size(10.dp).clip(CircleShape).background(if (ok == null) Palette.dim else c))
    Spacer(Modifier.size(10.dp))
    Text(what, color = Palette.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
    Text(if (ok == null) "…" else text, color = c, fontSize = 15.sp, fontWeight = FontWeight.Bold)
}
