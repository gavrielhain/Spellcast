package com.spellcast.duel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.data.Profile
import com.spellcast.duel.diag.Bench
import com.spellcast.duel.diag.Draft
import com.spellcast.duel.diag.Extras
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.diag.ToolCfg
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.Spell
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** One bar of a chart. */
internal data class Bar(val label: String, val value: Int, val color: Color)

/** A horizontal bar chart: a label, the bar scaled to the largest value, the number. */
@Composable
internal fun BarChart(bars: List<Bar>, tag: String) {
    val max = (bars.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (b in bars) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(b.label, color = Palette.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(0.38f))
            Canvas(Modifier.weight(0.47f).height(14.dp)) {
                drawRoundRect(Color(0x22FFFFFF), cornerRadius = CornerRadius(7f, 7f))
                drawRoundRect(b.color, size = Size(size.width * b.value / max, size.height), cornerRadius = CornerRadius(7f, 7f))
            }
            Text(Num.full(b.value), color = Palette.gold, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(0.15f))
        }
    }
}

/** A ring split in two (wins and losses). */
@Composable
private fun Ring(a: Int, b: Int, ca: Color, cb: Color) {
    Canvas(Modifier.fillMaxWidth().height(110.dp).testTag("dashRing")) {
        val r = size.height * 0.42f
        val c = Offset(size.width / 2f, size.height / 2f)
        val total = (a + b).coerceAtLeast(1)
        val sweep = 360f * a / total
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.32f)
        drawArc(cb, -90f + sweep, 360f - sweep, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = stroke)
        drawArc(ca, -90f, sweep, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = stroke)
    }
}

/** The stats dashboard: results, accuracy, most cast spells and combos, and boss stars per chapter. */
@Composable
internal fun DashboardPage(profile: Profile) {
    Section("🏆 " + Lx.t(Lx.D_RESULTS)) {
        Ring(profile.wins, profile.losses, Palette.gold, Palette.red)
        BarChart(listOf(Bar("✔", profile.wins, Palette.gold), Bar("✕", profile.losses, Palette.red), Bar("🐉", profile.bossWins, Palette.violet)), "dashResults")
        val acc = if (profile.castsAttempted == 0) 0 else profile.castsRecognized * 100 / profile.castsAttempted
        Text(Lx.t(Lx.D_ACCURACY, ltr("$acc")), color = Palette.text, fontSize = 13.sp)
    }
    Section("✨ " + Lx.t(Lx.D_SPELLS)) {
        val spells = profile.spellCounts.entries.sortedByDescending { it.value }.take(10)
            .mapNotNull { (id, n) -> Spell.entries.getOrNull(id)?.let { Bar(it.hebrewName, n, Color(it.color)) } }
        BarChart(spells, "dashSpells")
    }
    Section("🔗 " + Lx.t(Lx.D_COMBOS)) {
        BarChart(profile.comboCounts.entries.sortedByDescending { it.value }.take(8).map { Bar(it.key.hebrewName, it.value, Color(it.key.color)) }, "dashCombos")
    }
    Section("⭐ " + Lx.t(Lx.D_STARS)) {
        BarChart(Chapter.entries.map { ch -> Bar(ch.hebrewName, ch.bosses.sumOf { profile.bossStars[it] ?: 0 }, Palette.gold) }, "dashStars")
    }
}

/**
 * Many gift codes at once: random codes with the same reward, hashed on this phone and added to
 * the draft; the plain codes are copied (they are never kept in the file).
 */
@Composable
internal fun BatchCodesPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var count by remember { mutableStateOf(10) }
    var prefix by remember { mutableStateOf("MAGIC") }
    var coins by remember { mutableStateOf(100) }
    var points by remember { mutableStateOf(0) }
    var expires by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Stepper(Lx.t(Lx.D_HOW_MANY), null, count, "$count", "bcCount", 1..100, big = 10) { count = it }
    Field(Lx.t(Lx.D_PREFIX), prefix) { prefix = Remote.normalize(it).take(8) }
    NumberField(Lx.t(Lx.S_COINS), "$coins", "bcCoins") { coins = (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD) }
    NumberField(Lx.t(Lx.S_POINTS), "$points", "bcPoints") { points = (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD) }
    Field(Lx.t(Lx.E_EXPIRES), expires) { expires = it.trim() }
    MagicButton(if (busy) Lx.t(Lx.P_RUNNING) else "🎟 " + Lx.t(Lx.D_MAKE), color = Palette.gold, height = 50.dp, modifier = Modifier.testTag("bcMake")) {
        // The shared file keeps at most MAX_GIFTS codes: never make more than there is room for.
        val room = RemoteConfig.MAX_GIFTS - Draft.array("gifts").length()
        if (busy || (coins == 0 && points == 0)) return@MagicButton
        if (room <= 0) { note = Lx.t(Lx.D_BAD); return@MagicButton }
        busy = true
        scope.launch {
            val codes = BatchCodes.make(minOf(count, room), prefix)
            val items = withContext(Dispatchers.Default) { codes.map { BatchCodes.item(it, coins, points, expires) } }
            val gifts = Draft.array("gifts")
            for (o in items) gifts.put(o)
            Draft.put("gifts", gifts)
            copy(context, codes.joinToString("\n"))
            note = Lx.t(Lx.D_MADE, ltr("${codes.size}"))
            busy = false
        }
    }
    note?.let { Text(it, color = Palette.gold, fontSize = 13.sp, modifier = Modifier.testTag("bcNote")) }
}

/** Making batch codes (no look-alike letters; each hashed with its own salt). */
internal object BatchCodes {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun make(count: Int, prefix: String): List<String> {
        val r = java.security.SecureRandom()
        val p = Remote.normalize(prefix).take(8)
        val out = LinkedHashSet<String>()
        while (out.size < count.coerceIn(1, 100)) out.add(p + (1..6).map { ALPHABET[r.nextInt(ALPHABET.length)] }.joinToString(""))
        return out.toList()
    }

    fun item(code: String, coins: Int, points: Int, expires: String): JSONObject {
        val salt = ConfigDraft.newSalt()
        return JSONObject().put("salt", salt).put("hash", Remote.giftHash(salt, code)).apply {
            if (coins > 0) put("coins", coins.coerceAtMost(RemoteConfig.MAX_REWARD))
            if (points > 0) put("points", points.coerceAtMost(RemoteConfig.MAX_REWARD))
            if (expires.isNotBlank()) put("expires", expires)
        }
    }
}

/** Every setting of these tools in one text: tool settings, the draft and the bench (never the save). */
internal object ToolsExport {
    fun export(tools: Boolean, draft: Boolean, bench: Boolean): String = JSONObject().put("spellcastTools", 1).apply {
        if (tools) put("tools", JSONObject(Extras.cfg.value.toJson()))
        if (draft) put("draft", Draft.json())
        if (bench) put("bench", JSONObject(Bench.toJson()))
    }.toString(2)

    /** Reads [export]'s text; false (and nothing changed) when it is not one. */
    fun import(text: String): Boolean {
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return false
        if (o.optInt("spellcastTools") != 1) return false
        val tools = o.optJSONObject("tools")?.let { ToolCfg.fromJson(it.toString()) }
        val draft = o.optJSONObject("draft")
        if (draft != null && RemoteConfig.parse(draft.toString()) == null) return false
        tools?.let { t -> Extras.update { t } }
        draft?.let { Extras.setDraft(it.toString(2)) }
        o.optJSONObject("bench")?.let { Bench.load(it.toString()) }
        return true
    }
}

@Composable
internal fun ExportPage() {
    val context = LocalContext.current
    var tools by remember { mutableStateOf(true) }
    var draft by remember { mutableStateOf(true) }
    var bench by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf<String?>(null) }
    Text(Lx.t(Lx.D_WHAT), color = Palette.dim, fontSize = 12.sp)
    Toggle(Lx.t(Lx.D_TOOLS), null, tools, "exTools") { tools = it }
    Toggle(Lx.t(Lx.D_DRAFT), null, draft, "exDraft") { draft = it }
    Toggle(Lx.t(Lx.D_BENCH), null, bench, "exBench") { bench = it }
    MagicButton("📋 " + Lx.t(Lx.D_EXPORT_BTN), color = Palette.gold, height = 50.dp, modifier = Modifier.testTag("exCopy")) {
        copy(context, ToolsExport.export(tools, draft, bench))
    }
    MagicButton("📥 " + Lx.t(Lx.D_IMPORT_BTN), color = Palette.violet, height = 50.dp, modifier = Modifier.testTag("exPaste")) {
        note = if (ToolsExport.import(paste(context) ?: "")) Lx.t(Lx.D_IMPORTED) else Lx.t(Lx.D_BAD)
    }
    note?.let { Text(it, color = Palette.gold, fontSize = 13.sp, modifier = Modifier.testTag("exNote")) }
}
