package com.spellcast.duel.game

/**
 * The shape of a signature attack: how many shots, from where and how they fly.
 * Every boss's signature attacks use different patterns, and no two bosses share a
 * pattern with the same look ([ShotKind]).
 */
enum class SigPattern(
    /** The Hebrew tip shown in the warning (and in the bestiary). */
    val tip: String,
) {
    /** Three shots at once, fanning out. */
    FAN("מניפה של שלוש התקפות – מגן אחד עוצר את כולן"),
    /** Four quick shots in a row. */
    CHAIN("ארבע התקפות ברצף – החזק את המגן"),
    /** Three shots that weave left and right. */
    ZIGZAG("שלוש התקפות מתפתלות"),
    /** Two shots curving in from both sides. */
    PINCER("שתי התקפות מהצדדים"),
    /** Five small shots that spiral in, one after the other. */
    SPIRAL("חמש התקפות בספירלה"),
    /** One very fast shot. */
    SNIPE("התקפה מהירה מאוד – הגב מהר!"),
    /** One slow, huge shot. */
    HEAVY("התקפה איטית וחזקה במיוחד – הרם מגן או פוצץ אותה"),
    /** Two shots: the second comes when the shield is down. */
    DELAYED("שתי התקפות – השנייה מאחרת!"),
    /** Three shots falling from three places. */
    RAIN("גשם משלושה כיוונים"),
    /** Two crossing shots, then one in the middle. */
    CROSS("שתיים מצטלבות ואחת באמצע"),
    /** Five small shots in a long wave. */
    WAVE("גל של חמש התקפות קטנות"),
    /** Four shots that circle wide before they strike. */
    ORBIT("ארבע התקפות שמקיפות את הזירה"),
}

/** One named signature attack of a boss. */
class Signature(
    val name: String,
    val pattern: SigPattern,
    val shot: ShotKind,
    /** The spell the shots are made of (Ice slows: only the Ice Witch uses it). */
    val spell: Spell = Spell.FIREBALL,
)

object BossSignatures {
    private fun s(name: String, p: SigPattern, k: ShotKind, spell: Spell = Spell.FIREBALL) = Signature(name, p, k, spell)

    /** The campaign bosses' signature attacks: two each, three for a chapter's final boss. */
    val all: Map<Boss, List<Signature>> = mapOf(
        // Chapter 1.
        Boss.FIRE_APPRENTICE to listOf(s("גחלים מתפזרות", SigPattern.FAN, ShotKind.NORMAL), s("שרשרת ניצוצות", SigPattern.CHAIN, ShotKind.NORMAL)),
        Boss.ICE_WITCH to listOf(s("מניפת כפור", SigPattern.FAN, ShotKind.FROST_ORB, Spell.ICE), s("רסיסי סופה", SigPattern.ZIGZAG, ShotKind.FROST_ORB, Spell.ICE)),
        Boss.LIGHTNING_LORD to listOf(s("מטר ברקים", SigPattern.RAIN, ShotKind.JOLT), s("פגיעת רעם", SigPattern.SNIPE, ShotKind.JOLT)),
        Boss.MIRROR_SPIRIT to listOf(s("השתקפות כפולה", SigPattern.PINCER, ShotKind.NORMAL), s("צלב המראות", SigPattern.CROSS, ShotKind.NORMAL)),
        Boss.NECROMANCER to listOf(s("מחול גולגולות", SigPattern.ORBIT, ShotKind.SKULL), s("קציר עצמות", SigPattern.WAVE, ShotKind.SKULL)),
        Boss.DRAGON to listOf(
            s("מטר גחלים", SigPattern.RAIN, ShotKind.LAVA), s("זנב של אש", SigPattern.ORBIT, ShotKind.LAVA),
            s("כדור השמש של הדרקון", SigPattern.HEAVY, ShotKind.LAVA),
        ),
        // Chapter 2.
        Boss.SHADOW_THIEF to listOf(s("פגיונות מהצללים", SigPattern.FAN, ShotKind.DAGGER), s("סכין בגב", SigPattern.DELAYED, ShotKind.DAGGER)),
        Boss.PUPPETEER to listOf(s("ריקוד הבובות", SigPattern.ZIGZAG, ShotKind.SHADOW), s("חוטים חוצים", SigPattern.CROSS, ShotKind.SHADOW)),
        Boss.ILLUSIONIST to listOf(s("אשליה מסתובבת", SigPattern.SPIRAL, ShotKind.SHADOW), s("מראות שבורות", SigPattern.PINCER, ShotKind.SHADOW)),
        Boss.VAMPIRE to listOf(s("להקת דם", SigPattern.WAVE, ShotKind.BAT), s("נשיכת חצות", SigPattern.SNIPE, ShotKind.BAT)),
        Boss.BAT_KING to listOf(s("ענן עטלפים", SigPattern.CHAIN, ShotKind.BAT), s("צלילה מהתקרה", SigPattern.RAIN, ShotKind.BAT)),
        Boss.SHADOW_LORD to listOf(
            s("כתר החושך", SigPattern.ORBIT, ShotKind.SHADOW), s("גל הצל", SigPattern.WAVE, ShotKind.SHADOW),
            s("חרב הליל", SigPattern.HEAVY, ShotKind.SHADOW),
        ),
        // Chapter 3.
        Boss.SNOW_GIANT to listOf(s("מפולת סלעים", SigPattern.RAIN, ShotKind.BOULDER), s("כדור שלג ענק", SigPattern.HEAVY, ShotKind.AVALANCHE)),
        Boss.STORM_SPIRIT to listOf(s("סופת שלגים", SigPattern.ZIGZAG, ShotKind.AVALANCHE), s("משב קפוא", SigPattern.WAVE, ShotKind.AVALANCHE)),
        Boss.FROST_WOLF to listOf(s("להקת זאבים", SigPattern.CHAIN, ShotKind.FANG), s("קפיצת ציד", SigPattern.SNIPE, ShotKind.FANG)),
        Boss.ICE_QUEEN to listOf(s("מחול הפתיתים", SigPattern.ORBIT, ShotKind.FROST_ORB), s("צלב הכפור", SigPattern.CROSS, ShotKind.FROST_ORB)),
        Boss.ICE_GOLEM to listOf(s("אגרוף קרחון", SigPattern.HEAVY, ShotKind.BOULDER), s("רעידת קרח", SigPattern.FAN, ShotKind.BOULDER)),
        Boss.FROZEN_KRAKEN to listOf(
            s("זרועות מקיפות", SigPattern.PINCER, ShotKind.TENTACLE), s("הצלפת זרועות", SigPattern.CHAIN, ShotKind.TENTACLE),
            s("מערבולת קפואה", SigPattern.SPIRAL, ShotKind.TENTACLE),
        ),
        // Chapter 4.
        Boss.SAND_GUARDIAN to listOf(s("סופת חול", SigPattern.WAVE, ShotKind.SAND), s("חולות טובעניים", SigPattern.DELAYED, ShotKind.SAND)),
        Boss.MIRROR_DEMON to listOf(s("קרני מראה", SigPattern.ZIGZAG, ShotKind.SUNBEAM), s("צלב השתקפויות", SigPattern.CROSS, ShotKind.SUNBEAM)),
        Boss.TIME_WIZARD to listOf(s("רגע שחוזר", SigPattern.DELAYED, ShotKind.TIME_ECHO), s("מחוגי השעון", SigPattern.SPIRAL, ShotKind.TIME_ECHO)),
        Boss.MUMMY to listOf(s("תחבושות מתעופפות", SigPattern.ZIGZAG, ShotKind.SAND), s("קללת הקבר", SigPattern.HEAVY, ShotKind.SAND)),
        Boss.GIANT_SCORPION to listOf(s("עוקץ כפול", SigPattern.PINCER, ShotKind.STINGER), s("מטר עוקצים", SigPattern.RAIN, ShotKind.STINGER)),
        Boss.PHARAOH to listOf(
            s("קרן השמש", SigPattern.SNIPE, ShotKind.SUNBEAM), s("גלגל השמש", SigPattern.ORBIT, ShotKind.SUNBEAM),
            s("גשם זהב", SigPattern.RAIN, ShotKind.SUNBEAM),
        ),
        // Chapter 5.
        Boss.LAVA_DEMON to listOf(s("פרץ מגמה", SigPattern.FAN, ShotKind.LAVA), s("נהר לבה", SigPattern.WAVE, ShotKind.LAVA)),
        Boss.TWINS to listOf(s("אש וכפור", SigPattern.PINCER, ShotKind.TWIN), s("ריקוד התאומים", SigPattern.ZIGZAG, ShotKind.TWIN)),
        Boss.SPELL_MIMIC to listOf(s("חיקוי מאחר", SigPattern.DELAYED, ShotKind.NORMAL), s("הד מסתחרר", SigPattern.SPIRAL, ShotKind.NORMAL)),
        Boss.BLIND_PROPHET to listOf(s("מבט הנבואה", SigPattern.SNIPE, ShotKind.EYE), s("עיניים בכל מקום", SigPattern.RAIN, ShotKind.EYE)),
        Boss.DEATH_KNIGHT to listOf(s("מגל הקציר", SigPattern.CROSS, ShotKind.SCYTHE), s("חיתוך המוות", SigPattern.HEAVY, ShotKind.SCYTHE)),
        Boss.CHAOS_GOD to listOf(
            s("סערת כאוס", SigPattern.SPIRAL, ShotKind.CHAOS), s("כאוס מתפצל", SigPattern.FAN, ShotKind.CHAOS),
            s("קריסת העולם", SigPattern.RAIN, ShotKind.CHAOS),
        ),
        // Chapter 6.
        Boss.DRYAD to listOf(s("פריחת קוצים", SigPattern.FAN, ShotKind.THORN), s("קוצים מתפתלים", SigPattern.ZIGZAG, ShotKind.THORN)),
        Boss.GHOST_HUNTER to listOf(s("מטח חצים", SigPattern.CHAIN, ShotKind.ARROW), s("החץ שלא מחטיא", SigPattern.SNIPE, ShotKind.ARROW)),
        Boss.SPIDER_QUEEN to listOf(s("רשת ענק", SigPattern.HEAVY, ShotKind.WEB), s("קורים חוצים", SigPattern.CROSS, ShotKind.WEB)),
        Boss.SHAMAN to listOf(s("רוחות האבות", SigPattern.ORBIT, ShotKind.SPIRIT), s("שירת האבות", SigPattern.WAVE, ShotKind.SPIRIT)),
        Boss.ANCIENT_TREANT to listOf(s("סערת עלים", SigPattern.SPIRAL, ShotKind.LEAF), s("זרעי שורש", SigPattern.DELAYED, ShotKind.SEED)),
        Boss.FOREST_SPIRIT to listOf(
            s("מחול העלים", SigPattern.WAVE, ShotKind.LEAF), s("גשם זרעים", SigPattern.RAIN, ShotKind.SEED),
            s("פרח המלכודת", SigPattern.PINCER, ShotKind.SEED),
        ),
        // Chapter 7.
        Boss.SIREN to listOf(s("שיר מכשף", SigPattern.WAVE, ShotKind.NOTE), s("תווים חוצים", SigPattern.CROSS, ShotKind.NOTE)),
        Boss.GHOST_PIRATE to listOf(s("מטח תותחים", SigPattern.CHAIN, ShotKind.CANNON), s("פגז רפאים", SigPattern.HEAVY, ShotKind.CANNON)),
        Boss.ELECTRIC_JELLYFISH to listOf(s("זרם מתפתל", SigPattern.ZIGZAG, ShotKind.JOLT), s("רשת זרמים", SigPattern.FAN, ShotKind.JOLT)),
        Boss.CRAB_KING to listOf(s("צבתות", SigPattern.PINCER, ShotKind.CLAW), s("מכת צבת", SigPattern.SNIPE, ShotKind.CLAW)),
        Boss.MAELSTROM to listOf(s("המערבולת", SigPattern.SPIRAL, ShotKind.TIDE), s("גל שובר", SigPattern.WAVE, ShotKind.TIDE)),
        Boss.LEVIATHAN to listOf(
            s("גל הלוויתן", SigPattern.HEAVY, ShotKind.TIDE), s("נשיפת מים", SigPattern.FAN, ShotKind.TIDE),
            s("מטר נתזים", SigPattern.RAIN, ShotKind.TIDE),
        ),
        // Chapter 8.
        Boss.ARCANE_ENGINEER to listOf(s("גלגלי שיניים", SigPattern.ORBIT, ShotKind.GEAR), s("פס ייצור", SigPattern.CHAIN, ShotKind.GEAR)),
        Boss.RUNE_GOLEM to listOf(s("רונות חרוטות", SigPattern.CROSS, ShotKind.RUNE), s("רונה כבדה", SigPattern.HEAVY, ShotKind.RUNE)),
        Boss.GRIFFIN to listOf(s("סערת נוצות", SigPattern.FAN, ShotKind.FEATHER), s("צלילת טפרים", SigPattern.SNIPE, ShotKind.FEATHER)),
        Boss.ALCHEMIST to listOf(s("שיקויים מתפוצצים", SigPattern.RAIN, ShotKind.POTION), s("תגובת שרשרת", SigPattern.DELAYED, ShotKind.POTION)),
        Boss.GATEKEEPER to listOf(s("מפתחות מתעופפים", SigPattern.ZIGZAG, ShotKind.KEY), s("השער נסגר", SigPattern.PINCER, ShotKind.KEY)),
        Boss.SKY_KING to listOf(
            s("נפילת שמיים", SigPattern.RAIN, ShotKind.DEBRIS), s("שברי כתר", SigPattern.SPIRAL, ShotKind.DEBRIS),
            s("המלך הנופל", SigPattern.HEAVY, ShotKind.DEBRIS),
        ),
        // Chapter 9.
        Boss.COSMIC_DEVOURER to listOf(s("בליעה", SigPattern.HEAVY, ShotKind.VOID), s("רעב גלקטי", SigPattern.WAVE, ShotKind.VOID)),
        Boss.VOID_ORACLE to listOf(s("חזון ריק", SigPattern.DELAYED, ShotKind.VOID), s("עין הריק", SigPattern.SNIPE, ShotKind.VOID)),
        Boss.DARK_DOPPELGANGER to listOf(s("בבואה אפלה", SigPattern.CROSS, ShotKind.STAR), s("התקפת המראה", SigPattern.CHAIN, ShotKind.STAR)),
        Boss.CHRONOMANCER to listOf(s("לולאת זמן", SigPattern.ORBIT, ShotKind.TIME_ECHO), s("שעון מתפוצץ", SigPattern.RAIN, ShotKind.TIME_ECHO)),
        Boss.NEWBORN_STAR to listOf(s("סופרנובה", SigPattern.FAN, ShotKind.STAR), s("קרני בראשית", SigPattern.SPIRAL, ShotKind.STAR)),
        Boss.THE_VOID to listOf(
            s("דין הסוף", SigPattern.HEAVY, ShotKind.DOOM), s("גלי הריק", SigPattern.ZIGZAG, ShotKind.DOOM),
            s("כלום מוחלט", SigPattern.ORBIT, ShotKind.DOOM),
        ),
    )

    fun of(b: Boss): List<Signature> = all[b] ?: emptyList()

    /**
     * Damage factor of a boss's signature attacks (1 = the attack they replace). A final boss
     * has three and they come between its big specials, so they hit softer; the Kraken's
     * tentacle slams are often cancelled by the spells aimed at its tentacles, its curving
     * signature shots are not.
     */
    fun damageK(b: Boss): Float = when {
        b == Boss.FROZEN_KRAKEN -> 0.6f
        b == Boss.SKY_KING -> 1.1f
        b.isFinal -> 0.85f
        else -> 1f
    }
}
