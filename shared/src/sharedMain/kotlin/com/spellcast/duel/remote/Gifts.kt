package com.spellcast.duel.remote

import android.content.Context
import com.spellcast.duel.data.Profile
import com.spellcast.duel.data.ProfileRepository
import com.spellcast.duel.game.Skin
import kotlinx.coroutines.flow.first

/**
 * Redeeming gift codes. A signed code ([Codes]) carries its gift and works with no internet; a short
 * word is looked up in the shared file. Each gift opens once: the save itself remembers it, written
 * in the same step as the rewards, so there is no moment when one is there without the other.
 */
object Gifts {
    enum class Outcome {
        OK, BAD, USED, EXPIRED,
        /** Too many wrong words: a minute's break. */
        WAIT,
        /** Made for a player with another name. */
        OTHER,
        /** There is something in it that this version of the game doesn't have (it stays unused). */
        NEWER,
        /** A short word, and the shared file was never read here. */
        OFFLINE,
    }

    /** One reward and whether the player had it before the gift. */
    data class Given(val reward: Reward, val had: Boolean)
    /** [given] is filled when the gift opened. */
    data class Result(val outcome: Outcome, val pack: Pack? = null, val given: List<Given> = emptyList())
    /** A code that was understood: what it is remembered by, and its gift. */
    class Found(val key: String, val pack: Pack)

    private const val FILE = "gift_codes"
    private const val MAX_TRIES = 5
    private const val WAIT_MS = 60_000L
    /** Enough for any code with a message around it; a longer text is cut. */
    const val MAX_TEXT = 20_000
    private val tries = ArrayList<Long>()

    /** The skin an older kind of code names (its name or number). */
    private fun skinOf(g: GiftCode): Skin? = g.skin?.let { s -> s.toIntOrNull()?.let { n -> Skin.entries.firstOrNull { it.id == n } } ?: Skin.entries.firstOrNull { it.name.equals(s, ignoreCase = true) } }

    /** Codes redeemed before the save kept them itself. */
    fun usedBefore(context: Context): Set<String> =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getStringSet("used", emptySet()).orEmpty()

    /** Understands [text] for [profile] without redeeming anything (slow: off the main thread). */
    @Synchronized
    fun check(profile: Profile, text: String, now: Long = Remote.clock(), wall: Long = System.currentTimeMillis(), count: Boolean = true): Pair<Outcome, Found?> {
        val cut = text.take(MAX_TEXT)
        val signed = Codes.open(cut)
        if (signed != null) return verdict(profile, signed.key, signed.expires, signed, signed.pack, now)
        if (Codes.looksSigned(cut)) return Outcome.BAD to null
        tries.removeAll { wall - it > WAIT_MS }
        if (tries.size >= MAX_TRIES) return Outcome.WAIT to null
        val g = words(cut).firstNotNullOfOrNull { Remote.findGift(it) }
        if (g == null) {
            if (!Remote.everLoaded) return Outcome.OFFLINE to null
            if (count) tries.add(wall)
            return Outcome.BAD to null
        }
        val skin = skinOf(g)
        val extra = g.body?.pack ?: Pack()
        val pack = extra.copy(
            coins = com.spellcast.duel.data.Amounts.add(extra.coins, g.coins.toLong()), points = com.spellcast.duel.data.Amounts.add(extra.points, g.points.toLong()),
            items = extra.items + listOfNotNull(skin?.key),
        )
        // A skin this version has never heard of: the gift waits for the update.
        if (g.skin != null && skin == null) return Outcome.NEWER to null
        return verdict(profile, g.key, g.expires, g.body, pack, now)
    }

    /** A short word may come inside a message: the whole text, or else a line or a word of it that could be one. */
    private fun words(text: String): List<String> {
        fun fits(s: String) = s.count { it.isLetterOrDigit() } in 4..40
        val whole = text.trim()
        val lines = whole.lines().map { it.trim() }
        val inside = (lines + whole.split(Regex("\\s+"))).filter { w -> w.all { it.code < 128 } }
        return (listOf(whole) + inside).filter(::fits).distinctBy { Remote.normalize(it) }.take(3)
    }

    private fun verdict(profile: Profile, key: String, expires: Long, body: Codes.Body?, pack: Pack, now: Long): Pair<Outcome, Found?> = when {
        key in profile.usedCodes -> Outcome.USED
        now >= expires -> Outcome.EXPIRED
        body != null && !body.isFor(profile.name) -> Outcome.OTHER
        body?.newer == true -> Outcome.NEWER
        pack.isEmpty -> Outcome.BAD
        else -> Outcome.OK
    } to Found(key, pack)

    /** Checks [text] and, when it opens a gift, gives everything in it at once (slow: off the main thread). */
    suspend fun redeem(repo: ProfileRepository, text: String): Result {
        val profile = repo.savedProfile.first()
        var (outcome, found) = check(profile, text, count = false)
        if ((outcome == Outcome.BAD || outcome == Outcome.OFFLINE) && !Codes.looksSigned(text.take(MAX_TEXT))) {
            // A word nobody here knows may be brand new: look at the shared file once more.
            Remote.refresh()
            val again = check(profile, text)
            outcome = again.first; found = again.second
        }
        if (outcome != Outcome.OK || found == null) return Result(outcome)
        // Two taps at the same moment: only one of them finds the code unused.
        val given = repo.redeem(found.key, found.pack) ?: return Result(Outcome.USED)
        return Result(Outcome.OK, found.pack, given)
    }

    /** For tests. */
    fun resetForTest(context: Context) {
        tries.clear()
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().commit()
    }
}
