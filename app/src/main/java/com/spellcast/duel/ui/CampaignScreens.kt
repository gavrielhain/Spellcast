package com.spellcast.duel.ui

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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Profile
import com.spellcast.duel.fx.BossArt
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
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

/** Horizontal position (0..1, absolute left to right) of each boss on the winding path. */
private val NODE_X = floatArrayOf(0.5f, 0.74f, 0.27f, 0.73f, 0.28f, 0.5f)

@Composable
fun CampaignMapScreen(profile: Profile, onBack: () -> Unit, onPick: (Boss) -> Unit) {
    var hint by remember { mutableStateOf<String?>(null) }
    val pulse by rememberInfiniteTransition(label = "map").animateFloat(
        0.4f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse",
    )
    val flow by rememberInfiniteTransition(label = "flow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "flow",
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0B0620), Color(0xFF1A0A1A), Color(0xFF2A0A08)))
        )
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader("מסע הקוסם", onBack)
            Text(
                "הבסת " + ltr("${profile.campaignProgress} / ${Boss.entries.size}") + " בוסים",
                color = Palette.dim, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            profile.title?.let {
                Text("🐉 $it 🐉", style = glowStyle(Palette.ember, 20), modifier = Modifier.fillMaxWidth())
            }
            VerticalSpace(8.dp)
            val nodeGap = 180.dp
            val nodeSize = 112.dp
            BoxWithConstraints(Modifier.fillMaxWidth().height(nodeGap * Boss.entries.size), contentAlignment = AbsoluteAlignment.TopLeft) {
                val density = LocalDensity.current
                val widthPx = constraints.maxWidth.toFloat()
                val gapPx = with(density) { nodeGap.toPx() }
                fun center(i: Int) = Offset(widthPx * NODE_X[i], gapPx * (i + 0.42f))
                // The glowing path between the bosses.
                Canvas(Modifier.fillMaxSize()) {
                    for (i in 0 until Boss.entries.size - 1) {
                        val a = center(i)
                        val b = center(i + 1)
                        val path = Path().apply {
                            moveTo(a.x, a.y)
                            cubicTo(a.x, a.y + gapPx * 0.55f, b.x, b.y - gapPx * 0.55f, b.x, b.y)
                        }
                        val done = i < profile.campaignProgress
                        val open = i + 1 <= profile.campaignProgress
                        val c = if (done) Palette.gold else Color(Boss.entries[i + 1].theme)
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
                for (b in Boss.entries) {
                    val c = center(b.ordinal)
                    val defeated = profile.bossDefeated(b)
                    val unlocked = profile.bossUnlocked(b)
                    val nodeW = 160.dp
                    Column(
                        Modifier
                            .absoluteOffset(
                                x = with(density) { c.x.toDp() } - nodeW / 2,
                                y = with(density) { c.y.toDp() } - nodeSize / 2,
                            )
                            .width(nodeW)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                if (unlocked) {
                                    SoundEngine.play(Sfx.CLICK, 0.6f)
                                    onPick(b)
                                } else {
                                    SoundEngine.play(Sfx.FIZZLE, 0.6f)
                                    hint = "נצח את ${Boss.entries[b.ordinal - 1].hebrewName} כדי לפתוח את הבוס הזה"
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val theme = Color(b.theme)
                        val ring = when {
                            defeated -> Palette.gold
                            unlocked -> theme.copy(alpha = 0.5f + 0.5f * pulse)
                            else -> Color(0x55A99BC4)
                        }
                        Box(
                            Modifier.size(nodeSize).clip(CircleShape)
                                .background(Brush.radialGradient(listOf(theme.copy(alpha = if (unlocked) 0.45f else 0.1f), Color(0xF00A0614))))
                                .border(if (unlocked && !defeated) 3.dp else 2.dp, ring, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            BossPortrait(b, Modifier.fillMaxSize().alpha(if (unlocked) 1f else 0.12f), zoom = 0.9f)
                            if (!unlocked) Text("🔒", fontSize = 30.sp)
                            if (defeated) {
                                Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.BottomCenter) {
                                    Text("✓", style = glowStyle(Palette.gold, 22))
                                }
                            }
                        }
                        Text(
                            if (unlocked) b.hebrewName else "???",
                            style = glowStyle(if (unlocked) theme else Palette.dim, 17, FontWeight.Bold),
                        )
                        Text(
                            when {
                                defeated -> "הובס ✓"
                                unlocked -> if (b.isFinal) "הקרב האחרון!" else "הבוס הבא – לחץ להילחם"
                                else -> "נעול"
                            },
                            color = if (defeated) Palette.gold else Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center,
                        )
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
            val s = m / (if (boss == Boss.DRAGON) 360f else 210f) * zoom
            val cy = size.height / 2f + (if (boss == Boss.DRAGON) 18f else 8f) * s
            BossArt.portrait(c.nativeCanvas, boss, size.width / 2f, cy, s, t)
        }
    }
}

// ----------------------------------------------------------------------
// Boss intro
// ----------------------------------------------------------------------

@Composable
fun BossIntroScreen(profile: Profile, boss: Boss, onBack: () -> Unit, onFight: () -> Unit) {
    val theme = Color(boss.theme)
    val first = !profile.bossDefeated(boss)
    LaunchedEffect(boss) { SoundEngine.play(if (boss.isFinal) Sfx.BIG_BOOM else Sfx.GONG, 0.7f) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(boss.robe).copy(alpha = 0.55f), Palette.night, Palette.night)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader("בוס ${boss.number} מתוך ${Boss.entries.size}", onBack)
            Column(Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BossPortrait(boss, Modifier.fillMaxWidth().height(if (boss.isFinal) 250.dp else 230.dp))
                Text(boss.hebrewName, style = glowStyle(theme, 40))
                Text(boss.title, color = Palette.dim, fontSize = 15.sp)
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
                    val temp = Spell.entries.filter { it.unlockLevel in (profile.level + 1)..boss.spellLevel }
                    if (temp.isNotEmpty()) {
                        VerticalSpace(8.dp)
                        Text(
                            "✨ בקרב הזה פתוחים לך גם: " + temp.joinToString(", ") { it.hebrewName },
                            color = Palette.cyan, fontSize = 14.sp,
                        )
                    }
                }
                VerticalSpace(12.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IntroStat("חיים", "❤ ${boss.maxHp.toInt()}")
                    IntroStat(if (first) "פרס" else "פרס חוזר", ltr("+${if (first) boss.xpFirst else boss.xpRepeat} XP"))
                    if (boss.isFinal) IntroStat("תואר", "קוטל הדרקון")
                }
                VerticalSpace(18.dp)
                MagicButton("הילחם!", color = theme, onClick = onFight)
                VerticalSpace(28.dp)
            }
        }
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
fun BossFightScreen(profile: Profile, boss: Boss, onExit: () -> Unit) {
    val context = LocalContext.current
    val casting = remember { CastingSetup(HandTracker(context), profile.inputMode) }
    casting.mode = profile.inputMode
    val engine = remember {
        DuelEngine(
            Wizard(profile.name, profile.robeColor, profile.glowColor, profile.level),
            Wizard(boss.hebrewName, boss.robe, boss.glow, 10),
        )
    }
    val brain = remember { BossBrain(engine, boss) }
    val scene = remember { duelScene(context, engine, brain, casting, profile, null, spellLevel = max(profile.level, boss.spellLevel)) }
    scene.debug = profile.debug
    var paused by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (engine.phase.value != Phase.OVER) { paused = true; engine.paused = true }
    }
    DuelFrame(engine, scene, casting) {
        BossResults(engine, boss, profile, onRetry = { brain.reset(); engine.restart() }, onExit = onExit)
        val phase by engine.phase.collectAsState()
        if (!paused && phase != Phase.OVER) PauseButton { paused = true; engine.paused = true }
        if (paused) PauseOverlay(onResume = { paused = false; engine.paused = false }, onExit = onExit, exitLabel = "חזרה למפה")
    }
}

/** Victory / defeat after a boss: XP, campaign progress and the dragon slayer title. */
@Composable
private fun BossResults(engine: DuelEngine, boss: Boss, profile: Profile, onRetry: () -> Unit, onExit: () -> Unit) {
    val phase by engine.phase.collectAsState()
    val winner by engine.winner.collectAsState()
    var recorded by remember { mutableStateOf(false) }
    var firstClear by remember { mutableStateOf(false) }
    var xp by remember { mutableStateOf(0) }
    var levelUp by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(phase) {
        if (phase == Phase.COUNTDOWN) recorded = false
        if (phase == Phase.OVER && !recorded) {
            recorded = true
            val won = winner == Side.ME
            AppGraph.repo.recordResult(won)
            firstClear = won && AppGraph.repo.recordBossWin(boss)
            xp = if (!won) Boss.XP_LOSS else if (firstClear) boss.xpFirst else boss.xpRepeat
            val (before, after) = AppGraph.repo.addXp(xp)
            if (after > before) { levelUp = after; SoundEngine.play(Sfx.LEVEL_UP) }
        }
    }
    if (phase != Phase.OVER) return
    val won = winner == Side.ME
    val epic = won && boss.isFinal
    val theme = Color(boss.theme)
    Box(Modifier.fillMaxSize().background(Color(if (epic) 0x5005020C else 0xB005020C)), contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth(), border = if (won) Palette.gold else Palette.red) {
            if (epic) {
                Text("ניצחון אגדי!", style = glowStyle(Palette.gold, 42), modifier = Modifier.fillMaxWidth())
                Text("הדרקון הקדום הובס!", color = Palette.text, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                VerticalSpace(10.dp)
                Text("קיבלת את התואר", color = Palette.dim, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("🐉 ${Boss.DRAGON_SLAYER_TITLE} 🐉", style = glowStyle(Palette.ember, 32), modifier = Modifier.fillMaxWidth())
            } else {
                Text(if (won) "ניצחון!" else "הפסד...", style = glowStyle(if (won) Palette.gold else Palette.red, 44), modifier = Modifier.fillMaxWidth())
                Text(
                    if (won) "${boss.hebrewName} הובס!" else "${boss.hebrewName} ניצח הפעם.",
                    color = Palette.text, fontSize = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
            VerticalSpace(10.dp)
            if (recorded) Text(ltr("+$xp XP"), style = glowStyle(Palette.cyan, 26), modifier = Modifier.fillMaxWidth())
            levelUp?.let { lvl ->
                Text("עלית לרמה $lvl!", style = glowStyle(Palette.gold, 22), modifier = Modifier.fillMaxWidth())
            }
            if (won && firstClear && !boss.isFinal) {
                val next = Boss.entries[boss.ordinal + 1]
                VerticalSpace(6.dp)
                Text("נפתח בוס חדש: ${next.hebrewName}", style = glowStyle(Color(next.theme), 18, FontWeight.Bold), modifier = Modifier.fillMaxWidth())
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
                VerticalSpace(10.dp)
                MagicButton("חזרה למפה", color = Palette.violet, height = 52.dp, onClick = onExit)
            }
        }
    }
}
