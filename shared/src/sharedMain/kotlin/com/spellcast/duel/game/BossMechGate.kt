package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ----------------------------------------------------------------------
// Chapter 14: the Celestial Gate
// ----------------------------------------------------------------------

/**
 * Shared rules of the gate's guardians, in plain fields so a saved fight restores them:
 * constellations (two stars in the side lanes draw a line that strikes when complete), great
 * arrows that a late shield sends back, scales tipped by fire and ice, a star's rising heat,
 * and a barrier of light that must be broken before the boss can be hurt.
 */
abstract class GateMech(b: BossBrain, markers: List<Float> = emptyList()) : PhasedMech(b, markers), WorldHud {
    internal var popCooldown = 0f

    protected fun popOnce(text: String, color: Int, every: Float = 1.4f, onMe: Boolean = false) {
        if (popCooldown > 0f) return
        popCooldown = every
        pop(text, color, onMe)
    }

    protected fun chance(p: Float) = GameRandom.nextFloat() < p

    override fun onPhase(n: Int) {}

    // ---------------- Constellations ----------------

    /** 0..1 how far the line between two stars has grown. */
    var line = 0f
        internal set
    internal var lineWarned = false

    /** Hangs a star in every free side lane; true if any appeared. */
    protected fun hangStars(): Boolean {
        var any = false
        repeat(2) { spawnTarget(MechTarget.Kind.STAR_NODE, STAR_HP)?.let { it.age = 0f; any = true } }
        if (any) popOnce(tr(R.string.w14_star_up), 0xFFFFF0C0.toInt())
        return any
    }

    private val starsLit: Int get() = targets.count { it.alive && it.kind == MechTarget.Kind.STAR_NODE }

    private fun tickLine(dt: Float) {
        if (starsLit >= 2) {
            if (!lineWarned) {
                lineWarned = true
                brain.warn(tr(R.string.w14_line_forming), 2f)
            }
            line = min(1f, line + dt / LINE_TIME)
            if (line >= 1f) {
                // The constellation is complete: the line strikes and the stars go out.
                val lanes = targets.filter { it.alive && it.kind == MechTarget.Kind.STAR_NODE }.map { it.lane }
                for (t in targets) if (t.alive && t.kind == MechTarget.Kind.STAR_NODE) t.hp = 0f
                brain.cue(BossBrain.Cue.LINE_STRUCK)
                pop(tr(R.string.w14_line_struck), 0xFFFFE08A.toInt())
                lanes.forEachIndexed { i, l ->
                    brain.later(i * 0.15f) { brain.cast(Spell.FIREBALL, LINE_DAMAGE / 2f, 0.7f, ShotKind.COMET, curve = 0f, lane = l, mana = 0f) }
                }
                line = 0f
                lineWarned = false
            }
        } else {
            line = 0f
            lineWarned = false
            // A lone star fades away.
            for (t in targets) if (t.alive && t.kind == MechTarget.Kind.STAR_NODE && t.age > LONE_STAR) t.hp = 0f
        }
    }

    override fun onTargetDown(t: MechTarget) {
        if (t.kind != MechTarget.Kind.STAR_NODE) return
        // One star down breaks the line; the other goes dark with it.
        for (o in targets) if (o.alive && o.kind == MechTarget.Kind.STAR_NODE) o.hp = 0f
        if (line > 0f) {
            brain.cue(BossBrain.Cue.LINE_BROKEN, t.lane)
            popOnce(tr(R.string.w14_line_broken), 0xFFB0FFB0.toInt(), 1f)
        }
        line = 0f
        lineWarned = false
    }

    protected fun lineGauge(): Gauge? =
        if (line > 0f) Gauge(tr(R.string.w14_line_forming), line, 0xFFFFE08A.toInt(), line > 0.7f) else null

    // ---------------- Great arrows ----------------

    /** Fight time of the player's last shield (a parry needs a late one). */
    internal var shieldAt = -99f
    /** Arrows sent back this fight. */
    var parries = 0
        internal set

    protected fun aim() {
        brain.beginSpecial(BossBrain.Special.AIM, AIM_TIME, tr(R.string.w14_aiming))
    }

    /** Id of the great arrow in flight (-1 = none): only it can be sent back. */
    internal var bigArrow = -1

    protected fun loose() {
        bigArrow = brain.cast(Spell.FIREBALL, ARROW_DAMAGE, ARROW_TRAVEL, ShotKind.STAR_ARROW, curve = 0f, mana = 0f)?.id ?: -1
    }

    private fun arrowBlocked(p: Projectile, outcome: Outcome) {
        if (p.kind != ShotKind.STAR_ARROW || p.id != bigArrow || outcome != Outcome.BLOCK) return
        bigArrow = -1
        if (brain.fightTime - shieldAt <= PARRY_WINDOW) {
            parries++
            brain.later(0.25f) { engine.damageBoss(PARRY_DAMAGE) }
            brain.cue(BossBrain.Cue.PARRIED, 0f, PARRY_DAMAGE)
            pop(tr(R.string.w14_parried), 0xFFFFF08A.toInt(), onMe = true)
        } else popOnce(tr(R.string.w14_too_early), 0xFFB0B0C0.toInt(), 1f, onMe = true)
    }

    // ---------------- The scales ----------------

    /** Fire tips the scales up (+1), ice down (-1). */
    var tilt = 0
        internal set
    open val tipAt: Int get() = TIP

    protected fun weigh(p: Projectile, damage: Float): Float {
        val s = basicOf(p)
        val w = when (s) { Spell.FIREBALL -> 1; Spell.ICE -> -1; else -> 0 }
        if (w == 0) return damage
        val evens = tilt * w < 0
        tilt += w
        if (evens) {
            brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (BALANCE_K - 1f))
            if (tilt == 0) { brain.cue(BossBrain.Cue.BALANCED); popOnce(tr(R.string.w14_balanced), 0xFFB0FFB0.toInt(), 1f) }
            return damage * BALANCE_K
        }
        if (abs(tilt) >= tipAt) {
            // The scales fall: he heals and passes judgment.
            val side = tilt
            tilt = 0
            engine.healFoe(SCALE_HEAL * hpScale)
            brain.cue(BossBrain.Cue.SCALES_FELL, 0f, side.toFloat())
            brain.cue(BossBrain.Cue.LIFESTEAL, 0f, SCALE_HEAL * hpScale)
            pop(tr(R.string.w14_scales_fall), 0xFFFF8A6A.toInt())
            brain.later(0.4f) { brain.cast(Spell.FIREBALL, JUDGMENT_DAMAGE, 0.9f, ShotKind.WEIGHT, curve = 0f, mana = 0f) }
        }
        return damage
    }

    protected fun scalesGauge(): Gauge =
        Gauge(tr(R.string.w14_scales), abs(tilt) / tipAt.toFloat(), 0xFFFFD890.toInt(), abs(tilt) >= tipAt - 1)
    protected fun scalesBadge(): String = "⚖ " + when { tilt > 0 -> "🔥"; tilt < 0 -> "❄"; else -> "=" }
    protected fun scalesCounter(): Spell? = when { tilt > 0 -> Spell.ICE; tilt < 0 -> Spell.FIREBALL; else -> null }
    protected fun scalesAvoid(): Set<Spell> = when {
        tilt >= tipAt - 1 -> setOf(Spell.FIREBALL)
        tilt <= -(tipAt - 1) -> setOf(Spell.ICE)
        else -> emptySet()
    }

    // ---------------- The barrier ----------------

    /** HP of the barrier of light (0 = broken). */
    var barrier = 0f
        internal set
    /** Seconds left with the barrier broken (he is stunned and exposed). */
    var exposed = 0f
        internal set
    internal var sinceHit = 0f
    /**
     * How much tougher this fight's boss is than its base (difficulty and the player's upgrades):
     * fixed-size defenses grow with it, so upgraded spells can't shred them. 1 in a plain fight.
     */
    protected val hpScale: Float get() = (engine.foe.maxHp / brain.boss.maxHp).coerceAtLeast(1f)

    open val barrierMax: Float get() = BARRIER_MAX * hpScale
    val barrierOn: Boolean get() = barrier > 0f

    protected fun raiseBarrier() { barrier = barrierMax; exposed = 0f }
    protected fun dropBarrier() { barrier = 0f; exposed = 0f }

    /** Spells hit the barrier first; null when there is none (the boss takes the hit). */
    protected fun barrierHit(p: Projectile, damage: Float): Float? {
        if (exposed > 0f) {
            brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (EXPOSED_K - 1f))
            return damage * EXPOSED_K
        }
        if (barrier <= 0f) return null
        val d = damage * (if (p.combo != null) COMBO_K else 1f)
        barrier -= d
        sinceHit = 0f
        brain.cue(BossBrain.Cue.BARRIER_HIT, p.lane, d)
        if (barrier <= 0f) {
            barrier = 0f
            exposed = EXPOSED_TIME
            brain.cancelSpecial()
            brain.delayAttack(EXPOSED_TIME)
            brain.cue(BossBrain.Cue.BARRIER_BROKEN)
            brain.cue(BossBrain.Cue.DAZED)
            pop(tr(R.string.w14_barrier_broken), 0xFFFFF08A.toInt())
        }
        return 0f
    }

    private fun tickBarrier(dt: Float) {
        if (exposed > 0f) {
            exposed -= dt
            if (exposed <= 0f) {
                exposed = 0f
                barrier = barrierMax
                brain.cue(BossBrain.Cue.BARRIER_BACK)
                popOnce(tr(R.string.w14_barrier_back), 0xFFE8F0FF.toInt())
            }
        } else if (barrier > 0f) {
            sinceHit += dt
            if (sinceHit > REGEN_AFTER) barrier = min(barrierMax, barrier + REGEN * dt)
        }
    }

    protected fun barrierGauge(): Gauge? = when {
        exposed > 0f -> Gauge(tr(R.string.w14_barrier_broken), exposed / EXPOSED_TIME, 0xFFFFF08A.toInt(), true)
        barrier > 0f -> Gauge(tr(R.string.w14_barrier), barrier / barrierMax, 0xFFE8F0FF.toInt())
        else -> null
    }
    protected fun barrierBadge(): String? = when {
        exposed > 0f -> "💫"
        barrier > 0f -> "🛡 " + ltr("${barrier.toInt()}")
        else -> null
    }

    // ---------------- Shared ----------------

    /** Call first from [update]. */
    protected fun tickGate(dt: Float) {
        popCooldown = max(0f, popCooldown - dt)
        updateTargets(dt)
        if (engine.phase.value != Phase.FIGHT) return
        tickLine(dt)
        tickBarrier(dt)
    }

    override fun onPlayerHit(p: Projectile): Outcome? = hitTarget(p)

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (spell == Spell.SHIELD) shieldAt = brain.fightTime
    }

    override fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) = arrowBlocked(p, outcome)

    override val defends: Boolean get() = exposed <= 0f

    override fun bestLane(): Float? =
        if (starsLit >= 2) targets.filter { it.alive && it.kind == MechTarget.Kind.STAR_NODE }.minByOrNull { it.lane }?.lane else null

    override fun reset() {
        super.reset()
        popCooldown = 0f
        line = 0f; lineWarned = false
        shieldAt = -99f; parries = 0; bigArrow = -1
        tilt = 0
        barrier = 0f; exposed = 0f; sinceHit = 0f
    }

    companion object {
        const val STAR_HP = 5f
        const val LINE_TIME = 4.5f
        const val LONE_STAR = 6f
        const val LINE_DAMAGE = 17f
        const val AIM_TIME = 1.8f
        const val ARROW_DAMAGE = 20f
        const val ARROW_TRAVEL = 0.9f
        /** A shield raised this late before the arrow lands sends it back. */
        const val PARRY_WINDOW = 0.75f
        const val PARRY_DAMAGE = 24f
        const val TIP = 3
        const val BALANCE_K = 1.3f
        const val SCALE_HEAL = 22f
        const val JUDGMENT_DAMAGE = 16f
        const val BARRIER_MAX = 34f
        const val EXPOSED_TIME = 6f
        const val EXPOSED_K = 1.35f
        const val COMBO_K = 1.6f
        const val REGEN_AFTER = 3f
        const val REGEN = 3.5f
    }
}

/** 79. Hangs stars in the side lanes; two stars at once grow a line that strikes when complete. */
class WeaverMech(b: BossBrain) : GateMech(b) {
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 4f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 9.6f, 1.25f, ShotKind.COMET) }

    override val gauge: Gauge? get() = lineGauge()

    override fun startSpecial(): Boolean {
        if (hangStars() && chance(0.5f)) brain.bark(listOf(tr(R.string.w14_weaver_bark0), tr(R.string.w14_weaver_bark1)).random(GameRandom))
        brain.nextSpecialIn(STARS_EVERY + GameRandom.nextFloat() * 2f)
        return false
    }

    override fun update(dt: Float) = tickGate(dt)

    companion object {
        const val STARS_EVERY = 8f
    }
}

/** 80. Draws great arrows of light: a late shield sends them back into her. */
class ArcherMech(b: BossBrain) : GateMech(b) {
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.6f to 3.2f
    override fun firstSpecial() = 6f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 9f, 1.1f, ShotKind.STAR_ARROW) }

    override val badge: String? get() = if (parries > 0) "🏹 " + ltr("×$parries") else null

    override fun startSpecial(): Boolean {
        aim()
        brain.bark(listOf(tr(R.string.w14_archer_bark0), tr(R.string.w14_archer_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        loose()
        brain.nextSpecialIn(AIM_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) = tickGate(dt)

    companion object {
        const val AIM_EVERY = 7f
    }
}

/** 81. Fire and ice tip his scales; tip them too far and he heals and judges. */
class JudgeMech(b: BossBrain) : GateMech(b) {
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 12.4f, 1.25f, ShotKind.WEIGHT) }

    override val gauge: Gauge? get() = scalesGauge()
    override val badge: String? get() = scalesBadge()

    override fun update(dt: Float) {
        tickGate(dt)
        if (engine.phase.value == Phase.FIGHT && brain.special == null && chance(dt / 10f)) {
            brain.bark(listOf(tr(R.string.w14_judge_bark0), tr(R.string.w14_judge_bark1)).random(GameRandom))
        }
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float = weigh(p, damage)

    override fun counterSpell(): Spell? = scalesCounter()
    override fun avoid(): Set<Spell> = scalesAvoid()
}

/** 82. Heats up with every hit (ice cools her); at full heat she bursts in a supernova. */
class NovaMech(b: BossBrain) : GateMech(b) {
    /** 0..1 heat. */
    var heat = 0f
        internal set
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 1f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 9f + 5f * heat, 1.25f, ShotKind.SOLAR) }

    override val gauge: Gauge? get() = Gauge(tr(R.string.w14_heat), heat, 0xFFFF8A3A.toInt(), heat > 0.75f)

    override fun startSpecial(): Boolean {
        if (heat >= 1f) {
            brain.beginSpecial(BossBrain.Special.NOVA_BURST, NOVA_CHARGE, tr(R.string.w14_supernova))
            brain.bark(listOf(tr(R.string.w14_nova_bark0), tr(R.string.w14_nova_bark1)).random(GameRandom))
            return true
        }
        brain.nextSpecialIn(0.4f)
        return false
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        heat = 0f
        brain.cast(Spell.FIREBALL, NOVA_DAMAGE, 0.8f, ShotKind.SOLAR, curve = 0f, mana = 0f)
        brain.nextSpecialIn(0.4f)
    }

    override fun update(dt: Float) {
        tickGate(dt)
        if (engine.phase.value == Phase.FIGHT && brain.special != BossBrain.Special.NOVA_BURST) heat = min(1f, heat + HEAT_CREEP * dt)
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (brain.special == BossBrain.Special.NOVA_BURST) return damage
        when (basicOf(p)) {
            Spell.ICE -> {
                heat = max(0f, heat - ICE_COOL)
                brain.cue(BossBrain.Cue.COOLED, p.lane)
                popOnce(tr(R.string.w14_cooled), 0xFF9AE0FF.toInt())
            }
            Spell.FIREBALL -> heat = min(1f, heat + HEAT_FIRE)
            else -> heat = min(1f, heat + HEAT_HIT)
        }
        return damage
    }

    override fun counterSpell(): Spell? = if (heat >= 0.55f && brain.special == null) Spell.ICE else null
    override fun avoid(): Set<Spell> = if (heat >= 0.6f) setOf(Spell.FIREBALL) else emptySet()

    override fun reset() { super.reset(); heat = 0f }

    companion object {
        const val HEAT_CREEP = 0.025f
        const val HEAT_HIT = 0.09f
        const val HEAT_FIRE = 0.16f
        const val ICE_COOL = 0.3f
        const val NOVA_CHARGE = 2f
        const val NOVA_DAMAGE = 24f
    }
}

/** 83. A barrier of light takes every spell until it breaks; then he is stunned and exposed. */
class GuardianMech(b: BossBrain) : GateMech(b) {
    internal var started = false
    override val defenseChance get() = 0.1f
    override fun cadence() = 2.8f to 3.4f
    override fun chooseAttack(): Spell? = if (exposed > 0f) null else Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 14.5f, 1.25f, ShotKind.LIGHT_SPEAR) }
    override val barrierMax: Float get() = 40f * hpScale

    override val gauge: Gauge? get() = barrierGauge()
    override val badge: String? get() = barrierBadge()

    override fun update(dt: Float) {
        tickGate(dt)
        if (!started && engine.phase.value == Phase.FIGHT) { started = true; raiseBarrier() }
        if (engine.phase.value == Phase.FIGHT && brain.special == null && chance(dt / 10f)) {
            brain.bark(listOf(tr(R.string.w14_guard_bark0), tr(R.string.w14_guard_bark1)).random(GameRandom))
        }
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float = barrierHit(p, damage) ?: damage

    override fun reset() { super.reset(); started = false }
}

/**
 * 84. The Archon of the Gate: 1) the scales; 2) the barrier of light; 3) constellations and great
 * arrows together.
 */
class ArchonMech(b: BossBrain) : GateMech(b, listOf(P2, P3)) {
    internal var starsIn = 0f
    override val defenseChance get() = 0.15f
    override fun cadence() = if (stage == 3) 2.6f to 3.1f else 2.8f to 3.3f
    override fun firstSpecial() = 999f
    override fun chooseAttack(): Spell? = if (exposed > 0f) null else Spell.FIREBALL
    override fun fire(s: Spell) {
        val kind = when (stage) { 1 -> ShotKind.WEIGHT; 2 -> ShotKind.LIGHT_SPEAR; else -> ShotKind.COMET }
        brain.cast(Spell.FIREBALL, 10f, 1.25f, kind)
    }

    override val gauge: Gauge? get() = when (stage) {
        1 -> scalesGauge()
        2 -> barrierGauge()
        else -> lineGauge()
    }
    override val badge: String? get() = when (stage) {
        1 -> scalesBadge()
        2 -> barrierBadge()
        else -> if (parries > 0) "🏹 " + ltr("×$parries") else null
    }

    override fun onPhase(n: Int) {
        if (n == 2) {
            raiseBarrier()
            brain.bark(tr(R.string.w14_archon_bark0))
            brain.warn(tr(R.string.w14_archon_phase2), 2.5f)
        } else {
            dropBarrier()
            starsIn = 2f
            brain.nextSpecialIn(6f)
            brain.bark(tr(R.string.w14_archon_bark1))
            brain.warn(tr(R.string.w14_archon_phase3), 2.5f)
        }
    }

    override fun startSpecial(): Boolean {
        if (stage != 3) return false
        aim()
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        loose()
        brain.nextSpecialIn(11f + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) {
        tickGate(dt)
        if (engine.phase.value != Phase.FIGHT) return
        checkPhase()
        if (stage == 3) {
            starsIn -= dt
            if (starsIn <= 0f) { hangStars(); starsIn = 9f + GameRandom.nextFloat() * 2f }
        }
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float = when (stage) {
        1 -> weigh(p, damage)
        2 -> barrierHit(p, damage) ?: damage
        else -> damage
    }

    override fun counterSpell(): Spell? = if (stage == 1) scalesCounter() else null
    override fun avoid(): Set<Spell> = if (stage == 1) scalesAvoid() else emptySet()

    override fun reset() { super.reset(); starsIn = 0f }

    companion object {
        const val P2 = 0.66f
        const val P3 = 0.33f
    }
}
