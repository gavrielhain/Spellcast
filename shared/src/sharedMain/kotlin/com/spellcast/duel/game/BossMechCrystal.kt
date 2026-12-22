package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ----------------------------------------------------------------------
// Chapter 11: the Crystal Mountains
// ----------------------------------------------------------------------

/**
 * Shared tools of the crystal bosses, kept in plain fields so a saved fight restores them:
 * hopping between lanes (out of reach while moving, cracks show where it comes up), crystals
 * growing at the player's feet (they drink mana; a shield shatters them) and shards that break
 * off the boss (thrown back in a volley; fire melts them).
 */
abstract class CrystalMech(b: BossBrain, markers: List<Float> = emptyList()) : PhasedMech(b, markers), WorldHud {
    internal var popCooldown = 0f
    internal var placed = false

    protected fun popOnce(text: String, color: Int, every: Float = 1.4f) {
        if (popCooldown > 0f) return
        popCooldown = every
        pop(text, color)
    }

    override fun onPhase(n: Int) {}

    // ---------------- Lane hopping ----------------

    /** The lane the boss stands in. */
    var hopLane = 0f
        internal set
    /** The lane it comes up in (while hopping). */
    var nextLane = 0f
        internal set
    /** Seconds until it comes up again (0 = standing). */
    var hopLeft = 0f
        internal set
    var hopTotal = 1f
        internal set
    /** Seconds since it last came up. */
    var landedFor = 99f
        internal set
    val hopping: Boolean get() = hopLeft > 0f

    /** The boss stands as one figure in [hopLane] (so it can stand in any lane). */
    protected fun placeFigure() {
        brain.figures.clear()
        brain.figures.add(BossFigure(hopLane, true).also { it.appear = 1f })
        placed = true
    }

    protected fun startHop(seconds: Float, dig: Boolean) {
        if (!placed) placeFigure()
        val options = LANES.filter { abs(it - hopLane) > 0.1f }
        nextLane = options[GameRandom.nextInt(options.size)]
        hopLeft = seconds
        hopTotal = seconds
        brain.cue(if (dig) BossBrain.Cue.DUG_IN else BossBrain.Cue.TOOK_WING, hopLane)
    }

    /** It comes up in [nextLane]. */
    private fun land() {
        hopLeft = 0f
        hopLane = nextLane
        brain.figures.firstOrNull()?.let { it.lane = hopLane; it.appear = 0f; it.alive = true; it.pop = 0f } ?: placeFigure()
        landedFor = 0f
        brain.cue(BossBrain.Cue.POPPED_UP, hopLane)
        onLanded()
    }

    protected open fun onLanded() {}

    /** Moves the boss back to the center lane at once (a phase change). */
    protected fun standInCenter() {
        hopLeft = 0f
        hopLane = 0f
        nextLane = 0f
        placeFigure()
    }

    private fun tickHop(dt: Float) {
        landedFor += dt
        if (!hopping) return
        hopLeft -= dt
        // The figure sinks out of sight while it moves.
        brain.figures.firstOrNull()?.appear = max(0f, 1f - (hopTotal - hopLeft) * 4f)
        if (hopLeft <= 0f) land()
    }

    /** Spells reaching it while it moves miss. */
    protected fun hitWhileHopping(p: Projectile): Outcome? {
        if (hopping) {
            brain.cue(BossBrain.Cue.ABSORBED, p.lane)
            return Outcome.MISS
        }
        return hitFigures(p)
    }

    override val hiddenLeft: Float get() = max(0f, hopLeft)
    override fun reveal() { if (hopping) land() }
    /** The player draws over the spot where the boss stands. */
    override val freeAim: Boolean get() = placed
    override fun bestLane(): Float? = if (!placed) null else if (hopping && hopLeft < 1.2f) nextLane else hopLane

    // ---------------- Crystals at the player's feet ----------------

    var crystals = 0
        internal set

    protected fun growCrystal(max: Int) {
        if (crystals >= max) return
        crystals++
        brain.cue(BossBrain.Cue.CRYSTAL_GROWN, 0f, crystals.toFloat())
        if (crystals == 2) pop(tr(R.string.w11_crystals_drain), 0xFF9AF0E0.toInt(), onMe = true)
    }

    /** A shield shatters every crystal; each one's shards cut the boss. */
    private fun shatterCrystals() {
        if (crystals <= 0) return
        val n = crystals
        crystals = 0
        brain.cue(BossBrain.Cue.CRYSTALS_SHATTERED, 0f, n.toFloat())
        pop(tr(R.string.w11_crystals_shattered), 0xFFE0FFF8.toInt(), onMe = true)
        engine.damageBoss(SHATTER_DAMAGE * n)
    }

    // ---------------- Shards ----------------

    var shards = 0
        internal set
    internal var shardDamage = 0f

    /** Call from [damageToBoss] with the damage dealt: every [every] forms a shard. */
    protected fun collectShards(damage: Float, every: Float, max: Int) {
        if (shards >= max) return
        shardDamage += damage
        while (shardDamage >= every && shards < max) {
            shardDamage -= every
            shards++
            brain.cue(BossBrain.Cue.SHARD_MADE, 0f, shards.toFloat())
        }
    }

    /** Throws every shard at the player; false when there are none. */
    protected fun throwShards(damage: Float): Boolean {
        val n = shards
        if (n <= 0) return false
        for (i in 0 until n) brain.later(i * 0.16f) {
            brain.cast(Spell.FIREBALL, damage, 0.85f, ShotKind.SPLINTER, curve = (i % 3 - 1) * 0.55f, lane = hopLane, mana = 0f)
        }
        shards = 0
        shardDamage = 0f
        return true
    }

    // ---------------- Shared ----------------

    /** Call first from [update]. */
    protected fun tickCrystal(dt: Float) {
        popCooldown = max(0f, popCooldown - dt)
        updateTargets(dt)
        if (engine.phase.value != Phase.FIGHT) return
        tickHop(dt)
        if (crystals > 0) engine.drainMana(Side.ME, CRYSTAL_DRAIN * crystals * dt)
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (spell == Spell.SHIELD) shatterCrystals()
        if (spell.element == Element.FIRE && shards > 0) {
            shards--
            brain.cue(BossBrain.Cue.SHARD_MELTED, 0f, shards.toFloat())
            popOnce(tr(R.string.w11_shard_melted), 0xFFFFB060.toInt(), 0.8f)
        }
    }

    override fun counterSpell(): Spell? = when {
        crystals >= 2 -> Spell.SHIELD
        shards >= 2 -> Spell.FIREBALL
        else -> null
    }

    override fun holdFire(): Boolean = hopping && hopLeft > 1.2f

    override fun reset() {
        super.reset()
        popCooldown = 0f; placed = false
        hopLane = 0f; nextLane = 0f; hopLeft = 0f; hopTotal = 1f; landedFor = 99f
        crystals = 0; shards = 0; shardDamage = 0f
    }

    companion object {
        val LANES = listOf(-1f, 0f, 1f)
        /** Mana each crystal drinks a second. */
        const val CRYSTAL_DRAIN = 1.6f
        /** Damage to the boss for each crystal a shield shatters. */
        const val SHATTER_DAMAGE = 5f
    }
}

/** 61. Digs into the mountain and pops up in another lane; cracks show where. Dazed right after. */
class MineMoleMech(b: BossBrain) : CrystalMech(b) {
    override val defenseChance get() = 0.12f
    override val defends get() = !hopping
    override fun cadence() = 2.6f to 3.2f
    override fun firstSpecial() = 5f
    override fun chooseAttack(): Spell? = if (hopping) null else Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 10.2f, 1.2f, ShotKind.GEODE, lane = hopLane) }

    override fun startSpecial(): Boolean {
        startHop(DIG_TIME, dig = true)
        brain.warn(tr(R.string.w11_burrow), 1.6f)
        brain.bark(listOf(tr(R.string.w11_mole_bark0), tr(R.string.w11_mole_bark1)).random(GameRandom))
        brain.nextSpecialIn(DIG_TIME + STAND_TIME + GameRandom.nextFloat() * 2f)
        brain.delayAttack(DIG_TIME + 0.8f)
        return false
    }

    override fun onLanded() {
        pop(tr(R.string.w11_pops_up), 0xFFE0C890.toInt())
        // Comes up throwing rocks.
        brain.cast(Spell.FIREBALL, AMBUSH_DAMAGE, 0.9f, ShotKind.GEODE, curve = 0f, lane = hopLane, mana = 0f)
    }

    override fun update(dt: Float) = tickCrystal(dt)

    override fun onPlayerHit(p: Projectile): Outcome? = hitWhileHopping(p)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (landedFor > DAZED_TIME) return damage
        // Blinking in the light right after coming up.
        brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (DAZED_K - 1f))
        return damage * DAZED_K
    }

    companion object {
        const val DIG_TIME = 2.2f
        const val STAND_TIME = 6f
        const val AMBUSH_DAMAGE = 10f
        const val DAZED_TIME = 1.8f
        const val DAZED_K = 1.35f
    }
}

/** 62. Hits of the same element build a resonance that cracks him; switching elements dulls the next hit. */
class ResonantGolemMech(b: BossBrain) : CrystalMech(b) {
    /** The element of the last hit (ordinal in [ExpansionMech.BASIC]), -1 = none yet. */
    var lastElement = -1
        internal set
    /** Hits in a row of [lastElement]. */
    var streak = 0
        internal set
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 11.3f, 1.3f, ShotKind.CRYSTAL) }

    override val gauge get() = Gauge(tr(R.string.w11_resonance), (streak / MAX_STREAK.toFloat()).coerceIn(0f, 1f), 0xFF8AF0FF.toInt())

    override fun update(dt: Float) = tickCrystal(dt)

    /** Damage factor for a hit at [streak] (after counting it). */
    fun kFor(streak: Int, switched: Boolean): Float = if (switched) SWITCH_K else 1f + STEP_K * (min(streak, MAX_STREAK) - 1)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val s = basicOf(p) ?: return damage * OTHER_K
        val e = BASIC.indexOf(s)
        val switched = lastElement >= 0 && e != lastElement
        if (e == lastElement) streak = min(MAX_STREAK, streak + 1)
        else {
            if (streak >= 3) pop(tr(R.string.w11_resonance_broken), 0xFFB0C8D0.toInt())
            lastElement = e
            streak = 1
        }
        val k = kFor(streak, switched)
        when {
            switched -> brain.cue(BossBrain.Cue.RESISTED, p.lane)
            streak >= 2 -> {
                brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (k - 1f))
                brain.cue(BossBrain.Cue.RESONANCE, p.lane, streak.toFloat())
                popOnce(tr(R.string.w11_resonance_x, streak), 0xFF8AF0FF.toInt(), 0.6f)
            }
        }
        return damage * k
    }

    override fun counterSpell(): Spell? = BASIC.getOrNull(lastElement)

    override fun reset() { super.reset(); lastElement = -1; streak = 0 }

    companion object {
        const val MAX_STREAK = 5
        const val STEP_K = 0.15f
        const val SWITCH_K = 0.7f
        /** Spells with no basic element (combos aside) barely ring him. */
        const val OTHER_K = 0.85f
    }
}

/** 63. A rainbow lock of three elements guards her: cast them in order to break it. */
class PrismFairyMech(b: BossBrain) : CrystalMech(b) {
    var lock0 = 0
        internal set
    var lock1 = 1
        internal set
    var lock2 = 2
        internal set
    /** How many colors of the lock are already played. */
    var step = 0
        internal set
    /** Seconds left with the lock broken (0 = locked). */
    var open = 0f
        internal set
    internal var stunned = 0f
    internal var started = false
    override val defenseChance get() = 0.12f
    override val defends get() = stunned <= 0f
    override fun cadence() = 2.6f to 3.2f
    override fun chooseAttack(): Spell? = if (stunned > 0f) null else Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 10.5f, 1.2f, ShotKind.PRISM) }

    val locked: Boolean get() = open <= 0f
    /** The element the lock needs now. */
    fun needed(): Spell = BASIC[intArrayOf(lock0, lock1, lock2)[step.coerceIn(0, 2)]]

    /** The color to play next and how far along the lock is ("🔥 2/3"). */
    override val badge: String? get() = if (!locked) null else ICONS[BASIC.indexOf(needed())] + " " + ltr("${step + 1}/3")
    override val gauge: Gauge? get() = if (locked) null else Gauge(tr(R.string.w11_rainbow_lock), open / OPEN_TIME, 0xFFFFE08A.toInt())

    private fun newLock() {
        val order = listOf(0, 1, 2).shuffled(GameRandom)
        lock0 = order[0]; lock1 = order[1]; lock2 = order[2]
        step = 0
    }

    override fun update(dt: Float) {
        tickCrystal(dt)
        if (engine.phase.value != Phase.FIGHT) return
        if (!started) { started = true; newLock() }
        stunned = max(0f, stunned - dt)
        if (open > 0f) {
            open -= dt
            if (open <= 0f) {
                open = 0f
                newLock()
                brain.cue(BossBrain.Cue.LOCK_STEP, 0f, 0f)
                pop(tr(R.string.w11_lock_new), 0xFFFFC8F0.toInt())
            }
        }
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (!locked) {
            brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (OPEN_K - 1f))
            return damage * OPEN_K
        }
        val s = basicOf(p) ?: return damage * LOCKED_K
        if (s == needed()) {
            step++
            if (step >= 3) {
                open = OPEN_TIME
                stunned = STUN_TIME
                brain.cancelSpecial()
                brain.cue(BossBrain.Cue.LOCK_BROKEN)
                brain.cue(BossBrain.Cue.DAZED)
                pop(tr(R.string.w11_lock_broken), 0xFFFFF0A0.toInt())
                return damage * OPEN_K
            }
            brain.cue(BossBrain.Cue.LOCK_STEP, p.lane, step.toFloat())
            popOnce(tr(R.string.w11_lock_step), 0xFFFFE08A.toInt(), 0.5f)
        } else if (step > 0) {
            step = 0
            brain.cue(BossBrain.Cue.FAILED, p.lane)
            pop(tr(R.string.w11_lock_wrong), 0xFFFF8A8A.toInt())
        }
        brain.cue(BossBrain.Cue.RESISTED, p.lane)
        return damage * LOCKED_K
    }

    override fun counterSpell(): Spell? = if (locked) needed() else null

    override fun reset() { super.reset(); lock0 = 0; lock1 = 1; lock2 = 2; step = 0; open = 0f; stunned = 0f; started = false }

    companion object {
        val ICONS = listOf("🔥", "❄", "⚡")
        const val LOCKED_K = 0.6f
        const val OPEN_K = 1.3f
        const val OPEN_TIME = 10f
        const val STUN_TIME = 2.5f
    }
}

/** 64. Grows crystals at the player's feet that drink mana; a shield shatters them all. */
class CrystalWitchMech(b: BossBrain) : CrystalMech(b) {
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 5f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 14.5f, 1.25f, ShotKind.CRYSTAL) }

    override val badge: String? get() = if (crystals > 0) "💎 " + ltr("×$crystals") else null

    override fun startSpecial(): Boolean {
        if (crystals >= MAX_CRYSTALS) { brain.nextSpecialIn(3f); return false }
        brain.beginSpecial(BossBrain.Special.CRYSTAL_GROW, GROW_TIME, tr(R.string.w11_crystal_grows))
        brain.bark(listOf(tr(R.string.w11_witch_bark0), tr(R.string.w11_witch_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        growCrystal(MAX_CRYSTALS)
        brain.nextSpecialIn(GROW_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) = tickCrystal(dt)

    companion object {
        const val MAX_CRYSTALS = 3
        const val GROW_TIME = 1.1f
        const val GROW_EVERY = 5f
    }
}

/** 65. Every hit breaks shards off him; they shield him and come back in a volley. Fire melts them. */
class ShardLordMech(b: BossBrain) : CrystalMech(b) {
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 9f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 13f, 1.3f, ShotKind.SPLINTER) }

    override val badge: String? get() = if (shards > 0) "🔹 " + ltr("×$shards") else null

    override fun startSpecial(): Boolean {
        if (shards < 2) { brain.nextSpecialIn(3f); return false }
        brain.beginSpecial(BossBrain.Special.SHARD_VOLLEY, VOLLEY_CHARGE, tr(R.string.w11_shard_volley))
        brain.bark(listOf(tr(R.string.w11_shard_bark0), tr(R.string.w11_shard_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        throwShards(SHARD_DAMAGE)
        brain.nextSpecialIn(VOLLEY_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) = tickCrystal(dt)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val k = 1f - SHARD_ARMOR * shards
        if (shards >= 2) brain.cue(BossBrain.Cue.RESISTED, p.lane)
        collectShards(damage * k, SHARD_EVERY, MAX_SHARDS)
        return damage * k
    }

    companion object {
        const val MAX_SHARDS = 4
        const val SHARD_EVERY = 30f
        const val SHARD_ARMOR = 0.08f
        const val SHARD_DAMAGE = 7.5f
        const val VOLLEY_CHARGE = 1.5f
        const val VOLLEY_EVERY = 9f
    }
}

/**
 * 66. The Crystal Dragon: 1) perches on a different peak each time; 2) crystals grow at the
 * player's feet; 3) shards and perching together.
 */
class CrystalDragonMech(b: BossBrain) : CrystalMech(b, listOf(P2, P3)) {
    internal var growTimer = GROW_EVERY
    override val defenseChance get() = 0.15f
    override val defends get() = !hopping
    override fun cadence() = if (stage == 3) 2.6f to 3.1f else 2.8f to 3.4f
    override fun firstSpecial() = 6f
    override fun chooseAttack(): Spell? = if (hopping) null else Spell.FIREBALL
    override fun fire(s: Spell) {
        val kind = when (stage) { 1 -> ShotKind.PRISM; 2 -> ShotKind.CRYSTAL; else -> ShotKind.GEODE }
        brain.cast(Spell.FIREBALL, 10f, 1.25f, kind, lane = hopLane)
    }

    override val badge: String? get() = when {
        shards > 0 -> "🔹 " + ltr("×$shards")
        crystals > 0 -> "💎 " + ltr("×$crystals")
        else -> null
    }

    override fun onPhase(n: Int) {
        if (n == 2) {
            standInCenter()
            growTimer = 2f
            brain.bark(tr(R.string.w11_dragon_bark1))
            brain.warn(tr(R.string.w11_dragon_phase2), 2.5f)
        } else {
            brain.bark(tr(R.string.w11_dragon_bark0))
            brain.warn(tr(R.string.w11_dragon_phase3), 2.5f)
            brain.nextSpecialIn(4f)
        }
    }

    override fun startSpecial(): Boolean {
        when (stage) {
            2 -> { brain.nextSpecialIn(5f); return false }
            3 -> if (shards >= 2 && GameRandom.nextBoolean()) {
                brain.beginSpecial(BossBrain.Special.SHARD_VOLLEY, VOLLEY_CHARGE, tr(R.string.w11_shard_volley))
                return true
            }
        }
        startHop(PERCH_TIME, dig = false)
        brain.nextSpecialIn(PERCH_TIME + (if (stage == 1) 6f else 5f) + GameRandom.nextFloat() * 2f)
        brain.delayAttack(PERCH_TIME + 0.6f)
        return false
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        if (sp == BossBrain.Special.CRYSTAL_GROW) { growCrystal(MAX_CRYSTALS); return }
        throwShards(SHARD_DAMAGE)
        brain.nextSpecialIn(5f + GameRandom.nextFloat() * 2f)
    }

    override fun onLanded() {
        pop(tr(R.string.w11_dragon_lands), 0xFFB8FFF0.toInt())
        brain.cast(Spell.FIREBALL, LAND_DAMAGE, 0.9f, ShotKind.CRYSTAL, curve = 0f, lane = hopLane, mana = 0f)
    }

    override fun update(dt: Float) {
        tickCrystal(dt)
        if (engine.phase.value != Phase.FIGHT) return
        checkPhase()
        if (stage == 2 && brain.special == null) {
            growTimer -= dt
            if (growTimer <= 0f) {
                growTimer = GROW_EVERY + GameRandom.nextFloat() * 2f
                if (crystals < MAX_CRYSTALS) {
                    brain.beginSpecial(BossBrain.Special.CRYSTAL_GROW, 1f, tr(R.string.w11_crystal_grows))
                }
            }
        }
    }

    override fun onPlayerHit(p: Projectile): Outcome? = hitWhileHopping(p)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (stage < 3) return damage
        val k = 1f - SHARD_ARMOR * shards
        collectShards(damage * k, SHARD_EVERY, MAX_SHARDS)
        return damage * k
    }

    override fun reset() { super.reset(); growTimer = GROW_EVERY }

    companion object {
        const val P2 = 0.66f
        const val P3 = 0.33f
        const val PERCH_TIME = 1.6f
        const val LAND_DAMAGE = 10f
        const val GROW_EVERY = 7f
        const val MAX_CRYSTALS = 2
        const val MAX_SHARDS = 3
        const val SHARD_EVERY = 35f
        const val SHARD_ARMOR = 0.08f
        const val SHARD_DAMAGE = 7f
        const val VOLLEY_CHARGE = 1.4f
    }
}
