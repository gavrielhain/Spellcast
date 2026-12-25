package com.spellcast.duel.diag

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * One switchable test tool: [on], and [shared] = it also applies in games with other phones
 * (the host applies it to this player, and other players then see the marker next to the name).
 */
data class Tool(val on: Boolean = false, val shared: Boolean = false)

/**
 * Settings of the profile extras (test tools). Kept in their own preferences file, apart from the
 * save, so turning them on or off never touches progress. Every value has a safe default.
 */
data class ToolCfg(
    /** Everything open (spells, worlds, bosses, modes, skins) without changing the real save. */
    val allOpen: Tool = Tool(),
    /** No HP is lost. */
    val noHpLoss: Tool = Tool(),
    /** Mana never runs out. */
    val freeMana: Tool = Tool(),
    /** Damage multiplier [damageK] (0.5..10). */
    val damage: Tool = Tool(),
    val damageK: Float = 2f,
    /** Cooldown multiplier [cooldownK] (0.1..1). */
    val cooldown: Tool = Tool(),
    val cooldownK: Float = 0.5f,
    /** FPS, hitboxes, boss state and phase, AI decisions, network numbers. */
    val overlay: Boolean = false,
    /** Single player speed (0.25..3). */
    val timeK: Float = 1f,
    /** No UI and frozen or slowed action, for screenshots. */
    val photo: Boolean = false,
    /** In photo mode: the action stands still. */
    val freeze: Boolean = false,
    /** Bosses stand still (AI off) to measure damage. */
    val dummy: Boolean = false,
    /** Days added to the date of the daily challenge and events. */
    val dayShift: Int = 0,
    /** Simulates a weak phone: lower frame rate and quality. */
    val lowEnd: Boolean = false,
    /** Survival starts at this wave (1 = normal). */
    val startWave: Int = 1,
    /** Remote settings preview: read the local draft instead of the published file. */
    val draftConfig: Boolean = false,
) {
    val anyOn: Boolean get() = allOpen.on || noHpLoss.on || freeMana.on || damage.on || cooldown.on ||
        overlay || timeK != 1f || photo || dummy || dayShift != 0 || lowEnd || startWave != 1

    /** Every tool off ("כבה הכל"); the values of the sliders are kept for next time. */
    fun allOff(): ToolCfg = copy(
        allOpen = Tool(), noHpLoss = Tool(), freeMana = Tool(), damage = Tool(), cooldown = Tool(),
        overlay = false, timeK = 1f, photo = false, freeze = false, dummy = false, dayShift = 0, lowEnd = false, startWave = 1,
    )

    fun toJson(): String = JSONObject().apply {
        fun put(k: String, t: Tool) = put(k, JSONObject().put("on", t.on).put("sh", t.shared))
        put("ao", allOpen); put("nh", noHpLoss); put("fm", freeMana); put("dm", damage); put("cd", cooldown)
        put("dk", damageK.toDouble()); put("ck", cooldownK.toDouble())
        put("ov", overlay); put("tk", timeK.toDouble()); put("ph", photo); put("fz", freeze); put("du", dummy)
        put("ds", dayShift); put("le", lowEnd); put("sw", startWave); put("dc", draftConfig)
    }.toString()

    companion object {
        fun fromJson(s: String?): ToolCfg {
            if (s.isNullOrBlank()) return ToolCfg()
            return try {
                val o = JSONObject(s)
                fun tool(k: String): Tool = o.optJSONObject(k)?.let { Tool(it.optBoolean("on"), it.optBoolean("sh")) } ?: Tool()
                ToolCfg(
                    allOpen = tool("ao"), noHpLoss = tool("nh"), freeMana = tool("fm"), damage = tool("dm"), cooldown = tool("cd"),
                    damageK = o.optDouble("dk", 2.0).toFloat().coerceIn(0.5f, 10f),
                    cooldownK = o.optDouble("ck", 0.5).toFloat().coerceIn(0.1f, 1f),
                    overlay = o.optBoolean("ov"),
                    timeK = o.optDouble("tk", 1.0).toFloat().coerceIn(0.25f, 3f),
                    photo = o.optBoolean("ph"), freeze = o.optBoolean("fz"), dummy = o.optBoolean("du"),
                    dayShift = o.optInt("ds", 0).coerceIn(-400, 400),
                    lowEnd = o.optBoolean("le"),
                    startWave = o.optInt("sw", 1).coerceIn(1, 500),
                    draftConfig = o.optBoolean("dc"),
                )
            } catch (_: Exception) {
                ToolCfg()
            }
        }
    }
}

/**
 * The profile extras: whether they are open on this device, their tool settings, and the
 * failed-attempt lock for the access code. Nothing here is part of the save.
 */
object Extras {
    private const val FILE = "ux_state"
    private const val K_ON = "u1"
    private const val K_FAILS = "u2"
    private const val K_LOCK = "u3"
    private const val K_CFG = "u4"
    private const val K_DRAFT = "u5"
    private const val K_BENCH = "u6"
    private const val K_BOOK = "u7"
    const val MAX_FAILS = 5
    const val LOCK_MS = 15 * 60_000L

    private var prefs: SharedPreferences? = null
    var gate: Gate = Gate.DEFAULT

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active
    private val _cfg = MutableStateFlow(ToolCfg())
    val cfg: StateFlow<ToolCfg> = _cfg

    /** The tools that apply now (all off while the extras are closed). */
    val live: ToolCfg get() = if (_active.value) _cfg.value else OFF
    private val OFF = ToolCfg()

    /** For the clock: tests replace it. */
    var now: () -> Long = { System.currentTimeMillis() }

    fun init(context: Context) {
        ErrorLog.install(context)
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        _active.value = p.getBoolean(K_ON, false)
        _cfg.value = ToolCfg.fromJson(p.getString(K_CFG, null))
        _draft.value = p.getString(K_DRAFT, null)
        Bench.load(p.getString(K_BENCH, null))
        GiftBook.load(p.getString(K_BOOK, null))
    }

    private val _draft = MutableStateFlow<String?>(null)
    /**
     * The shared config being prepared on this phone (every creator writes into it); null until
     * the first change, then it starts from the published file.
     */
    val draft: StateFlow<String?> = _draft

    fun setDraft(json: String?) {
        _draft.value = json
        prefs?.edit()?.apply { if (json == null) remove(K_DRAFT) else putString(K_DRAFT, json) }?.apply()
    }

    /** Keeps the bench settings ([Bench]). */
    internal fun saveBench(json: String) { prefs?.edit()?.putString(K_BENCH, json)?.apply() }

    /** Keeps the codes made here ([GiftBook]). */
    internal fun saveBook(json: String) { prefs?.edit()?.putString(K_BOOK, json)?.apply() }

    /** For tests: forget everything. */
    fun resetForTest(context: Context) {
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().commit()
        prefs = null
        _active.value = false
        _cfg.value = ToolCfg()
        init(context)
    }

    /** Whether [name] is the one that shows the code field. */
    fun nameOpens(name: String): Boolean = gate.nameMatches(name)

    /** Milliseconds until the code field opens again (0 = open). */
    fun lockedFor(): Long {
        val until = prefs?.getLong(K_LOCK, 0L) ?: 0L
        return (until - now()).coerceAtLeast(0L)
    }

    enum class Result { OPENED, WRONG, LOCKED }

    /** Checks [code] (slow: call it off the main thread). Five wrong codes lock the field for a while. */
    fun tryCode(code: String): Result {
        val p = prefs ?: return Result.WRONG
        if (lockedFor() > 0) return Result.LOCKED
        if (gate.codeMatches(code)) {
            p.edit().putBoolean(K_ON, true).putInt(K_FAILS, 0).putLong(K_LOCK, 0L).apply()
            _active.value = true
            return Result.OPENED
        }
        return failed()
    }

    /** Counts a wrong code; enough of them lock the fields for a while. */
    internal fun failed(): Result {
        val p = prefs ?: return Result.WRONG
        val fails = p.getInt(K_FAILS, 0) + 1
        if (fails >= MAX_FAILS) {
            p.edit().putInt(K_FAILS, 0).putLong(K_LOCK, now() + LOCK_MS).apply()
            return Result.LOCKED
        }
        p.edit().putInt(K_FAILS, fails).apply()
        return Result.WRONG
    }

    /** Wrong codes left before the lock. */
    fun triesLeft(): Int = MAX_FAILS - (prefs?.getInt(K_FAILS, 0) ?: 0)

    /**
     * The test settings for this player's wizard: in single player every tool that is on; in a
     * game with other phones ([multiplayer]) only the tools also marked "with friends".
     */
    fun tweakFor(multiplayer: Boolean): com.spellcast.duel.game.Tweak {
        val c = live
        fun on(t: Tool) = t.on && (!multiplayer || t.shared)
        return com.spellcast.duel.game.Tweak(
            noHpLoss = on(c.noHpLoss),
            freeMana = on(c.freeMana),
            damageK = if (on(c.damage)) c.damageK else 1f,
            cooldownK = if (on(c.cooldown)) c.cooldownK else 1f,
        )
    }

    /** What another phone learns from this one's handshake: the crown, and the tools shared with friends. */
    data class Peer(val badge: Boolean, val tweak: com.spellcast.duel.game.Tweak) {
        companion object {
            val NONE = Peer(false, com.spellcast.duel.game.Tweak.NONE)
        }
    }

    /**
     * The part of the handshake's extras field for this phone: empty while closed; otherwise the
     * crown flag and every tool marked "with friends" ("x" flags, "m" damage ×100, "n" cooldown ×100).
     * Older versions skip letters they don't know.
     */
    fun wire(): String {
        if (!_active.value) return ""
        val c = _cfg.value
        val t = tweakFor(multiplayer = true)
        var flags = 1
        if (t.noHpLoss) flags = flags or 2
        if (t.freeMana) flags = flags or 4
        if (c.damage.on && c.damage.shared) flags = flags or 8
        if (c.cooldown.on && c.cooldown.shared) flags = flags or 16
        if (c.allOpen.on && c.allOpen.shared) flags = flags or 32
        return ";x$flags;m${(t.damageK * 100).roundToInt()};n${(t.cooldownK * 100).roundToInt()}"
    }

    /** Reads [wire] from another phone's extras field (absent or malformed: no crown, no tools). */
    fun peer(extras: String?): Peer {
        if (extras.isNullOrBlank()) return Peer.NONE
        var flags = 0; var dm = 100; var cd = 100
        for (part in extras.split(';')) {
            if (part.length < 2) continue
            val v = part.substring(1).toIntOrNull() ?: continue
            when (part[0]) { 'x' -> flags = v; 'm' -> dm = v; 'n' -> cd = v }
        }
        if (flags and 1 == 0) return Peer.NONE
        return Peer(
            badge = true,
            tweak = com.spellcast.duel.game.Tweak(
                noHpLoss = flags and 2 != 0,
                freeMana = flags and 4 != 0,
                damageK = if (flags and 8 != 0) (dm / 100f).coerceIn(0.5f, 10f) else 1f,
                cooldownK = if (flags and 16 != 0) (cd / 100f).coerceIn(0.1f, 1f) else 1f,
            ),
        )
    }

    /** Whether "unlock everything" also counts in games with friends (else they see the real save). */
    val openWithFriends: Boolean get() = live.allOpen.on && live.allOpen.shared

    /** Today's epoch day as the daily challenge, the shop and events see it (the date tool shifts it). */
    fun today(): Long = java.time.LocalDate.now().toEpochDay() + live.dayShift

    fun update(f: (ToolCfg) -> ToolCfg) {
        val c = f(_cfg.value)
        _cfg.value = c
        prefs?.edit()?.putString(K_CFG, c.toJson())?.apply()
    }

    /** Back to a normal player: every tool off and the extras closed (the code opens them again). */
    fun close() {
        update { it.allOff() }
        com.spellcast.duel.remote.Remote.preview(null)
        Bench.reset()
        SignKey.forget()
        _active.value = false
        prefs?.edit()?.putBoolean(K_ON, false)?.apply()
    }
}
