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
    CHAOS("שערי הכאוס", "הקרב האחרון על העולם", 0xFFFF2A6A.toInt(), 0xFF120106.toInt(), 0xFF2E0A1C.toInt(), "מנצח הכאוס", "🔥"),
    FOREST("יער הנשמות", "עצים עתיקים, רוחות ויצורי היער", 0xFF5CE08A.toInt(), 0xFF03100A.toInt(), 0xFF0E2A18.toInt(), "שומר היער", "🌲"),
    DEPTHS("מצולות הים", "סירנות, ספינות רפאים ומפלצות המעמקים", 0xFF3AA8FF.toInt(), 0xFF020A18.toInt(), 0xFF06284A.toInt(), "אדון המצולות", "🌊"),
    SKY_CITY("העיר השמיימית", "מכונות קסם, רונות ומלך שנפל מהשמיים", 0xFFFFE08A.toInt(), 0xFF0E0A1E.toInt(), 0xFF3A3050.toInt(), "שומר השמיים", "🏰"),
    STARS("מעבר לכוכבים", "הריק שמעבר לעולם – והסוף של הכול", 0xFFB08CFF.toInt(), 0xFF040210.toInt(), 0xFF180A30.toInt(), "שליט הקסם", "✨");

    val number: Int get() = ordinal + 1
    val bosses: List<Boss> get() = Boss.campaign.filter { it.chapter == this }
    /** The chapter's optional mega boss. */
    val mega: Boss get() = Boss.megaOf(this)
    /** The chapter's last boss, or null while the chapter isn't written yet. */
    val finalBoss: Boss? get() = bosses.lastOrNull()?.takeIf { it.isFinal }
}

/** Boss fight difficulty. Easy mode is offered after three losses in a row. */
enum class BossDifficulty(val hpK: Float, val damageK: Float, val cadenceK: Float, val maxStars: Int, val hebrew: String) {
    EASY(0.7f, 0.8f, 1.12f, 2, "מצב קל"),
    NORMAL(1f, 1f, 1f, 3, "רגיל"),
    HARD(1.3f, 1.25f, 0.88f, 3, "מצב קשה"),
    /** Boss Rush: the bosses in a row with one HP bar, so each boss is shorter. */
    RUSH(0.4f, 0.9f, 1f, 3, "קרב בוסים"),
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
        385f, 0xFF5A1010.toInt(), 0xFFFF5A1F.toInt(), 0xFFFF3D1F.toInt(), 800, 200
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
    ),

    // ---------------- Chapter 3: the Frozen Kingdom ----------------
    SNOW_GIANT(
        "ענק השלג", "ההר ההולך",
        "הוֹ... הוֹ... עוד קוסם קטן. אני אדרוך עליך – לאט.",
        "הוא איטי, אבל כל מכה שלו ענקית ומראה אזהרה ארוכה. הרם מגן ממש ברגע האחרון (חסימה מושלמת) – והענק נהיה המום ופגיע יותר. מגן מוקדם מדי נסדק מול המפולת!",
        470f, 0xFFB8D4E8.toInt(), 0xFF8FD8FF.toInt(), 0xFFBFE8FF.toInt(), 820, 190
    ),
    STORM_SPIRIT(
        "רוח הסופה", "נשימת הצפון",
        "שמע את הרוח מייללת... היא שרה את שמך.",
        "משבי רוח דוחפים את הלחשים שלך הצידה – החיצים על המסך מראים לאן. צייר את הלחש בצד שממנו הרוח באה, כדי שהיא תסחוף אותו אליו – או השתמש בברק המהיר.",
        350f, 0xFF3A5A7A.toInt(), 0xFFD8F4FF.toInt(), 0xFF9FD8F0.toInt(), 880, 200
    ),
    FROST_WOLF(
        "זאב הכפור", "הצייד הלבן",
        "גררררר... אני מריח פחד. ודם חם.",
        "הוא תוקף במהירות בנשיכות משולשות – מגן עוצר רק אחת מהן. חוד קרח מאט אותו: נשיכות כפולות במקום משולשות. כשהוא מיילל – הוא משתולל, אז צנן אותו מהר!",
        360f, 0xFF8AA4C0.toInt(), 0xFF6CF0FF.toInt(), 0xFF7FD0FF.toInt(), 940, 210
    ),
    ICE_QUEEN(
        "מלכת הקרח", "כתר הכפור הנצחי",
        "כל הכישופים שלך יקפאו לרגליי. אחד אחרי השני.",
        "כל כמה שניות היא מכוונת כדור כפור אל הלחש שאתה הכי משתמש בו – האזהרה אומרת איזה. אם הכדור פוגע, הלחש הזה קפוא ל־8 שניות! הרם מגן, ואל תסתמך על לחש אחד.",
        330f, 0xFF1E3A6E.toInt(), 0xFFB8F8FF.toInt(), 0xFF8FE8FF.toInt(), 1000, 220
    ),
    ICE_GOLEM(
        "גולם הקרח", "השומר הקפוא",
        "אני... הקרח. הקרח... לא נשבר.",
        "שריון הקרח שלו בולע 70% מהנזק – רק אש ומטאור פוגעים בו באמת. כשהוא מקפיא את עצמו מחדש (ריפוי) – פגע בו בכדור אש כדי לשבור את הטקס.",
        400f, 0xFF5A8AB0.toInt(), 0xFF4AD8FF.toInt(), 0xFF6FC8F0.toInt(), 1060, 230
    ),
    FROZEN_KRAKEN(
        "הקרקן הקפוא", "שליט המצולות הקפואות",
        "מתחת לקרח ישנתי אלף שנה. העירו אותי – ותצטערו.",
        "שלב 1: שתי זרועות מגינות על הגוף – צייר את הלחש מעל זרוע כדי לפגוע בה. רק כששתיהן מושמדות הגוף נחשף. שלב 2: גלים קפואים – הרם מגן. שלב 3: זרועות חדשות צומחות – השמד אותן שוב!",
        500f, 0xFF1A3A5A.toInt(), 0xFF5CF0E0.toInt(), 0xFF4FD8E8.toInt(), 1600, 360
    ),

    // ---------------- Chapter 4: the Desert of Time ----------------
    SAND_GUARDIAN(
        "שומר החול", "עין המדבר",
        "המדבר בלע צבאות שלמים. אתה – רק גרגר.",
        "הוא מעורר סופות חול: בזמן הסופה הלחשים שלו נראים רק כשהם כבר קרובים אליך. היה מוכן להרים מגן מהר, ותקוף בין הסופות.",
        410f, 0xFF8A6A3A.toInt(), 0xFFFFD27A.toInt(), 0xFFE8B860.toInt(), 1100, 240
    ),
    MIRROR_DEMON(
        "שד המראות", "המשקף המרושע",
        "תטיל משהו. כל דבר. אני כבר אזכור.",
        "הוא זוכר את הלחש התוקף האחרון שלך: אם תטיל אותו שוב ברצף – הוא יחזור אליך! החלף בין אש, קרח וברק. מתחת לחצי חיים הוא זוכר שניים.",
        380f, 0xFF4A2A2A.toInt(), 0xFFFF8A5A.toInt(), 0xFFFFA070.toInt(), 1160, 250
    ),
    TIME_WIZARD(
        "מכשף הזמן", "שומר השעון",
        "כבר ניצחתי אותך. פשוט עוד לא הגענו לשם.",
        "כשהשעון שלו מסתובב, הוא מחזיר את החיים שלו למה שהיו לפני 5 שניות! פגע בו בחוד קרח בזמן הטקס כדי להקפיא את השעון.",
        400f, 0xFF2A3A6A.toInt(), 0xFFFFE08A.toInt(), 0xFFD8C070.toInt(), 1220, 260
    ),
    MUMMY(
        "המומיה", "המלך שלא מת",
        "מממממ... מי מעז להעיר את המלך?",
        "התחבושות שלו מהממות אותך לרגע – הרם מגן כשהן באות. וזכור: כשנדמה שניצחת, הוא קם לתחייה פעם אחת עם 30% חיים – מהיר וזועם יותר. שמור מאנה!",
        320f, 0xFFC8B89A.toInt(), 0xFF7AFF9A.toInt(), 0xFFD8C8A0.toInt(), 1280, 270
    ),
    GIANT_SCORPION(
        "העקרב הענק", "עוקץ החולות",
        "קליק... קליק... הרעל שלי סבלני.",
        "כשהעוקץ מתרומם – הרם מגן! עקיצה מרעילה אותך, והרעל נמשך ומתחזק עד שתרפא את עצמך. ריפוי מנקה את הרעל.",
        400f, 0xFF5A3A1A.toInt(), 0xFF9AFF4A.toInt(), 0xFFC8A050.toInt(), 1340, 280
    ),
    PHARAOH(
        "פרעה הנצחי", "בן השמש",
        "אני הייתי כאן כשהפירמידות נבנו. אהיה כאן כשהן יתפוררו.",
        "שלב 1: קרני שמש – הרם מגן כשהן נטענות. שלב 2: סופות חול ועקרבים מרעילים – רפא כדי להירפא. שלב 3: הוא מאט את הזמן שלך (מאנה ולחשים איטיים) – חוד קרח שפוגע בו שובר את הכישוף!",
        560f, 0xFF1A2A5A.toInt(), 0xFFFFD040.toInt(), 0xFFFFC83A.toInt(), 2000, 420
    ),

    // ---------------- Chapter 5: the Gates of Chaos ----------------
    LAVA_DEMON(
        "שד הלבה", "לב הר הגעש",
        "הרגליים שלך כבר מרגישות את החום? זו רק ההתחלה.",
        "הקרקע מתחת לרגליים שלך מתחממת כל שנייה, וכל לחש שאתה מטיל מקרר אותה. אם תפסיק להטיל – הלבה שורפת אותך! כשההר מתפרץ – הרם מגן.",
        420f, 0xFF3A0E06.toInt(), 0xFFFF6A1A.toInt(), 0xFFFF4A1A.toInt(), 1400, 290
    ),
    TWINS(
        "התאומים", "אש וכפור",
        "אחד מאיתנו? קל. שנינו? ...בהצלחה.",
        "שני בוסים, שני פסי חיים: צייר מעל התאום שאתה רוצה לתקוף. כשאחד נופל – יש לך 10 שניות להפיל את השני, אחרת הוא קם עם 30% חיים. החלש את שניהם יחד!",
        380f, 0xFF4A1A3A.toInt(), 0xFFFFB0E0.toInt(), 0xFFFF7AB0.toInt(), 1460, 300
    ),
    SPELL_MIMIC(
        "מחקה הכישופים", "הפנים של כולם",
        "אין לי לחשים משלי. אני לא צריך – יש לי את שלך.",
        "אין לו לחשים משלו: כל התקפה שלו היא העתק של הלחש האחרון שהטלת! אש תחזור כאש, ריפוי ירפא אותו, ומגן יגן עליו. סיים כל רצף בלחש שלא מסוכן לקבל בחזרה.",
        360f, 0xFF2E2E3E.toInt(), 0xFFE0E0FF.toInt(), 0xFFB8B8E8.toInt(), 1520, 310
    ),
    BLIND_PROPHET(
        "הנביא העיוור", "העין שרואה הכול",
        "אין לי עיניים. אני לא צריך עיניים כדי לראות את הסוף שלך.",
        "הוא צופה מראש את הלחש התוקף שהשתמשת בו הכי הרבה לאחרונה (העין על הכפתור מראה איזה) – ומתחמק ממנו. גוון את הלחשים! קומבו והטלה בשתי ידיים – הוא לא רואה מראש.",
        340f, 0xFFD8D0B8.toInt(), 0xFF8AF0FF.toInt(), 0xFF9AE8E0.toInt(), 1580, 320
    ),
    DEATH_KNIGHT(
        "אביר המוות", "השריון שלא נשבר",
        "השריון הזה עמד מול אלף קוסמים. הוא יעמוד גם מולך.",
        "השריון השחור שלו בולע 65% מהנזק של לחשים רגילים. רק קומבו (שני לחשים שונים ברצף מהיר) או הטלה בשתי ידיים פוגעים בו במלואם – וכל קומבו סודק את השריון לכמה שניות!",
        300f, 0xFF141418.toInt(), 0xFF7AFFB0.toInt(), 0xFF6AD8A0.toInt(), 1640, 330
    ),
    CHAOS_GOD(
        "אל הכאוס", "סוף ותחילת הכול",
        "דרקונים, צללים, מצולות וזמן – כולם היו רק הדים שלי. עכשיו תפגוש את המקור.",
        "4 שלבים, כל אחד בכוח של בוס אחרון קודם: 1. כמו הדרקון – באוויר רק ברק פוגע. 2. חושך והתפצלות – צייר מעל מי שמנצנץ. 3. זרועות מגינות על הגוף – השמד אותן. 4. הזמן שלך מואט – חוד קרח שובר את הכישוף!",
        545f, 0xFF1A0410.toInt(), 0xFFFF2A6A.toInt(), 0xFFFF2A6A.toInt(), 3000, 600
    ),

    // ---------------- Chapter 6: the Forest of Souls ----------------
    DRYAD(
        "הדריאדה", "רוח העצים",
        "כל עלה ביער הזה מרפא אותי. ואתה – רק קוטף פרחים?",
        "היא מצמיחה פרחים מרפאים בצדדים – כל פרח מרפא אותה כל שנייה. צייר לחש מעל פרח כדי לקטוף אותו, ואז תקוף אותה.",
        285f, 0xFF1E4A22.toInt(), 0xFF9AFF7A.toInt(), 0xFF6CE07A.toInt(), 1700, 340
    ),
    GHOST_HUNTER(
        "צייד הרוחות", "החץ שלא מחטיא",
        "צדתי אלף רוחות. קוסם אחד לא יעשה הבדל.",
        "כל חץ שפוגע בך משאיר עליך סימן ציד. כשהוא מכוון את חץ הציד – הוא פוגע חזק יותר על כל סימן. הרם מגן לחץ הציד, וצייר ריפוי כדי למחוק את הסימנים.",
        360f, 0xFF2A3428.toInt(), 0xFFD8FFB0.toInt(), 0xFFB8E890.toInt(), 1740, 345
    ),
    SPIDER_QUEEN(
        "מלכת העכבישים", "האורגת",
        "הרשת כבר סביבך. אתה פשוט עוד לא רואה אותה.",
        "קורי הרשת שלה נדבקים אליך ומחלישים את הלחשים שלך בחצי – כדור אש שורף אותם. היא מטילה ביצים בצדדים: נפץ אותן לפני שהן בוקעות, וגרש עכבישים עם ברק.",
        310f, 0xFF1A1020.toInt(), 0xFFC07AFF.toInt(), 0xFFA070E0.toInt(), 1780, 350
    ),
    SHAMAN(
        "השמאן", "קול האבות",
        "האבות לוחשים לי את החולשות שלך.",
        "הוא מחליף מסכות: מסכת אש, מסכת קרח ומסכת סערה. כל מסכה חסינה ליסוד שלה ופגיעה ליסוד אחר – האש שוברת את הסערה, הקרח את האש, והברק את הקרח.",
        400f, 0xFF4A2A14.toInt(), 0xFFFFC060.toInt(), 0xFFE0A050.toInt(), 1820, 355
    ),
    ANCIENT_TREANT(
        "העץ העתיק", "שורשי העולם",
        "ראיתי אלפי עונות. גם אותך אראה נובל.",
        "העץ עובר עונות: באביב הוא מתחדש – תקוף חזק. בסתיו עלים נופלים עליך. בחורף הקליפה קשה – רק אש חודרת אותה היטב.",
        400f, 0xFF3A2A18.toInt(), 0xFF9AE070.toInt(), 0xFF8AC060.toInt(), 1860, 360
    ),
    FOREST_SPIRIT(
        "רוח היער", "נשמת היער",
        "אני הגשם, אני השורש, אני הרוח בין העצים. איך תפגע במה שנמצא בכל מקום?",
        "3 שלבים: 1. היא מתחבאת בין שלושה עצים – צייר מעל מי שמנצנצת. 2. נשמות קטנות מרפאות אותה – פגע בהן. 3. סערת נשמות – הרם מגן כשהיא מתכוננת.",
        450f, 0xFF0E3A2A.toInt(), 0xFFA0FFD8.toInt(), 0xFF7AF0C0.toInt(), 3200, 620
    ),

    // ---------------- Chapter 7: the Depths of the Sea ----------------
    SIREN(
        "הסירנה", "השיר המכשף",
        "בוא, הקשב... רק עוד צליל אחד...",
        "כשהיא שרה, המאנה שלך כמעט לא מתמלאת. ברק שפוגע בה קוטע את השיר. בין השירים – תקוף והגן מהתווים שלה.",
        380f, 0xFF143A5A.toInt(), 0xFF8AE8FF.toInt(), 0xFF6AD0F0.toInt(), 1900, 365
    ),
    GHOST_PIRATE(
        "פיראט הרפאים", "קברניט הספינה הטבועה",
        "הספינה שלי טבעה לפני מאה שנה. הצוות שלי עדיין רעב.",
        "לפעמים הוא הופך לרוח: לחשים עוברים דרכו – אבל ריפוי שורף אותו! כשהוא מכוון את התותח הגדול – הרם מגן.",
        390f, 0xFF1E2A30.toInt(), 0xFF8AFFD0.toInt(), 0xFF70E0B8.toInt(), 1940, 370
    ),
    ELECTRIC_JELLYFISH(
        "המדוזה החשמלית", "הזוהרת במצולות",
        "זזזזז... אתה מרגיש את זה בשיניים?",
        "העוקצים שלה משתקים אותך לשנייה – הגן מהם! ברק רק מטעין אותה ומרפא אותה, אז השתמש באש ובקרח. כשהיא פועמת – הרם מגן.",
        330f, 0xFF3A1A5A.toInt(), 0xFFE08AFF.toInt(), 0xFFC07AFF.toInt(), 1980, 375
    ),
    CRAB_KING(
        "מלך הסרטנים", "השריון של המעמקים",
        "קליפה של אלף שנה. בהצלחה עם זה.",
        "השריון שלו כמעט לא נסדק כשהוא סגור. הוא נפתח רק כשהוא תוקף – אז תקוף מיד! חסום את מכת הצבת במגן והשריון ייסדק לכמה שניות.",
        360f, 0xFF5A1A10.toInt(), 0xFFFF9A6A.toInt(), 0xFFFF7A4A.toInt(), 2020, 380
    ),
    MAELSTROM(
        "המערבולת החיה", "הבולעת",
        "הכול חוזר אליי בסוף. גם אתה.",
        "הגאות עולה כל הזמן: ככל שהיא גבוהה, הלחשים שלך חלשים וההתקפות שלה חזקות. חוד קרח מקפיא את הגאות. אם הגאות מגיעה לשיא – היא בולעת את הלחשים שלך וזורקת אותם בחזרה.",
        360f, 0xFF0A2A4A.toInt(), 0xFF5AC8FF.toInt(), 0xFF3AA8FF.toInt(), 2060, 385
    ),
    LEVIATHAN(
        "הלוויתן", "מלך המצולות",
        "האוקיינוס הוא הגוף שלי. ואתה עומד עליו.",
        "3 שלבים: 1. הוא צולל (לא ניתן לפגוע בו) ועולה עם נשיכה – הרם מגן. 2. גל ענק – חסום אותו במגן והוא יהיה המום ופגיע. 3. שניהם יחד, מהר יותר.",
        470f, 0xFF0A1A3A.toInt(), 0xFF4AE0FF.toInt(), 0xFF3AB8FF.toInt(), 3400, 640
    ),

    // ---------------- Chapter 8: the Sky City ----------------
    ARCANE_ENGINEER(
        "המהנדס הקסום", "בונה המכונות",
        "למה להטיל לחשים בעצמי? יש לי מכונות לזה.",
        "הוא בונה צריחים בצדדים, וכל צריח יורה עליך. צייר לחש מעל צריח כדי להרוס אותו – ואל תיתן להם להצטבר.",
        330f, 0xFF4A3A20.toInt(), 0xFFFFD070.toInt(), 0xFFE0B050.toInt(), 2100, 390
    ),
    RUNE_GOLEM(
        "גולם הרונות", "השומר החרוט",
        "שלוש רונות. סדר אחד. טעות אחת – ואתה אבק.",
        "על החזה שלו שלוש רונות. פגע בו עם הלחש של הרונה הדולקת – אחת אחרי השנייה. השלמת את כולן? הליבה נשברת! לחש לא נכון מאפס את הרונות.",
        460f, 0xFF3A3A4A.toInt(), 0xFF7AE0FF.toInt(), 0xFF8AC8FF.toInt(), 2140, 395
    ),
    GRIFFIN(
        "הגריפון", "כנפי הסערה",
        "קרררא! (הוא רעב. ואתה נראה כמו ארוחה.)",
        "כשהוא צווח – הוא חוטף את הלחש הבא שלך באוויר ומתרפא. הטל קודם לחש זול כפיתיון, ואז תקוף! אחרי החטיפה הוא צולל עליך – הרם מגן.",
        340f, 0xFF6A4A20.toInt(), 0xFFFFE0A0.toInt(), 0xFFFFC870.toInt(), 2180, 400
    ),
    ALCHEMIST(
        "האלכימאי", "מתמיר החומרים",
        "אדום, ירוק, כחול... איזה צבע תרצה למות?",
        "השיקויים שלו: אדום שורף, ירוק מרעיל, כחול גונב מאנה – ריפוי מנקה את כולם. כשהוא שותה שיקוי ריפוי – פגע בו כדי לנפץ את הבקבוק!",
        400f, 0xFF2A4A3A.toInt(), 0xFF9AFF6A.toInt(), 0xFF7AE07A.toInt(), 2220, 405
    ),
    GATEKEEPER(
        "שומר השער", "הפותח והסוגר",
        "שני שערים. אחד פתוח. האם תבחר נכון?",
        "הוא עומד בין שני שערים – רק אחד פתוח. צייר את הלחש בצד של השער הפתוח, אחרת הוא פוגע בשער הסגור. השערים מתחלפים – שים לב לאזהרה.",
        410f, 0xFF3A2A4A.toInt(), 0xFFFFE6A0.toInt(), 0xFFD8C080.toInt(), 2260, 410
    ),
    SKY_KING(
        "המלך השמיימי הנופל", "המלך שאיבד את השמיים",
        "העיר הזאת הייתה שלי. השמיים היו שלי. ואני אקח אותם בחזרה – דרכך.",
        "3 שלבים: 1. שתי אבני כתר מגינות עליו – נפץ אותן. 2. העיר מתפרקת – הרם מגן מפני ההריסות. 3. צו מלכותי חוסם את הלחש האהוב עליך – גוון!",
        600f, 0xFF3A2A10.toInt(), 0xFFFFE070.toInt(), 0xFFFFD050.toInt(), 3600, 660
    ),

    // ---------------- Chapter 9: Beyond the Stars ----------------
    COSMIC_DEVOURER(
        "בולע העולמות", "הרעב שאין לו סוף",
        "בלעתי כוכבים. בלעתי שמשות. אתה תהיה קינוח.",
        "הוא שואב ממך מאנה כל הזמן וממלא את הרעב שלו. כשהרעב מלא – קרן כוכבים: הרם מגן! ברק מפזר את הרעב. חסמת את הקרן? הוא חלש לכמה שניות.",
        375f, 0xFF140A2A.toInt(), 0xFFFF6AE0.toInt(), 0xFFE060D0.toInt(), 2300, 415
    ),
    VOID_ORACLE(
        "אורקל הריק", "הרואה מה שלא היה",
        "ראיתי איך זה נגמר. רוצה לשמוע?",
        "היא מכריזה נבואה: לחש שעליך להטיל תוך כמה שניות. הגשמת את הנבואה? היא המומה ונפגעת. לא? קללת האבדון פוגעת בך.",
        420f, 0xFF1A1440.toInt(), 0xFF9AA8FF.toInt(), 0xFF8A90F0.toInt(), 2340, 420
    ),
    DARK_DOPPELGANGER(
        "הכפיל האפל", "אתה, מהצד השני",
        "אני מכיר כל לחש שלך. אני הוא אתה.",
        "הוא מטיל את הלחשים שאתה הטלת לאחרונה. כשהוא מנסה להחליף איתך גורל – פגע בו פעמיים מהר, אחרת הוא גונב לך חיים.",
        360f, 0xFF0A0A14.toInt(), 0xFFB0B0FF.toInt(), 0xFF9090D0.toInt(), 2380, 425
    ),
    CHRONOMANCER(
        "הכרונומנסר", "אדון השעונים",
        "כבר ניצחתי אותך. פשוט עוד לא הגעת לרגע הזה.",
        "כל התקפה שלו חוזרת כהד שנייה וחצי אחר כך. כשהוא מזקין את הזמן שלך – מאגר המאנה שלך מתכווץ, עד שחוד קרח פוגע בו ומקפיא את השעון.",
        370f, 0xFF3A2A10.toInt(), 0xFFFFD27A.toInt(), 0xFFFFC060.toInt(), 2420, 430
    ),
    NEWBORN_STAR(
        "הכוכב הנולד", "אור בראשית",
        "נולדתי לפני רגע. ואני כבר זוהר יותר ממך.",
        "הכוכב מתחמם עד שהוא מתפוצץ בסופרנובה – הרם מגן! חסמת? הוא קורס ונפגע. חוד קרח מקרר אותו. כשהוא לוהט – ההתקפות שלו חזקות יותר.",
        380f, 0xFF4A3010.toInt(), 0xFFFFF0A0.toInt(), 0xFFFFE070.toInt(), 2460, 435
    ),
    THE_VOID(
        "הריק", "הסוף שלפני ההתחלה",
        "לפני הקסם היה הריק. אחרי הקסם... יהיה רק אני.",
        "5 שלבים: 1. הריק בולע לחשים רגילים – רק קומבו פוגע במלואו. 2. חושך ושלוש דמויות – כוון למנצנצת. 3. הוא נועל את הלחש האהוב עליך – גוון. 4. הוא מושך לחשים בחזרה – אל תתקוף כשהוא מושך. 5. הסוף: שניכם נמסים – היה מהיר!",
        600f, 0xFF06040E.toInt(), 0xFFD0B0FF.toInt(), 0xFFB08CFF.toInt(), 5000, 800
    ),

    // ---------------- Mega bosses: one optional giant per chapter (after its final) ----------------
    MEGA_TITAN(
        "טיטאן היסודות", "הענק שנולד מהאש, הקרח והברק",
        "שלושה יסודות. גוף אחד. ואתה – קטן כל כך.",
        "4 שלבים. הטיטאן מחליף יסוד: בשלב האש התקף בקרח, בשלב הקרח – באש, בשלב הברק – אל תטיל ברק. כשהוא טוען קרן יסודות – מגן! בסוף הוא מטיל מטאורים – מגן ורפא.",
        1060f, 0xFF4A1A0A.toInt(), 0xFFFFB050.toInt(), 0xFFFF8A2A.toInt(), 3000, 600
    ),
    MEGA_NIGHT(
        "אם הלילה", "הצל שממנו נולדו כל הצללים",
        "כל צל שפגשת היה ילד שלי. עכשיו – תפגוש את אמא.",
        "4 שלבים. חושך – ברק מאיר את הזירה. היא מתפצלת לשלוש – כוון למנצנצת. משרתי צל בצדדים מרפאים אותה – השמד אותם. כשהיא שואבת מאנה – הרם מגן.",
        900f, 0xFF120822.toInt(), 0xFFC08CFF.toInt(), 0xFFA05CFF.toInt(), 3200, 640
    ),
    MEGA_WINTER(
        "החורף הנצחי", "קולוסוס הכפור שמתחת לקרח",
        "הקיץ מת. האביב מת. נשאר רק אני.",
        "4 שלבים. סופת שלג נושבת – צייר בצד שממנו היא באה. שריון קרח – רק קומבו חודר. הוא חותם את הלחש האחרון שלך – גוון. מפולת ענק – מגן!",
        940f, 0xFF0C2A48.toInt(), 0xFFB8F4FF.toInt(), 0xFF7FE0FF.toInt(), 3400, 680
    ),
    MEGA_SPHINX(
        "ספינקס הזמן", "שומרת החידה האחרונה",
        "שאלה אחת, קוסם: כמה זמן נשאר לך?",
        "4 שלבים. היא מאטה את הזמן שלך – חוד קרח משחרר. נבואה: הטל את הלחש שהיא מבקשת בזמן. הד הזמן חוזר על כל התקפה. סופת חול מסתירה לחשים – מגן כשהם מופיעים.",
        1120f, 0xFF3A2808.toInt(), 0xFFFFE08A.toInt(), 0xFFFFC85A.toInt(), 3600, 720
    ),
    MEGA_HEART(
        "לב הכאוס", "מה שנשאר כשהאל נפל",
        "האל שהבסת? הוא היה רק הקליפה. אני – הלב.",
        "5 שלבים, כל אחד כאוס אחר: מראה (אל תטיל כשהיא זוהרת), גשם לבה וטקס (שבור אותו), שריון (קומבו), שברי אל מרפאים, וזעם אחרון. קרן הכאוס – מגן!",
        880f, 0xFF3A0618.toInt(), 0xFFFF6A9A.toInt(), 0xFFFF2A6A.toInt(), 4000, 800
    ),
    MEGA_WORLD_TREE(
        "עץ העולם המושחת", "השורש שהרעיל את היער",
        "אלף שנה שתיתי את האור. עכשיו אשתה אותך.",
        "4 שלבים. פרחים מרפאים בצדדים – השמד אותם. גשם רעל – ריפוי מנקה. שורשים לופתים את הלחש האהוב עליך – גוון. כשהוא שותה אור – פגע בו חזק.",
        850f, 0xFF0C2A14.toInt(), 0xFF9AFF8A.toInt(), 0xFF5CE08A.toInt(), 3800, 760
    ),
    MEGA_SERPENT(
        "נחש המעמקים", "הגל שאין לו סוף",
        "הים זוכר כל ספינה שבלע. את השם שלך הוא ישכח.",
        "4 שלבים. הוא צולל – שמור מאנה. גל ענק – מגן! מערבולת שואבת מאנה – מגן! ביצים בצדדים מרפאות אותו – השמד אותן.",
        860f, 0xFF06203A.toInt(), 0xFF8AD8FF.toInt(), 0xFF3AA8FF.toInt(), 4000, 800
    ),
    MEGA_COLOSSUS(
        "קולוסוס השמיים", "המכונה שבנתה את העיר",
        "חישבתי כל לחש שתטיל. ההסתברות שלך: אפס.",
        "4 שלבים. צריחים בצדדים – הרוס אותם. רונות: הטל את הלחש של הרונה הדולקת. שריון מתכת – רק קומבו. קרן השמיים – מגן!",
        960f, 0xFF2A2440.toInt(), 0xFFFFF0B0.toInt(), 0xFFFFE08A.toInt(), 4200, 840
    ),
    MEGA_TWILIGHT(
        "הדמדומים האחרונים", "מה שבא אחרי הסוף",
        "הריק היה רק הדלת. אני – מה שמחכה מאחוריה.",
        "5 שלבים. כל היכולות של מסע הקוסם, ביחד: חושך, פיצול, חותם, האטת זמן, מראה, וזעם אחרון. גוון, שמור מאנה למגן, ואל תוותר!",
        930f, 0xFF0A0418.toInt(), 0xFFE0C8FF.toInt(), 0xFFB08CFF.toInt(), 5000, 1000
    );

    val number: Int get() = ordinal + 1
    /** An optional giant after a chapter's final (not part of the campaign's order). */
    val isMega: Boolean get() = ordinal >= CAMPAIGN_COUNT
    /** The title a mega boss's first defeat gives (null for the campaign bosses). */
    val megaTitle: String? get() = when (this) {
        MEGA_TITAN -> "שובר הטיטאן"
        MEGA_NIGHT -> "מגרש הלילה"
        MEGA_WINTER -> "מפשיר החורף"
        MEGA_SPHINX -> "פותר החידה"
        MEGA_HEART -> "מנפץ הלב"
        MEGA_WORLD_TREE -> "שומר העץ"
        MEGA_SERPENT -> "מכניע הנחש"
        MEGA_COLOSSUS -> "מפיל הענק"
        MEGA_TWILIGHT -> "אדון הדמדומים"
        else -> null
    }
    val chapter: Chapter get() = if (isMega) Chapter.entries[ordinal - CAMPAIGN_COUNT] else Chapter.entries[ordinal / BOSSES_PER_CHAPTER]
    /** 1..6 inside its chapter (a mega boss is the seventh). */
    val numberInChapter: Int get() = if (isMega) BOSSES_PER_CHAPTER + 1 else ordinal % BOSSES_PER_CHAPTER + 1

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
    val isFinal: Boolean get() = !isMega && numberInChapter == BOSSES_PER_CHAPTER

    /** Number of phases (shown on the HP bar). */
    val phases: Int get() = when {
        isMega -> MegaSpec.of(this).phases
        this == THE_VOID -> 5
        this == CHAOS_GOD -> 4
        isFinal -> 3
        this == MUMMY -> 2
        else -> 1
    }

    /** A fight at or under this many seconds can earn 3 stars. */
    val parSeconds: Float get() = maxHp * PAR_SECONDS_PER_HP

    /** Shown when the player is struggling against this boss. */
    /**
     * Spells that help a lot against this boss (its "how to win" asks for them). Fights use only
     * the equipped loadout, so the boss intro warns when they aren't equipped.
     */
    val keySpells: List<Spell> get() = when (this) {
        FIRE_APPRENTICE, SHADOW_THIEF, PUPPETEER, SHADOW_LORD, SNOW_GIANT, ICE_QUEEN, FROZEN_KRAKEN, SAND_GUARDIAN,
        MUMMY, LAVA_DEMON, FOREST_SPIRIT, ELECTRIC_JELLYFISH, CRAB_KING, LEVIATHAN, GRIFFIN, SKY_KING -> listOf(Spell.SHIELD)
        ICE_WITCH, GIANT_SCORPION, GHOST_HUNTER, GHOST_PIRATE -> listOf(Spell.SHIELD, Spell.HEAL)
        LIGHTNING_LORD -> listOf(Spell.SHIELD, Spell.VORTEX)
        DRAGON, CHAOS_GOD, COSMIC_DEVOURER -> listOf(Spell.LIGHTNING, Spell.SHIELD)
        VAMPIRE, ICE_GOLEM, ANCIENT_TREANT -> listOf(Spell.FIREBALL)
        BAT_KING, SIREN -> listOf(Spell.LIGHTNING)
        FROST_WOLF, NEWBORN_STAR -> listOf(Spell.SHIELD, Spell.ICE)
        TIME_WIZARD, MAELSTROM, CHRONOMANCER -> listOf(Spell.ICE)
        PHARAOH -> listOf(Spell.SHIELD, Spell.HEAL, Spell.ICE)
        SPIDER_QUEEN -> listOf(Spell.FIREBALL, Spell.LIGHTNING)
        ALCHEMIST -> listOf(Spell.HEAL)
        MEGA_TITAN -> listOf(Spell.SHIELD, Spell.ICE, Spell.FIREBALL)
        MEGA_NIGHT -> listOf(Spell.SHIELD, Spell.LIGHTNING)
        MEGA_WINTER -> listOf(Spell.SHIELD, Spell.FIREBALL)
        MEGA_SPHINX -> listOf(Spell.SHIELD, Spell.ICE)
        MEGA_HEART, MEGA_COLOSSUS, MEGA_TWILIGHT -> listOf(Spell.SHIELD, Spell.HEAL)
        MEGA_WORLD_TREE -> listOf(Spell.FIREBALL, Spell.HEAL)
        MEGA_SERPENT -> listOf(Spell.SHIELD, Spell.LIGHTNING)
        else -> emptyList()
    }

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
        SNOW_GIANT -> "רמז: חכה עם המגן עד שהגוש כמעט נוגע בך – חסימה מושלמת מהממת את הענק."
        STORM_SPIRIT -> "רמז: כשהרוח נושבת – צייר בצד שממנו היא באה, או הטל ברק (זיגזג) שמהיר מדי בשביל הרוח."
        FROST_WOLF -> "רמז: הטל חוד קרח (V) על הזאב – הוא מואט ונושך רק פעמיים."
        ICE_QUEEN -> "רמז: כשהיא מכוונת אל לחש שלך – הרם מגן. וגוון: אל תשתמש רק בלחש אחד."
        ICE_GOLEM -> "רמז: רק אש באמת פוגעת בגולם. השתמש בכדורי אש (משולש)!"
        FROZEN_KRAKEN -> "רמז: צייר את הלחש מעל אחת הזרועות בצדדים – הגוף מוגן עד שהן מושמדות."
        SAND_GUARDIAN -> "רמז: בסופת חול – הרם מגן ברגע שלחש מופיע מתוך החול, ותקוף כשהסופה נגמרת."
        MIRROR_DEMON -> "רמז: לעולם אל תטיל אותו לחש תוקף פעמיים ברצף. החלף: אש, קרח, ברק."
        TIME_WIZARD -> "רמז: כשהשעון מסתובב – הטל חוד קרח (V) עליו מיד, לפני שהזמן חוזר."
        MUMMY -> "רמז: אל תבזבז הכול בהתחלה – המומיה קמה שוב עם 30% חיים."
        GIANT_SCORPION -> "רמז: מורעל? צייר ריפוי (קו למעלה) – זה מנקה את הרעל."
        PHARAOH -> "רמז: בשלב 3, כשהזמן שלך מואט – חוד קרח שפוגע בפרעה משחרר אותך."
        LAVA_DEMON -> "רמז: אל תחכה! הטל לחש כל שנייה–שתיים, אפילו מגן זול, כדי לקרר את הלבה."
        TWINS -> "רמז: אל תהרוג תאום אחד מהר מדי. החלש את שניהם, ואז הפל אותם אחד אחרי השני."
        SPELL_MIMIC -> "רמז: אחרי התקפה – הטל מגן. הוא יעתיק את המגן במקום לתקוף אותך."
        BLIND_PROPHET -> "רמז: אל תטיל את הלחש שבעין! החלף בין אש, קרח וברק – או השתמש בקומבו."
        DEATH_KNIGHT -> "רמז: הטל שני לחשים שונים ברצף מהיר (למשל אש ואז קרח) – הקומבו סודק את השריון."
        CHAOS_GOD -> "רמז: שלב 1 – ברק כשהוא באוויר. שלב 2 – כוון לדמות המנצנצת. שלב 3 – לזרועות. שלב 4 – חוד קרח כשהזמן מואט."
        DRYAD -> "רמז: צייר את הלחש מעל הפרח המרפא בצד – כל עוד הוא פורח, היא מתרפאת."
        GHOST_HUNTER -> "רמז: צייר ריפוי (קו למעלה) כדי למחוק את סימני הציד, והרם מגן לחץ הציד."
        SPIDER_QUEEN -> "רמז: רשת עליך? כדור אש (משולש) שורף אותה. עכבישים? ברק (זיגזג) מגרש אותם."
        SHAMAN -> "רמז: מסכת אש – קרח. מסכת קרח – ברק. מסכת סערה – אש. אל תתקוף ביסוד של המסכה."
        ANCIENT_TREANT -> "רמז: בחורף רק כדור אש חודר את הקליפה. באביב – תקוף כמה שיותר."
        FOREST_SPIRIT -> "רמז: שלב 1 – כוון למנצנצת. שלב 2 – פגע בנשמות הקטנות בצדדים. שלב 3 – מגן לפני סערת הנשמות."
        SIREN -> "רמז: כשהסירנה שרה – הטל ברק (זיגזג) כדי לקטוע את השיר."
        GHOST_PIRATE -> "רמז: כשהוא רוח שקופה – אל תתקוף. צייר ריפוי: האור שורף אותו."
        ELECTRIC_JELLYFISH -> "רמז: אל תטיל עליה ברק – זה מרפא אותה! השתמש באש ובקרח."
        CRAB_KING -> "רמז: תקוף מיד אחרי שהוא תוקף – אז השריון פתוח. חסום את מכת הצבת במגן."
        MAELSTROM -> "רמז: הטל חוד קרח (V) כשהגאות עולה – הוא מקפיא אותה."
        LEVIATHAN -> "רמז: כשהוא צולל – חכה ושמור מאנה למגן. חסום את הגל והכה בו כשהוא המום."
        ARCANE_ENGINEER -> "רמז: צייר את הלחש מעל הצריח בצד כדי להרוס אותו."
        RUNE_GOLEM -> "רמז: הטל את הלחש של הרונה הדולקת – בסדר – עד שהליבה נשברת."
        GRIFFIN -> "רמז: כשהגריפון צווח – הטל חוד קרח זול כפיתיון, ורק אז את ההתקפה החזקה."
        ALCHEMIST -> "רמז: כשהוא שותה – תקוף מיד! ריפוי מנקה רעל, בעירה וגניבת מאנה."
        GATEKEEPER -> "רמז: צייר את הלחש מעל השער הפתוח (הזוהר). אחרי ההחלפה – עבור לצד השני."
        SKY_KING -> "רמז: שלב 1 – נפץ את אבני הכתר בצדדים. שלב 3 – אל תשתמש באותו לחש כל הזמן."
        COSMIC_DEVOURER -> "רמז: ברק מפזר את הרעב. כשהקרן נטענת – מגן!"
        VOID_ORACLE -> "רמז: הטל את הלחש שבנבואה לפני שהזמן נגמר."
        DARK_DOPPELGANGER -> "רמז: כשהוא מנסה להחליף גורל – תקוף פעמיים מהר."
        CHRONOMANCER -> "רמז: המאנה שלך מתכווצת? חוד קרח (V) עליו מקפיא את השעון ומחזיר אותה."
        NEWBORN_STAR -> "רמז: חוד קרח מקרר את הכוכב. לפני הסופרנובה – מגן, והוא יקרוס."
        THE_VOID -> "רמז: שלב 1 – קומבו. שלב 2 – המנצנצת. שלב 3 – גוון. שלב 4 – אל תתקוף כשהוא מושך. שלב 5 – תקוף בלי הפסקה!"
        MEGA_TITAN -> "רמז: הטל את היסוד הנגדי: נגד אש – קרח, נגד קרח – אש. בשלב הברק – אש וקרח בלבד."
        MEGA_NIGHT -> "רמז: בחושך – ברק (זיגזג) מאיר. משרתי צל בצדדים? צייר עליהם. שאיבת מאנה – מגן!"
        MEGA_WINTER -> "רמז: בסופה – צייר בצד שממנו נושבת הרוח. בשריון הקרח – רק קומבו. גוון לחשים נגד החותם."
        MEGA_SPHINX -> "רמז: הזמן מואט? חוד קרח (V) עליה. נבואה? הטל בדיוק את הלחש המבוקש."
        MEGA_HEART -> "רמז: בזמן המראה – אל תטיל. בטקס – פגע חזק. בשריון – קומבו בלבד."
        MEGA_WORLD_TREE -> "רמז: השמד את הפרחים המרפאים קודם. מורעל – ריפוי. שורשים לופתים לחש – השתמש באחרים."
        MEGA_SERPENT -> "רמז: כשהוא צולל – אל תבזבז מאנה. מערבולת וגל ענק – מגן!"
        MEGA_COLOSSUS -> "רמז: הרוס את הצריחים. ברונות – הטל את הלחש של הרונה הדולקת. בשריון – קומבו."
        MEGA_TWILIGHT -> "רמז: גוון לחשים, שמור מאנה למגן לפני כל קרן, ובשלב האחרון – תקוף בלי הפסקה!"
    }

    /** XP for a victory: Hard Mode pays more. */
    fun xpFor(first: Boolean, difficulty: BossDifficulty): Int = when (difficulty) {
        BossDifficulty.HARD -> if (first) xpRepeat * 3 else xpRepeat * 3 / 2
        else -> if (first) xpFirst else xpRepeat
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
        /** The first five chapters (up to the God of Chaos): beating them opens Hard Mode and the Boss Rush. */
        const val CLASSIC_COUNT = 30
        /** The chapter finals: the short Boss Rush. */
        val finals: List<Boss> get() = entries.filter { it.isFinal }
        /** The campaign's bosses, in order (the mega bosses come after them in the enum). */
        const val CAMPAIGN_COUNT = 54
        val campaign: List<Boss> by lazy { entries.take(CAMPAIGN_COUNT) }
        /** The optional mega bosses, one per chapter. */
        val megas: List<Boss> by lazy { entries.drop(CAMPAIGN_COUNT) }
        /** The mega boss of [c]. */
        fun megaOf(c: Chapter): Boss = megas[c.ordinal]
        /** Title for beating every mega boss. */
        const val MEGA_SLAYER_TITLE = "קוטל הענקים"
        const val DRAGON_SLAYER_TITLE = "קוטל הדרקון"
        const val XP_LOSS = 30
        /** Extra XP the first time a boss is beaten with 3 stars. */
        const val XP_THREE_STARS = 100
        const val PAR_SECONDS_PER_HP = 0.3f
        /** Losses in a row before easy mode is offered. */
        const val EASY_AFTER_LOSSES = 3
        /** Boss Rush: share of max HP healed between fights. */
        const val RUSH_HEAL = 0.35f
        /** Between mega bosses in the Mega Rush. */
        const val MEGA_RUSH_HEAL = 0.6f
        /** Boss Rush: XP per boss defeated, and for finishing all of them. */
        const val RUSH_XP_PER_BOSS = 40
        const val RUSH_XP_FULL = 1500
    }
}
