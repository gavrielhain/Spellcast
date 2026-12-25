package com.spellcast.duel.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.data.Profile
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Skin
import com.spellcast.duel.remote.EventKind
import com.spellcast.duel.remote.MessageStyle
import com.spellcast.duel.remote.Remote
import com.spellcast.duel.remote.RemoteConfig
import com.spellcast.duel.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** One message being edited. */
class MsgDraft(id: String = "", tHe: String = "", tEn: String = "", xHe: String = "", xEn: String = "", style: MessageStyle = MessageStyle.INFO, start: String = "", end: String = "") {
    var id by mutableStateOf(id); var titleHe by mutableStateOf(tHe); var titleEn by mutableStateOf(tEn)
    var textHe by mutableStateOf(xHe); var textEn by mutableStateOf(xEn); var style by mutableStateOf(style)
    var start by mutableStateOf(start); var end by mutableStateOf(end)
}

/** One event being edited. */
class EventDraft(id: String = "", kind: EventKind = EventKind.DOUBLE_XP, tHe: String = "", tEn: String = "", sale: Int = 25, boss: Boss? = null, start: String = "", end: String = "") {
    var id by mutableStateOf(id); var kind by mutableStateOf(kind); var titleHe by mutableStateOf(tHe); var titleEn by mutableStateOf(tEn)
    var sale by mutableStateOf(sale); var boss by mutableStateOf(boss); var start by mutableStateOf(start); var end by mutableStateOf(end)
}

/** A gift code: either a new one (its plain code stays on this phone) or one already published (hash only). */
class GiftDraft(salt: String = "", hash: String = "", coins: Int = 0, points: Int = 0, skin: String = "", expires: String = "", code: String = "", /** A whole gift made elsewhere: kept as it is. */ val pack: String = "") {
    var salt by mutableStateOf(salt); var hash by mutableStateOf(hash); var coins by mutableStateOf(coins); var points by mutableStateOf(points)
    var skin by mutableStateOf(skin); var expires by mutableStateOf(expires); var code by mutableStateOf(code)
}

class WeeklyDraft(id: String = "", tHe: String = "", tEn: String = "", xHe: String = "", xEn: String = "", boss: Boss = Boss.DRAGON, diff: BossDifficulty = BossDifficulty.NORMAL, coins: Int = 200, points: Int = 0, start: String = "", end: String = "") {
    var id by mutableStateOf(id); var titleHe by mutableStateOf(tHe); var titleEn by mutableStateOf(tEn); var textHe by mutableStateOf(xHe); var textEn by mutableStateOf(xEn)
    var boss by mutableStateOf(boss); var diff by mutableStateOf(diff); var coins by mutableStateOf(coins); var points by mutableStateOf(points)
    var start by mutableStateOf(start); var end by mutableStateOf(end)
}

/** The whole file being edited; [toJson] writes it in the format [RemoteConfig.parse] reads. */
class ConfigDraft {
    val messages: SnapshotStateList<MsgDraft> = mutableStateListOf()
    val events: SnapshotStateList<EventDraft> = mutableStateListOf()
    val gifts: SnapshotStateList<GiftDraft> = mutableStateListOf()
    var balance by mutableStateOf("{}")
    var weekly by mutableStateOf<WeeklyDraft?>(null)
    var minVersion by mutableStateOf(0)
    var featuredSkin by mutableStateOf("")
    /** Parts this form does not edit (bosses, arenas, themes…): written back unchanged. */
    var rest: JSONObject = JSONObject()

    fun toJson(): String {
        fun two(he: String, en: String) = JSONObject().put("he", he).put("en", en)
        fun JSONObject.dates(start: String, end: String, endKey: String = "end") = apply {
            if (start.isNotBlank()) put("start", start.trim())
            if (end.isNotBlank()) put(endKey, end.trim())
        }
        val o = JSONObject(rest.toString())
        o.put("messages", JSONArray(messages.map { m ->
            JSONObject().put("id", m.id.trim()).put("title", two(m.titleHe, m.titleEn)).put("text", two(m.textHe, m.textEn))
                .put("style", m.style.name.lowercase()).dates(m.start, m.end)
        }))
        o.put("events", JSONArray(events.map { e ->
            JSONObject().put("id", e.id.trim()).put("type", e.kind.name.lowercase()).apply {
                if (e.titleHe.isNotBlank() || e.titleEn.isNotBlank()) put("title", two(e.titleHe, e.titleEn))
                if (e.kind == EventKind.SHOP_SALE) put("sale", e.sale)
                if (e.kind == EventKind.FEATURED_BOSS) e.boss?.let { put("boss", it.name) }
            }.dates(e.start, e.end)
        }))
        o.put("gifts", JSONArray(gifts.filter { it.hash.isNotBlank() }.map { g ->
            JSONObject().put("salt", g.salt).put("hash", g.hash).apply {
                if (g.coins > 0) put("coins", g.coins)
                if (g.points > 0) put("points", g.points)
                if (g.skin.isNotBlank()) put("skin", g.skin)
                if (g.expires.isNotBlank()) put("expires", g.expires.trim())
                if (g.pack.isNotBlank()) put("pack", g.pack)
            }
        }))
        o.put("balance", runCatching { JSONObject(balance) }.getOrDefault(JSONObject()))
        weekly?.let { w ->
            o.put("weekly", JSONObject().put("id", w.id.trim()).put("title", two(w.titleHe, w.titleEn)).put("text", two(w.textHe, w.textEn))
                .put("boss", w.boss.name).put("difficulty", w.diff.name.lowercase()).put("coins", w.coins).put("points", w.points).dates(w.start, w.end))
        }
        o.put("minVersion", minVersion)
        if (featuredSkin.isNotBlank()) o.put("featuredSkin", featuredSkin)
        return o.toString(2)
    }

    companion object {
        /** Reads a file (the current one) into a draft; unknown or broken parts are left out. */
        fun from(json: String): ConfigDraft {
            val d = ConfigDraft()
            val o = runCatching { JSONObject(json) }.getOrNull() ?: return d
            d.rest = JSONObject(o.toString()).apply { for (k in KNOWN) remove(k) }
            fun two(x: JSONObject, k: String): Pair<String, String> = when (val v = x.opt(k)) {
                is JSONObject -> v.optString("he", "") to v.optString("en", "")
                is String -> v to v
                else -> "" to ""
            }
            o.optJSONArray("messages")?.let { a ->
                for (i in 0 until a.length()) a.optJSONObject(i)?.let { m ->
                    val (th, te) = two(m, "title"); val (xh, xe) = two(m, "text")
                    d.messages.add(MsgDraft(m.optString("id"), th, te, xh, xe,
                        MessageStyle.entries.firstOrNull { it.name.equals(m.optString("style"), true) } ?: MessageStyle.INFO,
                        m.optString("start"), m.optString("end")))
                }
            }
            o.optJSONArray("events")?.let { a ->
                for (i in 0 until a.length()) a.optJSONObject(i)?.let { e ->
                    val kind = EventKind.entries.firstOrNull { it.name.equals(e.optString("type"), true) } ?: return@let
                    val (th, te) = two(e, "title")
                    d.events.add(EventDraft(e.optString("id"), kind, th, te, e.optInt("sale", 25),
                        Boss.entries.firstOrNull { it.name == e.optString("boss") }, e.optString("start"), e.optString("end")))
                }
            }
            o.optJSONArray("gifts")?.let { a ->
                for (i in 0 until a.length()) a.optJSONObject(i)?.let { g ->
                    d.gifts.add(GiftDraft(g.optString("salt"), g.optString("hash"), g.optInt("coins"), g.optInt("points"), g.optString("skin"), g.optString("expires"), pack = g.optString("pack")))
                }
            }
            o.optJSONObject("balance")?.let { d.balance = it.toString(2) }
            o.optJSONObject("weekly")?.let { w ->
                val (th, te) = two(w, "title"); val (xh, xe) = two(w, "text")
                d.weekly = WeeklyDraft(w.optString("id"), th, te, xh, xe,
                    Boss.entries.firstOrNull { it.name == w.optString("boss") } ?: Boss.DRAGON,
                    BossDifficulty.entries.firstOrNull { it.name.equals(w.optString("difficulty"), true) } ?: BossDifficulty.NORMAL,
                    w.optInt("coins"), w.optInt("points"), w.optString("start"), w.optString("end"))
            }
            d.minVersion = o.optInt("minVersion", 0)
            d.featuredSkin = o.optString("featuredSkin", "")
            return d
        }

        private val KNOWN = listOf("messages", "events", "gifts", "balance", "weekly", "minVersion", "featuredSkin")

        /** A new random salt (hex). */
        fun newSalt(): String = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    }
}

/** The editor page of the panel: a form that writes `remote/config.json`, with the steps to publish it from the phone. */
@Composable
internal fun ConfigEditorPage(profile: Profile) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(ConfigDraft.from(com.spellcast.duel.diag.Draft.text()).also { d -> NewsText.handoff?.let { d.messages.add(it); NewsText.handoff = null } }) }
    var preview by remember { mutableStateOf<RemoteConfig?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    val d = draft

    Text(Lx.t(Lx.E_HOWTO), color = Palette.text, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0x33FFD050)).padding(10.dp))
    MagicButton(Lx.t(Lx.E_RELOAD), color = Palette.violet, height = 46.dp, modifier = Modifier.testTag("eReload")) {
        scope.launch {
            withContext(Dispatchers.IO) { Remote.fetch() }
            com.spellcast.duel.diag.Draft.reset()
            draft = ConfigDraft.from(Remote.rawText)
        }
    }

    Section("📜 " + Lx.t(Lx.E_MESSAGES)) {
        for (m in d.messages.toList()) Item({ d.messages.remove(m) }) {
            Field(Lx.t(Lx.E_ID), m.id) { m.id = it }
            Field(Lx.t(Lx.E_TITLE_HE), m.titleHe) { m.titleHe = it }
            Field(Lx.t(Lx.E_TITLE_EN), m.titleEn) { m.titleEn = it }
            Field(Lx.t(Lx.E_TEXT_HE), m.textHe, lines = 3) { m.textHe = it }
            Field(Lx.t(Lx.E_TEXT_EN), m.textEn, lines = 3) { m.textEn = it }
            Choice(Lx.t(Lx.E_STYLE), MessageStyle.entries, m.style, { it.name.lowercase() }) { m.style = it }
            Field(Lx.t(Lx.E_START), m.start) { m.start = it }
            Field(Lx.t(Lx.E_END), m.end) { m.end = it }
        }
        XChip("+ " + Lx.t(Lx.E_ADD), Palette.gold, "eAddMsg") { d.messages.add(MsgDraft(id = "m" + (System.currentTimeMillis() / 1000 % 100000))) }
    }

    Section("🎪 " + Lx.t(Lx.E_EVENTS)) {
        for (e in d.events.toList()) Item({ d.events.remove(e) }) {
            Field(Lx.t(Lx.E_ID), e.id) { e.id = it }
            Choice(Lx.t(Lx.E_TYPE), EventKind.entries, e.kind, { k ->
                when (k) {
                    EventKind.DOUBLE_XP -> tr(R.string.event_double_xp)
                    EventKind.DOUBLE_COINS -> tr(R.string.event_double_coins)
                    EventKind.SHOP_SALE -> "🛍 %"
                    EventKind.FEATURED_BOSS -> "🐉 " + Lx.t(Lx.E_BOSS)
                }
            }) { e.kind = it }
            if (e.kind == EventKind.SHOP_SALE) Stepper(Lx.t(Lx.E_SALE), null, e.sale, "${e.sale}%", "eSale", 5..75, big = 5) { e.sale = it }
            if (e.kind == EventKind.FEATURED_BOSS) Picker(Lx.t(Lx.E_BOSS), Boss.campaign + Boss.megas, e.boss, { it.hebrewName }) { e.boss = it }
            Field(Lx.t(Lx.E_TITLE_HE), e.titleHe) { e.titleHe = it }
            Field(Lx.t(Lx.E_TITLE_EN), e.titleEn) { e.titleEn = it }
            Field(Lx.t(Lx.E_START), e.start) { e.start = it }
            Field(Lx.t(Lx.E_END), e.end) { e.end = it }
        }
        XChip("+ " + Lx.t(Lx.E_ADD), Palette.gold, "eAddEvent") { d.events.add(EventDraft(id = "e" + (System.currentTimeMillis() / 1000 % 100000))) }
    }

    Section("🎁 " + Lx.t(Lx.E_GIFTS)) {
        for (g in d.gifts.toList()) Item({ d.gifts.remove(g) }) {
            if (g.hash.isNotBlank() && g.code.isBlank()) Text("🔒 " + Lx.t(Lx.E_HASHED) + "  " + ltr(g.hash.take(10) + "…"), color = Palette.dim, fontSize = 12.sp)
            else {
                Field(Lx.t(Lx.E_CODE), g.code) { g.code = it.uppercase().take(24); g.hash = "" }
                if (g.code.isNotBlank() && g.hash.isBlank()) XChip("🔐 #", Palette.cyan, "eHash") {
                    val code = Remote.normalize(g.code)
                    if (code.length < 4) { note = Lx.t(Lx.E_CODE_SHORT); return@XChip }
                    scope.launch {
                        val salt = ConfigDraft.newSalt()
                        val hash = withContext(Dispatchers.Default) { Remote.giftHash(salt, code) }
                        g.salt = salt; g.hash = hash
                        note = Lx.t(Lx.E_COPIED_CODE, ltr(code))
                    }
                }
            }
            NumberField(Lx.t(Lx.S_COINS), "${g.coins}", "eGiftCoins") { g.coins = (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD) }
            NumberField(Lx.t(Lx.S_POINTS), "${g.points}", "eGiftPoints") { g.points = (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD) }
            Picker(Lx.t(Lx.E_SKIN), listOf<Skin?>(null) + Skin.entries, Skin.entries.firstOrNull { it.name == g.skin || "${it.id}" == g.skin }, { it?.hebrewName ?: Lx.t(Lx.E_NONE) }) { g.skin = it?.name ?: "" }
            Field(Lx.t(Lx.E_EXPIRES), g.expires) { g.expires = it }
        }
        XChip("+ " + Lx.t(Lx.E_ADD), Palette.gold, "eAddGift") { d.gifts.add(GiftDraft(coins = 100)) }
    }

    Section("🗓 " + Lx.t(Lx.E_WEEKLY)) {
        val w = d.weekly
        if (w == null) XChip("+ " + Lx.t(Lx.E_ADD), Palette.gold, "eAddWeekly") { d.weekly = WeeklyDraft(id = "w" + (System.currentTimeMillis() / 1000 % 100000)) }
        else Item({ d.weekly = null }) {
            Field(Lx.t(Lx.E_ID), w.id) { w.id = it }
            Picker(Lx.t(Lx.E_BOSS), Boss.campaign + Boss.megas, w.boss, { it.hebrewName }) { b -> b?.let { w.boss = it } }
            Choice(Lx.t(Lx.E_DIFF), listOf(BossDifficulty.EASY, BossDifficulty.NORMAL, BossDifficulty.HARD), w.diff, { it.hebrew }) { w.diff = it }
            NumberField(Lx.t(Lx.S_COINS), "${w.coins}", "eWeeklyCoins") { w.coins = (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD) }
            NumberField(Lx.t(Lx.S_POINTS), "${w.points}", "eWeeklyPoints") { w.points = (it.toIntOrNull() ?: 0).coerceAtMost(RemoteConfig.MAX_REWARD) }
            Field(Lx.t(Lx.E_TITLE_HE), w.titleHe) { w.titleHe = it }
            Field(Lx.t(Lx.E_TITLE_EN), w.titleEn) { w.titleEn = it }
            Field(Lx.t(Lx.E_TEXT_HE), w.textHe, lines = 2) { w.textHe = it }
            Field(Lx.t(Lx.E_TEXT_EN), w.textEn, lines = 2) { w.textEn = it }
            Field(Lx.t(Lx.E_START), w.start) { w.start = it }
            Field(Lx.t(Lx.E_END), w.end) { w.end = it }
        }
    }

    Section("⚖ " + Lx.t(Lx.E_BALANCE)) {
        Field("JSON", d.balance, lines = 5, mono = true) { d.balance = it }
        Text(ltr("{\"spellDamage\": {\"FIREBALL\": 1.1}, \"manaCost\": {\"*\": 0.9}, \"bossHp\": {\"DRAGON\": 0.9}, \"bossDamage\": {}}"), color = Palette.dim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    Section("⬆ " + Lx.t(Lx.E_OTHER)) {
        NumberField(Lx.t(Lx.E_MINVER, ltr("${com.spellcast.duel.BuildConfig.VERSION_CODE}")), "${d.minVersion}", "eMinVer") { d.minVersion = it.toIntOrNull() ?: 0 }
        Picker(Lx.t(Lx.E_SKIN), listOf<Skin?>(null) + Skin.entries, Skin.entries.firstOrNull { it.name == d.featuredSkin || "${it.id}" == d.featuredSkin }, { it?.hebrewName ?: Lx.t(Lx.E_NONE) }) { d.featuredSkin = it?.name ?: "" }
    }

    fun check(): RemoteConfig? {
        val text = d.toJson()
        com.spellcast.duel.diag.Extras.setDraft(text)
        val c = RemoteConfig.parse(text)
        note = if (c == null) Lx.t(Lx.E_INVALID) else Lx.t(Lx.E_OK, ltr("${c.messages.size}"), ltr("${c.events.size}"), ltr("${c.gifts.size}"))
        return c
    }
    note?.let { Text(it, color = Palette.gold, fontSize = 13.sp, modifier = Modifier.testTag("eNote")) }
    MagicButton("👁 " + Lx.t(Lx.E_PREVIEW), color = Palette.cyan, height = 48.dp, modifier = Modifier.testTag("ePreview")) { preview = check() }
    preview?.let { RemoteBanners(profile, preview = it) {} }
    MagicButton("📋 " + Lx.t(Lx.E_COPY), color = Palette.gold, height = 52.dp, modifier = Modifier.testTag("eCopy")) {
        if (check() != null) copy(context, d.toJson())
    }
    MagicButton("🌐 " + Lx.t(Lx.E_OPEN), color = Palette.violet, height = 52.dp, modifier = Modifier.testTag("eOpen")) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Remote.EDIT_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

@Composable
internal fun Item(onRemove: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x22FFFFFF)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        content()
        XChip("✕ " + Lx.t(Lx.E_REMOVE), Palette.red, "eRemove", onRemove)
    }
}

@Composable
internal fun Field(label: String, value: String, lines: Int = 1, mono: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.take(if (lines > 1) 2000 else 200)) },
        label = { Text(label, fontSize = 12.sp) }, singleLine = lines == 1, minLines = lines,
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontFamily = if (mono) FontFamily.Monospace else null, color = Palette.text),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Palette.gold, unfocusedBorderColor = Palette.panelBorder,
            focusedTextColor = Palette.text, unfocusedTextColor = Palette.text,
        ),
    )
}

@Composable
internal fun <T> Choice(label: String, options: List<T>, selected: T, name: (T) -> String, onPick: (T) -> Unit) {
    Text(label, color = Palette.dim, fontSize = 12.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (o in options) XChip(name(o), if (o == selected) Palette.gold else Palette.violet, "eChoice") { onPick(o) }
    }
}

@Composable
internal fun <T> Picker(label: String, options: List<T>, selected: T?, name: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp)) {
        Text("$label: ", color = Palette.dim, fontSize = 13.sp)
        Text((selected?.let(name) ?: "—") + if (open) " ▴" else " ▾", color = Palette.gold, fontSize = 13.sp)
    }
    if (open) Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x55000000)).verticalScroll(rememberScrollState()).padding(6.dp)) {
        for (o in options) Text(
            name(o), color = if (o == selected) Palette.gold else Palette.text, fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth().clickable { onPick(o); open = false }.padding(vertical = 6.dp),
        )
    }
}
