package com.spellcast.duel.remote

import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossDifficulty
import org.json.JSONObject
import java.time.ZoneId

/** Parts of the game the shared config can switch off for everyone (all on by default). */
enum class Feature { ONLINE, GROUPS, SURVIVAL, DAILY, BOSS_RUSH, SHOP, WARDROBE, GIFTS }

/** A maintenance note on the main menu; [blockOnline] also closes the games with other phones inside [window]. */
data class Maintenance(val text: TwoLang, val window: Window, val blockOnline: Boolean)

/** The looks of a seasonal theme on the menus. */
enum class Season { WINTER, SPRING, SUMMER, AUTUMN, SPOOKY, FESTIVE }

data class SeasonTheme(val id: String, val season: Season, val window: Window)

/**
 * A special boss made from a campaign boss: its own name, a hue shift of its colors, HP, damage and
 * speed multipliers inside safe limits, and a one-time reward for beating it inside its window.
 */
data class CustomBoss(
    val id: String, val name: TwoLang, val base: Boss, val hue: Float, val hp: Float, val damage: Float, val speed: Float,
    val difficulty: BossDifficulty, val coins: Int, val points: Int, val window: Window,
) {
    /** The key a paid reward is remembered by. */
    val doneKey: String get() = "b:$id"
}

/** Weather drifting over an arena look. */
enum class Weather { NONE, SNOW, EMBERS, PETALS, RAIN, STARS, LEAVES }

/** An event arena: a base arena with a color wash, a fog color and weather. */
data class ArenaLook(val id: String, val name: TwoLang, val base: Arena, val tint: Int, val tintAmount: Float, val fog: Int, val weather: Weather, val window: Window)

/** An event look anyone can wear for free while it is on: robe, glow and spell-light colors. */
data class EventLook(val id: String, val name: TwoLang, val robe: Int, val glow: Int, val window: Window)

/** What an event achievement counts (totals of the save). */
enum class Stat { WINS, BOSS_WINS, CASTS, COMBOS, LEVEL, DAILY_STREAK, STARS, SURVIVAL_WAVE }

data class RemoteAchievement(val id: String, val title: TwoLang, val stat: Stat, val target: Int, val coins: Int, val points: Int, val window: Window) {
    val doneKey: String get() = "a:$id"
}

/**
 * The content parts of `remote/config.json`. Each list is capped, each item checked alone (a bad item
 * is skipped), every number kept inside its limits, and unknown names fall back or skip the item.
 */
data class RemoteContent(
    val features: Map<Feature, Boolean> = emptyMap(),
    val maintenance: Maintenance? = null,
    val themes: List<SeasonTheme> = emptyList(),
    val bosses: List<CustomBoss> = emptyList(),
    val arenas: List<ArenaLook> = emptyList(),
    val looks: List<EventLook> = emptyList(),
    val achievements: List<RemoteAchievement> = emptyList(),
) {
    fun featureOn(f: Feature): Boolean = features[f] ?: true

    companion object {
        val EMPTY = RemoteContent()
        const val MAX_ITEMS = 12
        val HP = 0.5f..2.5f
        val DAMAGE = 0.5f..2f
        val SPEED = 0.6f..1.6f
        val HUE = -180f..180f
        const val MAX_TARGET = 1_000_000

        fun parse(o: JSONObject, zone: ZoneId): RemoteContent = RemoteContent(
            features = o.optJSONObject("features")?.let { f ->
                Feature.entries.mapNotNull { k -> if (f.has(k.name.lowercase())) k to f.optBoolean(k.name.lowercase(), true) else null }.toMap()
            } ?: emptyMap(),
            maintenance = o.optJSONObject("maintenance")?.let { runCatching { maintenance(it, zone) }.getOrNull() },
            themes = RemoteConfig.items(o.optJSONArray("themes"), MAX_ITEMS) { theme(it, zone) },
            bosses = RemoteConfig.items(o.optJSONArray("bosses"), MAX_ITEMS) { boss(it, zone) },
            arenas = RemoteConfig.items(o.optJSONArray("arenas"), MAX_ITEMS) { arena(it, zone) },
            looks = RemoteConfig.items(o.optJSONArray("looks"), MAX_ITEMS) { look(it, zone) },
            achievements = RemoteConfig.items(o.optJSONArray("achievements"), MAX_ITEMS) { achievement(it, zone) },
        )

        private fun f(o: JSONObject, k: String, def: Float, r: ClosedFloatingPointRange<Float>): Float {
            val v = o.optDouble(k, def.toDouble()).toFloat()
            return if (v.isNaN()) def else v.coerceIn(r)
        }

        /** "#RRGGBB" or "RRGGBB" (opaque); null when not a color. */
        fun color(s: String?): Int? {
            val t = s?.trim()?.removePrefix("#") ?: return null
            if (t.length != 6 || !t.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
            return (0xFF000000 or t.toLong(16)).toInt()
        }

        fun colorText(c: Int): String = "#%06X".format(c and 0xFFFFFF)

        private fun reward(o: JSONObject, k: String) = o.optInt(k, 0).coerceIn(0, RemoteConfig.MAX_REWARD)

        private fun maintenance(o: JSONObject, zone: ZoneId): Maintenance? {
            val text = RemoteConfig.text(o, "text")
            if (text.isBlank) return null
            return Maintenance(text, RemoteConfig.window(o, zone) ?: return null, o.optBoolean("blockOnline", false))
        }

        private fun theme(o: JSONObject, zone: ZoneId): SeasonTheme? {
            val season = Season.entries.firstOrNull { it.name.equals(o.optString("season"), true) } ?: return null
            return SeasonTheme(RemoteConfig.id(o) ?: return null, season, RemoteConfig.window(o, zone) ?: return null)
        }

        private fun boss(o: JSONObject, zone: ZoneId): CustomBoss? {
            val base = Boss.entries.firstOrNull { it.name == o.optString("base") } ?: return null
            if (base !in Boss.campaign && base !in Boss.megas) return null
            val name = RemoteConfig.text(o, "name")
            val diff = BossDifficulty.entries.firstOrNull { it.name.equals(o.optString("difficulty", "NORMAL"), true) } ?: BossDifficulty.NORMAL
            return CustomBoss(
                RemoteConfig.id(o) ?: return null, if (name.isBlank) TwoLang(base.hebrewName, base.hebrewName) else name, base,
                f(o, "hue", 0f, HUE), f(o, "hp", 1f, HP), f(o, "damage", 1f, DAMAGE), f(o, "speed", 1f, SPEED),
                diff, reward(o, "coins"), reward(o, "points"), RemoteConfig.window(o, zone) ?: return null,
            )
        }

        private fun arena(o: JSONObject, zone: ZoneId): ArenaLook? {
            val base = Arena.entries.firstOrNull { it.name == o.optString("base") } ?: Arena.TOWER
            val name = RemoteConfig.text(o, "name")
            if (name.isBlank) return null
            return ArenaLook(
                RemoteConfig.id(o) ?: return null, name, base,
                color(o.optString("tint")) ?: 0xFF8060FF.toInt(), f(o, "tintAmount", 0.25f, 0f..0.6f),
                color(o.optString("fog")) ?: 0xFF000000.toInt(),
                Weather.entries.firstOrNull { it.name.equals(o.optString("weather"), true) } ?: Weather.NONE,
                RemoteConfig.window(o, zone) ?: return null,
            )
        }

        private fun look(o: JSONObject, zone: ZoneId): EventLook? {
            val name = RemoteConfig.text(o, "name")
            if (name.isBlank) return null
            return EventLook(
                RemoteConfig.id(o) ?: return null, name,
                color(o.optString("robe")) ?: return null, color(o.optString("glow")) ?: return null,
                RemoteConfig.window(o, zone) ?: return null,
            )
        }

        private fun achievement(o: JSONObject, zone: ZoneId): RemoteAchievement? {
            val stat = Stat.entries.firstOrNull { it.name.equals(o.optString("stat"), true) } ?: return null
            val target = o.optInt("target", 0)
            if (target !in 1..MAX_TARGET) return null
            val title = RemoteConfig.text(o, "title")
            if (title.isBlank) return null
            return RemoteAchievement(RemoteConfig.id(o) ?: return null, title, stat, target, reward(o, "coins"), reward(o, "points"), RemoteConfig.window(o, zone) ?: return null)
        }
    }
}
