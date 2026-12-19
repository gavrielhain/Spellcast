package com.spellcast.duel.remote

import android.content.Context
import com.spellcast.duel.game.Boss
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * The shared config every phone reads: `remote/config.json` from the repository, fetched on start
 * and every few hours, kept in a file for offline starts, and replaced only by a file that reads.
 * Without it (no network, first start, a broken file) everything works as if it were empty.
 */
object Remote {
    const val URL = "https://raw.githubusercontent.com/gavrielhain/Spellcast/main/remote/config.json"
    /** The page that edits the file on GitHub (the editor opens it). */
    const val EDIT_URL = "https://github.com/gavrielhain/Spellcast/edit/main/remote/config.json"
    const val INTERVAL_MS = 3 * 60 * 60_000L
    /** Gift code hashing: PBKDF2-HMAC-SHA256 with this many rounds over salt + the code in capitals. */
    const val GIFT_ROUNDS = 20_000

    private val _config = MutableStateFlow(RemoteConfig.EMPTY)
    val config: StateFlow<RemoteConfig> = _config
    val now: RemoteConfig get() = _config.value
    /** The file as last read (the editor starts from it). */
    @Volatile var rawText: String = "{}"
        private set

    /** The network call (tests replace it). */
    var http: (String) -> String = ::get
    /** The clock (tests replace it; the profile extras' date tool shifts it). */
    var clock: () -> Long = { System.currentTimeMillis() + com.spellcast.duel.diag.Extras.live.dayShift * 86_400_000L }

    private var cache: File? = null
    private var lastFetch = 0L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(context: Context) {
        if (cache != null) return
        val f = File(context.applicationContext.filesDir, "remote_config.json")
        cache = f
        if (f.exists()) runCatching { f.readText() }.getOrNull()?.let { text ->
            RemoteConfig.parse(text)?.let { real = it; if (!previewing) _config.value = it; rawText = text }
        }
    }

    /** On start and when the app comes back: fetches when the last try is old enough. */
    fun refreshIfDue(force: Boolean = false) {
        val t = System.currentTimeMillis()
        if (!force && t - lastFetch in 0 until INTERVAL_MS) return
        lastFetch = t
        scope.launch { fetch() }
    }

    /** One fetch: a file that reads replaces the config and the cache; anything else changes nothing. */
    fun fetch(): Boolean {
        val text = runCatching { http(URL) }.getOrNull() ?: return false
        val cfg = RemoteConfig.parse(text) ?: return false
        real = cfg
        if (!previewing) _config.value = cfg
        rawText = text
        runCatching { cache?.writeText(text) }
        return true
    }

    /** For tests and the editor's preview. */
    fun setForTest(c: RemoteConfig) { _config.value = c; real = c }

    /** The published config (also while a draft is previewed). */
    private var real = RemoteConfig.EMPTY
    /** Whether this phone shows a draft instead of the published config (only for the profile extras). */
    @Volatile var previewing = false
        private set

    /** Shows [c] on this phone only, until called with null (then the published config is back). */
    fun preview(c: RemoteConfig?) {
        previewing = c != null
        _config.value = c ?: real
    }

    private fun get(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 15_000
            setRequestProperty("User-Agent", "Spellcast")
            useCaches = false
        }
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText().take(512 * 1024) }
        } finally { c.disconnect() }
    }

    // ---------------------------------------------------------------- what is on now

    fun messages(t: Long = clock(), c: RemoteConfig = now): List<RemoteMessage> = c.messages.filter { it.window.contains(t) }
    fun events(t: Long = clock(), c: RemoteConfig = now): List<RemoteEvent> = c.events.filter { it.window.contains(t) }
    private fun on(kind: EventKind, t: Long = clock()) = events(t).firstOrNull { it.kind == kind }

    /** Level points are doubled during a double-XP event. */
    fun xpMultiplier(t: Long = clock()): Int = if (on(EventKind.DOUBLE_XP, t) != null) 2 else 1
    /** Gold coins from bosses are doubled during a double-coins event. */
    fun bossCoinMultiplier(t: Long = clock()): Int = if (on(EventKind.DOUBLE_COINS, t) != null) 2 else 1
    /** Percent off in the shops during a sale (0 when none). */
    fun salePct(t: Long = clock()): Int = on(EventKind.SHOP_SALE, t)?.salePct ?: 0
    fun sale(price: Int, t: Long = clock()): Int = if (salePct(t) == 0) price else (price * (100 - salePct(t)) / 100).coerceAtLeast(1)
    /** Whether any event is on now (event gifts can be claimed while one is). */
    fun eventOpen(t: Long = clock()): Boolean = events(t).isNotEmpty()
    fun featuredBoss(t: Long = clock()): Boss? = on(EventKind.FEATURED_BOSS, t)?.boss
    fun weekly(t: Long = clock(), c: RemoteConfig = now): WeeklyChallenge? = c.weekly?.takeIf { it.window.contains(t) }
    val balance: RemoteBalance get() = now.balance

    /** The skin of the week the config picks (a skin's name or number), if any. */
    fun featuredSkinId(): Int? = now.featuredSkin?.let { s -> s.toIntOrNull() ?: com.spellcast.duel.game.Skin.entries.firstOrNull { it.name.equals(s, ignoreCase = true) }?.id }

    /** Whether this build is older than the one the config asks for. */
    fun updateRequired(versionCode: Int): Boolean = now.minVersion > versionCode

    // ---------------------------------------------------------------- content

    private val content: RemoteContent get() = now.content
    fun feature(f: Feature): Boolean = content.featureOn(f)
    /** The maintenance note on now, if any. */
    fun maintenance(t: Long = clock()): Maintenance? = content.maintenance?.takeIf { it.window.contains(t) }
    /** Whether games with other phones are closed right now (a switch or maintenance). */
    fun onlineBlocked(t: Long = clock()): Boolean = !feature(Feature.ONLINE) || maintenance(t)?.blockOnline == true
    fun season(t: Long = clock()): Season? = content.themes.firstOrNull { it.window.contains(t) }?.season
    fun bosses(t: Long = clock(), c: RemoteConfig = now): List<CustomBoss> = c.content.bosses.filter { it.window.contains(t) }
    fun boss(id: String): CustomBoss? = now.content.bosses.firstOrNull { it.id == id }
    fun arenas(t: Long = clock()): List<ArenaLook> = content.arenas.filter { it.window.contains(t) }
    fun arena(id: String?): ArenaLook? = id?.let { i -> arenas().firstOrNull { it.id == i } }
    fun looks(t: Long = clock(), c: RemoteConfig = now): List<EventLook> = c.content.looks.filter { it.window.contains(t) }
    fun achievements(t: Long = clock(), c: RemoteConfig = now): List<RemoteAchievement> = c.content.achievements.filter { it.window.contains(t) }

    // ---------------------------------------------------------------- gift codes

    /** A code as typed, made comparable: capitals, no spaces or dashes. */
    fun normalize(code: String): String = code.uppercase().filter { it.isLetterOrDigit() }.take(40)

    fun giftHash(salt: String, code: String): String {
        val spec = PBEKeySpec(normalize(code).toCharArray(), hex(salt), GIFT_ROUNDS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
    }

    /** The gift that [code] opens, if any (slow on purpose: call off the main thread). */
    fun findGift(code: String): GiftCode? {
        val n = normalize(code)
        if (n.length < 4) return null
        return now.gifts.firstOrNull { g -> MessageDigest.isEqual(hex(giftHash(g.salt, n)), hex(g.hash)) }
    }

    fun hex(s: String): ByteArray = ByteArray(s.length / 2) { i -> s.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
