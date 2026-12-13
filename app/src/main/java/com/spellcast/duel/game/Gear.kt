package com.spellcast.duel.game


import com.spellcast.duel.R
import com.spellcast.duel.tr
/**
 * Wizard gear ("ארון הבגדים"): hats, robes and staffs, all drawn procedurally.
 * Each item's [id] is its save value and its network value, so ids never change; new items
 * get new ids at the end.
 */
enum class GearSlot(val hebrewName: String, val emoji: String) {
    HAT(tr(R.string.gear_hats), "🎩"),
    ROBE(tr(R.string.gear_robes), "🧥"),
    STAFF(tr(R.string.gear_staffs), "🪄"),
}

/** How an item is earned. [value] is a level, a boss ordinal, streak days or a survival wave. */
sealed class GearUnlock {
    object Free : GearUnlock()
    data class Level(val level: Int) : GearUnlock()
    data class BossWin(val boss: Boss) : GearUnlock()
    data class Streak(val days: Int) : GearUnlock()
    data class SurvivalWave(val wave: Int) : GearUnlock()

    /** The condition, in Hebrew, for a locked item. */
    val hebrew: String get() = when (this) {
        Free -> tr(R.string.gear_open_from_the_start)
        is Level -> tr(R.string.gear_reach_level_x, level)
        is BossWin -> tr(R.string.gear_beat_x, boss.hebrewName)
        is Streak -> tr(R.string.gear_x_days_in_a_row_in_the_daily_challen, days)
        is SurvivalWave -> tr(R.string.gear_reach_wave_x_in_survival, wave)
    }

    val emoji: String get() = when (this) {
        Free -> "✨"
        is Level -> "⬆"
        is BossWin -> "👑"
        is Streak -> "🔥"
        is SurvivalWave -> "🛡"
    }
}

/** What a player's progress looks like to the unlock rules (kept apart from the Profile class). */
interface GearProgress {
    val gearLevel: Int
    fun gearBossBeaten(b: Boss): Boolean
    val gearBestStreak: Int
    val gearBestWave: Int
}

enum class Hat(val id: Int, val hebrewName: String, val unlock: GearUnlock) {
    CLASSIC(0, tr(R.string.gear_wizard_hat), GearUnlock.Free),
    APPRENTICE(1, tr(R.string.gear_apprentice_hat), GearUnlock.Level(2)),
    HOOD(2, tr(R.string.gear_wanderer_s_hood), GearUnlock.Level(5)),
    WIDE(3, tr(R.string.gear_wide_cap), GearUnlock.Level(9)),
    STARRY(4, tr(R.string.gear_star_hat), GearUnlock.Level(14)),
    DRAGON_CROWN(5, tr(R.string.gear_dragon_crown), GearUnlock.BossWin(Boss.DRAGON)),
    HORNS(6, tr(R.string.gear_shadow_horns), GearUnlock.BossWin(Boss.SHADOW_LORD)),
    ICE_CROWN(7, tr(R.string.gear_ice_crown), GearUnlock.BossWin(Boss.FROZEN_KRAKEN)),
    NEMES(8, tr(R.string.gear_pharaoh_s_headdress), GearUnlock.BossWin(Boss.PHARAOH)),
    FLAME(9, tr(R.string.gear_flame_crown), GearUnlock.Streak(7)),
    LEAVES(10, tr(R.string.gear_leaf_wreath), GearUnlock.BossWin(Boss.FOREST_SPIRIT)),
    HALO(11, tr(R.string.gear_halo_of_light), GearUnlock.SurvivalWave(15)),
    FEATHER(12, tr(R.string.gear_feather_hat), GearUnlock.Level(25)),
    VOID_CROWN(13, tr(R.string.gear_void_crown), GearUnlock.BossWin(Boss.THE_VOID)),
    TITAN_CROWN(14, tr(R.string.gear_titan_crown), GearUnlock.BossWin(Boss.MEGA_TITAN)),
    SPHINX_EYE(15, tr(R.string.gear_sphinx_eye), GearUnlock.BossWin(Boss.MEGA_SPHINX)),
    TWILIGHT_CROWN(16, tr(R.string.gear_twilight_crown), GearUnlock.BossWin(Boss.MEGA_TWILIGHT)),
    ;

    companion object {
        fun byId(id: Int): Hat = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class RobeStyle(val id: Int, val hebrewName: String, val unlock: GearUnlock) {
    CLASSIC(0, tr(R.string.gear_classic_robe), GearUnlock.Free),
    SHORT(1, tr(R.string.gear_apprentice_robe), GearUnlock.Level(3)),
    CAPE(2, tr(R.string.gear_robe_and_cape), GearUnlock.Level(7)),
    ARMORED(3, tr(R.string.gear_warrior_robe), GearUnlock.Level(12)),
    STARS(4, tr(R.string.gear_star_robe), GearUnlock.Level(18)),
    RUNES(5, tr(R.string.gear_rune_robe), GearUnlock.BossWin(Boss.NECROMANCER)),
    FUR(6, tr(R.string.gear_fur_robe), GearUnlock.BossWin(Boss.FROST_WOLF)),
    DESERT(7, tr(R.string.gear_desert_robe), GearUnlock.BossWin(Boss.MUMMY)),
    FLAME(8, tr(R.string.gear_fire_robe), GearUnlock.BossWin(Boss.LAVA_DEMON)),
    ROYAL(9, tr(R.string.gear_royal_robe), GearUnlock.Streak(14)),
    SHADOW(10, tr(R.string.gear_shadow_robe), GearUnlock.SurvivalWave(25)),
    TIDE(11, tr(R.string.gear_sea_robe), GearUnlock.BossWin(Boss.LEVIATHAN)),
    COSMIC(12, tr(R.string.gear_cosmic_robe), GearUnlock.BossWin(Boss.NEWBORN_STAR)),
    ENDLESS_NIGHT(13, tr(R.string.gear_robe_of_endless_night), GearUnlock.BossWin(Boss.MEGA_NIGHT)),
    CHAOS_HEART(14, tr(R.string.gear_robe_of_the_chaos_heart), GearUnlock.BossWin(Boss.MEGA_HEART)),
    SERPENT_SCALES(15, tr(R.string.gear_scale_robe), GearUnlock.BossWin(Boss.MEGA_SERPENT)),
    ;

    companion object {
        fun byId(id: Int): RobeStyle = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class Staff(val id: Int, val hebrewName: String, val unlock: GearUnlock) {
    CLASSIC(0, tr(R.string.gear_wooden_staff), GearUnlock.Free),
    WAND(1, tr(R.string.gear_short_wand), GearUnlock.Level(4)),
    CRYSTAL(2, tr(R.string.gear_crystal_staff), GearUnlock.Level(8)),
    TWISTED(3, tr(R.string.gear_twisted_staff), GearUnlock.Level(11)),
    SCEPTER(4, tr(R.string.gear_royal_scepter), GearUnlock.Level(20)),
    SKULL(5, tr(R.string.gear_skull_staff), GearUnlock.BossWin(Boss.VAMPIRE)),
    ICE(6, tr(R.string.gear_ice_staff), GearUnlock.BossWin(Boss.ICE_WITCH)),
    SNAKE(7, tr(R.string.gear_serpent_staff), GearUnlock.BossWin(Boss.GIANT_SCORPION)),
    TRIDENT(8, tr(R.string.gear_sea_trident), GearUnlock.BossWin(Boss.CRAB_KING)),
    BRANCH(9, tr(R.string.gear_living_branch), GearUnlock.BossWin(Boss.DRYAD)),
    KEY(10, tr(R.string.gear_key_staff), GearUnlock.BossWin(Boss.GATEKEEPER)),
    HOURGLASS(11, tr(R.string.gear_time_staff), GearUnlock.BossWin(Boss.CHRONOMANCER)),
    STORM(12, tr(R.string.gear_storm_staff), GearUnlock.SurvivalWave(8)),
    STAR(13, tr(R.string.gear_star_staff), GearUnlock.Streak(30)),
    EMBER(14, tr(R.string.gear_ember_staff), GearUnlock.Streak(3)),
    WINTER(15, tr(R.string.gear_staff_of_eternal_winter), GearUnlock.BossWin(Boss.MEGA_WINTER)),
    WORLD_TREE(16, tr(R.string.gear_world_tree_staff), GearUnlock.BossWin(Boss.MEGA_WORLD_TREE)),
    COLOSSUS(17, tr(R.string.gear_giant_s_hammer), GearUnlock.BossWin(Boss.MEGA_COLOSSUS)),
    ;

    companion object {
        fun byId(id: Int): Staff = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

/** One wizard's outfit. */
data class Gear(val hat: Hat = Hat.CLASSIC, val robe: RobeStyle = RobeStyle.CLASSIC, val staff: Staff = Staff.CLASSIC) {
    companion object {
        val DEFAULT = Gear()

        fun of(hat: Int, robe: Int, staff: Int) = Gear(Hat.byId(hat), RobeStyle.byId(robe), Staff.byId(staff))

        fun unlocked(u: GearUnlock, p: GearProgress): Boolean = when (u) {
            GearUnlock.Free -> true
            is GearUnlock.Level -> p.gearLevel >= u.level
            is GearUnlock.BossWin -> p.gearBossBeaten(u.boss)
            is GearUnlock.Streak -> p.gearBestStreak >= u.days
            is GearUnlock.SurvivalWave -> p.gearBestWave >= u.wave
        }

        /** Every item a boss's first victory gives, as (slot, Hebrew name). */
        fun rewardsOf(b: Boss): List<Pair<GearSlot, String>> =
            Hat.entries.filter { (it.unlock as? GearUnlock.BossWin)?.boss == b }.map { GearSlot.HAT to it.hebrewName } +
                RobeStyle.entries.filter { (it.unlock as? GearUnlock.BossWin)?.boss == b }.map { GearSlot.ROBE to it.hebrewName } +
                Staff.entries.filter { (it.unlock as? GearUnlock.BossWin)?.boss == b }.map { GearSlot.STAFF to it.hebrewName }

        /** A random outfit for an AI opponent, fancier at higher [tier] (0..3). */
        fun randomFor(tier: Int, rnd: kotlin.random.Random = kotlin.random.Random): Gear {
            val n = 3 + tier * 3
            return Gear(
                Hat.entries[rnd.nextInt(minOf(n, Hat.entries.size))],
                RobeStyle.entries[rnd.nextInt(minOf(n, RobeStyle.entries.size))],
                Staff.entries[rnd.nextInt(minOf(n, Staff.entries.size))],
            )
        }
    }
}
