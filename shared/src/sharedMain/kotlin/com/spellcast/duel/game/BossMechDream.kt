package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlin.math.max
import kotlin.math.min

// ----------------------------------------------------------------------
// Chapter 13: the Kingdom of Dreams
// ----------------------------------------------------------------------

/**
 * Shared rules of the dream bosses, in plain fields so a saved fight restores them: a
 * drowsiness meter on the player (full = dozing, mana nearly stops; lightning wakes), dream
 * sheep that leap a fence in the side lanes, a sky that turns from day to night (each weak to
 * another element), and fear that grows while the player stays quiet.
 */
abstract class DreamMech(b: BossBrain, markers: List<Float> = emptyList()) : PhasedMech(b, markers), WorldHud {
    internal var popCooldown = 0f

    protected fun popOnce(text: String, color: Int, every: Float = 1.4f, onMe: Boolean = false) {
        if (popCooldown > 0f) return
        popCooldown = every
        pop(text, color, onMe)
    }

    protected fun chance(p: Float) = GameRandom.nextFloat() < p

    override fun onPhase(n: Int) {}

    // ---------------- Drowsiness ----------------

    /** 0..1 how sleepy the player is. */
    var drowsy = 0f
        internal set
    /** Seconds left asleep (mana almost stops). */
    var dozing = 0f
        internal set
    /** Drowsiness a second that creeps up on its own. */
    protected open val creep: Float get() = 0f
    /** Whether lightning also clears drowsiness before the player dozes off (not only wakes). */
    protected open val lightningClears: Boolean get() = true

    protected fun addDrowsy(x: Float) {
        if (dozing > 0f || x <= 0f) return
        drowsy = min(1f, drowsy + x)
        if (drowsy >= 1f) doze()
    }

    private fun doze() {
        dozing = DOZE_TIME
        drowsy = 1f
        engine.slowDown(Side.ME, DOZE_TIME, DOZE_K)
        brain.cue(BossBrain.Cue.DOZED)
        pop(tr(R.string.w13_dozing), DREAM_COLOR, onMe = true)
    }

    /** Lightning jolts the player awake. */
    private fun wake() {
        if (dozing > 0f) {
            dozing = 0f
            drowsy = 0f
            me.slow = 0f
            me.slowK = 1f
        } else if (lightningClears && drowsy > 0.05f) {
            drowsy = 0f
        } else return
        brain.cue(BossBrain.Cue.WOKE)
        popOnce(tr(R.string.w13_woke), 0xFFFFF08A.toInt(), 1f, onMe = true)
    }

    protected fun drowsyGauge(): Gauge? =
        if (drowsy > 0.02f || dozing > 0f) Gauge(tr(R.string.w13_drowsy), if (dozing > 0f) dozing / DOZE_TIME else drowsy, DREAM_COLOR, dozing > 0f || drowsy > 0.75f)
        else null

    // ---------------- Dream sheep ----------------

    /** Sheep that leapt the fence this fight. */
    var sheepJumped = 0
        internal set

    protected fun sendSheep(): Boolean {
        val t = spawnTarget(MechTarget.Kind.SHEEP, SHEEP_HP) ?: return false
        t.age = 0f
        return true
    }

    /** Seconds before a sheep leaps the fence. */
    protected open val sheepJump: Float get() = SHEEP_JUMP

    private fun tickSheep() {
        for (t in targets) if (t.alive && t.kind == MechTarget.Kind.SHEEP && t.age >= sheepJump) {
            t.hp = 0f
            sheepJumped++
            brain.cue(BossBrain.Cue.SHEEP_JUMPED, t.lane)
            val sleep = dozing <= 0f && drowsy + SHEEP_DROWSY >= 0.99f
            if (sleep) pop(tr(R.string.w13_fell_asleep), DREAM_COLOR) else popOnce(tr(R.string.w13_sheep_jumped), 0xFFE8E0FF.toInt())
            addDrowsy(SHEEP_DROWSY)
        }
    }

    override fun onTargetDown(t: MechTarget) {
        if (t.kind == MechTarget.Kind.SHEEP) popOnce(tr(R.string.w13_sheep_stopped), 0xFFB0FFB0.toInt(), 1f)
    }

    // ---------------- Day and night ----------------

    var night = false
        internal set
    /** Seconds until the sky turns (0 = it doesn't). */
    var turnIn = 0f
        internal set
    internal var warned = false

    protected fun startSky(every: Float) { night = false; turnIn = every; warned = false }
    protected fun stopSky() { turnIn = 0f; warned = false }

    private fun tickSky(dt: Float) {
        if (turnIn <= 0f) return
        turnIn -= dt
        if (!warned && turnIn < TURN_WARN) {
            warned = true
            brain.warn(tr(R.string.w13_turning), TURN_WARN)
        }
        if (turnIn <= 0f) {
            night = !night
            turnIn = skyEvery
            warned = false
            brain.cue(if (night) BossBrain.Cue.NIGHT_CAME else BossBrain.Cue.DAY_CAME)
            pop(tr(if (night) R.string.w13_night else R.string.w13_day), if (night) 0xFFB0B8FF.toInt() else 0xFFFFE08A.toInt())
        }
    }

    /** Seconds between turns of the sky. */
    protected open val skyEvery: Float get() = SKY_EVERY
    val skyOn: Boolean get() = turnIn > 0f
    val weakTo: Spell get() = if (night) Spell.FIREBALL else Spell.ICE
    val resists: Spell get() = if (night) Spell.ICE else Spell.FIREBALL

    protected fun skyDamage(p: Projectile, damage: Float): Float {
        if (!skyOn) return damage
        return when (basicOf(p)) {
            weakTo -> { brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (SKY_WEAK - 1f)); damage * SKY_WEAK }
            resists -> {
                brain.cue(BossBrain.Cue.RESISTED, p.lane)
                popOnce(tr(R.string.w13_shrugged), 0xFFB0B0C0.toInt())
                damage * SKY_RESIST
            }
            else -> damage
        }
    }

    protected val skyShot: ShotKind get() = if (night) ShotKind.MOONBEAM else ShotKind.SUNBEAM
    protected fun skyBadge(): String = if (night) "🌙" else "☀"
    protected fun skyGauge(): Gauge =
        Gauge(tr(if (night) R.string.w13_night else R.string.w13_day), turnIn / skyEvery, if (night) 0xFF9AA8FF.toInt() else 0xFFFFD060.toInt(), turnIn < TURN_WARN)

    // ---------------- Fear ----------------

    /** 0..1 fear (rises while the player is quiet). */
    var fear = 0f
        internal set
    protected open val fearRate: Float get() = 0f

    private fun tickFear(dt: Float) {
        if (fearRate <= 0f || brain.special == BossBrain.Special.SCARE) return
        fear = min(1f, fear + fearRate * dt)
    }

    /** Starts the scare when fear is full; true if it started. */
    protected fun tryScare(): Boolean {
        if (fear < 1f) return false
        brain.beginSpecial(BossBrain.Special.SCARE, SCARE_CHARGE, tr(R.string.w13_scare))
        return true
    }

    protected fun scare() {
        fear = 0f
        brain.cast(Spell.FIREBALL, SCARE_DAMAGE, 0.7f, ShotKind.DREAD, curve = 0f, mana = 0f)
    }

    protected fun fearGauge(): Gauge =
        Gauge(tr(R.string.w13_fear), fear, 0xFF8A5AC8.toInt(), fear > 0.75f)

    // ---------------- Shared ----------------

    /** Call first from [update]. */
    protected fun tickDream(dt: Float) {
        popCooldown = max(0f, popCooldown - dt)
        updateTargets(dt)
        if (engine.phase.value != Phase.FIGHT) return
        if (dozing > 0f) {
            dozing -= dt
            if (dozing <= 0f) { dozing = 0f; drowsy = 0f }
        } else if (creep > 0f) addDrowsy(creep * dt)
        tickSheep()
        tickSky(dt)
        tickFear(dt)
    }

    override fun onPlayerHit(p: Projectile): Outcome? = hitTarget(p)

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (fearRate > 0f) fear = max(0f, fear - FEAR_CAST)
        if (basicOf(spell) == Spell.LIGHTNING) wake()
    }

    /** Sleep sand that reaches the player makes them drowsy. */
    protected fun sandHit(p: Projectile, outcome: Outcome, perHit: Float, perCloud: Float) {
        if (outcome != Outcome.HIT && outcome != Outcome.PIERCE) return
        if (p.kind != ShotKind.DREAM_SAND) return
        addDrowsy(if (p.baseDamage <= CLOUD_DAMAGE + 0.01f) perCloud else perHit)
    }

    protected fun sandCloud() {
        for (i in 0 until 3) brain.later(i * 0.15f) {
            brain.cast(Spell.FIREBALL, CLOUD_DAMAGE, 1f, ShotKind.DREAM_SAND, curve = (i - 1) * 0.7f, mana = 0f)
        }
    }

    override fun bestLane(): Float? {
        val sheep = targets.filter { it.alive && it.kind == MechTarget.Kind.SHEEP }.maxByOrNull { it.age }
        return sheep?.lane
    }

    override fun counterSpell(): Spell? =
        if (dozing > 0f || (lightningClears && drowsy >= 0.55f)) Spell.LIGHTNING else null

    override fun reset() {
        super.reset()
        popCooldown = 0f
        drowsy = 0f; dozing = 0f
        sheepJumped = 0
        night = false; turnIn = 0f; warned = false
        fear = 0f
    }

    companion object {
        val DREAM_COLOR = 0xFFB89CFF.toInt()
        const val DOZE_TIME = 4f
        /** Mana speed while dozing: 1 - 0.5·1.2 = 40%. */
        const val DOZE_K = 1.2f
        const val SHEEP_HP = 5f
        const val SHEEP_JUMP = 5.5f
        const val SHEEP_DROWSY = 0.2f
        const val SKY_EVERY = 8f
        const val TURN_WARN = 1.6f
        const val SKY_WEAK = 1.45f
        const val SKY_RESIST = 0.6f
        const val FEAR_CAST = 0.24f
        const val SCARE_CHARGE = 1.2f
        const val SCARE_DAMAGE = 18f
        const val CLOUD_DAMAGE = 3f
    }
}

/** 73. His sleep sand makes the player drowsy; when drowsiness fills, mana nearly stops. Lightning wakes. */
class SandmanMech(b: BossBrain) : DreamMech(b) {
    override val creep: Float get() = 0.015f
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 6f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 9.6f, 1.25f, ShotKind.DREAM_SAND) }

    override val gauge: Gauge? get() = drowsyGauge()
    override val badge: String? get() = if (dozing > 0f) "💤" else null

    override fun startSpecial(): Boolean {
        brain.beginSpecial(BossBrain.Special.SAND_CLOUD, 1.4f, tr(R.string.w13_sandman_sig0))
        brain.bark(listOf(tr(R.string.w13_sand_bark0), tr(R.string.w13_sand_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        sandCloud()
        brain.nextSpecialIn(CLOUD_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) = tickDream(dt)

    override fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) = sandHit(p, outcome, HIT_DROWSY, CLOUD_DROWSY)

    companion object {
        const val HIT_DROWSY = 0.16f
        const val CLOUD_DROWSY = 0.12f
        const val CLOUD_EVERY = 9f
    }
}

/** 74. Dream sheep leap the fence in the side lanes; five leaps and the player falls asleep. */
class ShepherdessMech(b: BossBrain) : DreamMech(b) {
    override val lightningClears: Boolean get() = false
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 3f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 11.6f, 1.25f, ShotKind.WOOL) }

    override val gauge: Gauge? get() = drowsyGauge()
    override val badge: String? get() = if (dozing > 0f) "💤" else "🐑 " + ltr("${(drowsy / SHEEP_DROWSY + 0.01f).toInt()}/5")

    override fun startSpecial(): Boolean {
        if (sendSheep()) {
            popOnce(tr(R.string.w13_sheep_up), 0xFFF0F0FF.toInt())
            if (chance(0.4f)) brain.bark(listOf(tr(R.string.w13_sheep_bark0), tr(R.string.w13_sheep_bark1)).random(GameRandom))
        }
        brain.nextSpecialIn(SHEEP_EVERY + GameRandom.nextFloat() * 1.5f)
        return false
    }

    override fun update(dt: Float) = tickDream(dt)

    companion object {
        const val SHEEP_EVERY = 4.2f
    }
}

/** 75. Stuffed with cotton: single hits barely dent him, but a second hit right after the first tears his seams. */
class TeddyMech(b: BossBrain) : DreamMech(b) {
    /** Fight time of the last lone hit (-99 = none waiting for a partner). */
    internal var lastHitAt = -99f
    /** Seconds the seams glow open after a tear (drawn). */
    var torn = 0f
        internal set
    override val defenseChance get() = 0.1f
    override fun cadence() = 2.9f to 3.5f
    override fun firstSpecial() = 8f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 9.8f, 1.3f, ShotKind.COTTON) }

    /** Seconds the second hit still counts (drawn as a closing ring). */
    val pairWindow: Float get() = max(0f, PAIR_WINDOW - (brain.fightTime - lastHitAt))
    override val gauge: Gauge? get() = if (pairWindow > 0f) Gauge(tr(R.string.w13_seams), pairWindow / PAIR_WINDOW, 0xFFFFB0C8.toInt(), true) else null

    override fun startSpecial(): Boolean {
        brain.beginSpecial(BossBrain.Special.HUG, 1.5f, tr(R.string.w13_teddy_sig1))
        brain.bark(listOf(tr(R.string.w13_teddy_bark0), tr(R.string.w13_teddy_bark1)).random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        brain.cast(Spell.FIREBALL, HUG_DAMAGE, 0.8f, ShotKind.COTTON, curve = 0f, mana = 0f)
        brain.nextSpecialIn(HUG_EVERY + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) {
        tickDream(dt)
        torn = max(0f, torn - dt)
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (p.combo != null) return tear(p, damage, COMBO_K)
        val now = brain.fightTime
        if (now - lastHitAt <= PAIR_WINDOW) {
            lastHitAt = -99f
            return tear(p, damage, TEAR_K)
        }
        lastHitAt = now
        brain.cue(BossBrain.Cue.CUSHIONED, p.lane)
        popOnce(tr(R.string.w13_cushioned), 0xFFE0C8B0.toInt())
        return damage * CUSHION_K
    }

    private fun tear(p: Projectile, damage: Float, k: Float): Float {
        torn = 1.2f
        brain.cue(BossBrain.Cue.SEAMS_TORN, p.lane, damage * (k - 1f))
        popOnce(tr(R.string.w13_seams), 0xFFFF8AB0.toInt(), 1f)
        return damage * k
    }

    override fun reset() { super.reset(); lastHitAt = -99f; torn = 0f }

    companion object {
        const val PAIR_WINDOW = 2.2f
        const val CUSHION_K = 0.7f
        const val TEAR_K = 1.7f
        const val COMBO_K = 1.3f
        const val HUG_DAMAGE = 15f
        const val HUG_EVERY = 9f
    }
}

/** 76. Turns from day (weak to ice, shrugs off fire) to night (weak to fire, shrugs off ice) and back. */
class DayNightMech(b: BossBrain) : DreamMech(b) {
    internal var started = false
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.8f to 3.4f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 10.2f, 1.25f, skyShot) }

    override val gauge: Gauge? get() = if (skyOn) skyGauge() else null
    override val badge: String? get() = if (skyOn) skyBadge() else null

    override fun update(dt: Float) {
        tickDream(dt)
        if (!started && engine.phase.value == Phase.FIGHT) { started = true; startSky(SKY_EVERY) }
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float = skyDamage(p, damage)

    override fun counterSpell(): Spell? = if (skyOn && turnIn > 0.8f) weakTo else null
    override fun avoid(): Set<Spell> = if (skyOn) setOf(resists) else emptySet()

    override fun reset() { super.reset(); started = false }
}

/** 77. Feeds on fear, which grows while the player doesn't cast; full fear and he leaps out. */
class UnderBedMech(b: BossBrain) : DreamMech(b) {
    override val fearRate: Float get() = FEAR_RATE
    override val defenseChance get() = 0.13f
    override fun cadence() = 2.7f to 3.3f
    override fun firstSpecial() = 1f
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 11.2f, 1.2f, ShotKind.DREAD) }

    override val gauge: Gauge? get() = fearGauge()

    override fun startSpecial(): Boolean {
        if (tryScare()) {
            brain.bark(listOf(tr(R.string.w13_fear_bark0), tr(R.string.w13_fear_bark1)).random(GameRandom))
            return true
        }
        brain.nextSpecialIn(0.4f)
        return false
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        scare()
        brain.nextSpecialIn(0.4f)
    }

    override fun update(dt: Float) = tickDream(dt)

    companion object {
        const val FEAR_RATE = 0.14f
    }
}

/**
 * 78. The Nightmare King: 1) sleep sand (lightning wakes); 2) day and night; 3) fear and sleep
 * together.
 */
class NightmareKingMech(b: BossBrain) : DreamMech(b, listOf(P2, P3)) {
    override val creep: Float get() = if (stage == 2) 0f else 0.02f
    override val fearRate: Float get() = if (stage == 3) FEAR_RATE else 0f
    override val skyEvery: Float get() = 7f
    override val defenseChance get() = 0.15f
    override fun cadence() = if (stage == 3) 2.6f to 3.1f else 2.8f to 3.3f
    override fun firstSpecial() = 6f
    override fun fire(s: Spell) {
        val kind = when (stage) { 1 -> ShotKind.DREAM_SAND; 2 -> skyShot; else -> ShotKind.DREAD }
        brain.cast(Spell.FIREBALL, 10.8f, 1.25f, kind)
    }

    override val gauge: Gauge? get() = when (stage) {
        2 -> skyGauge()
        3 -> if (fear >= drowsy || dozing <= 0f && drowsy < 0.4f) fearGauge() else drowsyGauge()
        else -> drowsyGauge()
    }
    override val badge: String? get() = if (dozing > 0f) "💤" else if (stage == 2) skyBadge() else null

    override fun onPhase(n: Int) {
        if (n == 2) {
            startSky(7f)
            brain.nextSpecialIn(999f)
            brain.bark(tr(R.string.w13_king_bark0))
            brain.warn(tr(R.string.w13_king_phase2), 2.5f)
        } else {
            stopSky()
            brain.nextSpecialIn(1f)
            brain.bark(tr(R.string.w13_king_bark1))
            brain.warn(tr(R.string.w13_king_phase3), 2.5f)
        }
    }

    override fun startSpecial(): Boolean {
        return when (stage) {
            1 -> {
                brain.beginSpecial(BossBrain.Special.SAND_CLOUD, 1.4f, tr(R.string.w13_sandman_sig0))
                true
            }
            3 -> {
                if (tryScare()) true else { brain.nextSpecialIn(0.4f); false }
            }
            else -> false
        }
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        if (sp == BossBrain.Special.SCARE) { scare(); brain.nextSpecialIn(0.4f) }
        else { sandCloud(); brain.nextSpecialIn(10f + GameRandom.nextFloat() * 2f) }
    }

    override fun update(dt: Float) {
        tickDream(dt)
        if (engine.phase.value != Phase.FIGHT) return
        checkPhase()
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float = skyDamage(p, damage)

    override fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) {
        if (stage != 2) sandHit(p, outcome, 0.18f, 0.14f)
    }

    override fun counterSpell(): Spell? =
        if (stage == 2) (if (turnIn > 0.8f) weakTo else null) else super.counterSpell()
    override fun avoid(): Set<Spell> = if (skyOn) setOf(resists) else emptySet()

    companion object {
        const val P2 = 0.66f
        const val P3 = 0.33f
        const val FEAR_RATE = 0.13f
    }
}
