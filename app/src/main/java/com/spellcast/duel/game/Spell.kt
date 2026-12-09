package com.spellcast.duel.game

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
    val color: Int,
    val glow: Int,
    val description: String,
    val counters: String,
) {
    FIREBALL(
        0, "כדור אש", "משולש", 20f, 14f, 0.8f, 0.95f, 1,
        0xFFFF7A1A.toInt(), 0xFFFFC040.toInt(),
        "כדור להבה מהיר עם נזק בינוני.",
        "נחסם על ידי מגן. מערבולת מחזירה אותו."
    ),
    LIGHTNING(
        1, "ברק", "זיגזג", 25f, 12f, 1.2f, 0.42f, 3,
        0xFF8FD8FF.toInt(), 0xFFE6F6FF.toInt(),
        "מהיר מאוד, וחודר חלקית דרך מגנים (40% נזק).",
        "קשה לחסום בזמן. מגן מפחית אותו, מערבולת מחזירה."
    ),
    SHIELD(
        2, "מגן", "עיגול", 15f, 0f, 1.5f, 0f, 1,
        0xFF5CC8FF.toInt(), 0xFFB0E8FF.toInt(),
        "חוסם את הלחש הבא שפוגע בך במשך 2 שניות.",
        "עוצר כדור אש, קרח ומטאור (מטאור חודר חלקית)."
    ),
    ICE(
        3, "חוד קרח", "V", 15f, 9f, 0.7f, 1.05f, 1,
        0xFF9FF4FF.toInt(), 0xFFFFFFFF.toInt(),
        "נזק נמוך, אבל מאט את התחדשות המאנה של היריב ל־4 שניות.",
        "נחסם על ידי מגן. מצוין לפני מטאור של היריב."
    ),
    VORTEX(
        4, "מערבולת", "ספירלה", 30f, 0f, 2.5f, 0f, 6,
        0xFFB46CFF.toInt(), 0xFFE2C6FF.toInt(),
        "שואבת את הלחש הבא שמגיע אליך תוך 1.6 שניות ומחזירה אותו ליריב.",
        "הופכת כל לחש תוקף נגד מי שהטיל אותו."
    ),
    HEAL(
        5, "ריפוי", "קו למעלה", 25f, 0f, 4f, 0f, 1,
        0xFF5CFF9A.toInt(), 0xFFC8FFD8.toInt(),
        "משקם 16 נקודות חיים.",
        "שימושי אחרי מטח. לא חוסם כלום."
    ),
    METEOR(
        6, "מטאור", "כוכב", 100f, 34f, 6f, 1.6f, 10,
        0xFFFF3D1F.toInt(), 0xFFFFD27A.toInt(),
        "לחש־על: דורש מאנה מלאה. נופל מהשמיים בנזק אדיר.",
        "מגן חוסם רק חצי. מערבולת מחזירה אותו!"
    );

    val isProjectile: Boolean get() = travelTime > 0f

    companion object {
        const val HEAL_AMOUNT = 16f
        const val SHIELD_DURATION = 2f
        const val VORTEX_DURATION = 1.6f
        const val ICE_SLOW_DURATION = 4f
        const val LIGHTNING_PIERCE = 0.4f
        const val METEOR_SHIELD_PIERCE = 0.5f
        const val COMBO_WINDOW = 1.5f
        const val COMBO_MULTIPLIER = 1.35f

        fun byId(id: Int): Spell? = entries.firstOrNull { it.id == id }
    }
}
