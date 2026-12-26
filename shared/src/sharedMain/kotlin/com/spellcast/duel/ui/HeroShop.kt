package com.spellcast.duel.ui

import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.spellcast.duel.fx.sysCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.R
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.ProfileRepository
import com.spellcast.duel.fx.HeroArt
import com.spellcast.duel.fx.WizardArt
import com.spellcast.duel.fx.WizardPose
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.GearUnlock
import com.spellcast.duel.game.Hero
import com.spellcast.duel.game.ShopPrice
import com.spellcast.duel.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private fun num(n: Int) = Num.full(n)
private fun num(n: Long) = Num.full(n)

/** Dark, flat fill for the characters not yet collected: only their outline shows. */
private val silhouette = Paint().apply { colorFilter = PorterDuffColorFilter(0xFF2A2040.toInt(), PorterDuff.Mode.SRC_IN) }

/**
 * A character drawn live. With [showcase] it goes through its moves on a loop (rest, walk, cast,
 * rest, victory, a hit); otherwise it rests, with its own signature animation now and then.
 * [locked] draws only its silhouette.
 */
@Composable
internal fun HeroFigure(
    gear: Gear, robe: Int, glow: Int, modifier: Modifier, showcase: Boolean = false, locked: Boolean = false,
    /** When the figure last cast (System.nanoTime), for a cast pose right after; 0 = never. */
    castAt: Long = 0L,
    /** A pose held all the time (victory or defeat on the results), or null. */
    hold: WizardPose? = null,
    /** Walks (or drifts, for those who float) in place: the campaign map's marker. */
    walking: Boolean = false,
) {
    val t by rememberInfiniteTransition(label = "hero").animateFloat(
        0f, 600f, infiniteRepeatable(tween(600_000, easing = LinearEasing)), label = "time",
    )
    Canvas(modifier) {
        drawIntoCanvas { c ->
            val nc = c.sysCanvas
            val s = size.minDimension / 220f
            val cx = size.width / 2f - (if (gear.hero == Hero.CLASSIC) 10f * s else 0f)
            val cy = size.height / 2f + 10f * s
            val layer = if (locked) nc.saveLayer(null, silhouette) else -1
            var pose: WizardPose? = null
            var poseT = 1f
            var walk = 0f
            var cast = 0f
            var hit = 0f
            if (walking) walk = 1f
            if (hold != null) { pose = hold; poseT = 1f }
            if (castAt != 0L) {
                val since = (System.nanoTime() - castAt) / 1e9f
                if (since in 0f..0.9f) cast = sin(since / 0.9f * PI.toFloat())
            }
            if (showcase) {
                val k = t % 14f
                when {
                    k in 4f..7f -> walk = ((k - 4f) / 0.4f).coerceAtMost(1f) * ((7f - k) / 0.4f).coerceAtMost(1f)
                    k in 7.2f..8.6f -> cast = sin((k - 7.2f) / 1.4f * PI.toFloat())
                    k in 10f..12.5f -> { pose = WizardPose.VICTORY; poseT = ((k - 10f) / 0.4f).coerceAtMost(1f) }
                    k in 12.6f..13.4f -> hit = 1f - (k - 12.6f) / 0.8f
                }
            }
            if (gear.hero == Hero.CLASSIC) {
                WizardArt.draw(nc, cx, cy, s, robe, glow, t, hit, cast, gear, pose, poseT)
            } else {
                HeroArt.draw(nc, cx, cy, s, glow, t, hit, cast, gear, pose, poseT, walk)
            }
            if (layer >= 0) nc.restoreToCount(layer)
        }
    }
}

/** The player's character on a results card: jumping for joy after a win, slumped after a loss. */
@Composable
internal fun ResultHero(me: com.spellcast.duel.game.Wizard, won: Boolean) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        HeroFigure(me.gear, me.robe, me.glow, Modifier.size(120.dp).testTag("resultHero"), hold = if (won) WizardPose.VICTORY else WizardPose.DEFEAT)
    }
}

/** How a character (or one of its color sets) is gotten, in a few words. */
private fun howToGet(u: GearUnlock): String = when (u) {
    is GearUnlock.Coins -> "💰 " + num(com.spellcast.duel.remote.Remote.sale(u.price))
    is GearUnlock.Shop -> "🛒 " + num(com.spellcast.duel.remote.Remote.sale(u.price))
    else -> u.emoji + " " + u.hebrew
}

/**
 * "דמויות": every character, its story, its color sets and how to get it, with a big live preview,
 * buying with gold coins or magic points, and a practice fight against a dummy. Below it the whole
 * collection, with the characters not yet collected as silhouettes. Purely cosmetic.
 */
@Composable
fun HeroShop(profile: Profile, onTrial: (Hero, Int) -> Unit) {
    val scope = rememberCoroutineScope()
    val all = Hero.shown
    val current = profile.gear
    var picked by remember { mutableStateOf(if (current.hero != Hero.CLASSIC) current.hero else Hero.characters.first()) }
    var variant by remember { mutableIntStateOf(if (current.hero != Hero.CLASSIC) current.heroVariant else 0) }
    var filter by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<Pair<String, Color>?>(null) }
    LaunchedEffect(message) { if (message != null) { delay(2500); message = null } }

    fun get(h: Hero, v: Int?) {
        scope.launch {
            message = when (AppGraph.repo.buyHero(h, v)) {
                ProfileRepository.BuyResult.BOUGHT -> {
                    SoundEngine.play(Sfx.LEVEL_UP, 0.7f)
                    AppGraph.repo.setHero(h, v ?: 0)
                    (if (v == null) tr(R.string.hero_got_x, h.hebrewName) else tr(R.string.hero_colors_got_x, h.palette(v).name)) to Palette.gold
                }
                ProfileRepository.BuyResult.NOT_ENOUGH -> {
                    val u = if (v == null) h.unlock else h.palette(v).unlock
                    (if (u is GearUnlock.Coins) tr(R.string.coin_not_enough) else tr(R.string.shopscreen_not_enough_magic_points)) to Palette.red
                }
                ProfileRepository.BuyResult.LOCKED -> tr(R.string.hero_not_yet) to Palette.red
            }
        }
    }

    val owned = all.count { profile.heroUnlocked(it) }
    val list = all.filter {
        when (filter) {
            1 -> profile.heroUnlocked(it)
            2 -> !profile.heroUnlocked(it)
            else -> true
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp).testTag("heroShop"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                tr(R.string.shopscreen_x_magic_points, num(profile.magicPoints)),
                style = glowStyle(Palette.gold, 20), modifier = Modifier.fillMaxWidth().testTag("heroPoints"),
            )
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CoinChip(profile.goldCoins, Modifier.testTag("heroCoins")) }
        }
        item { HeroPanel(profile, picked, variant, onVariant = { variant = it }, onGet = { v -> get(picked, v) }, onTrial = { onTrial(picked, variant) }) }
        message?.let { (text, color) ->
            item { Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("heroMessage")) }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📖 " + tr(R.string.hero_collection), style = glowStyle(Palette.violet, 20))
                Text(tr(R.string.hero_collected_x, ltr("$owned/${all.size}")), color = Palette.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("heroCollected"))
                VerticalSpace(4.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((i, label) in listOf(tr(R.string.wshop_all), tr(R.string.wshop_owned), tr(R.string.wshop_locked)).withIndex()) {
                        val sel = filter == i
                        Text(
                            label, color = if (sel) Palette.text else Palette.dim, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).tabFrame(sel, Palette.violet, 12.dp)
                                .clickable { SoundEngine.play(Sfx.CLICK, 0.4f); filter = i }
                                .padding(horizontal = 12.dp, vertical = 6.dp).testTag("heroFilter_$i"),
                        )
                    }
                }
            }
        }
        items(list.chunked(3), key = { row -> row.joinToString { it.key } }) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (h in row) {
                    HeroCard(profile, h, selected = h == picked, Modifier.weight(1f)) {
                        SoundEngine.play(Sfx.CLICK, 0.5f)
                        picked = h
                        variant = if (current.hero == h) current.heroVariant else 0
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        item {
            Text(tr(R.string.hero_cosmetic), color = Palette.dim.copy(alpha = 0.8f), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            VerticalSpace(24.dp)
        }
    }
}

/** The big look at one character: its moves, story, color sets, and what can be done with it. */
@Composable
private fun HeroPanel(profile: Profile, h: Hero, v: Int, onVariant: (Int) -> Unit, onGet: (Int?) -> Unit, onTrial: () -> Unit) {
    val scope = rememberCoroutineScope()
    val rc = Color(h.rarity.color)
    val have = profile.heroUnlocked(h)
    val haveColors = profile.heroVariantUnlocked(h, v)
    val gear = profile.gear.on(h, v)
    val playing = profile.gear.hero == h && (h == Hero.CLASSIC || profile.gear.heroVariant == v)
    Panel(Modifier.fillMaxWidth().testTag("heroPanel"), border = rc) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(250.dp).clip(RoundedCornerShape(125.dp)).background(Brush.radialGradient(listOf(Color(h.palette(v).glow).copy(alpha = 0.3f), Color(0x00000000)))))
            HeroFigure(gear, profile.robeColor, profile.glowColor, Modifier.size(270.dp).testTag("heroPreview"), showcase = true)
        }
        Text(h.hebrewName, style = glowStyle(rc, 24), modifier = Modifier.fillMaxWidth().testTag("heroName"))
        Text(rarityLabel(h.rarity), color = rc, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        VerticalSpace(4.dp)
        Text(h.story, color = Palette.text, fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("heroStory"))
        if (h != Hero.CLASSIC) {
            val fits = h.fits.filter { it == GearSlot.HAT || it == GearSlot.STAFF }
            Text(
                if (fits.isEmpty()) tr(R.string.hero_outfit_hidden) else tr(R.string.hero_outfit_fits_x, fits.joinToString(", ") { it.emoji + " " + it.hebrewName }),
                color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
        if (h.palettes.size > 1) {
            VerticalSpace(8.dp)
            Text("🎨 " + tr(R.string.hero_colors), color = Palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                for (i in h.palettes.indices) {
                    val pal = h.palettes[i]
                    val mine = profile.heroVariantUnlocked(h, i)
                    Column(
                        Modifier.width(96.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color(pal.main).copy(alpha = 0.3f), Color(0x88000000))))
                            .border(if (i == v) 2.dp else 1.dp, if (i == v) Palette.cyan else Color(pal.accent).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .clickable { SoundEngine.play(Sfx.CLICK, 0.4f); onVariant(i) }
                            .padding(4.dp).testTag("heroColor_$i"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        HeroFigure(Gear().on(h, i), profile.robeColor, profile.glowColor, Modifier.size(70.dp))
                        Text(pal.name, color = Palette.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            if (mine) "✓" else howToGet(pal.unlock), color = if (mine) Palette.green else Palette.dim,
                            fontSize = 10.sp, maxLines = 2, lineHeight = 12.sp, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        VerticalSpace(10.dp)
        // What can be done now: play as it, get it, or see how to earn it.
        val unlock = if (!have) h.unlock else h.palette(v).unlock
        val price = Hero.price(unlock)
        val event = unlock == GearUnlock.Event
        when {
            playing -> Text("✅ " + tr(R.string.hero_playing), color = Palette.green, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("heroPlaying"))
            have && haveColors -> MagicButton(tr(R.string.hero_choose), color = Palette.cyan, height = 54.dp, modifier = Modifier.testTag("heroChoose")) {
                SoundEngine.play(Sfx.CLICK, 0.6f)
                scope.launch { AppGraph.repo.setHero(h, v) }
            }
            price is ShopPrice.Coins -> MagicButton(
                "💰 " + tr(R.string.hero_get_for_x, num(price.amount)), color = Palette.gold, height = 56.dp,
                enabled = profile.goldCoins >= price.amount, modifier = Modifier.testTag("heroBuyCoins"),
                sub = if (profile.goldCoins < price.amount) tr(R.string.coin_not_enough) else null,
            ) { onGet(if (have) v else null) }
            price is ShopPrice.Points -> MagicButton(
                "🛒 " + tr(R.string.hero_get_for_x, num(price.amount)), color = Palette.gold, height = 56.dp,
                enabled = profile.magicPoints >= price.amount, modifier = Modifier.testTag("heroBuyPoints"),
                sub = if (profile.magicPoints < price.amount) tr(R.string.shopscreen_not_enough_magic_points) else null,
            ) { onGet(if (have) v else null) }
            event && com.spellcast.duel.remote.Remote.eventOpen() -> MagicButton(
                "🎁 " + tr(R.string.hero_claim_gift), color = Palette.gold, height = 56.dp, modifier = Modifier.testTag("heroClaim"),
            ) { onGet(if (have) v else null) }
            else -> Text(
                tr(R.string.wshop_how_to_get, unlock.emoji + " " + unlock.hebrew), color = Palette.text, fontSize = 15.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("heroHowToGet"),
            )
        }
        VerticalSpace(6.dp)
        MagicButton("⚔ " + tr(R.string.hero_try_battle), color = Palette.violet, height = 48.dp, modifier = Modifier.testTag("heroTrial")) {
            SoundEngine.play(Sfx.CLICK, 0.6f)
            onTrial()
        }
    }
}

/** One character in the collection: a silhouette and how to get it until it is collected. */
@Composable
private fun HeroCard(profile: Profile, h: Hero, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val have = profile.heroUnlocked(h)
    val worn = profile.gear.hero == h
    val rc = Color(h.rarity.color)
    val v = if (worn) profile.gear.heroVariant else 0
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(rc.copy(alpha = if (have) 0.2f else 0.07f), Color(0x66000000))))
            .border(
                if (selected || worn) 2.dp else 1.dp,
                if (selected) SolidColor(Palette.cyan) else if (worn) SolidColor(Palette.gold) else rarityBrush(h.rarity, 0.7f),
                RoundedCornerShape(16.dp),
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }
            .padding(5.dp)
            .testTag("heroCard_${h.key}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            HeroFigure(profile.gear.on(h, v), profile.robeColor, profile.glowColor, Modifier.size(88.dp), locked = !have)
            if (!have) Text("🔒", fontSize = 15.sp, modifier = Modifier.align(Alignment.BottomEnd))
        }
        Text(h.hebrewName, color = if (have) Palette.text else Palette.dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
        Text(rarityLabel(h.rarity), color = rc, fontSize = 10.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            when {
                worn -> tr(R.string.hero_playing)
                have -> tr(R.string.wshop_owned)
                else -> howToGet(h.unlock)
            },
            color = when { worn -> Palette.gold; have -> Palette.green; else -> Palette.dim },
            fontSize = 10.sp, textAlign = TextAlign.Center, lineHeight = 12.sp, maxLines = 3,
        )
    }
}

/** The collection on a screen of its own (from the shop hub). */
@Composable
fun HeroesScreen(profile: Profile, onTrial: (Hero, Int) -> Unit, onBack: () -> Unit) {
    FullScreenBox(com.spellcast.duel.fx.scenery.Place.WARDROBE) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(tr(R.string.shop_tab_heroes), onBack, help = "wardrobe", emblem = EmblemKind.WARDROBE, tint = SectionTint.wardrobe)
            HeroShop(profile, onTrial)
        }
    }
}
