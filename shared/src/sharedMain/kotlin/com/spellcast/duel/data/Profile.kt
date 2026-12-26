package com.spellcast.duel.data

import com.spellcast.duel.R
import com.spellcast.duel.tr
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Chapter
import com.spellcast.duel.game.ChallengeKind
import com.spellcast.duel.game.DailyChallenge
import com.spellcast.duel.game.MatchReport
import androidx.datastore.preferences.core.longPreferencesKey
import com.spellcast.duel.game.Combo
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.ColorEffect
import com.spellcast.duel.game.SpellLook
import com.spellcast.duel.game.SpellPalette
import com.spellcast.duel.game.GearProgress
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.GearUnlock
import com.spellcast.duel.game.GearFeat
import com.spellcast.duel.game.GearItem
import com.spellcast.duel.game.Hat
import com.spellcast.duel.game.RobeStyle
import com.spellcast.duel.game.Staff
import com.spellcast.duel.recognition.Precision
import com.spellcast.duel.recognition.Pt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class InputMode(val hebrew: String) { AUTO(tr(R.string.profile_automatic)), AIR(tr(R.string.profile_air)), TOUCH(tr(R.string.profile_touch)) }

/** Robe and staff glow palettes (ARGB). */
object WizardColors {
    val robes = listOf(
        0xFF5B2A9E.toInt(), 0xFF1E4FA8.toInt(), 0xFF9E1F3A.toInt(), 0xFF1F7A4F.toInt(),
        0xFF2B2B38.toInt(), 0xFFB5651D.toInt(), 0xFF7A1F7A.toInt(), 0xFF0F6E78.toInt(),
    )
    val robeNames = listOf(tr(R.string.profile_royal_purple), tr(R.string.profile_night_blue), tr(R.string.profile_crimson), tr(R.string.profile_forest_green), tr(R.string.spell_shadow), tr(R.string.profile_amber), tr(R.string.profile_plum), tr(R.string.spellcolors_turquoise))
    val glows = listOf(
        0xFF7FF3FF.toInt(), 0xFFFFC040.toInt(), 0xFFB46CFF.toInt(), 0xFF5CFF9A.toInt(),
        0xFFFF5C8A.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF7A1A.toInt(), 0xFF8FA8FF.toInt(),
    )
    val glowNames = listOf(tr(R.string.spellcolors_turquoise), tr(R.string.spellcolors_gold), tr(R.string.spellcolors_purple), tr(R.string.spellcolors_green), tr(R.string.spellcolors_pink), tr(R.string.spellcolors_white), tr(R.string.spell_fire), tr(R.string.spellcolors_sky_blue))

    /** The first colors are free; the rest are unlocked by daily challenges and streaks. */
    const val FREE = 8
    val specialRobes = listOf(0xFFC8962A.toInt(), 0xFF0B1F4A.toInt(), 0xFF5A0A0A.toInt(), 0xFFE8E8F4.toInt())
    val specialRobeNames = listOf(tr(R.string.profile_sun_robe), tr(R.string.profile_star_robe), tr(R.string.profile_dragon_robe), tr(R.string.profile_snow_robe))
    val specialGlows = listOf(0xFFFF2AD4.toInt(), 0xFF00FFB2.toInt(), 0xFFFFE600.toInt(), 0xFFFF2A2A.toInt())
    val specialGlowNames = listOf(tr(R.string.profile_eternal_flame), tr(R.string.profile_northern_lights), tr(R.string.profile_golden_lightning), tr(R.string.profile_blood_fire))
    /**
     * One glow color per mega boss, earned by defeating it, in saved-slot order. Each comes from its
     * boss's own [Boss.megaGlow], so a new mega boss can never read past the list.
     */
    private val megaGlowList: List<com.spellcast.duel.game.MegaGlow> get() = Boss.megas.mapNotNull { it.megaGlow }.sortedBy { it.slot }
    val megaGlows: List<Int> get() = megaGlowList.map { it.color }
    val megaGlowNames: List<String> get() = megaGlowList.map { it.name }
    val allRobes get() = robes + specialRobes
    val allRobeNames get() = robeNames + specialRobeNames
    val allGlows get() = glows + specialGlows + megaGlows
    val allGlowNames get() = glowNames + specialGlowNames + megaGlowNames
    /** The index in [allGlows] of the first mega boss glow. */
    val MEGA_GLOW_START get() = FREE + specialGlows.size
    /** [b]'s reward glow's index in [allGlows] (null for a boss without one). */
    fun megaGlowIndex(b: Boss): Int? = b.megaGlow?.let { MEGA_GLOW_START + it.slot }
    /** The mega boss whose reward is glow [i], if any. */
    fun megaBossOfGlow(i: Int): Boss? = Boss.megas.firstOrNull { megaGlowIndex(it) == i }
    /** Glow [i]'s color and name, the first glow's for an unknown index. */
    fun glowColor(i: Int): Int = allGlows.getOrElse(i) { glows[0] }
    fun glowName(i: Int): String = allGlowNames.getOrElse(i) { glowNames[0] }
    fun robeColor(i: Int): Int = allRobes.getOrElse(i) { robes[0] }

    /** The order in which rewards unlock the special colors ("robe8", "glow8", ...). */
    val unlockOrder = (0 until 4).flatMap { listOf("robe${FREE + it}", "glow${FREE + it}") }

    fun cosmeticName(id: String): String {
        val i = (id.filter { it.isDigit() }.toIntOrNull() ?: FREE) - FREE
        return if (id.startsWith("robe")) specialRobeNames.getOrElse(i) { robeNames[0] } else tr(R.string.profile_glow) + specialGlowNames.getOrElse(i) { glowNames[0] }
    }
}

const val DEFAULT_MUSIC_VOLUME = 0.7f
const val DEFAULT_SFX_VOLUME = 1f
const val DEFAULT_VOICE_VOLUME = 0.8f
const val DEFAULT_UI_VOLUME = 0.8f

data class Profile(
    val name: String = tr(R.string.groupbattlescreen_wizard),
    val robe: Int = 0,
    val glow: Int = 0,
    val xp: Long = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val castsAttempted: Int = 0,
    val castsRecognized: Int = 0,
    val spellCounts: Map<Int, Int> = emptyMap(),
    val inputMode: InputMode = InputMode.AUTO,
    /** Volumes 0..1: music, sound effects and voices (the old on/off switches map to 0 or the default). */
    val musicVolume: Float = DEFAULT_MUSIC_VOLUME,
    val sfxVolume: Float = DEFAULT_SFX_VOLUME,
    val voiceVolume: Float = DEFAULT_VOICE_VOLUME,
    /** Interface sounds (clicks, rewards). Older saves follow their effects volume. */
    val uiVolume: Float = DEFAULT_UI_VOLUME,
    val haptics: Boolean = true,
    /** The scenery shifts a little with the phone's tilt. */
    val tilt: Boolean = true,
    val debug: Boolean = false,
    /** Chosen arena for AI and local duels (Arena.ordinal). */
    val arenaId: Int = 0,
    /** Background detail (GraphicsQuality.ordinal). */
    val graphicsId: Int = 2,
    val created: Boolean = false,
    /** Named combos the player has performed at least once (shown in the combo book). */
    val discoveredCombos: Set<Combo> = emptySet(),
    /** How many times the player performed each named combo. */
    val comboCounts: Map<Combo, Int> = emptyMap(),
    /** Number of campaign bosses defeated in order (0..30). */
    val campaignProgress: Int = 0,
    /** Total boss victories (including repeats). */
    val bossWins: Int = 0,
    /** Best star rating (1-3) per defeated boss. */
    val bossStars: Map<Boss, Int> = emptyMap(),
    /** Losses in a row against each boss (reset by a win). */
    val bossLossStreak: Map<Boss, Int> = emptyMap(),
    /** Hard Mode campaign: bosses defeated in order on hard (0..30). */
    val hardProgress: Int = 0,
    /** Boss Rush: the most bosses defeated in one run. */
    val rushBest: Int = 0,
    /** Boss Rush: fastest full run in seconds (0 = never finished). */
    val rushBestSeconds: Int = 0,
    /** The short Boss Rush (chapter finals only): best run and its time. */
    val rushShortBest: Int = 0,
    val rushShortSeconds: Int = 0,
    /** Mega Rush (the mega bosses beaten, in a row): best run and its time. */
    val rushMegaBest: Int = 0,
    val rushMegaSeconds: Int = 0,
    /** Survival: the 10 best runs, best first. */
    val survivalScores: List<SurvivalScore> = emptyList(),
    /** Daily challenge: the day it was made for (local epoch day), its kind, goal, progress. */
    val dailyDay: Long = -1,
    val dailyKind: String? = null,
    val dailyGoal: Int = 1,
    val dailyCosmetic: Boolean = false,
    val dailyProgress: Int = 0,
    val dailyComplete: Boolean = false,
    /** Days in a row with the challenge done, and the last day it was done. */
    val dailyStreak: Int = 0,
    val dailyLastDone: Long = -10,
    val dailyBestStreak: Int = 0,
    /** Unlocked special colors ("robe8", "glow9", ...). */
    val cosmetics: Set<String> = emptySet(),
    /** Up to [Loadouts.COUNT] saved loadouts (spell ids; empty = the classic seven). */
    val loadouts: List<List<Int>> = emptyList(),
    val loadoutNames: List<String> = emptyList(),
    val activeLoadout: Int = 0,
    /** Spells whose "new spell" screen was already shown. */
    val seenSpells: Set<Int> = emptySet(),
    /** Equipped gear ids (hat, robe style, staff) and the items already seen in the wardrobe ("h3", "r1", "s7"). */
    val hatId: Int = 0,
    val robeStyleId: Int = 0,
    val staffId: Int = 0,
    /** Equipped aura, spell trail, victory move and spell color theme ids (0 = none). */
    val auraId: Int = 0,
    val trailId: Int = 0,
    val victoryId: Int = 0,
    val themeId: Int = 0,
    /** The chosen character ([com.spellcast.duel.game.Hero] id, 0 = the original wizard) and its color set. */
    val heroId: Int = 0,
    val heroVariant: Int = 0,
    val seenGear: Set<String> = emptySet(),
    /** Gear bought in the shop ("h17", "r16", "s18"). */
    val ownedGear: Set<String> = emptySet(),
    /** Custom spell colors as saved (see [spellPalette] for what is usable). */
    val spellLooks: SpellPalette = SpellPalette.DEFAULT,
    /** Recognition strictness ("רמת דיוק"): [Precision] ordinal, easy by default. */
    val precisionId: Int = 0,
    /** "למד את הצורות שלי": the player's own drawings of each spell (normalized). */
    val customShapes: Map<Spell, List<List<Pt>>> = emptyMap(),
    /** "נקודות קסם": spendable in the Magic Shop. Every XP earned also adds a point; spending never lowers the level. */
    val magicPoints: Long = 0,
    /** "מטבעות זהב": won from bosses, survival and the daily challenge; buys only exclusive cosmetics. */
    val goldCoins: Long = 0,
    /** The boss fight kept with "שמור ויצא" (at most one), or null. */
    val savedFight: com.spellcast.duel.game.FightSave.Summary? = null,
    /** Boss Rush runs kept with "שמור ויצא", one per mode (apart from the single fight above). */
    val rushSaves: Map<com.spellcast.duel.game.RushMode, com.spellcast.duel.game.RushSave.Summary> = emptyMap(),
    /** Survival creatures met so far (names of [com.spellcast.duel.game.EnemyKind]). */
    val seenCreatures: Set<String> = emptySet(),
    /** Story cards already read ("prologue" and chapter names). */
    val seenStories: Set<String> = emptySet(),
    /** Weekly challenges (remote config ids) already won; each pays once. */
    val weeklyDone: Set<String> = emptySet(),
    /** Upgrade level (0..5) of each spell. */
    val upgradeLevels: Map<Spell, Int> = emptyMap(),
    /** The part of [upgradeLevels] that was received as a gift, with what those levels would have cost. */
    val giftedLevels: Map<Spell, GiftedLevels> = emptyMap(),
    /** Epoch day of the last free "reset upgrades" (once a day). */
    val upgradeResetDay: Long = -10,
    /** "קרב הוגן": PvP without upgrades (when this phone hosts). On by default. */
    val fairPlay: Boolean = false,
    /** What was opened ahead of time (keys of [Opened]): bosses, chapters, modes, spells and titles. */
    val opened: Set<String> = emptySet(),
    /** Gift codes already redeemed (each opens once). */
    val usedCodes: Set<String> = emptySet(),
    /** This player's own secret address for calls from friends, and the players met online lately (newest first). */
    val friendCard: String = "",
    val friends: List<com.spellcast.duel.net.online.Friend> = emptyList(),
    /** The title chosen to be shown ([Titles] id), or null for the highest one earned. */
    val titleId: String? = null,
    /** A view with everything open (never saved: see [everythingOpen]). */
    val openAll: Boolean = false,
    /** An event look from the shared config being worn (its colors apply only while the event is on). */
    val eventLook: String? = null,
    /** An event arena from the shared config for AI and local duels (only while the event is on). */
    val eventArena: String? = null,
) : GearProgress {
    val survivalBest: SurvivalScore? get() = survivalScores.firstOrNull()

    /** In the bestiary: met in a run (the first five count once a run got as far as their wave). */
    fun metCreature(k: com.spellcast.duel.game.EnemyKind): Boolean =
        k.name in seenCreatures || (!k.hasCard && survivalScores.any { it.wave >= k.firstWave })

    // Gear: unlocks follow progress, so nothing has to be stored when an item is earned.
    override val gearLevel: Int get() = level
    override fun gearBossBeaten(b: Boss): Boolean = bossDefeated(b)
    override val gearBestStreak: Int get() = dailyBestStreak
    override val gearBestWave: Int get() = if (openAll) Int.MAX_VALUE else survivalScores.maxOfOrNull { it.wave } ?: 0
    override fun gearChapterDone(c: Chapter): Boolean = chapterDone(c)
    override val gearThreeStars: Int get() = Boss.entries.count { stars(it) >= 3 }
    override fun gearFeat(f: GearFeat): Boolean = openAll || when (f) {
        GearFeat.HARD_CLASSIC -> hardComplete
        GearFeat.HARD_FULL -> hardFullComplete
        GearFeat.RUSH_FULL -> rushFullComplete
        GearFeat.MEGA_SLAYER -> megaSlayer
    }
    override fun gearOwned(key: String): Boolean = openAll || key in ownedGear
    fun gearUnlocked(item: GearItem) = Gear.unlocked(item, this)
    fun hatUnlocked(h: Hat) = gearUnlocked(h)
    fun robeStyleUnlocked(r: RobeStyle) = gearUnlocked(r)
    fun staffUnlocked(s: Staff) = gearUnlocked(s)
    /** The outfit worn, with anything locked swapped for the classic item. */
    val gear: Gear get() = Gear(
        Hat.byId(hatId).takeIf { hatUnlocked(it) } ?: Hat.CLASSIC,
        RobeStyle.byId(robeStyleId).takeIf { robeStyleUnlocked(it) } ?: RobeStyle.CLASSIC,
        Staff.byId(staffId).takeIf { staffUnlocked(it) } ?: Staff.CLASSIC,
        com.spellcast.duel.game.Aura.byId(auraId).takeIf { gearUnlocked(it) } ?: com.spellcast.duel.game.Aura.NONE,
        com.spellcast.duel.game.Trail.byId(trailId).takeIf { gearUnlocked(it) } ?: com.spellcast.duel.game.Trail.NONE,
        com.spellcast.duel.game.Victory.byId(victoryId).takeIf { gearUnlocked(it) } ?: com.spellcast.duel.game.Victory.NONE,
        com.spellcast.duel.game.SpellTheme.byId(themeId).takeIf { gearUnlocked(it) } ?: com.spellcast.duel.game.SpellTheme.NONE,
        hero = hero, heroVariant = heroVariant.takeIf { com.spellcast.duel.game.Hero.variantUnlocked(hero, it, this) } ?: 0,
    )
    /** The character played, the original wizard if the chosen one is locked. */
    val hero: com.spellcast.duel.game.Hero get() =
        com.spellcast.duel.game.Hero.byId(heroId).takeIf { com.spellcast.duel.game.Hero.unlocked(it, this) } ?: com.spellcast.duel.game.Hero.CLASSIC
    fun heroUnlocked(h: com.spellcast.duel.game.Hero) = com.spellcast.duel.game.Hero.unlocked(h, this)
    fun heroVariantUnlocked(h: com.spellcast.duel.game.Hero, v: Int) = com.spellcast.duel.game.Hero.variantUnlocked(h, v, this)
    /** Unlocked items not yet seen in the wardrobe (the free ones never count). */
    val newGearKeys: List<String> get() = Gear.all.filter { it.unlock != GearUnlock.Free && gearUnlocked(it) }.map { it.key }
    val newGear: List<String> get() = newGearKeys.filter { it !in seenGear }

    /** Rainbow, shadow and gold are earned; plain colors are always free. */
    fun effectUnlocked(e: ColorEffect): Boolean = e.ownedKey in ownedGear || when (e) {
        ColorEffect.NONE -> true
        ColorEffect.RAINBOW -> dailyBestStreak >= 7
        ColorEffect.SHADOW -> bossDefeated(Boss.SHADOW_LORD)
        ColorEffect.GOLDEN -> bossDefeated(Boss.THE_VOID)
        ColorEffect.STARDUST, ColorEffect.BLUE_FLAME, ColorEffect.AURORA -> false
    }
    /** Recognition strictness. */
    val precision: Precision get() = Precision.byId(precisionId)

    /** The spell colors to play with: a locked effect falls back to the spell's color choice. */
    val spellPalette: SpellPalette get() = gear.theme.under(
        SpellPalette(
            spellLooks.looks.mapValues { (_, l) -> if (effectUnlocked(l.effect)) l else l.copy(effect = ColorEffect.NONE) }
                .filterValues { !it.isDefault },
        ),
    )
    val level: Int get() = Progression.levelForXp(xp)
    /** The arena for AI and local duels: the saved choice, if it's still unlocked. */
    val arena: com.spellcast.duel.game.Arena get() = com.spellcast.duel.game.Arena.usable(arenaId, level)
    val graphics: com.spellcast.duel.game.GraphicsQuality get() = com.spellcast.duel.game.GraphicsQuality.byId(graphicsId)
    private val worn: com.spellcast.duel.remote.EventLook? get() = eventLook?.let { id -> com.spellcast.duel.remote.Remote.looks().firstOrNull { it.id == id } }
    val robeColor: Int get() = worn?.robe ?: WizardColors.robeColor(if (robeUnlocked(robe)) robe else 0)
    val glowColor: Int get() = worn?.glow ?: WizardColors.glowColor(if (glowUnlocked(glow)) glow else 0)
    fun robeUnlocked(i: Int) = i < WizardColors.FREE || "robe$i" in cosmetics
    fun glowUnlocked(i: Int) = i < WizardColors.FREE || "glow$i" in cosmetics ||
        (WizardColors.megaBossOfGlow(i)?.let { bossDefeated(it) } == true)

    /** Today's challenge (null until it is generated for [today]). */
    fun daily(today: Long): DailyChallenge? {
        if (dailyDay != today) return null
        val k = ChallengeKind.entries.firstOrNull { it.name == dailyKind } ?: return null
        return DailyChallenge(today, k, dailyGoal, dailyCosmetic)
    }
    fun dailyDone(today: Long) = dailyDay == today && dailyComplete
    /** The streak still counts if the last challenge was done today or yesterday. */
    fun streakNow(today: Long) = if (dailyLastDone >= today - 1) dailyStreak else 0
    val accuracy: Int get() = if (castsAttempted == 0) 0 else castsRecognized * 100 / castsAttempted
    val favoriteSpell: Spell? get() = spellCounts.filterKeys { Spell.byId(it) != null }.maxByOrNull { it.value }?.key?.let { Spell.byId(it) }
    /** Unlocked by level, or early by beating the spell's boss. */
    fun isUnlocked(spell: Spell) = level >= spell.unlockLevel || Spell.bossUnlock(spell)?.let { bossDefeated(it) } == true ||
        Opened.spell(spell) in opened
    /** Spells unlocked early by a boss (below their level). */
    val bonusSpells: Set<Spell> get() = Spell.entries.filter { level < it.unlockLevel && isUnlocked(it) }.toSet()
    val unlockedSpells: List<Spell> get() = Spell.entries.filter { isUnlocked(it) }

    /** The Magic Shop upgrades this player fights with (only spells that are unlocked). */
    val upgrades: com.spellcast.duel.game.UpgradeSet
        get() = com.spellcast.duel.game.UpgradeSet(upgradeLevels.filterKeys { isUnlocked(it) })
    fun upgradeLevel(s: Spell): Int = upgradeLevels[s] ?: 0
    /** The free "reset upgrades" is available today. */
    fun canResetUpgrades(today: Long = java.time.LocalDate.now().toEpochDay()): Boolean = upgradeResetDay != today && boughtUpgrades
    /** Some upgrade levels were bought (gifted ones stay in a reset). */
    val boughtUpgrades: Boolean get() = upgradeLevels.any { (s, lv) -> lv > (giftedLevels[s]?.levels ?: 0) }

    /** Loadout [i]: its saved spells that are unlocked, topped up to seven with the classic spells. */
    fun loadout(i: Int): List<Spell> = Loadouts.sanitize(loadouts.getOrNull(i).orEmpty(), ::isUnlocked)
    fun loadoutName(i: Int): String = loadoutNames.getOrNull(i)?.takeIf { it.isNotBlank() } ?: Loadouts.defaultName(i)
    /** The spells equipped for battle. */
    val equipped: List<Spell> get() = loadout(activeLoadout.coerceIn(0, Loadouts.COUNT - 1))
    /** Spells unlocked but not yet introduced with the "new spell" screen. */
    val newSpells: List<Spell> get() = unlockedSpells.filter { !it.isClassic && it.id !in seenSpells }
    /** Earned by defeating the Ancient Dragon. */
    val dragonSlayer: Boolean get() = chapterDone(Chapter.ELEMENTS)
    /** Chapters whose final boss was defeated. */
    fun chapterDone(c: Chapter): Boolean = c.finalBoss?.let { bossDefeated(it) } ?: false
    /** Every title this player may show, chapters first: earned by playing, or received. */
    val ownedTitles: List<Titles.Title> get() = Titles.all.filter { titleEarned(it) || Opened.title(it) in opened }
    val allTitles: List<String> get() = ownedTitles.map { it.text }
    private fun titleEarned(t: Titles.Title): Boolean = when {
        t.chapter != null -> chapterDone(t.chapter)
        t.mega != null -> bossDefeated(t.mega)
        t == Titles.RUSH -> rushComplete
        t == Titles.HARD -> hardComplete
        t == Titles.RUSH_FULL -> rushFullComplete
        t == Titles.HARD_FULL -> hardFullComplete
        t == Titles.SLAYER -> megaSlayer
        else -> false
    }
    /** The "Mega Slayer" achievement: every mega boss defeated. */
    val megaSlayer: Boolean get() = Boss.megas.take(Boss.EXPANSION_MEGAS).all { bossDefeated(it) }
    /**
     * The title shown: the chosen one, or the highest there is (the whole Hard Mode, the Master of
     * Magic (The Void), the classic Hard Mode, the Boss Rush, then the last chapter completed).
     */
    val shownTitle: Titles.Title? get() {
        val all = ownedTitles
        return all.firstOrNull { it.id == titleId } ?: Titles.ranked.firstOrNull { it in all }
            ?: all.lastOrNull { it.chapter != null } ?: all.lastOrNull()
    }
    val title: String? get() = shownTitle?.text
    /** The emoji shown next to the title. */
    val titleEmoji: String get() = shownTitle?.emoji ?: "🐉"
    /** The first 30 bosses beaten: Hard Mode and the Boss Rush open (the new chapters too). */
    val campaignComplete: Boolean get() = campaignProgress >= Boss.CLASSIC_COUNT
    /** Every boss of every chapter beaten. */
    val campaignAllComplete: Boolean get() = campaignProgress >= Boss.campaign.size
    /** Hard Mode and the Boss Rush can be played: after the first 30 bosses, or opened ahead of time. */
    val hardOpen: Boolean get() = campaignComplete || Opened.HARD in opened
    val rushOpen: Boolean get() = campaignComplete || Opened.RUSH in opened
    /** The classic 30 in Hard Mode (the original title), and all of them. */
    val hardComplete: Boolean get() = hardProgress >= Boss.CLASSIC_COUNT
    val hardFullComplete: Boolean get() = hardProgress >= Boss.EXPANSION_COUNT
    /** A full Boss Rush of the classic 30 (saves from before the new chapters count), and of all 54. */
    val rushComplete: Boolean get() = rushBest >= Boss.CLASSIC_COUNT
    val rushFullComplete: Boolean get() = rushBest >= Boss.EXPANSION_COUNT
    /** Hard Mode follows the campaign: a new-chapter boss needs its normal victory first. */
    fun hardUnlocked(b: Boss) = !b.isMega && hardOpen && b.index <= hardProgress && (b.index < Boss.CLASSIC_COUNT || bossDefeated(b))
    /**
     * The bosses of a full Boss Rush: every boss beaten in the campaign. A mode opened ahead of
     * time also has the first five chapters' bosses, beaten or not.
     */
    val rushBosses: List<Boss> get() = Boss.campaign.filter { bossDefeated(it) || (Opened.RUSH in opened && early(it)) }
    /** The short Boss Rush: the final boss of every chapter done. */
    val rushShortBosses: List<Boss> get() = Boss.finals.filter { bossDefeated(it) || (Opened.RUSH in opened && early(it)) }
    /** Mega Rush: every mega boss beaten, in chapter order (opens with two). */
    val rushMegaBosses: List<Boss> get() = Boss.megas.filter { bossDefeated(it) || (Opened.MEGA_RUSH in opened && early(it)) }
    val megaRushOpen: Boolean get() = megaWins >= 2 || Opened.MEGA_RUSH in opened
    private fun early(b: Boss) = b.chapter.ordinal < Boss.CLASSIC_COUNT / Boss.BOSSES_PER_CHAPTER
    fun hardDefeated(b: Boss) = !b.isMega && b.index < hardProgress
    /** A mega boss waits behind its chapter's final boss; the campaign bosses open in order. */
    fun bossUnlocked(b: Boss): Boolean = Opened.boss(b) in opened || when {
        b.isMega -> chapterDone(b.chapter)
        // Ahead of the journey: a whole chapter that was opened, or the boss after one beaten there.
        else -> b.index <= campaignProgress || Opened.chapter(b.chapter) in opened || Boss.campaign.getOrNull(b.index - 1)?.let { bossStars.containsKey(it) } == true
    }
    /** Beaten: before the point the journey reached, or (mega bosses, bosses opened ahead of time) with stars, only saved for a victory. */
    fun bossDefeated(b: Boss) = (!b.isMega && b.index < campaignProgress) || bossStars.containsKey(b)
    /** Campaign bosses beaten. */
    val bossesBeaten: Int get() = Boss.campaign.count { bossDefeated(it) }
    /** Mega bosses defeated. */
    val megaWins: Int get() = Boss.megas.count { bossDefeated(it) }
    /** A chapter opens when the previous chapter's final boss is beaten (or when anything in it was opened ahead of time). */
    fun chapterUnlocked(c: Chapter): Boolean = c.bosses.isNotEmpty() && (c.bosses.any { bossUnlocked(it) } || bossUnlocked(c.mega))
    /** Stars for [b] (bosses beaten before stars existed count as 1). */
    fun stars(b: Boss): Int = if (!bossDefeated(b)) 0 else (bossStars[b] ?: 1).coerceIn(1, 3)
    val totalStars: Int get() = Boss.campaign.sumOf { stars(it) }
    fun lossStreak(b: Boss): Int = bossLossStreak[b] ?: 0
    /** Easy mode is offered after three losses in a row. */
    fun easyOffered(b: Boss): Boolean = lossStreak(b) >= Boss.EASY_AFTER_LOSSES
}

/** Whole-number balances that never overflow and never go below zero. */
object Amounts {
    /** [a] + [b], held between 0 and the largest Long. */
    fun add(a: Long, b: Long): Long {
        val r = a + b
        // Both have the same sign and the sum has the other one: it went past the end.
        if (((a xor r) and (b xor r)) < 0) return if (a < 0) 0L else Long.MAX_VALUE
        return r.coerceAtLeast(0L)
    }
}

/** Upgrade levels of one spell that were a gift, and what buying them would have cost (never paid back). */
data class GiftedLevels(val levels: Int, val worth: Long) {
    companion object {
        fun encode(m: Map<Spell, GiftedLevels>): String = m.entries.joinToString(",") { "${it.key.id}:${it.value.levels}:${it.value.worth}" }
        fun decode(s: String?): Map<Spell, GiftedLevels> = s.orEmpty().split(",").mapNotNull { part ->
            val f = part.split(":")
            val spell = f[0].toIntOrNull()?.let { Spell.byId(it) }
            val levels = f.getOrNull(1)?.toIntOrNull(); val worth = f.getOrNull(2)?.toLongOrNull()
            if (spell == null || levels == null || worth == null || levels <= 0 || worth < 0) null else spell to GiftedLevels(levels, worth)
        }.toMap()
    }
}

/** Keys of things opened ahead of time ([Profile.opened]). Saved: never change them. */
object Opened {
    const val HARD = "mHard"
    const val RUSH = "mRush"
    const val MEGA_RUSH = "mMegaRush"
    val modes = listOf(HARD, RUSH, MEGA_RUSH)
    fun boss(b: Boss) = "b" + b.name
    fun chapter(c: Chapter) = "c" + c.name
    fun spell(s: Spell) = "s${s.id}"
    fun title(t: Titles.Title) = "t" + t.id
    val everything: Set<String> get() = modes.toSet() + Chapter.entries.map { chapter(it) } + Boss.megas.map { boss(it) } +
        Spell.entries.map { spell(it) } + Titles.all.map { title(it) }
}

/** Every title in the game. Ids are saved and sent, so they never change. */
object Titles {
    /** [number] is the id in its compact form: chapters from 0, mega bosses from 64, the rest from 128. */
    class Title(val id: String, val number: Int, val text: String, val emoji: String, val chapter: Chapter? = null, val mega: Boss? = null)

    val chapters: List<Title> = Chapter.entries.map { Title("c${it.ordinal}", it.ordinal, it.title, it.emoji, chapter = it) }
    val RUSH = Title("rush", 128, RUSH_TITLE, "⚔")
    val HARD = Title("hard", 129, HARD_TITLE, "💀")
    val RUSH_FULL = Title("rushFull", 130, RUSH_FULL_TITLE, "⚔")
    val HARD_FULL = Title("hardFull", 131, HARD_FULL_TITLE, "👑")
    val megas: List<Title> = Boss.megas.mapNotNull { b -> b.megaTitle?.let { Title("g${b.chapter.ordinal}", 64 + b.chapter.ordinal, it, b.chapter.emoji, mega = b) } }
    val SLAYER = Title("slayer", 132, Boss.MEGA_SLAYER_TITLE, "☠")
    val all: List<Title> = chapters + listOf(RUSH, HARD, RUSH_FULL, HARD_FULL) + megas + SLAYER
    /** The highest first (chapter and mega boss titles come after these). */
    val ranked: List<Title> = listOf(SLAYER, HARD_FULL, chapters[Chapter.STARS.ordinal], HARD, RUSH_FULL, RUSH)
    fun byNumber(n: Int): Title? = all.firstOrNull { it.number == n }
}

val HARD_TITLE = tr(R.string.profile_legend_of_chaos)
/** All 54 bosses in Hard Mode. */
val HARD_FULL_TITLE = tr(R.string.profile_legend_of_eternity)

/** The player's own drawings of spells, stored as text ("id:x,y x,y;x,y ...", one spell a line). */
object PersonalShapes {
    /** Drawings kept per spell (the newest ones). */
    const val MAX_PER_SPELL = 5
    /** A spell needs at least this many drawings before the screen says it learned it. */
    const val MIN_PER_SPELL = 3
    private const val POINTS = 40

    /** Fits a stroke into the unit square (keeping its proportions) with [POINTS] points. */
    fun normalize(stroke: List<Pt>): List<Pt> {
        val pts = com.spellcast.duel.recognition.DollarRecognizer.resample(stroke, POINTS)
        val b = com.spellcast.duel.recognition.DollarRecognizer.bounds(pts)
        val size = maxOf(b[2] - b[0], b[3] - b[1], 1e-3f)
        return pts.map { Pt(((it.x - b[0]) / size).coerceIn(0f, 1f), ((it.y - b[1]) / size).coerceIn(0f, 1f)) }
    }

    fun encode(all: Map<Spell, List<List<Pt>>>): String = all.entries.filter { it.value.isNotEmpty() }.joinToString("\n") { (s, list) ->
        "${s.id}:" + list.joinToString(";") { st -> st.joinToString(" ") { "${(it.x * 1000).toInt()},${(it.y * 1000).toInt()}" } }
    }

    fun decode(text: String?): Map<Spell, List<List<Pt>>> {
        if (text.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<Spell, List<List<Pt>>>()
        for (line in text.split('\n')) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val spell = line.substring(0, colon).toIntOrNull()?.let { Spell.byId(it) } ?: continue
            val strokes = line.substring(colon + 1).split(';').mapNotNull { st ->
                st.trim().split(' ').mapNotNull { p ->
                    val xy = p.split(',')
                    val x = xy.getOrNull(0)?.toIntOrNull()
                    val y = xy.getOrNull(1)?.toIntOrNull()
                    if (x == null || y == null) null else Pt(x / 1000f, y / 1000f)
                }.takeIf { it.size >= 4 }
            }.takeLast(MAX_PER_SPELL)
            if (strokes.isNotEmpty()) out[spell] = strokes
        }
        return out
    }
}

/** The player's spell loadouts ("ספר הלחשים שלי"). */
object Loadouts {
    const val COUNT = 3
    fun defaultName(i: Int) = tr(R.string.profile_loadout_x, i + 1)

    /**
     * The saved ids that are real, unlocked and distinct (at most seven), topped up so there are
     * always exactly seven. Empty slots (a spell that was removed from the game, like Wind Blade
     * and Water Wave, or one that is locked) are filled with unlocked classic spells first, then
     * other unlocked spells in unlock order, and only then with classic spells.
     */
    fun sanitize(ids: List<Int>, unlocked: (Spell) -> Boolean): List<Spell> {
        val out = ids.mapNotNull { Spell.byId(it) }.filter(unlocked).distinct().take(Spell.LOADOUT_SIZE).toMutableList()
        if (ids.isNotEmpty()) {
            val fill = Spell.classic.filter(unlocked) + Spell.entries.filter { !it.isClassic && unlocked(it) }.sortedBy { it.unlockLevel }
            for (c in fill) if (out.size < Spell.LOADOUT_SIZE && c !in out) out.add(c)
        }
        for (c in Spell.classic) if (out.size < Spell.LOADOUT_SIZE && c !in out) out.add(c)
        return out
    }

    fun encode(all: List<List<Int>>): String = all.joinToString("|") { it.joinToString(",") }
    fun decode(s: String?): List<List<Int>> =
        s?.split("|")?.take(COUNT)?.map { part -> part.split(",").mapNotNull { it.toIntOrNull() } } ?: emptyList()
}

/** One line of the Survival high-score table. [day] is the local date as epoch days. */
data class SurvivalScore(val name: String, val score: Int, val wave: Int, val day: Long) {
    companion object {
        const val TABLE_SIZE = 10

        fun encode(list: List<SurvivalScore>): String =
            list.joinToString("\n") { "${it.name.replace('\t', ' ').replace('\n', ' ')}\t${it.score}\t${it.wave}\t${it.day}" }

        fun decode(s: String?): List<SurvivalScore> {
            if (s.isNullOrEmpty()) return emptyList()
            return s.split('\n').mapNotNull { line ->
                val f = line.split('\t')
                if (f.size < 4) null
                else runCatching { SurvivalScore(f[0], f[1].toInt(), f[2].toInt(), f[3].toLong()) }.getOrNull()
            }.sortedByDescending { it.score }.take(TABLE_SIZE)
        }

        /** Adds [e] to the table; returns the new table and its place (1..10, or 0 if it didn't make it). */
        fun insert(list: List<SurvivalScore>, e: SurvivalScore): Pair<List<SurvivalScore>, Int> {
            if (e.score <= 0) return list to 0
            val all = (list + e).sortedByDescending { it.score }
            val top = all.take(TABLE_SIZE)
            val rank = top.indexOfFirst { it === e }
            return top to rank + 1
        }
    }
}
val RUSH_TITLE = tr(R.string.profile_battle_survivor)
/** All 54 bosses in one Boss Rush. */
val RUSH_FULL_TITLE = tr(R.string.profile_all_time_champion)

object Progression {
    const val MAX_LEVEL = 60

    /** XP needed to go from [level] to level + 1. */
    fun xpForNext(level: Int): Int = 80 + 30 * (level - 1)

    fun totalXpForLevel(level: Int): Long {
        var total = 0L
        for (l in 1 until level) total += xpForNext(l)
        return total
    }

    fun levelForXp(xp: Long): Int {
        var level = 1
        while (level < MAX_LEVEL && xp >= totalXpForLevel(level + 1)) level++
        return level
    }

    /** Progress inside the current level, 0..1. */
    fun levelProgress(xp: Long): Float {
        val l = levelForXp(xp)
        if (l >= MAX_LEVEL) return 1f
        val base = totalXpForLevel(l)
        return (xp - base).toFloat() / xpForNext(l)
    }
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "spellcast_profile")

/** Persists the profile, stats and settings with Jetpack DataStore. */
class ProfileRepository(private val context: Context, private val store: DataStore<Preferences> = context.dataStore) {
    companion object {
        /** The current save format; see [migrate]. */
        const val SAVE_VERSION = 6

        /** What levels 1..5 cost before upgrades became unlimited (save version 3). */
        private val OLD_UPGRADE_COSTS = intArrayOf(100, 250, 500, 900, 1500)

        /** Points to give back when the old five-level prices became the new, cheaper curve. */
        fun upgradeRefund(levels: Map<com.spellcast.duel.game.Spell, Int>): Long = levels.values.sumOf { lv ->
            val old = OLD_UPGRADE_COSTS.take(lv.coerceIn(0, OLD_UPGRADE_COSTS.size)).sum()
            (old - com.spellcast.duel.game.SpellUpgrades.spent(lv)).coerceAtLeast(0L)
        }

        /** Magic points an existing player starts with: half of the XP earned before the shop existed. */
        fun startingMagicPoints(totalXp: Long): Long = totalXp / 2
    }

    private object K {
        val NAME = stringPreferencesKey("name")
        val ROBE = intPreferencesKey("robe")
        val GLOW = intPreferencesKey("glow")
        val XP = longPreferencesKey("xp")
        val WINS = intPreferencesKey("wins")
        val LOSSES = intPreferencesKey("losses")
        val ATTEMPTS = intPreferencesKey("casts_attempted")
        val RECOGNIZED = intPreferencesKey("casts_recognized")
        val COUNTS = stringPreferencesKey("spell_counts")
        val INPUT = stringPreferencesKey("input_mode")
        val SOUND = booleanPreferencesKey("sound")
        val MUSIC = booleanPreferencesKey("music")
        val MUSIC_VOL = floatPreferencesKey("music_volume")
        val SFX_VOL = floatPreferencesKey("sfx_volume")
        val VOICE_VOL = floatPreferencesKey("voice_volume")
        val UI_VOL = floatPreferencesKey("ui_volume")
        val HAPTICS = booleanPreferencesKey("haptics")
        val TILT = booleanPreferencesKey("tilt")
        val DEBUG = booleanPreferencesKey("debug")
        val ARENA = intPreferencesKey("arena")
        val GRAPHICS = intPreferencesKey("graphics_quality")
        val CREATED = booleanPreferencesKey("created")
        val COMBOS = stringPreferencesKey("discovered_combos")
        val COMBO_COUNTS = stringPreferencesKey("combo_counts")
        val CAMPAIGN = intPreferencesKey("campaign_progress")
        val BOSS_WINS = intPreferencesKey("boss_wins")
        val BOSS_STARS = stringPreferencesKey("boss_stars")
        val BOSS_LOSSES = stringPreferencesKey("boss_losses")
        val HARD = intPreferencesKey("hard_progress")
        val RUSH_BEST = intPreferencesKey("rush_best")
        val RUSH_TIME = intPreferencesKey("rush_best_seconds")
        val RUSH_SHORT_BEST = intPreferencesKey("rush_short_best")
        val RUSH_SHORT_TIME = intPreferencesKey("rush_short_time")
        val RUSH_MEGA_BEST = intPreferencesKey("rush_mega_best")
        val RUSH_MEGA_TIME = intPreferencesKey("rush_mega_time")
        val SURVIVAL = stringPreferencesKey("survival_scores")
        val D_DAY = longPreferencesKey("daily_day")
        val D_KIND = stringPreferencesKey("daily_kind")
        val D_GOAL = intPreferencesKey("daily_goal")
        val D_COSMETIC = booleanPreferencesKey("daily_cosmetic")
        val D_PROGRESS = intPreferencesKey("daily_progress")
        val D_DONE = booleanPreferencesKey("daily_done")
        val D_STREAK = intPreferencesKey("daily_streak")
        val D_LAST = longPreferencesKey("daily_last_done")
        val D_BEST = intPreferencesKey("daily_best_streak")
        val COSMETICS = stringPreferencesKey("cosmetics")
        val LOADOUTS = stringPreferencesKey("loadouts")
        val LOADOUT_NAMES = stringPreferencesKey("loadout_names")
        val LOADOUT_ACTIVE = intPreferencesKey("loadout_active")
        val SEEN_SPELLS = stringPreferencesKey("seen_spells")
        val GEAR_HAT = intPreferencesKey("gear_hat")
        val GEAR_ROBE = intPreferencesKey("gear_robe")
        val GEAR_STAFF = intPreferencesKey("gear_staff")
        val GEAR_AURA = intPreferencesKey("gear_aura")
        val GEAR_TRAIL = intPreferencesKey("gear_trail")
        val GEAR_VICTORY = intPreferencesKey("gear_victory")
        val GEAR_THEME = intPreferencesKey("gear_theme")
        val GEAR_SEEN = stringPreferencesKey("gear_seen")
        val GEAR_OWNED = stringPreferencesKey("gear_owned")
        val HERO_ID = intPreferencesKey("hero_id")
        val HERO_VARIANT = intPreferencesKey("hero_variant")
        val SPELL_COLORS = stringPreferencesKey("spell_colors")
        val PRECISION = intPreferencesKey("precision")
        val MY_SHAPES = stringPreferencesKey("my_shapes")
        val SAVE_VERSION = intPreferencesKey("save_version")
        // Balances. Up to save version 5 they were Ints under the same names: read them with [amount].
        val MAGIC_POINTS = longPreferencesKey("magic_points")
        val GOLD_COINS = longPreferencesKey("gold_coins")
        val SAVED_FIGHT = stringPreferencesKey("saved_fight")
        fun rushSave(m: com.spellcast.duel.game.RushMode) = stringPreferencesKey("rush_save_" + m.key)
        val SEEN_CREATURES = stringPreferencesKey("seen_creatures")
        val SEEN_STORIES = stringPreferencesKey("seen_stories")
        val WEEKLY_DONE = stringPreferencesKey("weekly_done")
        val UPGRADES = stringPreferencesKey("spell_upgrades")
        val UPGRADE_RESET = longPreferencesKey("upgrade_reset_day")
        val FAIR_PLAY = booleanPreferencesKey("fair_play")
        val OPENED = stringPreferencesKey("opened")
        val USED_CODES = stringPreferencesKey("codes_used")
        val FRIEND_CARD = stringPreferencesKey("friend_card")
        val FRIENDS = stringPreferencesKey("friends")
        val UPGRADE_GIFTS = stringPreferencesKey("upgrade_gifts")
        val TITLE = stringPreferencesKey("title_id")
        val EVENT_LOOK = stringPreferencesKey("event_look")
        val EVENT_ARENA = stringPreferencesKey("event_arena")
    }

    /** A balance: whole numbers of either size (an older save has Ints); null when it isn't there. */
    private fun Preferences.amount(k: Preferences.Key<Long>): Long? = when (val v = asMap()[k]) {
        null -> null
        is Long -> v.coerceAtLeast(0L)
        is Int -> v.toLong().coerceAtLeast(0L)
        else -> throw ClassCastException("${k.name} is not a whole number")
    }

    /** Adds [more] (or, when negative, takes it) from balance [k]: never below zero, never past the largest Long. */
    private fun androidx.datastore.preferences.core.MutablePreferences.add(k: Preferences.Key<Long>, more: Long): Long {
        val sum = Amounts.add(amount(k) ?: 0L, more)
        this[k] = sum
        return sum
    }

    /** The profile exactly as saved (never the everything-open view). */
    val savedProfile: Flow<Profile> = store.data.map { read(it) }

    /** The saved profile (the profile extras may show it with everything open; the save never changes for that). */
    val profile: Flow<Profile> = combine(store.data, com.spellcast.duel.diag.Extras.active, com.spellcast.duel.diag.Extras.cfg) { prefs, _, _ ->
        val p = read(prefs)
        if (com.spellcast.duel.diag.Extras.live.allOpen.on) p.everythingOpen() else p
    }

    private fun read(p: Preferences): Profile =
        Profile(
            name = p[K.NAME] ?: tr(R.string.groupbattlescreen_wizard),
            robe = p[K.ROBE] ?: 0,
            glow = p[K.GLOW] ?: 0,
            xp = p.amount(K.XP) ?: 0L,
            wins = p[K.WINS] ?: 0,
            losses = p[K.LOSSES] ?: 0,
            castsAttempted = p[K.ATTEMPTS] ?: 0,
            castsRecognized = p[K.RECOGNIZED] ?: 0,
            spellCounts = decodeCounts(p[K.COUNTS]),
            inputMode = p[K.INPUT]?.let { runCatching { InputMode.valueOf(it) }.getOrNull() } ?: InputMode.AUTO,
            // Saves from before the volume sliders only have on/off switches.
            musicVolume = p[K.MUSIC_VOL] ?: if (p[K.MUSIC] == false) 0f else DEFAULT_MUSIC_VOLUME,
            sfxVolume = p[K.SFX_VOL] ?: if (p[K.SOUND] == false) 0f else DEFAULT_SFX_VOLUME,
            voiceVolume = p[K.VOICE_VOL] ?: if (p[K.SOUND] == false) 0f else DEFAULT_VOICE_VOLUME,
            uiVolume = p[K.UI_VOL] ?: p[K.SFX_VOL]?.coerceAtMost(DEFAULT_UI_VOLUME) ?: if (p[K.SOUND] == false) 0f else DEFAULT_UI_VOLUME,
            haptics = p[K.HAPTICS] ?: true,
            tilt = p[K.TILT] ?: true,
            debug = p[K.DEBUG] ?: false,
            arenaId = p[K.ARENA] ?: 0,
            graphicsId = p[K.GRAPHICS] ?: 2,
            created = p[K.CREATED] ?: false,
            discoveredCombos = decodeCombos(p[K.COMBOS]),
            comboCounts = comboCountsOf(decodeCombos(p[K.COMBOS]), p[K.COMBO_COUNTS]),
            campaignProgress = (p[K.CAMPAIGN] ?: 0).coerceIn(0, Boss.campaign.size),
            bossWins = p[K.BOSS_WINS] ?: 0,
            bossStars = decodeBossMap(p[K.BOSS_STARS]),
            bossLossStreak = decodeBossMap(p[K.BOSS_LOSSES]),
            hardProgress = (p[K.HARD] ?: 0).coerceIn(0, Boss.campaign.size),
            rushBest = (p[K.RUSH_BEST] ?: 0).coerceIn(0, Boss.campaign.size),
            rushBestSeconds = p[K.RUSH_TIME] ?: 0,
            rushShortBest = (p[K.RUSH_SHORT_BEST] ?: 0).coerceIn(0, Boss.finals.size),
            rushShortSeconds = p[K.RUSH_SHORT_TIME] ?: 0,
            rushMegaBest = (p[K.RUSH_MEGA_BEST] ?: 0).coerceIn(0, Boss.megas.size),
            rushMegaSeconds = p[K.RUSH_MEGA_TIME] ?: 0,
            survivalScores = SurvivalScore.decode(p[K.SURVIVAL]),
            dailyDay = p[K.D_DAY] ?: -1,
            dailyKind = p[K.D_KIND],
            dailyGoal = p[K.D_GOAL] ?: 1,
            dailyCosmetic = p[K.D_COSMETIC] ?: false,
            dailyProgress = p[K.D_PROGRESS] ?: 0,
            dailyComplete = p[K.D_DONE] ?: false,
            dailyStreak = p[K.D_STREAK] ?: 0,
            dailyLastDone = p[K.D_LAST] ?: -10,
            dailyBestStreak = p[K.D_BEST] ?: 0,
            cosmetics = p[K.COSMETICS]?.split(',')?.filter { it.isNotEmpty() }?.toSet() ?: emptySet(),
            loadouts = Loadouts.decode(p[K.LOADOUTS]),
            loadoutNames = p[K.LOADOUT_NAMES]?.split('\t').orEmpty(),
            activeLoadout = (p[K.LOADOUT_ACTIVE] ?: 0).coerceIn(0, Loadouts.COUNT - 1),
            seenSpells = p[K.SEEN_SPELLS]?.split(',')?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            hatId = p[K.GEAR_HAT] ?: 0,
            robeStyleId = p[K.GEAR_ROBE] ?: 0,
            staffId = p[K.GEAR_STAFF] ?: 0,
            auraId = p[K.GEAR_AURA] ?: 0,
            trailId = p[K.GEAR_TRAIL] ?: 0,
            victoryId = p[K.GEAR_VICTORY] ?: 0,
            themeId = p[K.GEAR_THEME] ?: 0,
            heroId = p[K.HERO_ID] ?: 0,
            heroVariant = p[K.HERO_VARIANT] ?: 0,
            seenGear = p[K.GEAR_SEEN]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            ownedGear = p[K.GEAR_OWNED]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            spellLooks = SpellPalette.decode(p[K.SPELL_COLORS]),
            precisionId = (p[K.PRECISION] ?: 0).coerceIn(0, Precision.entries.size - 1),
            customShapes = PersonalShapes.decode(p[K.MY_SHAPES]),
            magicPoints = p.amount(K.MAGIC_POINTS) ?: 0L,
            goldCoins = p.amount(K.GOLD_COINS) ?: 0L,
            savedFight = com.spellcast.duel.game.FightSave.summary(p[K.SAVED_FIGHT]),
            rushSaves = com.spellcast.duel.game.RushMode.entries.mapNotNull { m ->
                com.spellcast.duel.game.RushSave.summary(p[K.rushSave(m)])?.takeIf { it.mode == m }?.let { m to it }
            }.toMap(),
            seenCreatures = p[K.SEEN_CREATURES]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            seenStories = p[K.SEEN_STORIES]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            weeklyDone = p[K.WEEKLY_DONE]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            upgradeLevels = com.spellcast.duel.game.UpgradeSet.decode(p[K.UPGRADES]),
            upgradeResetDay = p[K.UPGRADE_RESET] ?: -10L,
            fairPlay = p[K.FAIR_PLAY] ?: false,
            opened = p[K.OPENED]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            usedCodes = p[K.USED_CODES]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            friendCard = p[K.FRIEND_CARD].orEmpty(),
            friends = com.spellcast.duel.net.online.Friend.decode(p[K.FRIENDS]),
            giftedLevels = GiftedLevels.decode(p[K.UPGRADE_GIFTS]),
            titleId = p[K.TITLE]?.takeIf { it.isNotBlank() },
            eventLook = p[K.EVENT_LOOK]?.takeIf { it.isNotBlank() },
            eventArena = p[K.EVENT_ARENA]?.takeIf { it.isNotBlank() },
        )

    suspend fun saveIdentity(name: String, robe: Int, glow: Int) = store.edit {
        it[K.NAME] = name.trim().ifEmpty { tr(R.string.groupbattlescreen_wizard) }.take(16)
        it[K.ROBE] = robe
        it[K.GLOW] = glow
        it[K.CREATED] = true
    }

    /**
     * Brings an older save up to date; runs on every start and does nothing once the save is current.
     *  - 2: Wind Blade (10) and Water Wave (11) were removed: their loadout slots are refilled with
     *    other unlocked spells, and their combos and cast counts are dropped. Nothing was ever spent on
     *    spells, so there is nothing to refund.
     *  - 3: the Magic Shop: an existing player gets a starting balance of magic points from their total XP.
     *  - 4: unlimited upgrades: levels are kept, and what the old prices cost above the new ones comes back.
     *  - 5: gold coins: an existing player gets the coins their beaten bosses would have paid.
     *  - 6: XP, magic points and gold coins are Longs (the same values under the same names), and
     *    redeemed gift codes are part of the save.
     */
    suspend fun migrate() = store.edit { prefs ->
        val version = prefs[K.SAVE_VERSION] ?: 1
        if (version < 2) {
            val profile = read(prefs)
            val all = Loadouts.decode(prefs[K.LOADOUTS])
            if (all.any { ids -> ids.any { it in Spell.REMOVED_IDS } }) {
                prefs[K.LOADOUTS] = Loadouts.encode(all.mapIndexed { i, ids -> if (ids.isEmpty()) ids else profile.loadout(i).map { it.id } })
            }
            prefs[K.COMBOS]?.let { prefs[K.COMBOS] = decodeCombos(it).joinToString(",") { c -> c.name } }
            prefs[K.COMBO_COUNTS]?.let {
                prefs[K.COMBO_COUNTS] = comboCountsOf(decodeCombos(prefs[K.COMBOS]), it).entries.joinToString(",") { e -> "${e.key.name}:${e.value}" }
            }
            prefs[K.COUNTS]?.let { prefs[K.COUNTS] = decodeCounts(it).filterKeys { id -> Spell.byId(id) != null }.entries.joinToString(",") { e -> "${e.key}:${e.value}" } }
        }
        // First, so everything below can count on it.
        for (k in listOf(K.XP, K.MAGIC_POINTS, K.GOLD_COINS)) prefs.amount(k)?.let { prefs[k] = it }
        if (version < 3 && prefs[K.MAGIC_POINTS] == null) {
            prefs[K.MAGIC_POINTS] = startingMagicPoints(prefs[K.XP] ?: 0L)
        }
        if (version in 3 until 4) {
            // Unlimited upgrades: the levels stay, and the difference to the new prices comes back.
            val refund = upgradeRefund(com.spellcast.duel.game.UpgradeSet.decode(prefs[K.UPGRADES]))
            if (refund > 0) prefs.add(K.MAGIC_POINTS, refund)
        }
        if (version < 5 && prefs[K.GOLD_COINS] == null) {
            prefs[K.GOLD_COINS] = com.spellcast.duel.game.Coins.backfill(decodeBossMap(prefs[K.BOSS_STARS]), (prefs[K.CAMPAIGN] ?: 0).coerceIn(0, Boss.campaign.size)).toLong()
        }
        // Also after loading a file: codes used on this phone stay used.
        val before = com.spellcast.duel.remote.Gifts.usedBefore(context)
        if (before.isNotEmpty()) prefs[K.USED_CODES] = (read(prefs).usedCodes + before).joinToString(",")
        prefs[K.SAVE_VERSION] = SAVE_VERSION
    }

    /** What friends find this player by; made when online play is first opened, so a save that never was there stays as it is. */
    suspend fun makeFriendCard() = store.edit { prefs -> if (prefs[K.FRIEND_CARD] == null) prefs[K.FRIEND_CARD] = com.spellcast.duel.net.online.Friend.newCard() }

    /** Played with online just now: first in the list of recent friends. */
    suspend fun metFriend(card: String, name: String) = store.edit { prefs ->
        val f = com.spellcast.duel.net.online.Friend
        val others = f.decode(prefs[K.FRIENDS]).filter { it.card != card }
        prefs[K.FRIENDS] = f.encode((listOf(com.spellcast.duel.net.online.Friend(card, name.take(24), System.currentTimeMillis())) + others).take(f.MOST))
    }

    suspend fun forgetFriend(card: String) = store.edit { prefs ->
        val f = com.spellcast.duel.net.online.Friend
        prefs[K.FRIENDS] = f.encode(f.decode(prefs[K.FRIENDS]).filter { it.card != card })
    }

    /** Adds (or, when negative, takes) gold coins; returns the new balance. */
    suspend fun addCoins(amount: Long): Long {
        var total = 0L
        store.edit { total = it.add(K.GOLD_COINS, amount) }
        return total
    }
    suspend fun addCoins(amount: Int): Long = addCoins(amount.toLong())

    // ---- "חנות הקסם" ----

    /** What happened when buying an upgrade. */
    enum class BuyResult { BOUGHT, NOT_ENOUGH, LOCKED }

    /**
     * Buys a shop item for [price] magic points (the daily deal's price, or the full one). It is
     * marked as seen, since the player just chose it.
     */
    suspend fun buyGear(item: GearItem, price: Int): BuyResult {
        var result = BuyResult.LOCKED
        store.edit { prefs ->
            val profile = read(prefs)
            if (item.unlock !is GearUnlock.Shop || profile.gearUnlocked(item)) { result = BuyResult.LOCKED; return@edit }
            if (profile.magicPoints < price) { result = BuyResult.NOT_ENOUGH; return@edit }
            prefs[K.GEAR_OWNED] = (profile.ownedGear + item.key).joinToString(",")
            prefs[K.GEAR_SEEN] = (profile.seenGear + item.key).joinToString(",")
            prefs[K.MAGIC_POINTS] = profile.magicPoints - price
            result = BuyResult.BOUGHT
        }
        return result
    }

    /** Keeps a boss fight for later ("שמור ויצא"), replacing any fight kept before. */
    /** Sets level points, magic points, gold coins and spell upgrade levels directly (the profile extras). */
    suspend fun setStats(xp: Long? = null, magicPoints: Long? = null, goldCoins: Long? = null, upgrades: Map<Spell, Int>? = null) {
        store.edit { prefs ->
            xp?.let { prefs[K.XP] = it.coerceAtLeast(0L) }
            magicPoints?.let { prefs[K.MAGIC_POINTS] = it.coerceAtLeast(0L) }
            goldCoins?.let { prefs[K.GOLD_COINS] = it.coerceAtLeast(0L) }
            if (upgrades != null) {
                val set = com.spellcast.duel.game.UpgradeSet(upgrades)
                if (set.levels.isEmpty()) prefs.remove(K.UPGRADES) else prefs[K.UPGRADES] = set.encode()
                prefs.remove(K.UPGRADE_GIFTS)
            }
        }
    }

    /** The whole save as JSON (every stored value with its type), for a backup. */
    suspend fun exportSave(): String {
        val prefs = store.data.first()
        return SaveDump.write(prefs.asMap().mapKeys { it.key.name })
    }

    /** Replaces the whole save with a backup from [exportSave]; false (and nothing changed) when it can't be read. */
    suspend fun importSave(json: String): Boolean {
        val values = SaveDump.read(json) ?: return false
        return try {
            store.edit { prefs ->
                val used = read(prefs).usedCodes
                fill(prefs, values)
                // Loading a file never makes a gift code new again.
                if (used.isNotEmpty()) prefs[K.USED_CODES] = (used + read(prefs).usedCodes).joinToString(",")
                // Read it once: a value of the wrong kind throws here, and nothing is stored.
                read(prefs)
            }
            // A file from an older version goes through the same steps as an update of the app.
            migrate()
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    private fun fill(prefs: androidx.datastore.preferences.core.MutablePreferences, values: Map<String, Any>) {
        prefs.clear()
        for ((k, v) in values) when (v) {
            is Int -> prefs[intPreferencesKey(k)] = v
            is Long -> prefs[longPreferencesKey(k)] = v
            is Float -> prefs[floatPreferencesKey(k)] = v
            is Boolean -> prefs[booleanPreferencesKey(k)] = v
            is String -> prefs[stringPreferencesKey(k)] = v
        }
    }

    /** What a save file holds, without loading it. */
    sealed class SaveFile {
        object Bad : SaveFile()
        object Newer : SaveFile()
        data class Good(val profile: Profile) : SaveFile()
    }

    fun peek(json: String): SaveFile {
        val values = SaveDump.read(json) ?: return SaveFile.Bad
        // Every real save has a name (it is asked for before anything else) and knows its version.
        if (values[K.NAME.name] !is String) return SaveFile.Bad
        if ((values[K.SAVE_VERSION.name] as? Int ?: 1) > SAVE_VERSION) return SaveFile.Newer
        return try {
            val prefs = androidx.datastore.preferences.core.mutablePreferencesOf()
            fill(prefs, values)
            SaveFile.Good(read(prefs))
        } catch (e: Exception) {
            SaveFile.Bad
        }
    }

    /** Erases the whole save (a new player, as on a fresh install). Only the used gift codes stay used. */
    suspend fun resetSave() {
        store.edit {
            val used = it[K.USED_CODES]
            it.clear()
            if (used != null) it[K.USED_CODES] = used
        }
    }

    /**
     * Opens a gift: everything in [pack] and the fact that code [key] was used are written in one
     * step, so the save holds all of it or (if the app closes first) none of it. Returns each reward
     * and whether the player already had it, or null when the code was used before.
     */
    suspend fun redeem(key: String, pack: com.spellcast.duel.remote.Pack): List<com.spellcast.duel.remote.Gifts.Given>? {
        var given: List<com.spellcast.duel.remote.Gifts.Given>? = null
        store.edit { prefs ->
            val p = read(prefs)
            if (key in p.usedCodes || key in com.spellcast.duel.remote.Gifts.usedBefore(context)) { given = null; return@edit }
            val all = pack.rewards().map { com.spellcast.duel.remote.Gifts.Given(it, it.owned(p)) }
            prefs.add(K.GOLD_COINS, pack.coins.coerceAtLeast(0L))
            prefs.add(K.MAGIC_POINTS, pack.points.coerceAtLeast(0L))
            // The levels come on top of the XP; the bar inside the level stays as full as it was.
            var xp = Amounts.add(p.xp, pack.xp.coerceAtLeast(0L))
            val level = Progression.levelForXp(xp)
            val up = (level + pack.addLevels.coerceIn(0, Progression.MAX_LEVEL)).coerceAtMost(Progression.MAX_LEVEL)
            if (up > level) xp += Progression.totalXpForLevel(up) - Progression.totalXpForLevel(level)
            xp = maxOf(xp, Progression.totalXpForLevel(pack.toLevel.coerceIn(1, Progression.MAX_LEVEL)))
            prefs[K.XP] = xp
            if (pack.items.isNotEmpty()) prefs[K.GEAR_OWNED] = (p.ownedGear + pack.items).joinToString(",")
            if (pack.colors.isNotEmpty()) prefs[K.COSMETICS] = (p.cosmetics + pack.colors).joinToString(",")
            if (pack.opened.isNotEmpty()) prefs[K.OPENED] = (p.opened + pack.opened).joinToString(",")
            val levels = p.upgradeLevels.toMutableMap()
            val gifts = p.giftedLevels.toMutableMap()
            for ((s, n) in pack.upgrades) {
                val from = levels[s] ?: 0
                val to = (from.toLong() + n.coerceAtLeast(0)).coerceAtMost(com.spellcast.duel.game.UpgradeSet.MAX_LEVEL.toLong()).toInt()
                if (to <= from) continue
                levels[s] = to
                val worth = com.spellcast.duel.game.SpellUpgrades.spent(to) - com.spellcast.duel.game.SpellUpgrades.spent(from)
                gifts[s] = (gifts[s] ?: GiftedLevels(0, 0L)).let { GiftedLevels(it.levels + to - from, it.worth + worth) }
            }
            if (levels != p.upgradeLevels) {
                prefs[K.UPGRADES] = com.spellcast.duel.game.UpgradeSet(levels).encode()
                prefs[K.UPGRADE_GIFTS] = GiftedLevels.encode(gifts)
            }
            // A title nobody saw yet is worn right away.
            all.firstOrNull { !it.had && it.reward is com.spellcast.duel.remote.Reward.Title }?.let { prefs[K.TITLE] = (it.reward as com.spellcast.duel.remote.Reward.Title).title.id }
            prefs[K.USED_CODES] = (p.usedCodes + key).joinToString(",")
            given = all
        }
        return given
    }

    /** Pays a weekly challenge's reward once; false when it was already claimed. */
    suspend fun claimWeekly(id: String, coins: Int, points: Int): Boolean {
        var paid = false
        store.edit {
            val done = it[K.WEEKLY_DONE]?.split(',')?.filter { s -> s.isNotBlank() }?.toSet() ?: emptySet()
            if (id.isBlank() || id in done) return@edit
            // Only the latest few ids are kept (old weeks never come back).
            it[K.WEEKLY_DONE] = (done.toList().takeLast(80) + id.replace(",", "")).joinToString(",")
            if (coins > 0) it.add(K.GOLD_COINS, coins.toLong())
            if (points > 0) it.add(K.MAGIC_POINTS, points.toLong())
            paid = true
        }
        return paid
    }

    suspend fun saveFight(json: String) = store.edit { it[K.SAVED_FIGHT] = json }

    /** Takes the kept fight out to play it: it is gone from the save from now on. */
    suspend fun takeSavedFight(): String? {
        var json: String? = null
        store.edit { json = it[K.SAVED_FIGHT]; it.remove(K.SAVED_FIGHT) }
        return json
    }

    suspend fun clearSavedFight() = store.edit { it.remove(K.SAVED_FIGHT) }

    /** Keeps a Boss Rush run of [mode] (its own slot; the single fight's save is untouched). */
    suspend fun saveRush(mode: com.spellcast.duel.game.RushMode, json: String) = store.edit { it[K.rushSave(mode)] = json }

    /** Takes the kept run of [mode] out to play it: it is gone from the save from now on. */
    suspend fun takeRushSave(mode: com.spellcast.duel.game.RushMode): String? {
        var json: String? = null
        store.edit { json = it[K.rushSave(mode)]; it.remove(K.rushSave(mode)) }
        return json
    }

    suspend fun clearRushSave(mode: com.spellcast.duel.game.RushMode) = store.edit { it.remove(K.rushSave(mode)) }

    /** Remembers story cards the player has read (they open by themselves only once). */
    suspend fun markStoriesSeen(keys: Collection<String>) = store.edit {
        val seen = it[K.SEEN_STORIES]?.split(',')?.filter { x -> x.isNotBlank() }?.toSet() ?: emptySet()
        it[K.SEEN_STORIES] = (seen + keys).joinToString(",")
    }

    /** Remembers survival creatures the player has met (their "new enemy" card won't show again). */
    suspend fun markCreaturesSeen(kinds: Collection<com.spellcast.duel.game.EnemyKind>) = store.edit {
        val seen = it[K.SEEN_CREATURES]?.split(',')?.filter { x -> x.isNotBlank() }?.toSet() ?: emptySet()
        it[K.SEEN_CREATURES] = (seen + kinds.map { k -> k.name }).joinToString(",")
    }

    /** Buys a coin-only wardrobe item with gold coins. */
    suspend fun buyWithCoins(item: GearItem): BuyResult {
        val price = (com.spellcast.duel.game.ShopPrice.of(item) as? com.spellcast.duel.game.ShopPrice.Coins)?.amount ?: return BuyResult.LOCKED
        return buyKeyWithCoins(item.key, price)
    }

    /** Buys a coin-only spell effect with gold coins. */
    suspend fun buyEffect(e: ColorEffect): BuyResult {
        val price = e.coinPrice ?: return BuyResult.LOCKED
        return buyKeyWithCoins(e.ownedKey, price)
    }

    /**
     * Buys every missing item of [items] at once for [price] (a set bundle, or a discounted skin),
     * in gold coins when [coins], else magic points. Each item must be sold in that currency.
     */
    suspend fun buyBundle(items: List<GearItem>, price: Int, coins: Boolean): BuyResult {
        var result = BuyResult.LOCKED
        store.edit { prefs ->
            val profile = read(prefs)
            val missing = items.filter { !profile.gearUnlocked(it) }
            val sold = items.all { if (coins) it.unlock is GearUnlock.Coins else it.unlock is GearUnlock.Shop }
            val full = missing.sumOf { com.spellcast.duel.game.GearBundle.listPrice(it) }
            if (missing.isEmpty() || !sold || price <= 0 || price > full) { result = BuyResult.LOCKED; return@edit }
            if ((if (coins) profile.goldCoins else profile.magicPoints) < price) { result = BuyResult.NOT_ENOUGH; return@edit }
            prefs[K.GEAR_OWNED] = (profile.ownedGear + missing.map { it.key }).joinToString(",")
            prefs[K.GEAR_SEEN] = (profile.seenGear + missing.map { it.key }).joinToString(",")
            if (coins) prefs[K.GOLD_COINS] = profile.goldCoins - price else prefs[K.MAGIC_POINTS] = profile.magicPoints - price
            result = BuyResult.BOUGHT
        }
        return result
    }

    private suspend fun buyKeyWithCoins(key: String, price: Int): BuyResult {
        var result = BuyResult.LOCKED
        store.edit { prefs ->
            val profile = read(prefs)
            if (key in profile.ownedGear) { result = BuyResult.LOCKED; return@edit }
            if (profile.goldCoins < price) { result = BuyResult.NOT_ENOUGH; return@edit }
            prefs[K.GEAR_OWNED] = (profile.ownedGear + key).joinToString(",")
            prefs[K.GEAR_SEEN] = (profile.seenGear + key).joinToString(",")
            prefs[K.GOLD_COINS] = profile.goldCoins - price
            result = BuyResult.BOUGHT
        }
        return result
    }

    /** Buys the next upgrade level of [spell] with magic points. */
    suspend fun buyUpgrade(spell: Spell): BuyResult {
        var result = BuyResult.LOCKED
        store.edit { prefs ->
            val profile = read(prefs)
            if (!profile.isUnlocked(spell)) { result = BuyResult.LOCKED; return@edit }
            val levels = profile.upgradeLevels.toMutableMap()
            val lv = levels[spell] ?: 0
            val cost = com.spellcast.duel.game.SpellUpgrades.cost(lv)
            result = when {
                profile.magicPoints < cost -> BuyResult.NOT_ENOUGH
                else -> {
                    levels[spell] = lv + 1
                    prefs[K.UPGRADES] = com.spellcast.duel.game.UpgradeSet(levels).encode()
                    prefs[K.MAGIC_POINTS] = profile.magicPoints - cost
                    BuyResult.BOUGHT
                }
            }
        }
        return result
    }

    /** The free daily reset: every point spent comes back. False if it was already used today. */
    suspend fun resetUpgrades(today: Long = java.time.LocalDate.now().toEpochDay()): Boolean {
        var ok = false
        store.edit { prefs ->
            val profile = read(prefs)
            if (!profile.canResetUpgrades(today)) return@edit
            // Levels that were a gift stay, and were never paid for.
            val gifts = profile.giftedLevels.filterKeys { it in profile.upgradeLevels }
            val refund = profile.upgradeLevels.values.sumOf { com.spellcast.duel.game.SpellUpgrades.spent(it) } - gifts.values.sumOf { it.worth }
            prefs.add(K.MAGIC_POINTS, refund.coerceAtLeast(0L))
            if (gifts.isEmpty()) { prefs.remove(K.UPGRADES); prefs.remove(K.UPGRADE_GIFTS) }
            else {
                prefs[K.UPGRADES] = com.spellcast.duel.game.UpgradeSet(gifts.mapValues { it.value.levels }).encode()
                prefs[K.UPGRADE_GIFTS] = GiftedLevels.encode(gifts.mapValues { (_, g) -> GiftedLevels(g.levels, com.spellcast.duel.game.SpellUpgrades.spent(g.levels)) })
            }
            prefs[K.UPGRADE_RESET] = today
            ok = true
        }
        return ok
    }

    /** The title shown under the name (null = the highest one). */
    suspend fun setTitle(id: String?) = store.edit { if (id == null) it.remove(K.TITLE) else it[K.TITLE] = id }

    suspend fun setFairPlay(on: Boolean) = store.edit { it[K.FAIR_PLAY] = on }
    /** Wears an event look (null takes it off). */
    suspend fun setEventLook(id: String?) = store.edit { if (id == null) it.remove(K.EVENT_LOOK) else it[K.EVENT_LOOK] = id.take(40) }
    /** Picks an event arena (null goes back to the chosen arena). */
    suspend fun setEventArena(id: String?) = store.edit { if (id == null) it.remove(K.EVENT_ARENA) else it[K.EVENT_ARENA] = id.take(40) }

    /** Tests only: starts from an empty save (DataStore outlives a single Robolectric test). */
    internal suspend fun clearForTest() = store.edit { it.clear() }

    /** Tests only: writes a raw value the way an older version of the app would have saved it. */
    internal suspend fun writeRaw(key: String, value: Any) = store.edit {
        when (value) {
            is Int -> it[intPreferencesKey(key)] = value
            is Long -> it[longPreferencesKey(key)] = value
            is Boolean -> it[booleanPreferencesKey(key)] = value
            else -> it[stringPreferencesKey(key)] = value.toString()
        }
    }

    /** Saves loadout [i] (spell ids in order) and its name. */
    suspend fun saveLoadout(i: Int, spells: List<Spell>, name: String) = store.edit {
        val all = Loadouts.decode(it[K.LOADOUTS]).toMutableList()
        while (all.size < Loadouts.COUNT) all.add(emptyList())
        all[i] = spells.map { s -> s.id }
        it[K.LOADOUTS] = Loadouts.encode(all)
        val names = it[K.LOADOUT_NAMES]?.split('\t').orEmpty().toMutableList()
        while (names.size < Loadouts.COUNT) names.add("")
        names[i] = name.replace('\t', ' ').trim().take(14)
        it[K.LOADOUT_NAMES] = names.joinToString("\t")
    }

    suspend fun setActiveLoadout(i: Int) = store.edit { it[K.LOADOUT_ACTIVE] = i.coerceIn(0, Loadouts.COUNT - 1) }

    suspend fun setPrecision(p: Precision) = store.edit { it[K.PRECISION] = p.ordinal }

    /** Adds one of the player's own drawings of [spell] (keeping the newest [PersonalShapes.MAX_PER_SPELL]). */
    suspend fun addCustomShape(spell: Spell, stroke: List<Pt>) = store.edit {
        val all = PersonalShapes.decode(it[K.MY_SHAPES]).toMutableMap()
        all[spell] = (all[spell].orEmpty() + listOf(PersonalShapes.normalize(stroke))).takeLast(PersonalShapes.MAX_PER_SPELL)
        it[K.MY_SHAPES] = PersonalShapes.encode(all)
    }

    /** Forgets the player's own drawings of [spell] (back to the built-in shapes only). */
    suspend fun clearCustomShapes(spell: Spell) = store.edit {
        val all = PersonalShapes.decode(it[K.MY_SHAPES]).toMutableMap()
        all.remove(spell)
        it[K.MY_SHAPES] = PersonalShapes.encode(all)
    }

    /** The "new spell" screen was shown for [spells]. */
    suspend fun markSpellsSeen(spells: Collection<Spell>) = store.edit {
        val seen = it[K.SEEN_SPELLS]?.split(',')?.mapNotNull { x -> x.toIntOrNull() }?.toSet() ?: emptySet()
        it[K.SEEN_SPELLS] = (seen + spells.map { s -> s.id }).joinToString(",")
    }

    suspend fun setInputMode(mode: InputMode) = store.edit { it[K.INPUT] = mode.name }
    suspend fun setMusicVolume(v: Float) = store.edit { it[K.MUSIC_VOL] = v.coerceIn(0f, 1f) }
    suspend fun setSfxVolume(v: Float) = store.edit { it[K.SFX_VOL] = v.coerceIn(0f, 1f) }
    suspend fun setVoiceVolume(v: Float) = store.edit { it[K.VOICE_VOL] = v.coerceIn(0f, 1f) }
    suspend fun setUiVolume(v: Float) = store.edit { it[K.UI_VOL] = v.coerceIn(0f, 1f) }
    suspend fun setHaptics(on: Boolean) = store.edit { it[K.HAPTICS] = on }
    suspend fun setTilt(on: Boolean) = store.edit { it[K.TILT] = on }
    suspend fun setDebug(on: Boolean) = store.edit { it[K.DEBUG] = on }
    /** Wears item [id] in [slot]. */
    suspend fun setGear(slot: GearSlot, id: Int) = store.edit {
        when (slot) {
            GearSlot.HAT -> it[K.GEAR_HAT] = id
            GearSlot.ROBE -> it[K.GEAR_ROBE] = id
            GearSlot.STAFF -> it[K.GEAR_STAFF] = id
            GearSlot.AURA -> it[K.GEAR_AURA] = id
            GearSlot.TRAIL -> it[K.GEAR_TRAIL] = id
            GearSlot.VICTORY -> it[K.GEAR_VICTORY] = id
            GearSlot.THEME -> it[K.GEAR_THEME] = id
            GearSlot.SKIN -> com.spellcast.duel.game.Skin.byId(id)?.let { sk ->
                // A full skin puts on all its pieces at once.
                it[K.GEAR_HAT] = sk.hat.id; it[K.GEAR_ROBE] = sk.robe.id; it[K.GEAR_STAFF] = sk.staff.id
                it[K.GEAR_AURA] = sk.aura.id; it[K.GEAR_TRAIL] = sk.trail.id; it[K.GEAR_VICTORY] = sk.victory.id
            }
        }
    }

    /** Plays as [h] in color set [v] (only if both are unlocked). */
    suspend fun setHero(h: com.spellcast.duel.game.Hero, v: Int = 0) = store.edit {
        val profile = read(it)
        if (!profile.heroUnlocked(h) || !profile.heroVariantUnlocked(h, v)) return@edit
        it[K.HERO_ID] = h.id
        it[K.HERO_VARIANT] = v
    }

    /**
     * Gets character [h] (or, with [variant], one of its color sets): bought with gold coins or magic
     * points as its unlock says, or claimed free while an event is on for event gifts.
     */
    suspend fun buyHero(h: com.spellcast.duel.game.Hero, variant: Int? = null): BuyResult {
        val unlock = if (variant == null) h.unlock else h.palettes.getOrNull(variant)?.unlock ?: return BuyResult.LOCKED
        val key = if (variant == null) h.key else h.variantKey(variant)
        var result = BuyResult.LOCKED
        store.edit { prefs ->
            val profile = read(prefs)
            val owned = if (variant == null) profile.heroUnlocked(h) else profile.heroVariantUnlocked(h, variant)
            if (owned || (variant != null && !profile.heroUnlocked(h))) { result = BuyResult.LOCKED; return@edit }
            when (unlock) {
                is GearUnlock.Coins -> {
                    val price = com.spellcast.duel.remote.Remote.sale(unlock.price)
                    if (profile.goldCoins < price) { result = BuyResult.NOT_ENOUGH; return@edit }
                    prefs[K.GOLD_COINS] = profile.goldCoins - price
                }
                is GearUnlock.Shop -> {
                    val price = com.spellcast.duel.remote.Remote.sale(unlock.price)
                    if (profile.magicPoints < price) { result = BuyResult.NOT_ENOUGH; return@edit }
                    prefs[K.MAGIC_POINTS] = profile.magicPoints - price
                }
                GearUnlock.Event -> if (!com.spellcast.duel.remote.Remote.eventOpen()) { result = BuyResult.LOCKED; return@edit }
                else -> { result = BuyResult.LOCKED; return@edit }
            }
            prefs[K.GEAR_OWNED] = (profile.ownedGear + key).joinToString(",")
            prefs[K.GEAR_SEEN] = (profile.seenGear + key).joinToString(",")
            result = BuyResult.BOUGHT
        }
        return result
    }

    /** Sets the look of [spell] ([SpellLook] with no color and no effect = the spell's own). */
    suspend fun setSpellLook(spell: Spell, look: SpellLook) = store.edit {
        it[K.SPELL_COLORS] = SpellPalette.decode(it[K.SPELL_COLORS]).with(spell, look).encode()
    }

    /** Every spell back to its own colors. */
    suspend fun resetSpellColors() = store.edit { it.remove(K.SPELL_COLORS) }

    /** The wardrobe was opened: its new items are no longer new. */
    suspend fun markGearSeen(keys: Collection<String>) = store.edit {
        val seen = it[K.GEAR_SEEN]?.split(',')?.filter { x -> x.isNotBlank() }?.toSet() ?: emptySet()
        it[K.GEAR_SEEN] = (seen + keys).joinToString(",")
    }

    suspend fun setArena(a: com.spellcast.duel.game.Arena) = store.edit { it[K.ARENA] = a.ordinal }
    suspend fun setGraphics(q: com.spellcast.duel.game.GraphicsQuality) = store.edit { it[K.GRAPHICS] = q.ordinal }

    /**
     * Records a finished Survival run in the top-10 table. Returns its place (1..10), or 0 when
     * it didn't make the table.
     */
    suspend fun recordSurvival(name: String, score: Int, wave: Int): Int {
        var rank = 0
        store.edit {
            val e = SurvivalScore(name, score, wave, java.time.LocalDate.now().toEpochDay())
            val (table, r) = SurvivalScore.insert(SurvivalScore.decode(it[K.SURVIVAL]), e)
            rank = r
            if (r > 0) it[K.SURVIVAL] = SurvivalScore.encode(table)
        }
        return rank
    }

    /** Makes today's challenge if it isn't there yet (the date seeds it). */
    suspend fun ensureDaily(today: Long) = store.edit { ensureDaily(it, today) }

    private fun ensureDaily(p: androidx.datastore.preferences.core.MutablePreferences, today: Long): DailyChallenge {
        val stored = p[K.D_KIND]?.let { n -> ChallengeKind.entries.firstOrNull { it.name == n } }
        if (p[K.D_DAY] == today && stored != null) return DailyChallenge(today, stored, p[K.D_GOAL] ?: 1, p[K.D_COSMETIC] ?: false)
        val c = DailyChallenge.forDay(today, Progression.levelForXp(p.amount(K.XP) ?: 0L))
        p[K.D_DAY] = today
        p[K.D_KIND] = c.kind.name
        p[K.D_GOAL] = c.goal
        p[K.D_COSMETIC] = c.cosmetic
        p[K.D_PROGRESS] = 0
        p[K.D_DONE] = false
        return c
    }

    /** What a match did to today's challenge. */
    data class DailyOutcome(
        val challenge: DailyChallenge, val before: Int, val after: Int, val completed: Boolean,
        val xp: Int = 0, val cosmetics: List<String> = emptyList(), val streak: Int = 0, val milestone: Int? = null,
        val coins: Int = 0,
    )

    /**
     * Counts a finished match toward today's challenge. Completing it pays the XP, extends the
     * streak (with milestone bonuses) and may unlock a color. Null when nothing changed.
     */
    suspend fun reportMatch(r: MatchReport, today: Long = java.time.LocalDate.now().toEpochDay()): DailyOutcome? {
        var out: DailyOutcome? = null
        store.edit {
            val c = ensureDaily(it, today)
            if (it[K.D_DONE] == true) return@edit
            val before = it[K.D_PROGRESS] ?: 0
            val after = c.advance(before, r)
            if (after == before) return@edit
            it[K.D_PROGRESS] = after
            if (after < c.goal) { out = DailyOutcome(c, before, after, false); return@edit }
            it[K.D_DONE] = true
            val streak = DailyChallenge.nextStreak(it[K.D_LAST] ?: -10, it[K.D_STREAK] ?: 0, today)
            it[K.D_STREAK] = streak
            it[K.D_LAST] = today
            it[K.D_BEST] = maxOf(it[K.D_BEST] ?: 0, streak)
            val milestone = DailyChallenge.MILESTONES[streak]
            val owned = it[K.COSMETICS]?.split(',')?.filter { s -> s.isNotEmpty() }?.toSet() ?: emptySet()
            val (xp, gained) = DailyChallenge.reward(c, streak, owned, WizardColors.unlockOrder)
            it[K.COSMETICS] = (owned + gained).joinToString(",")
            it.add(K.XP, xp.toLong())
            val coins = com.spellcast.duel.game.Coins.forDaily(streak)
            it.add(K.GOLD_COINS, coins.toLong())
            out = DailyOutcome(c, before, after, true, xp, gained, streak, if (milestone != null) streak else null, coins)
        }
        return out
    }

    /** Adds XP and returns (oldLevel, newLevel). */
    suspend fun addXp(amount: Int): Pair<Int, Int> = addXp(amount.toLong())
    suspend fun addXp(amount: Long): Pair<Int, Int> {
        var before = 1
        var after = 1
        store.edit {
            before = Progression.levelForXp(it.amount(K.XP) ?: 0L)
            val nw = it.add(K.XP, amount)
            // Every XP earned is also a magic point for the shop (spending them never touches XP).
            if (amount > 0) it.add(K.MAGIC_POINTS, amount)
            after = Progression.levelForXp(nw)
        }
        return before to after
    }

    suspend fun recordResult(won: Boolean) = store.edit {
        if (won) it[K.WINS] = (it[K.WINS] ?: 0) + 1 else it[K.LOSSES] = (it[K.LOSSES] ?: 0) + 1
    }

    /** Records a cast attempt; [spell] is null for a fizzle. */
    suspend fun recordCast(spell: Spell?) = store.edit {
        it[K.ATTEMPTS] = (it[K.ATTEMPTS] ?: 0) + 1
        if (spell != null) {
            it[K.RECOGNIZED] = (it[K.RECOGNIZED] ?: 0) + 1
            val counts = decodeCounts(it[K.COUNTS]).toMutableMap()
            counts[spell.id] = (counts[spell.id] ?: 0) + 1
            it[K.COUNTS] = counts.entries.joinToString(",") { e -> "${e.key}:${e.value}" }
        }
    }

    suspend fun discoverCombo(c: Combo) = store.edit {
        val set = decodeCombos(it[K.COMBOS]) + c
        it[K.COMBOS] = set.joinToString(",") { x -> x.name }
    }

    /**
     * Records a boss victory. Returns true if it was the first time (which unlocks the next
     * boss and gives the full XP bonus).
     */
    suspend fun recordBossWin(b: Boss): Boolean = recordBossFight(b, won = true, stars = 1).firstClear

    /** What a finished boss fight changed in the save. */
    data class BossRecord(
        val firstClear: Boolean, val stars: Int, val newThreeStars: Boolean, val chapterDone: Chapter?, val lossStreak: Int = 0,
        /** First Hard Mode victory over this boss. */
        val hardFirst: Boolean = false,
        /** This victory completed the whole Hard Mode campaign. */
        val hardDone: Boolean = false,
    )

    /**
     * Records a finished boss fight: progress, best stars and the loss streak (for easy mode).
     * [stars] is 0 for a loss.
     */
    suspend fun recordBossFight(b: Boss, won: Boolean, stars: Int, hard: Boolean = false): BossRecord {
        var rec = BossRecord(false, 0, false, null)
        store.edit {
            if (hard && !b.isMega) {
                // Hard Mode keeps its own progress; the loss streak and easy mode are for normal fights.
                if (!won) { rec = BossRecord(false, 0, false, null); return@edit }
                val hp = it[K.HARD] ?: 0
                val first = b.index >= hp
                if (first) it[K.HARD] = (b.index + 1).coerceAtMost(Boss.campaign.size)
                it[K.BOSS_WINS] = (it[K.BOSS_WINS] ?: 0) + 1
                val starMap = decodeBossMap(it[K.BOSS_STARS]).toMutableMap()
                // Stars mean a normal victory: with Hard Mode opened ahead of time there may be none yet.
                if (b in starMap || b.index < (it[K.CAMPAIGN] ?: 0)) {
                    starMap[b] = maxOf(starMap[b] ?: 1, stars.coerceIn(1, 3))
                    it[K.BOSS_STARS] = encodeBossMap(starMap)
                }
                rec = BossRecord(
                    firstClear = false, stars = stars, newThreeStars = false, chapterDone = null,
                    hardFirst = first,
                    hardDone = first && (b.index == Boss.EXPANSION_COUNT - 1 || b.index == Boss.CLASSIC_COUNT - 1),
                )
                return@edit
            }
            val losses = decodeBossMap(it[K.BOSS_LOSSES]).toMutableMap()
            if (!won) {
                losses[b] = (losses[b] ?: 0) + 1
                it[K.BOSS_LOSSES] = encodeBossMap(losses)
                rec = BossRecord(false, 0, false, null, losses[b] ?: 0)
                return@edit
            }
            losses.remove(b)
            it[K.BOSS_LOSSES] = encodeBossMap(losses)
            val progress = it[K.CAMPAIGN] ?: 0
            val starMap = decodeBossMap(it[K.BOSS_STARS]).toMutableMap()
            // Mega bosses are optional and outside the campaign order: their stars mark the win. So do the
            // stars of a boss opened ahead of time, until the journey gets there and passes over it.
            val first = b !in starMap && (b.isMega || b.index >= progress)
            it[K.BOSS_WINS] = (it[K.BOSS_WINS] ?: 0) + 1
            // Bosses beaten before stars existed have 1 star.
            val old = starMap[b] ?: if (!b.isMega && b.index < progress) 1 else 0
            val best = maxOf(old, stars.coerceIn(1, 3))
            starMap[b] = best
            it[K.BOSS_STARS] = encodeBossMap(starMap)
            if (!b.isMega && b.index == progress) {
                var next = progress + 1
                while (Boss.campaign.getOrNull(next)?.let { n -> n in starMap } == true) next++
                it[K.CAMPAIGN] = next.coerceAtMost(Boss.campaign.size)
            }
            rec = BossRecord(
                firstClear = first,
                stars = stars,
                newThreeStars = stars >= 3 && old < 3,
                chapterDone = if (first && b.isFinal) b.chapter else null,
            )
        }
        return rec
    }

    /**
     * Records a finished Boss Rush run: [defeated] of [total] bosses in [seconds]. Returns true
     * for a new record (more bosses, or the same number in a completed run, faster). The time
     * belongs to the best run, so a longer unfinished run clears it.
     */
    suspend fun recordRush(defeated: Int, total: Int, seconds: Int, short: Boolean = false, mega: Boolean = false): Boolean {
        var better = false
        val kBest = if (mega) K.RUSH_MEGA_BEST else if (short) K.RUSH_SHORT_BEST else K.RUSH_BEST
        val kTime = if (mega) K.RUSH_MEGA_TIME else if (short) K.RUSH_SHORT_TIME else K.RUSH_TIME
        store.edit {
            val best = it[kBest] ?: 0
            val bestTime = it[kTime] ?: 0
            val complete = defeated >= total && total > 0
            if (defeated > best) {
                it[kBest] = defeated
                if (complete) it[kTime] = seconds else it.remove(kTime)
                better = true
            } else if (defeated == best && complete && (bestTime == 0 || seconds < bestTime)) {
                it[kTime] = seconds
                better = true
            }
        }
        return better
    }

    private fun decodeBossMap(s: String?): Map<Boss, Int> {
        if (s.isNullOrBlank()) return emptyMap()
        val out = HashMap<Boss, Int>()
        for (part in s.split(",")) {
            val kv = part.split(":")
            if (kv.size != 2) continue
            val b = runCatching { Boss.valueOf(kv[0]) }.getOrNull() ?: continue
            out[b] = kv[1].toIntOrNull() ?: continue
        }
        return out
    }

    private fun encodeBossMap(m: Map<Boss, Int>) = m.entries.joinToString(",") { e -> "${e.key.name}:${e.value}" }

    /** One more performance of [c]; also marks it discovered. */
    suspend fun recordCombo(c: Combo) = store.edit {
        val set = decodeCombos(it[K.COMBOS]) + c
        it[K.COMBOS] = set.joinToString(",") { x -> x.name }
        val counts = comboCountsOf(set, it[K.COMBO_COUNTS]).toMutableMap()
        counts[c] = (counts[c] ?: 0) + 1
        it[K.COMBO_COUNTS] = counts.entries.joinToString(",") { e -> "${e.key.name}:${e.value}" }
    }

    /**
     * Combo counts by name. Combos discovered before counts existed (older saves) count as
     * performed once.
     */
    private fun comboCountsOf(discovered: Set<Combo>, s: String?): Map<Combo, Int> {
        val out = HashMap<Combo, Int>()
        if (!s.isNullOrBlank()) for (part in s.split(",")) {
            val kv = part.split(":")
            if (kv.size != 2) continue
            val c = runCatching { Combo.valueOf(kv[0]) }.getOrNull() ?: continue
            out[c] = kv[1].toIntOrNull() ?: continue
        }
        for (c in discovered) if ((out[c] ?: 0) <= 0) out[c] = 1
        return out
    }

    private fun decodeCombos(s: String?): Set<Combo> =
        s?.split(",")?.mapNotNull { name -> runCatching { Combo.valueOf(name) }.getOrNull() }?.toSet() ?: emptySet()

    private fun decodeCounts(s: String?): Map<Int, Int> {
        if (s.isNullOrBlank()) return emptyMap()
        return s.split(",").mapNotNull { part ->
            val kv = part.split(":")
            if (kv.size != 2) null else kv[0].toIntOrNull()?.let { k -> kv[1].toIntOrNull()?.let { v -> k to v } }
        }.toMap()
    }
}

/**
 * This profile with every level, boss, star, color, gear piece and creature open: a view only,
 * never written back (every save reads the stored values again), so turning it off shows the
 * real save as it was.
 */
fun Profile.everythingOpen(): Profile = copy(
    openAll = true,
    xp = maxOf(xp, Progression.totalXpForLevel(Progression.MAX_LEVEL)),
    opened = opened + Opened.everything,
    campaignProgress = Boss.campaign.size,
    hardProgress = Boss.campaign.size,
    bossStars = Boss.entries.associateWith { 3 },
    rushBest = maxOf(rushBest, Boss.EXPANSION_COUNT),
    dailyBestStreak = maxOf(dailyBestStreak, 365),
    cosmetics = cosmetics + (WizardColors.FREE until WizardColors.allRobes.size).map { "robe$it" } +
        (WizardColors.FREE until WizardColors.allGlows.size).map { "glow$it" },
    ownedGear = ownedGear + Gear.all.map { it.key },
    seenCreatures = seenCreatures + com.spellcast.duel.game.EnemyKind.entries.map { it.name },
)

/** The save as typed JSON: {"v":1,"d":{"key":["i",5], ...}} (i int, l long, f float, b boolean, s string). */
object SaveDump {
    fun write(values: Map<String, Any?>): String {
        val d = org.json.JSONObject()
        for ((k, v) in values.toSortedMap()) {
            val pair = when (v) {
                is Int -> org.json.JSONArray().put("i").put(v)
                is Long -> org.json.JSONArray().put("l").put(v)
                is Float -> org.json.JSONArray().put("f").put(v.toDouble())
                is Double -> org.json.JSONArray().put("f").put(v)
                is Boolean -> org.json.JSONArray().put("b").put(v)
                is String -> org.json.JSONArray().put("s").put(v)
                else -> null
            } ?: continue
            d.put(k, pair)
        }
        return org.json.JSONObject().put("v", 1).put("d", d).toString()
    }

    fun read(json: String): Map<String, Any>? {
        try {
            val o = org.json.JSONObject(json)
            if (o.optInt("v") != 1) return null
            val d = o.getJSONObject("d")
            val out = LinkedHashMap<String, Any>()
            for (k in d.keys()) {
                val a = d.getJSONArray(k)
                out[k] = when (a.getString(0)) {
                    "i" -> a.getInt(1)
                    "l" -> a.getLong(1)
                    "f" -> a.getDouble(1).toFloat()
                    "b" -> a.getBoolean(1)
                    "s" -> a.getString(1)
                    else -> return null
                }
            }
            return out
        } catch (e: Exception) {
            return null
        }
    }
}
