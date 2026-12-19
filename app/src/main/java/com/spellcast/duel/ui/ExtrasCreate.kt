package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.data.Profile
import com.spellcast.duel.diag.Bench
import com.spellcast.duel.diag.Draft
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.diag.SpellTune
import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Spell
import com.spellcast.duel.remote.Feature
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteConfig
import com.spellcast.duel.remote.RemoteContent
import com.spellcast.duel.remote.Season
import com.spellcast.duel.remote.Stat
import com.spellcast.duel.remote.Weather
import org.json.JSONObject

/** One item of a draft list being edited: a JSON object, re-read on every change. */
internal class Form(o: JSONObject) {
    var text by mutableStateOf(o.toString())
    val o: JSONObject get() = JSONObject(text)
    fun s(k: String, def: String = ""): String = o.optString(k, def)
    fun f(k: String, def: Float): Float = o.optDouble(k, def.toDouble()).toFloat()
    fun i(k: String, def: Int = 0): Int = o.optInt(k, def)
    fun b(k: String): Boolean = o.optBoolean(k, false)
    fun set(k: String, v: Any?) { text = o.apply { if (v == null || v == "") remove(k) else put(k, v) }.toString() }
    fun two(k: String, he: Boolean): String = o.optJSONObject(k)?.optString(if (he) "he" else "en", "") ?: o.optString(k, "")
    fun setTwo(k: String, he: Boolean, v: String) {
        val cur = o.optJSONObject(k) ?: JSONObject().put("he", o.optString(k, "")).put("en", o.optString(k, ""))
        cur.put(if (he) "he" else "en", v)
        set(k, cur)
    }
}

private fun newId(prefix: String) = prefix + (System.currentTimeMillis() / 1000 % 1_000_000)

/** The draft's preview switch and the way to publish, at the top of the create tab. */
@Composable
internal fun DraftBar(onPublish: () -> Unit) {
    var on by remember { mutableStateOf(Remote.previewing) }
    Toggle("👁 " + Lx.t(Lx.C_PREVIEW), Lx.t(Lx.C_PREVIEW_SUB), on, "draftPreview") { v -> Draft.preview(v); on = Remote.previewing }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        XChip("🌐 " + Lx.t(Lx.C_PUBLISH), Palette.gold, "draftPublish") { onPublish() }
        XChip("↺ " + Lx.t(Lx.C_RESET), Palette.red, "draftReset") { Draft.reset(); if (on) Draft.preview(true) }
    }
}

/**
 * A list editor for one part of the draft: the saved items as chips, a form for the chosen one,
 * "save to the draft" (checked by the same reader every phone uses) and remove.
 */
@Composable
private fun DraftList(
    key: String, prefix: String, blank: () -> JSONObject, check: (RemoteConfig, String) -> Boolean,
    extra: @Composable (Form) -> Unit = {}, form: @Composable (Form) -> Unit,
) {
    var version by remember { mutableStateOf(0) }
    val items = remember(version) { Draft.items(key) }
    var editing by remember { mutableStateOf<Form?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (it in items) XChip(it.optString("id"), if (editing?.s("id") == it.optString("id")) Palette.gold else Palette.violet, "item_$key") {
            editing = Form(it); note = null
        }
        XChip("＋ " + Lx.t(Lx.F_NEW), Palette.cyan, "new_$key") { editing = Form(blank().put("id", newId(prefix))); note = null }
    }
    val f = editing ?: return
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x22FFFFFF)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Field(Lx.t(Lx.E_ID), f.s("id")) { f.set("id", it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '-' }.take(40)) }
        form(f)
        Field(Lx.t(Lx.E_START), f.s("start")) { f.set("start", it.trim()) }
        Field(Lx.t(Lx.E_END), f.s("end")) { f.set("end", it.trim()) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            XChip("💾 " + Lx.t(Lx.F_SAVE), Palette.gold, "save_$key") {
                Draft.upsert(key, f.o)
                val ok = Draft.parsed()?.let { check(it, f.s("id")) } == true
                note = if (ok) Lx.t(Lx.F_SAVED) else Lx.t(Lx.F_INVALID)
                if (Remote.previewing) Draft.preview(true)
                version++
            }
            XChip("✕ " + Lx.t(Lx.E_REMOVE), Palette.red, "remove_$key") { Draft.remove(key, f.s("id")); editing = null; version++ }
        }
        extra(f)
        note?.let { Text(it, color = Palette.gold, fontSize = 13.sp, modifier = Modifier.testTag("formNote")) }
    }
}

private val SWATCHES = listOf(
    0xFFFF4A4A, 0xFFFF8A2A, 0xFFFFD54A, 0xFF9CFF5A, 0xFF3AD98A, 0xFF5CF0FF, 0xFF4A8AFF, 0xFF8A5CFF,
    0xFFD05CFF, 0xFFFF5CB0, 0xFFFFFFFF, 0xFFB0B0C0, 0xFF1A2A6C, 0xFF2A1A3A, 0xFF5A1A1A, 0xFF000000,
).map { it.toInt() }

/** A color as swatches plus a "#RRGGBB" field. */
@Composable
internal fun ColorField(label: String, value: Int?, onPick: (Int) -> Unit) {
    Text(label, color = Palette.dim, fontSize = 12.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (c in SWATCHES) Box(
            Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                .border(if (c == value) 3.dp else 1.dp, if (c == value) Palette.gold else Color(0x66FFFFFF), CircleShape)
                .clickable { onPick(c) },
        )
    }
    var hex by remember(value) { mutableStateOf(value?.let { RemoteContent.colorText(it) } ?: "") }
    Field("#RRGGBB", hex) { hex = it; RemoteContent.color(it)?.let(onPick) }
}

@Composable
internal fun BossCreatorPage(onTry: (String) -> Unit) {
    DraftList("bosses", "boss", { JSONObject().put("base", Boss.DRAGON.name).put("hp", 1).put("damage", 1).put("speed", 1) },
        check = { c, id -> c.content.bosses.any { it.id == id } },
        extra = { f ->
            XChip("⚔ " + Lx.t(Lx.F_TRY), Palette.cyan, "tryBoss") {
                Draft.upsert("bosses", f.o); Draft.preview(true)
                if (Remote.boss(f.s("id")) != null) onTry(f.s("id"))
            }
        },
    ) { f ->
        Field(Lx.t(Lx.F_NAME_HE), f.two("name", true)) { f.setTwo("name", true, it) }
        Field(Lx.t(Lx.F_NAME_EN), f.two("name", false)) { f.setTwo("name", false, it) }
        val base = Boss.entries.firstOrNull { it.name == f.s("base") } ?: Boss.DRAGON
        Picker(Lx.t(Lx.F_BASE), Boss.campaign + Boss.megas, base, { it.hebrewName }) { b -> b?.let { f.set("base", it.name) } }
        Text("🎨 " + Lx.t(Lx.F_HUE), color = Palette.text, fontSize = 14.sp)
        ValueSlider(f.f("hue", 0f), RemoteContent.HUE, 35, { "${it.toInt()}°" }, "bHue") { f.set("hue", it.toInt()) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (k in 0 until 6) {
                val hue = f.f("hue", 0f)
                Box(Modifier.size(22.dp).clip(CircleShape).background(Color(hueShift(if (k % 2 == 0) base.robe else base.glow, hue))))
            }
        }
        Text("❤ " + Lx.t(Lx.F_HP), color = Palette.text, fontSize = 14.sp)
        ValueSlider(f.f("hp", 1f), RemoteContent.HP, 19, { "×" + fmt1(it) }, "bHp") { f.set("hp", (it * 10).toInt() / 10.0) }
        Text("💥 " + Lx.t(Lx.F_DMG), color = Palette.text, fontSize = 14.sp)
        ValueSlider(f.f("damage", 1f), RemoteContent.DAMAGE, 14, { "×" + fmt1(it) }, "bDmg") { f.set("damage", (it * 10).toInt() / 10.0) }
        Text("⚡ " + Lx.t(Lx.F_SPEED), color = Palette.text, fontSize = 14.sp)
        ValueSlider(f.f("speed", 1f), RemoteContent.SPEED, 9, { "×" + fmt1(it) }, "bSpeed") { f.set("speed", (it * 10).toInt() / 10.0) }
        val diff = BossDifficulty.entries.firstOrNull { it.name.equals(f.s("difficulty", "NORMAL"), true) } ?: BossDifficulty.NORMAL
        Choice(Lx.t(Lx.E_DIFF), listOf(BossDifficulty.EASY, BossDifficulty.NORMAL, BossDifficulty.HARD), diff, { it.hebrew }) { f.set("difficulty", it.name.lowercase()) }
        NumberField(Lx.t(Lx.S_COINS), "${f.i("coins")}", "bCoins") { f.set("coins", (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD)) }
        NumberField(Lx.t(Lx.S_POINTS), "${f.i("points")}", "bPoints") { f.set("points", (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD)) }
    }
}

/** [c] turned by [deg] degrees around the color wheel (the same turn the boss art gets). */
internal fun hueShift(c: Int, deg: Float): Int {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c, hsv)
    hsv[0] = ((hsv[0] + deg) % 360f + 360f) % 360f
    return android.graphics.Color.HSVToColor(hsv)
}

@Composable
internal fun ArenaEditorPage(profile: Profile) {
    DraftList("arenas", "arena", { JSONObject().put("base", Arena.TOWER.name).put("tint", "#8A5CFF").put("tintAmount", 0.25).put("weather", "none") },
        check = { c, id -> c.content.arenas.any { it.id == id } },
    ) { f ->
        Field(Lx.t(Lx.F_NAME_HE), f.two("name", true)) { f.setTwo("name", true, it) }
        Field(Lx.t(Lx.F_NAME_EN), f.two("name", false)) { f.setTwo("name", false, it) }
        val base = Arena.entries.firstOrNull { it.name == f.s("base") } ?: Arena.TOWER
        Choice(Lx.t(Lx.F_BASE), Arena.entries, base, { it.emoji + " " + it.hebrewName }) { f.set("base", it.name) }
        val tint = RemoteContent.color(f.s("tint")) ?: 0xFF8A5CFF.toInt()
        ColorField(Lx.t(Lx.F_TINT), tint) { f.set("tint", RemoteContent.colorText(it)) }
        Text(Lx.t(Lx.F_AMOUNT), color = Palette.text, fontSize = 14.sp)
        ValueSlider(f.f("tintAmount", 0.25f), 0f..0.6f, 11, { "${(it * 100).toInt()}%" }, "aAmount") { f.set("tintAmount", (it * 100).toInt() / 100.0) }
        val fog = RemoteContent.color(f.s("fog"))
        ColorField(Lx.t(Lx.F_FOG), fog) { f.set("fog", RemoteContent.colorText(it)) }
        val weather = Weather.entries.firstOrNull { it.name.equals(f.s("weather"), true) } ?: Weather.NONE
        Choice(Lx.t(Lx.F_WEATHER), Weather.entries, weather, { it.name.lowercase() }) { f.set("weather", it.name.lowercase()) }
        // The arena with the wash and fog over it, as a quick look.
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp))) {
            ArenaPreview(base, profile.graphics, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color(tint).copy(alpha = f.f("tintAmount", 0.25f))))
            if (fog != null && fog != 0xFF000000.toInt()) Box(
                Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(fog).copy(alpha = 0.55f))),
            )
        }
    }
}

@Composable
internal fun LookDesignerPage(profile: Profile) {
    DraftList("looks", "look", { JSONObject().put("robe", "#1A2A6C").put("glow", "#5CF0FF") },
        check = { c, id -> c.content.looks.any { it.id == id } },
    ) { f ->
        Field(Lx.t(Lx.F_NAME_HE), f.two("name", true)) { f.setTwo("name", true, it) }
        Field(Lx.t(Lx.F_NAME_EN), f.two("name", false)) { f.setTwo("name", false, it) }
        val robe = RemoteContent.color(f.s("robe"))
        val glow = RemoteContent.color(f.s("glow"))
        ColorField(Lx.t(Lx.F_ROBE), robe) { f.set("robe", RemoteContent.colorText(it)) }
        ColorField(Lx.t(Lx.F_GLOW), glow) { f.set("glow", RemoteContent.colorText(it)) }
        if (robe != null && glow != null) Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF120A22))) {
            WizardPortrait(robe, glow, Modifier.fillMaxSize(), profile.gear)
        }
    }
}

@Composable
internal fun AchievementCreatorPage(profile: Profile) {
    DraftList("achievements", "ach", { JSONObject().put("stat", "wins").put("target", 10).put("coins", 200) },
        check = { c, id -> c.content.achievements.any { it.id == id } },
    ) { f ->
        Field(Lx.t(Lx.E_TITLE_HE), f.two("title", true)) { f.setTwo("title", true, it) }
        Field(Lx.t(Lx.E_TITLE_EN), f.two("title", false)) { f.setTwo("title", false, it) }
        val stat = Stat.entries.firstOrNull { it.name.equals(f.s("stat"), true) } ?: Stat.WINS
        Choice(Lx.t(Lx.F_STAT), Stat.entries, stat, { statName(it) }) { f.set("stat", it.name.lowercase()) }
        NumberField(Lx.t(Lx.F_TARGET) + " (" + statValue(profile, stat) + ")", "${f.i("target")}", "aTarget") { f.set("target", (it.toIntOrNull() ?: 1).coerceIn(1, RemoteContent.MAX_TARGET)) }
        NumberField(Lx.t(Lx.S_COINS), "${f.i("coins")}", "aCoins") { f.set("coins", (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD)) }
        NumberField(Lx.t(Lx.S_POINTS), "${f.i("points")}", "aPoints") { f.set("points", (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD)) }
    }
}

@Composable
internal fun ThemesPage() {
    DraftList("themes", "season", { JSONObject().put("season", "winter") },
        check = { c, id -> c.content.themes.any { it.id == id } },
    ) { f ->
        val season = Season.entries.firstOrNull { it.name.equals(f.s("season"), true) } ?: Season.WINTER
        Choice(Lx.t(Lx.F_SEASON), Season.entries, season, { it.name.lowercase() }) { f.set("season", it.name.lowercase()) }
        Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF120A22))) { SeasonLayer(season) }
    }
}

/** Feature switches and the maintenance note (both whole objects in the draft). */
@Composable
internal fun SwitchesPage() {
    var version by remember { mutableStateOf(0) }
    val features = remember(version) { Draft.json().optJSONObject("features") ?: JSONObject() }
    Section("🔌 " + Lx.t(Lx.C_FLAGS)) {
        for (f in Feature.entries) {
            val key = f.name.lowercase()
            Toggle(key, null, features.optBoolean(key, true), "flag_$key") { on ->
                val o = Draft.json().optJSONObject("features") ?: JSONObject()
                if (on) o.remove(key) else o.put(key, false)
                Draft.put("features", if (o.length() == 0) null else o)
                if (Remote.previewing) Draft.preview(true)
                version++
            }
        }
    }
    val m = remember(version) { Form(Draft.json().optJSONObject("maintenance") ?: JSONObject()) }
    Section("🛠 " + Lx.t(Lx.C_MAINT)) {
        Field(Lx.t(Lx.E_TEXT_HE), m.two("text", true), lines = 2) { m.setTwo("text", true, it) }
        Field(Lx.t(Lx.E_TEXT_EN), m.two("text", false), lines = 2) { m.setTwo("text", false, it) }
        Toggle(Lx.t(Lx.F_BLOCK_ONLINE), null, m.b("blockOnline"), "mBlock") { m.set("blockOnline", it) }
        Field(Lx.t(Lx.E_START), m.s("start")) { m.set("start", it.trim()) }
        Field(Lx.t(Lx.E_END), m.s("end")) { m.set("end", it.trim()) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            XChip("💾 " + Lx.t(Lx.F_SAVE), Palette.gold, "mSave") { Draft.put("maintenance", m.o); if (Remote.previewing) Draft.preview(true); version++ }
            XChip("✕ " + Lx.t(Lx.E_REMOVE), Palette.red, "mRemove") { Draft.put("maintenance", null); version++ }
        }
    }
}

/**
 * The spell lab: damage, mana and cooldown of any spell, tried at once in the sandbox; a change can
 * then go to the shared balance (kept within its limits there).
 */
@Composable
internal fun SpellLabPage(onTry: (Spell) -> Unit) {
    val tunes by Bench.tunes.collectAsState()
    var spell by remember { mutableStateOf(Spell.FIREBALL) }
    var note by remember { mutableStateOf<String?>(null) }
    Text(Lx.t(Lx.F_TUNE_NOTE), color = Palette.dim, fontSize = 12.sp)
    Picker("✨", Spell.entries, spell, { it.hebrewName }) { s -> s?.let { spell = it } }
    val t = tunes[spell] ?: SpellTune.NONE
    Text("💥 " + Lx.t(Lx.F_DMG), color = Palette.text, fontSize = 14.sp)
    ValueSlider(t.damage, SpellTune.RANGE, 0, { "×" + fmt2(it) }, "slDmg") { Bench.setTune(spell, t.copy(damage = it)) }
    Text("💧 " + Lx.t(Lx.F_MANA), color = Palette.text, fontSize = 14.sp)
    ValueSlider(t.mana, SpellTune.RANGE, 0, { "×" + fmt2(it) }, "slMana") { Bench.setTune(spell, t.copy(mana = it)) }
    Text("⏱ " + Lx.t(Lx.F_CD), color = Palette.text, fontSize = 14.sp)
    ValueSlider(t.cooldown, SpellTune.RANGE, 0, { "×" + fmt2(it) }, "slCd") { Bench.setTune(spell, t.copy(cooldown = it)) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        XChip("⚔ " + Lx.t(Lx.F_TRY), Palette.cyan, "slTry") { onTry(spell) }
        XChip("⚖ " + Lx.t(Lx.F_TO_BALANCE), Palette.gold, "slBalance") {
            val b = Draft.json().optJSONObject("balance") ?: JSONObject()
            fun put(part: String, v: Float) {
                val o = b.optJSONObject(part) ?: JSONObject()
                val k = v.coerceIn(RemoteConfig.BALANCE_MIN, RemoteConfig.BALANCE_MAX)
                if (k == 1f) o.remove(spell.name) else o.put(spell.name, (k * 100).toInt() / 100.0)
                b.put(part, o)
            }
            put("spellDamage", t.damage); put("manaCost", t.mana); put("cooldown", t.cooldown)
            Draft.put("balance", b)
            note = Lx.t(Lx.F_SAVED)
        }
        XChip("↺ " + Lx.t(Lx.F_CLEAR), Palette.red, "slClear") { Bench.clearTunes() }
    }
    note?.let { Text(it, color = Palette.gold, fontSize = 13.sp) }
    for ((s, v) in tunes) Text(
        ltr(s.name.lowercase() + "  ×" + fmt2(v.damage) + " / ×" + fmt2(v.mana) + " / ×" + fmt2(v.cooldown)),
        color = Palette.dim, fontSize = 12.sp,
    )
}

/**
 * The event scheduler: every dated item of the draft in time order (on now, coming up), and the
 * menu as it would look on a chosen day (the date tool moves this phone's clock for the preview).
 */
@Composable
internal fun SchedulerPage(profile: Profile) {
    val cfg by Extras.cfg.collectAsState()
    val draft = remember { Draft.json() }
    data class Row(val kind: String, val id: String, val start: String, val end: String)
    val rows = remember(draft) {
        val out = ArrayList<Row>()
        for (k in listOf("messages", "events", "bosses", "arenas", "looks", "achievements", "themes")) {
            Draft.items(k).forEach { out.add(Row(k, it.optString("id"), it.optString("start"), it.optString("end"))) }
        }
        draft.optJSONObject("weekly")?.let { out.add(Row("weekly", it.optString("id"), it.optString("start"), it.optString("end"))) }
        draft.optJSONObject("maintenance")?.let { out.add(Row("maintenance", "", it.optString("start"), it.optString("end"))) }
        out.sortedBy { it.start.ifBlank { "0" } }
    }
    val zone = java.time.ZoneId.systemDefault()
    val now = Remote.clock()
    Section("🗓 " + Lx.t(Lx.F_TIMELINE)) {
        for (r in rows) {
            val s = RemoteConfig.time(r.start, zone, end = false) ?: Long.MIN_VALUE
            val e = RemoteConfig.time(r.end, zone, end = true) ?: Long.MAX_VALUE
            val live = now in s until e
            val past = now >= e
            Text(
                ltr((if (live) "● " else if (past) "○ " else "◌ ") + r.kind + " " + r.id + "  " + r.start.ifBlank { "…" } + " → " + r.end.ifBlank { "…" }),
                color = if (live) Palette.gold else if (past) Palette.dim.copy(alpha = 0.5f) else Palette.text, fontSize = 13.sp,
            )
        }
    }
    val day = java.time.LocalDate.now().plusDays(cfg.dayShift.toLong())
    Stepper("📅 " + Lx.t(Lx.F_DATE), null, cfg.dayShift, ltr("$day"), "schedDay", -400..400) { v -> Extras.update { it.copy(dayShift = v) } }
    Text(Lx.t(Lx.F_BANNERS), color = Palette.gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    val parsed = remember(draft) { Draft.parsed() }
    if (parsed != null) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF120A22)).padding(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RemoteBanners(profile, preview = parsed) {}
            EventContentCards(profile, preview = parsed) {}
        }
    }
}
