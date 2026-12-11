package com.spellcast.duel.game

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// ----------------------------------------------------------------------
// Chapter 6: the Forest of Souls
// ----------------------------------------------------------------------

/** 31. Grows healing flowers in the side lanes; each heals her every second until it's shot. */
class DryadMech(b: BossBrain) : ExpansionMech(b) {
    private var tick = 1f
    override val defenseChance get() = 0.15f
    override fun cadence() = 2.7f to 3.2f
    override fun firstSpecial() = 5f
    override fun chooseAttack() = Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 12f, 1.35f, ShotKind.THORN) }

    override fun startSpecial(): Boolean {
        if (aliveTargets >= 2) { brain.nextSpecialIn(4f); return false }
        brain.beginSpecial(BossBrain.Special.BLOOM, 1.1f, "הדריאדה מצמיחה פרח מרפא – צייר לחש מעל הפרח!")
        brain.bark(listOf("פרחו, יקיריי!", "היער מרפא את שלו.").random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        spawnTarget(MechTarget.Kind.FLOWER, FLOWER_HP)
        brain.nextSpecialIn(13f + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) {
        updateTargets(dt)
        if (aliveTargets == 0) { tick = 1f; return }
        tick -= dt
        if (tick <= 0f) {
            tick += 1f
            if (foe.hp < foe.maxHp) {
                val heal = FLOWER_HPS * aliveTargets
                engine.healFoe(heal)
                brain.cue(BossBrain.Cue.LIFESTEAL, 0f, heal)
            }
        }
    }

    override fun onPlayerHit(p: Projectile): Outcome? = hitTarget(p, if (p.has(Spell.FIREBALL)) 1.4f else 1f)

    override fun onTargetDown(t: MechTarget) {
        pop("הפרח נקטף!", 0xFFB8FF9A.toInt())
        brain.bark(listOf("לא! הפרח שלי!", "עוד יצמחו אחרים.").random(GameRandom))
    }

    override fun counterSpell(): Spell? = null

    override fun reset() { super.reset(); tick = 1f }

    companion object {
        const val FLOWER_HP = 14f
        const val FLOWER_HPS = 1.8f
    }
}

/** 32. Every arrow that hits leaves a hunter's mark; the hunting shot hurts more per mark. Heal wipes them. */
class GhostHunterMech(b: BossBrain) : ExpansionMech(b) {
    /** Marks on the player (0..[MAX_MARKS]). */
    var marks = 0
        private set
    override val defenseChance get() = 0.15f
    override fun cadence() = 2.4f to 3.0f
    override fun drawTime() = 0.5f
    override fun firstSpecial() = 11f
    override fun chooseAttack() = Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.FIREBALL, 10.5f, 1.1f, ShotKind.ARROW, curve = (GameRandom.nextFloat() - 0.5f) * 0.6f) }

    override fun startSpecial(): Boolean {
        brain.beginSpecial(BossBrain.Special.HUNT, 1.6f, "הצייד מכוון את חץ הציד – הרם מגן!")
        brain.bark(listOf(if (marks > 0) "סימנתי אותך. עכשיו – הציד." else "חץ אחד. מטרה אחת.", "אל תזוז...").random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        brain.cast(Spell.FIREBALL, HUNT_BASE + HUNT_PER_MARK * marks, 0.75f, ShotKind.ARROW, curve = 0f, mana = 20f)
        brain.nextSpecialIn(12f + GameRandom.nextFloat() * 2f)
    }

    override fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) {
        if (p.kind != ShotKind.ARROW || (outcome != Outcome.HIT && outcome != Outcome.PIERCE)) return
        if (marks < MAX_MARKS) {
            marks++
            pop("סימן ציד " + ltr("$marks/$MAX_MARKS"), brain.boss.glow, onMe = true)
        }
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (marks > 0 && (spell == Spell.HEAL || spell == Spell.LIGHT_BEAM || spell == Spell.BUBBLE)) {
            marks = 0
            brain.cue(BossBrain.Cue.CLEANSED)
            pop("הסימנים נמחקו!", 0xFF9AFFB0.toInt(), onMe = true)
        }
    }

    override fun counterSpell(): Spell? = if (marks >= 2) Spell.HEAL else null

    override fun reset() { super.reset(); marks = 0 }

    companion object {
        const val MAX_MARKS = 3
        const val HUNT_BASE = 8f
        const val HUNT_PER_MARK = 6f
    }
}

/**
 * 33. Webs stick to you and halve your spells until fire burns them; egg sacs in the side lanes
 * hatch into spiderlings that bite until lightning scares them off.
 */
class SpiderQueenMech(b: BossBrain) : ExpansionMech(b) {
    /** Seconds the player stays webbed. */
    var web = 0f
        private set
    /** Spiderlings biting the player. */
    var spiders = 0
        private set
    private var tick = 1f
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 8f
    override fun chooseAttack() = Spell.FIREBALL
    override fun fire(s: Spell) { brain.cast(Spell.ICE, 7f, 1.4f, ShotKind.WEB) }

    override fun startSpecial(): Boolean {
        if (aliveTargets >= 2) { brain.nextSpecialIn(4f); return false }
        brain.beginSpecial(BossBrain.Special.BROOD, 1.0f, "המלכה מטילה ביצה – נפץ אותה לפני שהיא בוקעת!")
        brain.bark(listOf("ילדיי, הגיע הזמן לאכול.", "עוד מעט יהיו לך חברים...").random(GameRandom))
        return true
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        spawnTarget(MechTarget.Kind.EGG, EGG_HP)
        brain.nextSpecialIn(15f + GameRandom.nextFloat() * 2f)
    }

    override fun update(dt: Float) {
        updateTargets(dt)
        web = max(0f, web - dt)
        for (t in targets) if (t.alive && t.age >= HATCH) {
            t.hp = 0f
            spiders = min(MAX_SPIDERS, spiders + 2)
            brain.cue(BossBrain.Cue.TARGET_DOWN, t.lane)
            pop("הביצה בקעה!", 0xFFC07AFF.toInt(), onMe = true)
            brain.warn("עכבישים עליך! ברק יגרש אותם", 2f)
        }
        if (spiders <= 0) { tick = 1f; return }
        tick -= dt
        if (tick <= 0f) {
            tick += 1f
            engine.bossDot(Side.ME, SPIDER_DPS * spiders * brain.difficulty.damageK)
        }
    }

    override fun onPlayerHit(p: Projectile): Outcome? = hitTarget(p)

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (web <= 0f) return damage
        brain.cue(BossBrain.Cue.RESISTED, p.lane, damage * WEB_K)
        return damage * WEB_K
    }

    override fun onPlayerDamaged(p: Projectile, damage: Float, outcome: Outcome) {
        if (p.kind != ShotKind.WEB || outcome != Outcome.HIT) return
        web = WEB_TIME
        pop("נדבקת לרשת! הלחשים שלך חלשים", 0xFFE0D0FF.toInt(), onMe = true)
    }

    override fun onPlayerCast(spell: Spell, p: Projectile?, combo: Combo?) {
        if (web > 0f && spell.element == Element.FIRE) {
            web = 0f
            brain.cue(BossBrain.Cue.CLEANSED)
            pop("הרשת נשרפה!", 0xFFFFA040.toInt(), onMe = true)
        }
        if (spiders > 0 && (spell.element == Element.LIGHTNING || spell == Spell.VORTEX)) {
            brain.cue(BossBrain.Cue.BATS_CLEARED, 0f, spiders.toFloat())
            pop("העכבישים ברחו!", 0xFFE6F6FF.toInt(), onMe = true)
            spiders = 0
        }
    }

    override fun counterSpell(): Spell? = when {
        web > 0f -> Spell.FIREBALL
        spiders > 0 -> Spell.LIGHTNING
        else -> null
    }

    override fun reset() { super.reset(); web = 0f; spiders = 0; tick = 1f }

    companion object {
        const val EGG_HP = 12f
        const val HATCH = 9f
        const val MAX_SPIDERS = 6
        const val SPIDER_DPS = 0.4f
        const val WEB_TIME = 5f
        const val WEB_K = 0.7f
    }
}

/** 34. Wears one of three spirit masks: immune to its element and weak to another. */
class ShamanMech(b: BossBrain) : ExpansionMech(b) {
    /** The current mask: FIREBALL, ICE or LIGHTNING (the element it's immune to). */
    var mask = Spell.FIREBALL
        private set
    override val defenseChance get() = 0.14f
    override fun cadence() = 2.8f to 3.4f
    override fun firstSpecial() = 9f
    override fun chooseAttack() = mask
    override fun fire(s: Spell) { brain.cast(mask, 9.5f, if (mask == Spell.LIGHTNING) 0.8f else 1.4f, ShotKind.SPIRIT) }

    /** The basic attack that breaks [m]. */
    fun weakness(m: Spell = mask): Spell = when (m) {
        Spell.FIREBALL -> Spell.ICE
        Spell.ICE -> Spell.LIGHTNING
        else -> Spell.FIREBALL
    }

    override fun startSpecial(): Boolean {
        val next = (ExpansionMech.BASIC - mask).random(GameRandom)
        brain.beginSpecial(BossBrain.Special.MASK, 0.9f, "השמאן מחליף מסכה – ${maskName(next)}! " + ExpansionMech.spellCall(weakness(next)) + " שובר אותה")
        pending = next
        return true
    }

    private var pending = Spell.ICE

    override fun releaseSpecial(sp: BossBrain.Special) {
        mask = pending
        brain.bark(listOf("האבות בחרו!", "פנים חדשות, כוח חדש.").random(GameRandom))
        brain.nextSpecialIn(9f + GameRandom.nextFloat() * 2f)
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        val e = ExpansionMech.basicOf(p) ?: return damage
        return when (e) {
            weakness() -> { brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (WEAK_K - 1f)); damage * WEAK_K }
            mask -> { brain.cue(BossBrain.Cue.RESISTED, p.lane, damage * IMMUNE_K); damage * IMMUNE_K }
            else -> damage
        }
    }

    override fun counterSpell(): Spell = weakness()
    override fun avoid(): Set<Spell> = setOf(mask)

    override fun reset() { super.reset(); mask = Spell.FIREBALL; pending = Spell.ICE }

    companion object {
        const val WEAK_K = 1.4f
        const val IMMUNE_K = 0.25f
        fun maskName(m: Spell) = when (m) {
            Spell.FIREBALL -> "מסכת אש"
            Spell.ICE -> "מסכת קרח"
            else -> "מסכת סערה"
        }
    }
}

/** 35. Goes through the seasons: spring heals it, autumn rains leaves, winter hardens its bark (fire burns through). */
class TreantMech(b: BossBrain) : ExpansionMech(b) {
    enum class Season(val hebrew: String, val color: Int) {
        SPRING("אביב", 0xFF9AFF7A.toInt()), SUMMER("קיץ", 0xFFFFD050.toInt()),
        AUTUMN("סתיו", 0xFFFF8A3A.toInt()), WINTER("חורף", 0xFFCFF4FF.toInt()),
    }

    var season = Season.SUMMER
        private set
    /** 0..1 progress through the current season. */
    var seasonT = 0f
        private set
    private var tick = 1f
    override val defenseChance get() = 0.1f
    override fun cadence() = if (season == Season.AUTUMN) 2.2f to 2.7f else 3.2f to 3.8f
    override fun drawTime() = 0.7f
    override fun chooseAttack() = Spell.FIREBALL
    override fun fire(s: Spell) {
        if (season == Season.AUTUMN) {
            for (i in 0 until 3) brain.later(i * 0.2f) {
                brain.cast(Spell.FIREBALL, LEAF_DAMAGE, 1.6f, ShotKind.LEAF, curve = (i - 1) * 0.8f, mana = 5f)
            }
        } else brain.cast(Spell.FIREBALL, 11f, 1.5f, ShotKind.SEED)
    }

    override fun update(dt: Float) {
        seasonT += dt / SEASON_TIME
        if (seasonT >= 1f) {
            seasonT = 0f
            season = Season.entries[(season.ordinal + 1) % Season.entries.size]
            brain.cue(BossBrain.Cue.PHASE, 0f, 0f)
            when (season) {
                Season.SPRING -> brain.warn("אביב: העץ מתחדש – תקוף חזק!", 2.2f)
                Season.AUTUMN -> brain.warn("סתיו: מטר עלים בדרך!", 2.2f)
                Season.WINTER -> brain.warn("חורף: הקליפה קשה – רק אש חודרת!", 2.2f)
                Season.SUMMER -> brain.warn("קיץ", 1.2f)
            }
            brain.bark(when (season) {
                Season.SPRING -> "אני פורח מחדש."
                Season.AUTUMN -> "העלים נושרים... עליך."
                Season.WINTER -> "הקליפה שלי קשה כמו קרח."
                Season.SUMMER -> "השמש מחממת את השורשים."
            })
        }
        if (season != Season.SPRING) { tick = 1f; return }
        tick -= dt
        if (tick <= 0f) {
            tick += 1f
            if (foe.hp < foe.maxHp) {
                engine.healFoe(SPRING_HPS)
                brain.cue(BossBrain.Cue.LIFESTEAL, 0f, SPRING_HPS)
            }
        }
    }

    override fun damageToBoss(p: Projectile, damage: Float): Float {
        if (season != Season.WINTER) return damage
        return if (p.spell.element == Element.FIRE || p.partner?.element == Element.FIRE) {
            brain.cue(BossBrain.Cue.WEAK_HIT, p.lane, damage * (FIRE_K - 1f))
            damage * FIRE_K
        } else {
            brain.cue(BossBrain.Cue.RESISTED, p.lane, damage * BARK_K)
            damage * BARK_K
        }
    }

    override fun counterSpell(): Spell? = if (season == Season.WINTER) Spell.FIREBALL else null

    override fun reset() { super.reset(); season = Season.SUMMER; seasonT = 0f; tick = 1f }

    companion object {
        const val SEASON_TIME = 10f
        const val SPRING_HPS = 2f
        const val LEAF_DAMAGE = 3.5f
        const val BARK_K = 0.35f
        const val FIRE_K = 1.3f
    }
}

/**
 * 36. Chapter 6 final, three phases: hides among three trees (the real one shimmers), soul wisps
 * heal her, then a storm of souls.
 */
class ForestSpiritMech(b: BossBrain) : PhasedMech(b, listOf(P2, P3)) {
    private var tick = 1f
    override val defenseChance get() = if (stage == 1) 0.1f else 0.16f
    override fun cadence() = when (stage) {
        1 -> 2.6f to 3.2f
        2 -> 2.7f to 3.3f
        else -> 2.2f to 2.7f
    }
    override fun drawTime() = if (stage == 3) 0.5f else 0.6f
    override fun firstSpecial() = 0.5f
    override fun chooseAttack(): Spell = if (stage == 3 && GameRandom.nextFloat() < 0.3f) Spell.LIGHTNING else Spell.FIREBALL
    override fun fire(s: Spell) {
        if (s == Spell.LIGHTNING) brain.cast(Spell.LIGHTNING, 6f, 0.7f)
        else brain.cast(Spell.FIREBALL, 10.5f, 1.4f, ShotKind.SPIRIT, lane = brain.randomLane())
    }

    override fun onPhase(n: Int) {
        if (n == 2) {
            brain.figures.clear()
            brain.bark("נשמות היער – אליי!")
            brain.warn("נשמות קטנות מרפאות אותה – פגע בהן!", 2.5f)
            brain.nextSpecialIn(1.5f)
        } else {
            targets.forEach { it.hp = 0f }
            brain.bark("היער כולו יסער עליך!")
            brain.warn("שלב אחרון: סערת נשמות!", 2.5f)
            brain.nextSpecialIn(5f)
        }
    }

    override fun startSpecial(): Boolean = when (stage) {
        1 -> { brain.beginSpecial(BossBrain.Special.SPLIT, 0.9f, if (brain.fightTime < 3f) null else "היא מתחבאת בין העצים!"); true }
        2 -> {
            if (aliveTargets >= 2) { brain.nextSpecialIn(3f); false } else {
                brain.beginSpecial(BossBrain.Special.BLOOM, 1.0f, "נשמה חדשה מגיעה לרפא אותה!")
                true
            }
        }
        else -> {
            brain.beginSpecial(BossBrain.Special.SOUL_STORM, 1.6f, "סערת נשמות – הרם מגן!")
            brain.bark(listOf("הרוחות צועקות!", "שמע את קולות היער!").random(GameRandom))
            true
        }
    }

    override fun releaseSpecial(sp: BossBrain.Special) {
        when (sp) {
            BossBrain.Special.SPLIT -> { brain.split(3); brain.nextSpecialIn(13f) }
            BossBrain.Special.BLOOM -> { spawnTarget(MechTarget.Kind.WISP, WISP_HP); brain.nextSpecialIn(9f + GameRandom.nextFloat() * 2f) }
            BossBrain.Special.SOUL_STORM -> {
                brain.cast(Spell.FIREBALL, STORM_DAMAGE, 0.9f, ShotKind.SPIRIT, curve = 0f, mana = 25f)
                brain.nextSpecialIn(9f + GameRandom.nextFloat() * 2f)
            }
            else -> Unit
        }
    }

    override fun update(dt: Float) {
        updateTargets(dt)
        if (stage == 1) {
            shimmer(2.8f, 0.9f)
            if (brain.figures.count { it.alive } <= 1 && brain.special == null && brain.figures.isNotEmpty()) brain.specialWithin(3f)
        }
        checkPhase()
        if (stage != 2 || aliveTargets == 0) { tick = 1f; return }
        tick -= dt
        if (tick <= 0f) {
            tick += 1f
            val heal = WISP_HPS * aliveTargets
            if (foe.hp < foe.maxHp * P2) {
                engine.healFoe(heal)
                brain.cue(BossBrain.Cue.LIFESTEAL, 0f, heal)
            }
        }
    }

    override fun onPlayerHit(p: Projectile): Outcome? = if (stage == 1) hitFigures(p) else hitTarget(p)

    override fun reset() { super.reset(); tick = 1f }

    companion object {
        const val P2 = 0.66f
        const val P3 = 0.33f
        const val WISP_HP = 14f
        const val WISP_HPS = 1.2f
        const val STORM_DAMAGE = 17f
    }
}
