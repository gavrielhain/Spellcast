package com.spellcast.duel.game

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/** Who stands on each side of a watched or practice fight. */
enum class WatchKind { SANDBOX, AI_VS_AI, BOSS }

/** The set-up of a watched fight: [boss] for SANDBOX / BOSS (null = an AI wizard or the dummy). */
data class WatchSetup(
    val kind: WatchKind,
    val boss: Boss? = null,
    val a: Difficulty = Difficulty.MEDIUM,
    val b: Difficulty = Difficulty.MEDIUM,
    val seed: Int = 1,
    /** SANDBOX: the opponent does nothing. */
    val still: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().put("kind", kind.name).put("a", a.name).put("b", b.name).put("seed", seed).put("still", still)
        .apply { boss?.let { put("boss", it.name) } }

    companion object {
        fun fromJson(o: JSONObject): WatchSetup? = runCatching {
            WatchSetup(
                WatchKind.valueOf(o.getString("kind")),
                o.optString("boss").takeIf { it.isNotEmpty() }?.let { Boss.valueOf(it) },
                Difficulty.valueOf(o.optString("a", "MEDIUM")), Difficulty.valueOf(o.optString("b", "MEDIUM")),
                o.optInt("seed", 1), o.optBoolean("still"),
            )
        }.getOrNull()
    }
}

/** One cast of a recording: when, who, what (and the other hand's spell for a dual cast). */
data class Rec(val t: Float, val side: Side, val spell: Spell, val partner: Spell? = null, val lane: Float = 0f)

/** A recorded fight: its set-up (with the random seed) and every cast in time order. */
data class Recording(val setup: WatchSetup, val casts: List<Rec>, val seconds: Float, val winner: Side?) {
    fun toJson(): String = JSONObject().put("setup", setup.toJson()).put("seconds", seconds.toDouble())
        .put("winner", winner?.name ?: "")
        .put("casts", JSONArray().apply {
            for (c in casts) put(JSONArray().put((c.t * 100).toInt()).put(c.side.ordinal).put(c.spell.name).put(c.partner?.name ?: "").put((c.lane * 100).toInt()))
        }).toString()

    companion object {
        const val MAX_CASTS = 4000

        fun fromJson(text: String): Recording? = runCatching {
            val o = JSONObject(text)
            val setup = WatchSetup.fromJson(o.getJSONObject("setup")) ?: return null
            val a = o.getJSONArray("casts")
            val casts = (0 until minOf(a.length(), MAX_CASTS)).mapNotNull { i ->
                val r = a.optJSONArray(i) ?: return@mapNotNull null
                val spell = Spell.entries.firstOrNull { it.name == r.optString(2) } ?: return@mapNotNull null
                Rec(
                    r.optInt(0) / 100f, if (r.optInt(1) == 0) Side.ME else Side.FOE, spell,
                    Spell.entries.firstOrNull { it.name == r.optString(3) }, (r.optInt(4) / 100f).coerceIn(-2f, 2f),
                )
            }.sortedBy { it.t }
            Recording(setup, casts, o.optDouble("seconds", 0.0).toFloat(), o.optString("winner").takeIf { it.isNotEmpty() }?.let { Side.valueOf(it) })
        }.getOrNull()
    }
}

/** The last few recordings (kept while the app runs). */
object Replays {
    private const val KEEP = 6
    private val list = ArrayList<Recording>()
    val all: List<Recording> get() = synchronized(list) { list.toList() }
    fun add(r: Recording) = synchronized(list) { list.add(0, r); while (list.size > KEEP) list.removeAt(list.size - 1) }
    fun clear() = synchronized(list) { list.clear() }
}

/**
 * Runs a watched or practice fight: the brains of both sides (the player's side only for AI vs
 * AI), "stands still", recording every cast and playing a recording back. It goes in the scene's
 * brain slot, so it runs once per frame after the engine, before the scene reads the events.
 */
class WatchBrain(
    private val engine: DuelEngine,
    val setup: WatchSetup,
    private val foe: FoeBrain?,
    private val mine: FoeBrain?,
    private val replay: Recording? = null,
    var recording: Boolean = false,
) : FoeBrain {
    override var onLine: ((String) -> Unit)?
        get() = foe?.onLine
        set(v) { foe?.onLine = v }
    override val debugLine: String get() = foe?.debugLine ?: ""
    override val asBoss: BossBrain? get() = foe as? BossBrain
    var still = setup.still
    private val casts = ArrayList<Rec>()
    private var next = 0
    private var saved = false
    /** Casts played back so far (a replay) or recorded so far. */
    val count get() = if (replay != null) next else casts.size

    init {
        GameRandom.source = Random(setup.seed * 7919 + 1)
    }

    override fun say(m: AiLines.Moment, force: Boolean) { foe?.say(m, force) }

    override fun update(dt: Float) {
        if (replay != null) playBack(dt) else {
            if (!still) foe?.update(dt)
            mine?.update(dt)
        }
        if (recording && replay == null) for (e in engine.events) if (e is GameEvent.Cast && casts.size < Recording.MAX_CASTS) {
            casts.add(Rec(engine.time, e.side, e.spell, e.partner, e.projectile?.lane ?: 0f))
        }
        if (!saved && engine.phase.value == Phase.OVER) {
            saved = true
            if (recording && replay == null && casts.isNotEmpty()) Replays.add(recordingNow())
        }
    }

    /** Leaving the screen: the game's dice go back to their usual source. */
    fun close() { GameRandom.source = Random.Default }

    fun recordingNow() = Recording(setup, casts.toList(), engine.time, engine.winner.value)

    /** Each recorded cast again at its time: the player's side as the player, the other as the opponent. */
    private fun playBack(dt: Float) {
        val r = replay ?: return
        // A boss keeps its own brain (its attacks are not casts); a wizard opponent is played back.
        if (setup.boss != null && !still) foe?.update(dt)
        while (next < r.casts.size && r.casts[next].t <= engine.time) {
            val c = r.casts[next++]
            if (engine.phase.value != Phase.FIGHT) continue
            val k = c.partner
            when {
                c.side == Side.ME && k != null -> engine.castDualLocal(c.spell, k, true, true, c.lane)
                c.side == Side.ME -> engine.castLocal(c.spell, true, lane = c.lane)
                setup.boss != null -> Unit
                k != null -> engine.castFoeDual(c.spell, k)
                else -> engine.castFoe(c.spell)
            }
        }
    }
}

/** Quick fights without a screen, for the watch pages. */
object WatchSim {
    data class Tally(val aWins: Int, val bWins: Int, val draws: Int, val avgSeconds: Float)
    data class BossLine(val boss: Boss, val winPct: Int, val avgSeconds: Float, val avgLeftPct: Int)

    private fun duel(a: Difficulty, b: Difficulty): DuelEngine =
        DuelEngine(Wizard(a.wizardName, a.robe, a.glow, a.level), Wizard(b.wizardName, b.robe, b.glow, b.level))

    /** One AI against another; the winner's side (null = time ran out). */
    fun aiMatch(a: Difficulty, b: Difficulty, seed: Int): Pair<Side?, Float> {
        val before = GameRandom.source
        try {
            GameRandom.source = Random(seed * 7919 + 1)
            val engine = duel(a, b)
            val left = AiWizard(engine, a, Side.ME)
            val right = AiWizard(engine, b)
            var t = 0f
            var fight = 0f
            val dt = 1f / 30f
            while (engine.phase.value != Phase.OVER && t < 600f) {
                t += dt
                if (engine.phase.value == Phase.FIGHT) fight += dt
                engine.update(dt); left.update(dt); right.update(dt)
                engine.events.clear()
            }
            return engine.winner.value to fight
        } finally { GameRandom.source = before }
    }

    fun aiTally(a: Difficulty, b: Difficulty, rounds: Int): Tally {
        var aw = 0; var bw = 0; var d = 0; var secs = 0f
        for (i in 0 until rounds.coerceIn(1, 200)) {
            val (w, s) = aiMatch(a, b, 101 + i)
            when (w) { Side.ME -> aw++; Side.FOE -> bw++; null -> d++ }
            secs += s
        }
        return Tally(aw, bw, d, secs / rounds.coerceIn(1, 200))
    }

    /** The same simulated player against each boss, the same seeds: which is harder. */
    fun bossLine(boss: Boss, rounds: Int, skill: Float = 1f): BossLine {
        val n = rounds.coerceIn(1, 100)
        val r = (0 until n).map { BalanceSim.fight(boss, 17 + it, skill) }
        return BossLine(boss, r.count { it.won } * 100 / n, r.map { it.seconds }.average().toFloat(), (r.map { it.bossLeft }.average() * 100).toInt())
    }
}
