package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr

/**
 * The skins beyond hats, robes and staffs: auras around the wizard, effects that trail every
 * spell, victory animations, spell color themes and complete character skins. Like the rest of
 * the wardrobe they are purely cosmetic. Ids are save and network values: never reuse one.
 */
enum class Aura(
    override val id: Int, private val nameRes: Int, override val unlock: GearUnlock, override val rarity: Rarity,
    val c1: Int, val c2: Int,
) : GearItem {
    NONE(0, R.string.cos_aura_none, GearUnlock.Free, Rarity.COMMON, 0, 0),
    EMBERS(1, R.string.cos_aura_embers, GearUnlock.Shop(GearPrices.COMMON), Rarity.COMMON, 0xFFFF7A2A.toInt(), 0xFFFFD060.toInt()),
    FROST(2, R.string.cos_aura_frost, GearUnlock.Shop(GearPrices.COMMON), Rarity.COMMON, 0xFF9FE8FF.toInt(), 0xFFFFFFFF.toInt()),
    SPARKS(3, R.string.cos_aura_sparks, GearUnlock.Shop(GearPrices.RARE), Rarity.RARE, 0xFFBFE4FF.toInt(), 0xFF6AB8FF.toInt()),
    PETALS(4, R.string.cos_aura_petals, GearUnlock.Coins(500), Rarity.RARE, 0xFFFFA8D0.toInt(), 0xFFFFE6F0.toInt()),
    RUNES(5, R.string.cos_aura_runes, GearUnlock.Coins(900), Rarity.EPIC, 0xFFB46CFF.toInt(), 0xFFFFD27A.toInt()),
    STARFIELD(6, R.string.cos_aura_starfield, GearUnlock.Shop(GearPrices.EPIC), Rarity.EPIC, 0xFFFFF4B0.toInt(), 0xFF8A9CFF.toInt()),
    SHADOW(7, R.string.cos_aura_shadow, GearUnlock.BossWin(Boss.SHADOW_LORD), Rarity.EPIC, 0xFF8A5CC8.toInt(), 0xFF1A0A2A.toInt()),
    HALO(8, R.string.cos_aura_halo, GearUnlock.Coins(1800), Rarity.LEGENDARY, 0xFFFFE08A.toInt(), 0xFFFFFFFF.toInt()),
    PHOENIX(9, R.string.cos_aura_phoenix, GearUnlock.Feat(GearFeat.HARD_FULL), Rarity.LEGENDARY, 0xFFFF8A20.toInt(), 0xFFFFF0A0.toInt()),
    PRISM(10, R.string.cos_aura_prism, GearUnlock.Coins(4000), Rarity.MYTHIC, 0xFFFF6AD5.toInt(), 0xFF6AF0FF.toInt()),
    VOID(11, R.string.cos_aura_void, GearUnlock.Feat(GearFeat.MEGA_SLAYER), Rarity.MYTHIC, 0xFF6A2AFF.toInt(), 0xFF05010C.toInt()),
    ;

    override val hebrewName: String get() = tr(nameRes)
    override val slot get() = GearSlot.AURA
    override val set: GearSet? get() = null

    companion object {
        fun byId(id: Int): Aura = entries.firstOrNull { it.id == id } ?: NONE
    }
}

/** An effect that follows every spell this wizard casts. */
enum class Trail(
    override val id: Int, private val nameRes: Int, override val unlock: GearUnlock, override val rarity: Rarity,
    val c1: Int, val c2: Int,
) : GearItem {
    NONE(0, R.string.cos_trail_none, GearUnlock.Free, Rarity.COMMON, 0, 0),
    SPARKLE(1, R.string.cos_trail_sparkle, GearUnlock.Shop(GearPrices.COMMON), Rarity.COMMON, 0xFFFFF4C0.toInt(), 0xFFFFFFFF.toInt()),
    BUBBLES(2, R.string.cos_trail_bubbles, GearUnlock.Shop(GearPrices.COMMON), Rarity.COMMON, 0xFF8AD8FF.toInt(), 0xFFFFFFFF.toInt()),
    COMET(3, R.string.cos_trail_comet, GearUnlock.Shop(GearPrices.RARE), Rarity.RARE, 0xFFBFE0FF.toInt(), 0xFFFFFFFF.toInt()),
    RIBBON(4, R.string.cos_trail_ribbon, GearUnlock.Coins(600), Rarity.RARE, 0xFFFF8AD8.toInt(), 0xFF8AD8FF.toInt()),
    PETALS(5, R.string.cos_trail_petals, GearUnlock.Coins(700), Rarity.RARE, 0xFFFFA8D0.toInt(), 0xFFFFFFFF.toInt()),
    RUNES(6, R.string.cos_trail_runes, GearUnlock.Coins(1200), Rarity.EPIC, 0xFFD08CFF.toInt(), 0xFFFFD27A.toInt()),
    LIGHTNING(7, R.string.cos_trail_lightning, GearUnlock.SurvivalWave(30), Rarity.EPIC, 0xFFBFE8FF.toInt(), 0xFFFFFFFF.toInt()),
    STARDUST(8, R.string.cos_trail_stardust, GearUnlock.Coins(2000), Rarity.LEGENDARY, 0xFFFFE08A.toInt(), 0xFFBFD8FF.toInt()),
    RAINBOW(9, R.string.cos_trail_rainbow, GearUnlock.Coins(3500), Rarity.MYTHIC, 0xFFFF5A5A.toInt(), 0xFF5AFFC8.toInt()),
    ;

    override val hebrewName: String get() = tr(nameRes)
    override val slot get() = GearSlot.TRAIL
    override val set: GearSet? get() = null

    companion object {
        fun byId(id: Int): Trail = entries.firstOrNull { it.id == id } ?: NONE
    }
}

/** What the wizard does on a win (seen by the other players). */
enum class Victory(
    override val id: Int, private val nameRes: Int, override val unlock: GearUnlock, override val rarity: Rarity,
    val c1: Int, val c2: Int,
) : GearItem {
    NONE(0, R.string.cos_victory_none, GearUnlock.Free, Rarity.COMMON, 0xFFFFE08A.toInt(), 0xFFFFFFFF.toInt()),
    SPIN(1, R.string.cos_victory_spin, GearUnlock.Shop(GearPrices.COMMON), Rarity.COMMON, 0xFFFFE08A.toInt(), 0xFFFFFFFF.toInt()),
    FIREWORKS(2, R.string.cos_victory_fireworks, GearUnlock.Coins(600), Rarity.RARE, 0xFFFF5A8A.toInt(), 0xFF5AD8FF.toInt()),
    LEVITATE(3, R.string.cos_victory_levitate, GearUnlock.Shop(GearPrices.RARE), Rarity.RARE, 0xFFB46CFF.toInt(), 0xFFFFFFFF.toInt()),
    STAR_RAIN(4, R.string.cos_victory_star_rain, GearUnlock.Coins(1500), Rarity.EPIC, 0xFFFFF4B0.toInt(), 0xFFFFD050.toInt()),
    PHOENIX(5, R.string.cos_victory_phoenix, GearUnlock.Streak(60), Rarity.LEGENDARY, 0xFFFF8A20.toInt(), 0xFFFFF0A0.toInt()),
    THRONE(6, R.string.cos_victory_throne, GearUnlock.Coins(5000), Rarity.MYTHIC, 0xFFFFD050.toInt(), 0xFFFF6AD5.toInt()),
    ;

    override val hebrewName: String get() = tr(nameRes)
    override val slot get() = GearSlot.VICTORY
    override val set: GearSet? get() = null

    companion object {
        fun byId(id: Int): Victory = entries.firstOrNull { it.id == id } ?: NONE
    }
}

/**
 * A color theme for every spell at once. The player's own colors for single spells (the spell
 * colors screen) still win over the theme.
 */
enum class SpellTheme(
    override val id: Int, private val nameRes: Int, override val unlock: GearUnlock, override val rarity: Rarity,
    /** Hue range of the theme (degrees) and its saturation; or a special [effect]. */
    val hue0: Float, val hue1: Float, val sat: Float,
    val effect: ColorEffect = ColorEffect.NONE,
) : GearItem {
    NONE(0, R.string.cos_theme_none, GearUnlock.Free, Rarity.COMMON, 0f, 0f, 0f),
    INFERNO(1, R.string.cos_theme_inferno, GearUnlock.Shop(GearPrices.COMMON), Rarity.COMMON, 0f, 45f, 0.9f),
    GLACIER(2, R.string.cos_theme_glacier, GearUnlock.Shop(GearPrices.COMMON), Rarity.COMMON, 180f, 225f, 0.6f),
    VERDANT(3, R.string.cos_theme_verdant, GearUnlock.Shop(GearPrices.RARE), Rarity.RARE, 80f, 160f, 0.75f),
    ROYAL(4, R.string.cos_theme_royal, GearUnlock.Coins(800), Rarity.EPIC, 38f, 52f, 0.8f),
    ABYSS(5, R.string.cos_theme_abyss, GearUnlock.Coins(800), Rarity.EPIC, 255f, 290f, 0.8f),
    NEON(6, R.string.cos_theme_neon, GearUnlock.Coins(1500), Rarity.LEGENDARY, 290f, 340f, 1f),
    PRISMATIC(7, R.string.cos_theme_prismatic, GearUnlock.Coins(3000), Rarity.MYTHIC, 0f, 360f, 0.85f, ColorEffect.RAINBOW),
    ;

    override val hebrewName: String get() = tr(nameRes)
    override val slot get() = GearSlot.THEME
    override val set: GearSet? get() = null

    /** The look this theme gives [s]: a color from the theme's hue range (spread by spell), or its effect. */
    fun lookOf(s: Spell): SpellLook? {
        if (this == NONE) return null
        if (effect != ColorEffect.NONE) return SpellLook(effect = effect)
        val k = ((s.ordinal * 0.618f) % 1f)
        val hue = hue0 + (hue1 - hue0) * k
        return SpellLook(color = SpellColors.hsv(hue, sat, 1f))
    }

    /** The palette for every spell; the player's own [custom] looks are kept on top. */
    fun under(custom: SpellPalette): SpellPalette {
        if (this == NONE) return custom
        val m = HashMap<Spell, SpellLook>()
        for (s in Spell.entries) lookOf(s)?.let { m[s] = it }
        for ((s, l) in custom.looks) if (!l.isDefault) m[s] = l
        return SpellPalette(m)
    }

    companion object {
        fun byId(id: Int): SpellTheme = entries.firstOrNull { it.id == id } ?: NONE
    }
}

/**
 * A complete character skin: a matching hat, robe and staff with an aura, a spell trail and a
 * victory animation, put on with one tap. Owning a skin owns every bought piece in it.
 */
enum class Skin(
    override val id: Int, private val nameRes: Int, override val unlock: GearUnlock, override val rarity: Rarity,
    val hat: Hat, val robe: RobeStyle, val staff: Staff, val aura: Aura, val trail: Trail, val victory: Victory,
) : GearItem {
    SAKURA_MYSTIC(1, R.string.cos_skin_sakura, GearUnlock.Coins(2400), Rarity.EPIC, Hat.SAKURA, RobeStyle.SAKURA, Staff.SAKURA, Aura.PETALS, Trail.PETALS, Victory.FIREWORKS),
    CLOCKWORK_ARTIFICER(2, R.string.cos_skin_clockwork, GearUnlock.Coins(4200), Rarity.LEGENDARY, Hat.CLOCKWORK, RobeStyle.CLOCKWORK, Staff.CLOCKWORK, Aura.RUNES, Trail.SPARKLE, Victory.SPIN),
    CELESTIAL_SAGE(3, R.string.cos_skin_celestial, GearUnlock.Coins(9000), Rarity.MYTHIC, Hat.CELESTIAL, RobeStyle.CELESTIAL, Staff.CELESTIAL, Aura.PRISM, Trail.STARDUST, Victory.THRONE),
    ABYSS_SOVEREIGN(4, R.string.cos_skin_abyss, GearUnlock.Feat(GearFeat.MEGA_SLAYER), Rarity.MYTHIC, Hat.ABYSS, RobeStyle.ABYSS, Staff.ABYSS, Aura.VOID, Trail.RUNES, Victory.LEVITATE),
    STORMCALLER(5, R.string.cos_skin_storm, GearUnlock.Shop(5200), Rarity.EPIC, Hat.STORM_HOOD, RobeStyle.STORM, Staff.STORM, Aura.SPARKS, Trail.COMET, Victory.LEVITATE),
    MOONWEAVER(6, R.string.cos_skin_moon, GearUnlock.Shop(6400), Rarity.EPIC, Hat.MOON_CIRCLET, RobeStyle.MOON, Staff.MOON, Aura.STARFIELD, Trail.SPARKLE, Victory.STAR_RAIN),
    SUN_KING(7, R.string.cos_skin_sun, GearUnlock.Coins(4800), Rarity.LEGENDARY, Hat.SUN_CROWN, RobeStyle.SUN, Staff.SUN, Aura.HALO, Trail.STARDUST, Victory.FIREWORKS),
    ;

    override val hebrewName: String get() = tr(nameRes)
    override val slot get() = GearSlot.SKIN
    override val set: GearSet? get() = hat.set

    /** Every piece of this skin. */
    val pieces: List<GearItem> get() = listOf(hat, robe, staff, aura, trail, victory)

    /** The outfit this skin puts on (the spell theme stays the player's choice). */
    fun gear(theme: SpellTheme = SpellTheme.NONE) = Gear(hat, robe, staff, aura, trail, victory, theme)

    companion object {
        fun byId(id: Int): Skin? = entries.firstOrNull { it.id == id }
    }
}

/** What an item costs in the shop: magic points, gold coins, or nothing (earned only, or free). */
sealed class ShopPrice {
    data class Points(val amount: Int) : ShopPrice()
    data class Coins(val amount: Int) : ShopPrice()

    companion object {
        fun of(item: GearItem): ShopPrice? = when (val u = item.unlock) {
            // A shop sale (remote config) lowers every sold item.
            is GearUnlock.Shop -> Points(com.spellcast.duel.remote.Remote.sale(u.price))
            is GearUnlock.Coins -> Coins(com.spellcast.duel.remote.Remote.sale(u.price))
            else -> null
        }
    }
}

/** Earned only: never sold (mega bosses, achievements, challenges). */
val GearItem.exclusive: Boolean get() = unlock != GearUnlock.Free && ShopPrice.of(this) == null

/**
 * A matching set sold as one: the pieces still missing, [DISCOUNT] percent cheaper than one by
 * one. Only sets whose three pieces are all sold in the same currency are bundles.
 */
data class GearBundle(val set: GearSet, val items: List<GearItem>, val coins: Boolean) {
    fun missing(p: GearProgress): List<GearItem> = items.filter { !Gear.unlocked(it, p) }

    /** The price of what is still missing (0 once the whole set is owned). */
    fun price(p: GearProgress): Int = missing(p).sumOf { listPrice(it) } * (100 - DISCOUNT) / 100

    companion object {
        const val DISCOUNT = 20

        fun listPrice(item: GearItem): Int = when (val pr = ShopPrice.of(item)) {
            is ShopPrice.Points -> pr.amount
            is ShopPrice.Coins -> pr.amount
            null -> 0
        }

        val all: List<GearBundle> by lazy {
            GearSet.entries.mapNotNull { set ->
                val items = listOf(set.hat, set.robe, set.staff)
                when {
                    items.all { it.unlock is GearUnlock.Coins } -> GearBundle(set, items, coins = true)
                    items.all { it.unlock is GearUnlock.Shop } -> GearBundle(set, items, coins = false)
                    else -> null
                }
            }
        }
    }
}

/**
 * The skin of the week: one skin that is sold, [DISCOUNT] percent off, the same for everyone all
 * week (weeks start on Sunday) and changing every week. A remote setting may pick it instead.
 */
object FeaturedSkin {
    const val DISCOUNT = 25

    /** Week number of an epoch day (epoch day 0 was a Thursday, so +4 starts weeks on Sunday). */
    fun week(day: Long): Long = Math.floorDiv(day + 4, 7L)

    /** Days left until the next skin (1..7). */
    fun daysLeft(day: Long): Int = (7 - Math.floorMod(day + 4, 7L)).toInt()

    val forSale: List<Skin> get() = Skin.entries.filter { ShopPrice.of(it) != null }

    fun of(day: Long, override: Int? = null): Skin {
        override?.let { id -> forSale.firstOrNull { it.id == id }?.let { return it } }
        val list = forSale
        return list[Math.floorMod(week(day), list.size.toLong()).toInt()]
    }

    fun price(s: Skin): Int = GearBundle.listPrice(s) * (100 - DISCOUNT) / 100
}
