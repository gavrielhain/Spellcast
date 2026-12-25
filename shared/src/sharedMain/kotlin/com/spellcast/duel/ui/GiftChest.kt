package com.spellcast.duel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Opened
import com.spellcast.duel.data.Profile
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.SpellLook
import com.spellcast.duel.game.SpellPalette
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Victory
import com.spellcast.duel.remote.Gifts
import com.spellcast.duel.remote.Pack
import com.spellcast.duel.remote.Reward
import com.spellcast.duel.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The gift being opened now, over every screen. What is in it was already given before it shows. */
object GiftShow {
    class Open(val pack: Pack, val given: List<Gifts.Given>)
    var now by mutableStateOf<Open?>(null)
}

// ---------------------------------------------------------------- one reward

/** The reward's name. */
internal fun rewardName(r: Reward): String = when (r) {
    is Reward.Coins -> tr(R.string.gift_r_coins)
    is Reward.Points -> tr(R.string.gift_r_points)
    is Reward.Xp -> tr(R.string.gift_r_xp)
    is Reward.AddLevels -> tr(R.string.gift_r_levels)
    is Reward.ToLevel -> tr(R.string.gift_r_to_level)
    is Reward.Item -> r.item.hebrewName
    is Reward.Character -> r.hero.hebrewName + if (r.variant > 0) " · " + r.hero.palettes[r.variant].name else ""
    is Reward.Effect -> r.effect.hebrewName
    is Reward.Color -> tr(if (r.id.startsWith("robe")) R.string.gift_r_robe_color else R.string.gift_r_glow_color)
    is Reward.SpellOpen -> r.spell.hebrewName
    is Reward.Upgrade -> r.spell.hebrewName
    is Reward.World -> r.chapter.hebrewName
    is Reward.BossOpen -> r.boss.hebrewName
    is Reward.Mode -> tr(when (r.id) { Opened.HARD -> R.string.gift_r_hard; Opened.RUSH -> R.string.gift_r_rush; else -> R.string.gift_r_mega_rush })
    is Reward.Title -> r.title.text
}

/** What kind of thing it is, under the name. */
internal fun rewardKind(r: Reward): String = when (r) {
    is Reward.Item -> tr(
        when (r.item.slot) {
            GearSlot.HAT -> R.string.gift_k_hat; GearSlot.ROBE -> R.string.gift_k_robe; GearSlot.STAFF -> R.string.gift_k_staff; GearSlot.AURA -> R.string.gift_k_aura
            GearSlot.TRAIL -> R.string.gift_k_trail; GearSlot.VICTORY -> R.string.gift_k_victory; GearSlot.THEME -> R.string.gift_k_theme; GearSlot.SKIN -> R.string.gift_k_skin
        },
    )
    is Reward.Character -> tr(if (r.variant > 0) R.string.gift_k_colors else R.string.gift_k_character)
    is Reward.Effect -> tr(R.string.gift_k_effect)
    is Reward.Color -> tr(R.string.gift_k_color)
    is Reward.SpellOpen -> tr(R.string.gift_k_spell)
    is Reward.Upgrade -> tr(R.string.gift_k_upgrade)
    is Reward.World -> tr(R.string.gift_k_chapter)
    is Reward.BossOpen -> tr(if (r.boss.isMega) R.string.gift_k_mega else R.string.gift_k_boss)
    is Reward.Mode -> tr(R.string.gift_k_mode)
    is Reward.Title -> tr(R.string.gift_k_title)
    else -> ""
}

/** The number that goes with it, or null. */
private fun rewardAmount(r: Reward): Pair<String, Long>? = when (r) {
    is Reward.Coins -> "+" to r.amount
    is Reward.Points -> "+" to r.amount
    is Reward.Xp -> "+" to r.amount
    is Reward.AddLevels -> "+" to r.levels.toLong()
    is Reward.ToLevel -> "" to r.level.toLong()
    is Reward.Upgrade -> "+" to r.levels.toLong()
    else -> null
}

/** The light around it. */
private fun rewardColor(r: Reward): Color = when (r) {
    is Reward.Coins -> Palette.gold
    is Reward.Points -> Palette.violet
    is Reward.Xp, is Reward.AddLevels, is Reward.ToLevel -> Palette.cyan
    is Reward.Item -> Color(r.item.rarity.color)
    is Reward.Character -> Color(r.hero.rarity.color)
    is Reward.Effect, is Reward.Color -> Color(0xFFFF7AC8)
    is Reward.SpellOpen -> Color(r.spell.color)
    is Reward.Upgrade -> Color(r.spell.color)
    is Reward.World -> Color(r.chapter.bosses.last().theme)
    is Reward.BossOpen -> Color(r.boss.theme)
    is Reward.Mode -> Palette.red
    is Reward.Title -> Palette.gold
}

/** Its picture: the thing itself as the game draws it. */
@Composable
internal fun RewardPicture(r: Reward, profile: Profile, modifier: Modifier) {
    when (r) {
        is Reward.Coins -> SpinningCoin(modifier)
        is Reward.Points -> Emblem(EmblemKind.ORB, modifier)
        is Reward.Xp -> Emblem(EmblemKind.RANK, modifier)
        is Reward.AddLevels, is Reward.ToLevel -> Emblem(EmblemKind.TROPHY, modifier)
        is Reward.Item -> WizardPortrait(profile.robeColor, profile.glowColor, modifier, Gear.DEFAULT.with(r.item), celebrate = if (r.item is Victory) CELEBRATE_ALWAYS else 0)
        is Reward.Character -> HeroFigure(Gear.DEFAULT.on(r.hero, r.variant), profile.robeColor, profile.glowColor, modifier)
        is Reward.Effect -> ShotPreview(Spell.FIREBALL, SpellPalette(mapOf(Spell.FIREBALL to SpellLook(effect = r.effect))), modifier)
        is Reward.Color -> {
            val i = r.id.filter { it.isDigit() }.toInt()
            if (r.id.startsWith("robe")) WizardPortrait(i, profile.glowColor, modifier) else WizardPortrait(profile.robeColor, i, modifier)
        }
        is Reward.SpellOpen -> RuneIcon(r.spell, modifier)
        is Reward.Upgrade -> RuneIcon(r.spell, modifier)
        is Reward.World -> BossPortrait(r.chapter.bosses.last(), modifier)
        is Reward.BossOpen -> BossPortrait(r.boss, modifier)
        is Reward.Mode -> Emblem(when (r.id) { Opened.HARD -> EmblemKind.SURVIVAL; Opened.RUSH -> EmblemKind.DUEL; else -> EmblemKind.JOURNEY }, modifier)
        is Reward.Title -> Box(modifier, contentAlignment = Alignment.Center) { Text(r.title.emoji, fontSize = 40.sp) }
    }
}

/** A reward in the list of everything received. */
@Composable
internal fun RewardCard(g: Gifts.Given, profile: Profile, modifier: Modifier = Modifier) {
    val r = g.reward
    val tint = rewardColor(r)
    Column(
        modifier.fillMaxWidth().height(158.dp).clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(tint.copy(alpha = if (g.had) 0.08f else 0.22f), Color(0x88000000))))
            .border(1.dp, tint.copy(alpha = if (g.had) 0.35f else 0.8f), RoundedCornerShape(16.dp))
            .padding(5.dp).testTag("reward"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RewardPicture(r, profile, Modifier.size(84.dp).alpha(if (g.had) 0.5f else 1f))
        val amount = rewardAmount(r)
        if (amount != null) NumberText(amount.second, TextStyle(color = Palette.gold, fontSize = 16.sp, fontWeight = FontWeight.Bold), prefix = amount.first, compactFrom = 1_000_000)
        Text(rewardName(r), color = if (g.had) Palette.dim else Palette.text, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (g.had) Text(tr(R.string.gift_had), color = Palette.green, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.testTag("rewardHad"))
        else if (amount == null || r is Reward.Upgrade) Text(rewardKind(r), color = tint, fontSize = 10.sp, maxLines = 1)
    }
}

// ---------------------------------------------------------------- the opening

/** The most rewards that jump out one by one; a bigger gift shows some of each kind and then the whole list. */
private const val MAX_JUMPS = 16

/** The rewards that jump out of the chest: all of them, or a taste of a big gift from beginning to end. */
internal fun jumps(all: List<Gifts.Given>): List<Gifts.Given> {
    if (all.size <= MAX_JUMPS) return all
    val amounts = all.filter { rewardAmount(it.reward) != null && it.reward !is Reward.Upgrade }
    val rest = all.filter { it !in amounts }
    val n = MAX_JUMPS - amounts.size
    return amounts + (0 until n).map { rest[(it.toLong() * rest.size / n).toInt()] }
}

private enum class ChestStage { CLOSED, OPENING, REWARDS, LIST }

/**
 * A magical chest shakes and opens (at a tap, or by itself), and the rewards jump out of it one after
 * another; then everything is listed. Tapping hurries one reward, "skip" goes to the list. The
 * maker of a gift sees the same with [preview].
 */
@Composable
fun GiftOpening(gift: GiftShow.Open, profile: Profile, preview: Boolean = false, onDone: () -> Unit) {
    var stage by remember(gift) { mutableStateOf(ChestStage.CLOSED) }
    var at by remember(gift) { mutableIntStateOf(-1) }
    var hurry by remember(gift) { mutableIntStateOf(0) }
    val shown = remember(gift) { jumps(gift.given) }
    val lid = remember(gift) { Animatable(0f) }
    val jump = remember(gift) { Animatable(0f) }
    var mouth by remember { mutableStateOf(Offset.Zero) }
    BackHandler { if (stage == ChestStage.LIST) onDone() else stage = ChestStage.LIST }

    LaunchedEffect(gift, stage) {
        when (stage) {
            ChestStage.CLOSED -> {
                SoundEngine.play(Sfx.RUMBLE, 0.5f)
                delay(1_200); SoundEngine.play(Sfx.RUMBLE, 0.7f, 1.15f)
                delay(1_600); stage = ChestStage.OPENING
            }
            ChestStage.OPENING -> {
                SoundEngine.play(Sfx.CRYSTAL, 0.9f)
                launch { lid.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
                delay(300)
                SoundEngine.play(Sfx.LEVEL_UP, 0.8f)
                RewardFx.burst(mouth, sparks = 70)
                delay(if (gift.pack.message.isBlank()) 700 else 1_500)
                at = 0
                stage = ChestStage.REWARDS
            }
            ChestStage.REWARDS -> Unit
            ChestStage.LIST -> { lid.snapTo(1f); SoundEngine.play(Sfx.VICTORY, 0.5f) }
        }
    }
    LaunchedEffect(gift, stage, at, hurry) {
        if (stage != ChestStage.REWARDS) return@LaunchedEffect
        val r = shown.getOrNull(at)
        if (r == null) { stage = ChestStage.LIST; return@LaunchedEffect }
        jump.snapTo(0f)
        SoundEngine.play(if (r.reward is Reward.Coins) Sfx.COIN else Sfx.REWARD, 0.8f, 0.9f + 0.03f * at)
        launch { jump.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
        delay(if (shown.size <= 6) 1_500 else 1_000)
        at++
    }

    val t by rememberInfiniteTransition(label = "chest").animateFloat(0f, 600f, infiniteRepeatable(tween(600_000, easing = LinearEasing)), label = "t")
    Box(
        Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF3A1E70), Color(0xFF160A2E), Color(0xFF07040F))))
            // Nothing behind it gets the touches.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
            .testTag("giftOpening"),
    ) {
        if (stage == ChestStage.LIST) { RewardList(gift, profile, preview, onDone); return@Box }
        Column(
            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {
                when (stage) {
                    ChestStage.CLOSED -> stage = ChestStage.OPENING
                    ChestStage.REWARDS -> { at++; hurry++ }
                    else -> Unit
                }
            }.padding(20.dp).testTag("giftTap"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            VerticalSpace(28.dp)
            Text(tr(if (preview) R.string.gift_preview else R.string.gift_for_you), style = glowStyle(Palette.gold, 28))
            // The personal message appears with the light from the chest.
            Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                if (gift.pack.message.isNotBlank() && stage != ChestStage.CLOSED) {
                    Text(gift.pack.message, color = Palette.text, fontSize = 17.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.alpha(lid.value).testTag("giftMessage"))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                Canvas(Modifier.widthIn(max = 420.dp).fillMaxWidth().height(230.dp).rootCenter { mouth = it - Offset(0f, 40f) }) {
                    drawChest(t, lid.value, shaking = stage == ChestStage.CLOSED)
                }
                val r = shown.getOrNull(at)
                if (stage == ChestStage.REWARDS && r != null) {
                    val tint = rewardColor(r.reward)
                    Column(
                        Modifier.align(Alignment.Center).widthIn(max = 280.dp).graphicsLayer {
                            // From the chest's mouth up to the middle, growing.
                            val k = jump.value
                            translationY = (1f - k) * size.height * 0.75f
                            scaleX = 0.15f + 0.85f * k; scaleY = scaleX
                            rotationZ = (1f - k) * -14f
                            alpha = (k * 2.5f).coerceIn(0f, 1f)
                        }.padding(bottom = 60.dp).testTag("giftReward"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(210.dp)) { drawRays(t, tint) }
                            RewardPicture(r.reward, profile, Modifier.size(170.dp))
                        }
                        rewardAmount(r.reward)?.let { (sign, n) -> NumberText(n, glowStyle(Palette.gold, 34), prefix = sign, compactFrom = 1_000_000_000) }
                        Text(rewardName(r.reward), style = glowStyle(tint, 24, FontWeight.Bold), maxLines = 2)
                        Text(if (r.had) tr(R.string.gift_had) else rewardKind(r.reward), color = if (r.had) Palette.green else Palette.dim, fontSize = 15.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (stage == ChestStage.REWARDS) ltr("${(at + 1).coerceAtMost(shown.size)} / ${shown.size}") else tr(R.string.gift_tap),
                    color = Palette.dim, fontSize = 15.sp, modifier = Modifier.weight(1f),
                )
                MagicButton(tr(R.string.gift_skip), Modifier.widthIn(max = 130.dp).testTag("giftSkip"), color = Palette.violet, height = 48.dp) { stage = ChestStage.LIST }
            }
            VerticalSpace(10.dp)
        }
    }
}

/** Everything that was in the gift. */
@Composable
private fun RewardList(gift: GiftShow.Open, profile: Profile, preview: Boolean, onDone: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        LazyVerticalGrid(
            GridCells.Adaptive(104.dp), Modifier.weight(1f).testTag("giftList"),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(top = 34.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr(if (preview) R.string.gift_preview else R.string.gift_ok), style = glowStyle(Palette.gold, 28))
                    if (gift.pack.message.isNotBlank()) {
                        VerticalSpace(6.dp)
                        Text(gift.pack.message, color = Palette.text, fontSize = 17.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
                    }
                    val had = gift.given.count { it.had }
                    if (gift.given.size > 6 || had > 0) {
                        VerticalSpace(4.dp)
                        val total = tr(R.string.gift_total, Num.full(gift.given.size))
                        Text(if (had > 0) total + " · " + tr(R.string.gift_had) + ": " + Num.full(had) else total, color = Palette.dim, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            items(gift.given) { RewardCard(it, profile) }
            item(span = { GridItemSpan(maxLineSpan) }) { VerticalSpace(8.dp) }
        }
        MagicButton(tr(if (preview) R.string.gift_close else R.string.gift_thanks), color = Palette.gold, height = 56.dp, modifier = Modifier.padding(vertical = 14.dp).testTag("giftDone")) { onDone() }
    }
}

// ---------------------------------------------------------------- the chest

/** Slow turning rays behind a reward. */
private fun DrawScope.drawRays(t: Float, color: Color) {
    val c = center
    val r = size.minDimension / 2f
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.12f), Color.Transparent), c, r), r, c, blendMode = BlendMode.Plus)
    for (i in 0 until 10) {
        val a = t * 0.35f + i * (2f * PI.toFloat() / 10f)
        val w = 0.13f
        val p = Path().apply {
            moveTo(c.x, c.y)
            lineTo(c.x + cos(a - w) * r, c.y + sin(a - w) * r)
            lineTo(c.x + cos(a + w) * r, c.y + sin(a + w) * r)
            close()
        }
        drawPath(p, Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), c, r), blendMode = BlendMode.Plus)
    }
}

/**
 * A wooden chest bound in gold, with a gem on its lock. [open] 0..1 lifts the lid; light and sparks
 * pour out as it opens. Closed, it rattles now and then as if something inside wants out.
 */
private fun DrawScope.drawChest(t: Float, open: Float, shaking: Boolean) {
    val s = minOf(size.width / 320f, size.height / 230f)
    translate((size.width - 320f * s) / 2f, size.height - 230f * s) {
        val rattle = if (shaking) { val k = t % 1.4f; if (k < 0.55f) sin(k * 60f) * (0.55f - k) * 5f else 0f } else 0f
        val pulse = 0.6f + 0.4f * sin(t * 4f)
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun z(w: Float, h: Float) = Size(w * s, h * s)
        // Shadow and the glow on the floor.
        drawOval(Color(0x99000000), p(40f, 196f), z(240f, 30f))
        drawOval(Brush.radialGradient(listOf(Palette.gold.copy(alpha = 0.18f + 0.4f * open), Color.Transparent), p(160f, 200f), 170f * s), p(-10f, 160f), z(340f, 70f), blendMode = BlendMode.Plus)
        rotate(rattle, p(160f, 205f)) {
            val lidH = 62f
            // The light from inside.
            if (open > 0f) {
                val beam = Path().apply {
                    moveTo(72f * s, 112f * s); lineTo(248f * s, 112f * s)
                    lineTo((248f + 60f * open) * s, (112f - 200f * open) * s); lineTo((72f - 60f * open) * s, (112f - 200f * open) * s); close()
                }
                drawPath(beam, Brush.verticalGradient(listOf(Color.Transparent, Palette.gold.copy(alpha = 0.55f * open)), (112f - 200f * open) * s, 112f * s), blendMode = BlendMode.Plus)
            }
            // The lid leans back as it opens: its front is seen from below.
            val lift = open * 34f
            val lh = lidH * (1f - 0.35f * open)
            val top = 112f - lh - lift
            val lid = Path().apply {
                moveTo(56f * s, (112f - lift) * s)
                lineTo(56f * s, (top + 26f) * s)
                quadraticTo(60f * s, top * s, 96f * s, top * s)
                lineTo(224f * s, top * s)
                quadraticTo(260f * s, top * s, 264f * s, (top + 26f) * s)
                lineTo(264f * s, (112f - lift) * s)
                close()
            }
            if (open > 0f) {
                // Inside of the chest, between the lid and the box.
                drawRect(Color(0xFF241000), p(62f, 112f - lift), z(196f, lift + 10f))
                drawRect(Brush.verticalGradient(listOf(Palette.gold.copy(alpha = 0.25f), Color(0xFFFFF4C0).copy(alpha = 0.95f)), (112f - lift) * s, 122f * s), p(66f, 112f - lift), z(188f, lift + 10f), alpha = open)
                // A heap of coins.
                for (i in 0 until 13) {
                    val x = 74f + i * 14.4f; val y = 112f - 7f * sin(i / 12f * PI.toFloat()) * open + 5f * (1 - open)
                    drawOval(Color(0xFF9A5F08), p(x - 9f, y - 6f), z(18f, 13f))
                    drawOval(Brush.verticalGradient(listOf(Color(0xFFFFF2B0), Color(0xFFFFB92E)), (y - 6f) * s, (y + 6f) * s), p(x - 8f, y - 6f), z(16f, 10f))
                }
            }
            drawPath(lid, Brush.verticalGradient(listOf(Color(0xFFA8622A), Color(0xFF6A3512)), top * s, (112f - lift) * s))
            for (i in 1..3) drawLine(Color(0x55200C00), p(58f, top + lh * i / 4f + 4f), p(262f, top + lh * i / 4f + 4f), 1.6f * s)
            // Box.
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF8E4E20), Color(0xFF4A220A)), 112f * s, 208f * s), p(56f, 112f), z(208f, 96f), CornerRadius(8f * s))
            for (i in 1..3) drawLine(Color(0x55200C00), p(58f, 112f + 24f * i), p(262f, 112f + 24f * i), 1.8f * s)
            // Gold bands.
            val gold = Brush.horizontalGradient(listOf(Color(0xFFB87810), Color(0xFFFFE08A), Color(0xFFC88A18)), 50f * s, 270f * s)
            for (x in listOf(56f, 100f, 206f, 250f)) {
                drawRect(gold, p(x, top + if (x == 56f || x == 250f) 20f else 0f), z(14f, 112f - lift - top - if (x == 56f || x == 250f) 20f else 0f))
                drawRect(gold, p(x, 112f), z(14f, 96f))
                for (y in listOf(122f, 160f, 198f)) drawCircle(Color(0xFFFFF4C8), 2.6f * s, p(x + 7f, y))
            }
            drawPath(lid, gold, style = Stroke(5f * s))
            drawRoundRect(gold, p(54f, 110f), z(212f, 12f), CornerRadius(4f * s))
            drawRoundRect(gold, p(54f, 200f), z(212f, 10f), CornerRadius(4f * s))
            // The lock with its gem.
            drawRoundRect(Color(0xFF7A4A08), p(138f, 102f), z(44f, 46f), CornerRadius(10f * s))
            drawRoundRect(gold, p(141f, 104f), z(38f, 41f), CornerRadius(9f * s))
            val gem = Path().apply { moveTo(160f * s, 110f * s); lineTo(172f * s, 123f * s); lineTo(160f * s, 139f * s); lineTo(148f * s, 123f * s); close() }
            drawPath(gem, Brush.verticalGradient(listOf(Color(0xFFD9F9FF), Palette.cyan, Color(0xFF2A7AE0)), 110f * s, 139f * s))
            drawCircle(Brush.radialGradient(listOf(Palette.cyan.copy(alpha = 0.7f * pulse), Color.Transparent), p(160f, 124f), 40f * s), 40f * s, p(160f, 124f), blendMode = BlendMode.Plus)
        }
        // Sparks: a few around the closed chest, a fountain from the open one.
        for (i in 0 until 26) {
            val k = (t * (0.35f + 0.02f * (i % 7)) + i * 0.137f) % 1f
            val side = sin(i * 12.9898f) // a fixed spread for each spark
            val x = 160f + side * (90f + 70f * k)
            val y = if (open > 0f) 110f - 170f * k * open else 200f - 60f * k
            val a = (1f - k) * (if (open > 0f) open else 0.35f) * abs(sin(t * 5f + i))
            drawCircle(if (i % 3 == 0) Color.White.copy(alpha = a) else Palette.gold.copy(alpha = a), (1.6f + (i % 4)) * s, p(x, y), blendMode = BlendMode.Plus)
        }
    }
}
