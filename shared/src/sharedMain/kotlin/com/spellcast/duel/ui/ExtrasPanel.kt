package com.spellcast.duel.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import com.spellcast.duel.diag.Bench
import com.spellcast.duel.diag.ToolCfg
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Progression
import com.spellcast.duel.diag.ErrorLog
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.diag.SaveKeep
import com.spellcast.duel.diag.Tool
import com.spellcast.duel.game.BalanceSim
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.UpgradeSet
import com.spellcast.duel.game.Wizard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class Page {
    MAIN, BOSS, STATS, SAVES, LOG, BALANCE, EDITOR, NEWS,
    BOSS_MAKER, SPELL_LAB, ARENA_MAKER, LOOK_MAKER, ACH_MAKER, SCHEDULER, THEMES, SWITCHES,
    DASHBOARD, CODES, MAKER, EXPORT, SANDBOX, AIVAI, BVB, REPLAYS, SOUND, PARTICLE, NET, PERF,
}

/** The groups of the first page. */
private enum class Tab(val icon: String, val label: Int, val tag: String) {
    PLAYER("🧙", Lx.TAB_PLAYER, "tab_player"),
    CREATE("🛠", Lx.TAB_CREATE, "tab_create"),
    PLAY("⚔", Lx.TAB_PLAY, "tab_play"),
    LAB("🧪", Lx.TAB_LAB, "tab_lab"),
    LIVE("👥", Lx.TAB_LIVE, "tab_live"),
    DATA("📊", Lx.TAB_DATA, "tab_data"),
}

/** The menu behind the crown: every tool, its own switch, and the pages for the bigger ones, in tabs. */
@Composable
fun DiagnosticsPanel(
    onBack: () -> Unit,
    onBoss: (Boss, Int) -> Unit = { _, _ -> },
    onEffects: () -> Unit = {},
    profile: com.spellcast.duel.data.Profile = com.spellcast.duel.data.Profile(created = true),
    open: (Screen) -> Unit = {},
) {
    var page by rememberSaveable { mutableStateOf(Page.MAIN) }
    var tab by rememberSaveable { mutableStateOf(Tab.PLAYER) }
    val back = { if (page == Page.MAIN) onBack() else page = Page.MAIN }
    androidx.activity.compose.BackHandler(enabled = page != Page.MAIN) { page = Page.MAIN }
    if (page == Page.MAKER) { GiftMakerScreen(profile) { page = Page.MAIN }; return }
    val title = when (page) {
        Page.MAKER -> Lx.t(Lx.M_TITLE)
        Page.MAIN -> Lx.t(Lx.PANEL_TITLE)
        Page.BOSS -> Lx.t(Lx.P_BOSS)
        Page.STATS -> Lx.t(Lx.P_STATS)
        Page.SAVES -> Lx.t(Lx.P_SAVES)
        Page.LOG -> Lx.t(Lx.P_LOG)
        Page.BALANCE -> Lx.t(Lx.P_BAL)
        Page.EDITOR -> Lx.t(Lx.P_EDITOR)
        Page.NEWS -> Lx.t(Lx.P_NEWS)
        Page.BOSS_MAKER -> Lx.t(Lx.C_BOSSES)
        Page.SPELL_LAB -> Lx.t(Lx.C_SPELLS)
        Page.ARENA_MAKER -> Lx.t(Lx.C_ARENAS)
        Page.LOOK_MAKER -> Lx.t(Lx.C_LOOKS)
        Page.ACH_MAKER -> Lx.t(Lx.C_ACH)
        Page.SCHEDULER -> Lx.t(Lx.C_SCHED)
        Page.THEMES -> Lx.t(Lx.C_THEMES)
        Page.SWITCHES -> Lx.t(Lx.C_FLAGS)
        Page.DASHBOARD -> Lx.t(Lx.D_DASH)
        Page.CODES -> Lx.t(Lx.D_CODES)
        Page.EXPORT -> Lx.t(Lx.D_EXPORT)
        Page.SANDBOX -> Lx.t(Lx.P_SANDBOX)
        Page.AIVAI -> Lx.t(Lx.P_AIVAI)
        Page.BVB -> Lx.t(Lx.P_BVB)
        Page.REPLAYS -> Lx.t(Lx.P_REPLAY)
        Page.SOUND -> Lx.t(Lx.X_SOUND)
        Page.PARTICLE -> Lx.t(Lx.X_PARTICLE)
        Page.NET -> Lx.t(Lx.X_NET)
        Page.PERF -> Lx.t(Lx.X_PERF)
    }
    FullScreenBox {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("diagPanel")) {
            ScreenHeader("👑 $title", back, tint = Palette.gold)
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (page) {
                    Page.MAIN -> MainPage(tab, { tab = it }, onBack, onEffects) { page = it }
                    Page.BOSS -> BossPage(onBoss)
                    Page.STATS -> StatsPage()
                    Page.SAVES -> SavesPage()
                    Page.LOG -> LogPage()
                    Page.BALANCE -> BalancePage()
                    Page.EDITOR -> ConfigEditorPage(profile)
                    Page.NEWS -> NewsPage()
                    Page.BOSS_MAKER -> BossCreatorPage { id -> open(Screen.SpecialBoss(id)) }
                    Page.SPELL_LAB -> SpellLabPage { s -> Bench.tuning = true; open(Screen.Training(s)) }
                    Page.ARENA_MAKER -> ArenaEditorPage(profile)
                    Page.LOOK_MAKER -> LookDesignerPage(profile)
                    Page.ACH_MAKER -> AchievementCreatorPage(profile)
                    Page.SCHEDULER -> SchedulerPage(profile)
                    Page.THEMES -> ThemesPage()
                    Page.SWITCHES -> SwitchesPage()
                    Page.DASHBOARD -> DashboardPage(profile)
                    Page.CODES -> BatchCodesPage()
                    Page.MAKER -> Unit
                    Page.EXPORT -> ExportPage()
                    Page.SANDBOX -> SandboxPage(open)
                    Page.AIVAI -> AiVsAiPage(open)
                    Page.BVB -> BossVsBossPage(open)
                    Page.REPLAYS -> ReplaysPage(open)
                    Page.SOUND -> SoundLabPage()
                    Page.PARTICLE -> ParticleLabPage()
                    Page.NET -> NetLabPage()
                    Page.PERF -> PerfPage()
                }
                VerticalSpace(24.dp)
            }
        }
    }
}

@Composable
private fun MainPage(tab: Tab, onTab: (Tab) -> Unit, onBack: () -> Unit, onEffects: () -> Unit, open: (Page) -> Unit) {
    val cfg by Extras.cfg.collectAsState()
    if (cfg.anyOn) Text(Lx.t(Lx.ACTIVE_HINT, "✔"), color = Palette.gold, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    MagicButton(Lx.t(Lx.ALL_OFF), color = Palette.red, height = 52.dp, modifier = Modifier.testTag("diagAllOff")) {
        Extras.update { it.allOff() }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (t in Tab.entries) XChip(t.icon + " " + Lx.t(t.label), if (t == tab) Palette.gold else Palette.panelBorder, t.tag) { onTab(t) }
    }
    when (tab) {
        Tab.PLAYER -> PlayerTab(cfg, open)
        Tab.CREATE -> {
            Section(Lx.t(Lx.TAB_CREATE)) {
                PageButton("🎁 " + Lx.t(Lx.M_TITLE), "pMaker") { open(Page.MAKER) }
                DraftBar { open(Page.EDITOR) }
                PageButton("🐲 " + Lx.t(Lx.C_BOSSES), "pBossMaker") { open(Page.BOSS_MAKER) }
                PageButton("🏰 " + Lx.t(Lx.C_ARENAS), "pArenaMaker") { open(Page.ARENA_MAKER) }
                PageButton("🎨 " + Lx.t(Lx.C_LOOKS), "pLookMaker") { open(Page.LOOK_MAKER) }
                PageButton("🏅 " + Lx.t(Lx.C_ACH), "pAchMaker") { open(Page.ACH_MAKER) }
                PageButton("📅 " + Lx.t(Lx.C_SCHED), "pSched") { open(Page.SCHEDULER) }
                PageButton("❄ " + Lx.t(Lx.C_THEMES), "pThemes") { open(Page.THEMES) }
                PageButton("🔀 " + Lx.t(Lx.C_FLAGS), "pSwitches") { open(Page.SWITCHES) }
                PageButton("🌐 " + Lx.t(Lx.P_EDITOR), "pEditor") { open(Page.EDITOR) }
                PageButton("📰 " + Lx.t(Lx.P_NEWS), "pNews") { open(Page.NEWS) }
            }
        }
        Tab.PLAY -> Section(Lx.t(Lx.TAB_PLAY)) {
            PageButton("🧪 " + Lx.t(Lx.P_SANDBOX), "pSandbox") { open(Page.SANDBOX) }
            PageButton("🤖 " + Lx.t(Lx.P_AIVAI), "pAiVsAi") { open(Page.AIVAI) }
            PageButton("🐉 " + Lx.t(Lx.P_BVB), "pBossVsBoss") { open(Page.BVB) }
            PageButton("⏵ " + Lx.t(Lx.P_REPLAY), "pReplays") { open(Page.REPLAYS) }
            PageButton("🗺 " + Lx.t(Lx.P_BOSS), "pBoss") { open(Page.BOSS) }
            Text("⚖ " + Lx.t(Lx.P_TUNER) + " · 🎬 " + Lx.t(Lx.P_DIRECTOR) + " · ⏱ · ▤", color = Palette.dim, fontSize = 12.sp)
        }
        Tab.LAB -> Section(Lx.t(Lx.TAB_LAB)) {
            PageButton("✨ " + Lx.t(Lx.C_SPELLS), "pSpellLab") { open(Page.SPELL_LAB) }
            PageButton("⚖ " + Lx.t(Lx.P_BAL), "pBal") { open(Page.BALANCE) }
            PageButton("🎆 " + Lx.t(Lx.P_FX), "pFx") { onEffects() }
            PageButton("🔔 " + Lx.t(Lx.X_SOUND), "pSound") { open(Page.SOUND) }
            PageButton("💥 " + Lx.t(Lx.X_PARTICLE), "pParticle") { open(Page.PARTICLE) }
            PageButton("📡 " + Lx.t(Lx.X_NET), "pNet") { open(Page.NET) }
            PageButton("⏱ " + Lx.t(Lx.X_PERF), "pPerf") { open(Page.PERF) }
        }
        Tab.LIVE -> Section(Lx.t(Lx.TAB_LIVE)) { FriendsToolsNote() }
        Tab.DATA -> Section(Lx.t(Lx.TAB_DATA)) {
            PageButton("📈 " + Lx.t(Lx.D_DASH), "pDash") { open(Page.DASHBOARD) }
            PageButton("🎟 " + Lx.t(Lx.D_CODES), "pCodes") { open(Page.CODES) }
            PageButton("📦 " + Lx.t(Lx.D_EXPORT), "pExport") { open(Page.EXPORT) }
            PageButton("💾 " + Lx.t(Lx.P_SAVES), "pSaves") { open(Page.SAVES) }
            PageButton("🐞 " + Lx.t(Lx.P_LOG), "pLog") { open(Page.LOG) }
        }
    }
    MagicButton(Lx.t(Lx.CLOSE), color = Palette.violet, height = 60.dp, sub = Lx.t(Lx.CLOSE_SUB), modifier = Modifier.testTag("diagClose")) {
        Extras.close()
        onBack()
    }
}

@Composable
private fun PlayerTab(cfg: ToolCfg, open: (Page) -> Unit) {
    Section(Lx.t(Lx.SEC_PLAYER)) {
        ToolToggle("🔓 " + Lx.t(Lx.T_OPEN), Lx.t(Lx.T_OPEN_SUB), cfg.allOpen, "tOpen") { t -> Extras.update { it.copy(allOpen = t) } }
        ToolToggle("🛡 " + Lx.t(Lx.T_NOHP), null, cfg.noHpLoss, "tNoHp") { t -> Extras.update { it.copy(noHpLoss = t) } }
        ToolToggle("💧 " + Lx.t(Lx.T_MANA), null, cfg.freeMana, "tMana") { t -> Extras.update { it.copy(freeMana = t) } }
        ToolToggle("💥 " + Lx.t(Lx.T_DMG), null, cfg.damage, "tDmg") { t -> Extras.update { it.copy(damage = t) } }
        if (cfg.damage.on) ValueSlider(cfg.damageK, 0.5f..10f, 18, { "×" + fmt1(it) }, "tDmgK") { v -> Extras.update { it.copy(damageK = v) } }
        ToolToggle("⏱ " + Lx.t(Lx.T_CD), null, cfg.cooldown, "tCd") { t -> Extras.update { it.copy(cooldown = t) } }
        if (cfg.cooldown.on) ValueSlider(cfg.cooldownK, 0.1f..1f, 8, { "×" + fmt1(it) }, "tCdK") { v -> Extras.update { it.copy(cooldownK = v) } }
    }
    Section(Lx.t(Lx.SEC_SOLO)) {
        Toggle("📊 " + Lx.t(Lx.T_OVERLAY), Lx.t(Lx.T_OVERLAY_SUB), cfg.overlay, "tOverlay") { v -> Extras.update { it.copy(overlay = v) } }
        Text("🐢 " + Lx.t(Lx.T_SPEED), color = Palette.text, fontSize = 15.sp)
        ValueSlider(cfg.timeK, 0.25f..3f, 10, { "×" + fmt2(it) }, "tSpeed") { v -> Extras.update { it.copy(timeK = v) } }
        Toggle("📷 " + Lx.t(Lx.T_PHOTO), Lx.t(Lx.T_PHOTO_SUB), cfg.photo, "tPhoto") { v -> Extras.update { it.copy(photo = v, freeze = false) } }
        Toggle("🎯 " + Lx.t(Lx.T_DUMMY), Lx.t(Lx.T_DUMMY_SUB), cfg.dummy, "tDummy") { v -> Extras.update { it.copy(dummy = v) } }
        Toggle("🐌 " + Lx.t(Lx.T_LOWEND), Lx.t(Lx.T_LOWEND_SUB), cfg.lowEnd, "tLowEnd") { v -> Extras.update { it.copy(lowEnd = v) } }
        Stepper("🌊 " + Lx.t(Lx.T_WAVE), Lx.t(Lx.T_WAVE_SUB), cfg.startWave, "${cfg.startWave}", "tWave", 1..500) { v -> Extras.update { it.copy(startWave = v) } }
        val day = LocalDate.now().plusDays(cfg.dayShift.toLong())
        val shift = if (cfg.dayShift == 0) "" else " (" + (if (cfg.dayShift > 0) "+" else "") + cfg.dayShift + ")"
        Stepper("📅 " + Lx.t(Lx.T_DAY), null, cfg.dayShift, "$day$shift", "tDay", -400..400) { v -> Extras.update { it.copy(dayShift = v) } }
    }
    PageButton("✏ " + Lx.t(Lx.P_STATS), "pStats") { open(Page.STATS) }
}

// ---------------------------------------------------------------------------------------------
// Pages
// ---------------------------------------------------------------------------------------------

@Composable
private fun BossPage(onBoss: (Boss, Int) -> Unit) {
    var open by remember { mutableStateOf<Boss?>(null) }
    for (b in Boss.campaign + Boss.megas) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF))
                .clickable { open = if (open == b) null else b }.padding(10.dp).testTag("boss_${b.name}"),
        ) {
            Text(b.hebrewName, color = Color(b.theme).copy(alpha = 1f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (open == b) {
                // The phase count comes from the boss's own rules.
                val phases = remember(b) {
                    runCatching { BossBrain(DuelEngine(Wizard("a", 0, 0, 60), Wizard("b", 0, 0, 10)), b).phaseMarkers.size + 1 }.getOrDefault(1)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (ph in 1..phases) XChip(Lx.t(Lx.PHASE) + " " + ltr("$ph"), Palette.gold, "phase_$ph") { onBoss(b, ph) }
                }
            }
        }
    }
}

/** Enough to type the largest balance there is. */
internal const val BALANCE_DIGITS = 19

/** A typed balance: anything too big for a number is the biggest one; null for nothing typed. */
internal fun amountOf(s: String): Long? = s.filter { it.isDigit() }.takeIf { it.isNotEmpty() }?.let { it.toLongOrNull() ?: Long.MAX_VALUE }

@Composable
private fun StatsPage() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var loaded by remember { mutableStateOf(false) }
    var xp by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("") }
    var coins by remember { mutableStateOf("") }
    val levels = remember { mutableStateMapOf<Spell, Int>() }
    LaunchedEffect(Unit) {
        val p = AppGraph.repo.savedProfile.first()
        xp = "${p.xp}"; points = "${p.magicPoints}"; coins = "${p.goldCoins}"
        levels.clear(); levels.putAll(p.upgradeLevels)
        loaded = true
    }
    if (!loaded) return
    val level = Progression.levelForXp(xp.toLongOrNull() ?: 0L)
    Section("📈 " + Lx.t(Lx.S_LEVEL)) {
        Stepper(Lx.t(Lx.S_LEVEL), null, level, "$level", "sLevel", 1..Progression.MAX_LEVEL) { v -> xp = "${Progression.totalXpForLevel(v)}" }
        NumberField(Lx.t(Lx.S_XP), xp, "sXp", BALANCE_DIGITS) { xp = it }
        NumberField(Lx.t(Lx.S_POINTS), points, "sPoints", BALANCE_DIGITS) { points = it }
        NumberField(Lx.t(Lx.S_COINS), coins, "sCoins", BALANCE_DIGITS) { coins = it }
    }
    Section("🔮 " + Lx.t(Lx.S_UPG)) {
        for (s in Spell.entries) {
            val lv = levels[s] ?: 0
            Stepper(s.hebrewName, null, lv, "$lv", "sUp_${s.name}", 0..UpgradeSet.MAX_LEVEL, big = 5) { v -> levels[s] = v }
        }
    }
    MagicButton(Lx.t(Lx.SAVE), color = Palette.gold, height = 52.dp, modifier = Modifier.testTag("sSave")) {
        scope.launch {
            AppGraph.repo.setStats(amountOf(xp), amountOf(points), amountOf(coins), levels.toMap())
            toast(context, Lx.t(Lx.SAVED))
        }
    }
}

@Composable
private fun SavesPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var copies by remember { mutableStateOf(SaveKeep.list(context)) }
    var sure by remember { mutableStateOf(false) }
    fun refresh() { copies = SaveKeep.list(context) }
    suspend fun backup() = withContext(Dispatchers.IO) { SaveKeep.add(context, AppGraph.repo.exportSave()) }
    MagicButton("💾 " + Lx.t(Lx.B_NOW), color = Palette.cyan, height = 52.dp, modifier = Modifier.testTag("bNow")) {
        scope.launch { backup(); refresh(); toast(context, Lx.t(Lx.B_DONE)) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MagicButton("📋 " + Lx.t(Lx.B_COPY), color = Palette.violet, height = 48.dp, modifier = Modifier.weight(1f).testTag("bCopy")) {
            scope.launch { copy(context, AppGraph.repo.exportSave()) }
        }
        MagicButton("📥 " + Lx.t(Lx.B_PASTE), color = Palette.violet, height = 48.dp, modifier = Modifier.weight(1f).testTag("bPaste")) {
            val text = paste(context)
            scope.launch {
                if (text == null || com.spellcast.duel.data.SaveDump.read(text) == null) { toast(context, Lx.t(Lx.B_BAD)); return@launch }
                backup()
                AppGraph.repo.importSave(text)
                refresh()
                toast(context, Lx.t(Lx.B_DONE))
            }
        }
    }
    if (copies.isEmpty()) Text(Lx.t(Lx.B_NONE), color = Palette.dim, fontSize = 13.sp)
    for (c in copies) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val time = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.ROOT).format(java.util.Date(c.time))
            Text(ltr(time) + "  ·  " + ltr("${(c.bytes + 1023) / 1024} KB"), maxLines = 1, softWrap = false, color = Palette.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
            XChip(Lx.t(Lx.B_RESTORE), Palette.gold, "bRestore") {
                val json = SaveKeep.read(c)
                scope.launch {
                    if (json == null || com.spellcast.duel.data.SaveDump.read(json) == null) { toast(context, Lx.t(Lx.B_BAD)); return@launch }
                    backup()
                    AppGraph.repo.importSave(json)
                    refresh()
                    toast(context, Lx.t(Lx.B_DONE))
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.width(6.dp))
            XChip(Lx.t(Lx.B_DELETE), Palette.red, "bDelete") { SaveKeep.delete(c); refresh() }
        }
    }
    MagicButton(
        "⚠ " + Lx.t(Lx.B_RESET), color = Palette.red, height = 56.dp,
        sub = if (sure) Lx.t(Lx.B_RESET_SURE) else null, modifier = Modifier.testTag("bReset"),
    ) {
        if (!sure) { sure = true; return@MagicButton }
        sure = false
        scope.launch {
            backup()
            AppGraph.repo.resetSave()
            refresh()
            toast(context, Lx.t(Lx.B_DONE))
        }
    }
}

@Composable
private fun LogPage() {
    val context = LocalContext.current
    var text by remember { mutableStateOf(ErrorLog.text()) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MagicButton("📋 " + Lx.t(Lx.L_COPY), color = Palette.cyan, height = 48.dp, modifier = Modifier.weight(1f).testTag("lCopy")) {
            copy(context, ErrorLog.report(netReport() + "\n\n" + text))
        }
        MagicButton(Lx.t(Lx.L_CLEAR), color = Palette.red, height = 48.dp, modifier = Modifier.weight(1f).testTag("lClear")) {
            ErrorLog.clear(); text = ""
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text.ifBlank { Lx.t(Lx.L_EMPTY) }, color = Palette.text, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0x55000000)).padding(10.dp).testTag("lText"),
        )
    }
}

private data class BalanceRow(val boss: Boss, val winPct: Int, val seconds: Int)

@Composable
private fun BalancePage() {
    val scope = rememberCoroutineScope()
    val rows = remember { mutableStateListOf<BalanceRow>() }
    var running by remember { mutableStateOf(false) }
    var done by remember { mutableIntStateOf(0) }
    val bosses = remember { Boss.campaign + Boss.megas }
    val games = 3
    Text(Lx.t(Lx.BAL_SUB, ltr("$games")), color = Palette.dim, fontSize = 13.sp)
    MagicButton(Lx.t(Lx.BAL_RUN), color = Palette.gold, height = 52.dp, enabled = !running, modifier = Modifier.testTag("balRun")) {
        running = true; rows.clear(); done = 0
        scope.launch {
            for (b in bosses) {
                val results = withContext(Dispatchers.Default) {
                    (1..games).map { seed -> ensureActive(); BalanceSim.fight(b, seed * 31 + b.ordinal) }
                }
                rows.add(BalanceRow(b, results.count { it.won } * 100 / games, results.map { it.seconds }.average().roundToInt()))
                done++
            }
            running = false
        }
    }
    if (running) Text(Lx.t(Lx.BAL_RUNNING, ltr("$done"), ltr("${bosses.size}")), color = Palette.gold, fontSize = 13.sp)
    for (r in rows) {
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(r.boss.hebrewName, color = Palette.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
            val c = when { r.winPct >= 90 -> Palette.cyan; r.winPct >= 34 -> Palette.gold; else -> Palette.red }
            Text(Lx.t(Lx.BAL_ROW, ltr("${r.winPct}%"), ltr("${r.seconds}")), color = c, fontSize = 13.sp)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Building blocks
// ---------------------------------------------------------------------------------------------

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Panel(Modifier.fillMaxWidth(), border = Palette.gold.copy(alpha = 0.6f)) {
        Text(title, color = Palette.gold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        VerticalSpace(6.dp)
        content()
    }
}

@Composable
internal fun Toggle(label: String, sub: String?, value: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Palette.text, fontSize = 15.sp)
            if (sub != null) Text(sub, color = Palette.dim, fontSize = 12.sp)
        }
        Switch(
            checked = value, onCheckedChange = { SoundEngine.play(Sfx.CLICK, 0.5f); onChange(it) },
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.gold, checkedThumbColor = Color.White),
            modifier = Modifier.testTag(tag),
        )
    }
}

/** A tool's own switch, and under it (while on) the switch that lets it work in games with friends. */
@Composable
private fun ToolToggle(label: String, sub: String?, tool: Tool, tag: String, set: (Tool) -> Unit) {
    Toggle(label, sub, tool.on, tag) { set(tool.copy(on = it)) }
    if (tool.on) Row(Modifier.fillMaxWidth().padding(start = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("👥 " + Lx.t(Lx.SHARED), color = Palette.dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = tool.shared, onCheckedChange = { SoundEngine.play(Sfx.CLICK, 0.5f); set(tool.copy(shared = it)) },
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.cyan, checkedThumbColor = Color.White),
            modifier = Modifier.testTag("${tag}Shared"),
        )
    }
}

@Composable
internal fun ValueSlider(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, fmt: (Float) -> String, tag: String, onDone: (Float) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Slider(
            value = v, onValueChange = { v = it }, onValueChangeFinished = { onDone(v) },
            valueRange = range, steps = steps,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Palette.gold),
            modifier = Modifier.weight(1f).testTag(tag),
        )
        Text(ltr(fmt(v)), maxLines = 1, softWrap = false, color = Palette.gold, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
internal fun Stepper(label: String, sub: String?, value: Int, shown: String, tag: String, range: IntRange, big: Int = 10, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = Palette.text, fontSize = 15.sp)
        if (sub != null) Text(sub, color = Palette.dim, fontSize = 12.sp)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                fun set(v: Int) = onChange(v.coerceIn(range.first, range.last))
                XChip("−$big", Palette.violet, "${tag}_mm") { set(value - big) }
                XChip("−", Palette.violet, "${tag}_m") { set(value - 1) }
                Text(shown, color = Palette.gold, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).testTag("${tag}_v"))
                XChip("+", Palette.violet, "${tag}_p") { set(value + 1) }
                XChip("+$big", Palette.violet, "${tag}_pp") { set(value + big) }
            }
        }
    }
}

@Composable
internal fun NumberField(label: String, value: String, tag: String, digits: Int = 9, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { s -> onChange(s.filter { it.isDigit() }.take(digits)) },
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag(tag),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Palette.gold, unfocusedBorderColor = Palette.panelBorder,
            focusedTextColor = Palette.text, unfocusedTextColor = Palette.text,
        ),
    )
}

@Composable
internal fun XChip(text: String, color: Color, tag: String, onClick: () -> Unit) {
    Text(
        text, color = Color.White, fontSize = 14.sp, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.35f))
            .border(1.dp, color.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
            .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp).testTag(tag),
    )
}

@Composable
internal fun PageButton(text: String, tag: String, onClick: () -> Unit) {
    MagicButton(text, color = Palette.gold, height = 48.dp, modifier = Modifier.testTag(tag), onClick = onClick)
}

internal fun fmt1(v: Float) = String.format(java.util.Locale.ROOT, "%.1f", v)
internal fun fmt2(v: Float) = String.format(java.util.Locale.ROOT, "%.2f", v)

internal fun toast(context: Context, text: String) {
    android.os.Handler(android.os.Looper.getMainLooper()).post { Toast.makeText(context, text, Toast.LENGTH_SHORT).show() }
}

internal fun copy(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Spellcast", text))
    toast(context, Lx.t(Lx.COPIED))
}

internal fun paste(context: Context): String? {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
}
