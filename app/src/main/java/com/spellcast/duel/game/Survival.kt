package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// ----------------------------------------------------------------------
// Survival: endless waves of enemies
// ----------------------------------------------------------------------

/** The creatures of Survival mode. [firstWave] is when each kind starts to appear. */
enum class EnemyKind(
    val hebrewName: String,
    val hp: Float,
    val cadenceLo: Float,
    val cadenceHi: Float,
    val damage: Float,
    val points: Int,
    val firstWave: Int,
    val robe: Int,
    val glow: Int,
    /** Seconds of the visible rune before a spell flies. */
    val drawTime: Float,
    val intro: String,
) {
    APPRENTICE(tr(R.string.survival_dark_apprentice), 38f, 3.6f, 4.6f, 6f, 100, 1, 0xFF4A2A6A.toInt(), 0xFFB46CFF.toInt(), 0.75f,
        tr(R.string.survival_a_beginner_wizard_fireballs_and_ice)),
    IMP(tr(R.string.survival_imp), 18f, 1.7f, 2.3f, 2.6f, 80, 3, 0xFFB8261A.toInt(), 0xFFFF8A3D.toInt(), 0.3f,
        tr(R.string.survival_a_quick_imp_casts_weak_spells_but_ve)),
    GOLEM(tr(R.string.survival_stone_golem), 70f, 5.0f, 6.0f, 9.5f, 200, 5, 0xFF6E6458.toInt(), 0xFF8FD8FF.toInt(), 1.1f,
        tr(R.string.survival_an_armored_golem_only_lightning_hurt)),
    HEALER(tr(R.string.survival_dark_healer), 32f, 3.8f, 4.6f, 3f, 160, 7, 0xFF1E5A3A.toInt(), 0xFF5CFF9A.toInt(), 0.9f,
        tr(R.string.survival_a_healer_restores_her_friends_hp_att)),
    WARLOCK(tr(R.string.survival_shadow_sorcerer), 55f, 3.0f, 3.8f, 7.5f, 260, 10, 0xFF1A1030.toInt(), 0xFFFF4AD8.toInt(), 0.6f,
        tr(R.string.survival_a_shadow_sorcerer_lightning_and_stro)),
}

/** One enemy on the field. */
class Enemy(val id: Int, val kind: EnemyKind, val lane: Float, val maxHp: Float, val yOff: Float) {
    var hp = maxHp
    var timer = 0f
    var drawing: Spell? = null
    var drawT = 0f
    var drawTotal = 1f
    /** The enemy a healer is mending while it draws. */
    var healTarget: Enemy? = null
    var flash = 0f
    /** 0..1 fading in when the wave starts. */
    var appear = 0f
    /** 1 -> 0 after death (the body breaks apart). */
    var dying = 0f
    /** 1 -> 0 after being healed. */
    var healed = 0f
    val alive: Boolean get() = hp > 0f
    val drawProgress: Float get() = if (drawing == null) 0f else (drawT / drawTotal).coerceIn(0f, 1f)
}

/** Power-ups offered between waves (3 at random). */
enum class Upgrade(val hebrewName: String, val description: String, val icon: String, val maxStacks: Int) {
    FIRE(tr(R.string.survival_blazing_flame), tr(R.string.survival_15_fireball_damage), "🔥", 5),
    ICE(tr(R.string.survival_sharp_ice), tr(R.string.survival_15_ice_shard_damage), "❄", 5),
    LIGHTNING(tr(R.string.survival_empowered_lightning), tr(R.string.survival_15_lightning_damage), "⚡", 5),
    MANA(tr(R.string.survival_mana_flow), tr(R.string.survival_mana_refills_15_faster), "✦", 4),
    SHIELD(tr(R.string.survival_sturdy_shield), tr(R.string.survival_the_shield_lasts_30_longer), "🛡", 3),
    WAVE_HEAL(tr(R.string.survival_second_wind), tr(R.string.survival_heal_12_hp_at_the_start_of_every_wav), "💚", 3),
    VITALITY(tr(R.string.survival_vitality), tr(R.string.survival_15_max_hp_and_heals), "❤", 3),
    VAMPIRE(tr(R.string.survival_life_steal), tr(R.string.survival_every_kill_heals_3_hp), "🦇", 3),
    COMBO(tr(R.string.survival_combo_master), tr(R.string.survival_25_combo_and_dual_cast_damage), "✨", 3),
}

/**
 * Runs Survival mode on top of a [DuelEngine]: the engine's foe is the whole horde (its HP is
 * the sum of the living enemies), and this class decides who attacks, who gets hit, the waves,
 * the score and the upgrades.
 */
class SurvivalDirector(val engine: DuelEngine, private val rnd: Random = GameRandom) : FoeBrain, BossRules {
    enum class State { INTRO, FIGHT, CLEARED, CHOOSING }

    /** Moments the scene shows. */
    enum class Cue { WAVE, NEW_KIND, KILL, IMMUNE, HEAL, CLEARED, COMBO, PERFECT }

    override var onLine: ((String) -> Unit)? = null
    var onCue: ((cue: Cue, enemy: Enemy?, amount: Int, text: String?) -> Unit)? = null

    val enemies = ArrayList<Enemy>()
    var wave = 0
        internal set
    var state = State.INTRO
        private set
    private var stateTimer = 0f

    // Score
    var score = 0
        private set
    var multiplier = 1f
        private set
    var kills = 0
        private set
    var spellsCast = 0
        private set
    var killStreak = 0
        private set
    var bestStreak = 0
        private set
    var bestCombo: Combo? = null
        private set
    private var hurtThisWave = false

    // Upgrades
    val stacks = IntArray(Upgrade.entries.size)
    fun stack(u: Upgrade) = stacks[u.ordinal]
    private val _choice = MutableStateFlow<List<Upgrade>?>(null)
    /** Non-null while the player picks an upgrade (the engine is paused). */
    val choice: StateFlow<List<Upgrade>?> = _choice

    /** Seconds until any enemy may attack again (the horde takes turns). */
    private var attackGap = 0f
    private var nextId = 1
    private val aimed = HashMap<Int, Enemy>()
    private var lastTarget: Enemy? = null

    val living: List<Enemy> get() = enemies.filter { it.alive }
    val hpK get() = 1f + 0.08f * (wave - 1)
    val damageK get() = min(1.9f, 1f + 0.035f * (wave - 1))
    val cadenceK get() = max(0.6f, 1f - 0.025f * (wave - 1))
    private val gap get() = max(0.7f, 2.0f - 0.075f * (wave - 1))

    init {
        engine.rules = this
        engine.foe.maxMana = 1000f
        engine.foe.manaRegen = 1000f
        startWave(1)
    }

    // ------------------------------------------------------------------
    // Waves
    // ------------------------------------------------------------------

    private fun startWave(n: Int) {
        wave = n
        enemies.clear()
        aimed.clear()
        lastTarget = null
        hurtThisWave = false
        val kinds = composition(n, rnd)
        val lanes = LANES[kinds.size - 1]
        for ((i, k) in kinds.withIndex()) {
            val e = Enemy(nextId++, k, lanes[i], k.hp * hpK, if (kinds.size >= 3 && i % 2 == 1) -0.5f else 0f)
            e.timer = 1.6f + i * 0.8f + rnd.nextFloat() * 0.8f
            enemies.add(e)
        }
        syncFoe()
        state = State.INTRO
        stateTimer = INTRO_TIME
        attackGap = 0f
        val heal = stack(Upgrade.WAVE_HEAL) * WAVE_HEAL_HP
        if (heal > 0f && n > 1) engine.healPlayer(heal)
        onCue?.invoke(Cue.WAVE, null, n, null)
        val fresh = EnemyKind.entries.firstOrNull { it.firstWave == n && it != EnemyKind.APPRENTICE }
        if (fresh != null) onCue?.invoke(Cue.NEW_KIND, enemies.firstOrNull { it.kind == fresh }, 0, fresh.intro)
    }

    fun pick(u: Upgrade) {
        if (_choice.value == null) return
        stacks[u.ordinal]++
        val me = engine.me
        when (u) {
            Upgrade.MANA -> me.manaRegen = DuelEngine.MANA_REGEN * (1f + MANA_K * stack(Upgrade.MANA))
            Upgrade.VITALITY -> { me.maxHp += VITALITY_HP; me.hp = min(me.maxHp, me.hp + VITALITY_HP) }
            else -> Unit
        }
        _choice.value = null
        engine.paused = false
        startWave(wave + 1)
    }

    /** Three different upgrades that aren't maxed out. */
    fun offers(): List<Upgrade> = Upgrade.entries.filter { stack(it) < it.maxStacks }.shuffled(rnd).take(3)

    // ------------------------------------------------------------------
    // Update
    // ------------------------------------------------------------------

    override fun update(dt: Float) {
        for (e in enemies) {
            e.flash = max(0f, e.flash - dt * 3f)
            e.healed = max(0f, e.healed - dt * 1.5f)
            if (e.alive) e.appear = min(1f, e.appear + dt * 1.4f) else e.dying = max(0f, e.dying - dt * 1.6f)
        }
        if (engine.phase.value != Phase.FIGHT) return
        shareOtherDamage()
        when (state) {
            State.INTRO -> {
                stateTimer -= dt
                if (stateTimer <= 0f) state = State.FIGHT
            }
            State.FIGHT -> {
                fight(dt)
                if (living.isEmpty()) waveCleared()
            }
            State.CLEARED -> {
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = State.CHOOSING
                    _choice.value = offers()
                    engine.paused = true
                }
            }
            State.CHOOSING -> Unit
        }
        syncFoe()
    }

    private fun fight(dt: Float) {
        attackGap = max(0f, attackGap - dt)
        val foe = engine.foe
        for (e in enemies) {
            if (!e.alive) continue
            val sp = e.drawing
            if (sp != null) {
                e.drawT += dt
                if (e.drawT >= e.drawTotal) {
                    e.drawing = null
                    release(e, sp)
                }
                continue
            }
            e.timer -= dt
            if (e.timer > 0f || attackGap > 0f || !foe.canCast) continue
            // This enemy starts drawing its rune.
            val heal = if (e.kind == EnemyKind.HEALER) living.filter { it !== e && it.hp < it.maxHp * 0.85f }.minByOrNull { it.hp / it.maxHp } else null
            e.healTarget = heal
            e.drawing = when {
                heal != null -> Spell.HEAL
                e.kind == EnemyKind.WARLOCK -> if (rnd.nextFloat() < 0.4f) Spell.LIGHTNING else Spell.METEOR
                e.kind == EnemyKind.GOLEM -> Spell.METEOR
                e.kind == EnemyKind.APPRENTICE -> if (rnd.nextFloat() < 0.5f) Spell.ICE else Spell.FIREBALL
                e.kind == EnemyKind.HEALER -> Spell.ICE
                else -> Spell.FIREBALL
            }
            e.drawT = 0f
            e.drawTotal = e.kind.drawTime
            e.timer = (e.kind.cadenceLo + rnd.nextFloat() * (e.kind.cadenceHi - e.kind.cadenceLo)) * cadenceK
            attackGap = gap * (if (e.kind == EnemyKind.IMP) 0.5f else 1f)
        }
    }

    /** The rune is finished: the spell flies (or the healer mends a friend). */
    private fun release(e: Enemy, rune: Spell) {
        val d = e.kind.damage * damageK
        when (e.kind) {
            EnemyKind.HEALER -> {
                val t = e.healTarget
                if (rune == Spell.HEAL && t != null && t.alive) {
                    val amount = min(t.maxHp - t.hp, HEALER_HEAL * hpK)
                    t.hp += amount
                    t.healed = 1f
                    onCue?.invoke(Cue.HEAL, t, amount.toInt(), null)
                } else {
                    engine.bossCast(Spell.FIREBALL, d, 1.45f, ShotKind.FROST_ORB, lane = e.lane, mana = 0f)
                }
            }
            EnemyKind.APPRENTICE ->
                if (rune == Spell.ICE) engine.bossCast(Spell.FIREBALL, d, 1.4f, ShotKind.FROST_ORB, lane = e.lane, mana = 0f)
                else engine.bossCast(Spell.FIREBALL, d, 1.35f, lane = e.lane, mana = 0f)
            EnemyKind.IMP -> engine.bossCast(Spell.FIREBALL, d, 1.05f, curve = (rnd.nextFloat() - 0.5f) * 1.6f, lane = e.lane, mana = 0f)
            EnemyKind.GOLEM -> engine.bossCast(Spell.FIREBALL, d, 1.9f, ShotKind.BOULDER, curve = (rnd.nextFloat() - 0.5f) * 0.4f, lane = e.lane, mana = 0f)
            EnemyKind.WARLOCK ->
                if (rune == Spell.LIGHTNING) engine.bossCast(Spell.LIGHTNING, d * 0.8f, 0.75f, lane = e.lane, mana = 0f)
                else engine.bossCast(Spell.FIREBALL, d, 1.2f, ShotKind.SHADOW, lane = e.lane, mana = 0f)
        }
        e.healTarget = null
    }

    private fun waveCleared() {
        state = State.CLEARED
        stateTimer = CLEAR_TIME
        // Spells still flying at the player fade away.
        engine.projectiles.removeAll { it.from == Side.FOE }
        var bonus = WAVE_BONUS * wave
        if (!hurtThisWave) bonus += bonus / 2
        score += bonus
        onCue?.invoke(if (hurtThisWave) Cue.CLEARED else Cue.PERFECT, null, bonus, null)
    }

    /** Keeps the engine's foe in step with the horde (its HP bar is the sum). */
    private fun syncFoe() {
        val foe = engine.foe
        var hp = 0f; var max = 0f
        for (e in enemies) { max += e.maxHp; if (e.alive) hp += e.hp }
        foe.maxHp = max(1f, max)
        foe.hp = hp
        foe.ghostHp = min(foe.ghostHp, foe.maxHp)
    }

    /** Damage that didn't come through a spell (burns, chain lightning...) hits the last target. */
    private fun shareOtherDamage() {
        var diff = living.sumOf { it.hp.toDouble() }.toFloat() - engine.foe.hp
        if (diff <= 0.01f) return
        val order = listOfNotNull(lastTarget?.takeIf { it.alive }) + living
        for (e in order) {
            if (diff <= 0f) break
            if (!e.alive || e.kind == EnemyKind.GOLEM) continue
            val part = min(e.hp, diff)
            e.hp -= part
            e.flash = max(e.flash, 0.5f)
            diff -= part
            if (!e.alive) kill(e)
        }
    }

    private fun kill(e: Enemy) {
        e.hp = 0f
        e.dying = 1f
        e.drawing = null
        kills++
        killStreak++
        bestStreak = max(bestStreak, killStreak)
        val pts = (e.kind.points * (1f + 0.1f * (wave - 1)) * multiplier).toInt()
        score += pts
        multiplier = min(MAX_MULTIPLIER, multiplier + 0.25f)
        val heal = stack(Upgrade.VAMPIRE) * VAMPIRE_HP
        if (heal > 0f) engine.healPlayer(heal)
        onCue?.invoke(Cue.KILL, e, pts, null)
    }

    // ------------------------------------------------------------------
    // Targeting
    // ------------------------------------------------------------------

    /** The living enemy closest to [lane] (the player always hits someone). */
    fun enemyAt(lane: Float): Enemy? = living.minByOrNull { abs(it.lane - lane) }

    override fun onPlayerHit(p: Projectile): Outcome? {
        val e = aimed.remove(p.id)?.takeIf { it.alive } ?: enemyAt(p.lane) ?: return Outcome.MISS
        p.lane = e.lane
        if (e.kind == EnemyKind.GOLEM && !p.has(Spell.LIGHTNING) && p.kind != ShotKind.LEGENDARY) {
            e.flash = 0.4f
            onCue?.invoke(Cue.IMMUNE, e, 0, null)
            return Outcome.MISS
        }
        if (aimed.size > 64) aimed.clear()
        aimed[p.id] = e
        return null
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val e = aimed.remove(p.id)?.takeIf { it.alive } ?: return 0f
        var k = 1f
        if (p.has(Spell.FIREBALL)) k += 0.15f * stack(Upgrade.FIRE)
        if (p.has(Spell.ICE)) k += 0.15f * stack(Upgrade.ICE)
        if (p.has(Spell.LIGHTNING)) k += 0.15f * stack(Upgrade.LIGHTNING)
        if (p.combo != null || p.dual) k += 0.25f * stack(Upgrade.COMBO)
        val dealt = min(damage * k, e.hp)
        e.hp -= dealt
        e.flash = 1f
        lastTarget = e
        if (!e.alive) kill(e)
        return dealt
    }

    override fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) {
        if (damage <= 0f) return
        hurtThisWave = true
        multiplier = 1f
        killStreak = 0
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        spellsCast++
        if (spell == Spell.SHIELD && stack(Upgrade.SHIELD) > 0) {
            val me = engine.me
            me.shield = max(me.shield, Spell.SHIELD_DURATION * (1f + SHIELD_K * stack(Upgrade.SHIELD)))
        }
        if (combo != null) {
            val pts = (when (combo.tier) {
                Combo.Tier.REGULAR -> 50
                Combo.Tier.STRONG -> 100
                Combo.Tier.TRIPLE -> 250
            } * multiplier).toInt()
            score += pts
            if (bestCombo == null || combo.tier.ordinal >= bestCombo!!.tier.ordinal) bestCombo = combo
            onCue?.invoke(Cue.COMBO, null, pts, combo.hebrewName)
        }
    }

    /** The horde never "falls": a new wave always comes. Only the player's death ends the run. */
    override fun preventKnockout(): Boolean = true

    override fun say(m: AiLines.Moment, force: Boolean) {}

    /** Waves fully survived. */
    /** The player left the run (it counts as a fall: score, XP and records are kept). */
    var retreated = false
        private set

    /** Ends the run now, from any moment (mid-wave, paused, or while picking an upgrade). */
    fun retreat() {
        if (engine.phase.value == Phase.OVER) return
        retreated = true
        _choice.value = null
        engine.concede(Side.ME)
    }

    val wavesSurvived: Int get() = if (state == State.CLEARED || state == State.CHOOSING) wave else wave - 1

    companion object {
        /** Lanes for 1..4 enemies. */
        val LANES = arrayOf(
            floatArrayOf(0f),
            floatArrayOf(-0.55f, 0.55f),
            floatArrayOf(-0.95f, 0f, 0.95f),
            floatArrayOf(-1.1f, -0.37f, 0.37f, 1.1f),
        )
        const val INTRO_TIME = 2.2f
        const val CLEAR_TIME = 1.8f
        const val WAVE_BONUS = 100
        const val MAX_MULTIPLIER = 4f
        const val HEALER_HEAL = 12f
        const val WAVE_HEAL_HP = 12f
        const val VITALITY_HP = 15f
        const val VAMPIRE_HP = 3f
        const val MANA_K = 0.15f
        const val SHIELD_K = 0.3f

        /** The enemies of wave [n]: more of them, and new kinds every few waves. */
        fun composition(n: Int, rnd: Random): List<EnemyKind> {
            val count = when {
                n == 1 -> 1
                n <= 3 -> 2
                n <= 6 -> 3
                n < 10 -> if (n % 2 == 0) 4 else 3
                else -> 4
            }
            val open = EnemyKind.entries.filter { it.firstWave <= n }
            val out = ArrayList<EnemyKind>()
            // A kind that appears for the first time is always in its first wave.
            open.firstOrNull { it.firstWave == n }?.let { out.add(it) }
            while (out.size < count) {
                val k = open[rnd.nextInt(open.size)]
                if (k == EnemyKind.HEALER && (out.contains(EnemyKind.HEALER) || count < 2)) continue
                if (k == EnemyKind.GOLEM && out.count { it == EnemyKind.GOLEM } >= (if (n >= 12) 2 else 1)) continue
                if (k == EnemyKind.WARLOCK && out.count { it == EnemyKind.WARLOCK } >= (if (n >= 14) 2 else 1)) continue
                out.add(k)
            }
            // A healer alone has nobody to heal.
            if (out.size == 1 && out[0] == EnemyKind.HEALER) out[0] = EnemyKind.APPRENTICE
            out.shuffle(rnd)
            return out
        }
    }
}
