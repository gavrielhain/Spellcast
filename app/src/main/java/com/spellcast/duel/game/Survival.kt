package com.spellcast.duel.game

import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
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

/**
 * Runs Survival mode on top of a [DuelEngine]: the engine's foe is the whole horde (its HP is
 * the sum of the living enemies), and this class decides who attacks, who gets hit, the waves,
 * the score and the upgrades.
 */
class SurvivalDirector(val engine: DuelEngine, private val rnd: Random = GameRandom) : FoeBrain, BossRules {
    enum class State { INTRO, FIGHT, CLEARED, CHOOSING }

    /** Moments the scene shows. */
    enum class Cue { WAVE, NEW_KIND, KILL, IMMUNE, HEAL, CLEARED, COMBO, PERFECT, PERK }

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
    private fun has(p: Perk) = stacks[Upgrade.of(p).ordinal] > 0
    /** The whole effect of perk [p] so far. */
    private fun total(p: Perk): Float = Upgrade.of(p).let { it.total(stack(it)) }
    /** Rerolls left for the upgrade choice (more come every 10 waves). */
    var rerolls = START_REROLLS
        private set
    private var phoenixUsed = false
    private var aegisReady = false
    private var guardLeft = 0
    private var soulKills = 0
    private var regenAcc = 0f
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
        val frail = 1f - min(0.5f, total(Perk.FRAIL))
        for ((i, k) in kinds.withIndex()) {
            val e = Enemy(nextId++, k, lanes[i], k.hp * hpK * frail, if (kinds.size >= 3 && i % 2 == 1) -0.5f else 0f)
            e.timer = 1.6f + i * 0.8f + rnd.nextFloat() * 0.8f
            enemies.add(e)
        }
        syncFoe()
        state = State.INTRO
        stateTimer = INTRO_TIME
        attackGap = 0f
        val heal = total(Perk.WAVE_HEAL)
        if (heal > 0f && n > 1) engine.healPlayer(heal)
        // Opening volleys chip every enemy (never down to 0: the wave still has to be fought).
        val opening = total(Perk.OPENING) * hpK + total(Perk.STARFALL) * hpK
        if (opening > 0f) for (e in enemies) e.hp = max(1f, e.hp - opening)
        syncFoe()
        aegisReady = has(Perk.AEGIS)
        guardLeft = total(Perk.GUARD).roundToInt()
        onCue?.invoke(Cue.WAVE, null, n, null)
        val fresh = EnemyKind.entries.firstOrNull { it.firstWave == n && it != EnemyKind.APPRENTICE }
        if (fresh != null) onCue?.invoke(Cue.NEW_KIND, enemies.firstOrNull { it.kind == fresh }, 0, fresh.intro)
    }

    fun pick(u: Upgrade) {
        val offered = _choice.value ?: return
        if (u !in offered && !available(u)) return
        val before = stack(u)
        stacks[u.ordinal] = before + 1
        val me = engine.me
        val gain = u.total(before + 1) - u.total(before)
        when (u.perk) {
            Perk.MANA -> me.manaRegen = DuelEngine.MANA_REGEN * (1f + total(Perk.MANA))
            Perk.VITALITY -> { me.maxHp += gain; me.hp = min(me.maxHp, me.hp + gain) }
            Perk.MAX_MANA -> { me.maxMana += gain; me.mana = min(me.maxMana, me.mana + gain) }
            Perk.ARCHMAGE -> { me.maxMana += ARCHMAGE_MANA; me.mana = min(me.maxMana, me.mana + ARCHMAGE_MANA) }
            Perk.FULL_HEAL -> me.hp = me.maxHp
            Perk.TREASURE -> score += addScore(u.perk.base * wave)
            else -> Unit
        }
        nextWave()
    }

    /** No upgrade this time: a few points instead, and on to the next wave. */
    fun skip() {
        if (_choice.value == null) return
        score += skipPoints
        nextWave()
    }

    /** Points for skipping the upgrade. */
    val skipPoints: Int get() = addScore(SKIP_POINTS * wave.toFloat())

    /** Three new choices (different from the ones shown, where the pool allows). */
    fun reroll() {
        val shown = _choice.value ?: return
        if (rerolls <= 0) return
        rerolls--
        _choice.value = offers(shown.toSet())
    }

    private fun nextWave() {
        _choice.value = null
        engine.paused = false
        startWave(wave + 1)
    }

    /** Whether [u] can be offered now: not maxed, and useful with this loadout at this wave. */
    fun available(u: Upgrade): Boolean {
        if (u.tier == UpgradeTier.BONUS) return true
        if (stack(u) >= u.maxStacks) return false
        if (u.tier == UpgradeTier.LEGENDARY && wave < LEGENDARY_FROM) return false
        val spells = engine.playerSpells
        u.spell?.let { return it in spells }
        u.element?.let { el -> return spells.any { it.damage > 0f && (it.element == el || it.element2 == el) } }
        return when (u.perk) {
            Perk.CRIT_POWER -> has(Perk.CRIT)
            Perk.SHIELD -> Spell.SHIELD in spells
            Perk.GOLEM_BANE -> wave + 1 >= EnemyKind.GOLEM.firstWave
            Perk.HEALER_BANE -> wave + 1 >= EnemyKind.HEALER.firstWave
            Perk.IMP_BANE -> wave + 1 >= EnemyKind.IMP.firstWave
            Perk.WARLOCK_BANE -> wave + 1 >= EnemyKind.WARLOCK.firstWave
            else -> true
        }
    }

    /**
     * Always three different, valid upgrades: weighted by rarity from what's left, and bonus
     * choices (full heal, treasure, a power shard) fill in when the pool runs short.
     */
    fun offers(exclude: Set<Upgrade> = emptySet()): List<Upgrade> {
        val pool = Upgrade.entries.filter { it.tier != UpgradeTier.BONUS && it !in exclude && available(it) }.toMutableList()
        val out = ArrayList<Upgrade>(3)
        while (out.size < 3 && pool.isNotEmpty()) {
            val sum = pool.sumOf { it.tier.weight.toDouble() }.toFloat()
            var r = rnd.nextFloat() * sum
            val chosen = pool.firstOrNull { r -= it.tier.weight; r <= 0f } ?: pool.last()
            pool.remove(chosen)
            out.add(chosen)
        }
        // Now and then a bonus choice even when the pool is full; always when it is short.
        val bonus = Upgrade.entries.filter { it.tier == UpgradeTier.BONUS && it !in out }.shuffled(rnd).toMutableList()
        if (out.size == 3 && rnd.nextFloat() < BONUS_CHANCE) out[2] = bonus.removeAt(0)
        while (out.size < 3) out.add(bonus.removeAt(0))
        return out
    }

    private fun addScore(points: Float): Int = (points * (1f + total(Perk.SCORE) + total(Perk.MIDAS))).toInt()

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
                regen(dt)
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

    /** Regeneration perks heal in whole points (one number a second, not a stream of crumbs). */
    private fun regen(dt: Float) {
        val rate = total(Perk.REGEN) + total(Perk.EVERLASTING)
        if (rate <= 0f) return
        regenAcc += rate * dt
        if (regenAcc >= 1f) {
            val n = regenAcc.toInt().toFloat()
            regenAcc -= n
            engine.healPlayer(n)
        }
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
            e.drawTotal = e.kind.drawTime * (1f + total(Perk.LONG_RUNES))
            e.timer = (e.kind.cadenceLo + rnd.nextFloat() * (e.kind.cadenceHi - e.kind.cadenceLo)) * cadenceK * (1f + total(Perk.SLOW))
            attackGap = gap * (if (e.kind == EnemyKind.IMP) 0.5f else 1f)
        }
    }

    /** The rune is finished: the spell flies (or the healer mends a friend). */
    private fun release(e: Enemy, rune: Spell) {
        val d = e.kind.damage * damageK * (1f - min(MAX_ARMOR, total(Perk.ARMOR)))
        val healing = e.kind == EnemyKind.HEALER && rune == Spell.HEAL
        if (!healing) {
            if (aegisReady) {
                aegisReady = false
                onCue?.invoke(Cue.PERK, e, 0, tr(R.string.srvup_blocked))
                e.healTarget = null
                return
            }
            if (rnd.nextFloat() < min(MAX_FIZZLE, total(Perk.FIZZLE))) {
                onCue?.invoke(Cue.PERK, e, 0, tr(R.string.srvup_fizzled))
                e.healTarget = null
                return
            }
        }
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
        var bonus = WAVE_BONUS * wave * (1f + total(Perk.WAVE_BONUS))
        if (!hurtThisWave) bonus *= 1.5f
        val points = addScore(bonus)
        score += points
        if (!hurtThisWave && has(Perk.PERFECT_HEAL)) engine.healPlayer(total(Perk.PERFECT_HEAL))
        if (wave % REROLL_EVERY == 0) rerolls++
        onCue?.invoke(if (hurtThisWave) Cue.CLEARED else Cue.PERFECT, null, points, null)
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
        val pts = addScore(e.kind.points * (1f + 0.1f * (wave - 1)) * multiplier)
        score += pts
        multiplier = min(MAX_MULTIPLIER + total(Perk.MULT_CAP).roundToInt(), multiplier + 0.25f)
        val heal = total(Perk.VAMPIRE)
        if (heal > 0f) engine.healPlayer(heal)
        val me = engine.me
        if (has(Perk.MANA_KILL)) me.mana = min(me.maxMana, me.mana + total(Perk.MANA_KILL))
        if (has(Perk.KILL_HASTE)) { val cut = total(Perk.KILL_HASTE); for (i in me.cooldowns.indices) me.cooldowns[i] = max(0f, me.cooldowns[i] - cut) }
        if (has(Perk.SOUL_HARVEST)) soulKills++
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
        var k = 1f + damageBonus(p, e)
        if (rnd.nextFloat() < min(MAX_CRIT, total(Perk.CRIT))) {
            k *= 2f + total(Perk.CRIT_POWER)
            onCue?.invoke(Cue.PERK, e, 0, tr(R.string.srvup_crit_hit))
        }
        val dealt = min(damage * k, e.hp)
        e.hp -= dealt
        e.flash = 1f
        lastTarget = e
        if (!e.alive) kill(e)
        // Some of the hit spills onto the others.
        val splash = total(Perk.SPLASH)
        if (splash > 0f) living.filter { it !== e }.minByOrNull { abs(it.lane - e.lane) }?.let { spill(it, dealt * splash, p) }
        if (has(Perk.CHAIN_STORM)) for (o in living.filter { it !== e }) spill(o, dealt * total(Perk.CHAIN_STORM), p)
        return dealt
    }

    /** Extra damage (as a share) [p] deals to [e] from every upgrade that applies. */
    fun damageBonus(p: Projectile, e: Enemy): Float {
        var k = 0f
        for (s in listOfNotNull(p.spell, p.partner)) Upgrade.forSpell(s)?.let { k += it.total(stack(it)) }
        val elements = listOfNotNull(p.spell.element, p.spell.element2, p.partner?.element, p.partner?.element2).toSet()
        for (el in elements) Upgrade.forElement(el).let { k += it.total(stack(it)) }
        k += total(Perk.ALL_DAMAGE) + total(Perk.POWER_SHARD) + total(Perk.ARCHMAGE) + soulKills * Perk.SOUL_HARVEST.base
        if (p.combo != null || p.dual) k += total(Perk.COMBO)
        if (p.dual) k += total(Perk.DUAL)
        if (e.hp < e.maxHp * EXECUTE_BELOW) k += total(Perk.EXECUTE)
        if (e.hp >= e.maxHp - 0.01f) k += total(Perk.FIRST_STRIKE)
        k += total(Perk.STREAK) * (multiplier - 1f) / 0.25f
        val me = engine.me
        if (me.hp < me.maxHp * LAST_STAND_BELOW) k += total(Perk.LAST_STAND)
        k += when (e.kind) {
            EnemyKind.GOLEM -> total(Perk.GOLEM_BANE)
            EnemyKind.HEALER -> total(Perk.HEALER_BANE)
            EnemyKind.IMP -> total(Perk.IMP_BANE)
            EnemyKind.WARLOCK -> total(Perk.WARLOCK_BANE)
            EnemyKind.APPRENTICE -> total(Perk.APPRENTICE_BANE)
        }
        return k
    }

    /** Spilled damage: golems shrug it off unless the spell carries lightning. */
    private fun spill(o: Enemy, amount: Float, p: Projectile) {
        if (!o.alive || amount <= 0f) return
        if (o.kind == EnemyKind.GOLEM && !p.has(Spell.LIGHTNING)) return
        o.hp -= min(o.hp, amount)
        o.flash = max(o.flash, 0.6f)
        if (!o.alive) kill(o)
    }

    override fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) {
        if (damage <= 0f) return
        hurtThisWave = true
        // Thorns: the caster in that lane takes some of it back.
        val thorns = total(Perk.THORNS)
        if (thorns > 0f) enemyAt(p.lane)?.let { if (it.kind != EnemyKind.GOLEM) { it.hp -= min(it.hp, damage * thorns); it.flash = 0.6f; if (!it.alive) kill(it) } }
        if (guardLeft > 0) { guardLeft--; return }
        multiplier = 1f
        killStreak = 0
    }

    /** The Phoenix Feather: once per run the player rises again with half their HP. */
    override fun rescuePlayer(): Boolean {
        if (!has(Perk.PHOENIX) || phoenixUsed) return false
        phoenixUsed = true
        val me = engine.me
        me.hp = me.maxHp * Perk.PHOENIX.base
        me.ghostHp = me.hp
        onCue?.invoke(Cue.PERK, null, 0, tr(R.string.srvup_reborn))
        return true
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        spellsCast++
        val me = engine.me
        if (spell == Spell.SHIELD && has(Perk.SHIELD)) {
            me.shield = max(me.shield, Spell.SHIELD_DURATION * (1f + total(Perk.SHIELD)))
        }
        val haste = min(MAX_HASTE, total(Perk.HASTE) + total(Perk.TIME_LORD))
        if (haste > 0f) me.cooldowns[spell.id] *= 1f - haste
        val thrift = min(MAX_THRIFT, total(Perk.THRIFT))
        if (thrift > 0f) me.mana = min(me.maxMana, me.mana + spell.manaCost * thrift)
        if (combo != null && has(Perk.COMBO_HEAL)) engine.healPlayer(total(Perk.COMBO_HEAL))
        if (combo != null) {
            val pts = addScore(when (combo.tier) {
                Combo.Tier.REGULAR -> 50
                Combo.Tier.STRONG -> 100
                Combo.Tier.TRIPLE -> 250
            } * multiplier)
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
        const val START_REROLLS = 2
        /** Another reroll every this many waves. */
        const val REROLL_EVERY = 10
        const val SKIP_POINTS = 60
        const val LEGENDARY_FROM = 5
        const val BONUS_CHANCE = 0.12f
        const val ARCHMAGE_MANA = 20f
        const val EXECUTE_BELOW = 0.35f
        const val LAST_STAND_BELOW = 0.35f
        // Caps, so stacking never makes the run trivial.
        const val MAX_ARMOR = 0.6f
        const val MAX_FIZZLE = 0.3f
        const val MAX_CRIT = 0.4f
        const val MAX_HASTE = 0.6f
        const val MAX_THRIFT = 0.5f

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
