package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.tr
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.Progression
import com.spellcast.duel.diag.Bench
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.diag.SpellTune
import com.spellcast.duel.game.AiWizard
import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.CastingSetup
import com.spellcast.duel.game.Difficulty
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Recording
import com.spellcast.duel.game.Replays
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.WatchBrain
import com.spellcast.duel.game.WatchKind
import com.spellcast.duel.game.WatchSetup
import com.spellcast.duel.game.WatchSim
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.input.HandTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Whether watch and practice fights are recorded (kept while the app runs). */
internal object WatchPrefs {
    var record = true
}

/**
 * A practice or watched fight: the player against a boss or a computer wizard that may stand
 * still (sandbox), two computer wizards, or a computer wizard against a boss; or a recording
 * played back. With its own speed, slow motion on big hits, hidden bars and the live spell tuner.
 * Nothing here is saved or rewarded.
 */
@Composable
fun WatchScreen(profile: Profile, setup: WatchSetup, replay: Int, onExit: () -> Unit, onAgain: (WatchSetup, Int) -> Unit) {
    val context = LocalContext.current
    val rec = remember { Replays.all.getOrNull(replay) }
    val casting = remember { CastingSetup(HandTracker(context), profile.inputMode) }
    val boss = setup.boss
    val engine = remember {
        val me = if (setup.kind == WatchKind.SANDBOX)
            Wizard(profile.name, profile.robeColor, profile.glowColor, Progression.MAX_LEVEL, profile.gear, profile.spellPalette).also { it.upgrades = profile.upgrades }
        else Wizard(setup.a.wizardName, setup.a.robe, setup.a.glow, setup.a.level)
        val foe = if (boss != null) Wizard(boss.hebrewName, boss.robe, boss.glow, 10) else Wizard(setup.b.wizardName, setup.b.robe, setup.b.glow, setup.b.level)
        DuelEngine(me, foe)
    }
    val brain = remember {
        val foe = if (boss != null) BossBrain(engine, boss) else AiWizard(engine, setup.b)
        val mine = if (setup.kind == WatchKind.SANDBOX || rec != null) null else AiWizard(engine, setup.a, Side.ME)
        WatchBrain(engine, setup, foe, mine, rec, recording = WatchPrefs.record && rec == null)
    }
    val scene = remember {
        duelScene(context, engine, brain, casting, profile, null, spellLevel = Progression.MAX_LEVEL, arena = boss?.let { Arena.forBoss(it) } ?: profile.arena)
    }
    // Spell-bench numbers count on this screen only.
    DisposableEffect(Unit) {
        Bench.tuning = true
        onDispose { Bench.tuning = false; brain.close() }
    }
    DuelFrame(engine, scene, casting) {
        val phase by engine.phase.collectAsState()
        val winner by engine.winner.collectAsState()
        var speed by remember { mutableStateOf(1f) }
        var auto by remember { mutableStateOf(false) }
        var hud by remember { mutableStateOf(true) }
        var tuner by remember { mutableStateOf(false) }
        var still by remember { mutableStateOf(setup.still) }
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    XChip("✕", Palette.red, "wExit") { onExit() }
                    XChip("⏱ ×" + fmt2(speed), Palette.cyan, "wSpeed") {
                        speed = when (speed) { 1f -> 0.5f; 0.5f -> 0.25f; 0.25f -> 2f; else -> 1f }
                        scene.watchTimeK = speed
                    }
                    XChip("🎬", if (auto) Palette.gold else Palette.violet, "wAuto") { auto = !auto; scene.autoSlow = auto }
                    XChip("▤", if (hud) Palette.violet else Palette.gold, "wHud") { hud = !hud; scene.hideHud = !hud }
                    XChip("⚖", if (tuner) Palette.gold else Palette.violet, "wTuner") { tuner = !tuner }
                    if (setup.kind == WatchKind.SANDBOX && rec == null) XChip("🧍", if (still) Palette.gold else Palette.violet, "wStill") { still = !still; brain.still = still }
                }
                if (rec != null) Text("⏵ " + Lx.t(Lx.P_REPLAY), color = Palette.gold, fontSize = 13.sp)
                if (tuner) LiveTuner()
            }
            if (phase == Phase.OVER) {
                Box(Modifier.fillMaxSize().background(Color(0xB0000000)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(24.dp)) {
                        val name = when (winner) { Side.ME -> engine.me.name; Side.FOE -> engine.foe.name; null -> "—" }
                        Text("🏆 $name", style = glowStyle(Palette.gold, 26), textAlign = TextAlign.Center, modifier = Modifier.testTag("wWinner"))
                        Text(Lx.t(Lx.P_RECORDED, ltr("${brain.count}"), ltr(fmt1(engine.time))), color = Palette.dim, fontSize = 13.sp)
                        MagicButton(tr(R.string.ev_again), color = Palette.violet, height = 52.dp, modifier = Modifier.testTag("wAgain")) {
                            onAgain(setup.copy(seed = Random.nextInt(1, 1_000_000)), -1)
                        }
                        if (rec == null && brain.recording && brain.count > 0) MagicButton("⏵ " + Lx.t(Lx.P_WATCH), color = Palette.gold, height = 52.dp, modifier = Modifier.testTag("wReplay")) {
                            onAgain(setup, 0)
                        }
                        MagicButton(tr(R.string.ev_back), color = Palette.red, height = 52.dp) { onExit() }
                    }
                }
            }
        }
    }
}

/** The spell bench on top of a fight: pick a spell, move its numbers, they count at once. */
@Composable
private fun LiveTuner() {
    val tunes by Bench.tunes.collectAsState()
    var spell by remember { mutableStateOf(Spell.FIREBALL) }
    Column(
        Modifier.fillMaxWidth(0.8f).clip(RoundedCornerShape(12.dp)).background(Color(0xCC0A0618)).padding(8.dp).testTag("wTunerPanel"),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (s in Spell.entries) XChip(s.hebrewName, if (s == spell) Palette.gold else Color(s.color), "wtSpell") { spell = s }
        }
        val t = tunes[spell] ?: SpellTune.NONE
        ValueSlider(t.damage, SpellTune.RANGE, 0, { "💥×" + fmt2(it) }, "wtDmg") { Bench.setTune(spell, t.copy(damage = it)) }
        ValueSlider(t.mana, SpellTune.RANGE, 0, { "💧×" + fmt2(it) }, "wtMana") { Bench.setTune(spell, t.copy(mana = it)) }
        ValueSlider(t.cooldown, SpellTune.RANGE, 0, { "⏱×" + fmt2(it) }, "wtCd") { Bench.setTune(spell, t.copy(cooldown = it)) }
    }
}

private fun bossName(b: Boss?) = b?.hebrewName ?: Lx.t(Lx.P_WIZARD)

@Composable
internal fun SandboxPage(open: (com.spellcast.duel.ui.Screen) -> Unit) {
    var boss by remember { mutableStateOf<Boss?>(null) }
    var diff by remember { mutableStateOf(Difficulty.MEDIUM) }
    var still by remember { mutableStateOf(false) }
    Picker(Lx.t(Lx.P_FOE), listOf<Boss?>(null) + Boss.campaign + Boss.megas, boss, ::bossName) { boss = it }
    if (boss == null) Choice(Lx.t(Lx.P_LEVEL), Difficulty.entries, diff, { it.hebrew }) { diff = it }
    Toggle("🧍 " + Lx.t(Lx.P_STILL), null, still, "sbStill") { still = it }
    Text(Lx.t(Lx.F_TUNE_NOTE), color = Palette.dim, fontSize = 12.sp)
    MagicButton("⚔ " + Lx.t(Lx.P_START), color = Palette.gold, height = 52.dp, modifier = Modifier.testTag("sbStart")) {
        open(Screen.Watch(WatchSetup(WatchKind.SANDBOX, boss, b = diff, still = still, seed = Random.nextInt(1, 1_000_000))))
    }
}

@Composable
internal fun AiVsAiPage(open: (Screen) -> Unit) {
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf(Difficulty.MEDIUM) }
    var b by remember { mutableStateOf(Difficulty.HARD) }
    var result by remember { mutableStateOf<WatchSim.Tally?>(null) }
    var busy by remember { mutableStateOf(false) }
    Choice(Lx.t(Lx.P_SIDE_A), Difficulty.entries, a, { it.wizardName }) { a = it; result = null }
    Choice(Lx.t(Lx.P_SIDE_B), Difficulty.entries, b, { it.wizardName }) { b = it; result = null }
    MagicButton("👁 " + Lx.t(Lx.P_WATCH), color = Palette.gold, height = 52.dp, modifier = Modifier.testTag("avWatch")) {
        open(Screen.Watch(WatchSetup(WatchKind.AI_VS_AI, null, a, b, Random.nextInt(1, 1_000_000))))
    }
    val rounds = 20
    MagicButton(if (busy) Lx.t(Lx.P_RUNNING) else "⚡ " + Lx.t(Lx.P_SIM, ltr("$rounds")), color = Palette.cyan, height = 48.dp, modifier = Modifier.testTag("avSim")) {
        if (busy) return@MagicButton
        busy = true
        scope.launch { result = withContext(Dispatchers.Default) { WatchSim.aiTally(a, b, rounds) }; busy = false }
    }
    result?.let { r ->
        val n = ltr("$rounds")
        BarChart(listOf(Bar(a.wizardName, r.aWins, Palette.cyan), Bar(b.wizardName, r.bWins, Palette.red), Bar("—", r.draws, Palette.dim)), "avChart")
        Text(Lx.t(Lx.P_WINS, a.wizardName, ltr("${r.aWins}"), n), color = Palette.text, fontSize = 13.sp, modifier = Modifier.testTag("avResult"))
        Text(Lx.t(Lx.P_WINS, b.wizardName, ltr("${r.bWins}"), n), color = Palette.text, fontSize = 13.sp)
        Text(Lx.t(Lx.P_AVG, ltr(fmt1(r.avgSeconds))), color = Palette.dim, fontSize = 13.sp)
    }
}

/** Two bosses against the same simulated player and seeds: which one is harder, and watching either. */
@Composable
internal fun BossVsBossPage(open: (Screen) -> Unit) {
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf(Boss.DRAGON) }
    var b by remember { mutableStateOf(Boss.campaign.last()) }
    var lines by remember { mutableStateOf<List<WatchSim.BossLine>?>(null) }
    var busy by remember { mutableStateOf(false) }
    Picker(Lx.t(Lx.P_SIDE_A), Boss.campaign + Boss.megas, a, { it.hebrewName }) { a = it; lines = null }
    Picker(Lx.t(Lx.P_SIDE_B), Boss.campaign + Boss.megas, b, { it.hebrewName }) { b = it; lines = null }
    val rounds = 10
    MagicButton(if (busy) Lx.t(Lx.P_RUNNING) else "⚡ " + Lx.t(Lx.P_SIM, ltr("$rounds")), color = Palette.cyan, height = 48.dp, modifier = Modifier.testTag("bvSim")) {
        if (busy) return@MagicButton
        busy = true
        scope.launch { lines = withContext(Dispatchers.Default) { listOf(a, b).map { WatchSim.bossLine(it, rounds) } }; busy = false }
    }
    lines?.let { l ->
        BarChart(l.map { Bar(it.boss.hebrewName, it.winPct, Color(it.boss.theme)) }, "bvChart")
        for (x in l) Text(x.boss.hebrewName + ": " + ltr("${x.winPct}%") + " · " + Lx.t(Lx.P_AVG, ltr(fmt1(x.avgSeconds))), color = Palette.text, fontSize = 13.sp)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (x in listOf(a, b)) XChip("👁 " + x.hebrewName, Palette.gold, "bvWatch") {
            open(Screen.Watch(WatchSetup(WatchKind.BOSS, x, a = Difficulty.HARD, seed = Random.nextInt(1, 1_000_000))))
        }
    }
}

@Composable
internal fun ReplaysPage(open: (Screen) -> Unit) {
    val context = LocalContext.current
    var record by remember { mutableStateOf(WatchPrefs.record) }
    var version by remember { mutableStateOf(0) }
    val list = remember(version) { Replays.all }
    Toggle("⏺ " + Lx.t(Lx.P_RECORD), null, record, "rpRecord") { record = it; WatchPrefs.record = it }
    if (list.isEmpty()) Text(Lx.t(Lx.P_NO_REPLAY), color = Palette.dim, fontSize = 13.sp, modifier = Modifier.testTag("rpEmpty"))
    list.forEachIndexed { i, r ->
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x22FFFFFF)).padding(8.dp)) {
            val who = when (r.setup.kind) {
                WatchKind.SANDBOX -> "🧪 " + bossName(r.setup.boss)
                WatchKind.AI_VS_AI -> "🤖 " + r.setup.a.wizardName + " / " + r.setup.b.wizardName
                WatchKind.BOSS -> "🐉 " + bossName(r.setup.boss)
            }
            Text(who, color = Palette.text, fontSize = 14.sp)
            Text(Lx.t(Lx.P_RECORDED, ltr("${r.casts.size}"), ltr(fmt1(r.seconds))), color = Palette.dim, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XChip("⏵ " + Lx.t(Lx.P_WATCH), Palette.gold, "rpWatch") { open(Screen.Watch(r.setup, i)) }
                XChip("📋", Palette.violet, "rpCopy") { copy(context, r.toJson()) }
            }
        }
    }
    XChip("📥 " + Lx.t(Lx.B_PASTE), Palette.violet, "rpPaste") {
        val r = paste(context)?.let { Recording.fromJson(it) }
        if (r == null) toast(context, Lx.t(Lx.D_BAD)) else { Replays.add(r); version++ }
    }
}
