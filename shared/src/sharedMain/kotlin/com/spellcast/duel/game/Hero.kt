package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr

/**
 * One color set of a [Hero]: every hero has three, the first free with the hero.
 * [main] is the outfit, [accent] its trim, [hair] hair / fur / feathers, [skin] the face and hands,
 * [eye] the irises, [glow] its magic.
 */
data class HeroPalette(
    val nameRes: Int, val main: Int, val accent: Int, val hair: Int, val skin: Int, val eye: Int, val glow: Int,
    val unlock: GearUnlock = GearUnlock.Free,
) {
    val name: String get() = tr(nameRes)
}

/** How a hero's free hand shapes a spell while casting. */
enum class CastStyle { SPARKS, RUNES, FLAME, FROST, STARS, PETALS, LIGHTNING, VOID, GEARS, LIGHT, BUBBLES, SAND }

/**
 * A playable character: a body of its own (drawn by [com.spellcast.duel.fx.HeroArt]), a story, three
 * color sets and its own spell trail. Purely cosmetic. [id] is its save and network value, so ids
 * never change; [CLASSIC] is the original wizard, worn by everyone who hasn't picked another.
 * [fits] lists the gear slots drawn on this body (hats and staffs); other outfit pieces stay hidden.
 */
enum class Hero(
    val id: Int, private val nameRes: Int, private val storyRes: Int, val rarity: Rarity, val unlock: GearUnlock,
    val castStyle: CastStyle, val trail: Trail, val fits: Set<GearSlot>, val floats: Boolean, val palettes: List<HeroPalette>,
) {
    CLASSIC(
        0, R.string.hero_classic, R.string.hero_classic_story, Rarity.COMMON, GearUnlock.Free, CastStyle.SPARKS, Trail.NONE,
        GearSlot.entries.toSet(), false, listOf(HeroPalette(R.string.hero_v_original, 0xFF5B2A9E.toInt(), 0xFFC89A3A.toInt(), 0xFF4A2E1A.toInt(), 0xFFE9C29C.toInt(), 0xFF3A6AB0.toInt(), 0xFF7FF3FF.toInt())),
    ),
    YOUNG_MAGE(
        1, R.string.hero_young_mage, R.string.hero_young_mage_story, Rarity.COMMON, GearUnlock.Free, CastStyle.SPARKS, Trail.SPARKLE,
        setOf(GearSlot.HAT, GearSlot.STAFF), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF3A5AC8.toInt(), 0xFFF2C24A.toInt(), 0xFF8A4A22.toInt(), 0xFFF6D2B4.toInt(), 0xFF3A8AE0.toInt(), 0xFF7FD8FF.toInt()),
            HeroPalette(R.string.hero_v_ember, 0xFFC0402A.toInt(), 0xFFFFD27A.toInt(), 0xFF2A1A12.toInt(), 0xFFE2B08A.toInt(), 0xFFD06A2A.toInt(), 0xFFFFA040.toInt(), GearUnlock.Coins(300)),
            HeroPalette(R.string.hero_v_verdant, 0xFF2A8A5A.toInt(), 0xFFE8E0B0.toInt(), 0xFFE8C060.toInt(), 0xFFF6D8C0.toInt(), 0xFF2AA070.toInt(), 0xFF8AFFB0.toInt(), GearUnlock.Level(12)),
        ),
    ),
    ELF_SORCERESS(
        2, R.string.hero_elf, R.string.hero_elf_story, Rarity.RARE, GearUnlock.Coins(900), CastStyle.PETALS, Trail.PETALS,
        setOf(GearSlot.STAFF), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF2E8A62.toInt(), 0xFFE8D48A.toInt(), 0xFFF4E2A8.toInt(), 0xFFF8DCC8.toInt(), 0xFF3ABF8A.toInt(), 0xFF9CFFB8.toInt()),
            HeroPalette(R.string.hero_v_moonlit, 0xFF3A4A9A.toInt(), 0xFFC8D4FF.toInt(), 0xFFE8EEFF.toInt(), 0xFFEAD8E8.toInt(), 0xFF8A9AFF.toInt(), 0xFFB8C8FF.toInt(), GearUnlock.Coins(450)),
            HeroPalette(R.string.hero_v_autumn, 0xFFA8481E.toInt(), 0xFFF2B040.toInt(), 0xFFC0502A.toInt(), 0xFFF2CCAA.toInt(), 0xFFD88A2A.toInt(), 0xFFFFC060.toInt(), GearUnlock.Shop(2200)),
        ),
    ),
    DWARF_RUNESMITH(
        3, R.string.hero_dwarf, R.string.hero_dwarf_story, Rarity.RARE, GearUnlock.Shop(3500), CastStyle.RUNES, Trail.RUNES,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF6A4A2A.toInt(), 0xFFB8862E.toInt(), 0xFFC4602A.toInt(), 0xFFE8B490.toInt(), 0xFF3A7AA8.toInt(), 0xFF6AD8FF.toInt()),
            HeroPalette(R.string.hero_v_iron, 0xFF4A505E.toInt(), 0xFFC8CCD8.toInt(), 0xFF2A2A30.toInt(), 0xFFD8A888.toInt(), 0xFF5A6A80.toInt(), 0xFFFF9A3A.toInt(), GearUnlock.Coins(450)),
            HeroPalette(R.string.hero_v_gilded, 0xFF7A2A2A.toInt(), 0xFFFFD25A.toInt(), 0xFFF0F0F0.toInt(), 0xFFE8B490.toInt(), 0xFF8A3A2A.toInt(), 0xFFFFE07A.toInt(), GearUnlock.ThreeStars(20)),
        ),
    ),
    FOX_SPIRIT(
        4, R.string.hero_fox, R.string.hero_fox_story, Rarity.EPIC, GearUnlock.Coins(2200), CastStyle.FLAME, Trail.COMET,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFF2F0F4.toInt(), 0xFFD0303A.toInt(), 0xFFF08A2A.toInt(), 0xFFFFF4EA.toInt(), 0xFFE8A020.toInt(), 0xFF7AD8FF.toInt()),
            HeroPalette(R.string.hero_v_frost, 0xFFE0ECFF.toInt(), 0xFF3A6AD0.toInt(), 0xFFE8F2FF.toInt(), 0xFFFFFFFF.toInt(), 0xFF5AA8FF.toInt(), 0xFFB0E8FF.toInt(), GearUnlock.Coins(700)),
            HeroPalette(R.string.hero_v_shadow, 0xFF2A2236.toInt(), 0xFFB040E0.toInt(), 0xFF3A3048.toInt(), 0xFFD8CCE8.toInt(), 0xFFC060FF.toInt(), 0xFFD070FF.toInt(), GearUnlock.Streak(10)),
        ),
    ),
    DRAGON_KIN(
        5, R.string.hero_dragon, R.string.hero_dragon_story, Rarity.EPIC, GearUnlock.ChapterDone(Chapter.ELEMENTS), CastStyle.FLAME, Trail.COMET,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF2E9A58.toInt(), 0xFFF2C24A.toInt(), 0xFFE06A2A.toInt(), 0xFF5AC07A.toInt(), 0xFFFFC23A.toInt(), 0xFFFF8A3A.toInt()),
            HeroPalette(R.string.hero_v_ember, 0xFFB8302A.toInt(), 0xFFFFD07A.toInt(), 0xFF3A1A1A.toInt(), 0xFFE0603A.toInt(), 0xFFFFE04A.toInt(), 0xFFFF5A2A.toInt(), GearUnlock.Coins(700)),
            HeroPalette(R.string.hero_v_frost, 0xFF3A7AC8.toInt(), 0xFFE8F4FF.toInt(), 0xFF2A4A9A.toInt(), 0xFF7AB0F0.toInt(), 0xFFB0F0FF.toInt(), 0xFF8AE0FF.toInt(), GearUnlock.Shop(4000)),
        ),
    ),
    ROYAL_LICH(
        6, R.string.hero_lich, R.string.hero_lich_story, Rarity.LEGENDARY, GearUnlock.Coins(5200), CastStyle.VOID, Trail.RUNES,
        setOf(GearSlot.STAFF), true, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF3A2A5A.toInt(), 0xFFE8C04A.toInt(), 0xFF6AFFC8.toInt(), 0xFFE8E2D0.toInt(), 0xFF5AFFB0.toInt(), 0xFF5AFFB0.toInt()),
            HeroPalette(R.string.hero_v_blood, 0xFF4A1218.toInt(), 0xFFD8C8A0.toInt(), 0xFFFF4A5A.toInt(), 0xFFD8CCC0.toInt(), 0xFFFF3A4A.toInt(), 0xFFFF5A6A.toInt(), GearUnlock.Coins(1200)),
            HeroPalette(R.string.hero_v_frost, 0xFF1E3A5A.toInt(), 0xFFB8E0FF.toInt(), 0xFF8AE8FF.toInt(), 0xFFE0ECF4.toInt(), 0xFF8AE8FF.toInt(), 0xFF8AE8FF.toInt(), GearUnlock.Feat(GearFeat.HARD_FULL)),
        ),
    ),
    STAR_FAIRY(
        7, R.string.hero_fairy, R.string.hero_fairy_story, Rarity.RARE, GearUnlock.ThreeStars(10), CastStyle.STARS, Trail.STARDUST,
        setOf(GearSlot.STAFF), true, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFFF8AC8.toInt(), 0xFFFFE27A.toInt(), 0xFFFFD0E8.toInt(), 0xFFFFE2D4.toInt(), 0xFFB05AE0.toInt(), 0xFFFFE27A.toInt()),
            HeroPalette(R.string.hero_v_moonlit, 0xFF8A9AFF.toInt(), 0xFFE8F0FF.toInt(), 0xFFB8C8FF.toInt(), 0xFFF0E4F4.toInt(), 0xFF5A6AE0.toInt(), 0xFFC8D8FF.toInt(), GearUnlock.Coins(450)),
            HeroPalette(R.string.hero_v_verdant, 0xFF6ADA8A.toInt(), 0xFFFFF0A0.toInt(), 0xFF9AE8A8.toInt(), 0xFFFFE8D4.toInt(), 0xFF2A9A5A.toInt(), 0xFFC8FF8A.toInt(), GearUnlock.Shop(2200)),
        ),
    ),
    RUNE_GOLEM(
        8, R.string.hero_golem, R.string.hero_golem_story, Rarity.EPIC, GearUnlock.Shop(9000), CastStyle.RUNES, Trail.RUNES,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF8A8478.toInt(), 0xFF5A9A5A.toInt(), 0xFF6A8A4A.toInt(), 0xFF9A9488.toInt(), 0xFF5AE8FF.toInt(), 0xFF5AE8FF.toInt()),
            HeroPalette(R.string.hero_v_ember, 0xFF4A3A3A.toInt(), 0xFF2A2020.toInt(), 0xFF3A2A2A.toInt(), 0xFF5A4848.toInt(), 0xFFFF8A2A.toInt(), 0xFFFF7A2A.toInt(), GearUnlock.Coins(700)),
            HeroPalette(R.string.hero_v_crystal, 0xFFB8C8E8.toInt(), 0xFF8A6AC8.toInt(), 0xFFD8B8FF.toInt(), 0xFFD0DCF0.toInt(), 0xFFD070FF.toInt(), 0xFFE08AFF.toInt(), GearUnlock.SurvivalWave(40)),
        ),
    ),
    NINJA_MAGE(
        9, R.string.hero_ninja, R.string.hero_ninja_story, Rarity.RARE, GearUnlock.Coins(1200), CastStyle.LIGHTNING, Trail.COMET,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF262A3A.toInt(), 0xFFD0303A.toInt(), 0xFF141418.toInt(), 0xFFF0CCAA.toInt(), 0xFF4A9AE8.toInt(), 0xFF7AC8FF.toInt()),
            HeroPalette(R.string.hero_v_rose, 0xFFE8E4F0.toInt(), 0xFFE04A8A.toInt(), 0xFFF2D8E0.toInt(), 0xFFF4D4C0.toInt(), 0xFFE04A8A.toInt(), 0xFFFF8AC8.toInt(), GearUnlock.Coins(450)),
            HeroPalette(R.string.hero_v_verdant, 0xFF1E4A30.toInt(), 0xFFE8C04A.toInt(), 0xFF101810.toInt(), 0xFFE2BC98.toInt(), 0xFF5AD87A.toInt(), 0xFF8AFF9A.toInt(), GearUnlock.Streak(7)),
        ),
    ),
    MOON_WITCH(
        10, R.string.hero_moon_witch, R.string.hero_moon_witch_story, Rarity.EPIC, GearUnlock.Streak(14), CastStyle.STARS, Trail.STARDUST,
        setOf(GearSlot.STAFF), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF2A2458.toInt(), 0xFFE8E0FF.toInt(), 0xFFC8D0F0.toInt(), 0xFFF4DCD8.toInt(), 0xFF8A7AFF.toInt(), 0xFFC8C0FF.toInt()),
            HeroPalette(R.string.hero_v_blood, 0xFF3A1024.toInt(), 0xFFFFC0D0.toInt(), 0xFF2A1218.toInt(), 0xFFF0D0C8.toInt(), 0xFFFF5A8A.toInt(), 0xFFFF8AB0.toInt(), GearUnlock.Coins(700)),
            HeroPalette(R.string.hero_v_gilded, 0xFF1E2A48.toInt(), 0xFFFFD86A.toInt(), 0xFFFFE8A8.toInt(), 0xFFF4DCC8.toInt(), 0xFFFFC23A.toInt(), 0xFFFFE08A.toInt(), GearUnlock.Shop(4000)),
        ),
    ),
    LIGHT_KNIGHT(
        11, R.string.hero_knight, R.string.hero_knight_story, Rarity.LEGENDARY, GearUnlock.Feat(GearFeat.HARD_CLASSIC), CastStyle.LIGHT, Trail.SPARKLE,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFE8ECF4.toInt(), 0xFFFFC83A.toInt(), 0xFFF2D27A.toInt(), 0xFFF6D2B4.toInt(), 0xFF4A8AE8.toInt(), 0xFFFFF0A0.toInt()),
            HeroPalette(R.string.hero_v_shadow, 0xFF3A3A48.toInt(), 0xFF9A5AE8.toInt(), 0xFF2A2A30.toInt(), 0xFFE2BC98.toInt(), 0xFF9A5AE8.toInt(), 0xFFC08AFF.toInt(), GearUnlock.Coins(1200)),
            HeroPalette(R.string.hero_v_rose, 0xFFF4E0E8.toInt(), 0xFFE8608A.toInt(), 0xFFE89A5A.toInt(), 0xFFF2CCAA.toInt(), 0xFFE8608A.toInt(), 0xFFFFB0C8.toInt(), GearUnlock.ThreeStars(40)),
        ),
    ),
    ICE_QUEEN(
        12, R.string.hero_ice_queen, R.string.hero_ice_queen_story, Rarity.LEGENDARY, GearUnlock.Coins(4800), CastStyle.FROST, Trail.STARDUST,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF8AC8F0.toInt(), 0xFFF0FAFF.toInt(), 0xFFF2F6FF.toInt(), 0xFFF6E8EC.toInt(), 0xFF4AA8E8.toInt(), 0xFFB8F0FF.toInt()),
            HeroPalette(R.string.hero_v_moonlit, 0xFF5A4AB0.toInt(), 0xFFE0D8FF.toInt(), 0xFFD8D0F0.toInt(), 0xFFF0E4F0.toInt(), 0xFF8A7AFF.toInt(), 0xFFD0C8FF.toInt(), GearUnlock.Coins(1200)),
            HeroPalette(R.string.hero_v_rose, 0xFFE8A8C8.toInt(), 0xFFFFF0F6.toInt(), 0xFFFFE0EE.toInt(), 0xFFF8E4E8.toInt(), 0xFFE060A0.toInt(), 0xFFFFC0E0.toInt(), GearUnlock.Streak(21)),
        ),
    ),
    SPELL_PIRATE(
        13, R.string.hero_pirate, R.string.hero_pirate_story, Rarity.EPIC, GearUnlock.Coins(2600), CastStyle.BUBBLES, Trail.COMET,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF8A2A2A.toInt(), 0xFFE8C04A.toInt(), 0xFF2A1A14.toInt(), 0xFFE2B490.toInt(), 0xFF2AB0A0.toInt(), 0xFF4AF0D8.toInt()),
            HeroPalette(R.string.hero_v_tide, 0xFF1E4A7A.toInt(), 0xFFE8E0C8.toInt(), 0xFFE8D0A0.toInt(), 0xFFF0CCAA.toInt(), 0xFF3AA8E8.toInt(), 0xFF7AD8FF.toInt(), GearUnlock.Coins(700)),
            HeroPalette(R.string.hero_v_shadow, 0xFF262230.toInt(), 0xFF9AE85A.toInt(), 0xFF141418.toInt(), 0xFFB8C0B0.toInt(), 0xFF8AFF5A.toInt(), 0xFF9AFF6A.toInt(), GearUnlock.SurvivalWave(25)),
        ),
    ),
    WIZARD_CAT(
        14, R.string.hero_cat, R.string.hero_cat_story, Rarity.COMMON, GearUnlock.Level(6), CastStyle.SPARKS, Trail.SPARKLE,
        setOf(GearSlot.HAT), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF5A3AA8.toInt(), 0xFFF2C24A.toInt(), 0xFFF0A050.toInt(), 0xFFFFE8D0.toInt(), 0xFF5AD86A.toInt(), 0xFF9AF0FF.toInt()),
            HeroPalette(R.string.hero_v_shadow, 0xFF2A4A8A.toInt(), 0xFFD8E0F0.toInt(), 0xFF303038.toInt(), 0xFFE8E8F0.toInt(), 0xFFFFD23A.toInt(), 0xFFFFE07A.toInt(), GearUnlock.Coins(300)),
            HeroPalette(R.string.hero_v_snow, 0xFFC03A5A.toInt(), 0xFFFFE8A0.toInt(), 0xFFF4F2F0.toInt(), 0xFFFFF0F0.toInt(), 0xFF4AA8FF.toInt(), 0xFFFFB0D0.toInt(), GearUnlock.Shop(1500)),
        ),
    ),
    ROBO_MAGE(
        15, R.string.hero_robot, R.string.hero_robot_story, Rarity.EPIC, GearUnlock.Shop(12000), CastStyle.GEARS, Trail.SPARKLE,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFC8D0DC.toInt(), 0xFF3AA8E8.toInt(), 0xFFE8A030.toInt(), 0xFF8A94A8.toInt(), 0xFF5AE8FF.toInt(), 0xFF5AE8FF.toInt()),
            HeroPalette(R.string.hero_v_brass, 0xFFC8963A.toInt(), 0xFF7A4A2A.toInt(), 0xFFE8D0A0.toInt(), 0xFF8A6A3A.toInt(), 0xFFFF8A3A.toInt(), 0xFFFFB05A.toInt(), GearUnlock.Coins(700)),
            HeroPalette(R.string.hero_v_rose, 0xFFF0D8E4.toInt(), 0xFFE04A8A.toInt(), 0xFF8AE8C8.toInt(), 0xFFB098A8.toInt(), 0xFFFF6AB0.toInt(), 0xFFFF8AC8.toInt(), GearUnlock.Level(40)),
        ),
    ),
    RED_IMP(
        16, R.string.hero_imp, R.string.hero_imp_story, Rarity.RARE, GearUnlock.SurvivalWave(30), CastStyle.FLAME, Trail.COMET,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFD8302A.toInt(), 0xFF2A1A1A.toInt(), 0xFF2A1A1A.toInt(), 0xFFE84A3A.toInt(), 0xFFFFE04A.toInt(), 0xFFFF8A2A.toInt()),
            HeroPalette(R.string.hero_v_shadow, 0xFF5A2A9A.toInt(), 0xFF1A1424.toInt(), 0xFF1A1424.toInt(), 0xFF8A4AD0.toInt(), 0xFF7AFF8A.toInt(), 0xFFB070FF.toInt(), GearUnlock.Coins(450)),
            HeroPalette(R.string.hero_v_frost, 0xFF2A7AD8.toInt(), 0xFFE8F4FF.toInt(), 0xFF1A2A48.toInt(), 0xFF4A9AF0.toInt(), 0xFFFFFFFF.toInt(), 0xFF8AD8FF.toInt(), GearUnlock.Shop(2200)),
        ),
    ),
    ANGEL(
        17, R.string.hero_angel, R.string.hero_angel_story, Rarity.MYTHIC, GearUnlock.Coins(12000), CastStyle.LIGHT, Trail.STARDUST,
        setOf(GearSlot.STAFF), true, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFF6F4FF.toInt(), 0xFFFFD25A.toInt(), 0xFFFFE6A0.toInt(), 0xFFFAE2D2.toInt(), 0xFF5AA8FF.toInt(), 0xFFFFF2B0.toInt()),
            HeroPalette(R.string.hero_v_dusk, 0xFF4A3A7A.toInt(), 0xFFFFB06A.toInt(), 0xFF2A2040.toInt(), 0xFFE8CCC0.toInt(), 0xFFFF8A5A.toInt(), 0xFFFFC08A.toInt(), GearUnlock.Coins(2500)),
            HeroPalette(R.string.hero_v_rose, 0xFFFFE4F0.toInt(), 0xFFFF8AC0.toInt(), 0xFFFFC8E0.toInt(), 0xFFFAE4DA.toInt(), 0xFFFF6AB0.toInt(), 0xFFFFD0E8.toInt(), GearUnlock.ThreeStars(80)),
        ),
    ),
    STORM_SHAMAN(
        18, R.string.hero_shaman, R.string.hero_shaman_story, Rarity.EPIC, GearUnlock.ChapterDone(Chapter.SKY_CITY), CastStyle.LIGHTNING, Trail.COMET,
        setOf(GearSlot.STAFF), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF2A5A7A.toInt(), 0xFFE8D8B0.toInt(), 0xFF1A1A22.toInt(), 0xFFB07A52.toInt(), 0xFF5AD8FF.toInt(), 0xFF8AE8FF.toInt()),
            HeroPalette(R.string.hero_v_ember, 0xFF7A3A1A.toInt(), 0xFFF0D090.toInt(), 0xFFE8E8E8.toInt(), 0xFF8A5A3A.toInt(), 0xFFFFB03A.toInt(), 0xFFFFC85A.toInt(), GearUnlock.Coins(700)),
            HeroPalette(R.string.hero_v_verdant, 0xFF2A6A3A.toInt(), 0xFFD8F0A0.toInt(), 0xFF3A2A1A.toInt(), 0xFFC8946A.toInt(), 0xFF9AFF5A.toInt(), 0xFFB8FF7A.toInt(), GearUnlock.Shop(4000)),
        ),
    ),
    ANCIENT_MUMMY(
        19, R.string.hero_mummy, R.string.hero_mummy_story, Rarity.RARE, GearUnlock.ChapterDone(Chapter.TIME), CastStyle.SAND, Trail.RUNES,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFE8DCC0.toInt(), 0xFF2A9AC8.toInt(), 0xFFC8A040.toInt(), 0xFFD8CCB0.toInt(), 0xFF5AE8FF.toInt(), 0xFFFFD86A.toInt()),
            HeroPalette(R.string.hero_v_shadow, 0xFF6A6478.toInt(), 0xFF9A5AE8.toInt(), 0xFF3A3448.toInt(), 0xFF5A5468.toInt(), 0xFFD070FF.toInt(), 0xFFC08AFF.toInt(), GearUnlock.Coins(450)),
            HeroPalette(R.string.hero_v_gilded, 0xFFF0E0B0.toInt(), 0xFFFFD040.toInt(), 0xFF2A8A6A.toInt(), 0xFFE8D8A8.toInt(), 0xFF5AFF9A.toInt(), 0xFFFFE07A.toInt(), GearUnlock.Shop(2200)),
        ),
    ),
    VOID_LORD(
        20, R.string.hero_void, R.string.hero_void_story, Rarity.MYTHIC, GearUnlock.Feat(GearFeat.MEGA_SLAYER), CastStyle.VOID, Trail.RUNES,
        emptySet(), true, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF14102A.toInt(), 0xFFB05AFF.toInt(), 0xFF3A2A6A.toInt(), 0xFF2A2240.toInt(), 0xFFE08AFF.toInt(), 0xFFC070FF.toInt()),
            HeroPalette(R.string.hero_v_blood, 0xFF1A0A10.toInt(), 0xFFFF3A5A.toInt(), 0xFF4A1020.toInt(), 0xFF2A1218.toInt(), 0xFFFF5A6A.toInt(), 0xFFFF4A6A.toInt(), GearUnlock.Coins(2500)),
            HeroPalette(R.string.hero_v_frost, 0xFF0A1A2A.toInt(), 0xFF5AE8FF.toInt(), 0xFF1A3A5A.toInt(), 0xFF1A2A3A.toInt(), 0xFF8AF4FF.toInt(), 0xFF6AE8FF.toInt(), GearUnlock.Feat(GearFeat.RUSH_FULL)),
        ),
    ),
    GILDED(
        21, R.string.hero_v_gilded, R.string.hero_v_gilded, Rarity.MYTHIC, GearUnlock.Hidden, CastStyle.LIGHT, Trail.STARDUST,
        setOf(GearSlot.STAFF), false, listOf(
            HeroPalette(R.string.hero_v_gilded, 0xFFF2C23A.toInt(), 0xFFFFF4C0.toInt(), 0xFFFFE07A.toInt(), 0xFFF6D8B0.toInt(), 0xFFFFB020.toInt(), 0xFFFFE07A.toInt()),
        ),
    ),
    CLOCK_WARDEN(
        22, R.string.hero_clock, R.string.hero_clock_story, Rarity.LEGENDARY, GearUnlock.BossWin(Boss.MEGA_CLOCKWORK), CastStyle.GEARS, Trail.SPARKLE,
        emptySet(), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFB8862E.toInt(), 0xFF5A3A1E.toInt(), 0xFFE8E0D0.toInt(), 0xFFE2B490.toInt(), 0xFF3AE8C8.toInt(), 0xFF5AFFD8.toInt()),
            HeroPalette(R.string.hero_v_iron, 0xFF6A7080.toInt(), 0xFF2A2E38.toInt(), 0xFF2A2A30.toInt(), 0xFFD8A888.toInt(), 0xFFFF8A3A.toInt(), 0xFFFFA05A.toInt(), GearUnlock.Coins(1200)),
            HeroPalette(R.string.hero_v_rose, 0xFFD89AA8.toInt(), 0xFF6A2A3A.toInt(), 0xFFF4E8E0.toInt(), 0xFFF0CCB8.toInt(), 0xFFFF6A9A.toInt(), 0xFFFF9AC0.toInt(), GearUnlock.ThreeStars(60)),
        ),
    ),
    CRYSTAL_PRINCESS(
        23, R.string.hero_crystal, R.string.hero_crystal_story, Rarity.LEGENDARY, GearUnlock.BossWin(Boss.MEGA_CRYSTAL), CastStyle.FROST, Trail.STARDUST,
        setOf(GearSlot.STAFF), false, listOf(
            HeroPalette(R.string.hero_v_original, 0xFFB08AF0.toInt(), 0xFFE8F8FF.toInt(), 0xFFE0D0FF.toInt(), 0xFFF6E4EC.toInt(), 0xFFB060FF.toInt(), 0xFFE0B0FF.toInt()),
            HeroPalette(R.string.hero_v_tide, 0xFF3AB0C8.toInt(), 0xFFE8FFFF.toInt(), 0xFFB0F0F8.toInt(), 0xFFF2E4E4.toInt(), 0xFF2AA8C8.toInt(), 0xFF8AF0FF.toInt(), GearUnlock.Coins(1200)),
            HeroPalette(R.string.hero_v_rose, 0xFFF08AB0.toInt(), 0xFFFFF0F8.toInt(), 0xFFFFD0E4.toInt(), 0xFFF8E4E4.toInt(), 0xFFE04A8A.toInt(), 0xFFFFB0D8.toInt(), GearUnlock.Streak(30)),
        ),
    ),
    DREAM_WEAVER(
        24, R.string.hero_dream, R.string.hero_dream_story, Rarity.MYTHIC, GearUnlock.BossWin(Boss.MEGA_DREAM), CastStyle.BUBBLES, Trail.PETALS,
        emptySet(), true, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF6A5AC8.toInt(), 0xFFFFD8F0.toInt(), 0xFFB8E0FF.toInt(), 0xFFF6E4F0.toInt(), 0xFFFF8AD8.toInt(), 0xFFFFB0F0.toInt()),
            HeroPalette(R.string.hero_v_dusk, 0xFF2A2A5A.toInt(), 0xFFFFD27A.toInt(), 0xFFFFE8B0.toInt(), 0xFFF0DCE4.toInt(), 0xFFFFD27A.toInt(), 0xFFFFE8A0.toInt(), GearUnlock.Coins(2500)),
            HeroPalette(R.string.hero_v_verdant, 0xFF3A9A8A.toInt(), 0xFFF0FFE0.toInt(), 0xFFC8FFD8.toInt(), 0xFFF4ECE4.toInt(), 0xFF8AFFC8.toInt(), 0xFFB8FFE0.toInt(), GearUnlock.Feat(GearFeat.RUSH_FULL)),
        ),
    ),
    LANTERN_SPIRIT(
        25, R.string.hero_lantern, R.string.hero_lantern_story, Rarity.EPIC, GearUnlock.Event, CastStyle.FLAME, Trail.SPARKLE,
        emptySet(), true, listOf(
            HeroPalette(R.string.hero_v_original, 0xFF3A2A6A.toInt(), 0xFFFFB03A.toInt(), 0xFFFFD86A.toInt(), 0xFFE8E0F4.toInt(), 0xFFFFB03A.toInt(), 0xFFFFC85A.toInt()),
            HeroPalette(R.string.hero_v_tide, 0xFF1E3A5A.toInt(), 0xFF5AE8D8.toInt(), 0xFF8AFFE8.toInt(), 0xFFE0F4F4.toInt(), 0xFF5AE8D8.toInt(), 0xFF7AFFE8.toInt(), GearUnlock.Event),
            HeroPalette(R.string.hero_v_rose, 0xFF5A1E4A.toInt(), 0xFFFF6AB0.toInt(), 0xFFFFA8D8.toInt(), 0xFFF4E0EC.toInt(), 0xFFFF6AB0.toInt(), 0xFFFF9AD0.toInt(), GearUnlock.Event),
        ),
    ),
    ;

    val hebrewName: String get() = if (unlock == GearUnlock.Hidden) com.spellcast.duel.diag.Lx.t(com.spellcast.duel.diag.Lx.G_HERO) else tr(nameRes)
    val story: String get() = if (unlock == GearUnlock.Hidden) com.spellcast.duel.diag.Lx.t(com.spellcast.duel.diag.Lx.G_HERO_STORY) else tr(storyRes)

    /** The save / shop key: "p3"; a color set's is "p3v1". */
    val key: String get() = "p$id"
    fun variantKey(v: Int): String = "p${id}v$v"

    fun palette(v: Int): HeroPalette = palettes.getOrElse(v) { palettes[0] }

    /** Hats that are hoods draw a face of their own: they never go on another body. */
    fun wears(slot: GearSlot, hat: Hat? = null): Boolean =
        slot in fits && (this == CLASSIC || hat == null || hat !in HOODS)

    companion object {
        val HOODS = setOf(Hat.HOOD, Hat.AURORA_HOOD, Hat.STORM_HOOD, Hat.NEMES, Hat.SPHINX_EYE)

        fun byId(id: Int): Hero = entries.firstOrNull { it.id == id } ?: CLASSIC

        /** Every hero a player can see (the hidden one only while the profile extras are open). */
        val shown: List<Hero> get() = if (Gear.hiddenShown()) entries else entries.filter { it.unlock != GearUnlock.Hidden }

        /** The new characters (everything but the original wizard). */
        val characters: List<Hero> get() = shown.filter { it != CLASSIC }

        fun unlocked(h: Hero, p: GearProgress): Boolean =
            Gear.unlocked(h.unlock, p) || p.gearOwned(h.key)

        fun variantUnlocked(h: Hero, v: Int, p: GearProgress): Boolean {
            if (v !in h.palettes.indices || !unlocked(h, p)) return false
            val u = h.palettes[v].unlock
            return u == GearUnlock.Free || Gear.unlocked(u, p) || p.gearOwned(h.variantKey(v))
        }

        /** What a hero or a color set costs ([GearUnlock.Shop] in magic points, [GearUnlock.Coins] in gold), or null. */
        fun price(u: GearUnlock): ShopPrice? = when (u) {
            is GearUnlock.Shop -> ShopPrice.Points(com.spellcast.duel.remote.Remote.sale(u.price))
            is GearUnlock.Coins -> ShopPrice.Coins(com.spellcast.duel.remote.Remote.sale(u.price))
            else -> null
        }

        /** A hero for an AI opponent: anyone but the hidden one, picked by [seed]. */
        fun forAi(seed: Int, tier: Int): Pair<Hero, Int> {
            val r = kotlin.random.Random(seed * 31 + 7)
            val pool = entries.filter { it.unlock != GearUnlock.Hidden && it.rarity.ordinal <= tier + 1 }
            val h = pool[r.nextInt(pool.size)]
            return h to r.nextInt(h.palettes.size)
        }
    }
}
