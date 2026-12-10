package com.spellcast.duel.game

/**
 * Named combos. Every pair of two different spells cast within [Spell.COMBO_WINDOW] is a combo:
 * 28 spells make 378 pairs. Of those, the classic 21 and 31 more are *signature* combos with
 * their own effect and look (the Blink family, "Blink + any attack", is one of them); the rest
 * are generated from the two spells' roles and elements (see [Recipe]). On top of that 18 secret
 * triples fire when three different spells are cast within [TRIPLE_WINDOW]. Order never matters.
 *
 * Costs and limits (on top of the spells' own mana):
 *  - regular pair: +10% of max mana, strong pair (Meteor, Nova or a 40+ mana spell): +20%,
 *    triple: +35%. Combos with Nova are free (Nova already takes all the mana);
 *  - a dual cast (both hands) of a pair: +5% more, and the combo is 30% stronger;
 *  - the same combo has an 8 s cooldown; a triple works once per duel;
 *  - Fortress and Divine Protection can't follow each other (or themselves);
 *  - combo heals are halved while the caster is above 70% HP;
 *  - defensive and healing combos tire the caster: each one makes the next within ~12 s 20%
 *    weaker (down to 40%), so turtling can't stretch a duel forever.
 *
 * ## Balance table
 * "Value" counts 1 HP of damage dealt or healed as 1. The spells' own values (a 40% shield /
 * dodge rate assumed for the opponent): Fire 14, Lightning 12, Ice 15 (9 + mana slow), Shield 8
 * (blocks ~0.55 of a 14-damage attack), Vortex 10, Heal 16, Meteor 34 (70 mana); expansion
 * spells about their damage, or 8..12 for self spells.
 * The combo's bonus is on top of both spells, so the gain is bonus / (value A + value B).
 * Target: +25..40% (never double); legendary triples aim for ~+40% of three spells.
 *
 * | Combo             | Pair value | Combo bonus                                          | Gain | Extra mana |
 * |-------------------|-----------:|------------------------------------------------------|-----:|-----------:|
 * | Steam Cloud       | 29 | blinds 3 s: foe defends half as often ≈ 9                    | 31%  | 10 |
 * | Shatter           | 27 | lightning ×1.75 on a slowed foe ≈ 9                          | 33%  | 10 |
 * | Firestorm         | 26 | 3 dps × 3 s = 9 (halved by shield)                           | 35%  | 10 |
 * | Mirror Wall       | 18 | 2 reflections in 6 s, ~25% used each ≈ 6                     | 33%  | 10 |
 * | Sanctuary         | 24 | 2 hp/s × 3.5 s = 7 + a longer shield ≈ 9                     | 37%  | 10 |
 * | Flame Shield      | 22 | 3 s shield (+2) + burn 3 dps × 3 s on a block (×0.55) ≈ 7    | 32%  | 10 |
 * | Fire Tornado      | 24 | 6 + burn 1.5 × 2 s + eats weak shots ≈ 8                     | 33%  | 10 |
 * | Phoenix           | 30 | 8 damage + heals a third (2.7) ≈ 10.7                        | 36%  | 10 |
 * | Static Barrier    | 20 | 3 s shield (+2) + 1 s stun on a block (≈ 5 × 0.55)           | 30%  | 10 |
 * | Storm Eye         | 22 | chain lightning 2 × 4 = 8                                    | 36%  | 10 |
 * | Adrenaline        | 28 | cooldowns −40% for 4 s ≈ one extra cast's edge ≈ 8           | 29%  | 10 |
 * | Frost Armor       | 23 | 3 s shield (+2) + 5 s mana slow on a block ≈ 7               | 30%  | 10 |
 * | Blizzard          | 25 | foe shots half speed for 3 s (easy blocks) + 2 s slow ≈ 8    | 32%  | 10 |
 * | Frozen Heart      | 31 | heal 8 + cleanse (avg ≈ 3) ≈ 11                              | 35%  | 10 |
 * | Meteor Shower     | 48 | 5 × 8 = 40 instead of 34, a shield stops only one ≈ 12       | 25%  | 20 |
 * | Thunder Star      | 46 | +4 damage + 1.5 s stun ≈ 12                                  | 26%  | 20 |
 * | Fortress          | 42 | 2 s of no damage at all (≈ 2 s × 5 dps) + shield ≈ 12        | 29%  | 20 |
 * | Comet             | 49 | +6 damage + 1.5 s freeze ≈ 14                                | 29%  | 20 |
 * | Life Drain        | 26 | 1.6 dps stolen for 3 s: 4.8 + 4.8 heal ≈ 9.6                 | 37%  | 20 |
 * | Black Hole        | 44 | swallows ~1 shot (≈ 8) + 10 explosion (half if shielded)≈ 15 | 34%  | 20 |
 * | Starfall Blessing | 50 | heal 10 + 7 unblockable damage ≈ 17                          | 34%  | 20 |
 * | Electric Storm    | 22 | 3 × 3 chain (×0.6 through shields) + 0.4 s stun ≈ 8          | 36%  | 10 |
 * | Eclipse           | 33 | 8 unblockable + 2.5 s blind (≈ 4) ≈ 12                       | 36%  | 20 |
 * | Future Meteor     | 46 | a 20-damage meteor 2.5 s later (blocked ~40%) ≈ 12           | 26%  | 20 |
 * | Quicksand         | 22 | 4 s roots + 3 s mana slow + foe shots slowed ≈ 8             | 36%  | 10 |
 * | Forest Fire       | 22 | burn 3 dps × 3 s + 1.5 s more roots ≈ 8                      | 36%  | 10 |
 * | Gas Blast         | 28 | 8 shield-piercing damage (12 on a poisoned foe) ≈ 9          | 32%  | 10 |
 * | Avalanche         | 28 | 3 × 4 shards (blockable) + 0.8 s freeze ≈ 9                  | 32%  | 10 |
 * | Tsunami           | 22 | swallows ~1 shot (≈ 6) + a 6+ damage wave ≈ 8                | 36%  | 20 |
 * | Eruption          | 44 | 4 × 5 lava drops, a shield stops one ≈ 14                    | 32%  | 20 |
 * | Blade Storm       | 17 | 5 × 2.5 blades that cut foe shots ≈ 6                        | 35%  | 10 |
 * | Holy Light        | 32 | heal 10 + cleanse + 5 s status guard ≈ 12                    | 38%  | 20 |
 * | Dark Pact         | 25 | 10 unblockable shadow damage                                 | 40%  | 10 |
 * | Mana Storm        | 26 | 12 mana stolen (≈ 4) + 4..12 damage ≈ 9                      | 35%  | 10 |
 * | Decoy Army        | 20 | 2 more decoy charges, ~30% used ≈ 7                          | 35%  | 10 |
 * | Spirit Storm      | 27 | 4 × 3 lightning spirits (×0.6 through shields) ≈ 9           | 33%  | 10 |
 * | Event Horizon     | 30 | swallows every incoming shot (≈ 8) + 1 s stun ≈ 11           | 37%  | 20 |
 * | Glass Storm       | 24 | 5 × 2.5 hidden shards (hard to block) ≈ 9                    | 37%  | 10 |
 * | Crystal Prison    | 21 | 1.2 s freeze ≈ 7                                             | 33%  | 10 |
 * | Bubble Shield     | 20 | 3.5 s shield (+3) + heal 6 on a block (×0.55) ≈ 6            | 30%  | 10 |
 * | Supernova         | 48 | 12 unblockable + 2 s blind ≈ 15                              | 31%  | 0  |
 * | Cursed Earth      | 22 | 6 s curse (+20% damage ≈ 5) + 0.5 s stun ≈ 7                 | 32%  | 10 |
 * | Ambush (Blink+atk)| 8+A| an echo of 45% of the attack that ignores shields & walls    | 30%  | 10/20 |
 * | Elemental Storm   | 41 | 10 unblockable + burn 2 × 3 s + slow ≈ 16                    | 39%  | 35 |
 * | Divine Protection | 34 | reflect everything 2.5 s (≈ 10) + 1.5 hp/s ≈ 14              | 41%  | 35 |
 * | Apocalypse        | 56 | 24 unblockable                                               | 43%  | 35 |
 * | Rebirth           | 64 | back to 50% from <25%, else heal 20 (≈ 22 typical)           | 34%  | 35 |
 * | Ice Age           | 33 | foe and its shots frozen 2.5 s ≈ 12.5                        | 38%  | 35 |
 * | Plasma Storm      | 36 | 3.5 dps × 4 s = 14, ignores shields                          | 39%  | 35 |
 * | Dawn              | 36 | heal 14 + cleanse + 6 s guard + 2 s shield ≈ 15              | 42%  | 35 |
 * | Tempest           | 34 | swallows incoming (≈ 6) + 3 × 4 chain ≈ 14                   | 41%  | 35 |
 * | Ancient Forest    | 44 | 5 s roots + 3 dps × 5 s venom + 1.5 hp/s × 5 s ≈ 18          | 41%  | 35 |
 * | Eternal Night     | 38 | 16 unblockable + 6 s curse ≈ 16 (×fatigue-free)              | 42%  | 35 |
 * | Star Collapse     | 41 | swallows incoming (≈ 6) + 12 unblockable ≈ 15                | 37%  | 35 |
 * | Volcano           | 42 | 4 × 4 lava drops + burn 2 × 3 s ≈ 16                         | 38%  | 35 |
 * | Time Loop         | 30 | cooldowns reset + 25 mana + foe shots frozen 2 s ≈ 12        | 40%  | 35 |
 * | Trickster         | 30 | 2 more decoy charges + 5 s hidden shots ≈ 12                 | 40%  | 35 |
 * | Spirit Host       | 32 | 6 × 2.5 spirit shots (blockable) ≈ 12                        | 38%  | 35 |
 * | Prism             | 40 | 4 × 4 unblockable beams ≈ 16                                 | 40%  | 35 |
 * | Plague            | 40 | venom 3 dps × 5 s + 5 s curse ≈ 16                           | 40%  | 35 |
 * | Sky Spear         | 39 | 16 unblockable, very fast                                    | 41%  | 35 |
 *
 * Generated pairs (A = the attack's damage, its "punch"; status = the other spell's effect):
 *
 * | Recipe                     | Bonus                                              | Typical gain |
 * |----------------------------|----------------------------------------------------|-------------:|
 * | Fusion (attack + attack)   | merged shot of 30% of both + both elements' status | 30..38%      |
 * | Strike (attack + control)  | echo of 25% of A + the control status at half      | 28..35%      |
 * | Counter (attack + defense) | echo of 25% of A + a 1.5 s shield                  | 28..32%      |
 * | Leech (attack + heal)      | echo of 20% of A that heals 40% of A               | 27..33%      |
 * | Charged (attack + utility) | echo of 25% of A + 10 mana back                    | 30..36%      |
 * | Shelter (defense + heal)   | 1.5 s shield + 1.5 hp/s for 4 s                    | 30%          |
 * | Bulwark (defense + defense)| 2.5 s shield                                       | 28%          |
 * | Trap (defense + control)   | 1.5 s shield + the control status at 0.75          | 30..35%      |
 * | Binding (control + control)| both statuses again at 0.6                         | 30..36%      |
 * | Purify (heal + control)    | cleanse + heal 5 + the control status at half      | 32%          |
 * | Spring (heal + heal)       | heal 8 + cleanse + 4 s guard                       | 36%          |
 * | Surge (utility + other)    | 15 mana back + every cooldown 1 s shorter          | 30%          |
 *
 * Per mana the combos are close to neutral (e.g. Firestorm: 35 value for 55 mana vs 26 for
 * 45), so they reward timing and variety rather than spamming, and the 8 s cooldown stops
 * repeats. A dual cast adds +5 mana and makes the bonus ×1.3. ComboTest.generatedCombosStayInBalance
 * checks the generated recipes against these targets, and EngineSimulationTest runs full duels
 * with every loadout to make sure they still end.
 */
class Combo private constructor(
    /** Stable name for saves (the old enum names for the classic 27). */
    val key: String,
    val hebrewName: String,
    val spells: List<Spell>,
    val color: Int,
    val glow: Int,
    val description: String,
    val tier: Tier,
    /** How a generated combo works; [Recipe.SIGNATURE] for hand-made ones. */
    val recipe: Recipe,
) {
    enum class Tier(val extraMana: Float, val hebrew: String) {
        REGULAR(10f, "רגיל"), STRONG(20f, "חזק"), TRIPLE(35f, "אגדי")
    }

    /**
     * What a generated combo does, from the roles of its two spells. [nouns] name it (with the
     * element pair's word); later nouns are used when an earlier one would repeat a name.
     */
    enum class Recipe(val nouns: List<String>) {
        SIGNATURE(emptyList()),
        /** Blink + an attack: the attack strikes from an unexpected side. */
        AMBUSH(emptyList()),
        FUSION(listOf("מיזוג", "התכת", "איחוד", "שזירת", "כור", "לב", "ליבת", "נשמת")),
        STRIKE(listOf("מכת", "אחיזת", "הלם", "חבטת", "צבת", "מלקחי", "לפיתת", "סערת")),
        COUNTER(listOf("נקמת", "הדף", "עוקץ", "תגובת", "קוץ", "חוד", "מגן־חרב", "ניצוץ")),
        LEECH(listOf("יניקת", "נשיכת", "צמא", "גניבת", "רעב", "מציצת", "נשימת", "טעם")),
        CHARGED(listOf("טעינת", "פרץ", "זינוק", "דחף", "ניצוץ", "מנוע", "דופק", "הבזק")),
        SHELTER(listOf("מחסה", "מקלט", "מעון", "חממת", "קן", "נווה", "חיק", "סוכת")),
        BULWARK(listOf("חומת", "סוללת", "שריון", "מגדל", "כיפת", "מעטה", "חגורת", "גדר")),
        TRAP(listOf("מלכודת", "פח", "רשת", "קורי", "מכמורת", "ביצת", "כלא", "מעגל")),
        BINDING(listOf("כבלי", "שלשלאות", "אזיקי", "חבלי", "קשר", "כישוף", "אחיזת", "שבי")),
        PURIFY(listOf("טיהור", "זיכוך", "רחצת", "ניקוי", "ברכת", "מרפא", "טבילת", "צלילות")),
        SPRING(listOf("מעיין", "נביעת", "באר", "טל", "מקור", "פלג", "גשם", "אגם")),
        SURGE(listOf("זרם", "שפע", "גל", "אוצר", "נהר", "מקור", "שטף", "גאות")),
    }

    /** Position in [entries]; the network code and cooldown slot. */
    var ordinal: Int = 0
        private set

    /** Saves use [key]; kept as `name` so older code reads naturally. */
    val name: String get() = key

    /** Network code: 0 = no combo, 1 = (old) generic combo, 2+ = combo. */
    val code: Int get() = FIRST_CODE + ordinal

    val isTriple: Boolean get() = spells.size == 3
    /** One of the 27 combos of the classic seven spells. */
    val isClassic: Boolean get() = ordinal < CLASSIC_COUNT

    /** Hand-made (its own effect and look), not generated. */
    val isSignature: Boolean get() = recipe == Recipe.SIGNATURE || recipe == Recipe.AMBUSH
    val a: Spell get() = spells[0]
    val b: Spell get() = spells[1]

    /** Extra mana for this combo; a dual cast pays [DUAL_EXTRA] more. Combos with Nova are free. */
    fun extraMana(dual: Boolean = false): Float =
        if (Spell.NOVA in spells) 0f else tier.extraMana + if (dual) DUAL_EXTRA else 0f

    /** Wizard level needed for all spells of the combo. */
    val unlockLevel: Int get() = spells.maxOf { it.unlockLevel }

    fun has(s: Spell) = s in spells

    fun partnerOf(s: Spell): Spell? = if (isTriple || s !in spells) null else spells.first { it != s }

    /** Can't be used right after itself or the other one of the pair (anti-stalling). */
    val noRepeat: Boolean get() = this == FORTRESS || this == DIVINE_PROTECTION

    /** Heals the caster (healing is halved above 70% HP). */
    val heals: Boolean get() = this in HEALING || recipe == Recipe.LEECH || recipe == Recipe.SHELTER ||
        recipe == Recipe.PURIFY || recipe == Recipe.SPRING

    /** Defends or heals: tires the caster (see [FATIGUE_STEP]). */
    val defensive: Boolean get() = heals || this in GUARDING || recipe == Recipe.SHELTER || recipe == Recipe.BULWARK ||
        recipe == Recipe.TRAP || recipe == Recipe.COUNTER

    /** The attack spell of a generated combo (the stronger one for a fusion), if any. */
    val attack: Spell? get() = spells.filter { it.role == Role.ATTACK }.maxByOrNull { punch(it) }
    /** The control spells of the combo. */
    val controls: List<Spell> get() = spells.filter { it.role == Role.CONTROL }

    override fun toString() = key

    companion object {
        const val NONE = 0
        const val GENERIC = 1
        private const val FIRST_CODE = 2
        /** The classic combos come first (and keep their codes and names). */
        const val CLASSIC_COUNT = 27

        /** Three different spells within this many seconds make a triple. */
        const val TRIPLE_WINDOW = 2.5f
        /** The same combo can't be used again for this long. */
        const val COOLDOWN = 8f
        const val DUAL_EXTRA = 5f
        /** A dual-cast combo is this much stronger. */
        const val DUAL_K = 1.3f
        /** Combo heals are multiplied by this above [HEAL_CAP_FRACTION] of max HP. */
        const val HIGH_HP_HEAL = 0.5f
        const val HEAL_CAP_FRACTION = 0.7f
        /** Each defensive or healing combo makes the next ones this much weaker... */
        const val FATIGUE_STEP = 0.2f
        /** ...down to this... */
        const val FATIGUE_MIN = 0.4f
        /** ...and the fatigue wears off at one step per this many seconds. */
        const val FATIGUE_DECAY = 12f

        const val STEAM_TIME = 3f
        const val FIRESTORM_TIME = 3f
        const val FIRESTORM_DPS = 3f
        const val FIRESTORM_TICK = 0.6f
        const val MIRROR_CHARGES = 2
        const val MIRROR_TIME = 6f
        const val SANCTUARY_TIME = 3.5f
        const val SANCTUARY_HPS = 2f
        const val SANCTUARY_TICK = 1f
        /** Shatter multiplies damage by 1 + this × strength. */
        const val SHATTER_BONUS = 0.75f

        const val SHIELD_COMBO_TIME = 3f
        const val FLAME_BURN_DPS = 3f
        const val BURN_TIME = 3f
        const val BURN_TICK = 0.5f
        const val STATIC_STUN = 1f
        const val FROST_ARMOR_SLOW = 5f
        const val TORNADO_DAMAGE = 6f
        const val TORNADO_TRAVEL = 2.6f
        const val TORNADO_BURN_DPS = 1.5f
        const val TORNADO_BURN_TIME = 2f
        const val PHOENIX_DAMAGE = 8f
        const val PHOENIX_TRAVEL = 1.1f
        const val PHOENIX_HEAL_FRACTION = 1f / 3f
        const val SHOWER_COUNT = 5
        const val SHOWER_DAMAGE = 8f
        const val SHOWER_GAP = 0.6f
        const val SHOWER_TRAVEL = 1.2f
        const val STORM_EYE_DAMAGE = 4f
        const val ADRENALINE_TIME = 4f
        const val ADRENALINE_COOLDOWN = 0.6f
        const val THUNDER_STAR_DAMAGE = 4f
        const val THUNDER_STAR_STUN = 1.5f
        const val FORTRESS_TIME = 2f
        const val BLIZZARD_TIME = 3f
        const val BLIZZARD_SLOW = 2f
        const val FROZEN_HEART_HEAL = 8f
        const val COMET_DAMAGE = 6f
        const val COMET_FREEZE = 1.5f
        const val DRAIN_TIME = 3f
        const val DRAIN_DPS = 1.6f
        const val DRAIN_TICK = 0.5f
        const val BLACK_HOLE_DAMAGE = 10f
        const val BLACK_HOLE_TRAVEL = 1.8f
        const val STARFALL_HEAL = 10f
        const val STARFALL_DAMAGE = 7f
        const val STARFALL_DELAY = 0.6f
        const val ELEMENTAL_DAMAGE = 10f
        const val ELEMENTAL_BURN_DPS = 2f
        const val DIVINE_TIME = 2.5f
        const val DIVINE_HPS = 1.5f
        const val APOCALYPSE_DAMAGE = 24f
        const val REBIRTH_LOW = 0.25f
        const val REBIRTH_TO = 0.5f
        const val REBIRTH_HEAL = 20f
        const val ICE_AGE_TIME = 2.5f
        const val PLASMA_DPS = 3.5f
        const val PLASMA_TIME = 4f
        const val LEGENDARY_TRAVEL = 1.1f

        // ---- signature pairs of the expansion ----
        const val ELECTRIC_HITS = 3
        const val ELECTRIC_DAMAGE = 3f
        const val ELECTRIC_STUN = 0.4f
        const val ECLIPSE_BLIND = 2.5f
        const val ECLIPSE_DAMAGE = 8f
        const val FUTURE_DELAY = 2.5f
        const val FUTURE_DAMAGE = 20f
        const val FUTURE_TRAVEL = 0.55f
        /** Meteor after one's own Time Stop (or the other way round) costs this much of its mana. */
        const val FUTURE_COST_K = 0.5f
        const val QUICKSAND_ROOT = 4f
        const val QUICKSAND_SLOW = 3f
        const val FOREST_FIRE_DPS = 3f
        const val FOREST_FIRE_ROOT = 1.5f
        const val GAS_DAMAGE = 8f
        const val GAS_POISONED_K = 1.5f
        const val AVALANCHE_SHARDS = 3
        const val AVALANCHE_DAMAGE = 4f
        const val AVALANCHE_FREEZE = 0.8f
        const val TSUNAMI_DAMAGE = 6f
        const val TSUNAMI_MAX_EXTRA = 16f
        const val ERUPTION_DROPS = 4
        const val ERUPTION_DAMAGE = 5f
        const val BLADE_COUNT = 5
        const val BLADE_DAMAGE = 2.5f
        const val HOLY_HEAL = 10f
        const val HOLY_GUARD = 5f
        const val DARK_PACT_DAMAGE = 10f
        const val MANA_STORM_STEAL = 12f
        const val MANA_STORM_BASE = 4f
        const val MANA_STORM_MAX = 12f
        const val DECOY_EXTRA = 2
        const val DECOY_ARMY_TIME = 8f
        const val SPIRITS = 4
        const val SPIRIT_DAMAGE = 3f
        const val HORIZON_STUN = 1f
        const val GLASS_SHARDS = 5
        const val GLASS_DAMAGE = 2.5f
        const val PRISON_FREEZE = 1.2f
        const val BUBBLE_SHIELD_TIME = 3.5f
        const val BUBBLE_BLOCK_HEAL = 6f
        const val SUPERNOVA_DAMAGE = 12f
        const val SUPERNOVA_BLIND = 2f
        const val CURSED_EARTH_TIME = 6f
        const val CURSED_EARTH_STUN = 0.5f
        /** The Blink family: an echo of this much of the attack that ignores shields and walls. */
        const val AMBUSH_K = 0.45f

        // ---- triples of the expansion ----
        const val DAWN_HEAL = 14f
        const val DAWN_GUARD = 6f
        const val DAWN_SHIELD = 2f
        const val TEMPEST_HITS = 3
        const val TEMPEST_DAMAGE = 4f
        const val FOREST_ROOT = 5f
        const val FOREST_VENOM_DPS = 3f
        const val FOREST_TIME = 5f
        const val FOREST_HPS = 1.5f
        const val NIGHT_DAMAGE = 16f
        const val NIGHT_CURSE = 6f
        const val COLLAPSE_DAMAGE = 12f
        const val VOLCANO_DROPS = 4
        const val VOLCANO_DAMAGE = 4f
        const val LOOP_MANA = 25f
        const val LOOP_FREEZE = 2f
        const val TRICKSTER_SAND = 5f
        const val HOST_SHOTS = 6
        const val HOST_DAMAGE = 2.5f
        const val PRISM_BEAMS = 4
        const val PRISM_DAMAGE = 4f
        const val PLAGUE_DPS = 3f
        const val PLAGUE_TIME = 5f
        const val SPEAR_DAMAGE = 16f
        const val SPEAR_TRAVEL = 0.5f

        // ---- generated recipes ----
        const val FUSION_K = 0.3f
        const val ECHO_K = 0.25f
        const val LEECH_ECHO_K = 0.2f
        const val LEECH_HEAL_K = 0.4f
        const val ECHO_MIN = 3f
        const val STRIKE_STATUS_K = 0.5f
        const val COUNTER_SHIELD = 1.5f
        const val CHARGED_MANA = 10f
        const val SHELTER_SHIELD = 1.5f
        const val SHELTER_HPS = 1.5f
        const val SHELTER_TIME = 4f
        const val BULWARK_SHIELD = 2.5f
        const val TRAP_SHIELD = 1.5f
        const val TRAP_STATUS_K = 0.75f
        const val BINDING_STATUS_K = 0.6f
        const val PURIFY_HEAL = 5f
        const val PURIFY_STATUS_K = 0.5f
        const val SPRING_HEAL = 8f
        const val SPRING_GUARD = 4f
        const val SURGE_MANA = 15f
        const val SURGE_COOLDOWN = 1f

        /** Combos declared by hand, in order (their position is their network code). */
        private val registry = ArrayList<Combo>()

        private fun sig(key: String, name: String, spells: List<Spell>, color: Int, glow: Int, desc: String, tier: Tier): Combo =
            Combo(key, name, spells, color, glow, desc, tier, Recipe.SIGNATURE).also { it.ordinal = registry.size; registry.add(it) }


        // ---- the classic combos ----
        val STEAM = sig(
            "STEAM", "ענן קיטור", listOf(Spell.FIREBALL, Spell.ICE), 0xFFCFE3EE.toInt(), 0xFFFFFFFF.toInt(),
            "ענן קיטור סמיך מכסה את המסך של היריב ל־3 שניות ומסתיר ממנו את הלחשים שלך.", Tier.REGULAR,
        )
        val SHATTER = sig(
            "SHATTER", "ניפוץ", listOf(Spell.LIGHTNING, Spell.ICE), 0xFF6FE4FF.toInt(), 0xFFE6FCFF.toInt(),
            "אם היריב מואט מקרח – הלחש מהשילוב עושה כמעט נזק כפול ומנפץ אותו כמו זכוכית.", Tier.REGULAR,
        )
        val FIRESTORM = sig(
            "FIRESTORM", "סופת אש", listOf(Spell.FIREBALL, Spell.LIGHTNING), 0xFFFF5A1F.toInt(), 0xFFFFD060.toInt(),
            "גשם של אש יורד על היריב ל־3 שניות: 9 נזק בסך הכול (חצי מזה דרך מגן).", Tier.REGULAR,
        )
        val MIRROR = sig(
            "MIRROR", "קיר מראה", listOf(Spell.SHIELD, Spell.VORTEX), 0xFFC8B4FF.toInt(), 0xFFF4EEFF.toInt(),
            "קיר מראה מחזיר את 2 הלחשים הבאים שמגיעים אליך (במשך עד 6 שניות).", Tier.REGULAR,
        )
        val SANCTUARY = sig(
            "SANCTUARY", "מקדש", listOf(Spell.HEAL, Spell.SHIELD), 0xFFFFD96A.toInt(), 0xFFFFF6D0.toInt(),
            "מגן ארוך ועוד ריפוי מתמשך של 2 חיים בכל שנייה.", Tier.REGULAR,
        )
        val FLAME_SHIELD = sig(
            "FLAME_SHIELD", "מגן להבות", listOf(Spell.FIREBALL, Spell.SHIELD), 0xFFFF7A1A.toInt(), 0xFFFFC040.toInt(),
            "מגן בוער ל־3 שניות. מי שהלחש שלו פוגע במגן – נשרף לאט.", Tier.REGULAR,
        )
        val FIRE_TORNADO = sig(
            "FIRE_TORNADO", "טורנדו אש", listOf(Spell.FIREBALL, Spell.VORTEX), 0xFFFF6A20.toInt(), 0xFFFFE070.toInt(),
            "טורנדו אש מסתובב נע לאט אל היריב, שורף אותו, ומשמיד בדרך לחשים חלשים שנשלחו אליך.", Tier.REGULAR,
        )
        val PHOENIX = sig(
            "PHOENIX", "עוף החול", listOf(Spell.FIREBALL, Spell.HEAL), 0xFFFF8A2A.toInt(), 0xFFFFF0A0.toInt(),
            "ציפור אש עפה אל היריב. כשהיא פוגעת – היא מרפאת אותך בשליש מהנזק.", Tier.REGULAR,
        )
        val STATIC_BARRIER = sig(
            "STATIC_BARRIER", "מחסום חשמלי", listOf(Spell.LIGHTNING, Spell.SHIELD), 0xFF8FD8FF.toInt(), 0xFFFFFFFF.toInt(),
            "מגן מתפצפץ ל־3 שניות. מי שפוגע בו – מהומם לשנייה ולא יכול להטיל.", Tier.REGULAR,
        )
        val STORM_EYE = sig(
            "STORM_EYE", "עין הסערה", listOf(Spell.LIGHTNING, Spell.VORTEX), 0xFF9C8CFF.toInt(), 0xFFE6E0FF.toInt(),
            "ברק שרשרת קופץ ופוגע ביריב פעמיים (נזק מופחת בכל פגיעה).", Tier.REGULAR,
        )
        val ADRENALINE = sig(
            "ADRENALINE", "אדרנלין", listOf(Spell.LIGHTNING, Spell.HEAL), 0xFFFFE04A.toInt(), 0xFFFFFFC0.toInt(),
            "ל־4 שניות זמני הטעינה של כל הלחשים שלך קצרים ב־40%.", Tier.REGULAR,
        )
        val FROST_ARMOR = sig(
            "FROST_ARMOR", "שריון כפור", listOf(Spell.SHIELD, Spell.ICE), 0xFFA8F0FF.toInt(), 0xFFFFFFFF.toInt(),
            "מגן קריסטל ל־3 שניות. מי שפוגע בו – המאנה שלו מואטת ל־5 שניות.", Tier.REGULAR,
        )
        val BLIZZARD = sig(
            "BLIZZARD", "סופת שלגים", listOf(Spell.ICE, Spell.VORTEX), 0xFFDFF6FF.toInt(), 0xFFFFFFFF.toInt(),
            "סופת שלג מאטה לחצי מהירות את כל הלחשים של היריב שבאוויר, ל־3 שניות.", Tier.REGULAR,
        )
        val FROZEN_HEART = sig(
            "FROZEN_HEART", "לב קפוא", listOf(Spell.ICE, Spell.HEAL), 0xFF7FD8FF.toInt(), 0xFFE0FFFF.toInt(),
            "ריפוי בינוני שגם מנקה ממך כל השפעה רעה: שריפה, האטה, הימום, קיפאון ורעל.", Tier.REGULAR,
        )
        val METEOR_SHOWER = sig(
            "METEOR_SHOWER", "גשם מטאורים", listOf(Spell.FIREBALL, Spell.METEOR), 0xFFFF4A10.toInt(), 0xFFFFC060.toInt(),
            "במקום מטאור אחד – 5 מטאורים קטנים במשך 3 שניות. מגן עוצר רק אחד מהם.", Tier.STRONG,
        )
        val THUNDER_STAR = sig(
            "THUNDER_STAR", "כוכב רעם", listOf(Spell.LIGHTNING, Spell.METEOR), 0xFFB8E0FF.toInt(), 0xFFFFFFFF.toInt(),
            "המטאור עטוף בברקים ומהמם את היריב לשנייה וחצי כשהוא נוחת.", Tier.STRONG,
        )
        val FORTRESS = sig(
            "FORTRESS", "מבצר", listOf(Spell.SHIELD, Spell.METEOR), 0xFFD8C49A.toInt(), 0xFFFFF2C8.toInt(),
            "כיפת אבן ענקית: 2 שניות שבהן שום דבר לא פוגע בך. אי אפשר פעמיים ברצף.", Tier.STRONG,
        )
        val COMET = sig(
            "COMET", "שביט", listOf(Spell.ICE, Spell.METEOR), 0xFF9FF4FF.toInt(), 0xFFFFFFFF.toInt(),
            "שביט קרח שמקפיא את היריב בתוך גוש קרח לשנייה וחצי.", Tier.STRONG,
        )
        val LIFE_DRAIN = sig(
            "LIFE_DRAIN", "שאיבת חיים", listOf(Spell.VORTEX, Spell.HEAL), 0xFF5CFF7A.toInt(), 0xFFC8FFD0.toInt(),
            "קרן ירוקה גונבת חיים מהיריב במשך 3 שניות. מגן של היריב קוטע אותה.", Tier.STRONG,
        )
        val BLACK_HOLE = sig(
            "BLACK_HOLE", "חור שחור", listOf(Spell.VORTEX, Spell.METEOR), 0xFF8A5CFF.toInt(), 0xFFE2C6FF.toInt(),
            "חור שחור בולע את כל הלחשים של היריב שבאוויר ואז מתפוצץ עליו.", Tier.STRONG,
        )
        val STARFALL = sig(
            "STARFALL", "ברכת הכוכבים", listOf(Spell.HEAL, Spell.METEOR), 0xFFFFE89A.toInt(), 0xFFFFFFFF.toInt(),
            "כוכבים נופלים עליך (ריפוי גדול) ועל היריב (נזק בינוני) באותו רגע.", Tier.STRONG,
        )
        val ELEMENTAL_STORM = sig(
            "ELEMENTAL_STORM", "סערת היסודות", listOf(Spell.FIREBALL, Spell.ICE, Spell.LIGHTNING), 0xFFFF6AD5.toInt(), 0xFFFFFFFF.toInt(),
            "נזק כבד שעובר דרך מגנים, ועוד שריפה והאטה.", Tier.TRIPLE,
        )
        val DIVINE_PROTECTION = sig(
            "DIVINE_PROTECTION", "הגנה אלוהית", listOf(Spell.SHIELD, Spell.HEAL, Spell.VORTEX), 0xFFFFF2A0.toInt(), 0xFFFFFFFF.toInt(),
            "כל הלחשים שמגיעים אליך חוזרים ליריב ל־2.5 שניות, ובינתיים אתה מתרפא.", Tier.TRIPLE,
        )
        val APOCALYPSE = sig(
            "APOCALYPSE", "קץ העולם", listOf(Spell.METEOR, Spell.VORTEX, Spell.LIGHTNING), 0xFFFF2A2A.toInt(), 0xFFFFD0A0.toInt(),
            "המכה החזקה ביותר במשחק – שום מגן לא עוצר אותה.", Tier.TRIPLE,
        )
        val REBIRTH = sig(
            "REBIRTH", "לידה מחדש", listOf(Spell.FIREBALL, Spell.HEAL, Spell.METEOR), 0xFFFFB040.toInt(), 0xFFFFF6D0.toInt(),
            "אם יש לך פחות מ־25% חיים – חוזר ל־50%. אחרת – ריפוי גדול.", Tier.TRIPLE,
        )
        val ICE_AGE = sig(
            "ICE_AGE", "עידן הקרח", listOf(Spell.ICE, Spell.VORTEX, Spell.SHIELD), 0xFFBFF8FF.toInt(), 0xFFFFFFFF.toInt(),
            "מקפיא את היריב ואת כל הלחשים שלו באוויר ל־2.5 שניות.", Tier.TRIPLE,
        )
        val PLASMA_STORM = sig(
            "PLASMA_STORM", "סערת פלזמה", listOf(Spell.LIGHTNING, Spell.FIREBALL, Spell.VORTEX), 0xFFE05CFF.toInt(), 0xFFFFD0FF.toInt(),
            "פלזמה שורפת את היריב לאורך זמן. מגן לא עוזר נגדה – רק ריפוי.", Tier.TRIPLE,
        )

        // ---- signature pairs of the expansion ----
        val ELECTRIC_STORM = sig(
            "ELECTRIC_STORM", "סערה חשמלית", listOf(Spell.WATER_WAVE, Spell.LIGHTNING), 0xFF4FC8FF.toInt(), 0xFFE6F6FF.toInt(),
            "המים מוליכים חשמל: הברק קופץ ביריב 3 פעמים (3 נזק כל פעם, חלקי דרך מגן) ומהמם אותו לרגע.", Tier.REGULAR,
        )
        val ECLIPSE = sig(
            "ECLIPSE", "ליקוי", listOf(Spell.SHADOW_BOLT, Spell.LIGHT_BEAM), 0xFF2A1A3A.toInt(), 0xFFFFF0A0.toInt(),
            "צל מכסה את האור: היריב לא רואה כלום ל־2.5 שניות ומקבל 8 נזק שאי אפשר לחסום.", Tier.STRONG,
        )
        val FUTURE_METEOR = sig(
            "FUTURE_METEOR", "מטאור מהעתיד", listOf(Spell.TIME_STOP, Spell.METEOR), 0xFFFFC85A.toInt(), 0xFFFFF4D0.toInt(),
            "מטאור נוסף מגיע מהעתיד אחרי 2.5 שניות ופוגע מהר (20 נזק). הלחש השני מהזוג עולה חצי מאנה.", Tier.STRONG,
        )
        val QUICKSAND = sig(
            "QUICKSAND", "בוץ טובעני", listOf(Spell.EARTHQUAKE, Spell.WATER_WAVE), 0xFF8A6A3A.toInt(), 0xFFD8C090.toInt(),
            "היריב שוקע בבוץ: שורשים ל־4 שניות, מאנה איטית ל־3 שניות והלחשים שלו באוויר מואטים.", Tier.REGULAR,
        )
        val FOREST_FIRE = sig(
            "FOREST_FIRE", "שריפת יער", listOf(Spell.THORNS, Spell.FIREBALL), 0xFFFF6A1A.toInt(), 0xFFB8FF6A.toInt(),
            "הקוצים עולים באש: היריב נשרף (3 נזק בשנייה ל־3 שניות) ונשאר לכוד עוד שנייה וחצי.", Tier.REGULAR,
        )
        val GAS_BLAST = sig(
            "GAS_BLAST", "פיצוץ גז", listOf(Spell.POISON_CLOUD, Spell.FIREBALL), 0xFFC8E04A.toInt(), 0xFFFFE070.toInt(),
            "ענן הרעל מתפוצץ: 8 נזק שעובר מגנים, ו־12 אם היריב מורעל.", Tier.REGULAR,
        )
        val AVALANCHE = sig(
            "AVALANCHE", "מפולת", listOf(Spell.EARTHQUAKE, Spell.ICE), 0xFFCFE8F4.toInt(), 0xFFFFFFFF.toInt(),
            "3 גושי קרח מתגלגלים אל היריב (4 נזק כל אחד). האחרון מקפיא אותו לרגע.", Tier.REGULAR,
        )
        val TSUNAMI = sig(
            "TSUNAMI", "צונאמי", listOf(Spell.WATER_WAVE, Spell.VORTEX), 0xFF2A8AFF.toInt(), 0xFFB8E4FF.toInt(),
            "גל ענק בולע את כל הלחשים שבדרך אליך ומתנפץ על היריב: 6 נזק ועוד חצי מהנזק שנבלע.", Tier.STRONG,
        )
        val ERUPTION = sig(
            "ERUPTION", "התפרצות", listOf(Spell.LAVA_BURST, Spell.EARTHQUAKE), 0xFFFF3A10.toInt(), 0xFFFFB050.toInt(),
            "האדמה נפתחת: 4 גושי לבה פורצים מתחת ליריב במשך 2 שניות (5 נזק כל אחד). מגן עוצר רק אחד.", Tier.STRONG,
        )
        val BLADE_STORM = sig(
            "BLADE_STORM", "סופת להבים", listOf(Spell.WIND_BLADE, Spell.VORTEX), 0xFFDFFFF2.toInt(), 0xFFFFFFFF.toInt(),
            "5 להבי רוח בצורת מניפה (2.5 נזק כל אחד), וכל להב חותך בדרך לחש חלש של היריב.", Tier.REGULAR,
        )
        val HOLY_LIGHT = sig(
            "HOLY_LIGHT", "אור קדוש", listOf(Spell.LIGHT_BEAM, Spell.HEAL), 0xFFFFF4B0.toInt(), 0xFFFFFFFF.toInt(),
            "אור מרפא: 10 חיים, ניקוי מכל השפעה רעה והגנה מההשפעה הרעה הבאה ל־5 שניות.", Tier.STRONG,
        )
        val DARK_PACT = sig(
            "DARK_PACT", "ברית אופל", listOf(Spell.BLOOD_PACT, Spell.SHADOW_BOLT), 0xFF8A1A4A.toInt(), 0xFFD8B8FF.toInt(),
            "הדם שהקרבת חוזר כצל: 10 נזק ליריב שאי אפשר לחסום.", Tier.REGULAR,
        )
        val MANA_STORM = sig(
            "MANA_STORM", "סערת מאנה", listOf(Spell.MANA_MAGNET, Spell.LIGHTNING), 0xFF6A9CFF.toInt(), 0xFFE6F0FF.toInt(),
            "גונב 12 מאנה נוספות, והמאנה של היריב מתפרקת עליו: 4 נזק ועוד לפי המאנה שנשארה לו (עד 12).", Tier.REGULAR,
        )
        val DECOY_ARMY = sig(
            "DECOY_ARMY", "צבא כפילים", listOf(Spell.DECOY, Spell.BLINK), 0xFFE0D0FF.toInt(), 0xFFFFFFFF.toInt(),
            "שלושה כפילים במקום אחד: 3 הלחשים הבאים שמכוונים אליך פוגעים בכפילים (עד 8 שניות).", Tier.REGULAR,
        )
        val SPIRIT_STORM = sig(
            "SPIRIT_STORM", "רוחות ברק", listOf(Spell.FAMILIAR, Spell.LIGHTNING), 0xFF8FE8FF.toInt(), 0xFFFFFFFF.toInt(),
            "4 רוחות ברק מזנקות אל היריב (3 נזק כל אחת, חלקי דרך מגן).", Tier.REGULAR,
        )
        val EVENT_HORIZON = sig(
            "EVENT_HORIZON", "אופק אירועים", listOf(Spell.GRAVITY_WELL, Spell.TIME_STOP), 0xFF3A2A6A.toInt(), 0xFFFFD27A.toInt(),
            "הזמן והכבידה קורסים: כל הלחשים שבדרך אליך נעלמים, והיריב מהומם לשנייה.", Tier.STRONG,
        )
        val GLASS_STORM = sig(
            "GLASS_STORM", "סופת זכוכית", listOf(Spell.SANDSTORM, Spell.FIREBALL), 0xFFFFD8A0.toInt(), 0xFFFFFFFF.toInt(),
            "האש הופכת את החול לזכוכית: 5 רסיסים נסתרים עפים אל היריב (2.5 נזק כל אחד).", Tier.REGULAR,
        )
        val CRYSTAL_PRISON = sig(
            "CRYSTAL_PRISON", "כלא קריסטל", listOf(Spell.CAGE, Spell.ICE), 0xFFB8F4FF.toInt(), 0xFFFFE6B0.toInt(),
            "כלוב של קרח נסגר על היריב: קפוא ל־1.2 שניות.", Tier.REGULAR,
        )
        val BUBBLE_SHIELD = sig(
            "BUBBLE_SHIELD", "בועת מגן", listOf(Spell.BUBBLE, Spell.SHIELD), 0xFF8FE0FF.toInt(), 0xFFFFFFFF.toInt(),
            "מגן מים ל־3.5 שניות. כשהוא חוסם לחש – הוא מרפא אותך ב־6.", Tier.REGULAR,
        )
        val SUPERNOVA = sig(
            "SUPERNOVA", "סופרנובה", listOf(Spell.NOVA, Spell.BLOOD_PACT), 0xFFFF6A8A.toInt(), 0xFFFFFFFF.toInt(),
            "נובה ואז ברית דם: הכוכב מתפוצץ שוב – 12 נזק שאי אפשר לחסום והיריב מסונוור ל־2 שניות. בלי מאנה נוספת.", Tier.STRONG,
        )
        val CURSED_EARTH = sig(
            "CURSED_EARTH", "אדמה מקוללת", listOf(Spell.CURSE, Spell.EARTHQUAKE), 0xFF7A3AA8.toInt(), 0xFFE08AFF.toInt(),
            "האדמה עצמה מקללת: היריב מקבל 20% יותר נזק ל־6 שניות ומהומם לחצי שנייה.", Tier.REGULAR,
        )

        // ---- legendary triples of the expansion ----
        val DAWN = sig(
            "DAWN", "שחר הנצח", listOf(Spell.HEAL, Spell.BUBBLE, Spell.SHIELD), 0xFFFFE8C0.toInt(), 0xFFFFFFFF.toInt(),
            "ריפוי של 14, ניקוי מלא, מגן ל־2 שניות והגנה מהשפעות רעות ל־6 שניות.", Tier.TRIPLE,
        )
        val TEMPEST = sig(
            "TEMPEST", "סערת הים", listOf(Spell.WATER_WAVE, Spell.LIGHTNING, Spell.WIND_BLADE), 0xFF3AA8FF.toInt(), 0xFFFFFFFF.toInt(),
            "הים בולע את כל הלחשים שבדרך אליך, וברקים מכים ביריב 3 פעמים.", Tier.TRIPLE,
        )
        val ANCIENT_FOREST = sig(
            "ANCIENT_FOREST", "יער קדום", listOf(Spell.THORNS, Spell.POISON_CLOUD, Spell.HEAL), 0xFF4FB848.toInt(), 0xFFD8FF9A.toInt(),
            "היער מתעורר: היריב לכוד ומורעל ל־5 שניות, ואתה מתרפא באותו זמן.", Tier.TRIPLE,
        )
        val ETERNAL_NIGHT = sig(
            "ETERNAL_NIGHT", "ליל נצח", listOf(Spell.SHADOW_BOLT, Spell.CURSE, Spell.BLOOD_PACT), 0xFF4A1A6A.toInt(), 0xFFFF8AB8.toInt(),
            "לילה בלי סוף: 16 נזק שאי אפשר לחסום וקללה ל־6 שניות.", Tier.TRIPLE,
        )
        val STAR_COLLAPSE = sig(
            "STAR_COLLAPSE", "קריסת כוכב", listOf(Spell.GRAVITY_WELL, Spell.VORTEX, Spell.SHADOW_BOLT), 0xFF5A3ACF.toInt(), 0xFFE2C6FF.toInt(),
            "כוכב קורס בולע את כל הלחשים שבדרך אליך ויורה על היריב כוכב שחור שאי אפשר לחסום.", Tier.TRIPLE,
        )
        val VOLCANO = sig(
            "VOLCANO", "לב הר הגעש", listOf(Spell.FIREBALL, Spell.EARTHQUAKE, Spell.STONE_WALL), 0xFFFF4A10.toInt(), 0xFFFFD060.toInt(),
            "הר געש מתפרץ: 4 גושי לבה נופלים על היריב ומשאירים אותו בוער.", Tier.TRIPLE,
        )
        val TIME_LOOP = sig(
            "TIME_LOOP", "לולאת זמן", listOf(Spell.TIME_STOP, Spell.BLINK, Spell.MANA_MAGNET), 0xFFFFD27A.toInt(), 0xFFFFFFFF.toInt(),
            "חוזר כמה שניות אחורה: כל הלחשים שלך מוכנים מיד, 25 מאנה, והלחשים של היריב קפואים באוויר.", Tier.TRIPLE,
        )
        val TRICKSTER = sig(
            "TRICKSTER", "תעתוע", listOf(Spell.DECOY, Spell.BLINK, Spell.SANDSTORM), 0xFFE8D8B0.toInt(), 0xFFFFFFFF.toInt(),
            "נעלם בתוך החול: 3 כפילים סופגים לחשים, והלחשים שלך מוסתרים ל־5 שניות.", Tier.TRIPLE,
        )
        val SPIRIT_HOST = sig(
            "SPIRIT_HOST", "צבא רוחות", listOf(Spell.FAMILIAR, Spell.CAGE, Spell.MANA_MAGNET), 0xFF6CE0FF.toInt(), 0xFFE0FAFF.toInt(),
            "הכלוב משחרר צבא שלם: 6 רוחות מזנקות אל היריב בזו אחר זו.", Tier.TRIPLE,
        )
        val PRISM = sig(
            "PRISM", "פריזמה", listOf(Spell.LIGHT_BEAM, Spell.ICE, Spell.SHIELD), 0xFFFFFFFF.toInt(), 0xFFFF8AE0.toInt(),
            "האור נשבר בקרח לקשת: 4 קרני צבע שאי אפשר לחסום (4 נזק כל אחת).", Tier.TRIPLE,
        )
        val PLAGUE = sig(
            "PLAGUE", "מגפה", listOf(Spell.POISON_CLOUD, Spell.CURSE, Spell.GRAVITY_WELL), 0xFF9AC83A.toInt(), 0xFFE08AFF.toInt(),
            "מגפה קסומה: רעל חזק וקללה על היריב ל־5 שניות.", Tier.TRIPLE,
        )
        val SKY_SPEAR = sig(
            "SKY_SPEAR", "חנית השמיים", listOf(Spell.WIND_BLADE, Spell.LIGHTNING, Spell.LIGHT_BEAM), 0xFFE6F6FF.toInt(), 0xFFFFF0A0.toInt(),
            "חנית של רוח, ברק ואור: מהירה מאוד ואי אפשר לחסום אותה (16 נזק).", Tier.TRIPLE,
        )

        private val HEALING by lazy {
            setOf(SANCTUARY, PHOENIX, FROZEN_HEART, LIFE_DRAIN, STARFALL, DIVINE_PROTECTION, REBIRTH, HOLY_LIGHT, BUBBLE_SHIELD, DAWN, ANCIENT_FOREST)
        }
        private val GUARDING by lazy {
            setOf(MIRROR, FLAME_SHIELD, STATIC_BARRIER, FROST_ARMOR, FORTRESS, DECOY_ARMY, TSUNAMI, EVENT_HORIZON, TRICKSTER)
        }

        /** Every combo: signature ones first, then the generated pairs. */
        val entries: List<Combo> by lazy { build() }
        val pairs: List<Combo> by lazy { entries.filter { !it.isTriple } }
        val triples: List<Combo> by lazy { entries.filter { it.isTriple } }
        val signatures: List<Combo> by lazy { entries.filter { it.isSignature } }

        private val pairTable: Array<Combo?> by lazy {
            val n = Spell.entries.size
            val t = arrayOfNulls<Combo>(n * n)
            for (c in pairs) { t[c.a.ordinal * n + c.b.ordinal] = c; t[c.b.ordinal * n + c.a.ordinal] = c }
            t
        }
        private val byKeyMap: Map<String, Combo> by lazy { entries.associateBy { it.key } }

        /** The pair combo of two different spells (every pair has one), or null for the same spell. */
        fun of(x: Spell, y: Spell): Combo? = if (x == y) null else pairTable[x.ordinal * Spell.entries.size + y.ordinal]

        /** The triple combo of three different spells, if there is one. */
        fun triple(x: Spell, y: Spell, z: Spell): Combo? {
            if (x == y || y == z || x == z) return null
            return triples.firstOrNull { it.has(x) && it.has(y) && it.has(z) }
        }

        fun byCode(code: Int): Combo? = entries.getOrNull(code - FIRST_CODE)
        fun byKey(key: String): Combo? = byKeyMap[key]
        /** Like an enum's valueOf: throws for an unknown key. */
        fun valueOf(key: String): Combo = byKey(key) ?: throw IllegalArgumentException("No combo $key")

        /** Damage a spell really deals, for combo math (over-time spells count their ticks). */
        fun punch(s: Spell): Float = when (s) {
            Spell.POISON_CLOUD -> s.damage + Spell.VENOM_DPS * Spell.VENOM_TIME
            Spell.FAMILIAR -> s.damage * Spell.FAMILIAR_SHOTS
            else -> s.damage
        }

        /** Damage of the echo shot of a generated combo with attack [s]. */
        fun echoDamage(s: Spell, k: Float = ECHO_K): Float = (punch(s) * k).coerceAtLeast(ECHO_MIN)

        /** Damage of the merged shot of a fusion of [x] and [y]. */
        fun fusionDamage(x: Spell, y: Spell): Float = (punch(x) + punch(y)) * FUSION_K

        /** The recipe of two different spells, from their roles (Blink + an attack is an ambush). */
        fun recipeOf(x: Spell, y: Spell): Recipe {
            if ((x == Spell.BLINK && y.role == Role.ATTACK) || (y == Spell.BLINK && x.role == Role.ATTACK)) return Recipe.AMBUSH
            val r = setOf(x.role, y.role)
            fun has(a: Role, b: Role = a) = if (a == b) x.role == a && y.role == a else a in r && b in r
            return when {
                has(Role.ATTACK) -> Recipe.FUSION
                has(Role.ATTACK, Role.CONTROL) -> Recipe.STRIKE
                has(Role.ATTACK, Role.DEFENSE) -> Recipe.COUNTER
                has(Role.ATTACK, Role.HEAL) -> Recipe.LEECH
                has(Role.ATTACK, Role.UTILITY) -> Recipe.CHARGED
                Role.UTILITY in r -> Recipe.SURGE
                has(Role.DEFENSE, Role.HEAL) -> Recipe.SHELTER
                has(Role.DEFENSE) -> Recipe.BULWARK
                has(Role.DEFENSE, Role.CONTROL) -> Recipe.TRAP
                has(Role.CONTROL) -> Recipe.BINDING
                has(Role.HEAL, Role.CONTROL) -> Recipe.PURIFY
                else -> Recipe.SPRING
            }
        }

        private fun build(): List<Combo> {
            val out = ArrayList<Combo>(registry)
            val names = registry.mapTo(HashSet()) { it.hebrewName }
            val all = Spell.entries
            for (i in all.indices) for (j in i + 1 until all.size) {
                val x = all[i]; val y = all[j]
                if (registry.any { !it.isTriple && it.has(x) && it.has(y) }) continue
                val c = generate(x, y, names)
                c.ordinal = out.size
                names.add(c.hebrewName)
                out.add(c)
            }
            return out
        }

        private fun generate(x: Spell, y: Spell, taken: Set<String>): Combo {
            val recipe = recipeOf(x, y)
            // The attack (or the more expensive spell) leads the name and the look.
            val (p, q) = if (y.role == Role.ATTACK && x.role != Role.ATTACK || (x.role == y.role && punch(y) > punch(x))) y to x else x to y
            val strong = x.isUltimate || y.isUltimate || x.manaCost >= 40f || y.manaCost >= 40f
            val tier = if (strong) Tier.STRONG else Tier.REGULAR
            val color = mix(p.color, q.color, 0.45f)
            val glow = mix(p.glow, q.glow, 0.5f)
            val name: String
            val key: String
            if (recipe == Recipe.AMBUSH) {
                val atk = if (x == Spell.BLINK) y else x
                key = "AMBUSH_${atk.name}"
                name = AMBUSH_NAMES[atk] ?: "מארב ${atk.hebrewName}"
            } else {
                key = "P_${x.name}_${y.name}"
                val word = elementWord(p.element, q.element)
                name = recipe.nouns.map { "$it $word" }.firstOrNull { it !in taken }
                    ?: "${recipe.nouns[0]} $word של ${p.hebrewName}"
            }
            return Combo(key, name, listOf(p, q), color, glow, describe(recipe, p, q), tier, recipe)
        }

        private val AMBUSH_NAMES = mapOf(
            Spell.FAMILIAR to "יצור מתגנב",
            Spell.NOVA to "נובה מהצללים",
            Spell.POISON_CLOUD to "ענן מתגנב",
        )

        /** The Hebrew word for a pair of elements, used in generated names. */
        fun elementWord(e1: Element, e2: Element): String {
            val (a, b) = if (e1.ordinal <= e2.ordinal) e1 to e2 else e2 to e1
            return ELEMENT_WORDS[a.ordinal * Element.entries.size + b.ordinal] ?: "${a.hebrewName} ו${b.hebrewName}"
        }

        private val ELEMENT_WORDS: Array<String?> by lazy {
            val n = Element.entries.size
            val t = arrayOfNulls<String>(n * n)
            fun w(a: Element, b: Element, s: String) {
                val (x, y) = if (a.ordinal <= b.ordinal) a to b else b to a
                t[x.ordinal * n + y.ordinal] = s
            }
            val F = Element.FIRE; val I = Element.ICE; val L = Element.LIGHTNING; val E = Element.EARTH; val W = Element.WATER
            val A = Element.AIR; val N = Element.NATURE; val S = Element.SHADOW; val G = Element.LIGHT; val R = Element.ARCANE; val T = Element.TIME
            w(F, F, "התופת"); w(F, I, "האדים"); w(F, L, "הפלזמה"); w(F, E, "המאגמה"); w(F, W, "הקיטור"); w(F, A, "הלהט")
            w(F, N, "האפר"); w(F, S, "האש השחורה"); w(F, G, "השמש"); w(F, R, "האש הקסומה"); w(F, T, "הגחלים הנצחיות")
            w(I, I, "הקרחון"); w(I, L, "הברד החשמלי"); w(I, E, "הקרקע הקפואה"); w(I, W, "הכפור"); w(I, A, "השלג")
            w(I, N, "החורף"); w(I, S, "הצינה האפלה"); w(I, G, "הזוהר הקוטבי"); w(I, R, "הקריסטל"); w(I, T, "הנצח הקפוא")
            w(L, L, "הרעם"); w(L, E, "הסלע הרועם"); w(L, W, "הסערה"); w(L, A, "הרוח הרועמת"); w(L, N, "החשמל הירוק")
            w(L, S, "הברק השחור"); w(L, G, "ההבזק"); w(L, R, "המטען הקסום"); w(L, T, "התאוצה")
            w(E, E, "הסלע"); w(E, W, "הבוץ"); w(E, A, "החול"); w(E, N, "השורשים"); w(E, S, "המערה"); w(E, G, "אבן החן")
            w(E, R, "הרונות"); w(E, T, "המאובן")
            w(W, W, "הגאות"); w(W, A, "הערפל"); w(W, N, "הגשם"); w(W, S, "המצולות"); w(W, G, "הקשת"); w(W, R, "הכספית")
            w(W, T, "הגאות והשפל")
            w(A, A, "הסופה"); w(A, N, "העלים"); w(A, S, "הרפאים"); w(A, G, "השחר"); w(A, R, "האתר"); w(A, T, "ההד")
            w(N, N, "הפרא"); w(N, S, "הרעל"); w(N, G, "הפריחה"); w(N, R, "הפיות"); w(N, T, "העונות")
            w(S, S, "האופל"); w(S, G, "הדמדומים"); w(S, R, "הכישוף"); w(S, T, "האבדון")
            w(G, G, "הזוהר"); w(G, R, "הכוכבים"); w(G, T, "הנצח")
            w(R, R, "המאנה"); w(R, T, "הגורל"); w(T, T, "הזמן")
            t
        }

        /** What an element adds to a fusion hit. */
        fun elementStatus(e: Element): String = when (e) {
            Element.FIRE -> "בעירה"
            Element.ICE -> "האטת מאנה"
            Element.LIGHTNING -> "הלם קצר"
            Element.EARTH -> "רעד שמהמם לרגע"
            Element.WATER -> "האטה"
            Element.AIR -> "עיכוב בטעינה"
            Element.NATURE -> "רעל"
            Element.SHADOW -> "קללה קצרה"
            Element.LIGHT -> "בוהק של עוד נזק"
            Element.ARCANE -> "גניבת מאנה"
            Element.TIME -> "עיכוב בזמן"
        }

        /** What a control spell's status is called in generated descriptions. */
        fun controlStatus(s: Spell): String = when (s) {
            Spell.EARTHQUAKE -> "הימום"
            Spell.TIME_STOP -> "הקפאת הלחשים שלו באוויר"
            Spell.THORNS -> "שורשים"
            Spell.GRAVITY_WELL -> "האטת הלחשים שלו"
            Spell.SANDSTORM -> "הסתרת הלחשים שלך"
            Spell.CURSE -> "קללה"
            else -> "האטה"
        }

        private fun mix(a: Int, b: Int, t: Float): Int {
            fun ch(sh: Int) = ((((a ushr sh) and 0xFF) * (1f - t) + ((b ushr sh) and 0xFF) * t).toInt() and 0xFF) shl sh
            return ch(24) or ch(16) or ch(8) or ch(0)
        }

        private fun n(v: Float) = "⁦${Math.round(v)}⁩"

        private fun describe(r: Recipe, p: Spell, q: Spell): String = when (r) {
            Recipe.FUSION -> {
                val st = listOf(p.element, q.element).distinct().joinToString(" ו") { elementStatus(it) }
                "${p.hebrewName} ו${q.hebrewName} מתמזגים לקליע משולב: עוד ${n(fusionDamage(p, q))} נזק, ו$st."
            }
            Recipe.STRIKE -> "יריית הד של ${p.hebrewName} (${n(echoDamage(p))} נזק) שמוסיפה ${controlStatus(q)} חזק יותר."
            Recipe.COUNTER -> "יריית הד של ${p.hebrewName} (${n(echoDamage(p))} נזק), ומגן קצר עליך לשנייה וחצי."
            Recipe.LEECH -> "יריית הד של ${p.hebrewName} (${n(echoDamage(p, LEECH_ECHO_K))} נזק) שמרפאת אותך ב־${n(punch(p) * LEECH_HEAL_K)} כשהיא פוגעת."
            Recipe.CHARGED -> "יריית הד של ${p.hebrewName} (${n(echoDamage(p))} נזק), ו־${n(CHARGED_MANA)} מאנה חוזרות אליך."
            Recipe.SHELTER -> "מגן קצר וריפוי מתמשך: ${n(SHELTER_HPS * SHELTER_TIME)} חיים במשך ${n(SHELTER_TIME)} שניות."
            Recipe.BULWARK -> "מגן נוסף ל־2.5 שניות."
            Recipe.TRAP -> "מגן קצר, והיריב מקבל ${controlStatus(if (p.role == Role.CONTROL) p else q)}."
            Recipe.BINDING -> "שתי ההשפעות פוגעות ביריב שוב, חלש יותר: ${controlStatus(p)} ו${controlStatus(q)}."
            Recipe.PURIFY -> "מנקה ממך השפעות רעות, מרפא ${n(PURIFY_HEAL)}, והיריב מקבל ${controlStatus(if (p.role == Role.CONTROL) p else q)} חלש."
            Recipe.SPRING -> "ריפוי של ${n(SPRING_HEAL)}, ניקוי, והגנה מההשפעה הרעה הבאה."
            Recipe.SURGE -> "${n(SURGE_MANA)} מאנה חוזרות אליך, וכל זמני הטעינה קצרים בשנייה."
            Recipe.AMBUSH -> {
                val atk = if (p == Spell.BLINK) q else p
                "השיגור מעביר את ${atk.hebrewName} לצד הלא צפוי: יריית מארב של ${n(echoDamage(atk, AMBUSH_K))} נזק שעוברת מגנים, מערבולות וחומות."
            }
            Recipe.SIGNATURE -> ""
        }
    }
}
