package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlin.math.max
import kotlin.math.sin

// ----------------------------------------------------------------------
// Chapter 12: the Cursed Circus
// ----------------------------------------------------------------------

/**
 * Shared acts of the circus bosses, in plain fields so a saved fight restores them: swaying
 * along a wire (the boss moves all the time: aim ahead), lucky and trap balloons in the side
 * lanes, swallowing fire, and lifting a great dumbbell that enough damage makes him drop.
 */
abstract class CircusMech(b: BossBrain, markers: List<Float> = emptyList()) : PhasedMech(b, markers), WorldHud {
    internal var popCooldown = 0f

    protected fun popOnce(text: String, color: Int, every: Float = 1.4f) {
        if (popCooldown > 0f) return
        popCooldown = every
        pop(text, color)
    }

    protected fun chance(p: Float) = GameRandom.nextFloat() < p

    override fun onPhase(n: Int) {}

    // ---------------- The high wire ----------------

    /** Whether the boss walks the wire now. */
    var swaying = false
        internal set
    /** Where along its swing the boss is (radians). */
    var swayPhase = 0f
        internal set
    /** Seconds the boss stands still after a hit. */
    var wobble = 0f
        internal set
    protected open val swayAmp: Float get() = 1f
    /** Radians a second (2π / speed = one swing there and back). */
    protected open val swaySpeed: Float get() = 1.05f
    /** The lane the boss stands in now. */
    val swayLane: Float get() = if (swaying) swayAmp * sin(swayPhase) else 0f

    protected fun startSway() {
        swaying = true
        brain.figures.clear()
        brain.figures.add(BossFigure(swayLane, true).also { it.appear = 1f })
    }

    protected fun stopSway() {
        swaying = false
        wobble = 0f
        brain.figures.clear()
    }

    /** The lane the boss will stand in after [seconds]. */
    fun laneIn(seconds: Float): Float {
        if (!swaying) return 0f
        val moving = max(0f, seconds - wobble)
        val still = brain.special == BossBrain.Special.LIFT
        return swayAmp * sin(swayPhase + if (still) 0f else swaySpeed * moving)
    }

    private fun tickSway(dt: Float) {
        if (!swaying) return
        if (wobble > 0f) wobble = max(0f, wobble - dt)
        else if (brain.special != BossBrain.Special.LIFT) swayPhase = (swayPhase + swaySpeed * dt) % (2f * Math.PI.toFloat())
        val f = brain.figures.firstOrNull() ?: BossFigure(swayLane, true).also { brain.figures.add(it) }
        f.lane = swayLane
        f.alive = true
    }

    /** A hit on the wire: she wobbles and stands still for a moment. */
    protected fun wobbleOnHit() {
        if (!swaying || wobble > 0f) return
        wobble = WOBBLE_TIME
        brain.cue(BossBrain.Cue.WOBBLE, swayLane)
        popOnce(tr(R.string.w12_wobble), 0xFFFFE08A.toInt())
    }

    // ---------------- Balloons ----------------

    protected fun releaseBalloon(redChance: Float): Boolean {
        val red = chance(redChance)
        val t = spawnTarget(if (red) MechTarget.Kind.BALLOON_RED else MechTarget.Kind.BALLOON_BLACK, BALLOON_HP) ?: return false
        t.age = 0f
        return true
    }

    private fun tickBalloons() {
        for (t in targets) if (t.alive && t.age >= BALLOON_LIFE) {
            t.hp = 0f
            if (t.kind == MechTarget.Kind.BALLOON_RED) {
                engine.healFoe(GRAB_HEAL)
                brain.cue(BossBrain.Cue.LIFESTEAL, t.lane, GRAB_HEAL)
                pop(tr(R.string.w12_balloon_grabbed), 0xFFFF8A8A.toInt())
            } else if (t.kind == MechTarget.Kind.BALLOON_BLACK) {
                popOnce(tr(R.string.w12_balloon_away), 0xFFB0B0C0.toInt())
            }
        }
    }

    override fun onTargetDown(t: MechTarget) {
        when (t.kind) {
            MechTarget.Kind.BALLOON_RED -> {
                engine.damageBoss(RED_BOOM)
                brain.cue(BossBrain.Cue.BALLOON_BOOM, t.lane, RED_BOOM)
                pop(tr(R.string.w12_red_pop), 0xFFFFC04A.toInt())
            }
            MechTarget.Kind.BALLOON_BLACK -> {
                brain.cue(BossBrain.Cue.BALLOON_TRAP, t.lane)
                brain.cast(Spell.FIREBALL, TRAP_DAMAGE, 0.55f, ShotKind.CONFETTI, curve = 0f, lane = t.lane, mana = 0f)
                pop(tr(R.string.w12_black_pop), 0xFFB070FF.toInt())
            }
            else -> Unit
        }
    }

    // ---------------- Fire swallowing ----------------

    /** Whether fire spells feed the boss now. */
    internal var swallowsFire = false
    /** Seconds his torches stay out (ice douses them). */
    var doused = 0f
        internal set

    /** Fire is swallowed (heals, no damage); null when the spell isn't fire. */
    protected fun swallow(p: Projectile, damage: Float): Float? {
        if (!swallowsFire || doused > 0f || basicOf(p) != Spell.FIREBALL) return null
        engine.healFoe(damage * SWALLOW_HEAL)
        brain.cue(BossBrain.Cue.SWALLOWED, p.lane, damage * SWALLOW_HEAL)
        popOnce(tr(R.string.w12_swallowed), 0xFFFF9A40.toInt())
        return 0f
    }

    // ---------------- The great lift ----------------

    /** Damage taken during the current lift. */
    var liftDamage = 0f
        internal set
    /** Seconds dazed after dropping the dumbbell on himself. */
    var stunned = 0f
        internal set
    val lifting: Boolean get() = brain.special == BossBrain.Special.LIFT

    protected fun startLift(seconds: Float) {
        liftDamage = 0f
        brain.beginSpecial(BossBrain.Special.LIFT, seconds, tr(R.string.w12_lift))
    }

    /** Call from [damageToBoss]: during a lift he takes more and may drop it. */
    protected fun liftHit(p: Projectile, damage: Float, dropAt: Float): Float {
        if (!lifting) return damage
        val d = damage * LIFT_K
        liftDamage += d
        brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, d - damage)
        if (liftDamage >= dropAt) {
            brain.cancelSpecial()
            brain.nextSpecialIn(DROP_PAUSE + GameRandom.nextFloat() * 2f)
            stunned = STUN_TIME
            brain.cue(BossBrain.Cue.LIFT_DROPPED)
            brain.cue(BossBrain.Cue.DAZED)
            pop(tr(R.string.w12_dropped), 0xFFFFE08A.toInt())
            brain.later(0.1f) { engine.damageBoss(DROP_SELF) }
        }
        return d
    }

    protected fun slam(damage: Float) {
        brain.cast(Spell.FIREBALL, damage, 0.8f, ShotKind.DUMBBELL, curve = 0f, lane = swayLane, mana = 0f)
        pop(tr(R.string.w12_slam), 0xFFFF8A4A.toInt())
    }

    protected fun liftGauge(dropAt: Float): Gauge? =
        if (lifting) Gauge(tr(R.string.w12_lift_meter), liftDamage / dropAt, 0xFFFFC04A.toInt(), brain.charge > 0.7f) else null

    // ---------------- Shared ----------------

    /** Call first from [update]. */
    protected fun tickCircus(dt: Float) {
        popCooldown = max(0f, popCooldown - dt)
        updateTargets(dt)
        if (engine.phase.value != Phase.FIGHT) return
        stunned = max(0f, stunned - dt)
        tickSway(dt)
        tickBalloons()
        if (doused > 0f) {
            doused = max(0f, doused - dt)
            if (doused <= 0f) { brain.cue(BossBrain.Cue.RELIT); popOnce(tr(R.string.w12_relit), 0xFFFFB060.toInt()) }
        }
    }

    override fun onPlayerHit(p: Projectile): Outcome? {
        hitTarget(p)?.let { return it }
        return if (swaying) hitFigures(p) else null
    }

    override val defends: Boolean get() = stunned <= 0f
    override val freeAim: Boolean get() = swaying

    override fun bestLane(): Float? {
        val alive = targets.filter { it.alive }
        alive.firstOrNull { it.kind == MechTarget.Kind.BALLOON_RED }?.let { return it.lane }
        if (alive.isNotEmpty()) return if (swaying) laneIn(LEAD) else 0f
        return if (swaying) laneIn(LEAD) else null
    }

    // Fire feeds him, and relights doused torches.
    override fun avoid(): Set<Spell> = if (swallowsFire) setOf(Spell.FIREBALL) else emptySet()

    override fun reset() {
        super.reset()
        popCooldown = 0f
        swaying = false; swayPhase = 0f; wobble = 0f
        swallowsFire = false; doused = 0f
        liftDamage = 0f; stunned = 0f
    }

    companion object {
        const val WOBBLE_TIME = 1.6f
        /** About how long a spell flies (where a smart player aims ahead to). */
        const val LEAD = 1.0f
        const val BALLOON_HP = 5f
        const val BALLOON_LIFE = 9f
        const val RED_BOOM = 16f
        const val GRAB_HEAL = 12f
        const val TRAP_DAMAGE = 10f
        const val SWALLOW_HEAL = 0.3f
        const val LIFT_K = 1.25f
        const val STUN_TIME = 3f
        const val DROP_SELF = 14f
        /** Seconds before the next lift after dropping one. */
        const val DROP_PAUSE = 10f
    }
}

/** 67. Sways along the high wire without stopping: aim ahead of her. A hit makes her wobble. */
class TightropeMech(b: BossBrain) : CircusMech(b) {
    internal var started = false
    override val defenseChance get() = 0.1f
    override fun cadence() = 2.6f to 3.2f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 12.5f, 1.2f, ShotKind.BALL, lane = swayLane) }

    override fun update(dt: Float) {
        tickCircus(dt)
        if (!started && engine.phase.value == Phase.FIGHT) {
            started = true
            startSway()
        }
        if (engine.phase.value == Phase.FIGHT && brain.special == null && chance(dt / 9f)) {
            brain.bark(listOf(tr(R.string.w12_rope_bark0), tr(R.string.w12_rope_bark1)).random(GameRandom))
        }
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val k = if (wobble > 0f) WOBBLE_K else 1f
        wobbleOnHit()
        return damage * k
    }

    override fun reset() { super.reset(); started = false }

    companion object {
        const val WOBBLE_K = 1.1f
    }
}

/** 68. Swallows fire to heal; ice douses his torches (no fire breath, more damage) until fire relights them. */
class FireEaterMech(b: BossBrain) : CircusMech(b) {
    init { swallowsFire = true }
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 7f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 8f, 1.25f, ShotKind.TORCH) }

    override val gauge: Gauge? get() = if (doused > 0f) Gauge(tr(R.string.w12_torches), 1f - doused / DOUSE_TIME, 0xFFFFA040.toInt()) else null
    override val badge: String? get() = if (doused > 0f) "💨" else "🔥"

    override fun startSpecial(): Boolean {
        if (doused > 0f) { brain.nextSpecialIn(2f); return false }
        brain.beginSpecial(BossBrain.Special.FIRE_BREATH, BREATH_CHARGE, tr(R.string.w12_fire_breath))
        brain.bark(listOf(tr(R.string.w12_fire_bark0), tr(R.string.w12_fire_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        for (i in 0 until 3) brain.later(i * 0.12f) {
            brain.cast(Spell.FIREBALL, BREATH_DAMAGE, 0.9f, ShotKind.TORCH, curve = (i - 1) * 0.6f, mana = 0f)
        }
        brain.nextSpecialIn(BREATH_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) = tickCircus(dt)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        swallow(p, damage)?.let { return it }
        val s = basicOf(p)
        if (doused > 0f) {
            if (s == Spell.FIREBALL) {
                // Fire lights the torches again.
                doused = 0f
                brain.cue(BossBrain.Cue.RELIT)
                pop(tr(R.string.w12_relit), 0xFFFFB060.toInt())
                return damage
            }
            brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (DOUSED_K - 1f))
            return damage * DOUSED_K
        }
        if (s == Spell.ICE) {
            doused = DOUSE_TIME
            if (brain.special == BossBrain.Special.FIRE_BREATH) brain.cancelSpecial()
            brain.cue(BossBrain.Cue.DOUSED, p.lane)
            pop(tr(R.string.w12_doused), 0xFF9AE0FF.toInt())
        }
        return damage
    }

    override fun counterSpell(): Spell? = if (doused <= 0f) Spell.ICE else null

    override fun reset() { super.reset(); swallowsFire = true }

    companion object {
        const val DOUSE_TIME = 6f
        const val DOUSED_K = 1.4f
        const val BREATH_CHARGE = 1.3f
        const val BREATH_DAMAGE = 6f
        const val BREATH_EVERY = 8f
    }
}

/** 69. Lets red and black balloons float up in the side lanes: pop the red ones, leave the black ones. */
class BalloonClownMech(b: BossBrain) : CircusMech(b) {
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.7f to 3.3f
    override fun firstSpecial() = 4f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 12.3f, 1.25f, ShotKind.PIE) }

    override fun startSpecial(): Boolean {
        if (releaseBalloon(RED_CHANCE)) {
            pop(tr(R.string.w12_balloons_up), 0xFFFF8AA0.toInt())
            if (chance(0.5f)) brain.bark(listOf(tr(R.string.w12_clown_bark0), tr(R.string.w12_clown_bark1)).random(GameRandom))
        }
        brain.nextSpecialIn(BALLOON_EVERY + GameRandom.nextFloat() * 2f)
        return false
    }

    override fun update(dt: Float) = tickCircus(dt)

    companion object {
        const val RED_CHANCE = 0.6f
        const val BALLOON_EVERY = 5f
    }
}

/** 70. Lifts a giant dumbbell: hit him hard enough during the lift and he drops it on himself. */
class StrongmanMech(b: BossBrain) : CircusMech(b) {
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.9f to 3.5f
    override fun firstSpecial() = 6f
    override fun chooseAttack(): Spell? = if (stunned > 0f) null else Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 12.8f, 1.3f, ShotKind.DUMBBELL) }

    override val gauge: Gauge? get() = liftGauge(DROP_AT)

    override fun startSpecial(): Boolean {
        if (stunned > 0f) { brain.nextSpecialIn(1f); return false }
        startLift(LIFT_TIME)
        brain.bark(listOf(tr(R.string.w12_strong_bark0), tr(R.string.w12_strong_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        slam(SLAM_DAMAGE)
        brain.nextSpecialIn(LIFT_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) = tickCircus(dt)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val d = liftHit(p, damage, DROP_AT)
        if (stunned > 0f && !lifting) {
            brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, d * (STUNNED_K - 1f))
            return d * STUNNED_K
        }
        return d
    }

    override fun counterSpell(): Spell? = if (lifting) Spell.LIGHTNING else null

    companion object {
        const val LIFT_TIME = 4f
        const val LIFT_EVERY = 8f
        const val DROP_AT = 28f
        const val SLAM_DAMAGE = 24f
        const val STUNNED_K = 1.2f
    }
}

/** 71. Blindfolded, she throws only at the sound of spells; without the blindfold the light dazzles her. */
class KnifeThrowerMech(b: BossBrain) : CircusMech(b) {
    /** Seconds left blindfolded (0 = she sees). */
    var blind = 0f
        internal set
    internal var seeing = FIRST_BLIND
    /** Seconds dazzled after taking the blindfold off. */
    var dazzled = 0f
        internal set
    override val defends: Boolean get() = blind <= 0f && dazzled <= 0f
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.6f to 3.2f
    override fun chooseAttack(): Spell? = if (blind > 0f) null else Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 8.5f, 1.15f, ShotKind.KNIFE) }

    override val gauge: Gauge? get() = if (blind > 0f) Gauge(tr(R.string.w12_blind_meter), blind / BLIND_TIME, 0xFFB070FF.toInt()) else null
    override val badge: String? get() = if (blind > 0f) "🙈" else if (dazzled > 0f) "✨" else null

    override fun update(dt: Float) {
        tickCircus(dt)
        if (engine.phase.value != Phase.FIGHT) return
        dazzled = max(0f, dazzled - dt)
        if (blind > 0f) {
            blind -= dt
            if (blind <= 0f) {
                blind = 0f
                seeing = SEE_TIME + GameRandom.nextFloat() * 2f
                dazzled = DAZZLE_TIME
                brain.cue(BossBrain.Cue.BLINDFOLD_OFF)
                pop(tr(R.string.w12_dazzled), 0xFFFFF0A0.toInt())
                brain.delayAttack(DAZZLE_TIME)
            }
        } else if (brain.special == null) {
            seeing -= dt
            if (seeing <= 0f) {
                blind = BLIND_TIME
                brain.cue(BossBrain.Cue.BLINDFOLD_ON)
                brain.warn(tr(R.string.w12_blindfold), 2.2f)
                brain.bark(listOf(tr(R.string.w12_knife_bark0), tr(R.string.w12_knife_bark1)).random(GameRandom))
            }
        }
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (blind <= 0f) return
        // She throws at the sound.
        brain.later(HEAR_DELAY) { brain.cast(Spell.FIREBALL, HEARD_DAMAGE, 0.6f, ShotKind.KNIFE, curve = 0f, mana = 0f) }
        brain.cue(BossBrain.Cue.FORESEEN)
        popOnce(tr(R.string.w12_heard), 0xFFE0C0FF.toInt(), 1f)
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (dazzled > 0f) {
            brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (DAZZLED_K - 1f))
            return damage * DAZZLED_K
        }
        return damage
    }

    override fun holdFire(): Boolean = blind > 0.8f

    override fun reset() { super.reset(); blind = 0f; seeing = FIRST_BLIND; dazzled = 0f }

    companion object {
        const val FIRST_BLIND = 7f
        const val BLIND_TIME = 6f
        const val SEE_TIME = 7f
        const val DAZZLE_TIME = 2.2f
        const val DAZZLED_K = 1.45f
        const val HEARD_DAMAGE = 4f
        const val HEAR_DELAY = 0.25f
    }
}

/**
 * 72. The Ringmaster: 1) on the high wire; 2) balloon time, swallowing fire; 3) the wire and the
 * great lift together.
 */
class RingmasterMech(b: BossBrain) : CircusMech(b, listOf(P2, P3)) {
    internal var started = false
    override val swayAmp: Float get() = 0.9f
    override val swaySpeed: Float get() = if (stage == 3) 1.15f else 0.95f
    override val defenseChance get() = 0.15f
    override fun cadence() = if (stage == 3) 2.6f to 3.1f else 2.8f to 3.4f
    override fun firstSpecial() = 999f
    override fun chooseAttack(): Spell? = if (stunned > 0f) null else Spell.FIREBALL
    override fun fire(s: Spell) {
        val kind = when (stage) { 1 -> ShotKind.KNIFE; 2 -> ShotKind.CONFETTI; else -> ShotKind.TORCH }
        brain.cast(Spell.FIREBALL, 12f, 1.25f, kind, lane = swayLane)
    }

    override val gauge: Gauge? get() = liftGauge(DROP_AT)

    override fun onPhase(n: Int) {
        if (n == 2) {
            stopSway()
            swallowsFire = true
            brain.nextSpecialIn(1.5f)
            brain.bark(tr(R.string.w12_ring_bark0))
            brain.warn(tr(R.string.w12_ring_phase2), 2.5f)
        } else {
            swallowsFire = false
            targets.forEach { it.hp = 0f }
            startSway()
            brain.nextSpecialIn(4f)
            brain.bark(tr(R.string.w12_ring_bark1))
            brain.warn(tr(R.string.w12_ring_phase3), 2.5f)
        }
    }

    override fun startSpecial(): Boolean {
        return when (stage) {
            2 -> {
                if (releaseBalloon(RED_CHANCE)) pop(tr(R.string.w12_balloons_up), 0xFFFF8AA0.toInt())
                brain.nextSpecialIn(BALLOON_EVERY + GameRandom.nextFloat() * 2f)
                false
            }
            3 -> {
                if (stunned > 0f) { brain.nextSpecialIn(1f); return false }
                startLift(LIFT_TIME)
                true
            }
            else -> false
        }
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        slam(SLAM_DAMAGE)
        brain.nextSpecialIn(LIFT_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) {
        tickCircus(dt)
        if (!started && engine.phase.value == Phase.FIGHT) {
            started = true
            startSway()
        }
        if (engine.phase.value != Phase.FIGHT) return
        checkPhase()
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        swallow(p, damage)?.let { return it }
        val d = liftHit(p, damage, DROP_AT)
        if (!lifting) wobbleOnHit()
        return d
    }

    override fun counterSpell(): Spell? = if (lifting) Spell.LIGHTNING else null

    override fun reset() { super.reset(); started = false }

    companion object {
        const val P2 = 0.66f
        const val P3 = 0.33f
        const val RED_CHANCE = 0.55f
        const val BALLOON_EVERY = 5f
        const val LIFT_TIME = 4f
        const val LIFT_EVERY = 9f
        const val DROP_AT = 34f
        const val SLAM_DAMAGE = 22f
    }
}
