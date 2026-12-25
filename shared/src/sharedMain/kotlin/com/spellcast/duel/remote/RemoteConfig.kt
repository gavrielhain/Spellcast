package com.spellcast.duel.remote

import com.spellcast.duel.Lang
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossDifficulty
import com.spellcast.duel.game.Spell
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** A text in both languages (either may be empty: the other one is shown). */
data class TwoLang(val he: String, val en: String) {
    val text: String get() = if (Lang.isHebrew) he.ifBlank { en } else en.ifBlank { he }
    val isBlank: Boolean get() = he.isBlank() && en.isBlank()

    companion object {
        val EMPTY = TwoLang("", "")
    }
}

/** A time window in epoch milliseconds (end exclusive). */
data class Window(val start: Long, val end: Long) {
    fun contains(t: Long) = t in start until end
}

enum class MessageStyle { INFO, GOLD, WARNING, CELEBRATE }

/** A message to every player, shown on the main menu inside its window. */
data class RemoteMessage(val id: String, val title: TwoLang, val text: TwoLang, val style: MessageStyle, val window: Window)

enum class EventKind { DOUBLE_XP, DOUBLE_COINS, SHOP_SALE, FEATURED_BOSS }

/** A limited-time event with a countdown banner. [salePct] for a sale; [boss] for a featured boss. */
data class RemoteEvent(val id: String, val kind: EventKind, val title: TwoLang, val window: Window, val salePct: Int = 0, val boss: Boss? = null)

/**
 * A gift code: only a salted slow hash of the code is public. Rewards are capped; [expires] in
 * epoch milliseconds; each phone redeems each code once.
 */
data class GiftCode(
    val salt: String, val hash: String, val expires: Long, val coins: Int, val points: Int, val skin: String?,
    /** The whole gift ([Codes.Body]), for codes that give more than the three above. */
    val body: Codes.Body? = null,
) {
    /** The key a redeemed code is remembered by (part of its hash). */
    val key: String get() = hash.take(16)
}

/** Balance changes for every player, each a multiplier kept within [RemoteConfig.BALANCE_MIN]..[RemoteConfig.BALANCE_MAX]. */
data class RemoteBalance(
    val spellDamage: Map<Spell, Float> = emptyMap(),
    val manaCost: Map<Spell, Float> = emptyMap(),
    val bossHp: Map<Boss, Float> = emptyMap(),
    val bossDamage: Map<Boss, Float> = emptyMap(),
    val cooldown: Map<Spell, Float> = emptyMap(),
) {
    fun damage(s: Spell) = spellDamage[s] ?: 1f
    fun mana(s: Spell) = manaCost[s] ?: 1f
    fun hp(b: Boss) = bossHp[b] ?: 1f
    fun hits(b: Boss) = bossDamage[b] ?: 1f
    fun cool(s: Spell) = cooldown[s] ?: 1f
    val isNeutral: Boolean get() = spellDamage.isEmpty() && manaCost.isEmpty() && bossHp.isEmpty() && bossDamage.isEmpty() && cooldown.isEmpty()

    companion object {
        val NONE = RemoteBalance()
    }
}

/** The weekly special challenge: beat [boss] at [difficulty] inside the window, once, for a reward. */
data class WeeklyChallenge(
    val id: String, val title: TwoLang, val text: TwoLang, val boss: Boss, val difficulty: BossDifficulty,
    val coins: Int, val points: Int, val window: Window,
)

/**
 * `remote/config.json` in the repository, read by every phone. Every part is optional and checked
 * one by one: a bad item is skipped, never the whole file; numbers are kept inside safe limits.
 */
data class RemoteConfig(
    val messages: List<RemoteMessage> = emptyList(),
    val events: List<RemoteEvent> = emptyList(),
    val gifts: List<GiftCode> = emptyList(),
    val balance: RemoteBalance = RemoteBalance.NONE,
    val weekly: WeeklyChallenge? = null,
    val minVersion: Int = 0,
    val featuredSkin: String? = null,
    /** Bosses, arenas, looks, achievements, a seasonal theme, feature switches and maintenance ([RemoteContent]). */
    val content: RemoteContent = RemoteContent.EMPTY,
) {
    companion object {
        val EMPTY = RemoteConfig()
        const val BALANCE_MIN = 0.7f
        const val BALANCE_MAX = 1.3f
        const val MAX_REWARD = 5000
        const val MAX_MESSAGES = 10
        const val MAX_EVENTS = 10
        const val MAX_GIFTS = 300
        const val MAX_TEXT = 400

        /** Reads the file; null only when it is not a JSON object at all. */
        fun parse(json: String, zone: ZoneId = ZoneId.systemDefault()): RemoteConfig? {
            val o = try { JSONObject(json) } catch (e: Exception) { return null }
            return RemoteConfig(
                messages = items(o.optJSONArray("messages"), MAX_MESSAGES) { message(it, zone) },
                events = items(o.optJSONArray("events"), MAX_EVENTS) { event(it, zone) },
                gifts = items(o.optJSONArray("gifts"), MAX_GIFTS) { gift(it, zone) },
                balance = o.optJSONObject("balance")?.let { balance(it) } ?: RemoteBalance.NONE,
                weekly = o.optJSONObject("weekly")?.let { runCatching { weekly(it, zone) }.getOrNull() },
                minVersion = o.optInt("minVersion", 0).coerceIn(0, 1_000_000),
                featuredSkin = o.optString("featuredSkin", "").takeIf { it.isNotBlank() }?.take(40),
                content = RemoteContent.parse(o, zone),
            )
        }

        internal fun <T> items(a: JSONArray?, max: Int, read: (JSONObject) -> T?): List<T> {
            if (a == null) return emptyList()
            val out = ArrayList<T>()
            for (i in 0 until a.length()) {
                if (out.size >= max) break
                val o = a.optJSONObject(i) ?: continue
                runCatching { read(o) }.getOrNull()?.let { out.add(it) }
            }
            return out
        }

        internal fun text(o: JSONObject?, key: String): TwoLang {
            val v = o?.opt(key) ?: return TwoLang.EMPTY
            return when (v) {
                is JSONObject -> TwoLang(v.optString("he", "").take(MAX_TEXT), v.optString("en", "").take(MAX_TEXT))
                is String -> TwoLang(v.take(MAX_TEXT), v.take(MAX_TEXT))
                else -> TwoLang.EMPTY
            }
        }

        /** "2026-12-20" (the start of that day; the end of it for an end) or "2026-12-20T18:00", in the phone's time zone. */
        fun time(s: String?, zone: ZoneId, end: Boolean): Long? {
            if (s.isNullOrBlank()) return null
            return runCatching {
                if (s.length <= 10) {
                    val d = LocalDate.parse(s)
                    (if (end) d.plusDays(1) else d).atStartOfDay(zone).toInstant().toEpochMilli()
                } else LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()
            }.getOrNull()
        }

        internal fun window(o: JSONObject, zone: ZoneId): Window? {
            val start = time(o.optString("start", ""), zone, end = false) ?: Long.MIN_VALUE
            val end = time(o.optString("end", ""), zone, end = true) ?: Long.MAX_VALUE
            return if (end > start) Window(start, end) else null
        }

        internal fun id(o: JSONObject): String? = o.optString("id", "").trim().take(40).takeIf { it.isNotEmpty() }

        private fun message(o: JSONObject, zone: ZoneId): RemoteMessage? {
            val title = text(o, "title"); val body = text(o, "text")
            if (title.isBlank && body.isBlank) return null
            val style = MessageStyle.entries.firstOrNull { it.name.equals(o.optString("style", ""), ignoreCase = true) } ?: MessageStyle.INFO
            return RemoteMessage(id(o) ?: return null, title, body, style, window(o, zone) ?: return null)
        }

        private fun event(o: JSONObject, zone: ZoneId): RemoteEvent? {
            val kind = EventKind.entries.firstOrNull { it.name.equals(o.optString("type", ""), ignoreCase = true) } ?: return null
            val boss = Boss.entries.firstOrNull { it.name == o.optString("boss", "") }
            if (kind == EventKind.FEATURED_BOSS && boss == null) return null
            val sale = o.optInt("sale", 25).coerceIn(5, 75)
            return RemoteEvent(id(o) ?: return null, kind, text(o, "title"), window(o, zone) ?: return null, if (kind == EventKind.SHOP_SALE) sale else 0, boss)
        }

        private val HEX = Regex("^[0-9a-f]+$")

        private fun gift(o: JSONObject, zone: ZoneId): GiftCode? {
            val salt = o.optString("salt", "").lowercase(); val hash = o.optString("hash", "").lowercase()
            if (salt.length !in 16..64 || salt.length % 2 != 0 || hash.length != 64 || !HEX.matches(salt) || !HEX.matches(hash)) return null
            val expires = time(o.optString("expires", ""), zone, end = true) ?: Long.MAX_VALUE
            val coins = o.optInt("coins", 0).coerceIn(0, MAX_REWARD)
            val points = o.optInt("points", 0).coerceIn(0, MAX_REWARD)
            val skin = o.optString("skin", "").takeIf { it.isNotBlank() }?.take(40)
            val pack = o.optString("pack", "")
            val body = if (pack.isEmpty()) null else runCatching { Codes.read(Codes.decode(pack)) }.getOrNull() ?: return null
            if (coins == 0 && points == 0 && skin == null && body == null) return null
            return GiftCode(salt, hash, body?.let { minOf(it.expires, expires) } ?: expires, coins, points, skin, body)
        }

        private fun <K> multipliers(o: JSONObject?, keys: List<K>, name: (K) -> String): Map<K, Float> {
            if (o == null) return emptyMap()
            val out = HashMap<K, Float>()
            val all = o.optDouble("*", Double.NaN)
            for (k in keys) {
                val v = o.optDouble(name(k), all)
                if (!v.isNaN()) out[k] = v.toFloat().coerceIn(BALANCE_MIN, BALANCE_MAX)
            }
            return out.filterValues { it != 1f }
        }

        private fun balance(o: JSONObject) = RemoteBalance(
            spellDamage = multipliers(o.optJSONObject("spellDamage"), Spell.entries) { it.name },
            manaCost = multipliers(o.optJSONObject("manaCost"), Spell.entries) { it.name },
            bossHp = multipliers(o.optJSONObject("bossHp"), Boss.entries) { it.name },
            bossDamage = multipliers(o.optJSONObject("bossDamage"), Boss.entries) { it.name },
            cooldown = multipliers(o.optJSONObject("cooldown"), Spell.entries) { it.name },
        )

        private fun weekly(o: JSONObject, zone: ZoneId): WeeklyChallenge? {
            val boss = Boss.entries.firstOrNull { it.name == o.optString("boss", "") } ?: return null
            val diff = BossDifficulty.entries.firstOrNull { it.name.equals(o.optString("difficulty", "NORMAL"), ignoreCase = true) } ?: BossDifficulty.NORMAL
            return WeeklyChallenge(
                id(o) ?: return null, text(o, "title"), text(o, "text"), boss, diff,
                o.optInt("coins", 0).coerceIn(0, MAX_REWARD), o.optInt("points", 0).coerceIn(0, MAX_REWARD),
                window(o, zone) ?: return null,
            )
        }
    }
}
