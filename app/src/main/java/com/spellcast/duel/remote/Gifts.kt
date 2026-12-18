package com.spellcast.duel.remote

import android.content.Context
import com.spellcast.duel.game.Skin

/** Redeeming gift codes: each code once per phone, before it expires, a few tries a minute. */
object Gifts {
    enum class Outcome { OK, BAD, USED, EXPIRED, WAIT }
    data class Result(val outcome: Outcome, val gift: GiftCode? = null, val skin: Skin? = null)

    private const val FILE = "gift_codes"
    private const val MAX_TRIES = 5
    private const val WAIT_MS = 60_000L
    private val tries = ArrayList<Long>()

    /** The skin a gift names (its name or number). */
    fun skinOf(g: GiftCode): Skin? = g.skin?.let { s -> s.toIntOrNull()?.let { Skin.byId(it) } ?: Skin.entries.firstOrNull { it.name.equals(s, ignoreCase = true) } }

    /** Checks [code] (slow: off the main thread) and, when it opens a gift, marks it used on this phone. */
    @Synchronized
    fun check(context: Context, code: String, now: Long = Remote.clock(), wall: Long = System.currentTimeMillis()): Result {
        tries.removeAll { wall - it > WAIT_MS }
        if (tries.size >= MAX_TRIES) return Result(Outcome.WAIT)
        val g = Remote.findGift(code)
        if (g == null) { tries.add(wall); return Result(Outcome.BAD) }
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val used = prefs.getStringSet("used", emptySet()).orEmpty()
        if (g.key in used) return Result(Outcome.USED, g)
        if (now >= g.expires) return Result(Outcome.EXPIRED, g)
        prefs.edit().putStringSet("used", used + g.key).commit()
        return Result(Outcome.OK, g, skinOf(g))
    }

    /** For tests. */
    fun resetForTest(context: Context) {
        tries.clear()
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().commit()
    }
}
