package com.spellcast.duel.game

/** How much background detail to draw (never affects the spells themselves). */
enum class GraphicsQuality(val hebrew: String) {
    LOW("נמוכה"),
    MEDIUM("בינונית"),
    HIGH("גבוהה");

    companion object {
        fun byId(id: Int) = entries.getOrElse(id) { HIGH }
    }
}

/**
 * Where a duel takes place. Every arena is drawn procedurally (see fx/ArenaBackground), has its
 * own ambient particles, its own light that tints spell effects and its own ambient sound.
 */
enum class Arena(
    val hebrewName: String,
    val description: String,
    val unlockLevel: Int,
    val emoji: String,
    /** UI accent (card border, title glow). */
    val accent: Int,
    /** Light falling on spell effects: color = color * [tintMul] + [tintAdd] (RGB only). */
    val tintMul: Int,
    val tintAdd: Int,
) {
    TOWER(
        "מגדל הקוסמים", "שמי לילה זרועי כוכבים, נרות מרחפים ואור הירח", 1, "🌙",
        0xFF9AB4FF.toInt(), 0xFFE4E8FF.toInt(), 0x00060414,
    ),
    CAVE(
        "מערת הקריסטלים", "קריסטלים זוהרים שפועמים כשלחש פוגע, טיפות מים והד", 3, "💎",
        0xFF5CF0FF.toInt(), 0xFFC4F0FF.toInt(), 0x00001018,
    ),
    LIBRARY(
        "הספרייה העתיקה", "מדפים עצומים, ספרים ודפים מעופפים ואבק בקרני האור", 6, "📚",
        0xFFFFC870.toInt(), 0xFFFFE6C0.toInt(), 0x00140800,
    ),
    VOLCANO(
        "לב הר הגעש", "לבה זוהרת, גצים עולים, אוויר רועד מחום ורעידות אדמה", 10, "🌋",
        0xFFFF6A2A.toInt(), 0xFFFFD0A8.toInt(), 0x00200400,
    ),
    SKY(
        "מקדש השמיים", "מעל העננים: עננים נודדים, קרני שמש ומשבי רוח", 15, "☁",
        0xFFFFE8A0.toInt(), 0xFFFFFAEC.toInt(), 0x00100E08,
    );

    val id: Int get() = ordinal
    fun unlocked(level: Int) = level >= unlockLevel

    companion object {
        /** Survival moves to the next arena every this many waves. */
        const val WAVES_PER_ARENA = 5

        fun byId(id: Int): Arena = entries.getOrElse(id) { TOWER }

        /** The arena where a campaign chapter's bosses are fought. */
        fun forChapter(c: Chapter): Arena = when (c) {
            Chapter.ELEMENTS -> TOWER
            Chapter.SHADOWS -> LIBRARY
            Chapter.FROZEN -> CAVE
            Chapter.TIME -> SKY
            Chapter.CHAOS -> VOLCANO
            Chapter.FOREST -> CAVE
            Chapter.DEPTHS -> CAVE
            Chapter.SKY_CITY -> SKY
            Chapter.STARS -> SKY
        }

        fun forBoss(b: Boss): Arena = forChapter(b.chapter)

        /** Survival tours every arena, five waves each. */
        fun forWave(wave: Int): Arena = entries[((wave - 1).coerceAtLeast(0) / WAVES_PER_ARENA) % entries.size]

        /** The saved choice if it's unlocked, otherwise the best unlocked arena below it. */
        fun usable(id: Int, level: Int): Arena {
            val a = byId(id)
            return if (a.unlocked(level)) a else entries.last { it.unlocked(level) }
        }
    }
}
