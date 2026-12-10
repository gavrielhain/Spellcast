package com.spellcast.duel.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.BuildConfig
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.Progression
import com.spellcast.duel.data.WizardColors
import com.spellcast.duel.fx.WizardArt
import com.spellcast.duel.game.Combo
import com.spellcast.duel.game.Difficulty
import com.spellcast.duel.game.MenuScene
import com.spellcast.duel.game.Spell
import com.spellcast.duel.input.HandTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val scene = remember { MenuScene(context) }
    val rune = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }
    val finish = { if (!done) { done = true; onDone() } }
    LaunchedEffect(Unit) {
        SoundEngine.play(Sfx.WHOOSH, 0.7f, 0.7f)
        rune.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
        SoundEngine.play(Sfx.GONG, 0.8f)
        title.animateTo(1f, tween(700))
        delay(900)
        finish()
    }
    Box(
        Modifier.fillMaxSize().background(Palette.night)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
        contentAlignment = Alignment.Center,
    ) {
        GameSurface(scene, Modifier.fillMaxSize())
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.Canvas(Modifier.size(200.dp).scale(0.9f + 0.2f * title.value)) {
                drawIntoCanvas { c ->
                    val nc = c.nativeCanvas
                    WizardArt.glowSprite(nc, size.width / 2, size.height / 2, size.width * 0.6f * (0.3f + rune.value), 0xFF7FF3FF.toInt(), 0.35f * rune.value)
                    com.spellcast.duel.fx.RuneArt.draw(nc, Spell.METEOR, size.width / 2, size.height / 2, size.width * 0.7f, 0xFF7FF3FF.toInt(), size.width * 0.03f, rune.value)
                }
            }
            Text("Spellcast", style = glowStyle(Palette.cyan, 52), modifier = Modifier.alpha(title.value).scale(0.8f + 0.2f * title.value))
            Text("דו־קרב קוסמים", style = glowStyle(Palette.violet, 22, FontWeight.Bold), modifier = Modifier.alpha(title.value))
        }
    }
}

@Composable
fun MenuScreen(profile: Profile, nav: Navigator) {
    val context = LocalContext.current
    val scene = remember { MenuScene(context) }
    Box(Modifier.fillMaxSize().background(Palette.night)) {
        GameSurface(scene, Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            VerticalSpace(48.dp)
            Text("Spellcast", style = glowStyle(Palette.cyan, 50))
            Text("דו־קרב קוסמים", style = glowStyle(Palette.violet, 20, FontWeight.Bold))
            VerticalSpace(18.dp)
            ProfileChip(profile) { nav.push(Screen.ProfileEdit(firstTime = false)) }
            VerticalSpace(22.dp)
            DailyMenuButton(profile) { nav.push(Screen.Daily) }
            VerticalSpace(12.dp)
            MagicButton("אימון", sub = "תרגל כל לחש עם הדגמה ודיוק", color = Palette.green) { nav.push(Screen.Training()) }
            VerticalSpace(12.dp)
            MagicButton("מסע הקוסם", sub = "30 בוסים ב־5 פרקים – מהשוליה ועד אל הכאוס", color = Palette.gold) { nav.push(Screen.Campaign) }
            VerticalSpace(12.dp)
            MagicButton(
                "הישרדות",
                sub = profile.survivalBest?.let { "גלים אינסופיים · שיא: " + ltr("%,d".format(it.score)) + " (גל " + ltr("${it.wave}") + ")" }
                    ?: "גלים אינסופיים של אויבים",
                color = Palette.red,
            ) { nav.push(Screen.SurvivalLobby) }
            VerticalSpace(12.dp)
            MagicButton("קרב נגד מחשב", sub = "שלוש רמות קושי", color = Palette.ember) { nav.push(Screen.AiSelect) }
            VerticalSpace(12.dp)
            MagicButton("דו־קרב מקומי", sub = "שני טלפונים, בלי אינטרנט", color = Palette.cyan) { nav.push(Screen.Lobby) }
            VerticalSpace(12.dp)
            MagicButton("ספר הלחשים שלי", sub = "בחר 7 לחשים לקרב · ${profile.loadoutName(profile.activeLoadout)}", color = Palette.violet) { nav.push(Screen.Loadout) }
            VerticalSpace(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MagicButton("לחשים ושילובים", Modifier.weight(1f), color = Palette.violet, height = 54.dp) { nav.push(Screen.Spellbook) }
                MagicButton("הגדרות", Modifier.weight(1f), color = Palette.dim, height = 54.dp) { nav.push(Screen.Settings) }
            }
            VerticalSpace(20.dp)
            Text("גרסה ${BuildConfig.VERSION_NAME}", color = Palette.dim.copy(alpha = 0.6f), fontSize = 12.sp)
            VerticalSpace(24.dp)
        }
    }
}

@Composable
fun ProfileChip(profile: Profile, onClick: () -> Unit) {
    Panel(
        Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() },
        border = Color(profile.glowColor),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WizardPortrait(profile.robeColor, profile.glowColor, Modifier.size(64.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(profile.name, color = Palette.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                profile.title?.let { Text(profile.titleEmoji + " $it", style = glowStyle(Palette.ember, 14, FontWeight.Bold).copy(textAlign = TextAlign.Start)) }
                Text("רמה ${profile.level}  •  ${profile.wins} ניצחונות", color = Palette.dim, fontSize = 13.sp)
                VerticalSpace(6.dp)
                XpBar(Progression.levelProgress(profile.xp), Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun WizardPortrait(robe: Int, glow: Int, modifier: Modifier) {
    val t by androidx.compose.animation.core.rememberInfiniteTransition(label = "portrait").animateFloat(
        initialValue = 0f, targetValue = 600f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            tween(600_000, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "time",
    )
    androidx.compose.foundation.Canvas(modifier) {
        drawIntoCanvas { c ->
            val s = size.minDimension / 220f
            WizardArt.draw(c.nativeCanvas, size.width / 2f - 10f * s, size.height / 2f + 10f * s, s, robe, glow, t, 0f, 0f)
        }
    }
}

@Composable
fun AiSelectScreen(profile: Profile, onBack: () -> Unit, onArena: () -> Unit = {}, onLoadout: (() -> Unit)? = null, onPick: (Difficulty) -> Unit) {
    FullScreenBox {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader("בחר יריב", onBack)
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ArenaChip(profile, onClick = onArena)
                LoadoutQuickSwitch(profile, onLoadout)
                for (d in Difficulty.entries) {
                    Panel(
                        Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            SoundEngine.play(Sfx.CLICK, 0.6f); onPick(d)
                        },
                        border = Color(d.glow),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WizardPortrait(d.robe, d.glow, Modifier.size(90.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.wizardName, style = glowStyle(Color(d.glow), 22).copy(textAlign = TextAlign.Start))
                                Text(d.title, color = Palette.dim, fontSize = 14.sp)
                                Text("רמת קושי: ${d.hebrew}", color = Palette.text, fontSize = 14.sp)
                                Text("ניצחון: " + ltr("+${d.xpWin} XP"), color = Palette.gold, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Text("טיפ: כשהיריב מצייר רונה ליד הכובע שלו – תתכונן להגן!", color = Palette.dim, fontSize = 14.sp)
                VerticalSpace(20.dp)
            }
        }
    }
}

@Composable
fun SpellbookScreen(profile: Profile, onBack: () -> Unit) {
    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("ספר הלחשים", onBack)
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(Spell.entries) { s ->
                    val unlocked = profile.isUnlocked(s)
                    Panel(Modifier.fillMaxWidth(), border = if (unlocked) Color(s.color) else Palette.dim) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(84.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x66000000)),
                                contentAlignment = Alignment.Center,
                            ) {
                                RuneIcon(s, Modifier.size(72.dp), color = if (unlocked) s.color else 0xFF555060.toInt())
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.hebrewName, style = glowStyle(Color(s.color), 22).copy(textAlign = TextAlign.Start))
                                Text("צורה: ${s.shapeName}", color = Palette.text, fontSize = 14.sp)
                                Text("${s.role.hebrewName} · ${s.elements.joinToString("/") { it.hebrewName }}", color = Palette.dim, fontSize = 13.sp)
                                if (!unlocked) Text("🔒 " + unlockText(s), color = Palette.gold, fontSize = 14.sp)
                            }
                        }
                        VerticalSpace(8.dp)
                        Text(s.description, color = Palette.text, fontSize = 14.sp)
                        VerticalSpace(6.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Stat("מאנה", if (s == Spell.NOVA) ltr("100%") else s.manaCost.toInt().toString())
                            if (s.damage > 0f) Stat("נזק", s.damage.toInt().toString())
                            Stat("טעינה", "${s.cooldown} שנ׳")
                            if (s.isProjectile) Stat("מעוף", "${s.travelTime} שנ׳")
                        }
                        VerticalSpace(6.dp)
                        Text("⚔ ${s.counters}", color = Palette.dim, fontSize = 13.sp)
                    }
                }
                item {
                    VerticalSpace(8.dp)
                    Text("ספר השילובים", style = glowStyle(Palette.gold, 26), modifier = Modifier.fillMaxWidth())
                    Text(
                        "גילית ${profile.discoveredCombos.size} מתוך ${Combo.entries.size}",
                        style = glowStyle(Palette.cyan, 18), modifier = Modifier.fillMaxWidth().testTag("comboCount"),
                    )
                    VerticalSpace(4.dp)
                    Text(
                        "כל שני לחשים שונים תוך 1.5 שניות יוצרים שילוב בעל שם. השילוב עולה מאנה נוספת " +
                            "(רגיל +10%, חזק +20%), ואותו שילוב נטען 8 שניות. אם אין מספיק מאנה – הלחש יוצא רגיל. " +
                            "בכישוף כפול (שתי ידיים) השילוב חזק ב־30% ועולה עוד 5%.",
                        color = Palette.text, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    )
                }
                items(Combo.pairs) { c -> ComboCard(c, c in profile.discoveredCombos, profile.comboCounts[c] ?: 0) }
                item {
                    VerticalSpace(8.dp)
                    Text("שילובים אגדיים", style = glowStyle(Color(0xFFFF6AD5), 24), modifier = Modifier.fillMaxWidth())
                    Text(
                        "שלושה לחשים שונים תוך 2.5 שניות. כל אחד עובד פעם אחת בכל דו־קרב, ועולה עוד 35% מאנה. אילו שלושה? תגלה לבד...",
                        color = Palette.dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    )
                }
                items(Combo.triples) { c -> ComboCard(c, c in profile.discoveredCombos, profile.comboCounts[c] ?: 0) }
                item { VerticalSpace(24.dp) }
            }
        }
    }
}

@Composable
private fun ComboCard(c: Combo, discovered: Boolean, count: Int) {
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
            Stat("סוג", c.tier.hebrew)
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

@Composable
fun ProfileScreen(profile: Profile, firstTime: Boolean, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(if (profile.created) profile.name else "") }
    var robe by remember { mutableIntStateOf(profile.robe.takeIf { it in WizardColors.allRobes.indices && profile.robeUnlocked(it) } ?: 0) }
    var glow by remember { mutableIntStateOf(profile.glow.takeIf { it in WizardColors.allGlows.indices && profile.glowUnlocked(it) } ?: 0) }
    val save = {
        scope.launch {
            AppGraph.repo.saveIdentity(name, robe, glow)
            onDone()
        }
        Unit
    }
    FullScreenBox {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader(if (firstTime) "ברוך הבא, קוסם!" else "פרופיל קוסם", onBack = save)
            Column(Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                WizardPortrait(WizardColors.allRobes[robe], WizardColors.allGlows[glow], Modifier.size(170.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(16) },
                    label = { Text("שם הקוסם") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Palette.cyan, unfocusedBorderColor = Palette.panelBorder,
                        focusedTextColor = Palette.text, unfocusedTextColor = Palette.text,
                    ),
                )
                VerticalSpace(16.dp)
                Text("צבע גלימה: ${WizardColors.allRobeNames[robe]}", color = Palette.text, fontSize = 16.sp, modifier = Modifier.fillMaxWidth())
                ColorRow(WizardColors.allRobes, robe, profile::robeUnlocked) { robe = it }
                VerticalSpace(12.dp)
                Text("זוהר המטה: ${WizardColors.allGlowNames[glow]}", color = Palette.text, fontSize = 16.sp, modifier = Modifier.fillMaxWidth())
                ColorRow(WizardColors.allGlows, glow, profile::glowUnlocked) { glow = it }
                Text("🔒 צבעים מיוחדים נפתחים באתגר היומי ובימי רצף", color = Palette.dim, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
                VerticalSpace(20.dp)
                MagicButton(if (firstTime) "צא להרפתקה!" else "שמור", color = Palette.cyan, onClick = save)
                if (!firstTime) {
                    VerticalSpace(20.dp)
                    Panel(Modifier.fillMaxWidth()) {
                        Text("סטטיסטיקות", style = glowStyle(Palette.violet, 20))
                        VerticalSpace(8.dp)
                        StatLine("רמה", ltr("${profile.level} / ${Progression.MAX_LEVEL}"))
                        StatLine("XP", "${profile.xp}")
                        StatLine("ניצחונות", "${profile.wins}")
                        StatLine("הפסדים", "${profile.losses}")
                        StatLine("דיוק הטלה", "${profile.accuracy}%  " + ltr("(${profile.castsRecognized}/${profile.castsAttempted})"))
                        StatLine("לחש אהוב", profile.favoriteSpell?.hebrewName ?: "—")
                        StatLine("מסע הקוסם", ltr("${profile.campaignProgress} / ${com.spellcast.duel.game.Boss.entries.size}"))
                        StatLine("כוכבי בוסים", ltr("${profile.totalStars} / ${com.spellcast.duel.game.Boss.entries.size * 3}"))
                        if (profile.campaignComplete) {
                            StatLine("מצב קשה", ltr("${profile.hardProgress} / ${com.spellcast.duel.game.Boss.entries.size}"))
                            StatLine("שיא קרב בוסים", ltr("${profile.rushBest} / ${com.spellcast.duel.game.Boss.entries.size}") +
                                (if (profile.rushBestSeconds > 0) "  · " + rushTime(profile.rushBestSeconds) else ""))
                        }
                        StatLine("תארים", profile.allTitles.joinToString(" · ").ifEmpty { "—" })
                        StatLine("שילובים", "גילית ${profile.discoveredCombos.size} מתוך ${Combo.entries.size}")
                    }
                }
                VerticalSpace(28.dp)
            }
        }
    }
}

/** "12:34" for a Boss Rush time, as an LTR fragment. */
fun rushTime(seconds: Int) = ltr("%d:%02d".format(seconds / 60, seconds % 60))

/** Wraps text in a left-to-right isolate so "1 / 30" is not reordered inside Hebrew. */
fun ltr(text: String) = "\u2066$text\u2069"

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = Palette.dim, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = Palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ColorRow(colors: List<Int>, selected: Int, unlocked: (Int) -> Boolean, onPick: (Int) -> Unit) {
    // Two rows of six: the free colors, then the special ones.
    for (row in colors.indices.chunked(6)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in row) {
                val open = unlocked(i)
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Color(colors[i]).copy(alpha = if (open) 1f else 0.35f))
                        .border(if (i == selected) 3.dp else 1.dp, if (i == selected) Color.White else Color(0x55FFFFFF), CircleShape)
                        .clickable { if (open) { SoundEngine.play(Sfx.CLICK, 0.5f); onPick(i) } else SoundEngine.play(Sfx.FIZZLE, 0.4f) },
                    contentAlignment = Alignment.Center,
                ) { if (!open) Text("🔒", fontSize = 14.sp) }
            }
        }
    }
}

@Composable
fun SettingsScreen(profile: Profile, onLoadout: () -> Unit = {}, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val modelOk = remember { HandTracker.modelAvailable(context) }
    FullScreenBox {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader("הגדרות", onBack)
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Panel(Modifier.fillMaxWidth()) {
                    Text("שיטת הטלה", color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    VerticalSpace(8.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (m in listOf(InputMode.AIR, InputMode.TOUCH, InputMode.AUTO)) {
                            val sel = profile.inputMode == m
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) Palette.violet.copy(alpha = 0.5f) else Color(0x33000000))
                                    .border(1.dp, if (sel) Palette.cyan else Palette.panelBorder, RoundedCornerShape(12.dp))
                                    .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); scope.launch { AppGraph.repo.setInputMode(m) } }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(m.hebrew, color = Palette.text, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                        }
                    }
                    VerticalSpace(8.dp)
                    Text(
                        when (profile.inputMode) {
                            InputMode.AIR -> "מציירים באוויר מול המצלמה הקדמית: צביטה = התחלת ציור, שחרור = הטלה."
                            InputMode.TOUCH -> "מציירים על המסך באצבע, הרמת האצבע = הטלה."
                            InputMode.AUTO -> "אוויר כשיש יד במצלמה, ובכל רגע אפשר גם לצייר על המסך."
                        },
                        color = Palette.dim, fontSize = 13.sp,
                    )
                    if (!modelOk) Text("מודל זיהוי היד חסר בגרסה הזו – ההטלה תהיה במגע בלבד.", color = Palette.red, fontSize = 13.sp)
                }
                MagicButton("ספר הלחשים שלי", sub = "בחר את 7 הלחשים לקרב (עד 3 ערכות)", color = Palette.violet, height = 60.dp, onClick = onLoadout)
                GraphicsQualityPanel(profile)
                Panel(Modifier.fillMaxWidth()) {
                    ToggleRow("אפקטים קוליים", profile.sound) { v -> scope.launch { AppGraph.repo.setSound(v) } }
                    ToggleRow("מוזיקת רקע", profile.music) { v -> scope.launch { AppGraph.repo.setMusic(v) } }
                    ToggleRow("רטט", profile.haptics) { v -> scope.launch { AppGraph.repo.setHaptics(v) } }
                    ToggleRow("מצב דיבאג (FPS, השהיה)", profile.debug) { v -> scope.launch { AppGraph.repo.setDebug(v) } }
                }
                Text("Spellcast גרסה ${BuildConfig.VERSION_NAME}", color = Palette.dim, fontSize = 13.sp)
                VerticalSpace(20.dp)
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Palette.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = value, onCheckedChange = { SoundEngine.play(Sfx.CLICK, 0.5f); onChange(it) },
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.violet, checkedThumbColor = Color.White),
        )
    }
}
