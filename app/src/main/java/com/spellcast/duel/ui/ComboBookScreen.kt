package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Combo
import com.spellcast.duel.game.Element
import com.spellcast.duel.game.Spell

/** Which combos the book lists. */
private enum class BookFilter(val label: String) {
    ALL("הכל"), FOUND("גיליתי"), HIDDEN("עוד לא"), SIGNATURE("חתימה"), LEGENDARY("אגדיים"),
}

/**
 * The Combo Book: all 325 pairs and 16 triples, with a search box and filters by spell,
 * element, discovered / not yet and signature combos. Undiscovered combos show "???".
 */
@Composable
fun ComboBook(profile: Profile) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(BookFilter.ALL) }
    var spell by remember { mutableStateOf<Spell?>(null) }
    var element by remember { mutableStateOf<Element?>(null) }
    val found = profile.discoveredCombos
    val list = remember(query, filter, spell, element, found) {
        val q = query.trim()
        Combo.entries.filter { c ->
            val known = c in found
            val visibleSpells = known || !c.isTriple
            when (filter) {
                BookFilter.ALL -> true
                BookFilter.FOUND -> known
                BookFilter.HIDDEN -> !known
                BookFilter.SIGNATURE -> c.isSignature
                BookFilter.LEGENDARY -> c.isTriple
            } &&
                (spell == null || (visibleSpells && c.has(spell!!))) &&
                (element == null || (visibleSpells && c.spells.any { element in it.elements })) &&
                (q.isEmpty() || (known && c.hebrewName.contains(q)) || (visibleSpells && c.spells.any { it.hebrewName.contains(q) }))
        }.sortedWith(compareByDescending<Combo> { it in found }.thenBy { it.isTriple }.thenByDescending { it.isSignature }.thenBy { it.ordinal })
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "גילית ${found.size} מתוך ${Combo.entries.size}",
                style = glowStyle(Palette.cyan, 20), modifier = Modifier.fillMaxWidth().testTag("comboCount"),
            )
            VerticalSpace(4.dp)
            Text(
                "כל שני לחשים שונים תוך 1.5 שניות יוצרים שילוב. השילוב עולה מאנה נוספת " +
                    "(רגיל +10%, חזק +20%), ואותו שילוב נטען 8 שניות. אם אין מספיק מאנה – הלחש יוצא רגיל. " +
                    "בכישוף כפול (שתי ידיים) השילוב חזק ב־30% ועולה עוד 5%. שלושה לחשים שונים תוך 2.5 שניות יכולים ליצור שילוב אגדי סודי.",
                color = Palette.text, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            )
            VerticalSpace(8.dp)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(20) },
                label = { Text("חיפוש לפי שם שילוב או לחש") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().testTag("comboSearch"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.cyan, unfocusedBorderColor = Palette.panelBorder,
                    focusedTextColor = Palette.text, unfocusedTextColor = Palette.text,
                ),
            )
            VerticalSpace(8.dp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (f in BookFilter.entries) Chip(f.label, filter == f) { filter = f }
            }
            VerticalSpace(6.dp)
            // By spell: tap a rune (tap again to clear).
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (s in Spell.entries) {
                    val sel = spell == s
                    Box(
                        Modifier.size(46.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(s.color).copy(alpha = 0.35f) else Color(0x33000000))
                            .border(1.dp, if (sel) Color(s.color) else Palette.panelBorder, RoundedCornerShape(10.dp))
                            .clickable { SoundEngine.play(Sfx.CLICK, 0.4f); spell = if (sel) null else s }
                            .testTag("bookSpell${s.id}"),
                        contentAlignment = Alignment.Center,
                    ) { RuneIcon(s, Modifier.size(38.dp)) }
                }
            }
            VerticalSpace(6.dp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (e in Element.entries) Chip(e.hebrewName, element == e, Color(e.color)) { element = if (element == e) null else e }
            }
            VerticalSpace(6.dp)
            val what = listOfNotNull(spell?.hebrewName, element?.hebrewName).joinToString(" · ")
            Text(
                "${list.size} שילובים" + (if (what.isNotEmpty()) " · $what" else ""),
                color = Palette.dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(),
            )
        }
        items(list, key = { it.key }) { c -> ComboCard(c, c in found, profile.comboCounts[c] ?: 0) }
        item { VerticalSpace(24.dp) }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, color: Color = Palette.cyan, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(16.dp))
            .background(if (selected) color.copy(alpha = 0.35f) else Color(0x33000000))
            .border(1.dp, if (selected) color else Palette.panelBorder, RoundedCornerShape(16.dp))
            .clickable { SoundEngine.play(Sfx.CLICK, 0.4f); onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(label, color = Palette.text, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
internal fun ComboCard(c: Combo, discovered: Boolean, count: Int) {
    // Pairs always show their spells (every pair is a combo); legendary triples stay secret.
    val showSpells = discovered || !c.isTriple
    Panel(Modifier.fillMaxWidth(), border = if (discovered) Color(c.color) else Palette.panelBorder) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showSpells) {
                for ((i, s) in c.spells.withIndex()) {
                    if (i > 0) Text("+", style = glowStyle(if (discovered) Color(c.color) else Palette.dim, 22))
                    RuneIcon(s, Modifier.size(if (c.isTriple) 40.dp else 48.dp), color = if (discovered) s.color else 0xFF8A8098.toInt())
                }
            } else {
                Text("?  +  ?  +  ?", style = glowStyle(Palette.dim, 24))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (discovered) c.hebrewName else "???", style = glowStyle(if (discovered) Color(c.color) else Palette.dim, 21).copy(textAlign = TextAlign.Start))
                Text(
                    if (showSpells) c.spells.joinToString(" + ") { it.hebrewName } else "שילוב סודי",
                    color = Palette.text, fontSize = 13.sp,
                )
                if (showSpells) Text("צורות: " + c.spells.joinToString(" + ") { it.shapeName }, color = Palette.dim, fontSize = 12.sp)
            }
        }
        VerticalSpace(6.dp)
        Text(
            if (discovered) c.description else if (c.isTriple) "הטל שלושה לחשים שונים ברצף מהיר כדי לגלות אותו." else "הטל את שני הלחשים האלה ברצף מהיר כדי לגלות מה הם עושים ביחד.",
            color = if (discovered) Palette.text else Palette.dim, fontSize = 14.sp,
        )
        VerticalSpace(6.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("סוג", if (c.isSignature && !c.isTriple) "חתימה · ${c.tier.hebrew}" else c.tier.hebrew)
            Stat("מאנה נוספת", ltr("+${c.extraMana().toInt()}%"))
            if (discovered) Stat("בוצע", if (count == 1) "פעם אחת" else "$count פעמים")
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x55000000)).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Palette.cyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(label, color = Palette.dim, fontSize = 11.sp)
    }
}
