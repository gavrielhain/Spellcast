package com.spellcast.duel.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.BuildConfig
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.remote.MessageStyle
import org.json.JSONArray
import org.json.JSONObject

/** The "what's new" text: a version and one line per change, in Hebrew and English. */
object NewsText {
    enum class Kind(val emoji: String, val label: Int) { NEW("✨", Lx.N_NEW), BETTER("🔧", Lx.N_BETTER), FIX("🐞", Lx.N_FIX) }

    data class Line(val kind: Kind, val he: String, val en: String)

    /** A message for the shared settings editor, picked up when it opens next. */
    var handoff: MsgDraft? = null

    private fun part(version: String, lines: List<Line>, hebrew: Boolean): String {
        val rows = lines.mapNotNull { l ->
            val text = (if (hebrew) l.he else l.en).trim().ifEmpty { return@mapNotNull null }
            "${l.kind.emoji} ${Lx.inLang(l.kind.label, hebrew)}: $text"
        }
        if (rows.isEmpty()) return ""
        return Lx.inLang(Lx.N_HEADER, hebrew, version) + "\n\n" + rows.joinToString("\n")
    }

    /** Hebrew first, then English (a language with no lines is left out). */
    fun build(version: String, lines: List<Line>): String =
        listOf(part(version, lines, true), part(version, lines, false)).filter { it.isNotEmpty() }.joinToString("\n\n")

    /** Only the change lines of one language (for a message's text). */
    fun body(lines: List<Line>, hebrew: Boolean): String =
        lines.mapNotNull { l -> (if (hebrew) l.he else l.en).trim().ifEmpty { null }?.let { "${l.kind.emoji} $it" } }.joinToString("\n")

    fun message(version: String, lines: List<Line>): MsgDraft {
        val id = "news-" + version.filter { it.isLetterOrDigit() }.ifEmpty { "x" }
        return MsgDraft(
            id, Lx.inLang(Lx.N_MSG_TITLE, true, version), Lx.inLang(Lx.N_MSG_TITLE, false, version),
            body(lines, true), body(lines, false), MessageStyle.INFO,
        )
    }

    // The draft is kept on this phone between visits.
    private const val PREFS = "ux_news"

    fun save(context: Context, version: String, lines: List<Line>) {
        val a = JSONArray(lines.map { JSONObject().put("k", it.kind.name).put("he", it.he).put("en", it.en) })
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("v", version).putString("lines", a.toString()).apply()
    }

    fun load(context: Context): Pair<String?, List<Line>> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lines = runCatching {
            val a = JSONArray(p.getString("lines", null) ?: "[]")
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                Line(Kind.entries.firstOrNull { it.name == o.optString("k") } ?: Kind.NEW, o.optString("he"), o.optString("en"))
            }
        }.getOrDefault(emptyList())
        return p.getString("v", null) to lines
    }
}

/** One line being edited. */
private class LineDraft(kind: NewsText.Kind, he: String, en: String) {
    var kind by mutableStateOf(kind); var he by mutableStateOf(he); var en by mutableStateOf(en)
    fun line() = NewsText.Line(kind, he, en)
}

@Composable
internal fun NewsPage() {
    val context = LocalContext.current
    val saved = remember { NewsText.load(context) }
    var version by remember { mutableStateOf(saved.first ?: "1.0.${BuildConfig.VERSION_CODE + 1}") }
    val lines = remember { mutableStateListOf<LineDraft>().apply { saved.second.forEach { add(LineDraft(it.kind, it.he, it.en)) } } }
    fun current() = lines.map { it.line() }
    fun keep() = NewsText.save(context, version, current())

    Text(Lx.t(Lx.N_HOWTO), color = Palette.text, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0x33FFD050)).padding(10.dp))
    Field(Lx.t(Lx.N_VERSION), version) { version = it.take(20); keep() }
    if (lines.isEmpty()) Text(Lx.t(Lx.N_EMPTY), color = Palette.dim, fontSize = 13.sp)
    for ((i, l) in lines.toList().withIndex()) {
        Item({ lines.remove(l); keep() }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (k in NewsText.Kind.entries) {
                    XChip(k.emoji + " " + Lx.t(k.label), if (l.kind == k) Palette.gold else Palette.violet, "nKind_${i}_${k.name}") { l.kind = k; keep() }
                }
            }
            Field(Lx.t(Lx.N_LINE_HE), l.he) { l.he = it; keep() }
            Field(Lx.t(Lx.N_LINE_EN), l.en) { l.en = it; keep() }
        }
    }
    MagicButton("➕ " + Lx.t(Lx.N_ADD), color = Palette.violet, height = 46.dp, modifier = Modifier.testTag("nAdd")) {
        lines.add(LineDraft(NewsText.Kind.NEW, "", "")); keep()
    }
    val text = NewsText.build(version, current())
    if (text.isNotEmpty()) {
        Text(
            text, color = Palette.text, fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0x55000000)).padding(10.dp).testTag("nText"),
        )
        MagicButton("📋 " + Lx.t(Lx.N_COPY), color = Palette.cyan, height = 48.dp, modifier = Modifier.testTag("nCopy")) {
            copy(context, text); toast(context, Lx.t(Lx.N_COPY) + " ✓")
        }
        MagicButton("📣 " + Lx.t(Lx.N_TO_CFG), color = Palette.gold, height = 48.dp, modifier = Modifier.testTag("nToCfg")) {
            NewsText.handoff = NewsText.message(version, current())
            toast(context, Lx.t(Lx.N_ADDED))
        }
    }
    MagicButton(Lx.t(Lx.N_CLEAR), color = Palette.red, height = 44.dp, modifier = Modifier.testTag("nClear")) {
        lines.clear(); keep()
    }
}
