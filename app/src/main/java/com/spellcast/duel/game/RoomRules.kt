package com.spellcast.duel.game

/**
 * Special rules a group room's host can set. Sent to every phone with the room (an older phone
 * ignores them). Each phone enforces them on its own wizard; the host enforces them on bots and
 * ends a timed battle.
 */
data class RoomRules(
    /** Only spells with a fire element can be cast. */
    val fireOnly: Boolean = false,
    /** Every wizard lasts twice as long (all damage taken is halved). */
    val doubleHp: Boolean = false,
    /** Spell pairs and triples never make combos. */
    val noCombos: Boolean = false,
    /** Seconds until the battle ends by HP (0 = no limit). */
    val timeLimit: Int = 0,
    /** A random arena is chosen when each battle starts. */
    val randomArena: Boolean = false,
    /** Nobody new can join the room. */
    val locked: Boolean = false,
) {
    val isNone: Boolean get() = this == NONE

    /** Rules that change the fight itself (the lock and the arena don't). */
    val changesFight: Boolean get() = fireOnly || doubleHp || noCombos || timeLimit > 0

    /** How much of the damage a wizard takes in this room. */
    val damageTakenK: Float get() = if (doubleHp) 0.5f else 1f

    fun allows(spell: Spell): Boolean = !fireOnly || Element.FIRE in spell.elements

    fun encode(): String {
        var f = 0
        if (fireOnly) f = f or 1
        if (doubleHp) f = f or 2
        if (noCombos) f = f or 4
        if (randomArena) f = f or 8
        if (locked) f = f or 16
        return "r$f;t$timeLimit"
    }

    companion object {
        val NONE = RoomRules()
        val TIME_CHOICES = listOf(0, 60, 90, 120, 180, 300)
        const val MAX_TIME = 600

        fun parse(s: String?): RoomRules {
            if (s.isNullOrBlank()) return NONE
            var f = 0
            var t = 0
            for (part in s.split(';')) {
                if (part.length < 2) continue
                val v = part.substring(1).toIntOrNull() ?: continue
                when (part[0]) {
                    'r' -> f = v
                    't' -> t = v.coerceIn(0, MAX_TIME)
                }
            }
            return RoomRules(f and 1 != 0, f and 2 != 0, f and 4 != 0, t, f and 8 != 0, f and 16 != 0)
        }
    }
}
