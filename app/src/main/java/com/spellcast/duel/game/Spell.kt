package com.spellcast.duel.game

/** The elements spells belong to (combos are generated from them). */
enum class Element(val hebrewName: String, val color: Int) {
    FIRE("אש", 0xFFFF7A1A.toInt()),
    ICE("קרח", 0xFF9FF4FF.toInt()),
    LIGHTNING("ברק", 0xFF8FD8FF.toInt()),
    EARTH("אדמה", 0xFFB8875A.toInt()),
    WATER("מים", 0xFF3FA8FF.toInt()),
    AIR("רוח", 0xFFCFF5E8.toInt()),
    NATURE("טבע", 0xFF7BE05A.toInt()),
    SHADOW("צל", 0xFF8A5CC8.toInt()),
    LIGHT("אור", 0xFFFFF0A0.toInt()),
    ARCANE("קסם טהור", 0xFFB46CFF.toInt()),
    TIME("זמן", 0xFFFFD27A.toInt()),
}

/** What a spell is for. */
enum class Role(val hebrewName: String) {
    ATTACK("התקפה"), DEFENSE("הגנה"), HEAL("ריפוי"), CONTROL("שליטה"), UTILITY("עזר"),
}

/**
 * All spells. Timings are in seconds, mana and HP on a 0..100 scale.
 *
 * @param travelTime projectile flight time from caster to target (0 for self spells).
 * @param unlockLevel wizard level needed to use the spell.
 */
enum class Spell(
    val id: Int,
    val hebrewName: String,
    val shapeName: String,
    val manaCost: Float,
    val damage: Float,
    val cooldown: Float,
    val travelTime: Float,
    val unlockLevel: Int,
    /** The spell's own colors; [color] and [glow] give the colors to draw with (custom ones too). */
    val baseColor: Int,
    val baseGlow: Int,
    val description: String,
    val counters: String,
    val element: Element,
    val role: Role,
    /** A second element for hybrid spells (Lava Burst is fire and earth). */
    val element2: Element? = null,
) {
    FIREBALL(
        0, "כדור אש", "משולש", 20f, 14f, 0.8f, 1.3f, 1,
        0xFFFF7A1A.toInt(), 0xFFFFC040.toInt(),
        "כדור להבה מהיר עם נזק בינוני.",
        "נחסם על ידי מגן. מערבולת מחזירה אותו.",
        Element.FIRE, Role.ATTACK,
    ),
    LIGHTNING(
        1, "ברק", "זיגזג", 25f, 12f, 1.2f, 0.6f, 3,
        0xFF8FD8FF.toInt(), 0xFFE6F6FF.toInt(),
        "מהיר מאוד, וחודר חלקית דרך מגנים (40% נזק).",
        "קשה לחסום בזמן. מגן מפחית אותו, מערבולת מחזירה.",
        Element.LIGHTNING, Role.ATTACK,
    ),
    SHIELD(
        2, "מגן", "עיגול", 15f, 0f, 1.5f, 0f, 1,
        0xFF5CC8FF.toInt(), 0xFFB0E8FF.toInt(),
        "חוסם את הלחש הבא שפוגע בך במשך 2 שניות.",
        "עוצר כדור אש, קרח ומטאור (מטאור חודר חלקית).",
        Element.ARCANE, Role.DEFENSE,
    ),
    ICE(
        3, "חוד קרח", "V", 15f, 9f, 0.7f, 1.4f, 1,
        0xFF9FF4FF.toInt(), 0xFFFFFFFF.toInt(),
        "נזק נמוך, אבל מאט את התחדשות המאנה של היריב ל־4 שניות.",
        "נחסם על ידי מגן. מצוין לפני מטאור של היריב.",
        Element.ICE, Role.ATTACK,
    ),
    VORTEX(
        4, "מערבולת", "ספירלה", 30f, 0f, 2.5f, 0f, 6,
        0xFFB46CFF.toInt(), 0xFFE2C6FF.toInt(),
        "שואבת את הלחש הבא שמגיע אליך תוך 1.6 שניות ומחזירה אותו ליריב.",
        "הופכת כל לחש תוקף נגד מי שהטיל אותו.",
        Element.AIR, Role.DEFENSE, Element.ARCANE,
    ),
    HEAL(
        5, "ריפוי", "קו למעלה", 25f, 0f, 4f, 0f, 1,
        0xFF5CFF9A.toInt(), 0xFFC8FFD8.toInt(),
        "משקם 16 נקודות חיים.",
        "שימושי אחרי מטח. לא חוסם כלום.",
        Element.NATURE, Role.HEAL,
    ),
    METEOR(
        6, "מטאור", "כוכב", 70f, 34f, 8f, 2.0f, 10,
        0xFFFF3D1F.toInt(), 0xFFFFD27A.toInt(),
        "לחש־על: עולה 70 מאנה. נופל מהשמיים בנזק אדיר.",
        "מגן חוסם רק חצי. מערבולת מחזירה אותו!",
        Element.FIRE, Role.ATTACK, Element.EARTH,
    ),

    // ---- The expansion spells (ids 7..27, appended so saved ids never change) ----

    STONE_WALL(
        7, "קיר אבן", "חומה", 20f, 0f, 5f, 0f, 7,
        0xFFB8875A.toInt(), 0xFFE8D0A8.toInt(),
        "חומת סלעים שחוסמת עד 2 לחשים במשך 4 שניות.",
        "ברק עובר מעל החומה. מטאור, נובה ופרץ לבה מנפצים אותה וחודרים חלקית.",
        Element.EARTH, Role.DEFENSE,
    ),
    EARTHQUAKE(
        8, "רעידת אדמה", "Z", 30f, 10f, 4f, 1.0f, 16,
        0xFFC8904A.toInt(), 0xFFFFD8A0.toInt(),
        "גל רעידה באדמה: נזק בינוני ומהמם את היריב לשנייה.",
        "מגן חוסם אותה. שיגור מתחמק.",
        Element.EARTH, Role.CONTROL,
    ),
    POISON_CLOUD(
        9, "ענן רעל", "S", 25f, 4f, 3f, 1.5f, 9,
        0xFF8CE04A.toInt(), 0xFFD8FF9A.toInt(),
        "ענן ירוק איטי שמרעיל: 12 נזק נוסף לאורך 5 שניות.",
        "ריפוי ובועה מנקים רעל. גל מים מחזיר את הענן.",
        Element.NATURE, Role.ATTACK,
    ),
    WIND_BLADE(
        10, "להב רוח", "קו לצד", 10f, 7f, 0.6f, 0.4f, 5,
        0xFFCFF5E8.toInt(), 0xFFFFFFFF.toInt(),
        "מהיר מאוד ונזק נמוך. חותך בדרך לחש חלש אחד של היריב.",
        "זול ומהיר – מעולה להפריע. מגן חוסם אותו.",
        Element.AIR, Role.ATTACK,
    ),
    WATER_WAVE(
        11, "גל מים", "C", 20f, 0f, 4f, 0f, 18,
        0xFF3FA8FF.toInt(), 0xFFB8E4FF.toInt(),
        "דוחף אחורה את כל הלחשים שבדרך אליך ומכבה בעירה ממך.",
        "קונה זמן נגד מטחים ומטאורים.",
        Element.WATER, Role.DEFENSE,
    ),
    MANA_MAGNET(
        12, "מגנט מאנה", "U", 10f, 0f, 6f, 0f, 23,
        0xFF5A8CFF.toInt(), 0xFFC8D8FF.toInt(),
        "גונב עד 22 מאנה מהיריב ומעביר אותה אליך.",
        "הכי טוב כשהיריב חוסך מאנה למטאור.",
        Element.ARCANE, Role.UTILITY,
    ),
    DECOY(
        13, "כפיל", "8", 25f, 0f, 7f, 0f, 33,
        0xFFD8B8FF.toInt(), 0xFFFFFFFF.toInt(),
        "כפיל קסום שסופג את הלחש הבא שמכוון אליך (6 שניות).",
        "סופג גם מטאור! לחש אגדי עובר דרכו.",
        Element.ARCANE, Role.DEFENSE,
    ),
    TIME_STOP(
        14, "עצירת זמן", "אינסוף", 45f, 0f, 12f, 0f, 55,
        0xFFFFD27A.toInt(), 0xFFFFF4D0.toInt(),
        "מקפיא את כל הלחשים באוויר ל־1.5 שניות.",
        "זמן להרים מגן או להטיל בחזרה.",
        Element.TIME, Role.CONTROL,
    ),
    SHADOW_BOLT(
        15, "חץ צל", "7", 20f, 13f, 1.0f, 1.1f, 14,
        0xFF8A5CC8.toInt(), 0xFFD8B8FF.toInt(),
        "נזק בינוני שמתעלם מחצי ממגן.",
        "מגן חוסם רק חצי. מערבולת מחזירה אותו.",
        Element.SHADOW, Role.ATTACK,
    ),
    LIGHT_BEAM(
        16, "קרן אור", "L", 40f, 16f, 3f, 0.12f, 48,
        0xFFFFF0A0.toInt(), 0xFFFFFFFF.toInt(),
        "פוגע כמעט מיד, אבל עולה הרבה מאנה.",
        "כמעט אי אפשר להגיב – רק מגן שכבר מורם עוצר.",
        Element.LIGHT, Role.ATTACK,
    ),
    THORNS(
        17, "קוצים", "לולאות", 20f, 5f, 4f, 1.2f, 20,
        0xFF4FB848.toInt(), 0xFFB8FF9A.toInt(),
        "שורשים קוצניים שמאטים את ההטלה של היריב ל־3 שניות.",
        "בועה מגינה מהשורשים.",
        Element.NATURE, Role.CONTROL,
    ),
    CAGE(
        18, "כלוב", "קשת", 20f, 0f, 1.5f, 0f, 45,
        0xFFFFB84A.toInt(), 0xFFFFE6B0.toInt(),
        "לוכד את הלחש הבא שמגיע אליך. הטל כלוב שוב כדי לזרוק אותו בחזרה!",
        "הלחש הלכוד נעלם אחרי 8 שניות.",
        Element.ARCANE, Role.DEFENSE,
    ),
    BLOOD_PACT(
        19, "ברית דם", "לב", 0f, 0f, 10f, 0f, 42,
        0xFFD81E3A.toInt(), 0xFFFF8A9A.toInt(),
        "מקריב 12 חיים ומקבל מיד 45 מאנה.",
        "לא יכול להפיל אותך מתחת ל־1 חיים.",
        Element.SHADOW, Role.UTILITY,
    ),
    FAMILIAR(
        20, "זימון יצור", "α", 35f, 3f, 9f, 0f, 36,
        0xFF6CE0FF.toInt(), 0xFFE0FAFF.toInt(),
        "יצור קסום שיורה 5 יריות חלשות במשך 6 שניות.",
        "כל יריה נחסמת במגן. מושלם ללחץ מתמשך.",
        Element.ARCANE, Role.ATTACK,
    ),
    GRAVITY_WELL(
        21, "באר כבידה", "משולש הפוך", 30f, 0f, 8f, 0f, 51,
        0xFF6A4CFF.toInt(), 0xFFB8A8FF.toInt(),
        "מאטה ומושכת אליה את לחשי היריב ל־3 שניות, ומרסקת את החלשים.",
        "לחשים חזקים יוצאים ממנה איטיים – זמן להגיב.",
        Element.ARCANE, Role.CONTROL,
    ),
    LAVA_BURST(
        22, "פרץ לבה", "הר", 40f, 24f, 3f, 2.2f, 30,
        0xFFFF4A1A.toInt(), 0xFFFFB050.toInt(),
        "גוש לבה איטי בנזק גבוה מאוד.",
        "איטי – קל לחסום. מנפץ קיר אבן.",
        Element.FIRE, Role.ATTACK, Element.EARTH,
    ),
    BLINK(
        23, "שיגור", "זווית", 15f, 0f, 5f, 0f, 27,
        0xFFE8FFF8.toInt(), 0xFF9AFFE0.toInt(),
        "מתחמק לגמרי מהלחש הבא שמגיע תוך 1.5 שניות.",
        "דורש תזמון – הטל ממש לפני הפגיעה.",
        Element.AIR, Role.DEFENSE,
    ),
    BUBBLE(
        24, "בועה", "אומגה", 20f, 0f, 5f, 0f, 12,
        0xFF7FD8FF.toInt(), 0xFFE8FAFF.toInt(),
        "מרפא 8 ומגינה מהאפקט השלילי הבא (הימום, קיפאון, בעירה, רעל, שורשים, קללה).",
        "ההגנה נשמרת 8 שניות.",
        Element.WATER, Role.HEAL,
    ),
    SANDSTORM(
        25, "סופת חול", "שעון חול", 25f, 0f, 9f, 0f, 39,
        0xFFE0B870.toInt(), 0xFFFFE8B8.toInt(),
        "ל־4 שניות הלחשים שלך מוסתרים מהיריב עד שהם קרובים אליו.",
        "שלב עם לחש איטי כמו מטאור.",
        Element.EARTH, Role.CONTROL, Element.AIR,
    ),
    CURSE(
        26, "קללה", "סימן שאלה", 20f, 4f, 6f, 1.0f, 25,
        0xFF9A2AC8.toInt(), 0xFFE08AFF.toInt(),
        "היריב מקבל 20% יותר נזק במשך 5 שניות.",
        "בועה מגינה מהקללה.",
        Element.SHADOW, Role.CONTROL,
    ),
    NOVA(
        27, "נובה", "יהלום", 100f, 40f, 10f, 1.6f, 58,
        0xFFFFF4C0.toInt(), 0xFFFFFFFF.toInt(),
        "לחש־על: דורש מאנה מלאה. פיצוץ אור ענק.",
        "מגן חוסם רק חצי. כפיל ושיגור מתחמקים ממנה.",
        Element.LIGHT, Role.ATTACK,
    );

    val isProjectile: Boolean get() = travelTime > 0f
    /** Ultimates need a lot of mana and can't go into a dual cast. */
    /** The color to draw with: the palette of whoever is being drawn ([SpellColors.current]), or the spell's own. */
    val color: Int get() = SpellColors.current?.color(this) ?: baseColor
    val glow: Int get() = SpellColors.current?.glow(this) ?: baseGlow

    val isUltimate: Boolean get() = this == METEOR || this == NOVA
    /** One of the seven spells of the original game. */
    val isClassic: Boolean get() = id < CLASSIC_COUNT
    /** Both elements (one or two). */
    val elements: List<Element> get() = listOfNotNull(element, element2)

    companion object {
        const val HEAL_AMOUNT = 16f
        const val SHIELD_DURATION = 2f
        const val VORTEX_DURATION = 1.6f
        const val ICE_SLOW_DURATION = 4f
        const val LIGHTNING_PIERCE = 0.4f
        const val METEOR_SHIELD_PIERCE = 0.5f
        const val COMBO_WINDOW = 1.5f
        const val COMBO_MULTIPLIER = 1.35f

        const val CLASSIC_COUNT = 7
        /** How many spells a loadout holds. */
        const val LOADOUT_SIZE = 7

        // Expansion spell numbers.
        const val WALL_CHARGES = 2
        const val WALL_TIME = 4f
        const val QUAKE_STUN = 1f
        const val VENOM_TIME = 5f
        const val VENOM_DPS = 2.4f
        const val WAVE_PUSH = 0.3f
        const val MAGNET_STEAL = 22f
        const val DECOY_TIME = 6f
        const val TIME_STOP_TIME = 1.5f
        const val SHADOW_PIERCE = 0.5f
        const val ROOT_TIME = 3f
        const val CAGE_TIME = 4f
        const val CAGE_HOLD = 8f
        const val PACT_HP = 12f
        const val PACT_MANA = 45f
        const val FAMILIAR_SHOTS = 5
        const val FAMILIAR_GAP = 1.2f
        const val FAMILIAR_TRAVEL = 1.0f
        const val GRAVITY_TIME = 3f
        const val GRAVITY_SPEED = 0.35f
        const val BLINK_TIME = 1.5f
        const val BUBBLE_HEAL = 8f
        const val BUBBLE_TIME = 8f
        const val SANDSTORM_TIME = 4f
        /** Hidden projectiles show once they are this far along. */
        const val HIDDEN_UNTIL = 0.7f
        const val CURSE_TIME = 5f
        const val CURSE_K = 1.2f
        const val NOVA_SHIELD_PIERCE = 0.5f
        const val LAVA_WALL_PIERCE = 0.5f

        fun byId(id: Int): Spell? = entries.firstOrNull { it.id == id }

        /** The original seven spells: the default loadout. */
        val classic: List<Spell> get() = entries.filter { it.isClassic }

        /** Spells that can also be unlocked early by beating a boss for the first time. */
        fun bossUnlock(s: Spell): Boss? = when (s) {
            EARTHQUAKE -> Boss.SNOW_GIANT
            POISON_CLOUD -> Boss.GIANT_SCORPION
            SHADOW_BOLT -> Boss.SHADOW_LORD
            LAVA_BURST -> Boss.LAVA_DEMON
            SANDSTORM -> Boss.SAND_GUARDIAN
            DECOY -> Boss.MIRROR_DEMON
            CURSE -> Boss.NECROMANCER
            THORNS -> Boss.DRYAD
            CAGE -> Boss.SPIDER_QUEEN
            WATER_WAVE -> Boss.SIREN
            FAMILIAR -> Boss.ARCANE_ENGINEER
            BLINK -> Boss.GRIFFIN
            BLOOD_PACT -> Boss.ALCHEMIST
            GRAVITY_WELL -> Boss.COSMIC_DEVOURER
            TIME_STOP -> Boss.CHRONOMANCER
            LIGHT_BEAM -> Boss.NEWBORN_STAR
            NOVA -> Boss.THE_VOID
            else -> null
        }

        /** The spells a boss's first defeat unlocks early. */
        fun unlockedBy(b: Boss): List<Spell> = entries.filter { bossUnlock(it) == b }
    }
}
