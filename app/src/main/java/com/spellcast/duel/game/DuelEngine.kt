package com.spellcast.duel.game

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class Side {
    ME, FOE;
    val other: Side get() = if (this == ME) FOE else ME
}

enum class Outcome { HIT, BLOCK, PIERCE, REFLECT, MISS }

/** Special projectile kinds (bosses and combos). They change visuals and a few rules. */
enum class ShotKind {
    NORMAL, BIG_STRIKE, SKULL, BREATH, DIVE,
    /** Boss attacks from later chapters. */
    DAGGER, BAT, SHADOW,
    BOULDER, AVALANCHE, FANG, FROST_ORB, TENTACLE, SAND, STINGER, SUNBEAM,
    LAVA, TWIN, EYE, SCYTHE, CHAOS,
    /** Combo projectiles. */
    TORNADO, PHOENIX, SHOWER, BLACK_HOLE, LEGENDARY;

    /** Kept when the projectile is reflected (boss attacks turn into plain spells). */
    val keepsOnReflect: Boolean get() = this == TORNADO || this == PHOENIX || this == SHOWER || this == BLACK_HOLE
}

/** A shield made by a combo hurts whoever hits it. */
enum class ShieldMod { NONE, FLAME, STATIC, FROST }

/** Boss-specific rules (campaign only). */
interface BossRules {
    /** Return [Outcome.REFLECT] or [Outcome.MISS] to override normal resolution, or null. */
    fun onPlayerHit(p: Projectile): Outcome?
    /** The damage the boss really takes from the player's [p] (after shields). */
    fun damageToBoss(p: Projectile, damage: Float): Float = damage
    /** A boss projectile reached the player: [outcome] and the [damage] taken. */
    fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) {}
    /** The player cast [spell] ([p] = its projectile, [combo] = the named combo it made). */
    fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {}
    /** The boss's HP reached 0: return true to keep fighting (revives, phases, twins). */
    fun preventKnockout(): Boolean = false
}

enum class Phase { COUNTDOWN, FIGHT, KO, OVER }

enum class CastFail { NO_MANA, COOLDOWN, LOCKED, NOT_NOW, DUAL_COOLDOWN, DUAL_METEOR, STUNNED, SEALED }

/** Why a combo didn't happen although the two (or three) spells were cast in time. */
enum class ComboFail { NO_MANA, COOLDOWN, REPEAT }

/** One-off combo / status moments the scene shows. */
enum class Fx { STUN, FREEZE, BURN, CLEANSE, DRAIN_BROKEN, SWALLOWED, DESTROYED, CHAIN_HIT, STARFALL, REBIRTH, ICE_AGE, BLIZZARD, BLACK_HOLE_BOOM, POISON }

/** What an over-time tick came from (for its visuals). */
enum class TickKind { FIRESTORM, BURN, PLASMA, POISON, SANCTUARY, DIVINE, DRAIN, BOSS }

class Wizard(var name: String, var robe: Int, var glow: Int, var level: Int) {
    /** Bosses have more HP than the usual 100. */
    var maxHp = DuelEngine.MAX_HP
    var hp = DuelEngine.MAX_HP
    var maxMana = DuelEngine.MAX_MANA
    var mana = DuelEngine.START_MANA
    /** Mana regenerated per second (bosses have a boosted pool). */
    var manaRegen = DuelEngine.MANA_REGEN
    /** Remaining seconds of an active shield / vortex / ice slow. */
    var shield = 0f
    var vortex = 0f
    var slow = 0f
    val cooldowns = FloatArray(Spell.entries.size)
    var lastSpell: Spell? = null
    var lastCastAt = -100f
    /** The spell before [lastSpell] (for triple combos). */
    var prevSpell: Spell? = null
    var prevCastAt = -100f
    var hitFlash = 0f
    /** Spell currently being "drawn" (AI telegraph), with progress 0..1. */
    var drawing: Spell? = null
    var drawProgress = 0f
    /** Delayed HP shown by the "ghost" damage bar. */
    var ghostHp = DuelEngine.MAX_HP

    // Combo states.
    /** Seconds this wizard's view is covered by a steam cloud. */
    var steam = 0f
    /** Fire raining on this wizard: seconds left, damage per second, time to the next tick. */
    var firestorm = 0f
    var firestormDps = 0f
    var firestormTick = 0f
    /** Sanctuary heal over time on this wizard. */
    var sanctuary = 0f
    var sanctuaryHps = 0f
    var sanctuaryTick = 0f
    /** Mirror wall: reflections left and seconds it lasts. */
    var mirrorCharges = 0
    var mirrorTime = 0f
    /** Shared cooldown after a dual cast. */
    var dualCooldown = 0f
    var shieldMod = ShieldMod.NONE

    // Negative effects (Frozen Heart removes all of them).
    var burn = 0f
    var burnDps = 0f
    var burnTick = 0f
    /** Plasma: like burn, but from Plasma Storm (shields don't matter for either). */
    var plasma = 0f
    var plasmaDps = 0f
    var plasmaTick = 0f
    /** Poison drains HP until the wizard heals. */
    var poison = 0f
    /** A spell frozen by a boss (can't be cast) and the seconds left. */
    var sealedSpell: Spell? = null
    var sealed = 0f
    var poisonDps = 0f
    var poisonTick = 0f
    /** Can't cast while stunned or frozen. */
    var stun = 0f
    var frozen = 0f

    // Positive effects.
    var invulnerable = 0f
    var divine = 0f
    var divineTick = 0f
    var adrenaline = 0f
    /** Life Drain beam from this wizard to the other one. */
    var drain = 0f
    var drainTick = 0f

    /** Seconds until each combo can be used again. */
    val comboCooldowns = FloatArray(Combo.entries.size)
    /** Triples already used this duel (once each). */
    val usedTriples = HashSet<Combo>()
    /** The last named combo used (Fortress / Divine Protection can't follow each other). */
    var lastNamed: Combo? = null

    val canCast: Boolean get() = stun <= 0f && frozen <= 0f
    /** True if [s] can't be cast because a boss froze it. */
    fun isSealed(s: Spell) = sealed > 0f && sealedSpell == s

    fun reset() {
        hp = maxHp; ghostHp = hp; mana = min(DuelEngine.START_MANA, maxMana)
        shield = 0f; vortex = 0f; slow = 0f
        cooldowns.fill(0f); lastSpell = null; lastCastAt = -100f; prevSpell = null; prevCastAt = -100f
        hitFlash = 0f; drawing = null; drawProgress = 0f
        steam = 0f; firestorm = 0f; firestormDps = 0f; firestormTick = 0f
        sanctuary = 0f; sanctuaryHps = 0f; sanctuaryTick = 0f
        mirrorCharges = 0; mirrorTime = 0f; dualCooldown = 0f; shieldMod = ShieldMod.NONE
        burn = 0f; burnDps = 0f; burnTick = 0f; plasma = 0f; plasmaDps = 0f; plasmaTick = 0f
        poison = 0f; poisonDps = 0f; poisonTick = 0f; stun = 0f; frozen = 0f
        sealedSpell = null; sealed = 0f
        invulnerable = 0f; divine = 0f; divineTick = 0f; adrenaline = 0f; drain = 0f; drainTick = 0f
        comboCooldowns.fill(0f); usedTriples.clear(); lastNamed = null
    }

    /** Removes every negative effect (Frozen Heart). Returns true if there was any. */
    fun cleanse(): Boolean {
        val any = burn > 0f || plasma > 0f || poison > 0f || stun > 0f || frozen > 0f || slow > 0f || steam > 0f || firestorm > 0f || sealed > 0f
        burn = 0f; plasma = 0f; poison = 0f; stun = 0f; frozen = 0f; slow = 0f; steam = 0f; firestorm = 0f
        sealed = 0f; sealedSpell = null
        return any
    }
}

class Projectile(
    val id: Int,
    val spell: Spell,
    val from: Side,
    val power: Float,
    val duration: Float,
    val curve: Float,
    val reflected: Boolean,
    /** Damage before [power] is applied. */
    val baseDamage: Float = spell.damage,
    /** Named combo carried by this projectile (Shatter, Thunder Star, Comet, legendary...). */
    var combo: Combo? = null,
    /** Strength of the carried combo (1 = normal). */
    var comboK: Float = 1f,
    /** Second projectile spell merged into this one by a dual cast. */
    val partner: Spell? = null,
    /** Created by a dual cast (bigger, stronger). */
    val dual: Boolean = false,
    val kind: ShotKind = ShotKind.NORMAL,
    /** For a player's spell aimed at a boss skull: the skull's projectile id. */
    val targetId: Int = -1,
) {
    /** True if this projectile is, or carries, [s]. */
    fun has(s: Spell) = spell == s || partner == s

    fun reflectedCopy(newId: Int, duration: Float) = Projectile(
        newId, spell, target, power, duration, -curve, reflected = true,
        baseDamage = baseDamage, combo = combo, comboK = comboK, partner = partner, dual = dual,
        kind = if (kind.keepsOnReflect) kind else ShotKind.NORMAL,
    ).also { it.lane = lane }

    var t = 0f
    /**
     * Horizontal lane at the boss's end (0 = center, -1/1 = left/right copies). Player spells
     * aimed at a boss copy and attacks thrown by a copy use it.
     */
    var lane = 0f
    /** Lane drift per second (wind pushing the player's spells sideways). */
    var drift = 0f
    /** Frozen in mid-air by Ice Age: seconds left. */
    var frozenFor = 0f
    /** Slowed to half speed by Blizzard: seconds left. */
    var slowFor = 0f
    /** Waiting for the remote peer to tell us how the impact went (network duels). */
    var awaiting = false
    var awaitTime = 0f
    val target: Side get() = from.other
    val progress: Float get() = min(1f, t / duration)
    /** Weak projectiles can be destroyed by a Fire Tornado. */
    val weak: Boolean get() = (kind == ShotKind.NORMAL || kind == ShotKind.SKULL || kind == ShotKind.DAGGER || kind == ShotKind.BAT || kind == ShotKind.FANG || kind == ShotKind.SAND) && spell != Spell.METEOR
}

/** Everything the scene needs to react to (visuals, sound, haptics, stats). */
sealed class GameEvent {
    /** [named] = a named combo (pair or triple); [combo] is no longer used (old generic combo). */
    class Cast(
        val side: Side, val spell: Spell, val combo: Boolean, val projectile: Projectile?,
        val named: Combo? = null, val comboK: Float = 1f,
        /** Non-null for a dual cast: the spell drawn by the other hand. */
        val partner: Spell? = null,
    ) : GameEvent()
    class Impact(
        val p: Projectile, val target: Side, val outcome: Outcome, val damage: Float, val reflection: Projectile?,
        val shatter: Boolean = false,
    ) : GameEvent()
    /** Damage or healing over time. */
    class Tick(val side: Side, val amount: Float, val heal: Boolean, val kind: TickKind = if (heal) TickKind.SANCTUARY else TickKind.FIRESTORM) : GameEvent()
    class Healed(val side: Side, val amount: Float) : GameEvent()
    class Rejected(val spell: Spell, val reason: CastFail) : GameEvent()
    /** The local player's spells would have made [combo] but it couldn't happen. */
    class ComboFailed(val combo: Combo, val reason: ComboFail) : GameEvent()
    /** A combo or status moment on [side] (e.g. stunned, cleansed, a shot swallowed). */
    class Effect(val fx: Fx, val side: Side, val amount: Float = 0f, val p: Projectile? = null) : GameEvent()
    class Countdown(val n: Int) : GameEvent()
    object Fight : GameEvent()
    class Knockout(val loser: Side) : GameEvent()
    /** The player's spell destroyed a boss skull in mid-air. */
    class SkullSmashed(val skull: Projectile, val by: Projectile) : GameEvent()
}

/** Network hooks (null in single player). */
interface DuelNet {
    val isHost: Boolean
    /** [comboCode] = [Combo.NONE] or a named [Combo.code]; [partner] is set for a dual cast. */
    fun sendCast(projId: Int, spell: Spell, partner: Spell?, comboCode: Int)
    fun sendImpact(projId: Int, outcome: Outcome, damage: Float, newProjId: Int)
    fun sendHp(hostHp: Float, guestHp: Float)
    fun sendGameOver(hostWon: Boolean)
}

/**
 * Duel rules. Runs on the main thread, ticked by the scene.
 *
 * Authority: in single player this engine decides everything. In a network duel the host is
 * authoritative for HP and the outcome, and validates the guest's combos (mana, cooldowns,
 * once-per-duel triples). Each defender decides how a projectile hitting them resolves (it
 * knows its own shield timing exactly) and reports it; the host applies HP and broadcasts
 * hpSync and game over.
 */
class DuelEngine(val me: Wizard, val foe: Wizard, val net: DuelNet? = null) {
    val projectiles = ArrayList<Projectile>()
    val events = ArrayList<GameEvent>()
    var time = 0f
        private set
    var paused = false

    private val _phase = MutableStateFlow(Phase.COUNTDOWN)
    val phase: StateFlow<Phase> = _phase
    private val _winner = MutableStateFlow<Side?>(null)
    val winner: StateFlow<Side?> = _winner

    private var countdown = COUNTDOWN_SECONDS
    private var lastCountdownShown = -1
    private var koTimer = 0f
    /** Seconds of the knockout moment before the results (longer for the last boss's cinematic). */
    var koSeconds = KO_SECONDS
    private var hpSyncTimer = 0f
    private var nextId = if (net != null && !net.isHost) 1 else 0

    private class Scheduled(var t: Float, val action: () -> Unit)
    private val scheduled = ArrayList<Scheduled>()

    /** Boss rules (campaign only). */
    var rules: BossRules? = null

    /** True when this engine decides HP and the winner. */
    val authoritative: Boolean get() = net == null || net.isHost

    fun wizard(side: Side) = if (side == Side.ME) me else foe

    fun restart() {
        me.reset(); foe.reset()
        projectiles.clear()
        events.clear()
        scheduled.clear()
        countdown = COUNTDOWN_SECONDS
        lastCountdownShown = -1
        koTimer = 0f
        _winner.value = null
        _phase.value = Phase.COUNTDOWN
    }

    fun incoming(side: Side): List<Projectile> = projectiles.filter { it.target == side && !it.awaiting }

    /** Runs [action] after [delay] seconds of fight time (cleared on restart). */
    fun schedule(delay: Float, action: () -> Unit) { scheduled.add(Scheduled(delay, action)) }

    // ------------------------------------------------------------------
    // Casting
    // ------------------------------------------------------------------

    /**
     * The local player casts. Returns null on success or the reason it failed.
     * [targetId] aims a projectile spell at a boss skull instead of the boss.
     */
    fun castLocal(spell: Spell, unlocked: Boolean, targetId: Int = -1, lane: Float = 0f): CastFail? {
        val fail = check(me, spell, unlocked)
        if (fail != null) {
            events.add(GameEvent.Rejected(spell, fail))
            return fail
        }
        val id = newId()
        val code = performCast(Side.ME, spell, id, elapsed = 0f, targetId = targetId, lane = lane)
        net?.sendCast(id, spell, null, code)
        return null
    }

    /** Why a dual cast of [a] + [b] cannot happen now, or null if it can. Records nothing. */
    fun dualFailure(a: Spell, b: Spell, unlockedA: Boolean, unlockedB: Boolean): CastFail? {
        if (_phase.value != Phase.FIGHT || paused) return CastFail.NOT_NOW
        if (!me.canCast) return CastFail.STUNNED
        if (!unlockedA || !unlockedB) return CastFail.LOCKED
        if (me.isSealed(a) || me.isSealed(b)) return CastFail.SEALED
        if (a == Spell.METEOR || b == Spell.METEOR) return CastFail.DUAL_METEOR
        if (me.dualCooldown > 0f) return CastFail.DUAL_COOLDOWN
        if (me.cooldowns[a.id] > 0f || me.cooldowns[b.id] > 0f) return CastFail.COOLDOWN
        if (me.mana < a.manaCost + b.manaCost) return CastFail.NO_MANA
        return null
    }

    /**
     * The local player casts two spells at once (one per hand). Both merge into one stronger
     * spell; a combo pair triggers 30% stronger (for 5 more mana). Returns null on success.
     */
    fun castDualLocal(a: Spell, b: Spell, unlockedA: Boolean, unlockedB: Boolean, lane: Float = 0f): CastFail? {
        val fail = dualFailure(a, b, unlockedA, unlockedB)
        if (fail != null) return fail
        val id = newId()
        val code = performDual(Side.ME, a, b, id, elapsed = 0f, lane = lane)
        net?.sendCast(id, a, b, code)
        return null
    }

    /** The AI opponent casts (single player). */
    fun castFoe(spell: Spell): Boolean {
        if (check(foe, spell, true) != null) return false
        performCast(Side.FOE, spell, newId(), elapsed = 0f)
        return true
    }

    /** The AI opponent dual casts (single player). */
    fun castFoeDual(a: Spell, b: Spell): Boolean {
        if (_phase.value != Phase.FIGHT || paused || !foe.canCast) return false
        if (a == Spell.METEOR || b == Spell.METEOR || foe.dualCooldown > 0f) return false
        if (foe.cooldowns[a.id] > 0f || foe.cooldowns[b.id] > 0f || foe.mana < a.manaCost + b.manaCost) return false
        performDual(Side.FOE, a, b, newId(), elapsed = 0f)
        return true
    }

    /** A cast message from the remote peer. [elapsed] = estimated seconds since it was cast. */
    fun remoteCast(projId: Int, spell: Spell, partner: Spell?, comboCode: Int, elapsed: Float) {
        if (_phase.value == Phase.KO || _phase.value == Phase.OVER) return
        if (partner != null) {
            foe.mana = max(0f, foe.mana - spell.manaCost - partner.manaCost)
            performDual(Side.FOE, spell, partner, projId, elapsed, forcedCode = comboCode)
            return
        }
        foe.mana = max(0f, foe.mana - spell.manaCost)
        performCast(Side.FOE, spell, projId, elapsed, forcedCode = comboCode)
    }

    private fun check(w: Wizard, spell: Spell, unlocked: Boolean): CastFail? {
        if (_phase.value != Phase.FIGHT || paused) return CastFail.NOT_NOW
        if (!w.canCast) return CastFail.STUNNED
        if (!unlocked) return CastFail.LOCKED
        if (w.isSealed(spell)) return CastFail.SEALED
        if (w.cooldowns[spell.id] > 0f) return CastFail.COOLDOWN
        if (w.mana < spell.manaCost) return CastFail.NO_MANA
        return null
    }

    /**
     * The combo the caster's recent spells make with [spell] (and [second] for a dual cast), if
     * it's affordable and off cooldown. Also returns why the best candidate failed, if it did.
     * Call after the spells' own mana was paid.
     */
    private fun pickCombo(w: Wizard, spell: Spell, second: Spell?): Pair<Combo?, Pair<Combo, ComboFail>?> {
        val dual = second != null
        val candidates = ArrayList<Combo>(2)
        if (second != null) {
            val last = w.lastSpell
            if (last != null && time - w.lastCastAt <= Combo.TRIPLE_WINDOW) Combo.triple(last, spell, second)?.let { candidates.add(it) }
            Combo.of(spell, second)?.let { candidates.add(it) }
        } else {
            val last = w.lastSpell
            val prev = w.prevSpell
            if (last != null && prev != null && time - w.prevCastAt <= Combo.TRIPLE_WINDOW) {
                Combo.triple(prev, last, spell)?.let { candidates.add(it) }
            }
            if (last != null && time - w.lastCastAt <= Spell.COMBO_WINDOW) Combo.of(last, spell)?.let { candidates.add(it) }
        }
        var failure: Pair<Combo, ComboFail>? = null
        for (c in candidates) {
            if (c.isTriple && c in w.usedTriples) continue
            val reason = comboBlock(w, c, dual, tolerance = 0f)
            if (reason == null) return c to null
            if (failure == null) failure = c to reason
        }
        return null to failure
    }

    /** Why [c] can't be used by [w] now, or null. */
    private fun comboBlock(w: Wizard, c: Combo, dual: Boolean, tolerance: Float): ComboFail? {
        if (w.comboCooldowns[c.ordinal] > tolerance) return ComboFail.COOLDOWN
        if (c.noRepeat && w.lastNamed?.noRepeat == true) return ComboFail.REPEAT
        if (w.mana + tolerance * MANA_REGEN < c.extraMana(dual) * w.maxMana / MAX_MANA) return ComboFail.NO_MANA
        return null
    }

    /** Host-side check of a combo the guest says it made (the guest trusts the host). */
    private fun validateRemote(w: Wizard, c: Combo?, dual: Boolean): Combo? {
        if (c == null || !authoritative) return c
        if (c.isTriple && c in w.usedTriples) return null
        return if (comboBlock(w, c, dual, tolerance = 0.4f) == null) c else null
    }

    /** Pays for and records the use of [c]. */
    private fun commitCombo(w: Wizard, c: Combo, dual: Boolean) {
        w.mana = max(0f, w.mana - c.extraMana(dual) * w.maxMana / MAX_MANA)
        w.comboCooldowns[c.ordinal] = Combo.COOLDOWN
        if (c.isTriple) {
            w.usedTriples.add(c)
            // A triple ends the chain.
            w.prevSpell = null
        }
        w.lastNamed = c
    }

    /** Applies a cast and returns its combo code ([Combo.NONE] or a named code). */
    private fun performCast(side: Side, spell: Spell, id: Int, elapsed: Float, forcedCode: Int? = null, targetId: Int = -1, lane: Float = 0f): Int {
        val w = wizard(side)
        if (side == Side.ME || net == null) w.mana -= spell.manaCost
        val named: Combo? = if (forcedCode != null) {
            validateRemote(w, Combo.byCode(forcedCode), dual = false)
        } else {
            val (c, failure) = pickCombo(w, spell, null)
            if (c == null && failure != null && side == Side.ME) events.add(GameEvent.ComboFailed(failure.first, failure.second))
            c
        }
        if (named != null) commitCombo(w, named, dual = false)
        if (!(named?.isTriple ?: false)) { w.prevSpell = w.lastSpell; w.prevCastAt = w.lastCastAt }
        w.lastSpell = spell
        w.lastCastAt = time
        w.cooldowns[spell.id] = spell.cooldown * (if (w.adrenaline > 0f) Combo.ADRENALINE_COOLDOWN else 1f)
        w.drawing = null
        var projectile: Projectile? = null
        when (spell) {
            Spell.SHIELD -> { if (w.shield <= 0f) w.shieldMod = ShieldMod.NONE; w.shield = max(w.shield, Spell.SHIELD_DURATION) }
            Spell.VORTEX -> w.vortex = Spell.VORTEX_DURATION
            Spell.HEAL -> heal(side, Spell.HEAL_AMOUNT, combo = false)
            else -> {
                var duration = spell.travelTime
                if (named == Combo.SHATTER && spell == Spell.LIGHTNING) {
                    // The lightning waits for our ice spike to land first, so the target is frozen.
                    val ice = projectiles.filter { it.from == side && it.spell == Spell.ICE && !it.reflected }
                        .maxOfOrNull { it.duration - it.t }
                    if (ice != null) duration = max(duration, ice + 0.15f)
                }
                val aimed = targetId >= 0 && projectiles.any { it.id == targetId }
                val p = Projectile(
                    id, spell, side, 1f, if (aimed) SKULL_SHOT_TIME else duration,
                    (Random.nextFloat() - 0.5f) * 1.2f, reflected = false,
                    combo = if (named == Combo.SHATTER) named else null,
                    targetId = if (aimed) targetId else -1,
                )
                p.t = min(elapsed, duration * 0.5f)
                p.lane = lane
                projectiles.add(p)
                projectile = p
            }
        }
        if (named != null) applyCombo(side, named, 1f, id)
        events.add(GameEvent.Cast(side, spell, false, projectile, named, 1f))
        if (side == Side.ME) rules?.onPlayerCast(spell, projectile, named)
        return named?.code ?: Combo.NONE
    }

    /** A dual cast: self spells apply stronger, projectile spells merge into one big projectile. */
    private fun performDual(side: Side, a: Spell, b: Spell, id: Int, elapsed: Float, forcedCode: Int? = null, lane: Float = 0f): Int {
        val w = wizard(side)
        if (side == Side.ME || net == null) w.mana -= a.manaCost + b.manaCost
        val named: Combo? = if (forcedCode != null) {
            validateRemote(w, Combo.byCode(forcedCode), dual = true)
        } else {
            val (c, failure) = pickCombo(w, a, b)
            if (c == null && failure != null && side == Side.ME) events.add(GameEvent.ComboFailed(failure.first, failure.second))
            c
        }
        if (named != null) commitCombo(w, named, dual = true)
        w.prevSpell = a
        w.prevCastAt = time
        w.lastSpell = b
        w.lastCastAt = time
        if (named?.isTriple == true) w.prevSpell = null
        val cdK = if (w.adrenaline > 0f) Combo.ADRENALINE_COOLDOWN else 1f
        w.cooldowns[a.id] = a.cooldown * cdK
        w.cooldowns[b.id] = b.cooldown * cdK
        w.dualCooldown = DUAL_COOLDOWN
        w.drawing = null
        // The same self spell in both hands doubles it; mixed with something else it is 1.5x.
        val selfK = if (a == b) 2f else DUAL_SELF_K
        for (s in listOf(a, b).distinct()) when (s) {
            Spell.SHIELD -> { if (w.shield <= 0f) w.shieldMod = ShieldMod.NONE; w.shield = max(w.shield, Spell.SHIELD_DURATION * selfK) }
            Spell.VORTEX -> w.vortex = Spell.VORTEX_DURATION * selfK
            Spell.HEAL -> heal(side, Spell.HEAL_AMOUNT * selfK, combo = false)
            else -> Unit
        }
        val shots = listOf(a, b).filter { it.isProjectile }.sortedByDescending { it.damage }
        var projectile: Projectile? = null
        if (shots.isNotEmpty()) {
            val duration = shots.map { it.travelTime }.average().toFloat()
            val p = Projectile(
                id, shots[0], side, DUAL_MULTIPLIER, duration,
                (Random.nextFloat() - 0.5f) * 0.6f, reflected = false,
                baseDamage = shots.sumOf { it.damage.toDouble() }.toFloat(),
                combo = if (named == Combo.SHATTER) named else null,
                comboK = Combo.DUAL_K,
                partner = shots.getOrNull(1),
                dual = true,
            )
            p.t = min(elapsed, duration * 0.5f)
            p.lane = lane
            projectiles.add(p)
            projectile = p
        }
        if (named != null) applyCombo(side, named, Combo.DUAL_K, id)
        events.add(GameEvent.Cast(side, a, false, projectile, named, Combo.DUAL_K, partner = b))
        if (side == Side.ME) {
            rules?.onPlayerCast(a, projectile, named)
            if (b != a) rules?.onPlayerCast(b, projectile, null)
        }
        return named?.code ?: Combo.NONE
    }

    // ------------------------------------------------------------------
    // Bosses
    // ------------------------------------------------------------------

    /**
     * A boss attack. Bosses follow the mana rules with a bigger pool: [mana] is paid, and the
     * attack doesn't happen without it (null). No cooldowns: the boss brain paces itself.
     */
    fun bossCast(
        spell: Spell, damage: Float, travel: Float, kind: ShotKind = ShotKind.NORMAL,
        curve: Float = (Random.nextFloat() - 0.5f) * 1.2f, lane: Float = 0f, mana: Float = spell.manaCost,
    ): Projectile? {
        if (_phase.value != Phase.FIGHT || paused || !foe.canCast) return null
        if (foe.mana < mana) return null
        foe.mana -= mana
        foe.drawing = null
        val p = Projectile(newId(), spell, Side.FOE, 1f, travel, curve, reflected = false, baseDamage = damage, kind = kind)
        p.lane = lane
        projectiles.add(p)
        events.add(GameEvent.Cast(Side.FOE, spell, false, p))
        return p
    }

    /** The boss uses a self spell (shield / vortex), paying its mana. */
    fun bossDefend(spell: Spell) {
        if (_phase.value != Phase.FIGHT || paused || !foe.canCast) return
        if (foe.mana < spell.manaCost) return
        foe.mana -= spell.manaCost
        foe.drawing = null
        when (spell) {
            Spell.SHIELD -> foe.shield = Spell.SHIELD_DURATION
            Spell.VORTEX -> foe.vortex = Spell.VORTEX_DURATION
            else -> return
        }
        events.add(GameEvent.Cast(Side.FOE, spell, false, null))
    }

    /** Heals the local player outside a spell (Survival upgrades). */
    fun healPlayer(amount: Float) {
        if (_phase.value != Phase.FIGHT) return
        heal(Side.ME, amount, combo = false)
    }

    fun healFoe(amount: Float) {
        if (_phase.value != Phase.FIGHT) return
        foe.hp = min(foe.maxHp, foe.hp + amount)
        events.add(GameEvent.Healed(Side.FOE, amount))
    }

    /** Takes up to [amount] mana from [side] and returns how much was taken. */
    fun drainMana(side: Side, amount: Float): Float {
        val w = wizard(side)
        val taken = min(w.mana, amount)
        w.mana -= taken
        return taken
    }

    /** Damage over time from a boss mechanic (bats, burning ground...). */
    fun bossDot(side: Side, dmg: Float) {
        if (_phase.value != Phase.FIGHT) return
        dotDamage(side, dmg, TickKind.BOSS)
    }

    /** Direct damage to the boss outside a projectile (mechanics that hurt it). */
    fun damageBoss(dmg: Float) {
        if (_phase.value != Phase.FIGHT) return
        applyDamage(Side.FOE, dmg)
    }

    /**
     * The boss grabs the player's spell [p] in mid-air and throws it back (the player's
     * shield or vortex handles it like any incoming spell).
     */
    fun stealProjectile(p: Projectile, travel: Float): Projectile? {
        if (p.from != Side.ME || p !in projectiles) return null
        projectiles.remove(p)
        val back = p.reflectedCopy(newId(), travel)
        projectiles.add(back)
        return back
    }

    /** A boss freezes one of [side]'s spells for [seconds]. */
    fun sealSpell(side: Side, spell: Spell, seconds: Float) {
        val w = wizard(side)
        w.sealedSpell = spell
        w.sealed = seconds
    }

    /** A boss mechanic stuns [side] (can't cast) for [seconds]. */
    fun bossStun(side: Side, seconds: Float) {
        if (_phase.value != Phase.FIGHT) return
        stun(side, seconds)
    }

    /** Removes a projectile without resolving it (cleared by a mechanic). */
    fun removeProjectile(p: Projectile) { projectiles.remove(p) }

    // ------------------------------------------------------------------
    // Combo effects
    // ------------------------------------------------------------------

    /** Combo heals are halved above 70% HP. */
    private fun healFactor(w: Wizard) = if (w.hp > w.maxHp * Combo.HEAL_CAP_FRACTION) Combo.HIGH_HP_HEAL else 1f

    /** Heals [side]; combo heals are reduced at high HP. Healing cures poison. Returns the amount. */
    private fun heal(side: Side, amount: Float, combo: Boolean, tick: TickKind? = null): Float {
        val w = wizard(side)
        val a = amount * (if (combo) healFactor(w) else 1f)
        if (a <= 0f) return 0f
        w.hp = min(w.maxHp, w.hp + a)
        if (w.poison > 0f) { w.poison = 0f; events.add(GameEvent.Effect(Fx.CLEANSE, side)) }
        if (tick != null) events.add(GameEvent.Tick(side, a, heal = true, kind = tick)) else events.add(GameEvent.Healed(side, a))
        hpChanged()
        return a
    }

    private fun stun(side: Side, seconds: Float) {
        val w = wizard(side)
        if (w.invulnerable > 0f || w.divine > 0f) return
        w.stun = max(w.stun, seconds)
        w.drawing = null
        events.add(GameEvent.Effect(Fx.STUN, side, seconds))
    }

    private fun freeze(side: Side, seconds: Float) {
        val w = wizard(side)
        if (w.invulnerable > 0f || w.divine > 0f) return
        w.frozen = max(w.frozen, seconds)
        w.drawing = null
        events.add(GameEvent.Effect(Fx.FREEZE, side, seconds))
    }

    private fun burn(side: Side, dps: Float, seconds: Float) {
        val w = wizard(side)
        if (w.burn <= 0f) w.burnTick = Combo.BURN_TICK
        w.burn = max(w.burn, seconds)
        w.burnDps = max(if (w.burn > 0f) w.burnDps else 0f, dps)
        events.add(GameEvent.Effect(Fx.BURN, side))
    }

    /** Poison from a boss: drains [dps] until the wizard heals. */
    fun poison(side: Side, dps: Float) {
        val w = wizard(side)
        if (w.poison <= 0f) w.poisonTick = 1f
        w.poison = 999f
        w.poisonDps = max(w.poisonDps, dps)
        events.add(GameEvent.Effect(Fx.POISON, side))
    }

    /** Ids of projectiles spawned by a combo derive from the cast's id so both phones agree. */
    private fun spawnId(castId: Int, n: Int) = SPAWN_ID_BASE + castId * 8 + n

    private fun newestOwnMeteor(side: Side) =
        projectiles.filter { it.from == side && it.spell == Spell.METEOR && it.kind == ShotKind.NORMAL && !it.reflected }.minByOrNull { it.t }

    /** Starts the effect of a named combo cast by [side] with strength [k]. */
    private fun applyCombo(side: Side, combo: Combo, k: Float, castId: Int) {
        val w = wizard(side)
        val other = side.other
        val target = wizard(other)
        fun shoot(n: Int, spell: Spell, kind: ShotKind, damage: Float, travel: Float, curve: Float = (Random.nextFloat() - 0.5f) * 0.8f, partner: Spell? = null): Projectile {
            val p = Projectile(spawnId(castId, n), spell, side, 1f, travel, curve, reflected = false,
                baseDamage = damage, combo = combo, comboK = k, kind = kind, partner = partner)
            projectiles.add(p)
            return p
        }
        when (combo) {
            Combo.STEAM -> target.steam = Combo.STEAM_TIME * k
            Combo.SHATTER -> Unit // carried by the projectile
            Combo.FIRESTORM -> {
                target.firestorm = Combo.FIRESTORM_TIME
                target.firestormDps = Combo.FIRESTORM_DPS * k
                target.firestormTick = Combo.FIRESTORM_TICK
            }
            Combo.MIRROR -> {
                w.mirrorCharges = if (k > 1f) Combo.MIRROR_CHARGES + 1 else Combo.MIRROR_CHARGES
                w.mirrorTime = Combo.MIRROR_TIME
            }
            Combo.SANCTUARY -> {
                w.sanctuary = Combo.SANCTUARY_TIME
                w.sanctuaryHps = Combo.SANCTUARY_HPS * k
                w.sanctuaryTick = Combo.SANCTUARY_TICK
                w.shield = max(w.shield, Combo.SANCTUARY_TIME)
            }
            Combo.FLAME_SHIELD -> { w.shield = max(w.shield, Combo.SHIELD_COMBO_TIME * k); w.shieldMod = ShieldMod.FLAME }
            Combo.STATIC_BARRIER -> { w.shield = max(w.shield, Combo.SHIELD_COMBO_TIME * k); w.shieldMod = ShieldMod.STATIC }
            Combo.FROST_ARMOR -> { w.shield = max(w.shield, Combo.SHIELD_COMBO_TIME * k); w.shieldMod = ShieldMod.FROST }
            Combo.FIRE_TORNADO -> shoot(0, Spell.FIREBALL, ShotKind.TORNADO, Combo.TORNADO_DAMAGE * k, Combo.TORNADO_TRAVEL, curve = 0f)
            Combo.PHOENIX -> shoot(0, Spell.FIREBALL, ShotKind.PHOENIX, Combo.PHOENIX_DAMAGE * k, Combo.PHOENIX_TRAVEL)
            Combo.METEOR_SHOWER -> {
                newestOwnMeteor(side)?.let { projectiles.remove(it) }
                for (i in 0 until Combo.SHOWER_COUNT) {
                    schedule(i * Combo.SHOWER_GAP) {
                        shoot(i, Spell.METEOR, ShotKind.SHOWER, Combo.SHOWER_DAMAGE * k, Combo.SHOWER_TRAVEL, curve = (Random.nextFloat() - 0.5f) * 1.6f)
                    }
                }
            }
            Combo.THUNDER_STAR, Combo.COMET -> newestOwnMeteor(side)?.let { it.combo = combo; it.comboK = k }
            Combo.STORM_EYE -> for (i in 0 until 2) schedule(0.3f + i * 0.35f) {
                val dmg = Combo.STORM_EYE_DAMAGE * k * (if (target.shield > 0f) Spell.LIGHTNING_PIERCE else 1f)
                if (target.invulnerable <= 0f && target.divine <= 0f) applyDamage(other, dmg)
                events.add(GameEvent.Effect(Fx.CHAIN_HIT, other, dmg))
            }
            Combo.ADRENALINE -> {
                w.adrenaline = Combo.ADRENALINE_TIME * k
                for (i in w.cooldowns.indices) w.cooldowns[i] *= Combo.ADRENALINE_COOLDOWN
            }
            Combo.FORTRESS -> {
                w.invulnerable = Combo.FORTRESS_TIME * k
                w.shield = max(w.shield, Combo.FORTRESS_TIME * k)
            }
            Combo.BLIZZARD -> {
                for (p in projectiles) if (p.target == side) p.slowFor = Combo.BLIZZARD_TIME * k
                target.slow = max(target.slow, Combo.BLIZZARD_SLOW * k)
                events.add(GameEvent.Effect(Fx.BLIZZARD, side, Combo.BLIZZARD_TIME * k))
            }
            Combo.FROZEN_HEART -> {
                if (w.cleanse()) events.add(GameEvent.Effect(Fx.CLEANSE, side))
                heal(side, Combo.FROZEN_HEART_HEAL * k, combo = true)
            }
            Combo.LIFE_DRAIN -> { w.drain = Combo.DRAIN_TIME * k; w.drainTick = Combo.DRAIN_TICK }
            Combo.BLACK_HOLE -> {
                shoot(0, Spell.VORTEX, ShotKind.BLACK_HOLE, Combo.BLACK_HOLE_DAMAGE * k, Combo.BLACK_HOLE_TRAVEL, curve = 0f)
                swallowAll(side)
            }
            Combo.STARFALL -> schedule(Combo.STARFALL_DELAY) {
                heal(side, Combo.STARFALL_HEAL * k, combo = true)
                val dmg = Combo.STARFALL_DAMAGE * k
                if (target.invulnerable <= 0f) applyDamage(other, dmg)
                events.add(GameEvent.Effect(Fx.STARFALL, other, dmg))
            }
            Combo.ELEMENTAL_STORM -> shoot(0, Spell.FIREBALL, ShotKind.LEGENDARY, Combo.ELEMENTAL_DAMAGE * k, Combo.LEGENDARY_TRAVEL, curve = 0f, partner = Spell.ICE)
            Combo.APOCALYPSE -> shoot(0, Spell.METEOR, ShotKind.LEGENDARY, Combo.APOCALYPSE_DAMAGE * k, Combo.LEGENDARY_TRAVEL, curve = 0f, partner = Spell.LIGHTNING)
            Combo.DIVINE_PROTECTION -> { w.divine = Combo.DIVINE_TIME * k; w.divineTick = 0.5f }
            Combo.REBIRTH -> {
                if (w.hp < w.maxHp * Combo.REBIRTH_LOW) {
                    val gain = w.maxHp * Combo.REBIRTH_TO - w.hp
                    heal(side, gain, combo = false)
                } else heal(side, Combo.REBIRTH_HEAL * k, combo = true)
                events.add(GameEvent.Effect(Fx.REBIRTH, side))
            }
            Combo.ICE_AGE -> {
                freeze(other, Combo.ICE_AGE_TIME * k)
                for (p in projectiles) if (p.from == other) p.frozenFor = Combo.ICE_AGE_TIME * k
                events.add(GameEvent.Effect(Fx.ICE_AGE, other))
            }
            Combo.PLASMA_STORM -> {
                if (target.plasma <= 0f) target.plasmaTick = Combo.BURN_TICK
                target.plasma = Combo.PLASMA_TIME
                target.plasmaDps = Combo.PLASMA_DPS * k
            }
        }
    }

    /** A black hole of [side] swallows every projectile flying at [side]. */
    private fun swallowAll(side: Side) {
        val it = projectiles.iterator()
        val gone = ArrayList<Projectile>()
        while (it.hasNext()) {
            val p = it.next()
            if (p.target == side && !p.awaiting) { it.remove(); gone.add(p) }
        }
        for (p in gone) events.add(GameEvent.Effect(Fx.SWALLOWED, side, p = p))
    }

    /** A shield made by a combo hits back at whoever's spell it blocked. */
    private fun shieldBackfire(defender: Side) {
        val d = wizard(defender)
        val attacker = defender.other
        when (d.shieldMod) {
            ShieldMod.FLAME -> burn(attacker, Combo.FLAME_BURN_DPS, Combo.BURN_TIME)
            ShieldMod.STATIC -> stun(attacker, Combo.STATIC_STUN)
            ShieldMod.FROST -> {
                wizard(attacker).slow = max(wizard(attacker).slow, Combo.FROST_ARMOR_SLOW)
                events.add(GameEvent.Effect(Fx.FREEZE, attacker, 0f))
            }
            ShieldMod.NONE -> Unit
        }
        d.shieldMod = ShieldMod.NONE
    }

    /** Extra effects of a combo projectile that hit [target] for [damage]. */
    private fun comboHit(p: Projectile, target: Side, damage: Float) {
        when (p.combo) {
            Combo.THUNDER_STAR -> stun(target, Combo.THUNDER_STAR_STUN * p.comboK)
            Combo.COMET -> freeze(target, Combo.COMET_FREEZE * p.comboK)
            Combo.ELEMENTAL_STORM -> {
                burn(target, Combo.ELEMENTAL_BURN_DPS * p.comboK, Combo.BURN_TIME)
                wizard(target).slow = max(wizard(target).slow, Spell.ICE_SLOW_DURATION)
            }
            else -> Unit
        }
        when (p.kind) {
            ShotKind.TORNADO -> burn(target, Combo.TORNADO_BURN_DPS * p.comboK, Combo.TORNADO_BURN_TIME)
            ShotKind.PHOENIX -> if (damage > 0f) heal(p.from, damage * Combo.PHOENIX_HEAL_FRACTION, combo = true)
            ShotKind.BLACK_HOLE -> events.add(GameEvent.Effect(Fx.BLACK_HOLE_BOOM, target, damage))
            else -> Unit
        }
    }

    /** Bonus damage a combo projectile adds on impact. */
    private fun comboBonus(p: Projectile): Float = when (p.combo) {
        Combo.THUNDER_STAR -> Combo.THUNDER_STAR_DAMAGE * p.comboK
        Combo.COMET -> Combo.COMET_DAMAGE * p.comboK
        else -> 0f
    }

    private fun newId(): Int { val id = nextId; nextId += 2; return id }

    // ------------------------------------------------------------------
    // Simulation
    // ------------------------------------------------------------------

    fun update(dt: Float) {
        if (paused) return
        time += dt
        when (_phase.value) {
            Phase.COUNTDOWN -> {
                countdown -= dt
                val shown = kotlin.math.ceil(countdown).toInt()
                if (shown != lastCountdownShown && shown > 0) {
                    lastCountdownShown = shown
                    events.add(GameEvent.Countdown(shown))
                }
                if (countdown <= 0f) {
                    _phase.value = Phase.FIGHT
                    events.add(GameEvent.Fight)
                }
                tickWizards(dt, regen = false)
                return
            }
            Phase.KO -> {
                koTimer -= dt
                advanceProjectiles(dt)
                tickWizards(dt, regen = false)
                if (koTimer <= 0f) _phase.value = Phase.OVER
                return
            }
            Phase.OVER -> { tickWizards(dt, regen = false); return }
            Phase.FIGHT -> Unit
        }
        runScheduled(dt)
        tickWizards(dt, regen = true)
        advanceProjectiles(dt)
        if (net?.isHost == true) {
            hpSyncTimer -= dt
            if (hpSyncTimer <= 0f) { hpSyncTimer = 1f; sendHp() }
        }
        if (authoritative) checkKnockout()
    }

    private fun runScheduled(dt: Float) {
        if (scheduled.isEmpty()) return
        val due = ArrayList<Scheduled>()
        for (s in scheduled) { s.t -= dt; if (s.t <= 0f) due.add(s) }
        scheduled.removeAll(due.toSet())
        for (s in due) s.action()
    }

    private fun tickWizards(dt: Float, regen: Boolean) {
        for (side in Side.entries) {
            val w = wizard(side)
            if (regen) {
                val rate = w.manaRegen * (if (w.slow > 0f) 0.5f else 1f)
                w.mana = min(w.maxMana, w.mana + rate * dt)
                tickCombos(side, w, dt)
            }
            w.steam = max(0f, w.steam - dt)
            w.dualCooldown = max(0f, w.dualCooldown - dt)
            w.mirrorTime = max(0f, w.mirrorTime - dt)
            if (w.mirrorTime <= 0f) w.mirrorCharges = 0
            w.shield = max(0f, w.shield - dt)
            if (w.shield <= 0f) w.shieldMod = ShieldMod.NONE
            w.vortex = max(0f, w.vortex - dt)
            w.slow = max(0f, w.slow - dt)
            w.stun = max(0f, w.stun - dt)
            w.frozen = max(0f, w.frozen - dt)
            w.sealed = max(0f, w.sealed - dt)
            if (w.sealed <= 0f) w.sealedSpell = null
            w.invulnerable = max(0f, w.invulnerable - dt)
            w.adrenaline = max(0f, w.adrenaline - dt)
            w.hitFlash = max(0f, w.hitFlash - dt * 3f)
            for (i in w.cooldowns.indices) w.cooldowns[i] = max(0f, w.cooldowns[i] - dt)
            for (i in w.comboCooldowns.indices) w.comboCooldowns[i] = max(0f, w.comboCooldowns[i] - dt)
            // The ghost bar lags behind, then drains.
            val drainRate = 30f * w.maxHp / MAX_HP
            if (w.ghostHp > w.hp) w.ghostHp = max(w.hp, w.ghostHp - dt * drainRate) else w.ghostHp = w.hp
        }
    }

    /** Damage and healing over time (both engines tick; the host is authoritative). */
    private fun tickCombos(side: Side, w: Wizard, dt: Float) {
        if (w.firestorm > 0f) {
            w.firestorm -= dt
            w.firestormTick -= dt
            if (w.firestormTick <= 0f) {
                w.firestormTick += Combo.FIRESTORM_TICK
                val dmg = w.firestormDps * Combo.FIRESTORM_TICK * (if (w.shield > 0f) 0.5f else 1f)
                dotDamage(side, dmg, TickKind.FIRESTORM)
            }
        }
        if (w.burn > 0f) {
            w.burn -= dt
            w.burnTick -= dt
            if (w.burnTick <= 0f) {
                w.burnTick += Combo.BURN_TICK
                dotDamage(side, w.burnDps * Combo.BURN_TICK, TickKind.BURN)
            }
        }
        if (w.plasma > 0f) {
            w.plasma -= dt
            w.plasmaTick -= dt
            if (w.plasmaTick <= 0f) {
                w.plasmaTick += Combo.BURN_TICK
                dotDamage(side, w.plasmaDps * Combo.BURN_TICK, TickKind.PLASMA)
            }
        }
        if (w.poison > 0f) {
            w.poisonTick -= dt
            if (w.poisonTick <= 0f) {
                w.poisonTick += 1f
                dotDamage(side, w.poisonDps, TickKind.POISON)
            }
        }
        if (w.sanctuary > 0f) {
            w.sanctuary -= dt
            w.sanctuaryTick -= dt
            if (w.sanctuaryTick <= 0f) {
                w.sanctuaryTick += Combo.SANCTUARY_TICK
                heal(side, w.sanctuaryHps * Combo.SANCTUARY_TICK, combo = true, tick = TickKind.SANCTUARY)
            } else if (w.sanctuary <= 0f) {
                // The last partial second.
                heal(side, w.sanctuaryHps * (Combo.SANCTUARY_TICK - w.sanctuaryTick), combo = true, tick = TickKind.SANCTUARY)
            }
        }
        if (w.divine > 0f) {
            w.divine -= dt
            w.divineTick -= dt
            if (w.divineTick <= 0f) {
                w.divineTick += 0.5f
                heal(side, Combo.DIVINE_HPS * 0.5f, combo = true, tick = TickKind.DIVINE)
            }
        }
        if (w.drain > 0f) {
            w.drain -= dt
            w.drainTick -= dt
            if (w.drainTick <= 0f) {
                w.drainTick += Combo.DRAIN_TICK
                val other = side.other
                val o = wizard(other)
                if (o.shield > 0f || o.invulnerable > 0f || o.divine > 0f) {
                    // The enemy's shield cuts the beam.
                    w.drain = 0f
                    events.add(GameEvent.Effect(Fx.DRAIN_BROKEN, side))
                } else {
                    val dmg = Combo.DRAIN_DPS * Combo.DRAIN_TICK
                    dotDamage(other, dmg, TickKind.DRAIN)
                    heal(side, dmg, combo = true, tick = TickKind.DRAIN)
                }
            }
        }
    }

    private fun dotDamage(side: Side, dmg: Float, kind: TickKind) {
        val w = wizard(side)
        if (w.invulnerable > 0f || dmg <= 0f) return
        applyDamage(side, dmg, flash = false)
        events.add(GameEvent.Tick(side, dmg, heal = false, kind = kind))
    }

    private fun advanceProjectiles(dt: Float) {
        val it = projectiles.iterator()
        val arrived = ArrayList<Projectile>()
        while (it.hasNext()) {
            val p = it.next()
            if (p.awaiting) {
                p.awaitTime += dt
                if (p.awaitTime > AWAIT_TIMEOUT) it.remove() // the peer never answered: drop it
                continue
            }
            if (p.frozenFor > 0f) { p.frozenFor -= dt; continue }
            val speed = if (p.slowFor > 0f) { p.slowFor -= dt; 0.5f } else 1f
            p.t += dt * speed
            if (p.drift != 0f) p.lane += p.drift * dt * speed
            if (p.t >= p.duration) arrived.add(p)
        }
        comboInteractions()
        for (p in arrived) if (p in projectiles) arrive(p)
    }

    /** Fire tornadoes destroy weak shots they meet; black holes keep swallowing. */
    private fun comboInteractions() {
        val tornadoes = projectiles.filter { it.kind == ShotKind.TORNADO && !it.awaiting }
        val holes = projectiles.filter { it.kind == ShotKind.BLACK_HOLE && !it.awaiting }
        if (tornadoes.isEmpty() && holes.isEmpty()) return
        for (h in holes) swallowAll(h.from)
        for (tn in tornadoes) {
            val victims = projectiles.filter {
                it.from == tn.target && it.weak && !it.awaiting && (1f - it.progress) <= tn.progress + 0.04f
            }
            for (v in victims) {
                projectiles.remove(v)
                events.add(GameEvent.Effect(Fx.DESTROYED, tn.from, p = v))
            }
        }
    }

    private fun arrive(p: Projectile) {
        if (p.targetId >= 0) {
            // A spell aimed at a skull: smash it if it is still flying.
            projectiles.remove(p)
            val skull = projectiles.firstOrNull { it.id == p.targetId }
            if (skull != null) {
                projectiles.remove(skull)
                events.add(GameEvent.SkullSmashed(skull, p))
            }
            return
        }
        val target = p.target
        if (target == Side.FOE && net != null) {
            // The remote defender decides; wait for its impact message.
            p.awaiting = true
            p.awaitTime = 0f
            return
        }
        projectiles.remove(p)
        resolve(p)
    }

    /** Resolves a projectile against its target's defenses (local defender). */
    private fun resolve(p: Projectile) {
        val target = p.target
        val d = wizard(target)
        val base = p.baseDamage * p.power
        var reflection: Projectile? = null
        val outcome: Outcome
        var damage = 0f
        var shatter = false
        val forced = if (target == Side.FOE) rules?.onPlayerHit(p) else null
        val physical = p.kind == ShotKind.BREATH || p.kind == ShotKind.DIVE
        fun reflect() {
            reflection = p.reflectedCopy(newId(), p.spell.travelTime.coerceAtLeast(0.8f) * 0.85f)
            projectiles.add(reflection!!)
        }
        if (forced == Outcome.MISS) {
            outcome = Outcome.MISS
        } else if (forced == Outcome.REFLECT) {
            outcome = Outcome.REFLECT
            reflect()
        } else if (d.invulnerable > 0f) {
            // Fortress: nothing gets through.
            outcome = Outcome.BLOCK
        } else if (d.divine > 0f) {
            if (physical) outcome = Outcome.BLOCK else { outcome = Outcome.REFLECT; reflect() }
        } else if (p.kind == ShotKind.LEGENDARY) {
            outcome = Outcome.HIT
            damage = base
        } else if (physical && (d.shield > 0f || d.vortex > 0f || (d.mirrorCharges > 0 && d.mirrorTime > 0f))) {
            // Fire breath and dives can't be reflected: any defense just blocks them.
            if (d.shield > 0f) d.shield = 0f else if (d.vortex > 0f) d.vortex = 0f else d.mirrorCharges--
            outcome = Outcome.BLOCK
        } else if ((d.mirrorCharges > 0 && d.mirrorTime > 0f) || d.vortex > 0f) {
            if (d.mirrorCharges > 0 && d.mirrorTime > 0f) d.mirrorCharges-- else d.vortex = 0f
            outcome = Outcome.REFLECT
            reflect()
        } else if (d.shield > 0f) {
            d.shield = 0f
            when {
                p.kind == ShotKind.BIG_STRIKE || p.kind == ShotKind.SHOWER -> outcome = Outcome.BLOCK
                p.kind == ShotKind.BLACK_HOLE -> { outcome = Outcome.PIERCE; damage = base * 0.5f }
                p.has(Spell.LIGHTNING) -> { outcome = Outcome.PIERCE; damage = base * Spell.LIGHTNING_PIERCE }
                p.has(Spell.METEOR) -> { outcome = Outcome.PIERCE; damage = (base + comboBonus(p)) * Spell.METEOR_SHIELD_PIERCE }
                else -> outcome = Outcome.BLOCK
            }
            shieldBackfire(target)
        } else {
            outcome = Outcome.HIT
            damage = base + comboBonus(p)
            if (p.has(Spell.ICE)) d.slow = Spell.ICE_SLOW_DURATION
            if (p.combo == Combo.SHATTER && d.slow > 0f) {
                damage *= 1f + Combo.SHATTER_BONUS * p.comboK
                shatter = true
            }
        }
        val r = rules
        if (r != null && target == Side.FOE && damage > 0f) damage = r.damageToBoss(p, damage)
        applyDamage(target, damage)
        if (outcome == Outcome.HIT || outcome == Outcome.PIERCE) comboHit(p, target, damage)
        events.add(GameEvent.Impact(p, target, outcome, damage, reflection, shatter))
        if (r != null && target == Side.ME) r.onPlayerDamaged(p, damage, outcome)
        if (target == Side.ME && net != null) net.sendImpact(p.id, outcome, damage, reflection?.id ?: -1)
    }

    private fun applyDamage(target: Side, damage: Float, flash: Boolean = true) {
        if (damage <= 0f) return
        val w = wizard(target)
        if (w.invulnerable > 0f) return
        w.hp = max(0f, w.hp - damage)
        if (flash) w.hitFlash = 1f else w.hitFlash = max(w.hitFlash, 0.35f)
        hpChanged()
    }

    private fun hpChanged() { if (net?.isHost == true) sendHp() }

    private fun sendHp() {
        val n = net ?: return
        n.sendHp(hostHp = me.hp, guestHp = foe.hp)
    }

    private fun checkKnockout() {
        if (_phase.value != Phase.FIGHT) return
        val loser = when {
            me.hp <= 0f -> Side.ME
            foe.hp <= 0f -> if (rules?.preventKnockout() == true) return else Side.FOE
            else -> return
        }
        knockout(loser)
        net?.sendGameOver(hostWon = loser == Side.FOE)
    }

    /** Ends the duel at once (bosses with special rules use this). */
    fun forceKnockout(loser: Side) {
        if (_phase.value != Phase.FIGHT) return
        knockout(loser)
    }

    private fun knockout(loser: Side) {
        if (_phase.value == Phase.KO || _phase.value == Phase.OVER) return
        _winner.value = loser.other
        _phase.value = Phase.KO
        koTimer = koSeconds
        events.add(GameEvent.Knockout(loser))
    }

    // ------------------------------------------------------------------
    // Network input
    // ------------------------------------------------------------------

    /** The remote defender reports how our projectile [projId] ended. */
    fun remoteImpact(projId: Int, outcome: Outcome, damage: Float, newProjId: Int, latency: Float) {
        val p = projectiles.firstOrNull { it.id == projId }
        if (p != null) projectiles.remove(p)
        val spell = p?.spell ?: return
        var reflection: Projectile? = null
        if (outcome == Outcome.REFLECT && newProjId >= 0) {
            reflection = p.reflectedCopy(newProjId, spell.travelTime.coerceAtLeast(0.8f) * 0.85f)
            reflection.t = min(latency, reflection.duration * 0.5f)
            projectiles.add(reflection)
            if (foe.divine > 0f) Unit else if (foe.mirrorCharges > 0) foe.mirrorCharges-- else foe.vortex = 0f
        }
        if (outcome == Outcome.BLOCK || outcome == Outcome.PIERCE) {
            if (foe.invulnerable <= 0f && foe.divine <= 0f) {
                foe.shield = 0f
                // Their combo shield hits back at us.
                shieldBackfire(Side.FOE)
            }
        }
        applyDamage(Side.FOE, damage)
        if (outcome == Outcome.HIT || outcome == Outcome.PIERCE) comboHit(p, Side.FOE, damage)
        val shatter = outcome == Outcome.HIT && p.combo == Combo.SHATTER && damage > p.baseDamage * p.power * 1.2f
        events.add(GameEvent.Impact(p, Side.FOE, outcome, damage, reflection, shatter))
        if (authoritative) checkKnockout()
    }

    /** hpSync from the host (guest only). */
    fun remoteHp(hostHp: Float, guestHp: Float) {
        if (authoritative) return
        val newMe = guestHp
        val newFoe = hostHp
        if (newMe < me.hp) me.hitFlash = max(me.hitFlash, 0.5f)
        me.hp = newMe
        foe.hp = newFoe
    }

    /** Game over from the host (guest only). */
    fun remoteGameOver(iWon: Boolean) {
        if (authoritative) return
        knockout(if (iWon) Side.FOE else Side.ME)
    }

    companion object {
        const val MAX_HP = 100f
        const val MAX_MANA = 100f
        const val START_MANA = 50f
        const val MANA_REGEN = 11f
        const val COUNTDOWN_SECONDS = 3.2f
        const val KO_SECONDS = 2.2f
        const val AWAIT_TIMEOUT = 1.5f
        /** Both hands must finish their shapes within this many seconds of each other. */
        const val DUAL_WINDOW = 0.8f
        /** A dual cast's merged projectile deals 1.5x the sum of both spells' damage. */
        const val DUAL_MULTIPLIER = 1.5f
        const val DUAL_SELF_K = 1.5f
        const val DUAL_COOLDOWN = 3f
        /** Flight time of a spell aimed at a boss skull. */
        const val SKULL_SHOT_TIME = 0.4f
        /** Projectiles spawned by combos get ids above this. */
        const val SPAWN_ID_BASE = 1_000_000
    }
}
