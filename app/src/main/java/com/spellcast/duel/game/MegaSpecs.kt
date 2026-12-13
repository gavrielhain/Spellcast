package com.spellcast.duel.game

import com.spellcast.duel.game.MegaAbility.ARMOR
import com.spellcast.duel.game.MegaAbility.BARRAGE
import com.spellcast.duel.game.MegaAbility.BEAM
import com.spellcast.duel.game.MegaAbility.DARKNESS
import com.spellcast.duel.game.MegaAbility.DRAIN
import com.spellcast.duel.game.MegaAbility.ECHO
import com.spellcast.duel.game.MegaAbility.GALE
import com.spellcast.duel.game.MegaAbility.METEORS
import com.spellcast.duel.game.MegaAbility.MIRROR
import com.spellcast.duel.game.MegaAbility.POISON
import com.spellcast.duel.game.MegaAbility.PROPHECY
import com.spellcast.duel.game.MegaAbility.RITUAL
import com.spellcast.duel.game.MegaAbility.SANDSTORM
import com.spellcast.duel.game.MegaAbility.SEAL
import com.spellcast.duel.game.MegaAbility.SPLIT
import com.spellcast.duel.game.MegaAbility.SUBMERGE
import com.spellcast.duel.game.MegaAbility.SUMMON
import com.spellcast.duel.game.MegaAbility.TIME_SLOW

/** The nine mega bosses: phases, ability names and phase lines. */
object MegaSpecs {
    val all: Map<Boss, MegaSpec> by lazy { listOf(titan, night, winter, sphinx, heart, worldTree, serpent, colossus, twilight).associateBy { it.boss } }

    private val titan = MegaSpec(
        Boss.MEGA_TITAN,
        listOf(
            MegaPhase(listOf(BARRAGE, BEAM, RITUAL), Spell.FIREBALL, ShotKind.LAVA, 9f, stance = Spell.FIREBALL),
            MegaPhase(listOf(BARRAGE, SEAL, BEAM), Spell.ICE, ShotKind.FROST_ORB, 7.5f, stance = Spell.ICE),
            MegaPhase(listOf(GALE, BEAM, ARMOR), Spell.LIGHTNING, ShotKind.JOLT, 8f, stance = Spell.LIGHTNING),
            MegaPhase(listOf(METEORS, BEAM, RITUAL, BARRAGE), Spell.FIREBALL, ShotKind.CHAOS, 10f, enraged = true),
        ),
        mapOf(
            BARRAGE to "מטח היסודות", BEAM to "קרן היסודות", RITUAL to "לב הטיטאן", SEAL to "חותם הכפור",
            GALE to "סערת הברקים", ARMOR to "שריון המגמה", METEORS to "גשם מטאורים",
        ),
        listOf("הקרח... גם הוא שלי.", "הרגש את הסערה בתוך העצמות שלך!", "די! שלושת היסודות – ביחד!"),
        listOf(
            "שלב 2: טיטאן הקרח! אש פוגעת בו יותר, קרח כמעט לא",
            "שלב 3: טיטאן הברק! ברק כמעט לא פוגע בו – השתמש באש ובקרח",
            "שלב אחרון: כל היסודות ביחד – והוא זועם!",
        ),
        minion = MechTarget.Kind.WISP, meteor = ShotKind.DEBRIS, power = 1.13f,
    )

    private val night = MegaSpec(
        Boss.MEGA_NIGHT,
        listOf(
            MegaPhase(listOf(DARKNESS, BARRAGE, DRAIN), Spell.FIREBALL, ShotKind.SHADOW, 9f),
            MegaPhase(listOf(SPLIT, DRAIN, BEAM), Spell.FIREBALL, ShotKind.SHADOW, 9.5f),
            MegaPhase(listOf(SUMMON, DARKNESS, MIRROR), Spell.FIREBALL, ShotKind.BAT, 9f),
            MegaPhase(listOf(BEAM, SPLIT, DRAIN, BARRAGE), Spell.FIREBALL, ShotKind.SHADOW, 10.5f, enraged = true),
        ),
        mapOf(
            DARKNESS to "ליל עולמים", BARRAGE to "להקת עטלפים", DRAIN to "נשיקת הלילה", SPLIT to "שלוש אמהות",
            BEAM to "קרן הירח השחור", SUMMON to "ילדי הצל", MIRROR to "מראת הלילה",
        ),
        listOf("ילדיי... הסתתרו בתוכי.", "באו אליי, ילדי הצל!", "הלילה לא נגמר. אף פעם."),
        listOf(
            "שלב 2: היא מתפצלת – חפש את המנצנצת",
            "שלב 3: ילדי הצל מרפאים אותה – השמד אותם!",
            "שלב אחרון: הלילה כולו זועם!",
        ),
        minion = MechTarget.Kind.WISP, meteor = ShotKind.SHADOW, power = 1.28f,
    )

    private val winter = MegaSpec(
        Boss.MEGA_WINTER,
        listOf(
            MegaPhase(listOf(GALE, BARRAGE, BEAM), Spell.ICE, ShotKind.FROST_ORB, 9f),
            MegaPhase(listOf(ARMOR, SEAL, METEORS), Spell.ICE, ShotKind.BOULDER, 9f),
            MegaPhase(listOf(TIME_SLOW, GALE, BEAM), Spell.ICE, ShotKind.FROST_ORB, 9.5f),
            MegaPhase(listOf(METEORS, ARMOR, BARRAGE, BEAM), Spell.ICE, ShotKind.BOULDER, 9.5f, enraged = true),
        ),
        mapOf(
            GALE to "סופת שלגים", BARRAGE to "רסיסי קרח", BEAM to "נשימת החורף", ARMOR to "שריון קרחון",
            SEAL to "חותם הכפור", METEORS to "מפולת", TIME_SLOW to "קיפאון הזמן",
        ),
        listOf("הקרחון עוטף אותי.", "אפילו הזמן קופא מולי.", "חורף אינסופי!"),
        listOf(
            "שלב 2: שריון קרחון – קומבו חודר, ומפולות בדרך",
            "שלב 3: הזמן קופא – חוד קרח משחרר אותו",
            "שלב אחרון: החורף כולו נופל עליך!",
        ),
        minion = MechTarget.Kind.WISP, meteor = ShotKind.AVALANCHE, power = 1.25f,
    )

    private val sphinx = MegaSpec(
        Boss.MEGA_SPHINX,
        listOf(
            MegaPhase(listOf(TIME_SLOW, PROPHECY, BARRAGE), Spell.FIREBALL, ShotKind.SAND, 9f),
            MegaPhase(listOf(SANDSTORM, BEAM, ECHO), Spell.FIREBALL, ShotKind.SUNBEAM, 9.5f),
            MegaPhase(listOf(PROPHECY, POISON, SEAL), Spell.FIREBALL, ShotKind.SAND, 9.5f),
            MegaPhase(listOf(ECHO, BEAM, TIME_SLOW, METEORS), Spell.FIREBALL, ShotKind.SUNBEAM, 10.5f, enraged = true),
        ),
        mapOf(
            TIME_SLOW to "שעון החול", PROPHECY to "החידה", BARRAGE to "חיצי שמש", SANDSTORM to "סופת המדבר",
            BEAM to "עין השמש", ECHO to "הד הזמן", POISON to "עקרבי הזהב", SEAL to "חותם הפירמידה", METEORS to "גשם אבנים",
        ),
        listOf("החול זוכר הכול.", "חידה שנייה: מה עוקץ ואינו נראה?", "הזמן שלך נגמר!"),
        listOf(
            "שלב 2: סופת המדבר מסתירה את הלחשים שלה",
            "שלב 3: חידות ועקרבים – רפא את הרעל",
            "שלב אחרון: הזמן עצמו מתמוטט!",
        ),
        minion = MechTarget.Kind.EGG, meteor = ShotKind.DEBRIS, power = 1.12f,
    )

    private val heart = MegaSpec(
        Boss.MEGA_HEART,
        listOf(
            MegaPhase(listOf(MIRROR, BARRAGE, BEAM), Spell.FIREBALL, ShotKind.CHAOS, 9.5f),
            MegaPhase(listOf(METEORS, RITUAL, BARRAGE), Spell.FIREBALL, ShotKind.LAVA, 10f),
            MegaPhase(listOf(ARMOR, SEAL, BEAM), Spell.FIREBALL, ShotKind.SCYTHE, 10f),
            MegaPhase(listOf(SUMMON, DRAIN, SPLIT), Spell.FIREBALL, ShotKind.CHAOS, 10f),
            MegaPhase(listOf(BEAM, METEORS, MIRROR, BARRAGE), Spell.FIREBALL, ShotKind.CHAOS, 11f, enraged = true),
        ),
        mapOf(
            MIRROR to "מראת הכאוס", BARRAGE to "מטח הכאוס", BEAM to "קרן הכאוס", METEORS to "גשם לבה", RITUAL to "פעימת הלב",
            ARMOR to "שריון האל", SEAL to "חותם הכאוס", SUMMON to "שברי האל", DRAIN to "רעב הכאוס", SPLIT to "השתקפויות",
        ),
        listOf("הלבה זורמת בעורקים שלי.", "שריון של אל נופל.", "שברי האל – קומו!", "הלב... פועם... לאט... ואז – בום!"),
        listOf(
            "שלב 2: גשם לבה וטקס – שבור אותו!",
            "שלב 3: שריון האל – רק קומבו חודר",
            "שלב 4: שברי האל מרפאים את הלב – השמד אותם",
            "שלב אחרון: הכאוס כולו משתחרר!",
        ),
        minion = MechTarget.Kind.JEWEL, meteor = ShotKind.LAVA, power = 1.25f,
    )

    private val worldTree = MegaSpec(
        Boss.MEGA_WORLD_TREE,
        listOf(
            MegaPhase(listOf(SUMMON, POISON, BARRAGE), Spell.FIREBALL, ShotKind.THORN, 9f),
            MegaPhase(listOf(SEAL, BEAM, POISON), Spell.FIREBALL, ShotKind.LEAF, 9.5f),
            MegaPhase(listOf(RITUAL, SUMMON, GALE), Spell.FIREBALL, ShotKind.SEED, 9.5f),
            MegaPhase(listOf(BARRAGE, POISON, BEAM, METEORS), Spell.FIREBALL, ShotKind.THORN, 10.5f, enraged = true),
        ),
        mapOf(
            SUMMON to "פרחי המוות", POISON to "גשם רעל", BARRAGE to "מטח קוצים", SEAL to "שורשים לופתים",
            BEAM to "אור מושחת", RITUAL to "שתיית האור", GALE to "סערת עלים", METEORS to "פירות נופלים",
        ),
        listOf("השורשים שלי עמוקים מכל לחש.", "אני שותה את האור של היער!", "הסתיו האחרון!"),
        listOf(
            "שלב 2: שורשים לופתים לחשים – גוון",
            "שלב 3: הוא שותה אור – שבור את הטקס ונפץ את הפרחים",
            "שלב אחרון: היער המושחת זועם!",
        ),
        minion = MechTarget.Kind.FLOWER, meteor = ShotKind.SEED, power = 1.12f,
    )

    private val serpent = MegaSpec(
        Boss.MEGA_SERPENT,
        listOf(
            MegaPhase(listOf(BARRAGE, SUBMERGE, BEAM), Spell.ICE, ShotKind.TIDE, 9f),
            MegaPhase(listOf(SUMMON, POISON, DRAIN), Spell.ICE, ShotKind.CLAW, 9.5f),
            MegaPhase(listOf(SUBMERGE, SANDSTORM, BEAM), Spell.ICE, ShotKind.TIDE, 9.5f),
            MegaPhase(listOf(BEAM, SUBMERGE, BARRAGE, DRAIN), Spell.ICE, ShotKind.TIDE, 10.5f, enraged = true),
        ),
        mapOf(
            BARRAGE to "מטח קשקשים", SUBMERGE to "צלילה", BEAM to "נשיפת המעמקים", SUMMON to "ביצי הנחש",
            POISON to "ארס", DRAIN to "מערבולת", SANDSTORM to "ערפל המצולות",
        ),
        listOf("הביצים שלי... בוקעות.", "הערפל עולה מהמעמקים.", "הים כולו קם עליך!"),
        listOf(
            "שלב 2: ביצי הנחש בוקעות – השמד אותן!",
            "שלב 3: ערפל מסתיר את התקפותיו",
            "שלב אחרון: הנחש זועם!",
        ),
        minion = MechTarget.Kind.EGG, meteor = ShotKind.TIDE, power = 1.21f,
    )

    private val colossus = MegaSpec(
        Boss.MEGA_COLOSSUS,
        listOf(
            MegaPhase(listOf(SUMMON, BARRAGE, BEAM), Spell.LIGHTNING, ShotKind.GEAR, 9f),
            MegaPhase(listOf(PROPHECY, ARMOR, METEORS), Spell.LIGHTNING, ShotKind.RUNE, 9.5f),
            MegaPhase(listOf(SEAL, ECHO, SUMMON), Spell.LIGHTNING, ShotKind.CANNON, 9.5f),
            MegaPhase(listOf(BEAM, ARMOR, BARRAGE, METEORS), Spell.LIGHTNING, ShotKind.GEAR, 10.5f, enraged = true),
        ),
        mapOf(
            SUMMON to "צריחי הגנה", BARRAGE to "מטח גלגלי שיניים", BEAM to "קרן השמיים", PROPHECY to "רונת הפקודה",
            ARMOR to "שריון מתכת", METEORS to "גשם שברים", SEAL to "נעילת לחש", ECHO to "מנגנון חוזר",
        ),
        listOf("טוען רונות פקודה.", "מנגנון מספר שלוש: הפעלה.", "שגיאה. שגיאה. השמדה מלאה!"),
        listOf(
            "שלב 2: רונות – הטל את הלחש שהרונה מבקשת",
            "שלב 3: הצריחים חוזרים, והלחשים שלך ננעלים",
            "שלב אחרון: המכונה יוצאת משליטה!",
        ),
        minion = MechTarget.Kind.TURRET, meteor = ShotKind.DEBRIS, power = 1.22f,
    )

    private val twilight = MegaSpec(
        Boss.MEGA_TWILIGHT,
        listOf(
            MegaPhase(listOf(DARKNESS, SPLIT, BARRAGE), Spell.FIREBALL, ShotKind.VOID, 9.5f),
            MegaPhase(listOf(SEAL, TIME_SLOW, BEAM), Spell.FIREBALL, ShotKind.STAR, 10f),
            MegaPhase(listOf(MIRROR, SUMMON, DRAIN), Spell.FIREBALL, ShotKind.VOID, 10f),
            MegaPhase(listOf(GALE, PROPHECY, ECHO, METEORS), Spell.FIREBALL, ShotKind.STAR, 10f),
            MegaPhase(listOf(BEAM, ARMOR, BARRAGE, METEORS, MIRROR), Spell.FIREBALL, ShotKind.VOID, 11.5f, enraged = true),
        ),
        mapOf(
            DARKNESS to "שקיעת העולם", SPLIT to "צללי הסוף", BARRAGE to "מטח כוכבים כבים", SEAL to "חותם הסוף",
            TIME_SLOW to "הרגע האחרון", BEAM to "קרן הדמדומים", MIRROR to "מראת הסוף", SUMMON to "גחלי כוכבים",
            DRAIN to "השאיבה הגדולה", GALE to "רוח הריק", PROPHECY to "הנבואה האחרונה", ECHO to "הד הנצח",
            ARMOR to "שריון הדמדומים", METEORS to "כוכבים נופלים",
        ),
        listOf("הזמן שלך – עכשיו שלי.", "כל אור שהיה... אני גונב אותו.", "שמע את הנבואה האחרונה.", "אין אחרי. יש רק עכשיו!"),
        listOf(
            "שלב 2: הזמן והלחשים שלך ננעלים",
            "שלב 3: מראות וגחלים – אל תטיל כשהיא זוהרת",
            "שלב 4: רוח הריק והנבואה האחרונה",
            "שלב אחרון: הדמדומים זועמים – תקוף בלי הפסקה!",
        ),
        minion = MechTarget.Kind.WISP, meteor = ShotKind.STAR, power = 1.25f,
    )
}
