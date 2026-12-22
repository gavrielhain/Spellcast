package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlin.math.max
import kotlin.math.min

/** A meter under the boss: a label, a 0..1 value and its color ([danger] makes it flash). */
class Gauge(val label: String, val value: Float, val color: Int, val danger: Boolean = false)

/** What the scene shows of a later world's mechanic: a meter under the boss and a badge over it. */
interface WorldHud {
    /** A meter under the boss, or null. */
    val gauge: Gauge? get() = null
    /** A short status over the boss's head ("🛡 ×2"), or null. */
    val badge: String? get() = null
}

/**
 * Shared tools for the bosses of the later worlds (chapter 10 on): [ExpansionMech]'s lane
 * targets, the [WorldHud] drawn by the scene without per-boss code, and a rate-limited pop-up.
 */
abstract class WorldMech(b: BossBrain) : ExpansionMech(b), WorldHud {
    /** Seconds before the same pop-up text may show again. */
    internal var popCooldown = 0f

    /** [pop], at most once every [every] seconds (for texts on every hit). */
    protected fun popOnce(text: String, color: Int, every: Float = 1.4f) {
        if (popCooldown > 0f) return
        popCooldown = every
        pop(text, color)
    }

    /** Call from [update]. */
    protected fun tickWorld(dt: Float) {
        popCooldown = max(0f, popCooldown - dt)
        updateTargets(dt)
    }

    protected fun chance(p: Float) = GameRandom.nextFloat() < p

    override fun reset() { super.reset(); popCooldown = 0f }
}

// ----------------------------------------------------------------------
// Chapter 10: the Clockwork Factory
// ----------------------------------------------------------------------

/** 55. Winds up toys in the side lanes; a toy whose fuse runs out charges at you and explodes. */
class TinkerMech(b: BossBrain) : WorldMech(b) {
    override val defenseChance get() = 0.12f
    override fun cadence() = 2.6f to 3.2f
    override fun drawTime() = 0.45f
    override fun firstSpecial() = 5f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 10f, 1.05f, ShotKind.BOLT) }

    override fun startSpecial(): Boolean {
        if (spawnTarget(MechTarget.Kind.TOY, TOY_HP) != null) {
            pop(tr(R.string.w10_toy_wound), 0xFFFFC070.toInt())
            brain.bark(listOf(tr(R.string.w10_tinker_bark0), tr(R.string.w10_tinker_bark1)).random(GameRandom))
        }
        brain.nextSpecialIn(TOY_EVERY + GameRandom.nextFloat() * 2f)
        return false
    }

    override fun update(dt: Float) {
        tickWorld(dt)
        if (engine.phase.value != Phase.FIGHT) return
        for (t in targets) if (t.alive && t.age >= FUSE) {
            // The fuse ran out: the toy charges at the player.
            t.hp = 0f
            brain.cast(Spell.FIREBALL, TOY_DAMAGE, 0.9f, ShotKind.SPRING, curve = 0f, lane = t.lane, mana = 0f)
            pop(tr(R.string.w10_toy_charges), 0xFFFF8A4A.toInt())
        }
    }

    override fun onPlayerHit(p: Projectile): Outcome? = hitTarget(p)

    override fun onTargetDown(t: MechTarget) = pop(tr(R.string.w10_toy_broken), 0xFFFFE08A.toInt())

    companion object {
        const val TOY_HP = 14f
        const val FUSE = 7f
        const val TOY_EVERY = 10f
        const val TOY_DAMAGE = 12f
    }
}

/** 56. Cold, his plates swallow spells; fire heats the boiler (more damage); full pressure vents a steam blast. */
class SteamGolemMech(b: BossBrain) : WorldMech(b) {
    /** 0..1 boiler heat: the damage he takes grows with it, and at 1 he vents. */
    var heat = START_HEAT
        internal set
    override val defenseChance get() = 0.12f
    override fun cadence() = 2.9f to 3.5f
    override fun fire(s: Spell) {
        brain.cast(Spell.FIREBALL, 11.5f, 1.3f, ShotKind.STEAM)
        heat = min(1f, heat + 0.03f)
    }

    override val gauge get() = Gauge(tr(R.string.w10_pressure), heat, 0xFFFFA040.toInt(), heat > 0.8f)

    override fun update(dt: Float) {
        tickWorld(dt)
        if (engine.phase.value != Phase.FIGHT || brain.special != null) return
        if (heat >= 1f) {
            brain.beginSpecial(BossBrain.Special.STEAM_VENT, VENT_CHARGE, tr(R.string.w10_boiler_vent))
            brain.bark(listOf(tr(R.string.w10_boiler_bark0), tr(R.string.w10_boiler_bark1)).random(GameRandom))
        } else heat = max(0f, heat - COOL * dt)
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        brain.cast(Spell.FIREBALL, VENT_DAMAGE, 0.7f, ShotKind.STEAM, curve = 0f, mana = 0f)
        heat = AFTER_VENT
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (brain.special == BossBrain.Special.STEAM_VENT) return
        when (spell.element) {
            Element.FIRE -> {
                val was = heat
                heat = min(1f, heat + FIRE_HEAT)
                if (was < HOT && heat >= HOT) pop(tr(R.string.w10_boiler_hot), 0xFFFFB060.toInt())
            }
            Element.ICE -> {
                heat = max(0f, heat - ICE_COOL)
                pop(tr(R.string.w10_boiler_cooled), 0xFF9AE0FF.toInt())
            }
            else -> Unit
        }
    }

    /** Damage factor at this heat: 0.55 cold, 1.5 red hot. */
    fun damageK(): Float = COLD_K + (HOT_K - COLD_K) * heat

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val k = damageK()
        if (k >= 1.2f) brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (k - 1f))
        else if (k < 0.8f) brain.cue(BossBrain.Cue.RESISTED, p.lane)
        return damage * k
    }

    override fun counterSpell(): Spell? = if (heat < 0.55f) Spell.FIREBALL else null
    override fun avoid(): Set<Spell> = setOf(Spell.ICE)

    override fun reset() { super.reset(); heat = START_HEAT }

    companion object {
        const val START_HEAT = 0.15f
        const val COOL = 0.035f
        const val FIRE_HEAT = 0.15f
        const val ICE_COOL = 0.3f
        const val HOT = 0.6f
        const val COLD_K = 0.5f
        const val HOT_K = 1.25f
        const val VENT_CHARGE = 1.7f
        const val VENT_DAMAGE = 20f
        const val AFTER_VENT = 0.3f
    }
}

/** 57. Spins to a melody: spells that land on the beat hit hard, the rest glance off. */
class MusicBoxMech(b: BossBrain) : WorldMech(b) {
    override val defenseChance get() = 0.1f
    override fun cadence() = 2.5f to 3.0f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 11.5f, 1.25f, ShotKind.CHIME) }

    /** 0..1 through the current beat (0 = the beat). */
    fun beatPhase(at: Float = brain.fightTime): Float = (at % PERIOD) / PERIOD
    /** She faces you right after each beat. */
    fun open(at: Float = brain.fightTime): Boolean = at % PERIOD < OPEN

    override val gauge get() = Gauge(tr(R.string.w10_beat), if (open()) 1f else beatPhase(), if (open()) 0xFFFFE070.toInt() else 0xFFFF9AC8.toInt())

    override fun update(dt: Float) = tickWorld(dt)

    override fun damageToBoss(p: Projectile, damage: Float): Float = if (open()) {
        brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (ON_BEAT_K - 1f))
        damage * ON_BEAT_K
    } else {
        popOnce(tr(R.string.w10_glanced), 0xFFE0C0D8.toInt())
        damage * OFF_BEAT_K
    }

    /** A smart player times the spell to arrive on the beat. */
    override fun holdFire(): Boolean = !open(brain.fightTime + ARRIVAL)

    companion object {
        const val PERIOD = 2.4f
        const val OPEN = 0.9f
        const val ON_BEAT_K = 1.3f
        const val OFF_BEAT_K = 0.45f
        /** About how long a basic attack flies. */
        const val ARRIVAL = 1.0f
    }
}

/** 58. Forges armor plates onto himself (up to three); every lightning hit cracks one. */
class ForgemasterMech(b: BossBrain) : WorldMech(b) {
    var plates = 0
        internal set
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 6f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 13.5f, 1.35f, ShotKind.INGOT) }

    override val badge get() = if (plates > 0) "🛡 " + ltr("×$plates") else null

    override fun startSpecial(): Boolean {
        if (plates >= MAX_PLATES) { brain.nextSpecialIn(4f); return false }
        brain.beginSpecial(BossBrain.Special.FORGE, FORGE_TIME, tr(R.string.w10_forging))
        brain.bark(listOf(tr(R.string.w10_forge_bark0), tr(R.string.w10_forge_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        plates = min(MAX_PLATES, plates + 1)
        brain.cue(BossBrain.Cue.ARMOR)
        pop(tr(R.string.w10_armor_plate), 0xFFFFA060.toInt())
        brain.nextSpecialIn(FORGE_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) = tickWorld(dt)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val k = 1f - PLATE_K * plates
        if (plates > 0 && basicOf(p) == Spell.LIGHTNING) {
            plates--
            brain.cue(BossBrain.Cue.ARMOR_BROKEN, p.lane)
            pop(tr(R.string.w10_plate_cracked), 0xFFE6F6FF.toInt())
        } else if (plates > 0) brain.cue(BossBrain.Cue.RESISTED, p.lane)
        return damage * k
    }

    override fun counterSpell(): Spell? = if (plates >= 1) Spell.LIGHTNING else null

    override fun reset() { super.reset(); plates = 0 }

    companion object {
        const val MAX_PLATES = 3
        const val PLATE_K = 0.25f
        const val FORGE_TIME = 1.6f
        const val FORGE_EVERY = 7f
    }
}

/** 59. The clock door opens every few seconds: hit it then to reset the hour; otherwise it strikes the hour. */
class CuckooOwlMech(b: BossBrain) : WorldMech(b) {
    var hour = 1
        internal set
    internal var stunned = 0f
    private val doorOpen get() = brain.special == BossBrain.Special.CLOCK_DOOR
    override val defends get() = !doorOpen && stunned <= 0f
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 6f
    override fun chooseAttack(): Spell? = if (stunned > 0f) null else Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 14f, 1.3f, ShotKind.CHIME) }

    override val badge get() = "🔔 " + ltr("×$hour")

    override fun startSpecial(): Boolean {
        if (stunned > 0f) { brain.nextSpecialIn(1f); return false }
        brain.beginSpecial(BossBrain.Special.CLOCK_DOOR, DOOR_TIME, tr(R.string.w10_door_open))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        when (sp) {
            // The door closed and nobody hit it: it strikes the hour.
            BossBrain.Special.CLOCK_DOOR -> {
                brain.beginSpecial(BossBrain.Special.CHIME, CHIME_CHARGE, tr(R.string.w10_hour_x, hour))
                brain.bark(listOf(tr(R.string.w10_cuckoo_bark0), tr(R.string.w10_cuckoo_bark1)).random(GameRandom))
            }
            BossBrain.Special.CHIME -> {
                val n = hour
                for (i in 0 until n) brain.later(i * 0.22f) {
                    brain.cast(Spell.FIREBALL, BELL_DAMAGE, 0.9f, ShotKind.CHIME, curve = (i % 3 - 1) * 0.6f, mana = 0f)
                }
                hour = min(MAX_HOUR, hour + 1)
                brain.nextSpecialIn(DOOR_EVERY + GameRandom.nextFloat() * 2f)
            }
            else -> Unit
        }
    }

    override fun update(dt: Float) {
        tickWorld(dt)
        stunned = max(0f, stunned - dt)
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (!doorOpen) return damage
        brain.cancelSpecial()
        hour = 1
        stunned = STUN_TIME
        brain.cue(BossBrain.Cue.DAZED)
        pop(tr(R.string.w10_door_hit), 0xFFFFE6A0.toInt())
        brain.nextSpecialIn(DOOR_EVERY + GameRandom.nextFloat() * 2f)
        return damage * DOOR_K
    }

    override fun counterSpell(): Spell? = if (doorOpen) Spell.FIREBALL else null

    override fun reset() { super.reset(); hour = 1; stunned = 0f }

    companion object {
        const val DOOR_TIME = 2.2f
        const val DOOR_EVERY = 8f
        const val CHIME_CHARGE = 0.9f
        const val BELL_DAMAGE = 8f
        const val MAX_HOUR = 6
        const val STUN_TIME = 2.5f
        const val DOOR_K = 1.3f
    }
}

/**
 * 60. The Grand Clockmaker: 1) two great gears power his shield; 2) overclock, he speeds up
 * and ice slows him down; 3) both together.
 */
class GrandClockmakerMech(b: BossBrain) : PhasedMech(b, listOf(P2, P3)), WorldHud {
    internal var started = false
    /** 0..1: how far he has sped up (phases 2-3). */
    var overclock = 0f
        internal set
    internal var cogTimer = 0f
    internal var popCooldown = 0f
    override val defenseChance get() = 0.15f
    override fun cadence(): Pair<Float, Float> {
        val k = if (stage >= 2) overclock else 0f
        return (3.0f - 1.3f * k) to (3.5f - 1.4f * k)
    }
    override fun firstSpecial() = 999f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 10f, 1.3f, ShotKind.BOLT) }

    override val gauge: Gauge? get() = if (stage >= 2) Gauge(tr(R.string.w10_overclock), overclock, 0xFFFFD080.toInt(), overclock > 0.8f) else null

    override fun onPhase(n: Int) {
        if (n == 2) {
            targets.forEach { it.hp = 0f }
            overclock = 0.2f
            brain.bark(tr(R.string.w10_clock_bark0))
            brain.warn(tr(R.string.w10_clock_phase2), 2.5f)
        } else {
            spawnTarget(MechTarget.Kind.COG, COG_HP)
            cogTimer = COG_EVERY
            brain.bark(tr(R.string.w10_clock_bark2))
            brain.warn(tr(R.string.w10_clock_phase3), 2.5f)
        }
    }

    override fun update(dt: Float) {
        updateTargets(dt)
        popCooldown = max(0f, popCooldown - dt)
        if (!started && engine.phase.value == Phase.FIGHT) {
            started = true
            spawnTarget(MechTarget.Kind.COG, COG_HP)
            spawnTarget(MechTarget.Kind.COG, COG_HP)
            brain.later(1.3f) { brain.warn(tr(R.string.w10_gears_shield), 2.5f) }
        }
        checkPhase()
        if (engine.phase.value != Phase.FIGHT) return
        // Once every gear is broken, one comes back after a while (not in phase 2).
        if (stage != 2 && aliveTargets == 0) {
            cogTimer -= dt
            if (cogTimer <= 0f) {
                cogTimer = if (stage == 1) COG_EVERY else COG_EVERY_P3
                spawnTarget(MechTarget.Kind.COG, COG_HP)
                brain.bark(tr(R.string.w10_clock_bark1))
            }
        } else cogTimer = if (stage == 1) COG_EVERY else COG_EVERY_P3
        if (stage >= 2 && brain.special == null) {
            overclock = min(1f, overclock + (if (stage == 2) RISE else RISE * 0.8f) * dt)
            if (overclock >= 1f) brain.beginSpecial(BossBrain.Special.OVERCLOCK, BURST_CHARGE, tr(R.string.w10_clock_burst))
        }
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        for (i in 0 until BURST_SHOTS) brain.later(i * 0.2f) {
            brain.cast(Spell.FIREBALL, BURST_DAMAGE, 0.85f, ShotKind.BOLT, curve = (i % 3 - 1) * 0.5f, mana = 0f)
        }
        overclock = AFTER_BURST
    }

    override fun onPlayerHit(p: Projectile): Outcome? = if (stage != 2) hitTarget(p) else null

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (stage == 2 || aliveTargets == 0) return damage
        brain.cue(BossBrain.Cue.RESISTED, p.lane, damage * GUARDED_K)
        return damage * GUARDED_K
    }

    override fun onTargetDown(t: MechTarget) {
        if (aliveTargets == 0 && popCooldown <= 0f) {
            popCooldown = 3f
            pop(tr(R.string.w10_shield_down), 0xFFFFE08A.toInt())
        }
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (stage < 2 || spell.element != Element.ICE || overclock <= 0.05f || brain.special == BossBrain.Special.OVERCLOCK) return
        overclock = max(0f, overclock - ICE_SLOW)
        brain.cue(BossBrain.Cue.SUCCESS)
        pop(tr(R.string.w10_slowed), 0xFF9AE0FF.toInt())
    }

    override fun counterSpell(): Spell? = if (stage >= 2 && overclock > 0.5f) Spell.ICE else null

    override fun reset() { super.reset(); started = false; overclock = 0f; cogTimer = 0f; popCooldown = 0f }

    companion object {
        const val P2 = 0.66f
        const val P3 = 0.33f
        const val COG_HP = 30f
        const val COG_EVERY = 20f
        const val COG_EVERY_P3 = 15f
        const val GUARDED_K = 0.55f
        const val RISE = 0.07f
        const val ICE_SLOW = 0.45f
        const val BURST_CHARGE = 1.4f
        const val BURST_SHOTS = 5
        const val BURST_DAMAGE = 6f
        const val AFTER_BURST = 0.35f
    }
}
