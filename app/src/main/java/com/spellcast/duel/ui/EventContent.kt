package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.input.HandTracker
import com.spellcast.duel.game.CastingSetup
import com.spellcast.duel.remote.CustomBoss
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteAchievement
import com.spellcast.duel.remote.RemoteConfig
import com.spellcast.duel.remote.Stat
import com.spellcast.duel.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The value of [s] in the save (event achievements count totals). */
fun statValue(p: Profile, s: Stat): Int = when (s) {
    Stat.WINS -> p.wins
    Stat.BOSS_WINS -> p.bossWins
    Stat.CASTS -> p.castsRecognized
    Stat.COMBOS -> p.comboCounts.values.sum()
    Stat.LEVEL -> p.level
    Stat.DAILY_STREAK -> p.dailyBestStreak
    Stat.STARS -> p.bossStars.values.sum()
    Stat.SURVIVAL_WAVE -> p.survivalBest?.wave ?: 0
}

fun statName(s: Stat): String = when (s) {
    Stat.WINS -> tr(R.string.stat_wins)
    Stat.BOSS_WINS -> tr(R.string.stat_boss_wins)
    Stat.CASTS -> tr(R.string.stat_casts)
    Stat.COMBOS -> tr(R.string.stat_combos)
    Stat.LEVEL -> tr(R.string.stat_level)
    Stat.DAILY_STREAK -> tr(R.string.stat_daily_streak)
    Stat.STARS -> tr(R.string.stat_stars)
    Stat.SURVIVAL_WAVE -> tr(R.string.stat_survival_wave)
}

/**
 * The shared config's content on the main menu: a maintenance note, special bosses, event
 * achievements and event looks (only what is on now; nothing when the config has none).
 */
@Composable
fun EventContentCards(profile: Profile, preview: RemoteConfig? = null, onBoss: (CustomBoss) -> Unit) {
    val live by Remote.config.collectAsState()
    val cfg = preview ?: live
    var t by remember { mutableLongStateOf(Remote.clock()) }
    LaunchedEffect(cfg) { while (true) { t = Remote.clock(); delay(30_000) } }
    val scope = rememberCoroutineScope()
    val maint = cfg.content.maintenance?.takeIf { it.window.contains(t) }
    val bosses = Remote.bosses(t, cfg)
    val achievements = Remote.achievements(t, cfg)
    val looks = Remote.looks(t, cfg)
    if (maint == null && bosses.isEmpty() && achievements.isEmpty() && looks.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().testTag("eventContent")) {
        maint?.let { m ->
            Card(Color(0xFFFFB040)) {
                Text("🛠 " + tr(R.string.ev_maintenance), color = Color(0xFFFFD080), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(m.text.text, color = Palette.text, fontSize = 14.sp)
                if (m.blockOnline) Text(tr(R.string.ev_online_closed), color = Palette.dim, fontSize = 13.sp)
            }
        }
        for (b in bosses) {
            val done = b.doneKey in profile.weeklyDone
            val reward = weeklyRewardText(b.coins, b.points)
            Card(Color(b.base.theme), Modifier.clickable { onBoss(b) }.testTag("specialBoss")) {
                Text("🐉 " + tr(R.string.ev_special_boss), color = Palette.gold, fontSize = 13.sp)
                Text(b.name.text, style = glowStyle(Color(b.base.glow), 19, FontWeight.Bold))
                if (reward.isNotEmpty()) Text(if (done) tr(R.string.ev_reward_taken) else tr(R.string.ev_first_win, reward), color = Palette.text, fontSize = 13.sp)
                Text(tr(R.string.ev_fight), color = Palette.cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (achievements.isNotEmpty()) Card(Palette.gold) {
            Text("🏅 " + tr(R.string.ev_achievements), color = Palette.gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            for (a in achievements) AchievementRow(profile, a) {
                scope.launch { AppGraph.repo.claimWeekly(a.doneKey, a.coins, a.points) }
            }
        }
        for (l in looks) {
            val worn = profile.eventLook == l.id
            Card(Color(l.glow)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(l.robe)).border(3.dp, Color(l.glow), CircleShape))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(R.string.ev_look, l.name.text), color = Palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(tr(R.string.ev_look_sub), color = Palette.dim, fontSize = 12.sp)
                    }
                    XChip(if (worn) tr(R.string.ev_take_off) else tr(R.string.ev_wear), if (worn) Palette.violet else Palette.gold, "wearLook") {
                        scope.launch { AppGraph.repo.setEventLook(if (worn) null else l.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementRow(profile: Profile, a: RemoteAchievement, onClaim: () -> Unit) {
    val have = statValue(profile, a.stat)
    val done = a.doneKey in profile.weeklyDone
    val ready = have >= a.target
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(a.title.text, color = Palette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(statName(a.stat) + " · " + tr(R.string.ev_progress, Num.full(have.coerceAtMost(a.target)), Num.full(a.target)), color = Palette.dim, fontSize = 12.sp)
        LinearProgressIndicator(
            progress = { (have.toFloat() / a.target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = if (ready) Palette.gold else Palette.cyan, trackColor = Color(0x33FFFFFF),
        )
        val reward = weeklyRewardText(a.coins, a.points)
        when {
            done -> Text(tr(R.string.ev_reward_taken), color = Palette.gold, fontSize = 12.sp)
            ready && reward.isNotEmpty() -> XChip("🎁 " + tr(R.string.ev_claim) + " · " + reward, Palette.gold, "claimAch") { onClaim() }
            reward.isNotEmpty() -> Text(tr(R.string.ev_paid, reward), color = Palette.dim, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Card(accent: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xCC140C24))
            .border(1.5.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) { content() }
}

/**
 * A special boss from the shared config: the campaign boss it is made from, with its own name,
 * colors, HP, damage and speed. Beating it inside its window pays its reward once; it never counts
 * for the campaign, stars or records.
 */
@Composable
fun SpecialBossScreen(profile: Profile, id: String, onExit: () -> Unit) {
    val cb = remember { Remote.boss(id) }
    if (cb == null) { LaunchedEffect(Unit) { onExit() }; return }
    val context = LocalContext.current
    val casting = remember { CastingSetup(HandTracker(context), profile.inputMode) }
    casting.mode = profile.inputMode
    val boss = cb.base
    val engine = remember {
        DuelEngine(
            Wizard(profile.name, profile.robeColor, profile.glowColor, profile.level, profile.gear, profile.spellPalette),
            Wizard(cb.name.text, boss.robe, boss.glow, 10),
        ).also { it.me.upgrades = profile.upgrades }
    }
    val brain = remember { BossBrain(engine, boss, cb.difficulty).also { it.special(cb.hp, cb.damage, cb.speed) } }
    val scene = remember {
        duelScene(context, engine, brain, casting, profile, null, spellLevel = maxOf(profile.level, boss.spellLevel), arena = com.spellcast.duel.game.Arena.forBoss(boss))
            .also { it.bossHue = cb.hue }
    }
    val scope = rememberCoroutineScope()
    DuelFrame(engine, scene, casting) {
        val phase by engine.phase.collectAsState()
        val winner by engine.winner.collectAsState()
        var paid by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(phase) {
            if (phase == Phase.COUNTDOWN) paid = null
            if (phase == Phase.OVER && winner == Side.ME && cb.window.contains(Remote.clock()) && !Remote.previewing) {
                if (AppGraph.repo.claimWeekly(cb.doneKey, cb.coins, cb.points)) paid = weeklyRewardText(cb.coins, cb.points).ifBlank { null }
            }
        }
        if (phase == Phase.OVER) {
            Box(Modifier.fillMaxSize().background(Color(0xB0000000)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(24.dp)) {
                    val won = winner == Side.ME
                    Text(if (won) tr(R.string.ev_special_won) else tr(R.string.ev_special_lost), style = glowStyle(if (won) Palette.gold else Palette.red, 26), textAlign = TextAlign.Center)
                    paid?.let { Text(tr(R.string.ev_paid, it), color = Palette.gold, fontSize = 16.sp) }
                    MagicButton(tr(R.string.ev_again), color = Palette.violet, height = 52.dp, modifier = Modifier.testTag("specialAgain")) {
                        scope.launch { brain.reset(); brain.special(cb.hp, cb.damage, cb.speed); engine.restart() }
                    }
                    MagicButton(tr(R.string.ev_back), color = Palette.red, height = 52.dp) { onExit() }
                }
            }
        }
    }
}

/**
 * A seasonal theme from the shared config on the menus: snow, blossoms, sun motes, leaves, bats or
 * festive lights drifting behind the buttons (nothing when no theme is on).
 */
@Composable
fun SeasonLayer(preview: com.spellcast.duel.remote.Season? = null) {
    val live by Remote.config.collectAsState()
    val season = preview ?: remember(live) { Remote.season() } ?: return
    var time by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(season) {
        val start = androidx.compose.runtime.withFrameNanos { it }
        while (true) androidx.compose.runtime.withFrameNanos { time = (it - start) / 1e9f }
    }
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().testTag("seasonLayer")) {
        val w = size.width; val h = size.height
        val (c1, c2) = when (season) {
            com.spellcast.duel.remote.Season.WINTER -> Color(0xDDFFFFFF) to Color(0x99BFE6FF)
            com.spellcast.duel.remote.Season.SPRING -> Color(0xDDFFB8D8) to Color(0xBBFFFFFF)
            com.spellcast.duel.remote.Season.SUMMER -> Color(0xAAFFE070) to Color(0x88FFB040)
            com.spellcast.duel.remote.Season.AUTUMN -> Color(0xDDE08A2A) to Color(0xDDB0501A)
            com.spellcast.duel.remote.Season.SPOOKY -> Color(0xCCFF8A20) to Color(0xCC8A40FF)
            com.spellcast.duel.remote.Season.FESTIVE -> Color(0xDDFFD54A) to Color(0xDDFF4A6A)
        }
        val rising = season == com.spellcast.duel.remote.Season.SUMMER
        for (i in 0 until 36) {
            val seed = i * 7919
            val lane = (seed % 997) / 997f
            val speed = 0.03f + ((seed / 13) % 40) / 900f
            val u = (time * speed + (seed % 389) / 389f) % 1f
            val x = (lane + 0.05f * kotlin.math.sin(time * 0.8f + i)) * w
            val y = if (rising) h * (1f - u) else u * h
            val r = (2.5f + (i % 4)) * density
            val c = if (i % 2 == 0) c1 else c2
            when (season) {
                com.spellcast.duel.remote.Season.SPRING, com.spellcast.duel.remote.Season.AUTUMN ->
                    drawOval(c, androidx.compose.ui.geometry.Offset(x - r * 1.4f, y - r * 0.7f), androidx.compose.ui.geometry.Size(r * 2.8f, r * 1.4f))
                com.spellcast.duel.remote.Season.FESTIVE -> drawCircle(c.copy(alpha = 0.5f + 0.5f * kotlin.math.abs(kotlin.math.sin(time * 3f + i))), r, androidx.compose.ui.geometry.Offset(x, y))
                else -> drawCircle(c, r, androidx.compose.ui.geometry.Offset(x, y))
            }
        }
    }
}
