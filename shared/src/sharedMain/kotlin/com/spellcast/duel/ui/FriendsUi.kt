package com.spellcast.duel.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Profile
import com.spellcast.duel.net.online.Friend
import com.spellcast.duel.net.online.InviteLine
import com.spellcast.duel.net.online.Invites
import com.spellcast.duel.net.online.RoomLink
import com.spellcast.duel.tr
import kotlinx.coroutines.launch

/** What a greeting says besides the basics: cosmetics, and (online) the card friends call us by. */
internal fun Profile.wireExtras(): String = gear.encodeExtras() + com.spellcast.duel.diag.Extras.wire() + if (AppGraph.online) Friend.wire(friendCard) else ""

/** Remembers whoever is met online, for a quick invite next time. */
@Composable
internal fun MeetFriend(profile: Profile, name: String?, extras: String?) {
    LaunchedEffect(name, extras) {
        val card = Friend.cardIn(extras)
        if (AppGraph.online && name != null && card != null && card != profile.friendCard) AppGraph.repo.metFriend(card, name)
    }
}

/** The players met lately, each with a button that calls them. [onInvite] opens the room if there is none yet. */
@Composable
internal fun RecentFriends(profile: Profile, onInvite: (Friend) -> Unit) {
    if (profile.friends.isEmpty()) return
    val calls by Invites.calls.collectAsState()
    val scope = rememberCoroutineScope()
    Panel(Modifier.fillMaxWidth().testTag("recentFriends"), border = Palette.green) {
        Text(tr(R.string.friends_title), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(tr(R.string.friends_sub), color = Palette.dim, fontSize = 13.sp)
        for ((i, f) in profile.friends.take(SHOWN).withIndex()) {
            VerticalSpace(8.dp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "✕", color = Palette.dim, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { scope.launch { AppGraph.repo.forgetFriend(f.card) } }.padding(8.dp).testTag("friendForget$i"),
                )
                Text(f.name, color = Palette.gold, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                val a = calls[f.card]
                if (a == null || a == InviteLine.Answer.NOT_NOW) {
                    if (a != null) Text(tr(R.string.friends_not_now), color = Palette.dim, fontSize = 13.sp)
                    MagicButton(tr(R.string.friends_invite), Modifier.weight(0.9f).testTag("friendInvite$i"), color = Palette.green, height = 44.dp) { onInvite(f) }
                } else Text(
                    tr(when (a) { InviteLine.Answer.COMING -> R.string.friends_coming; InviteLine.Answer.SEEN -> R.string.friends_seen; else -> R.string.friends_calling }),
                    color = if (a == InviteLine.Answer.CALLING) Palette.text else Palette.green, fontSize = 14.sp, modifier = Modifier.weight(1.2f).testTag("friendCall$i"), textAlign = TextAlign.End,
                )
            }
        }
        if (calls.values.any { it == InviteLine.Answer.CALLING }) {
            VerticalSpace(6.dp)
            Text(tr(R.string.friends_not_there), color = Palette.dim, fontSize = 12.sp)
        }
    }
}
private const val SHOWN = 5

/** Sends the code and its link by WhatsApp, or by whatever there is. */
@Composable
internal fun ShareRoom(code: String) {
    val context = LocalContext.current
    MagicButton(tr(R.string.online_whatsapp), color = Color(0xFF25D366), height = 56.dp, enabled = code.isNotEmpty(), modifier = Modifier.testTag("shareRoom")) {
        val text = tr(R.string.online_invite_text, code, RoomLink.of(code))
        if (!CodeTools.whatsApp(context, text) && !CodeTools.shareText(context, text)) Toast.makeText(context, tr(R.string.online_share_failed), Toast.LENGTH_LONG).show()
    }
}

/** A friend is calling: over any menu, with one tap to go. */
@Composable
internal fun InviteBanner(onJoin: (String) -> Unit) {
    val invite by Invites.incoming.collectAsState()
    val i = invite ?: return
    LaunchedEffect(i.code) { SoundEngine.play(Sfx.CLICK, 0.8f) }
    Box(Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.fillMaxWidth().padding(top = 26.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF21B0E33)).border(2.dp, Palette.green, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}.padding(16.dp).testTag("inviteBanner"),
        ) {
            Text("⚔ " + tr(R.string.friends_invited_by, i.from.name), color = Palette.gold, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            VerticalSpace(10.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MagicButton(tr(R.string.friends_join), Modifier.weight(1f).testTag("inviteJoin"), color = Palette.green, height = 50.dp) { Invites.answer(i, true); onJoin(i.code) }
                MagicButton(tr(R.string.friends_later), Modifier.weight(1f), color = Palette.violet, height = 50.dp) { Invites.answer(i, false) }
            }
        }
    }
}
