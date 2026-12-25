package com.spellcast.duel.ui

import com.spellcast.duel.R
import com.spellcast.duel.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.ProfileRepository
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GearItem
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.GearUnlock
import com.spellcast.duel.game.Rarity
import com.spellcast.duel.game.ColorEffect
import com.spellcast.duel.game.FeaturedSkin
import com.spellcast.duel.game.GearBundle
import com.spellcast.duel.game.ShopPrice
import com.spellcast.duel.game.Skin
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.SpellColors
import com.spellcast.duel.game.SpellTheme
import com.spellcast.duel.game.Trail
import com.spellcast.duel.game.Victory
import com.spellcast.duel.game.exclusive
import com.spellcast.duel.fx.CosmeticArt
import com.spellcast.duel.fx.WizardArt
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.spellcast.duel.fx.sysCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

private fun pts(n: Int) = Num.full(n)
private fun pts(n: Long) = Num.full(n)

/** The rarity as stars and its name, e.g. "★★★ אפי". */
internal fun rarityLabel(r: Rarity) = "★".repeat(r.stars) + " " + r.hebrewName

/** What a filter chip shows: everything, mine (unlocked or bought) or still locked. */
private enum class Owned { ALL, MINE, LOCKED }

/** How an item is had: for gold coins, for magic points, or earned only. */
private enum class Currency { COINS, POINTS, EARNED }

private fun currencyOf(item: GearItem): Currency = when (ShopPrice.of(item)) {
    is ShopPrice.Coins -> Currency.COINS
    is ShopPrice.Points -> Currency.POINTS
    null -> Currency.EARNED
}

/** A rarity's frame: mythic items get a rainbow. */
internal fun rarityBrush(r: Rarity, a: Float = 1f): Brush =
    if (r == Rarity.MYTHIC) Brush.sweepGradient(MYTHIC_COLORS.map { it.copy(alpha = a) })
    else SolidColor(Color(r.color).copy(alpha = a))

private val MYTHIC_COLORS = listOf(
    Color(0xFFFF4D8D), Color(0xFFFFB84D), Color(0xFFFFF27A), Color(0xFF6AFFB0), Color(0xFF6AD8FF), Color(0xFFB07AFF), Color(0xFFFF4D8D),
)

/** Victory animations show themselves; a full skin celebrates now and then. */
internal fun celebrateFor(item: GearItem?): Int = when (item) {
    is Victory -> CELEBRATE_ALWAYS
    is Skin -> CELEBRATE_SOMETIMES
    else -> 0
}

/**
 * Over the big preview: a spell orb looping around the wizard with the trail being tried (or the
 * skin's trail), or spell orbs in the colors of the theme being tried.
 */
@Composable
internal fun CosmeticOverlay(item: GearItem?, glow: Int, modifier: Modifier) {
    val trail = when (item) { is Trail -> item; is Skin -> item.trail; else -> null }
    val theme = item as? SpellTheme
    if (trail == null && theme == null) return
    val time by rememberInfiniteTransition(label = "cos").animateFloat(
        0f, 600f, infiniteRepeatable(tween(600_000, easing = LinearEasing)), label = "t",
    )
    Canvas(modifier) {
        drawIntoCanvas { c ->
            val s = size.minDimension / 220f
            val cx = size.width / 2f - 10f * s
            val cy = size.height / 2f + 10f * s
            if (trail != null) {
                CosmeticArt.trailPreview(c.sysCanvas, trail, cx, cy, 92f * s, 34f * s, s, time, glow)
            } else if (theme != null) {
                val spells = Spell.entries.take(7)
                for ((i, sp) in spells.withIndex()) {
                    val a = -Math.PI.toFloat() * (0.15f + 0.7f * i / (spells.size - 1f))
                    val look = theme.lookOf(sp)
                    val col = if (look?.effect == ColorEffect.RAINBOW) SpellColors.hsv((time * 90f + i * 50f) % 360f, 0.8f, 1f)
                        else look?.color ?: glow
                    val x = cx + kotlin.math.cos(a) * 96f * s
                    val y = cy - 20f * s + kotlin.math.sin(a) * 86f * s + kotlin.math.sin(time * 2f + i) * 3f * s
                    WizardArt.glowSprite(c.sysCanvas, x, y, 18f * s, col, 0.9f)
                    WizardArt.glowSprite(c.sysCanvas, x, y, 6f * s, 0xFFFFFFFF.toInt(), 0.9f)
                }
            }
        }
    }
}

/**
 * The Magic Shop's "ארון בגדים" tab: a big animated preview, trying anything on before buying, the
 * daily deal (3 items at a discount, new every day), filters by type, rarity and owned / locked,
 * and for every locked item its price or the exact challenge that earns it. Gear is only a look.
 */
@Composable
fun WardrobeShop(profile: Profile) {
    val scope = rememberCoroutineScope()
    var trying by remember { mutableStateOf<GearItem?>(null) }
    var slotFilter by remember { mutableStateOf<GearSlot?>(null) }
    var rarityFilter by remember { mutableStateOf<Rarity?>(null) }
    var owned by remember { mutableStateOf(Owned.ALL) }
    var currency by remember { mutableStateOf<Currency?>(null) }
    var message by remember { mutableStateOf<Pair<String, Color>?>(null) }
    LaunchedEffect(message) { if (message != null) { delay(2500); message = null } }
    val deals = remember { Gear.dailyDeals(today()) }
    val featured = remember { FeaturedSkin.of(today(), com.spellcast.duel.remote.Remote.featuredSkinId()) }
    val gear = profile.gear
    val preview = trying?.let { gear.with(it) } ?: gear

    fun priceOf(item: GearItem): Int? {
        val shop = (ShopPrice.of(item) as? ShopPrice.Points)?.amount ?: return null
        return deals.firstOrNull { it.first == item }?.second?.let { minOf(it, shop) } ?: shop
    }

    fun coinPriceOf(item: GearItem): Int? = (ShopPrice.of(item) as? ShopPrice.Coins)?.amount

    fun buyWithCoins(item: GearItem) {
        scope.launch {
            message = when (AppGraph.repo.buyWithCoins(item)) {
                ProfileRepository.BuyResult.BOUGHT -> {
                    SoundEngine.play(Sfx.LEVEL_UP, 0.7f)
                    AppGraph.repo.setGear(item.slot, item.id)
                    trying = null
                    tr(R.string.coin_bought, item.hebrewName) to Palette.gold
                }
                ProfileRepository.BuyResult.NOT_ENOUGH -> tr(R.string.coin_not_enough) to Palette.red
                ProfileRepository.BuyResult.LOCKED -> null
            }
        }
    }

    /** Buys a set bundle or the discounted skin of the week, and puts it on. */
    fun buyBundle(items: List<GearItem>, price: Int, coins: Boolean, name: String, wear: () -> Unit) {
        scope.launch {
            message = when (AppGraph.repo.buyBundle(items, price, coins)) {
                ProfileRepository.BuyResult.BOUGHT -> {
                    SoundEngine.play(Sfx.LEVEL_UP, 0.7f)
                    wear()
                    trying = null
                    tr(R.string.coin_bought, name) to Palette.gold
                }
                ProfileRepository.BuyResult.NOT_ENOUGH -> (if (coins) tr(R.string.coin_not_enough) else tr(R.string.shopscreen_not_enough_magic_points)) to Palette.red
                ProfileRepository.BuyResult.LOCKED -> null
            }
        }
    }

    fun buy(item: GearItem) {
        val price = priceOf(item) ?: return
        scope.launch {
            message = when (AppGraph.repo.buyGear(item, price)) {
                ProfileRepository.BuyResult.BOUGHT -> {
                    SoundEngine.play(Sfx.LEVEL_UP, 0.6f)
                    AppGraph.repo.setGear(item.slot, item.id)
                    trying = null
                    tr(R.string.wshop_bought_x, item.hebrewName) to Palette.green
                }
                ProfileRepository.BuyResult.NOT_ENOUGH -> tr(R.string.shopscreen_not_enough_magic_points) to Palette.red
                ProfileRepository.BuyResult.LOCKED -> null
            }
        }
    }

    val list = Gear.all.filter { item ->
        (slotFilter == null || item.slot == slotFilter) &&
            (rarityFilter == null || item.rarity == rarityFilter) &&
            (currency == null || currencyOf(item) == currency) &&
            when (owned) {
                Owned.ALL -> true
                Owned.MINE -> profile.gearUnlocked(item)
                Owned.LOCKED -> !profile.gearUnlocked(item)
            }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp).testTag("wardrobeShop"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                tr(R.string.shopscreen_x_magic_points, pts(profile.magicPoints)),
                style = glowStyle(Palette.gold, 22), modifier = Modifier.fillMaxWidth().testTag("wardrobePoints"),
            )
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CoinChip(profile.goldCoins, Modifier.testTag("wardrobeCoins")) }
        }
        // The big preview, with what's tried on and how to get it.
        item {
            Panel(Modifier.fillMaxWidth(), border = trying?.let { Color(it.rarity.color) } ?: Palette.panelBorder) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val auraC = preview.fullSet?.let { Color(it.aura) } ?: Color(profile.glowColor)
                    Box(Modifier.size(250.dp).clip(RoundedCornerShape(125.dp)).background(Brush.radialGradient(listOf(auraC.copy(alpha = 0.28f), Color(0x00000000)))))
                    WizardPortrait(profile.robeColor, profile.glowColor, Modifier.size(270.dp).testTag("shopPreview"), preview, celebrate = celebrateFor(trying))
                    CosmeticOverlay(trying, profile.glowColor, Modifier.size(270.dp))
                }
                val t = trying
                if (t == null) {
                    Text(tr(R.string.wshop_tap_to_try), color = Palette.dim, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                } else {
                    val unlocked = profile.gearUnlocked(t)
                    Text(tr(R.string.wshop_trying_on) + ": " + t.hebrewName, style = glowStyle(Color(t.rarity.color), 20), modifier = Modifier.fillMaxWidth().testTag("tryingName"))
                    Text(rarityLabel(t.rarity), color = Color(t.rarity.color), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    if (t is Skin) Text(tr(R.string.wshop_skin_includes), color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    if (t.exclusive) Text("🏅 " + tr(R.string.wshop_exclusive), color = Palette.gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("exclusive"))
                    t.set?.let { set ->
                        Text(tr(R.string.wshop_set_x, set.hebrewName), color = Color(set.aura), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    VerticalSpace(6.dp)
                    val price = priceOf(t)
                    val coinPrice = coinPriceOf(t)
                    when {
                        unlocked -> MagicButton(
                            tr(R.string.wardrobescreen_wear), color = Palette.cyan, height = 52.dp, modifier = Modifier.testTag("wearTried"),
                        ) {
                            SoundEngine.play(Sfx.CLICK, 0.6f)
                            scope.launch { AppGraph.repo.setGear(t.slot, t.id) }
                            trying = null
                        }
                        price != null -> MagicButton(
                            tr(R.string.wshop_buy_x, pts(price)), color = Palette.gold, height = 56.dp,
                            enabled = profile.magicPoints >= price, modifier = Modifier.testTag("buyTried"),
                            sub = if (profile.magicPoints < price) tr(R.string.shopscreen_not_enough_magic_points) else null,
                        ) { buy(t) }
                        coinPrice != null -> MagicButton(
                            "💰 " + tr(R.string.gear_buy_with_coins, coinPrice), color = Palette.gold, height = 56.dp,
                            enabled = profile.goldCoins >= coinPrice, modifier = Modifier.testTag("buyTriedCoins"),
                            sub = if (profile.goldCoins < coinPrice) tr(R.string.coin_not_enough) else null,
                        ) { buyWithCoins(t) }
                        else -> Text(
                            tr(R.string.wshop_how_to_get, t.unlock.emoji + " " + t.unlock.hebrew), color = Palette.text, fontSize = 15.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("howToGet"),
                        )
                    }
                    VerticalSpace(4.dp)
                    Text(
                        tr(R.string.wshop_stop_trying), color = Palette.cyan, fontSize = 14.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clickable { trying = null }.padding(6.dp).testTag("stopTrying"),
                    )
                }
                VerticalSpace(4.dp)
                Text(
                    if (preview.fullSet != null) tr(R.string.wshop_set_complete) else tr(R.string.wshop_set_hint),
                    color = preview.fullSet?.let { Color(it.aura) } ?: Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Text(tr(R.string.wshop_cosmetic), color = Palette.dim.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        message?.let { (text, color) ->
            item { Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().testTag("wardrobeMessage"), textAlign = TextAlign.Center) }
        }
        // The skin of the week.
        item { FeaturedSkinPanel(profile, featured, trying == featured, onTry = { trying = featured }) { price, coins ->
            buyBundle(listOf(featured), price, coins, featured.hebrewName) { scope.launch { AppGraph.repo.setGear(GearSlot.SKIN, featured.id) } }
        } }
        // The daily deal.
        item {
            Panel(Modifier.fillMaxWidth().testTag("dailyDeal"), border = Palette.gold) {
                Text("🏷 " + tr(R.string.wshop_daily_deal), style = glowStyle(Palette.gold, 20), modifier = Modifier.fillMaxWidth())
                val hours = 24 - LocalDateTime.now().hour
                Text(tr(R.string.wshop_new_deals_in_x, ltr("$hours")), color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                VerticalSpace(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((item, price) in deals) {
                        val full = (item.unlock as GearUnlock.Shop).price
                        val have = profile.gearUnlocked(item)
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x66000000))
                                .border(if (trying == item) 2.dp else 1.dp, Color(item.rarity.color), RoundedCornerShape(14.dp))
                                .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); trying = item }
                                .padding(6.dp).testTag("deal_${item.key}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WizardPortrait(profile.robeColor, profile.glowColor, Modifier.size(80.dp), gear.with(item))
                            Text(item.hebrewName, color = Palette.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                            Text(rarityLabel(item.rarity), color = Color(item.rarity.color), fontSize = 10.sp, maxLines = 1)
                            if (have) {
                                Text(tr(R.string.wshop_owned), color = Palette.green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text(pts(full), maxLines = 1, softWrap = false, color = Palette.dim, fontSize = 11.sp, textDecoration = TextDecoration.LineThrough)
                                Text("🛒 " + pts(price), maxLines = 1, softWrap = false, color = Palette.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(tr(R.string.wshop_off_x, ltr("${100 - price * 100 / full}%")), color = Palette.red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        // Gold coin exclusives: outfit sets and legendary staffs sold for nothing else.
        item {
            Panel(Modifier.fillMaxWidth().testTag("coinShop"), border = Palette.gold) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    SpinningCoin(Modifier.size(30.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(R.string.coin_shop_title), style = glowStyle(Palette.gold, 20))
                }
                Text(tr(R.string.coin_shop_sub), color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 15.sp, modifier = Modifier.fillMaxWidth())
                VerticalSpace(8.dp)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (item in Gear.coinItems) {
                        val have = profile.gearUnlocked(item)
                        val rc = Color(item.rarity.color)
                        Column(
                            Modifier.width(104.dp).clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Palette.gold.copy(alpha = 0.16f), Color(0x88000000))))
                                .border(if (trying == item) 2.dp else 1.dp, if (trying == item) Palette.cyan else rc, RoundedCornerShape(14.dp))
                                .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); trying = item }
                                .padding(6.dp).testTag("coin_${item.key}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WizardPortrait(profile.robeColor, profile.glowColor, Modifier.size(84.dp), gear.with(item))
                            Text(item.hebrewName, color = Palette.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 2, lineHeight = 13.sp, textAlign = TextAlign.Center)
                            Text(rarityLabel(item.rarity), color = rc, fontSize = 10.sp, maxLines = 1)
                            if (have) Text(tr(R.string.wshop_owned), color = Palette.green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            else CoinPrice(coinPriceOf(item) ?: 0)
                        }
                    }
                }
            }
        }
        // Bundles: whole sets for less.
        item {
            Panel(Modifier.fillMaxWidth().testTag("bundles"), border = Palette.violet) {
                Text("🎁 " + tr(R.string.wshop_bundles), style = glowStyle(Palette.violet, 20), modifier = Modifier.fillMaxWidth())
                Text(tr(R.string.wshop_bundles_sub, ltr("${GearBundle.DISCOUNT}%")), color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                VerticalSpace(8.dp)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (b in GearBundle.all) {
                        val missing = b.missing(profile)
                        val price = b.price(profile)
                        val full = missing.sumOf { GearBundle.listPrice(it) }
                        val look = gear.with(b.set.hat).with(b.set.robe).with(b.set.staff)
                        val top = b.items.maxOf { it.rarity }
                        Column(
                            Modifier.width(132.dp).clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color(b.set.aura).copy(alpha = 0.2f), Color(0x88000000))))
                                .border(1.dp, rarityBrush(top), RoundedCornerShape(14.dp))
                                .padding(6.dp).testTag("bundle_${b.set.name}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WizardPortrait(profile.robeColor, profile.glowColor, Modifier.size(104.dp), look)
                            Text(b.set.hebrewName, color = Color(b.set.aura), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                            Text(rarityLabel(top), color = Color(top.color), fontSize = 10.sp, maxLines = 1)
                            if (missing.isEmpty()) {
                                Text(tr(R.string.wshop_owned), color = Palette.green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text(tr(R.string.wshop_bundle_pieces, ltr("${missing.size}")), color = Palette.dim, fontSize = 11.sp)
                                Text(if (b.coins) Num.full(full) else pts(full), color = Palette.dim, fontSize = 11.sp, textDecoration = TextDecoration.LineThrough)
                                val enough = if (b.coins) profile.goldCoins >= price else profile.magicPoints >= price
                                MagicButton(
                                    (if (b.coins) "💰 " else "🛒 ") + pts(price), color = Palette.gold, height = 40.dp, enabled = enough,
                                    modifier = Modifier.testTag("buyBundle_${b.set.name}"),
                                ) {
                                    buyBundle(b.items, price, b.coins, b.set.hebrewName) {
                                        scope.launch { for (piece in b.items) AppGraph.repo.setGear(piece.slot, piece.id) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // Filters.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterRow(tr(R.string.wshop_type), listOf<Pair<String, GearSlot?>>(tr(R.string.wshop_all) to null) + GearSlot.entries.map { "${it.emoji} ${it.hebrewName}" to it }, slotFilter, "fType") { slotFilter = it }
                FilterRow(tr(R.string.wshop_rarity), listOf<Pair<String, Rarity?>>(tr(R.string.wshop_all) to null) + Rarity.entries.map { it.hebrewName to it }, rarityFilter, "fRarity") { rarityFilter = it }
                FilterRow(
                    tr(R.string.wshop_price),
                    listOf<Pair<String, Currency?>>(
                        tr(R.string.wshop_all) to null, "💰 " + tr(R.string.wshop_cur_coins) to Currency.COINS,
                        "🛒 " + tr(R.string.wshop_cur_points) to Currency.POINTS, "🏅 " + tr(R.string.wshop_cur_earned) to Currency.EARNED,
                    ),
                    currency, "fCurrency",
                ) { currency = it }
                FilterRow(
                    tr(R.string.wshop_show),
                    listOf(tr(R.string.wshop_all) to Owned.ALL, tr(R.string.wshop_owned) to Owned.MINE, tr(R.string.wshop_locked) to Owned.LOCKED),
                    owned, "fOwned",
                ) { owned = it ?: Owned.ALL }
            }
        }
        if (list.isEmpty()) item {
            Text(tr(R.string.wshop_nothing), color = Palette.dim, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(16.dp))
        }
        items(list.chunked(3), key = { row -> row.joinToString { it.key } }) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (item in row) {
                    ShopGearCard(profile, item, gear, priceOf(item), worn = gear.with(item) == gear, tried = trying == item, Modifier.weight(1f)) {
                        SoundEngine.play(Sfx.CLICK, 0.5f)
                        trying = if (trying == item) null else item
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        item { VerticalSpace(24.dp) }
    }
}

@Composable
private fun <T> FilterRow(label: String, options: List<Pair<String, T>>, selected: T, tag: String, onPick: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = Palette.dim, fontSize = 12.sp, modifier = Modifier.padding(end = 2.dp))
        for ((i, o) in options.withIndex()) {
            val sel = o.second == selected
            Text(
                o.first, color = if (sel) Palette.text else Palette.dim, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    .tabFrame(sel, Palette.violet, 12.dp)
                    .clickable { SoundEngine.play(Sfx.CLICK, 0.4f); onPick(o.second) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("${tag}_$i"),
            )
        }
    }
}

@Composable
private fun ShopGearCard(profile: Profile, item: GearItem, gear: Gear, price: Int?, worn: Boolean, tried: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val unlocked = profile.gearUnlocked(item)
    val rc = Color(item.rarity.color)
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(rc.copy(alpha = if (unlocked) 0.18f else 0.08f), Color(0x66000000))))
            .border(
                if (tried || worn) 2.dp else 1.dp,
                if (tried) SolidColor(Palette.cyan) else if (worn) SolidColor(Palette.gold) else rarityBrush(item.rarity, 0.7f),
                RoundedCornerShape(16.dp),
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }
            .padding(5.dp)
            .testTag("shopGear_${item.key}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            WizardPortrait(profile.robeColor, profile.glowColor, Modifier.size(86.dp).alpha(if (unlocked) 1f else 0.55f), gear.with(item), celebrate = if (item is Victory) CELEBRATE_ALWAYS else 0)
            val coinPrice = (ShopPrice.of(item) as? ShopPrice.Coins)?.amount
            if (!unlocked) Text(if (price != null) "🛒" else if (coinPrice != null) "💰" else "🏅", fontSize = 16.sp, modifier = Modifier.align(Alignment.BottomEnd))
        }
        Text(item.hebrewName, color = if (unlocked) Palette.text else Palette.dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
        Text(rarityLabel(item.rarity), color = rc, fontSize = 10.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        val coins = (ShopPrice.of(item) as? ShopPrice.Coins)?.amount
        if (!unlocked && !worn && coins != null) CoinPrice(coins, fontSize = 11) else Text(
            when {
                worn -> tr(R.string.wardrobescreen_worn)
                unlocked -> tr(R.string.wshop_owned)
                price != null -> "🛒 " + pts(price)
                else -> item.unlock.emoji + " " + item.unlock.hebrew
            },
            color = when { worn -> Palette.gold; unlocked -> Palette.green; price != null -> Palette.gold; else -> Palette.dim },
            fontSize = 10.sp, textAlign = TextAlign.Center, lineHeight = 12.sp, maxLines = 3,
        )
    }
}

/** The skin of the week: a big look at it, its discount, and buy or try it. */
@Composable
private fun FeaturedSkinPanel(profile: Profile, skin: Skin, tried: Boolean, onTry: () -> Unit, onBuy: (price: Int, coins: Boolean) -> Unit) {
    val have = profile.gearUnlocked(skin)
    val full = GearBundle.listPrice(skin)
    val price = FeaturedSkin.price(skin)
    val coins = ShopPrice.of(skin) is ShopPrice.Coins
    Panel(Modifier.fillMaxWidth().testTag("featuredSkin"), border = Color(skin.rarity.color)) {
        Text("👑 " + tr(R.string.wshop_featured), style = glowStyle(Color(skin.rarity.color), 22), modifier = Modifier.fillMaxWidth())
        Text(tr(R.string.wshop_featured_ends, ltr("${FeaturedSkin.daysLeft(today())}")), color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(150.dp).clip(RoundedCornerShape(20.dp)).border(2.dp, rarityBrush(skin.rarity), RoundedCornerShape(20.dp))
                    .background(Brush.radialGradient(listOf(Color(skin.aura.c1).copy(alpha = 0.3f), Color(0x00000000))))
                    .clickable { SoundEngine.play(Sfx.CLICK, 0.5f); onTry() },
                contentAlignment = Alignment.Center,
            ) {
                WizardPortrait(profile.robeColor, profile.glowColor, Modifier.size(146.dp), Gear.DEFAULT.with(skin), celebrate = CELEBRATE_SOMETIMES)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(skin.hebrewName, style = glowStyle(Color(skin.rarity.color), 19), modifier = Modifier.fillMaxWidth())
                Text(rarityLabel(skin.rarity), color = Color(skin.rarity.color), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(tr(R.string.wshop_skin_includes), color = Palette.dim, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 13.sp)
                VerticalSpace(6.dp)
                if (have) {
                    Text(tr(R.string.wshop_owned), color = Palette.green, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text(pts(full), maxLines = 1, softWrap = false, color = Palette.dim, fontSize = 12.sp, textDecoration = TextDecoration.LineThrough)
                    Text(tr(R.string.wshop_off_x, ltr("${FeaturedSkin.DISCOUNT}%")), color = Palette.red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    val enough = if (coins) profile.goldCoins >= price else profile.magicPoints >= price
                    MagicButton(
                        (if (coins) "💰 " else "🛒 ") + pts(price), color = Palette.gold, height = 46.dp, enabled = enough,
                        modifier = Modifier.testTag("buyFeatured"),
                    ) { onBuy(price, coins) }
                }
                if (!tried) Text(
                    tr(R.string.wshop_try_on), color = Palette.cyan, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { SoundEngine.play(Sfx.CLICK, 0.5f); onTry() }.padding(6.dp).testTag("tryFeatured"),
                )
            }
        }
    }
}
