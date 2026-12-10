package com.spellcast.duel.game

import kotlin.random.Random

enum class Difficulty(
    val hebrew: String,
    val wizardName: String,
    val title: String,
    val robe: Int,
    val glow: Int,
    val thinkMin: Float,
    val thinkMax: Float,
    val drawSpeed: Float,
    val defendChance: Float,
    val reactMin: Float,
    val reactMax: Float,
    val level: Int,
    val xpWin: Int,
    val xpLoss: Int,
    /** Chance to chain a second, different attack right away for a COMBO. */
    val comboChance: Float,
) {
    EASY("קל", "נוני השוליה", "שוליה מגמגם", 0xFF3D6B4F.toInt(), 0xFF9CFFB0.toInt(), 1.5f, 2.3f, 0.9f, 0.3f, 0.5f, 0.75f, 2, 100, 30, 0.1f),
    MEDIUM("בינוני", "אלדרה", "מכשפת הסערה", 0xFF1E3F7A.toInt(), 0xFF8FD8FF.toInt(), 1.0f, 1.6f, 1.2f, 0.55f, 0.3f, 0.48f, 8, 160, 40, 0.3f),
    HARD("קשה", "מורבק", "אדון הצללים", 0xFF2A0F2E.toInt(), 0xFFFF3D5A.toInt(), 0.6f, 1.1f, 1.5f, 0.8f, 0.2f, 0.34f, 20, 250, 50, 0.5f);

    val spells: List<Spell>
        get() = Spell.entries.filter { it.unlockLevel <= level }

    /** Chance to follow a spell with its partner for a named combo (medium and hard only). */
    val namedComboChance: Float
        get() = when (this) { EASY -> 0f; MEDIUM -> 0.25f; HARD -> 0.4f }
}

/** Personality lines in Hebrew, per difficulty. */
object AiLines {
    enum class Moment { START, HIT_YOU, GOT_HIT, BLOCKED, LOW_HP, WIN, LOSE }

    private val lines: Map<Difficulty, Map<Moment, List<String>>> = mapOf(
        Difficulty.EASY to mapOf(
            Moment.START to listOf("אה... שלום! אני עדיין לומד, תהיה עדין?", "קראתי את כל ספר הלחשים! טוב... את רובו."),
            Moment.HIT_YOU to listOf("וואו! זה עבד?!", "יש! ראית את זה?", "אופס, סליחה! בעצם... לא סליחה!"),
            Moment.GOT_HIT to listOf("איי! זה כואב!", "רגע, לא הייתי מוכן!", "המורה לא לימד אותנו את זה!"),
            Moment.BLOCKED to listOf("המגן עבד! אמא תהיה גאה!", "הא! חסמתי!"),
            Moment.LOW_HP to listOf("אולי נעשה הפסקה קצרה?...", "אני חושב ששכחתי לחש חשוב..."),
            Moment.WIN to listOf("ניצחתי?! אני הולך לספר לכולם!"),
            Moment.LOSE to listOf("טוב... אחזור לספרייה ללמוד עוד."),
        ),
        Difficulty.MEDIUM to mapOf(
            Moment.START to listOf("הסערה כבר מחכה לך.", "תראה לי מה למדת, קוסם צעיר."),
            Moment.HIT_YOU to listOf("הרגשת את הרוח?", "צפוי מדי.", "הברק לא מחכה לאף אחד."),
            Moment.GOT_HIT to listOf("מכה לא רעה... בשביל מתחיל.", "עכשיו הכעסת את הסערה!"),
            Moment.BLOCKED to listOf("חשבת שלא אראה את זה מגיע?", "שקוף מדי."),
            Moment.LOW_HP to listOf("אתה חזק ממה שחשבתי...", "הסערה... נחלשת?"),
            Moment.WIN to listOf("הסערה תמיד מנצחת."),
            Moment.LOSE to listOf("כבוד. הרווחת את הניצחון הזה."),
        ),
        Difficulty.HARD to mapOf(
            Moment.START to listOf("עוד נשמה שבאה למות בזירה שלי.", "הצללים לוחשים את שמך... בבוז."),
            Moment.HIT_YOU to listOf("חלש.", "זה כל מה שיש לך?", "כרע ברך."),
            Moment.GOT_HIT to listOf("שריטה. לא יותר.", "אתה תשלם על זה!"),
            Moment.BLOCKED to listOf("הקסם שלך שקוף כמו זכוכית.", "צפיתי בזה לפני שנולדת."),
            Moment.LOW_HP to listOf("לא... זה לא ייתכן!", "הצללים... עזבו אותי?"),
            Moment.WIN to listOf("הצללים בולעים עוד קוסם."),
            Moment.LOSE to listOf("הפעם... ניצחת. אבל הצללים זוכרים."),
        ),
    )

    fun pick(d: Difficulty, m: Moment): String = lines[d]?.get(m)?.random() ?: ""
}

/** Anything that controls the opponent in single player: the AI wizard or a boss. */
interface FoeBrain {
    var onLine: ((String) -> Unit)?
    fun update(dt: Float)
    fun say(m: AiLines.Moment, force: Boolean = false)
}

/**
 * The AI wizard. It "draws" each rune for a while before the spell fires (a visible tell),
 * reacts to incoming spells with a difficulty-scaled chance and delay, heals when hurt and
 * saves up for a meteor on hard.
 */
class AiWizard(private val engine: DuelEngine, val difficulty: Difficulty) : FoeBrain {
    private var think = 1.5f
    private var drawing: Spell? = null
    private var drawTime = 0f
    private var drawTotal = 1f
    private val seen = HashSet<Int>()
    private val pendingDefense = ArrayList<Pair<Float, Int>>() // (time to react, projectile id)
    override var onLine: ((String) -> Unit)? = null
    private var lineCooldown = 0f
    private var saidLowHp = false

    private val foe get() = engine.foe
    private val me get() = engine.me

    override fun say(m: AiLines.Moment, force: Boolean) {
        if (!force && lineCooldown > 0f) return
        if (!force && Random.nextFloat() > 0.55f) return
        lineCooldown = 4f
        onLine?.invoke(AiLines.pick(difficulty, m))
    }

    override fun update(dt: Float) {
        lineCooldown -= dt
        if (engine.phase.value != Phase.FIGHT) return

        if (!saidLowHp && foe.hp < 30f) { saidLowHp = true; say(AiLines.Moment.LOW_HP, force = true) }

        // Notice new incoming projectiles and maybe plan a defense.
        // A steam cloud on the AI hides incoming spells: it reacts later and less often.
        val blinded = foe.steam > 0f
        for (p in engine.incoming(Side.FOE)) {
            if (seen.add(p.id)) {
                val chance = difficulty.defendChance * (if (p.spell == Spell.METEOR) 1.2f else 1f) * (if (blinded) 0.5f else 1f)
                if (Random.nextFloat() < chance) {
                    val react = (difficulty.reactMin + Random.nextFloat() * (difficulty.reactMax - difficulty.reactMin)) * (if (blinded) 2.2f else 1f)
                    pendingDefense.add(react to p.id)
                }
            }
        }
        val ready = pendingDefense.filter { it.first <= 0f }
        pendingDefense.replaceAll { (it.first - dt) to it.second }
        for (r in ready) {
            pendingDefense.remove(r)
            val stillComing = engine.incoming(Side.FOE).any { it.id == r.second }
            if (stillComing && foe.shield <= 0f && foe.vortex <= 0f) startDefense()
        }

        if (drawing != null) {
            drawTime += dt
            foe.drawProgress = (drawTime / drawTotal).coerceIn(0f, 1f)
            if (drawTime >= drawTotal) {
                val s = drawing!!
                drawing = null
                foe.drawing = null
                if (!engine.castFoe(s)) think = 0.4f
                else {
                    val partner = comboPartner(s)
                    if (partner != null) startDrawing(partner)
                    else if (s.isProjectile && Random.nextFloat() < difficulty.comboChance) {
                        // Chain a different attack inside the combo window.
                        chooseAttack(exclude = s)?.let { startDrawing(it) }
                    }
                }
            }
            return
        }

        think -= dt
        if (think > 0f) return
        think = difficulty.thinkMin + Random.nextFloat() * (difficulty.thinkMax - difficulty.thinkMin)
        chooseAttack()?.let { startDrawing(it) }
    }

    private fun startDefense() {
        val canVortex = Spell.VORTEX in difficulty.spells && foe.mana >= Spell.VORTEX.manaCost &&
            foe.cooldowns[Spell.VORTEX.id] <= 0f && Random.nextFloat() < 0.4f
        val spell = if (canVortex) Spell.VORTEX else Spell.SHIELD
        if (foe.mana < spell.manaCost || foe.cooldowns[spell.id] > 0f) return
        startDrawing(spell, urgent = true)
    }

    private fun startDrawing(spell: Spell, urgent: Boolean = false) {
        drawing = spell
        drawTime = 0f
        val base = when (spell) {
            Spell.SHIELD -> 0.35f
            Spell.HEAL -> 0.3f
            Spell.ICE -> 0.45f
            Spell.FIREBALL -> 0.6f
            Spell.LIGHTNING -> 0.7f
            Spell.VORTEX -> 0.6f
            Spell.METEOR -> 1.1f
        }
        drawTotal = base / difficulty.drawSpeed * (if (urgent) 0.8f else 1f)
        foe.drawing = spell
        foe.drawProgress = 0f
    }

    /** Picks the second half of a named combo after [first], or null. */
    private fun comboPartner(first: Spell): Spell? {
        if (Random.nextFloat() >= difficulty.namedComboChance) return null
        val options = when (first) {
            Spell.FIREBALL -> listOf(Spell.ICE, Spell.LIGHTNING)
            Spell.ICE -> listOf(Spell.LIGHTNING)
            Spell.LIGHTNING -> listOf(Spell.FIREBALL, Spell.ICE)
            Spell.SHIELD -> listOf(Spell.VORTEX)
            Spell.HEAL -> listOf(Spell.SHIELD)
            else -> emptyList()
        }.filter { usable(it) }
        return options.randomOrNull()
    }

    private fun usable(s: Spell): Boolean {
        if (s !in difficulty.spells) return false
        if (foe.cooldowns[s.id] > 0f) return false
        return if (s == Spell.METEOR) foe.mana >= DuelEngine.MAX_MANA - 0.5f else foe.mana >= s.manaCost
    }

    private fun chooseAttack(exclude: Spell? = null): Spell? {
        if (usable(Spell.METEOR) && Random.nextFloat() < 0.7f) return Spell.METEOR
        if (foe.hp < 40f && usable(Spell.HEAL) && Random.nextFloat() < 0.5f) return Spell.HEAL
        // On hard, save mana for a meteor sometimes.
        if (difficulty == Difficulty.HARD && exclude == null && foe.mana > 75f && Random.nextFloat() < 0.15f) return null
        val options = ArrayList<Pair<Spell, Float>>()
        if (usable(Spell.FIREBALL) && exclude != Spell.FIREBALL) options.add(Spell.FIREBALL to 3f)
        if (usable(Spell.ICE) && exclude != Spell.ICE) options.add(Spell.ICE to (if (me.mana > 70f) 3f else 1.5f))
        if (usable(Spell.LIGHTNING) && exclude != Spell.LIGHTNING) options.add(Spell.LIGHTNING to (if (me.shield > 0f) 0.5f else 2.5f))
        if (options.isEmpty()) return null
        val total = options.sumOf { it.second.toDouble() }.toFloat()
        var r = Random.nextFloat() * total
        for ((s, w) in options) {
            r -= w
            if (r <= 0f) return s
        }
        return options.last().first
    }
}
