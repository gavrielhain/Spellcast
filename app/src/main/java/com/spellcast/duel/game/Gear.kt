package com.spellcast.duel.game

/**
 * Wizard gear ("ארון הבגדים"): hats, robes and staffs, all drawn procedurally.
 * Each item's [id] is its save value and its network value, so ids never change; new items
 * get new ids at the end.
 */
enum class GearSlot(val hebrewName: String, val emoji: String) {
    HAT("כובעים", "🎩"),
    ROBE("גלימות", "🧥"),
    STAFF("מטות", "🪄"),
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
        Free -> "פתוח מההתחלה"
        is Level -> "הגע לרמה $level"
        is BossWin -> "נצח את ${boss.hebrewName}"
        is Streak -> "$days ימים ברצף באתגר היומי"
        is SurvivalWave -> "הגע לגל $wave בהישרדות"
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
    CLASSIC(0, "כובע קוסם", GearUnlock.Free),
    APPRENTICE(1, "כובע שוליה", GearUnlock.Level(2)),
    HOOD(2, "ברדס הנודד", GearUnlock.Level(5)),
    WIDE(3, "מצנפת רחבה", GearUnlock.Level(9)),
    STARRY(4, "כובע הכוכבים", GearUnlock.Level(14)),
    DRAGON_CROWN(5, "כתר הדרקון", GearUnlock.BossWin(Boss.DRAGON)),
    HORNS(6, "קרני הצל", GearUnlock.BossWin(Boss.SHADOW_LORD)),
    ICE_CROWN(7, "כתר הקרח", GearUnlock.BossWin(Boss.FROZEN_KRAKEN)),
    NEMES(8, "כיסוי פרעה", GearUnlock.BossWin(Boss.PHARAOH)),
    FLAME(9, "כתר להבות", GearUnlock.Streak(7)),
    LEAVES(10, "זר עלים", GearUnlock.BossWin(Boss.FOREST_SPIRIT)),
    HALO(11, "הילת האור", GearUnlock.SurvivalWave(15)),
    FEATHER(12, "כובע נוצה", GearUnlock.Level(25)),
    VOID_CROWN(13, "כתר הריק", GearUnlock.BossWin(Boss.THE_VOID)),
    TITAN_CROWN(14, "כתר הטיטאן", GearUnlock.BossWin(Boss.MEGA_TITAN)),
    SPHINX_EYE(15, "עין הספינקס", GearUnlock.BossWin(Boss.MEGA_SPHINX)),
    TWILIGHT_CROWN(16, "כתר הדמדומים", GearUnlock.BossWin(Boss.MEGA_TWILIGHT)),
    ;

    companion object {
        fun byId(id: Int): Hat = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class RobeStyle(val id: Int, val hebrewName: String, val unlock: GearUnlock) {
    CLASSIC(0, "גלימה קלאסית", GearUnlock.Free),
    SHORT(1, "גלימת שוליה", GearUnlock.Level(3)),
    CAPE(2, "גלימה ושכמייה", GearUnlock.Level(7)),
    ARMORED(3, "גלימת לוחם", GearUnlock.Level(12)),
    STARS(4, "גלימת כוכבים", GearUnlock.Level(18)),
    RUNES(5, "גלימת רונות", GearUnlock.BossWin(Boss.NECROMANCER)),
    FUR(6, "גלימת פרווה", GearUnlock.BossWin(Boss.FROST_WOLF)),
    DESERT(7, "גלימת המדבר", GearUnlock.BossWin(Boss.MUMMY)),
    FLAME(8, "גלימת אש", GearUnlock.BossWin(Boss.LAVA_DEMON)),
    ROYAL(9, "גלימה מלכותית", GearUnlock.Streak(14)),
    SHADOW(10, "גלימת צללים", GearUnlock.SurvivalWave(25)),
    TIDE(11, "גלימת הים", GearUnlock.BossWin(Boss.LEVIATHAN)),
    COSMIC(12, "גלימה קוסמית", GearUnlock.BossWin(Boss.NEWBORN_STAR)),
    ENDLESS_NIGHT(13, "גלימת הלילה האינסופי", GearUnlock.BossWin(Boss.MEGA_NIGHT)),
    CHAOS_HEART(14, "גלימת לב הכאוס", GearUnlock.BossWin(Boss.MEGA_HEART)),
    SERPENT_SCALES(15, "גלימת הקשקשים", GearUnlock.BossWin(Boss.MEGA_SERPENT)),
    ;

    companion object {
        fun byId(id: Int): RobeStyle = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class Staff(val id: Int, val hebrewName: String, val unlock: GearUnlock) {
    CLASSIC(0, "מטה עץ", GearUnlock.Free),
    WAND(1, "שרביט קצר", GearUnlock.Level(4)),
    CRYSTAL(2, "מטה קריסטל", GearUnlock.Level(8)),
    TWISTED(3, "מטה מפותל", GearUnlock.Level(11)),
    SCEPTER(4, "שרביט מלכותי", GearUnlock.Level(20)),
    SKULL(5, "מטה הגולגולת", GearUnlock.BossWin(Boss.VAMPIRE)),
    ICE(6, "מטה הקרח", GearUnlock.BossWin(Boss.ICE_WITCH)),
    SNAKE(7, "מטה הנחש", GearUnlock.BossWin(Boss.GIANT_SCORPION)),
    TRIDENT(8, "קלשון הים", GearUnlock.BossWin(Boss.CRAB_KING)),
    BRANCH(9, "ענף חי", GearUnlock.BossWin(Boss.DRYAD)),
    KEY(10, "מטה המפתח", GearUnlock.BossWin(Boss.GATEKEEPER)),
    HOURGLASS(11, "מטה הזמן", GearUnlock.BossWin(Boss.CHRONOMANCER)),
    STORM(12, "מטה הסערה", GearUnlock.SurvivalWave(8)),
    STAR(13, "מטה הכוכב", GearUnlock.Streak(30)),
    EMBER(14, "מטה הגחלת", GearUnlock.Streak(3)),
    WINTER(15, "מטה החורף הנצחי", GearUnlock.BossWin(Boss.MEGA_WINTER)),
    WORLD_TREE(16, "מטה עץ העולם", GearUnlock.BossWin(Boss.MEGA_WORLD_TREE)),
    COLOSSUS(17, "פטיש הענק", GearUnlock.BossWin(Boss.MEGA_COLOSSUS)),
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
