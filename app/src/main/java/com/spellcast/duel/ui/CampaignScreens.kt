package com.spellcast.duel.ui

import com.spellcast.duel.game.MatchMode
import com.spellcast.duel.game.MatchReport
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.HARD_FULL_TITLE
import com.spellcast.duel.data.HARD_TITLE
import com.spellcast.duel.data.Profile
import com.spellcast.duel.fx.BossArt
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.CastingSetup
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.input.HandTracker
import kotlin.math.max

// ----------------------------------------------------------------------
// Campaign map
// ----------------------------------------------------------------------

/** Horizontal position (0..1, absolute left to right) of each boss on a chapter's winding path. */
private val NODE_X = floatArrayOf(0.5f, 0.74f, 0.27f, 0.73f, 0.28f, 0.5f)

/** "★★☆" for [n] of 3 stars. */
fun starText(n: Int): String = "★".repeat(n.coerceIn(0, 3)) + "☆".repeat(3 - n.coerceIn(0, 3))

/** The chapter the player is up to. */
private fun currentChapter(profile: Profile): Chapter {
    val next = Boss.campaign.getOrNull(profile.campaignProgress) ?: Boss.campaign.last()
    return next.chapter
}

/** The map remembers the Hard Mode switch while the app runs. */
private var hardMapMode by mutableStateOf(false)

@Composable
fun CampaignMapScreen(
    profile: Profile, onBack: () -> Unit, onRush: (short: Boolean) -> Unit = {}, onMegaRush: () -> Unit = {},
    onBestiary: () -> Unit = {}, onPick: (Boss, Boolean) -> Unit,
) {
    var hint by remember { mutableStateOf<String?>(null) }
    val hard = hardMapMode && profile.campaignComplete
    var chapter by remember { mutableStateOf(currentChapter(profile)) }
    // Switching between the normal and Hard Mode maps jumps to where that journey stands.
    LaunchedEffect(hard) {
        chapter = if (hard) (Boss.campaign.getOrNull(profile.hardProgress) ?: Boss.campaign.last()).chapter else currentChapter(profile)
    }
    val pulse by rememberInfiniteTransition(label = "map").animateFloat(
        0.4f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse",
    )
    val flow by rememberInfiniteTransition(label = "flow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "flow",
    )
    val chTheme = Color(chapter.theme)
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(chapter.skyTop), Color(chapter.skyBottom), Color(chapter.skyTop)))
        )
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader("מסע הקוסם", onBack)
            Text(
                "הבסת " + ltr("${profile.campaignProgress} / ${Boss.campaign.size}") + " בוסים   ·   ⭐ " +
                    ltr("${profile.totalStars} / ${Boss.campaign.size * 3}"),
                color = Palette.dim, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            profile.title?.let { t ->
                val e = profile.titleEmoji
                Text("$e $t $e", style = glowStyle(Palette.ember, 20), modifier = Modifier.fillMaxWidth())
            }
            Text(
                "📖 ספר המפלצות",
                color = Palette.cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("openBestiary").clickable { SoundEngine.play(Sfx.CLICK, 0.6f); onBestiary() }.padding(6.dp),
            )
            VerticalSpace(4.dp)
            if (profile.megaRushOpen && !hard) {
                MagicButton(
                    "💀 קרב ענקים", color = Palette.red, height = 60.dp,
                    sub = "הענקים שהבסת ברצף · שיא " + ltr("${profile.rushMegaBest}/${profile.rushMegaBosses.size}") +
                        (if (profile.rushMegaSeconds > 0) " · " + rushTime(profile.rushMegaSeconds) else ""),
                    modifier = Modifier.padding(horizontal = 16.dp).testTag("megaRush"),
                    onClick = onMegaRush,
                )
                VerticalSpace(8.dp)
            }
            if (profile.campaignComplete) {
                // After the first 30: Hard Mode and the Boss Rush.
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (h in listOf(false, true)) {
                        val sel = h == hard
                        val col = if (h) Palette.red else Palette.cyan
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(if (sel) col.copy(alpha = 0.3f) else Color(0x55000000))
                                .border(if (sel) 2.dp else 1.dp, col, RoundedCornerShape(14.dp))
                                .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); hardMapMode = h }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (h) "💀 מצב קשה " + ltr("${profile.hardProgress}/${Boss.campaign.size}") else "מסע רגיל",
                                color = if (sel) Palette.text else Palette.dim, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                VerticalSpace(8.dp)
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MagicButton(
                        "⚔ קרב בוסים מלא", color = Palette.gold, height = 64.dp,
                        sub = "בוסים: " + ltr("${profile.rushBosses.size}") + " · שיא " + ltr("${profile.rushBest}") +
                            (if (profile.rushBestSeconds > 0) " · " + rushTime(profile.rushBestSeconds) else ""),
                        modifier = Modifier.weight(1f),
                        onClick = { onRush(false) },
                    )
                    MagicButton(
                        "⚡ קרב בוסים קצר", color = Palette.ember, height = 64.dp,
                        sub = "בוסי סוף בלבד · שיא " + ltr("${profile.rushShortBest}/${profile.rushShortBosses.size}") +
                            (if (profile.rushShortSeconds > 0) " · " + rushTime(profile.rushShortSeconds) else ""),
                        modifier = Modifier.weight(1f),
                        onClick = { onRush(true) },
                    )
                }
                if (hard) {
                    Text(
                        "במצב קשה לבוסים " + ltr("+30%") + " חיים, " + ltr("+25%") + " נזק, והם מהירים יותר. פרס: פי 3 XP, אחרי " +
                            ltr("${Boss.CLASSIC_COUNT}") + " בוסים התואר „$HARD_TITLE“, ובסוף כולם – „$HARD_FULL_TITLE“. בפרקים החדשים צריך קודם לנצח את הבוס במסע הרגיל.",
                        color = Palette.dim, fontSize = 13.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            } else if (profile.campaignProgress >= Boss.BOSSES_PER_CHAPTER * 4) {
                Text(
                    "🔒 נצח את " + ltr("${Boss.CLASSIC_COUNT}") + " הבוסים הראשונים כדי לפתוח את מצב קשה ואת קרב הבוסים",
                    color = Palette.dim, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                )
            }
            VerticalSpace(8.dp)
            // Chapter tabs.
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (c in Chapter.entries) {
                    val open = profile.chapterUnlocked(c)
                    val sel = c == chapter
                    val col = Color(c.theme)
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) col.copy(alpha = 0.35f) else Color(0x55000000))
                            .border(if (sel) 2.dp else 1.dp, if (open) col else Color(0x55A99BC4), RoundedCornerShape(14.dp))
                            .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); chapter = c }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("פרק ${c.number}", color = if (open) col else Palette.dim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            (if (!open) "🔒 " else if (profile.chapterDone(c)) "✓ " else "") + c.hebrewName,
                            color = if (open) Palette.text else Palette.dim, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            VerticalSpace(10.dp)
            // Chapter banner.
            val bosses = chapter.bosses
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${chapter.emoji} ${chapter.hebrewName} ${chapter.emoji}", style = glowStyle(chTheme, 26))
                Text(chapter.subtitle, color = Palette.dim, fontSize = 13.sp, textAlign = TextAlign.Center)
                if (bosses.isNotEmpty()) {
                    val st = bosses.sumOf { profile.stars(it) }
                    Text("⭐ " + ltr("$st / ${bosses.size * 3}") + "   ·   תואר: " + chapter.title + (if (profile.chapterDone(chapter)) " ✓" else ""),
                        color = if (profile.chapterDone(chapter)) Palette.gold else Palette.dim, fontSize = 13.sp)
                }
            }
            VerticalSpace(8.dp)
            if (bosses.isEmpty()) {
                Panel(Modifier.padding(20.dp).fillMaxWidth(), border = chTheme) {
                    Text("🛠 הפרק הזה עוד נבנה... בקרוב!", style = glowStyle(chTheme, 20), modifier = Modifier.fillMaxWidth())
                }
            } else if (!profile.chapterUnlocked(chapter)) {
                val prev = Chapter.entries.getOrNull(chapter.ordinal - 1)?.finalBoss
                Panel(Modifier.padding(20.dp).fillMaxWidth(), border = chTheme) {
                    Text("🔒", fontSize = 44.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(
                        if (prev != null) "נצח את ${prev.hebrewName} כדי לפתוח את ${chapter.hebrewName}" else "הפרק נעול",
                        color = Palette.text, fontSize = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                ChapterPath(profile, bosses, pulse, flow, hard) { b, unlocked ->
                    if (unlocked) {
                        SoundEngine.play(Sfx.CLICK, 0.6f)
                        onPick(b, hard)
                    } else {
                        SoundEngine.play(Sfx.FIZZLE, 0.6f)
                        hint = if (hard && b.ordinal >= Boss.CLASSIC_COUNT && !profile.bossDefeated(b)) "נצח קודם את ${b.hebrewName} במסע הרגיל"
                        else "נצח את ${Boss.campaign[b.ordinal - 1].hebrewName} כדי לפתוח את הבוס הזה"
                    }
                }
                if (!hard && bosses.size == Boss.BOSSES_PER_CHAPTER) {
                    VerticalSpace(8.dp)
                    MegaGate(profile, chapter.mega) { open ->
                        if (open) { SoundEngine.play(Sfx.GONG, 0.7f); onPick(chapter.mega, false) }
                        else {
                            SoundEngine.play(Sfx.FIZZLE, 0.6f)
                            hint = "נצח את ${chapter.finalBoss?.hebrewName ?: ""} כדי לפתוח את שער הענק"
                        }
                    }
                }
            }
            VerticalSpace(24.dp)
        }
        hint?.let { msg ->
            LaunchedEffect(msg) { kotlinx.coroutines.delay(2200); hint = null }
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.BottomCenter) {
                Panel(Modifier.fillMaxWidth(), border = Palette.ember) {
                    Text(msg, color = Palette.text, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** The winding path through one chapter's bosses. */
@Composable
private fun ChapterPath(profile: Profile, bosses: List<Boss>, pulse: Float, flow: Float, hard: Boolean, onTap: (Boss, Boolean) -> Unit) {
    fun defeated(b: Boss) = if (hard) profile.hardDefeated(b) else profile.bossDefeated(b)
    fun unlockedB(b: Boss) = if (hard) profile.hardUnlocked(b) else profile.bossUnlocked(b)
    val nodeGap = 196.dp
    val nodeSize = 112.dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(nodeGap * bosses.size), contentAlignment = AbsoluteAlignment.TopLeft) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val gapPx = with(density) { nodeGap.toPx() }
        fun center(i: Int) = Offset(widthPx * NODE_X[i % NODE_X.size], gapPx * (i + 0.42f))
        // The glowing path between the bosses.
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until bosses.size - 1) {
                val a = center(i)
                val b = center(i + 1)
                val path = Path().apply {
                    moveTo(a.x, a.y)
                    cubicTo(a.x, a.y + gapPx * 0.55f, b.x, b.y - gapPx * 0.55f, b.x, b.y)
                }
                val done = defeated(bosses[i])
                val open = unlockedB(bosses[i + 1])
                val c = if (done) (if (hard) Palette.red else Palette.gold) else Color(bosses[i + 1].theme)
                if (done || open) {
                    drawPath(path, c.copy(alpha = 0.18f), style = Stroke(26.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path, c.copy(alpha = 0.35f), style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                }
                drawPath(
                    path, if (done || open) c else Color(0x66A99BC4),
                    style = Stroke(
                        3.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 12.dp.toPx()), -flow * 26.dp.toPx()),
                    ),
                )
            }
        }
        for ((i, b) in bosses.withIndex()) {
            val c = center(i)
            val defeated = defeated(b)
            val unlocked = unlockedB(b)
            val nodeW = 160.dp
            Column(
                Modifier
                    .absoluteOffset(
                        x = with(density) { c.x.toDp() } - nodeW / 2,
                        y = with(density) { c.y.toDp() } - nodeSize / 2,
                    )
                    .width(nodeW)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onTap(b, unlocked) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val theme = Color(b.theme)
                val ring = when {
                    defeated -> if (hard) Palette.red else Palette.gold
                    unlocked -> theme.copy(alpha = 0.5f + 0.5f * pulse)
                    else -> Color(0x55A99BC4)
                }
                Box(
                    Modifier.size(if (b.isFinal) nodeSize + 10.dp else nodeSize).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(theme.copy(alpha = if (unlocked) 0.45f else 0.1f), Color(0xF00A0614))))
                        .border(if (unlocked && !defeated) 3.dp else 2.dp, ring, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BossPortrait(b, Modifier.fillMaxSize().alpha(if (unlocked) 1f else 0.12f), zoom = 0.9f)
                    if (!unlocked) Text("🔒", fontSize = 30.sp)
                }
                Text(
                    if (unlocked) b.hebrewName else "???",
                    style = glowStyle(if (unlocked) theme else Palette.dim, 17, FontWeight.Bold),
                )
                if (defeated && hard) {
                    Text("💀 הובס במצב קשה", color = Palette.red, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                } else if (defeated) {
                    Text(starText(profile.stars(b)), color = Palette.gold, fontSize = 18.sp, letterSpacing = 2.sp)
                } else {
                    Text(
                        when {
                            unlocked -> if (b.isFinal) "הקרב האחרון בפרק!" else "הבוס הבא – לחץ להילחם"
                            else -> "נעול"
                        },
                        color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** An animated procedural portrait of [boss] filling [modifier]. */
@Composable
fun BossPortrait(boss: Boss, modifier: Modifier, zoom: Float = 1f) {
    val t by rememberInfiniteTransition(label = "boss").animateFloat(
        0f, 600f, infiniteRepeatable(tween(600_000, easing = LinearEasing)), label = "t",
    )
    Canvas(modifier) {
        drawIntoCanvas { c ->
            val m = size.minDimension
            // The figures are about 200 * s tall; the dragon is about 340 * s wide.
            val s = m / (210f * BossArt.widthFactor(boss)) * zoom
            val cy = size.height / 2f + (if (boss == Boss.DRAGON) 18f else 8f) * s
            BossArt.portrait(c.nativeCanvas, boss, size.width / 2f, cy, s, t)
        }
    }
}

// ----------------------------------------------------------------------
// Boss intro
// ----------------------------------------------------------------------

@Composable
fun BossIntroScreen(profile: Profile, boss: Boss, hard: Boolean = false, onBack: () -> Unit, onLoadout: (() -> Unit)? = null, onFight: (BossDifficulty) -> Unit) {
    val theme = Color(boss.theme)
    val first = if (hard) !profile.hardDefeated(boss) else !profile.bossDefeated(boss)
    var cinematic by remember(boss) { mutableStateOf(boss.isMega) }
    LaunchedEffect(boss) { if (!boss.isMega) SoundEngine.play(if (boss.isFinal) Sfx.BIG_BOOM else Sfx.GONG, 0.7f) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(boss.robe).copy(alpha = 0.55f), Color(boss.chapter.skyTop), Palette.night)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader(
                if (boss.isMega) "פרק ${boss.chapter.number} · 💀 בוס ענק"
                else "פרק ${boss.chapter.number} · בוס ${boss.numberInChapter} מתוך ${Boss.BOSSES_PER_CHAPTER}", onBack,
            )
            Column(Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BossPortrait(boss, Modifier.fillMaxWidth().height(if (boss.isFinal) 250.dp else 230.dp))
                Text(boss.hebrewName, style = glowStyle(theme, 40))
                Text(boss.title, color = Palette.dim, fontSize = 15.sp)
                if (hard) Text("💀 מצב קשה", style = glowStyle(Palette.red, 22))
                if (!first && !hard) Text(starText(profile.stars(boss)), color = Palette.gold, fontSize = 22.sp, letterSpacing = 3.sp)
                VerticalSpace(14.dp)
                Panel(Modifier.fillMaxWidth(), border = theme) {
                    Text(
                        "„${boss.introLine}“",
                        color = Palette.text, fontSize = 18.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                }
                VerticalSpace(12.dp)
                Panel(Modifier.fillMaxWidth()) {
                    Text("איך מנצחים", style = glowStyle(Palette.gold, 18).copy(textAlign = TextAlign.Start))
                    VerticalSpace(6.dp)
                    Text(boss.howTo, color = Palette.text, fontSize = 15.sp, lineHeight = 22.sp)
                    val temp = profile.equipped.filter { it.isClassic && it.unlockLevel in (profile.level + 1)..boss.spellLevel }
                    if (temp.isNotEmpty()) {
                        VerticalSpace(8.dp)
                        Text(
                            "✨ בקרב הזה פתוחים לך גם: " + temp.joinToString(", ") { it.hebrewName },
                            color = Palette.cyan, fontSize = 14.sp,
                        )
                    }
                    VerticalSpace(8.dp)
                    Text(
                        "⭐⭐⭐ ניצחון עם 60% חיים לפחות, תוך " + ltr("${boss.parSeconds.toInt()}") + " שניות",
                        color = Palette.dim, fontSize = 13.sp,
                    )
                }
                VerticalSpace(12.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    val d = if (hard) BossDifficulty.HARD else BossDifficulty.NORMAL
                    IntroStat("חיים", "❤ ${(boss.maxHp * d.hpK).toInt()}")
                    IntroStat(if (first) "פרס" else "פרס חוזר", ltr("+${boss.xpFor(first, d)} XP"))
                    if (boss.isFinal) IntroStat("תואר", boss.chapter.title)
                    boss.megaTitle?.let { IntroStat("תואר", it) }
                    if (boss.phases > 1) IntroStat("שלבים", "${boss.phases}")
                }
                if (hard && profile.upgrades.isEmpty) {
                    VerticalSpace(8.dp)
                    Text("💡 מצב קשה בנוי לקוסמים עם שדרוגים – בקר בחנות הקסם",
                        color = Palette.cyan, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                val reward = Spell.unlockedBy(boss).filter { !profile.isUnlocked(it) }
                if (reward.isNotEmpty()) {
                    VerticalSpace(8.dp)
                    Text("🎁 ניצחון פותח את הלחש: " + reward.joinToString(", ") { it.hebrewName },
                        color = Palette.gold, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                val gearReward = if (profile.bossDefeated(boss)) emptyList() else com.spellcast.duel.game.Gear.rewardsOf(boss)
                if (gearReward.isNotEmpty()) {
                    VerticalSpace(4.dp)
                    Text("🎩 ניצחון מוסיף לארון הבגדים: " + gearReward.joinToString(", ") { it.second },
                        color = Palette.gold, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                VerticalSpace(12.dp)
                LoadoutQuickSwitch(profile, onLoadout)
                val missing = boss.keySpells.filter { it !in profile.equipped }
                if (missing.isNotEmpty()) {
                    Text(
                        "⚠ נגד הבוס הזה עוזר מאוד: " + missing.joinToString(", ") { "${it.hebrewName} (${it.shapeName})" } +
                            (if (missing.size == 1) " – הוא לא בערכה שלך." else " – הם לא בערכה שלך."),
                        color = Palette.ember, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("bossMissingSpells"),
                    )
                }
                Text("בקרב משתמשים רק ב־7 הלחשים שבערכה.", color = Palette.dim, fontSize = 12.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                VerticalSpace(18.dp)
                if (hard) {
                    Text(
                        "לבוס " + ltr("+30%") + " חיים, " + ltr("+25%") + " נזק, והוא תוקף מהר יותר.",
                        color = Palette.dim, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    VerticalSpace(8.dp)
                }
                MagicButton(if (hard) "💀 הילחם במצב קשה" else "הילחם!", color = if (hard) Palette.red else theme) {
                    onFight(if (hard) BossDifficulty.HARD else BossDifficulty.NORMAL)
                }
                if (boss.isMega && !profile.bossDefeated(boss)) {
                    VerticalSpace(4.dp)
                    val gi = com.spellcast.duel.data.WizardColors.megaGlowIndex(boss)
                    Text("🎨 ניצחון פותח זוהר מיוחד: " + com.spellcast.duel.data.WizardColors.allGlowNames[gi],
                        color = Color(com.spellcast.duel.data.WizardColors.allGlows[gi]), fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                if (boss.isMega) {
                    VerticalSpace(10.dp)
                    Text("💀 בוס ענק: " + ltr("${boss.phases}") + " שלבים, יכולות חדשות בכל שלב. רק קוסמים מעטים מנצחים!",
                        color = Palette.red, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                if (!hard && !boss.isMega && profile.easyOffered(boss)) {
                    VerticalSpace(12.dp)
                    Text(
                        "הפסדת ${profile.lossStreak(boss)} פעמים ברצף – אפשר לנסות במצב קל:",
                        color = Palette.dim, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    VerticalSpace(6.dp)
                    MagicButton(
                        "מצב קל", color = Palette.green, height = 56.dp,
                        sub = "לבוס פחות חיים ונזק · עד 2 כוכבים",
                    ) { onFight(BossDifficulty.EASY) }
                }
                VerticalSpace(28.dp)
            }
        }
        if (cinematic) MegaIntroCinematic(boss) { cinematic = false }
    }
}

@Composable
private fun IntroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Palette.cyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, color = Palette.dim, fontSize = 12.sp)
    }
}

// ----------------------------------------------------------------------
// Boss fight
// ----------------------------------------------------------------------

@Composable
fun BossFightScreen(
    profile: Profile, boss: Boss, difficulty: BossDifficulty,
    onExit: () -> Unit, onRetryEasy: () -> Unit,
) {
    val context = LocalContext.current
    val casting = remember { CastingSetup(HandTracker(context), profile.inputMode) }
    casting.mode = profile.inputMode
    val engine = remember {
        DuelEngine(
            Wizard(profile.name, profile.robeColor, profile.glowColor, profile.level, profile.gear, profile.spellPalette),
            Wizard(boss.hebrewName, boss.robe, boss.glow, 10),
        ).also { it.me.upgrades = profile.upgrades }
    }
    val brain = remember { BossBrain(engine, boss, difficulty) }
    val scene = remember { duelScene(context, engine, brain, casting, profile, null, spellLevel = max(profile.level, boss.spellLevel), arena = com.spellcast.duel.game.Arena.forBoss(boss)) }
    scene.debug = profile.debug
    var paused by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (engine.phase.value != Phase.OVER) { paused = true; engine.paused = true }
    }
    if (boss.isMega) MegaMusic(engine, brain)
    DuelFrame(engine, scene, casting) {
        ReportMatch(engine) { won, sec -> MatchReport.of(MatchMode.BOSS, won, engine.me.hp / engine.me.maxHp, sec, scene.stats) }
        BossResults(engine, brain, profile, onRetry = { brain.reset(); engine.restart() }, onRetryEasy = onRetryEasy, onExit = onExit)
        val phase by engine.phase.collectAsState()
        if (!paused && phase != Phase.OVER) PauseButton { paused = true; engine.paused = true }
        if (paused) PauseOverlay(onResume = { paused = false; engine.paused = false }, onExit = onExit, exitLabel = "חזרה למפה")
    }
}

/** Victory / defeat after a boss: stars, XP, campaign progress and chapter titles. */
@Composable
private fun BossResults(
    engine: DuelEngine, brain: BossBrain, profile: Profile,
    onRetry: () -> Unit, onRetryEasy: () -> Unit, onExit: () -> Unit,
) {
    val boss = brain.boss
    val phase by engine.phase.collectAsState()
    val winner by engine.winner.collectAsState()
    var recorded by remember { mutableStateOf(false) }
    var record by remember { mutableStateOf<com.spellcast.duel.data.ProfileRepository.BossRecord?>(null) }
    var xp by remember { mutableStateOf(0) }
    var levelUp by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(phase) {
        if (phase == Phase.COUNTDOWN) { recorded = false; record = null; levelUp = null }
        if (phase == Phase.OVER && !recorded) {
            recorded = true
            val won = winner == Side.ME
            AppGraph.repo.recordResult(won)
            val stars = if (won) boss.stars(engine.me.hp / engine.me.maxHp, brain.fightTime, brain.difficulty) else 0
            val hard = brain.difficulty == BossDifficulty.HARD
            val r = AppGraph.repo.recordBossFight(boss, won, stars, hard)
            record = r
            xp = if (!won) Boss.XP_LOSS else boss.xpFor(if (hard) r.hardFirst else r.firstClear, brain.difficulty) +
                (if (r.newThreeStars) Boss.XP_THREE_STARS else 0)
            val (before, after) = AppGraph.repo.addXp(xp)
            if (after > before) { levelUp = after; SoundEngine.play(Sfx.LEVEL_UP) }
        }
    }
    if (phase != Phase.OVER) return
    val won = winner == Side.ME
    val r = record
    val hard = brain.difficulty == BossDifficulty.HARD
    val chapterDone = if (hard) null else r?.chapterDone
    val theme = Color(boss.theme)
    Box(Modifier.fillMaxSize().background(Color(if (chapterDone != null) 0x5005020C else 0xB005020C)), contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth().verticalScroll(rememberScrollState()), border = if (won) Palette.gold else Palette.red) {
            if (won && hard && r?.hardDone == true) {
                Text("ניצחון אגדי!", style = glowStyle(Palette.gold, 42), modifier = Modifier.fillMaxWidth())
                val all = boss.ordinal == Boss.campaign.lastIndex
                Text(
                    if (all) "סיימת את כל " + ltr("${Boss.campaign.size}") + " הבוסים במצב קשה!" else "סיימת את המסע הקלאסי במצב קשה!",
                    color = Palette.text, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                VerticalSpace(10.dp)
                Text("קיבלת את התואר", color = Palette.dim, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (all) Text("👑 $HARD_FULL_TITLE 👑", style = glowStyle(Palette.gold, 32), modifier = Modifier.fillMaxWidth())
                else Text("💀 $HARD_TITLE 💀", style = glowStyle(Palette.red, 32), modifier = Modifier.fillMaxWidth())
            } else if (won && chapterDone != null) {
                Text("ניצחון אגדי!", style = glowStyle(Palette.gold, 42), modifier = Modifier.fillMaxWidth())
                Text("${boss.hebrewName} הובס!", color = Palette.text, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("סיימת את ${chapterDone.hebrewName}!", color = Color(chapterDone.theme), fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                VerticalSpace(10.dp)
                Text("קיבלת את התואר", color = Palette.dim, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("${chapterDone.emoji} ${chapterDone.title} ${chapterDone.emoji}", style = glowStyle(Palette.ember, 32), modifier = Modifier.fillMaxWidth())
            } else {
                Text(if (won) "ניצחון!" else "הפסד...", style = glowStyle(if (won) Palette.gold else Palette.red, 44), modifier = Modifier.fillMaxWidth())
                Text(
                    if (won) "${boss.hebrewName} הובס!" else "${boss.hebrewName} ניצח הפעם.",
                    color = Palette.text, fontSize = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
            if (won && r != null) {
                VerticalSpace(8.dp)
                if (hard) {
                    Text("💀 הובס במצב קשה", style = glowStyle(Palette.red, 20), modifier = Modifier.fillMaxWidth())
                } else StarRow(r.stars)
                if (brain.difficulty == BossDifficulty.EASY) {
                    Text("במצב קל אפשר לקבל עד 2 כוכבים", color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                if (r.newThreeStars) {
                    Text("שלושה כוכבים! " + ltr("+${Boss.XP_THREE_STARS} XP") + " בונוס", style = glowStyle(Palette.gold, 16, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                }
            }
            VerticalSpace(10.dp)
            if (recorded) Text(ltr("+$xp XP"), style = glowStyle(Palette.cyan, 26), modifier = Modifier.fillMaxWidth())
            levelUp?.let { lvl ->
                Text("עלית לרמה $lvl!", style = glowStyle(Palette.gold, 22), modifier = Modifier.fillMaxWidth())
            }
            if (won && !hard && r?.firstClear == true && boss.ordinal == Boss.CLASSIC_COUNT - 1) {
                VerticalSpace(6.dp)
                Text("השלמת את מסע הקוסם הקלאסי!", style = glowStyle(Palette.gold, 20, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                Text("נפתחו: 💀 מצב קשה ו־⚔ קרב בוסים", style = glowStyle(Palette.ember, 17, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
            }
            if (won && !hard && r?.firstClear == true && boss.ordinal == Boss.campaign.lastIndex) {
                VerticalSpace(6.dp)
                Text("השלמת את כל מסע הקוסם – " + ltr("${Boss.campaign.size}") + " בוסים!", style = glowStyle(Palette.gold, 20, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
            }
            if (won && !hard && r?.firstClear == true) {
                val gearReward = com.spellcast.duel.game.Gear.rewardsOf(boss)
                if (gearReward.isNotEmpty()) {
                    VerticalSpace(6.dp)
                    Text("🎩 חדש בארון הבגדים: " + gearReward.joinToString(", ") { it.second },
                        style = glowStyle(Palette.gold, 17, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                }
            }
            if (won && boss.isMega && r?.firstClear == true) {
                VerticalSpace(6.dp)
                Text("💀 הבסת בוס ענק! 💀", style = glowStyle(Palette.red, 22, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                boss.megaTitle?.let {
                    Text("🏅 תואר חדש: $it", style = glowStyle(Palette.gold, 18, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                }
                val gi = com.spellcast.duel.data.WizardColors.megaGlowIndex(boss)
                Text("🎨 זוהר חדש למטה: " + com.spellcast.duel.data.WizardColors.allGlowNames[gi],
                    style = glowStyle(Color(com.spellcast.duel.data.WizardColors.allGlows[gi]), 17, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                if (Boss.megas.all { it == boss || profile.bossDefeated(it) }) {
                    VerticalSpace(6.dp)
                    Text("🏆 הישג: " + Boss.MEGA_SLAYER_TITLE + "!", style = glowStyle(Palette.gold, 24, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                    Text("הבסת את כל " + ltr("${Boss.megas.size}") + " הבוסים הענקיים", color = Palette.text, fontSize = 15.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
            if (won && !boss.isMega && (if (hard) r?.hardFirst == true else r?.firstClear == true)) {
                val next = Boss.campaign.getOrNull(boss.ordinal + 1)
                if (next != null) {
                    VerticalSpace(6.dp)
                    val msg = if (next.chapter != boss.chapter) "נפתח פרק חדש: ${next.chapter.hebrewName}!" else "נפתח בוס חדש: ${next.hebrewName}"
                    Text(msg, style = glowStyle(Color(next.theme), 18, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                }
            }
            if (!won) {
                VerticalSpace(8.dp)
                Text("טיפ: " + boss.howTo, color = Palette.dim, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            VerticalSpace(18.dp)
            if (won) {
                MagicButton("המשך במסע", color = theme, onClick = onExit)
                VerticalSpace(10.dp)
                MagicButton("קרב חוזר", color = Palette.violet, height = 52.dp, onClick = onRetry)
            } else {
                MagicButton("נסה שוב", color = Palette.ember, onClick = onRetry)
                if (brain.difficulty == BossDifficulty.NORMAL && !boss.isMega && (r?.lossStreak ?: 0) >= Boss.EASY_AFTER_LOSSES) {
                    VerticalSpace(10.dp)
                    MagicButton("נסה במצב קל", color = Palette.green, height = 52.dp, sub = "פחות חיים לבוס · עד 2 כוכבים", onClick = onRetryEasy)
                }
                VerticalSpace(10.dp)
                MagicButton("חזרה למפה", color = Palette.violet, height = 52.dp, onClick = onExit)
            }
        }
    }
}

/** Three stars that pop in one after the other. */
@Composable
private fun StarRow(n: Int) {
    var shown by remember { mutableStateOf(0) }
    LaunchedEffect(n) {
        shown = 0
        for (i in 1..3) {
            kotlinx.coroutines.delay(350)
            shown = i
            if (i <= n) SoundEngine.play(Sfx.TICK, 0.8f, 1f + i * 0.2f)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        for (i in 1..3) {
            val on = i <= n && i <= shown
            Text(
                if (i <= n) "★" else "☆",
                style = glowStyle(if (on) Palette.gold else Palette.dim.copy(alpha = 0.5f), if (on) 44 else 36),
                modifier = Modifier.padding(horizontal = 4.dp).alpha(if (i <= shown) 1f else 0.25f),
            )
        }
    }
}

/** The war drums of a mega boss fight: they build with every phase and stop when the fight ends. */
@Composable
fun MegaMusic(engine: DuelEngine, brain: BossBrain) {
    androidx.compose.runtime.DisposableEffect(brain) { onDispose { SoundEngine.setIntensity(0f) } }
    LaunchedEffect(brain) {
        while (true) {
            val phases = brain.boss.phases.coerceAtLeast(2)
            val level = if (engine.phase.value == Phase.OVER || engine.paused) 0f
            else 0.25f + 0.75f * (brain.phase - 1) / (phases - 1f)
            SoundEngine.setIntensity(level)
            kotlinx.coroutines.delay(300)
        }
    }
}
