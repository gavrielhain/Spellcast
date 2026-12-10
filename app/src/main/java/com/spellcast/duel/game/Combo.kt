package com.spellcast.duel.game

/**
 * Named combos. Every pair of two different spells cast within [Spell.COMBO_WINDOW] is a named
 * combo (21 pairs), and six secret triples fire when three different spells are cast within
 * [TRIPLE_WINDOW]. Order never matters.
 *
 * Costs and limits (on top of the spells' own mana):
 *  - regular pair: +10% of max mana, strong pair: +20%, triple: +35%;
 *  - a dual cast (both hands) of a pair: +5% more, and the combo is 30% stronger;
 *  - the same combo has an 8 s cooldown; a triple works once per duel;
 *  - Fortress and Divine Protection can't follow each other (or themselves);
 *  - combo heals are halved while the caster is above 70% HP.
 *
 * ## Balance table
 * "Value" counts 1 HP of damage dealt or healed as 1. The spells' own values (a 40% shield /
 * dodge rate assumed for the opponent): Fire 14, Lightning 12, Ice 15 (9 + mana slow), Shield 8
 * (blocks ~0.55 of a 14-damage attack), Vortex 10, Heal 16, Meteor 34 (70 mana).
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
 * | Elemental Storm   | 41 | 10 unblockable + burn 2 × 3 s + slow ≈ 16                    | 39%  | 35 |
 * | Divine Protection | 34 | reflect everything 2.5 s (≈ 10) + 1.5 hp/s ≈ 14              | 41%  | 35 |
 * | Apocalypse        | 56 | 24 unblockable                                               | 43%  | 35 |
 * | Rebirth           | 64 | back to 50% from <25%, else heal 20 (≈ 22 typical)           | 34%  | 35 |
 * | Ice Age           | 33 | foe and its shots frozen 2.5 s ≈ 12.5                        | 38%  | 35 |
 * | Plasma Storm      | 36 | 3.5 dps × 4 s = 14, ignores shields                          | 39%  | 35 |
 *
 * Per mana the combos are close to neutral (e.g. Firestorm: 35 value for 55 mana vs 26 for
 * 45), so they reward timing and variety rather than spamming, and the 8 s cooldown stops
 * repeats. A dual cast adds +5 mana and makes the bonus ×1.3.
 */
enum class Combo(
    val hebrewName: String,
    val spells: List<Spell>,
    val color: Int,
    val glow: Int,
    val description: String,
    val tier: Tier,
) {
    STEAM(
        "ענן קיטור", listOf(Spell.FIREBALL, Spell.ICE), 0xFFCFE3EE.toInt(), 0xFFFFFFFF.toInt(),
        "ענן קיטור סמיך מכסה את המסך של היריב ל־3 שניות ומסתיר ממנו את הלחשים שלך.", Tier.REGULAR
    ),
    SHATTER(
        "ניפוץ", listOf(Spell.LIGHTNING, Spell.ICE), 0xFF6FE4FF.toInt(), 0xFFE6FCFF.toInt(),
        "אם היריב מואט מקרח – הלחש מהשילוב עושה כמעט נזק כפול ומנפץ אותו כמו זכוכית.", Tier.REGULAR
    ),
    FIRESTORM(
        "סופת אש", listOf(Spell.FIREBALL, Spell.LIGHTNING), 0xFFFF5A1F.toInt(), 0xFFFFD060.toInt(),
        "גשם של אש יורד על היריב ל־3 שניות: 9 נזק בסך הכול (חצי מזה דרך מגן).", Tier.REGULAR
    ),
    MIRROR(
        "קיר מראה", listOf(Spell.SHIELD, Spell.VORTEX), 0xFFC8B4FF.toInt(), 0xFFF4EEFF.toInt(),
        "קיר מראה מחזיר את 2 הלחשים הבאים שמגיעים אליך (במשך עד 6 שניות).", Tier.REGULAR
    ),
    SANCTUARY(
        "מקדש", listOf(Spell.HEAL, Spell.SHIELD), 0xFFFFD96A.toInt(), 0xFFFFF6D0.toInt(),
        "מגן ארוך ועוד ריפוי מתמשך של 2 חיים בכל שנייה.", Tier.REGULAR
    ),
    FLAME_SHIELD(
        "מגן להבות", listOf(Spell.FIREBALL, Spell.SHIELD), 0xFFFF7A1A.toInt(), 0xFFFFC040.toInt(),
        "מגן בוער ל־3 שניות. מי שהלחש שלו פוגע במגן – נשרף לאט.", Tier.REGULAR
    ),
    FIRE_TORNADO(
        "טורנדו אש", listOf(Spell.FIREBALL, Spell.VORTEX), 0xFFFF6A20.toInt(), 0xFFFFE070.toInt(),
        "טורנדו אש מסתובב נע לאט אל היריב, שורף אותו, ומשמיד בדרך לחשים חלשים שנשלחו אליך.", Tier.REGULAR
    ),
    PHOENIX(
        "עוף החול", listOf(Spell.FIREBALL, Spell.HEAL), 0xFFFF8A2A.toInt(), 0xFFFFF0A0.toInt(),
        "ציפור אש עפה אל היריב. כשהיא פוגעת – היא מרפאת אותך בשליש מהנזק.", Tier.REGULAR
    ),
    STATIC_BARRIER(
        "מחסום חשמלי", listOf(Spell.LIGHTNING, Spell.SHIELD), 0xFF8FD8FF.toInt(), 0xFFFFFFFF.toInt(),
        "מגן מתפצפץ ל־3 שניות. מי שפוגע בו – מהומם לשנייה ולא יכול להטיל.", Tier.REGULAR
    ),
    STORM_EYE(
        "עין הסערה", listOf(Spell.LIGHTNING, Spell.VORTEX), 0xFF9C8CFF.toInt(), 0xFFE6E0FF.toInt(),
        "ברק שרשרת קופץ ופוגע ביריב פעמיים (נזק מופחת בכל פגיעה).", Tier.REGULAR
    ),
    ADRENALINE(
        "אדרנלין", listOf(Spell.LIGHTNING, Spell.HEAL), 0xFFFFE04A.toInt(), 0xFFFFFFC0.toInt(),
        "ל־4 שניות זמני הטעינה של כל הלחשים שלך קצרים ב־40%.", Tier.REGULAR
    ),
    FROST_ARMOR(
        "שריון כפור", listOf(Spell.SHIELD, Spell.ICE), 0xFFA8F0FF.toInt(), 0xFFFFFFFF.toInt(),
        "מגן קריסטל ל־3 שניות. מי שפוגע בו – המאנה שלו מואטת ל־5 שניות.", Tier.REGULAR
    ),
    BLIZZARD(
        "סופת שלגים", listOf(Spell.ICE, Spell.VORTEX), 0xFFDFF6FF.toInt(), 0xFFFFFFFF.toInt(),
        "סופת שלג מאטה לחצי מהירות את כל הלחשים של היריב שבאוויר, ל־3 שניות.", Tier.REGULAR
    ),
    FROZEN_HEART(
        "לב קפוא", listOf(Spell.ICE, Spell.HEAL), 0xFF7FD8FF.toInt(), 0xFFE0FFFF.toInt(),
        "ריפוי בינוני שגם מנקה ממך כל השפעה רעה: שריפה, האטה, הימום, קיפאון ורעל.", Tier.REGULAR
    ),
    METEOR_SHOWER(
        "גשם מטאורים", listOf(Spell.FIREBALL, Spell.METEOR), 0xFFFF4A10.toInt(), 0xFFFFC060.toInt(),
        "במקום מטאור אחד – 5 מטאורים קטנים במשך 3 שניות. מגן עוצר רק אחד מהם.", Tier.STRONG
    ),
    THUNDER_STAR(
        "כוכב רעם", listOf(Spell.LIGHTNING, Spell.METEOR), 0xFFB8E0FF.toInt(), 0xFFFFFFFF.toInt(),
        "המטאור עטוף בברקים ומהמם את היריב לשנייה וחצי כשהוא נוחת.", Tier.STRONG
    ),
    FORTRESS(
        "מבצר", listOf(Spell.SHIELD, Spell.METEOR), 0xFFD8C49A.toInt(), 0xFFFFF2C8.toInt(),
        "כיפת אבן ענקית: 2 שניות שבהן שום דבר לא פוגע בך. אי אפשר פעמיים ברצף.", Tier.STRONG
    ),
    COMET(
        "שביט", listOf(Spell.ICE, Spell.METEOR), 0xFF9FF4FF.toInt(), 0xFFFFFFFF.toInt(),
        "שביט קרח שמקפיא את היריב בתוך גוש קרח לשנייה וחצי.", Tier.STRONG
    ),
    LIFE_DRAIN(
        "שאיבת חיים", listOf(Spell.VORTEX, Spell.HEAL), 0xFF5CFF7A.toInt(), 0xFFC8FFD0.toInt(),
        "קרן ירוקה גונבת חיים מהיריב במשך 3 שניות. מגן של היריב קוטע אותה.", Tier.STRONG
    ),
    BLACK_HOLE(
        "חור שחור", listOf(Spell.VORTEX, Spell.METEOR), 0xFF8A5CFF.toInt(), 0xFFE2C6FF.toInt(),
        "חור שחור בולע את כל הלחשים של היריב שבאוויר ואז מתפוצץ עליו.", Tier.STRONG
    ),
    STARFALL(
        "ברכת הכוכבים", listOf(Spell.HEAL, Spell.METEOR), 0xFFFFE89A.toInt(), 0xFFFFFFFF.toInt(),
        "כוכבים נופלים עליך (ריפוי גדול) ועל היריב (נזק בינוני) באותו רגע.", Tier.STRONG
    ),

    // Legendary triples.
    ELEMENTAL_STORM(
        "סערת היסודות", listOf(Spell.FIREBALL, Spell.ICE, Spell.LIGHTNING), 0xFFFF6AD5.toInt(), 0xFFFFFFFF.toInt(),
        "נזק כבד שעובר דרך מגנים, ועוד שריפה והאטה.", Tier.TRIPLE
    ),
    DIVINE_PROTECTION(
        "הגנה אלוהית", listOf(Spell.SHIELD, Spell.HEAL, Spell.VORTEX), 0xFFFFF2A0.toInt(), 0xFFFFFFFF.toInt(),
        "כל הלחשים שמגיעים אליך חוזרים ליריב ל־2.5 שניות, ובינתיים אתה מתרפא.", Tier.TRIPLE
    ),
    APOCALYPSE(
        "קץ העולם", listOf(Spell.METEOR, Spell.VORTEX, Spell.LIGHTNING), 0xFFFF2A2A.toInt(), 0xFFFFD0A0.toInt(),
        "המכה החזקה ביותר במשחק – שום מגן לא עוצר אותה.", Tier.TRIPLE
    ),
    REBIRTH(
        "לידה מחדש", listOf(Spell.FIREBALL, Spell.HEAL, Spell.METEOR), 0xFFFFB040.toInt(), 0xFFFFF6D0.toInt(),
        "אם יש לך פחות מ־25% חיים – חוזר ל־50%. אחרת – ריפוי גדול.", Tier.TRIPLE
    ),
    ICE_AGE(
        "עידן הקרח", listOf(Spell.ICE, Spell.VORTEX, Spell.SHIELD), 0xFFBFF8FF.toInt(), 0xFFFFFFFF.toInt(),
        "מקפיא את היריב ואת כל הלחשים שלו באוויר ל־2.5 שניות.", Tier.TRIPLE
    ),
    PLASMA_STORM(
        "סערת פלזמה", listOf(Spell.LIGHTNING, Spell.FIREBALL, Spell.VORTEX), 0xFFE05CFF.toInt(), 0xFFFFD0FF.toInt(),
        "פלזמה שורפת את היריב לאורך זמן. מגן לא עוזר נגדה – רק ריפוי.", Tier.TRIPLE
    );

    enum class Tier(val extraMana: Float, val hebrew: String) {
        REGULAR(10f, "רגיל"), STRONG(20f, "חזק"), TRIPLE(35f, "אגדי")
    }

    /** Network code: 0 = no combo, 1 = (old) generic combo, 2+ = named combo. */
    val code: Int get() = FIRST_CODE + ordinal

    val isTriple: Boolean get() = spells.size == 3
    val a: Spell get() = spells[0]
    val b: Spell get() = spells[1]

    /** Extra mana for this combo; a dual cast pays [DUAL_EXTRA] more. */
    fun extraMana(dual: Boolean = false): Float = tier.extraMana + if (dual) DUAL_EXTRA else 0f

    /** Wizard level needed for all spells of the combo. */
    val unlockLevel: Int get() = spells.maxOf { it.unlockLevel }

    fun has(s: Spell) = s in spells

    fun partnerOf(s: Spell): Spell? = if (isTriple || s !in spells) null else spells.first { it != s }

    /** Can't be used right after itself or the other one of the pair (anti-stalling). */
    val noRepeat: Boolean get() = this == FORTRESS || this == DIVINE_PROTECTION

    /** Heals the caster (healing is halved above 70% HP). */
    val heals: Boolean get() = this in HEALING

    companion object {
        const val NONE = 0
        const val GENERIC = 1
        private const val FIRST_CODE = 2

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

        private val HEALING by lazy { setOf(SANCTUARY, PHOENIX, FROZEN_HEART, LIFE_DRAIN, STARFALL, DIVINE_PROTECTION, REBIRTH) }

        val pairs: List<Combo> by lazy { entries.filter { !it.isTriple } }
        val triples: List<Combo> by lazy { entries.filter { it.isTriple } }

        /** The pair combo of two different spells (every pair has one), or null for the same spell. */
        fun of(x: Spell, y: Spell): Combo? =
            if (x == y) null else pairs.firstOrNull { it.has(x) && it.has(y) }

        /** The triple combo of three different spells, if there is one. */
        fun triple(x: Spell, y: Spell, z: Spell): Combo? {
            if (x == y || y == z || x == z) return null
            return triples.firstOrNull { it.has(x) && it.has(y) && it.has(z) }
        }

        fun byCode(code: Int): Combo? = entries.getOrNull(code - FIRST_CODE)
    }
}
