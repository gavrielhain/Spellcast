package com.spellcast.duel.game

/**
 * The five chapters of "Wizard's Journey", six bosses each. Every chapter has its own colors on
 * the map and a title for beating its final boss.
 */
enum class Chapter(
    val hebrewName: String,
    val subtitle: String,
    /** Main color of the chapter (map path, headers). */
    val theme: Int,
    /** Map background gradient, top to bottom. */
    val skyTop: Int,
    val skyBottom: Int,
    /** Title earned by defeating the chapter's final boss. */
    val title: String,
    val emoji: String,
) {
    ELEMENTS("עמק היסודות", "אש, קרח, ברקים – והדרקון הקדום", 0xFFFF7A1A.toInt(), 0xFF0B0620.toInt(), 0xFF2A0A08.toInt(), "קוטל הדרקון", "🐉"),
    SHADOWS("ממלכת הצללים", "גנבים, אשליות ויצורי הלילה", 0xFFA05CFF.toInt(), 0xFF07030F.toInt(), 0xFF1E0A34.toInt(), "צייד הצללים", "🦇"),
    FROZEN("הממלכה הקפואה", "שלג נצחי, רוחות סערה ומפלצות כפור", 0xFF7FE0FF.toInt(), 0xFF040E1E.toInt(), 0xFF0E3048.toInt(), "שובר הקרח", "❄"),
    TIME("מדבר הזמן", "חול, מראות ומכשפים ששולטים בזמן", 0xFFFFC85A.toInt(), 0xFF140C04.toInt(), 0xFF3A2410.toInt(), "אדון הזמן", "⌛"),
    CHAOS("שערי הכאוס", "הקרב האחרון על העולם", 0xFFFF2A6A.toInt(), 0xFF120106.toInt(), 0xFF2E0A1C.toInt(), "מנצח הכאוס", "🔥");

    val number: Int get() = ordinal + 1
    val bosses: List<Boss> get() = Boss.entries.filter { it.chapter == this }
    /** The chapter's last boss, or null while the chapter isn't written yet. */
    val finalBoss: Boss? get() = bosses.lastOrNull()?.takeIf { it.isFinal }
}

/** Boss fight difficulty. Easy mode is offered after three losses in a row. */
enum class BossDifficulty(val hpK: Float, val damageK: Float, val cadenceK: Float, val maxStars: Int, val hebrew: String) {
    EASY(0.7f, 0.8f, 1.12f, 2, "מצב קל"),
    NORMAL(1f, 1f, 1f, 3, "רגיל"),
    HARD(1.3f, 1.25f, 0.88f, 3, "מצב קשה"),
}

/**
 * The bosses of "Wizard's Journey". Each has more HP than a normal wizard, a color theme,
 * Hebrew lines and a unique mechanic implemented in [BossBrain] (chapter 1) or a [BossMech].
 *
 * The order is the save format: the campaign progress stores how many bosses were beaten in
 * order, so new bosses are only ever added at the end.
 *
 * Balance target: a fight lasts about 1-3 minutes. A typical player deals roughly 3-5 damage
 * per second (mana regen 11/s at ~0.65 damage per mana, minus misses and defense), so HP ramps
 * from ~1 minute (280 HP, no tricks) to ~2.5 minutes for the chapter finals. See BossBalanceTest.
 */
enum class Boss(
    val hebrewName: String,
    val title: String,
    val introLine: String,
    val howTo: String,
    val maxHp: Float,
    val robe: Int,
    val glow: Int,
    /** Theme color for UI and effects. */
    val theme: Int,
    val xpFirst: Int,
    val xpRepeat: Int,
) {
    // ---------------- Chapter 1: the Valley of Elements ----------------
    FIRE_APPRENTICE(
        "שוליית האש", "לוחש הגחלים",
        "אש! אש בכל מקום! ...אה, סליחה. התכוונתי: היכון לגורלך!",
        "הוא מטיל רק כדורי אש, ולאט. כשכדור אש מתקרב – צייר עיגול (מגן). בין ההטלות שלו – תקוף!",
        280f, 0xFF8A3212.toInt(), 0xFFFFA040.toInt(), 0xFFFF7A1A.toInt(), 200, 60
    ),
    ICE_WITCH(
        "מכשפת הקרח", "גבירת הסופה הלבנה",
        "הלב שלי קפא לפני אלף חורפים. עכשיו תורך.",
        "היא יורה חודי קרח, לפעמים במטח של 3, ומאטה את המאנה שלך. מגן חוסם רק חוד אחד – אז תקוף בין המטחים, ורפא את עצמך אחרי מטח.",
        280f, 0xFF1B4E78.toInt(), 0xFF9FF4FF.toInt(), 0xFF7FE0FF.toInt(), 260, 75
    ),
    LIGHTNING_LORD(
        "אדון הברקים", "שליט הסערה",
        "שמעת את הרעם? זה הצחוק שלי.",
        "מטיל ברקים מהר מאוד. כל 15 שניות הוא טוען ברק ענק עם אזהרה על המסך – הרם מגן בדיוק בזמן (המגן חוסם אותו לגמרי), או החזר אותו במערבולת!",
        300f, 0xFF16224E.toInt(), 0xFF8FD8FF.toInt(), 0xFF8FB8FF.toInt(), 320, 90
    ),
    MIRROR_SPIRIT(
        "רוח המראות", "ההשתקפות שלך",
        "כל לחש שתטיל... יחזור אליך.",
        "כל כמה שניות היא מתחילה לנצנץ ונכנסת למצב מראה זוהר. לחש שמוטל או נוחת בזמן הזה חוזר אליך! חכה שהזוהר ייעלם – ואז תקוף.",
        320f, 0xFF3A3A5E.toInt(), 0xFFE6E0FF.toInt(), 0xFFC8B4FF.toInt(), 380, 105
    ),
    NECROMANCER(
        "הנקרומנסר", "אדון העצמות",
        "המתים משרתים אותי. בקרוב גם אתה.",
        "הוא מזמן גולגולות שמרחפות אליך לאט – צייר לחש תוקף ממש על גולגולת כדי לנפץ אותה. כשהוא פותח בטקס ריפוי ירוק – פגע בו כדי לשבור את הטקס!",
        280f, 0xFF1A1A22.toInt(), 0xFF6CFF8A.toInt(), 0xFF5CFF7A.toInt(), 450, 120
    ),
    DRAGON(
        "הדרקון הקדום", "סוף כל הקוסמים",
        "אלף קוסמים עמדו כאן לפניך. אף אחד מהם לא יצא.",
        "שלב 1: כשהוא שואף אוויר – הרם מגן נגד נשיפת האש. שלב 2: הוא עף – באוויר רק ברק פוגע בו! כשהוא צולל הגן, ותקוף כשהוא נוחת. שלב 3 (מתחת ל־30%): זעם – מהיר יותר. תחזיק מעמד!",
        430f, 0xFF5A1010.toInt(), 0xFFFF5A1F.toInt(), 0xFFFF3D1F.toInt(), 800, 200
    ),

    // ---------------- Chapter 2: the Shadow Kingdom ----------------
    SHADOW_THIEF(
        "גנב הצללים", "הכייס של החושך",
        "המאנה שלך? היא כבר בכיס שלי.",
        "כל פגיון שלו שפוגע בך גונב לך 15 מאנה – והוא משתמש בה נגדך. חסום את הפגיונות במגן, ותקוף מיד אחרי שהוא זורק.",
        290f, 0xFF241A33.toInt(), 0xFFB46CFF.toInt(), 0xFF9A6CFF.toInt(), 520, 130
    ),
    PUPPETEER(
        "הבובנאי", "מושך החוטים",
        "כל קוסם הוא בובה. רק צריך למצוא את החוטים.",
        "כשמופיעה אזהרה סגולה „חוטי בובנאי“ – במשך 3 שניות כל לחש תוקף שתטיל הוא מעתיק ומחזיר אליך! בזמן הזה הרם מגן, רפא את עצמך – או פשוט חכה.",
        330f, 0xFF4A1A3A.toInt(), 0xFFFF6CD8.toInt(), 0xFFE06CFF.toInt(), 570, 140
    ),
    ILLUSIONIST(
        "האשליונית", "גבירת ההשתקפויות",
        "איזו מאיתנו אמיתית? ...אף פעם לא תדע.",
        "היא מתפצלת לשלוש דמויות. רק האמיתית מנצנצת בנצנוץ זהוב. צייר את הלחש ממש מעל הדמות האמיתית – פגיעה בהעתק רק מנפצת אותו.",
        300f, 0xFF3A2A6A.toInt(), 0xFFFFE08A.toInt(), 0xFFD6B4FF.toInt(), 620, 150
    ),
    VAMPIRE(
        "ערפד הלילה", "אדון הדם",
        "הדם שלך... ריחני במיוחד הערב.",
        "כל פגיעה שלו בך מרפאת אותו. חסום את ההתקפות שלו – ותקוף באש: כדור אש פוגע בו פי 1.6!",
        380f, 0xFF2A0A12.toInt(), 0xFFFF2A4A.toInt(), 0xFFE0203A.toInt(), 680, 160
    ),
    BAT_KING(
        "מלך העטלפים", "שליט המערות",
        "שמע את הכנפיים... הן באות בשבילך.",
        "הוא שולח להקות עטלפים. עטלף שנוחת עליך נצמד ומוצץ חיים. ברק או מערבולת מגרשים את כולם! מגן חוסם עטלפים בדרך.",
        330f, 0xFF2A1E2E.toInt(), 0xFFFF5A5A.toInt(), 0xFFB05A7A.toInt(), 740, 170
    ),
    SHADOW_LORD(
        "אדון הצללים", "כתר החושך",
        "האור שלך קטן. החושך שלי – אינסופי.",
        "שלב 1: חושך – רק הקו שאתה מצייר מאיר. שלב 2: הוא מתפצל לשלושה – צייר מעל מי שמנצנץ. שלב 3: ידי צל חוטפות לחשים באוויר ומחזירות אותם – כשמופיעה האזהרה, עצור את ההתקפות והרם מגן.",
        520f, 0xFF0E0618.toInt(), 0xFF8A3CFF.toInt(), 0xFF7A3CFF.toInt(), 1100, 260
    );

    val number: Int get() = ordinal + 1
    val chapter: Chapter get() = Chapter.entries[ordinal / BOSSES_PER_CHAPTER]
    /** 1..6 inside its chapter. */
    val numberInChapter: Int get() = ordinal % BOSSES_PER_CHAPTER + 1

    /**
     * Spells up to this unlock level are available in this fight even for a lower-level
     * player, because the boss's mechanic needs them (lightning vs the dragon, vortex vs bats...).
     */
    val spellLevel: Int get() = when (this) {
        FIRE_APPRENTICE -> 1
        ICE_WITCH -> 3
        else -> 6
    }

    /** The last boss of its chapter (multi-phase, gives the chapter's title). */
    val isFinal: Boolean get() = numberInChapter == BOSSES_PER_CHAPTER

    /** Number of phases (shown on the HP bar). */
    val phases: Int get() = if (isFinal) 3 else 1

    /** A fight at or under this many seconds can earn 3 stars. */
    val parSeconds: Float get() = maxHp * PAR_SECONDS_PER_HP

    /** Shown when the player is struggling against this boss. */
    val hint: String get() = when (this) {
        FIRE_APPRENTICE -> "רמז: צייר עיגול כשכדור האש קרוב אליך – ותקוף מיד אחרי שהוא נחסם."
        ICE_WITCH -> "רמז: אחרי מטח של שלושה חודים – רפא את עצמך ותקוף בזמן שהיא טוענת."
        LIGHTNING_LORD -> "רמז: כשהברק הענק נטען, הרם מגן ממש לפני שהעיגול מתמלא."
        MIRROR_SPIRIT -> "רמז: כשהיא מנצנצת – אל תטיל כלום! חכה שהזוהר ייעלם."
        NECROMANCER -> "רמז: צייר לחש תוקף ממש על הגולגולת. בטקס ירוק – פגע בו מיד."
        DRAGON -> "רמז: כשהדרקון באוויר – רק ברק (זיגזג) פוגע בו."
        SHADOW_THIEF -> "רמז: חסום את הפגיונות במגן – ותקוף מיד אחרי שהוא זורק."
        PUPPETEER -> "רמז: בזמן החוטים הסגולים – אל תתקוף! רפא את עצמך או הרם מגן."
        ILLUSIONIST -> "רמז: חפש את הנצנוץ הזהוב וצייר את הלחש מעל הדמות הזאת."
        VAMPIRE -> "רמז: השתמש בכדורי אש – הם פוגעים בערפד הרבה יותר."
        BAT_KING -> "רמז: עטלפים עליך? צייר ברק (זיגזג) או מערבולת (ספירלה) כדי לגרש אותם."
        SHADOW_LORD -> "רמז: כשידי הצל מתכוננות – אל תטיל לחשים תוקפים. בשלב 2 – כוון לדמות המנצנצת."
    }

    /** 1-3 stars from the HP left (0..1) and the fight time. */
    fun stars(hpLeft: Float, seconds: Float, difficulty: BossDifficulty = BossDifficulty.NORMAL): Int {
        val s = when {
            hpLeft >= 0.6f && seconds <= parSeconds -> 3
            hpLeft >= 0.3f || seconds <= parSeconds * 1.3f -> 2
            else -> 1
        }
        return s.coerceAtMost(difficulty.maxStars)
    }

    companion object {
        const val BOSSES_PER_CHAPTER = 6
        const val DRAGON_SLAYER_TITLE = "קוטל הדרקון"
        const val XP_LOSS = 30
        /** Extra XP the first time a boss is beaten with 3 stars. */
        const val XP_THREE_STARS = 100
        const val PAR_SECONDS_PER_HP = 0.3f
        /** Losses in a row before easy mode is offered. */
        const val EASY_AFTER_LOSSES = 3
    }
}
