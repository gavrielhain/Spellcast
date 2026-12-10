package com.spellcast.duel.game

/**
 * Named special combos: two specific, different spells cast within [Spell.COMBO_WINDOW].
 * Each has its own gameplay effect, colors, sound and haptics. Other pairs of different spells
 * still give the generic "COMBO!" bonus.
 */
enum class Combo(
    val hebrewName: String,
    val a: Spell,
    val b: Spell,
    val color: Int,
    val glow: Int,
    val description: String,
) {
    STEAM(
        "ענן קיטור", Spell.FIREBALL, Spell.ICE, 0xFFCFE3EE.toInt(), 0xFFFFFFFF.toInt(),
        "ענן קיטור סמיך מכסה את המסך של היריב ל־3 שניות ומסתיר ממנו את הלחשים שלך."
    ),
    SHATTER(
        "ניפוץ", Spell.LIGHTNING, Spell.ICE, 0xFF6FE4FF.toInt(), 0xFFE6FCFF.toInt(),
        "אם היריב מואט מקרח – הלחש מהצירוף עושה נזק כפול ומנפץ אותו כמו זכוכית."
    ),
    FIRESTORM(
        "סופת אש", Spell.FIREBALL, Spell.LIGHTNING, 0xFFFF5A1F.toInt(), 0xFFFFD060.toInt(),
        "גשם של אש יורד על היריב ל־3 שניות: 15 נזק בסך הכול (חצי מזה דרך מגן)."
    ),
    MIRROR(
        "קיר מראה", Spell.SHIELD, Spell.VORTEX, 0xFFC8B4FF.toInt(), 0xFFF4EEFF.toInt(),
        "קיר מראה מחזיר את 2 הלחשים הבאים שמגיעים אליך (במשך עד 6 שניות)."
    ),
    SANCTUARY(
        "מקדש", Spell.HEAL, Spell.SHIELD, 0xFFFFD96A.toInt(), 0xFFFFF6D0.toInt(),
        "מגן ל־4 שניות ועוד ריפוי מתמשך של 3 חיים בכל שנייה."
    );

    /** Network code: 0 = no combo, 1 = generic combo, 2+ = named combo. */
    val code: Int get() = FIRST_CODE + ordinal

    /** Wizard level needed for both spells of the pair. */
    val unlockLevel: Int get() = maxOf(a.unlockLevel, b.unlockLevel)

    fun has(s: Spell) = a == s || b == s

    fun partnerOf(s: Spell): Spell? = when (s) { a -> b; b -> a; else -> null }

    companion object {
        const val NONE = 0
        const val GENERIC = 1
        private const val FIRST_CODE = 2

        const val STEAM_TIME = 3f
        const val FIRESTORM_TIME = 3f
        const val FIRESTORM_DPS = 5f
        const val FIRESTORM_TICK = 0.6f
        const val MIRROR_CHARGES = 2
        const val MIRROR_TIME = 6f
        const val SANCTUARY_TIME = 4f
        const val SANCTUARY_HPS = 3f
        const val SANCTUARY_TICK = 1f
        /** Shatter multiplies damage by 1 + strength (x2 normally). */
        const val SHATTER_BONUS = 1f

        fun of(x: Spell, y: Spell): Combo? =
            if (x == y) null else entries.firstOrNull { (it.a == x && it.b == y) || (it.a == y && it.b == x) }

        fun byCode(code: Int): Combo? = entries.getOrNull(code - FIRST_CODE)
    }
}
