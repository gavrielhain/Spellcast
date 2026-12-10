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

/** Special projectile kinds used by bosses (they change visuals and a few rules). */
enum class ShotKind { NORMAL, BIG_STRIKE, SKULL, BREATH, DIVE }

/** Boss-specific rules for the player's spells reaching the boss. */
interface BossRules {
    /** Return [Outcome.REFLECT] or [Outcome.MISS] to override normal resolution, or null. */
    fun onPlayerHit(p: Projectile): Outcome?
}

enum class Phase { COUNTDOWN, FIGHT, KO, OVER }

enum class CastFail { NO_MANA, COOLDOWN, LOCKED, NOT_NOW, DUAL_COOLDOWN, DUAL_METEOR }

class Wizard(var name: String, var robe: Int, var glow: Int, var level: Int) {
    /** Bosses have more HP than the usual 100. */
    var maxHp = DuelEngine.MAX_HP
    var hp = DuelEngine.MAX_HP
    var mana = DuelEngine.START_MANA
    /** Remaining seconds of an active shield / vortex / ice slow. */
    var shield = 0f
    var vortex = 0f
    var slow = 0f
    val cooldowns = FloatArray(Spell.entries.size)
    var lastSpell: Spell? = null
    var lastCastAt = -100f
    var hitFlash = 0f
    /** Spell currently being "drawn" (AI telegraph), with progress 0..1. */
    var drawing: Spell? = null
    var drawProgress = 0f
    /** Delayed HP shown by the "ghost" damage bar. */
    var ghostHp = DuelEngine.MAX_HP

    // Named combo states.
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

    fun reset() {
        hp = maxHp; ghostHp = hp; mana = DuelEngine.START_MANA
        shield = 0f; vortex = 0f; slow = 0f
        cooldowns.fill(0f); lastSpell = null; lastCastAt = -100f
        hitFlash = 0f; drawing = null; drawProgress = 0f
        steam = 0f; firestorm = 0f; firestormDps = 0f; firestormTick = 0f
        sanctuary = 0f; sanctuaryHps = 0f; sanctuaryTick = 0f
        mirrorCharges = 0; mirrorTime = 0f; dualCooldown = 0f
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
    /** Named combo carried by this projectile (only Shatter changes its impact). */
    val combo: Combo? = null,
    /** Strength of the carried combo (1 = normal). */
    val comboK: Float = 1f,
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
        baseDamage = baseDamage, partner = partner, dual = dual,
    )

    var t = 0f
    /** Waiting for the remote peer to tell us how the impact went (network duels). */
    var awaiting = false
    var awaitTime = 0f
    val target: Side get() = from.other
    val progress: Float get() = min(1f, t / duration)
}

/** Everything the scene needs to react to (visuals, sound, haptics, stats). */
sealed class GameEvent {
    /** [combo] = generic COMBO bonus, [named] = a named special combo. */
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
    /** Damage (firestorm) or healing (sanctuary) over time. */
    class Tick(val side: Side, val amount: Float, val heal: Boolean) : GameEvent()
    class Healed(val side: Side, val amount: Float) : GameEvent()
    class Rejected(val spell: Spell, val reason: CastFail) : GameEvent()
    class Countdown(val n: Int) : GameEvent()
    object Fight : GameEvent()
    class Knockout(val loser: Side) : GameEvent()
    /** The player's spell destroyed a boss skull in mid-air. */
    class SkullSmashed(val skull: Projectile, val by: Projectile) : GameEvent()
}

/** Network hooks (null in single player). */
interface DuelNet {
    val isHost: Boolean
    /** [comboCode] = [Combo.NONE], [Combo.GENERIC] or a named [Combo.code]; [partner] is set for a dual cast. */
    fun sendCast(projId: Int, spell: Spell, partner: Spell?, comboCode: Int)
    fun sendImpact(projId: Int, outcome: Outcome, damage: Float, newProjId: Int)
    fun sendHp(hostHp: Float, guestHp: Float)
    fun sendGameOver(hostWon: Boolean)
}

/**
 * Duel rules. Runs on the main thread, ticked by the scene.
 *
 * Authority: in single player this engine decides everything. In a network duel the host is
 * authoritative for HP and the outcome. Each defender decides how a projectile hitting them
 * resolves (it knows its own shield timing exactly) and reports it; the host applies HP and
 * broadcasts hpSync and game over.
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
    private var hpSyncTimer = 0f
    private var nextId = if (net != null && !net.isHost) 1 else 0

    /** Boss rules (campaign only). */
    var rules: BossRules? = null

    /** True when this engine decides HP and the winner. */
    val authoritative: Boolean get() = net == null || net.isHost

    fun wizard(side: Side) = if (side == Side.ME) me else foe

    fun restart() {
        me.reset(); foe.reset()
        projectiles.clear()
        events.clear()
        countdown = COUNTDOWN_SECONDS
        lastCountdownShown = -1
        koTimer = 0f
        _winner.value = null
        _phase.value = Phase.COUNTDOWN
    }

    fun incoming(side: Side): List<Projectile> = projectiles.filter { it.target == side && !it.awaiting }

    // ------------------------------------------------------------------
    // Casting
    // ------------------------------------------------------------------

    /**
     * The local player casts. Returns null on success or the reason it failed.
     * [targetId] aims a projectile spell at a boss skull instead of the boss.
     */
    fun castLocal(spell: Spell, unlocked: Boolean, targetId: Int = -1): CastFail? {
        val fail = check(me, spell, unlocked)
        if (fail != null) {
            events.add(GameEvent.Rejected(spell, fail))
            return fail
        }
        val id = newId()
        val code = performCast(Side.ME, spell, id, elapsed = 0f, targetId = targetId)
        net?.sendCast(id, spell, null, code)
        return null
    }

    /** Why a dual cast of [a] + [b] cannot happen now, or null if it can. Records nothing. */
    fun dualFailure(a: Spell, b: Spell, unlockedA: Boolean, unlockedB: Boolean): CastFail? {
        if (_phase.value != Phase.FIGHT || paused) return CastFail.NOT_NOW
        if (!unlockedA || !unlockedB) return CastFail.LOCKED
        if (a == Spell.METEOR || b == Spell.METEOR) return CastFail.DUAL_METEOR
        if (me.dualCooldown > 0f) return CastFail.DUAL_COOLDOWN
        if (me.cooldowns[a.id] > 0f || me.cooldowns[b.id] > 0f) return CastFail.COOLDOWN
        if (me.mana < a.manaCost + b.manaCost) return CastFail.NO_MANA
        return null
    }

    /**
     * The local player casts two spells at once (one per hand). Both merge into one stronger
     * spell; a named combo pair triggers at extra strength. Returns null on success.
     */
    fun castDualLocal(a: Spell, b: Spell, unlockedA: Boolean, unlockedB: Boolean): CastFail? {
        val fail = dualFailure(a, b, unlockedA, unlockedB)
        if (fail != null) return fail
        val id = newId()
        val code = performDual(Side.ME, a, b, id, elapsed = 0f)
        net?.sendCast(id, a, b, code)
        return null
    }

    /** The AI opponent casts (single player). */
    fun castFoe(spell: Spell): Boolean {
        if (check(foe, spell, true) != null) return false
        performCast(Side.FOE, spell, newId(), elapsed = 0f)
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
        foe.mana = max(0f, foe.mana - if (spell == Spell.METEOR) foe.mana else spell.manaCost)
        performCast(Side.FOE, spell, projId, elapsed, forcedCode = comboCode)
    }

    private fun check(w: Wizard, spell: Spell, unlocked: Boolean): CastFail? {
        if (_phase.value != Phase.FIGHT || paused) return CastFail.NOT_NOW
        if (!unlocked) return CastFail.LOCKED
        if (w.cooldowns[spell.id] > 0f) return CastFail.COOLDOWN
        if (spell == Spell.METEOR) {
            if (w.mana < MAX_MANA - 0.5f) return CastFail.NO_MANA
        } else if (w.mana < spell.manaCost) return CastFail.NO_MANA
        return null
    }

    /** Applies a cast and returns its combo code ([Combo.NONE], [Combo.GENERIC] or a named code). */
    private fun performCast(side: Side, spell: Spell, id: Int, elapsed: Float, forcedCode: Int? = null, targetId: Int = -1): Int {
        val w = wizard(side)
        if (side == Side.ME || net == null) {
            w.mana = if (spell == Spell.METEOR) 0f else w.mana - spell.manaCost
        }
        val prev = w.lastSpell
        val recent = prev != null && prev != spell && time - w.lastCastAt <= Spell.COMBO_WINDOW
        val named: Combo? = if (forcedCode != null) Combo.byCode(forcedCode) else if (recent) Combo.of(prev!!, spell) else null
        val generic = if (forcedCode != null) forcedCode == Combo.GENERIC else recent && named == null
        w.lastSpell = spell
        w.lastCastAt = time
        w.cooldowns[spell.id] = spell.cooldown
        w.drawing = null
        val power = if (generic) Spell.COMBO_MULTIPLIER else 1f
        var projectile: Projectile? = null
        when (spell) {
            Spell.SHIELD -> { w.shield = Spell.SHIELD_DURATION * power }
            Spell.VORTEX -> { w.vortex = Spell.VORTEX_DURATION * power }
            Spell.HEAL -> {
                val amount = Spell.HEAL_AMOUNT * power
                // Our own heal, or (host only) the guest's heal; the guest predicts its own.
                w.hp = min(w.maxHp, w.hp + amount)
                events.add(GameEvent.Healed(side, amount))
                hpChanged()
            }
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
                    id, spell, side, power, if (aimed) SKULL_SHOT_TIME else duration,
                    (Random.nextFloat() - 0.5f) * 1.2f, reflected = false,
                    combo = if (named == Combo.SHATTER) named else null,
                    targetId = if (aimed) targetId else -1,
                )
                p.t = min(elapsed, duration * 0.5f)
                projectiles.add(p)
                projectile = p
            }
        }
        if (named != null) applyCombo(side, named, 1f)
        events.add(GameEvent.Cast(side, spell, generic, projectile, named, 1f))
        return named?.code ?: if (generic) Combo.GENERIC else Combo.NONE
    }

    /** A dual cast: self spells apply stronger, projectile spells merge into one big projectile. */
    private fun performDual(side: Side, a: Spell, b: Spell, id: Int, elapsed: Float, forcedCode: Int? = null): Int {
        val w = wizard(side)
        if (side == Side.ME || net == null) w.mana -= a.manaCost + b.manaCost
        val named = if (forcedCode != null) Combo.byCode(forcedCode) else Combo.of(a, b)
        w.lastSpell = b
        w.lastCastAt = time
        w.cooldowns[a.id] = a.cooldown
        w.cooldowns[b.id] = b.cooldown
        w.dualCooldown = DUAL_COOLDOWN
        w.drawing = null
        // The same self spell in both hands doubles it; mixed with something else it is 1.5x.
        val selfK = if (a == b) 2f else DUAL_SELF_K
        for (s in listOf(a, b).distinct()) when (s) {
            Spell.SHIELD -> w.shield = max(w.shield, Spell.SHIELD_DURATION * selfK)
            Spell.VORTEX -> w.vortex = Spell.VORTEX_DURATION * selfK
            Spell.HEAL -> {
                val amount = Spell.HEAL_AMOUNT * selfK
                w.hp = min(w.maxHp, w.hp + amount)
                events.add(GameEvent.Healed(side, amount))
                hpChanged()
            }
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
                comboK = DUAL_COMBO_K,
                partner = shots.getOrNull(1),
                dual = true,
            )
            p.t = min(elapsed, duration * 0.5f)
            projectiles.add(p)
            projectile = p
        }
        if (named != null) applyCombo(side, named, DUAL_COMBO_K)
        events.add(GameEvent.Cast(side, a, false, projectile, named, DUAL_COMBO_K, partner = b))
        return named?.code ?: Combo.NONE
    }

    // ------------------------------------------------------------------
    // Bosses
    // ------------------------------------------------------------------

    /** A boss attack: no mana or cooldown (the boss brain paces itself). */
    fun bossCast(spell: Spell, damage: Float, travel: Float, kind: ShotKind = ShotKind.NORMAL, curve: Float = (Random.nextFloat() - 0.5f) * 1.2f): Projectile? {
        if (_phase.value != Phase.FIGHT || paused) return null
        foe.drawing = null
        val p = Projectile(newId(), spell, Side.FOE, 1f, travel, curve, reflected = false, baseDamage = damage, kind = kind)
        projectiles.add(p)
        events.add(GameEvent.Cast(Side.FOE, spell, false, p))
        return p
    }

    /** The boss uses a self spell (shield / vortex) without mana. */
    fun bossDefend(spell: Spell) {
        if (_phase.value != Phase.FIGHT || paused) return
        foe.drawing = null
        when (spell) {
            Spell.SHIELD -> foe.shield = Spell.SHIELD_DURATION
            Spell.VORTEX -> foe.vortex = Spell.VORTEX_DURATION
            else -> return
        }
        events.add(GameEvent.Cast(Side.FOE, spell, false, null))
    }

    fun healFoe(amount: Float) {
        if (_phase.value != Phase.FIGHT) return
        foe.hp = min(foe.maxHp, foe.hp + amount)
        events.add(GameEvent.Healed(Side.FOE, amount))
    }

    /** Starts the lasting effect of a named combo cast by [side] with strength [k]. */
    private fun applyCombo(side: Side, combo: Combo, k: Float) {
        val w = wizard(side)
        val target = wizard(side.other)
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
        }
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
        tickWizards(dt, regen = true)
        advanceProjectiles(dt)
        if (net?.isHost == true) {
            hpSyncTimer -= dt
            if (hpSyncTimer <= 0f) { hpSyncTimer = 1f; sendHp() }
        }
        if (authoritative) checkKnockout()
    }

    private fun tickWizards(dt: Float, regen: Boolean) {
        for (side in Side.entries) {
            val w = wizard(side)
            if (regen) {
                val rate = MANA_REGEN * (if (w.slow > 0f) 0.5f else 1f)
                w.mana = min(MAX_MANA, w.mana + rate * dt)
                tickCombos(side, w, dt)
            }
            w.steam = max(0f, w.steam - dt)
            w.dualCooldown = max(0f, w.dualCooldown - dt)
            w.mirrorTime = max(0f, w.mirrorTime - dt)
            if (w.mirrorTime <= 0f) w.mirrorCharges = 0
            w.shield = max(0f, w.shield - dt)
            w.vortex = max(0f, w.vortex - dt)
            w.slow = max(0f, w.slow - dt)
            w.hitFlash = max(0f, w.hitFlash - dt * 3f)
            for (i in w.cooldowns.indices) w.cooldowns[i] = max(0f, w.cooldowns[i] - dt)
            // The ghost bar lags behind, then drains.
            if (w.ghostHp > w.hp) w.ghostHp = max(w.hp, w.ghostHp - dt * 30f) else w.ghostHp = w.hp
        }
    }

    /** Firestorm damage and sanctuary healing over time (both engines tick; the host is authoritative). */
    private fun tickCombos(side: Side, w: Wizard, dt: Float) {
        if (w.firestorm > 0f) {
            w.firestorm -= dt
            w.firestormTick -= dt
            if (w.firestormTick <= 0f) {
                w.firestormTick += Combo.FIRESTORM_TICK
                val dmg = w.firestormDps * Combo.FIRESTORM_TICK * (if (w.shield > 0f) 0.5f else 1f)
                applyDamage(side, dmg, flash = false)
                events.add(GameEvent.Tick(side, dmg, heal = false))
            }
        }
        if (w.sanctuary > 0f) {
            w.sanctuary -= dt
            w.sanctuaryTick -= dt
            if (w.sanctuaryTick <= 0f) {
                w.sanctuaryTick += Combo.SANCTUARY_TICK
                val amount = w.sanctuaryHps * Combo.SANCTUARY_TICK
                w.hp = min(w.maxHp, w.hp + amount)
                events.add(GameEvent.Tick(side, amount, heal = true))
                hpChanged()
            }
        }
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
            p.t += dt
            if (p.t >= p.duration) arrived.add(p)
        }
        for (p in arrived) arrive(p)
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
        if (forced == Outcome.MISS) {
            outcome = Outcome.MISS
        } else if (forced == Outcome.REFLECT) {
            outcome = Outcome.REFLECT
            reflection = p.reflectedCopy(newId(), p.spell.travelTime * 0.85f)
            projectiles.add(reflection)
        } else if (physical && (d.shield > 0f || d.vortex > 0f || (d.mirrorCharges > 0 && d.mirrorTime > 0f))) {
            // Fire breath and dives can't be reflected: any defense just blocks them.
            if (d.shield > 0f) d.shield = 0f else if (d.vortex > 0f) d.vortex = 0f else d.mirrorCharges--
            outcome = Outcome.BLOCK
        } else if ((d.mirrorCharges > 0 && d.mirrorTime > 0f) || d.vortex > 0f) {
            if (d.mirrorCharges > 0 && d.mirrorTime > 0f) d.mirrorCharges-- else d.vortex = 0f
            outcome = Outcome.REFLECT
            reflection = p.reflectedCopy(newId(), p.spell.travelTime * 0.85f)
            projectiles.add(reflection)
        } else if (d.shield > 0f) {
            d.shield = 0f
            when {
                p.kind == ShotKind.BIG_STRIKE -> outcome = Outcome.BLOCK
                p.has(Spell.LIGHTNING) -> { outcome = Outcome.PIERCE; damage = base * Spell.LIGHTNING_PIERCE }
                p.has(Spell.METEOR) -> { outcome = Outcome.PIERCE; damage = base * Spell.METEOR_SHIELD_PIERCE }
                else -> outcome = Outcome.BLOCK
            }
        } else {
            outcome = Outcome.HIT
            damage = base
            if (p.has(Spell.ICE)) d.slow = Spell.ICE_SLOW_DURATION
            if (p.combo == Combo.SHATTER && d.slow > 0f) {
                damage *= 1f + Combo.SHATTER_BONUS * p.comboK
                shatter = true
            }
        }
        applyDamage(target, damage)
        events.add(GameEvent.Impact(p, target, outcome, damage, reflection, shatter))
        if (target == Side.ME && net != null) net.sendImpact(p.id, outcome, damage, reflection?.id ?: -1)
    }

    private fun applyDamage(target: Side, damage: Float, flash: Boolean = true) {
        if (damage <= 0f) return
        val w = wizard(target)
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
            foe.hp <= 0f -> Side.FOE
            else -> return
        }
        knockout(loser)
        net?.sendGameOver(hostWon = loser == Side.FOE)
    }

    private fun knockout(loser: Side) {
        if (_phase.value == Phase.KO || _phase.value == Phase.OVER) return
        _winner.value = loser.other
        _phase.value = Phase.KO
        koTimer = KO_SECONDS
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
            reflection = p.reflectedCopy(newProjId, spell.travelTime * 0.85f)
            reflection.t = min(latency, reflection.duration * 0.5f)
            projectiles.add(reflection)
            if (foe.mirrorCharges > 0) foe.mirrorCharges-- else foe.vortex = 0f
        }
        if (outcome == Outcome.BLOCK || outcome == Outcome.PIERCE) foe.shield = 0f
        applyDamage(Side.FOE, damage)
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
        /** Named combos triggered by a dual cast are this much stronger. */
        const val DUAL_COMBO_K = 1.5f
        const val DUAL_COOLDOWN = 3f
        /** Flight time of a spell aimed at a boss skull. */
        const val SKULL_SHOT_TIME = 0.4f
    }
}
