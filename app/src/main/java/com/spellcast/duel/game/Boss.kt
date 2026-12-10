package com.spellcast.duel.game

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * The six bosses of "Wizard's Journey". Each has more HP than a normal wizard, a color theme,
 * Hebrew lines and a unique mechanic implemented in [BossBrain].
 *
 * Balance target: a fight lasts about 1-3 minutes. A typical player deals roughly 3-5 damage
 * per second (mana regen 11/s at ~0.65 damage per mana, minus misses and defense), so the HP
 * below ramps from ~1 minute (220 HP, no tricks) to ~2.5 minutes (480 HP, three phases).
 * Boss damage ramps from ~1.7 to ~3 raw damage per second; see BossBalanceTest.
 */
enum class Boss(
    val hebrewName: String,
    val title: String,
    val introLine: String,
    val howTo: String,
    val maxHp: Float,
    val robe: Int,
    val glow: Int,
    /** Theme color for UI and effects. */
    val theme: Int,
    val xpFirst: Int,
    val xpRepeat: Int,
) {
    FIRE_APPRENTICE(
        "שוליית האש", "לוחש הגחלים",
        "אש! אש בכל מקום! ...אה, סליחה. התכוונתי: היכון לגורלך!",
        "הוא מטיל רק כדורי אש, ולאט. כשכדור אש מתקרב – צייר עיגול (מגן). בין ההטלות שלו – תקוף!",
        280f, 0xFF8A3212.toInt(), 0xFFFFA040.toInt(), 0xFFFF7A1A.toInt(), 200, 60
    ),
    ICE_WITCH(
        "מכשפת הקרח", "גבירת הסופה הלבנה",
        "הלב שלי קפא לפני אלף חורפים. עכשיו תורך.",
        "היא יורה חודי קרח, לפעמים במטח של 3, ומאטה את המאנה שלך. מגן חוסם רק חוד אחד – אז תקוף בין המטחים, ורפא את עצמך אחרי מטח.",
        280f, 0xFF1B4E78.toInt(), 0xFF9FF4FF.toInt(), 0xFF7FE0FF.toInt(), 260, 75
    ),
    LIGHTNING_LORD(
        "אדון הברקים", "שליט הסערה",
        "שמעת את הרעם? זה הצחוק שלי.",
        "מטיל ברקים מהר מאוד. כל 15 שניות הוא טוען ברק ענק עם אזהרה על המסך – הרם מגן בדיוק בזמן (המגן חוסם אותו לגמרי), או החזר אותו במערבולת!",
        300f, 0xFF16224E.toInt(), 0xFF8FD8FF.toInt(), 0xFF8FB8FF.toInt(), 320, 90
    ),
    MIRROR_SPIRIT(
        "רוח המראות", "ההשתקפות שלך",
        "כל לחש שתטיל... יחזור אליך.",
        "כל כמה שניות היא מתחילה לנצנץ ונכנסת למצב מראה זוהר. לחש שמוטל או נוחת בזמן הזה חוזר אליך! חכה שהזוהר ייעלם – ואז תקוף.",
        320f, 0xFF3A3A5E.toInt(), 0xFFE6E0FF.toInt(), 0xFFC8B4FF.toInt(), 380, 105
    ),
    NECROMANCER(
        "הנקרומנסר", "אדון העצמות",
        "המתים משרתים אותי. בקרוב גם אתה.",
        "הוא מזמן גולגולות שמרחפות אליך לאט – צייר לחש תוקף ממש על גולגולת כדי לנפץ אותה. כשהוא פותח בטקס ריפוי ירוק – פגע בו כדי לשבור את הטקס!",
        280f, 0xFF1A1A22.toInt(), 0xFF6CFF8A.toInt(), 0xFF5CFF7A.toInt(), 450, 120
    ),
    DRAGON(
        "הדרקון הקדום", "סוף כל הקוסמים",
        "אלף קוסמים עמדו כאן לפניך. אף אחד מהם לא יצא.",
        "שלב 1: כשהוא שואף אוויר – הרם מגן נגד נשיפת האש. שלב 2: הוא עף – באוויר רק ברק פוגע בו! כשהוא צולל הגן, ותקוף כשהוא נוחת. שלב 3 (מתחת ל־30%): זעם – מהיר יותר. תחזיק מעמד!",
        430f, 0xFF5A1010.toInt(), 0xFFFF5A1F.toInt(), 0xFFFF3D1F.toInt(), 800, 200
    );

    val number: Int get() = ordinal + 1

    /**
     * Spells up to this unlock level are available in this fight even for a lower-level
     * player, because the boss's mechanic needs them (lightning vs the dragon, vortex...).
     */
    val spellLevel: Int get() = when (this) {
        FIRE_APPRENTICE -> 1
        ICE_WITCH -> 3
        else -> 6
    }
    val isFinal: Boolean get() = this == DRAGON

    companion object {
        const val DRAGON_SLAYER_TITLE = "קוטל הדרקון"
        const val XP_LOSS = 30
    }
}

/** Hebrew taunts per boss and moment. */
object BossLines {
    private val lines: Map<Boss, Map<AiLines.Moment, List<String>>> = mapOf(
        Boss.FIRE_APPRENTICE to mapOf(
            AiLines.Moment.START to listOf("המורה שלי אמר שאני מוכן. אני... די בטוח שהוא התכוון לזה."),
            AiLines.Moment.HIT_YOU to listOf("חם, נכון?!", "ראית? לא שרפתי את הגבות הפעם!", "בום! ...אני אוהב בום."),
            AiLines.Moment.GOT_HIT to listOf("איי! זה לא היה בשיעור!", "היי! זה כמעט כיבה לי את האש!"),
            AiLines.Moment.BLOCKED to listOf("מגן? זה בכלל מותר?", "אוף! עיגול טיפשי!"),
            AiLines.Moment.LOW_HP to listOf("הגחלים שלי... מתקררות..."),
            AiLines.Moment.WIN to listOf("ניצחתי! אני חייב לספר לכל הכיתה!"),
            AiLines.Moment.LOSE to listOf("טוב... המסע שלך רק מתחיל. ושלי – נגמר בכוויה."),
        ),
        Boss.ICE_WITCH to mapOf(
            AiLines.Moment.START to listOf("הרוח הקרה כבר מלטפת את הלחיים שלך."),
            AiLines.Moment.HIT_YOU to listOf("קפא.", "הרגשת את הצמרמורת?", "הקרח זוכר כל פגיעה."),
            AiLines.Moment.GOT_HIT to listOf("סדק... קטן.", "אש? באמת? כמה צפוי."),
            AiLines.Moment.BLOCKED to listOf("הקרח שלי מנפץ אש.", "חשבת שלא אראה?"),
            AiLines.Moment.LOW_HP to listOf("לא... האביב לא יבוא!"),
            AiLines.Moment.WIN to listOf("עוד פסל קרח לאוסף שלי."),
            AiLines.Moment.LOSE to listOf("החורף... נמס..."),
        ),
        Boss.LIGHTNING_LORD to mapOf(
            AiLines.Moment.START to listOf("הסערה לא מחכה לאף אחד."),
            AiLines.Moment.HIT_YOU to listOf("מהיר מדי בשבילך?", "זאפ!", "הרעם הוא המנגינה שלי."),
            AiLines.Moment.GOT_HIT to listOf("ניצוץ קטן. לא יותר.", "אתה מעז?!"),
            AiLines.Moment.BLOCKED to listOf("ברקים לא נעצרים. הם מחכים.", "מגן חמוד."),
            AiLines.Moment.LOW_HP to listOf("הענן... מתפזר!"),
            AiLines.Moment.WIN to listOf("הסערה עוברת. אתה לא."),
            AiLines.Moment.LOSE to listOf("הרעם... שותק..."),
        ),
        Boss.MIRROR_SPIRIT to mapOf(
            AiLines.Moment.START to listOf("אני רואה אותך. אני אתה."),
            AiLines.Moment.HIT_YOU to listOf("הכאב שלך משתקף יפה.", "מכה במראה – מכה בעצמך."),
            AiLines.Moment.GOT_HIT to listOf("סדק בזכוכית...", "תפסת אותי בין ההשתקפויות."),
            AiLines.Moment.BLOCKED to listOf("כל מה שתטיל – יחזור.", "תודה על המתנה."),
            AiLines.Moment.LOW_HP to listOf("המראה... נשברת!"),
            AiLines.Moment.WIN to listOf("עכשיו אתה רק השתקפות."),
            AiLines.Moment.LOSE to listOf("אלף רסיסים... ובכל אחד – אתה מנצח."),
        ),
        Boss.NECROMANCER to mapOf(
            AiLines.Moment.START to listOf("קום, צבא העצמות. יש לנו אורח."),
            AiLines.Moment.HIT_YOU to listOf("העצמות שלך כבר נשמעות לי.", "עוד צעד אל הקבר."),
            AiLines.Moment.GOT_HIT to listOf("כאב הוא עבור החיים.", "אני כבר מת. נסה שוב."),
            AiLines.Moment.BLOCKED to listOf("העצמות שלי לא נשברות כל כך מהר."),
            AiLines.Moment.LOW_HP to listOf("לא! הנשמות... בורחות!"),
            AiLines.Moment.WIN to listOf("קום... משרת חדש."),
            AiLines.Moment.LOSE to listOf("המוות... גם הוא נגמר..."),
        ),
        Boss.DRAGON to mapOf(
            AiLines.Moment.START to listOf("עוד יצור קטן עם מקל זוהר."),
            AiLines.Moment.HIT_YOU to listOf("הלהבות שלי עתיקות מההרים.", "בער!", "קטן... ושביר."),
            AiLines.Moment.GOT_HIT to listOf("שריטה על הקשקשים.", "אתה מעז לפגוע בי?!"),
            AiLines.Moment.BLOCKED to listOf("מגן? גם אבות אבותיך ניסו."),
            AiLines.Moment.LOW_HP to listOf("לא... לא אפול לקוסם בן תמותה!"),
            AiLines.Moment.WIN to listOf("עוד שם שיישכח באפר."),
            AiLines.Moment.LOSE to listOf("אחרי אלף שנה... מישהו ראוי. לך, קוטל הדרקון."),
        ),
    )

    fun pick(b: Boss, m: AiLines.Moment): String = lines[b]?.get(m)?.random() ?: ""
}

/**
 * Drives a boss: paced attacks with a visible rune tell, occasional shields and each boss's
 * mechanic. Public fields describe the mechanic's state for the scene to draw.
 */
class BossBrain(private val engine: DuelEngine, val boss: Boss) : FoeBrain, BossRules {
    override var onLine: ((String) -> Unit)? = null

    /** What the boss is charging up (drawn as a telegraph). */
    enum class Special { BIG_STRIKE, MIRROR, HEAL, BREATH, DIVE, TAKEOFF }

    var special: Special? = null
        private set
    /** Charge progress of [special], 0..1. */
    var charge = 0f
        private set
    /** A warning for the player, shown big on screen. */
    var warning: String? = null
        private set
    var warningLife = 0f
        private set
    /** Mirror Spirit: seconds left in the mirror state. */
    var mirrored = 0f
        private set
    /** Dragon: 0 = on the ground, 1 = flying high. */
    var altitude = 0f
        private set
    var dragonPhase = 1
        private set
    val enraged: Boolean get() = boss == Boss.DRAGON && dragonPhase == 3
    /** HP fractions where the boss changes phase (shown on the HP bar). */
    val phaseMarkers: List<Float> = if (boss == Boss.DRAGON) listOf(PHASE2, PHASE3) else emptyList()
    /** Fires once per special/attack so the scene can play effects: (kind, true when released). */
    var onSpecial: ((Special, Boolean) -> Unit)? = null

    private val foe get() = engine.foe
    private val me get() = engine.me

    private var attackTimer = 2.2f
    private var specialTimer = firstSpecialDelay()
    private var specialTime = 0f
    private var specialTotal = 1f
    private var drawing: Spell? = null
    private var drawTime = 0f
    private var drawTotal = 1f
    private val queued = ArrayList<Pair<Float, () -> Unit>>()
    private val seen = HashSet<Int>()
    private val pendingDefense = ArrayList<Pair<Float, Int>>()
    private var lineCooldown = 0f
    private var saidLowHp = false
    private var ritualHp = 0f
    private var landedTimer = 0f
    private var flyTimer = 0f
    /** Player projectiles cast while the Mirror Spirit was mirrored (they will bounce back). */
    private val doomed = HashSet<Int>()
    private val knownMine = HashSet<Int>()

    init {
        foe.maxHp = boss.maxHp
        foe.hp = boss.maxHp
        foe.ghostHp = boss.maxHp
        engine.rules = this
    }

    fun reset() {
        foe.maxHp = boss.maxHp
        special = null; charge = 0f; warning = null; warningLife = 0f
        mirrored = 0f; altitude = 0f; dragonPhase = 1
        attackTimer = 2.2f; specialTimer = firstSpecialDelay()
        drawing = null; queued.clear(); seen.clear(); pendingDefense.clear()
        saidLowHp = false; doomed.clear(); knownMine.clear(); landedTimer = 0f; flyTimer = 0f
    }

    private fun firstSpecialDelay() = when (boss) {
        Boss.LIGHTNING_LORD -> BIG_STRIKE_EVERY - BIG_STRIKE_CHARGE
        Boss.MIRROR_SPIRIT -> 5f
        Boss.NECROMANCER -> 4f
        Boss.DRAGON -> 7f
        else -> 999f
    }

    // ------------------------------------------------------------------
    // Lines
    // ------------------------------------------------------------------

    override fun say(m: AiLines.Moment, force: Boolean) {
        if (!force && lineCooldown > 0f) return
        if (!force && Random.nextFloat() > 0.5f) return
        lineCooldown = 4f
        onLine?.invoke(BossLines.pick(boss, m))
    }

    private fun bark(line: String) { lineCooldown = 3f; onLine?.invoke(line) }

    private fun warn(text: String, seconds: Float) { warning = text; warningLife = seconds }

    // ------------------------------------------------------------------
    // Rules
    // ------------------------------------------------------------------

    override fun onPlayerHit(p: Projectile): Outcome? {
        if (boss == Boss.MIRROR_SPIRIT && (mirrored > 0f || p.id in doomed)) return Outcome.REFLECT
        if (boss == Boss.DRAGON && altitude > 0.5f && !p.has(Spell.LIGHTNING)) return Outcome.MISS
        return null
    }

    /** The Dragon is up in the air (only lightning hits). */
    val flying: Boolean get() = altitude > 0.5f

    // ------------------------------------------------------------------
    // Update
    // ------------------------------------------------------------------

    override fun update(dt: Float) {
        lineCooldown -= dt
        warningLife = max(0f, warningLife - dt)
        if (warningLife <= 0f) warning = null
        if (engine.phase.value != Phase.FIGHT) { foe.drawing = null; return }

        if (!saidLowHp && foe.hp < foe.maxHp * 0.3f) { saidLowHp = true; say(AiLines.Moment.LOW_HP, force = true) }

        // Delayed actions (burst spikes, ...).
        if (queued.isNotEmpty()) {
            val due = queued.filter { it.first <= dt }
            queued.replaceAll { (it.first - dt) to it.second }
            queued.removeAll { it.first <= 0f }
            due.forEach { it.second() }
        }

        when (boss) {
            Boss.MIRROR_SPIRIT -> updateMirror(dt)
            Boss.DRAGON -> updateDragonPhases(dt)
            else -> Unit
        }
        if (boss != Boss.DRAGON && boss != Boss.MIRROR_SPIRIT) planDefense(dt)

        // The special timer runs all the time (the big strike really comes every 15 s).
        if (special == null) specialTimer -= dt

        // A special that is charging blocks normal attacks.
        if (special != null) {
            specialTime += dt
            charge = (specialTime / specialTotal).coerceIn(0f, 1f)
            if (special == Special.HEAL && foe.hp < ritualHp - 0.5f) {
                special = null; charge = 0f
                bark("לא! הטקס נשבר!")
                warn("שברת את טקס הריפוי!", 1.6f)
                return
            }
            if (specialTime >= specialTotal) releaseSpecial()
            return
        }

        if (drawing != null) {
            drawTime += dt
            foe.drawProgress = (drawTime / drawTotal).coerceIn(0f, 1f)
            if (drawTime >= drawTotal) {
                val s = drawing!!
                drawing = null
                foe.drawing = null
                fire(s)
            }
            return
        }

        if (specialTimer <= 0f && startSpecial()) return

        attackTimer -= dt
        if (attackTimer <= 0f) {
            val (lo, hi) = cadence()
            attackTimer = lo + Random.nextFloat() * (hi - lo)
            chooseAttack()?.let { startDrawing(it) }
        }
    }

    /** Seconds between attacks. */
    private fun cadence(): Pair<Float, Float> = when (boss) {
        Boss.FIRE_APPRENTICE -> 3.8f to 4.8f
        Boss.ICE_WITCH -> 3.8f to 4.8f
        Boss.LIGHTNING_LORD -> 2.4f to 3.2f
        Boss.MIRROR_SPIRIT -> 2.4f to 3.2f
        Boss.NECROMANCER -> 3.4f to 4.2f
        Boss.DRAGON -> when {
            dragonPhase == 3 -> 2.2f to 2.8f
            flying -> 2.8f to 3.4f
            else -> 3.0f to 3.8f
        }
    }

    private fun chooseAttack(): Spell? = when (boss) {
        Boss.FIRE_APPRENTICE -> Spell.FIREBALL
        Boss.ICE_WITCH -> Spell.ICE
        Boss.LIGHTNING_LORD -> if (Random.nextFloat() < 0.8f) Spell.LIGHTNING else Spell.FIREBALL
        Boss.MIRROR_SPIRIT -> if (mirrored > 0f) null else if (Random.nextBoolean()) Spell.ICE else Spell.FIREBALL
        Boss.NECROMANCER -> Spell.FIREBALL
        Boss.DRAGON -> Spell.FIREBALL
    }

    private fun startDrawing(spell: Spell) {
        drawing = spell
        drawTime = 0f
        drawTotal = when (boss) {
            Boss.FIRE_APPRENTICE -> 0.9f
            Boss.LIGHTNING_LORD -> 0.35f
            Boss.DRAGON -> if (enraged) 0.35f else 0.5f
            else -> 0.6f
        }
        foe.drawing = spell
        foe.drawProgress = 0f
    }

    /** Releases a normal attack. */
    private fun fire(s: Spell) {
        when (boss) {
            Boss.FIRE_APPRENTICE -> engine.bossCast(Spell.FIREBALL, 7f, 1.8f)
            Boss.ICE_WITCH -> {
                if (Random.nextFloat() < 0.4f) {
                    // A burst of three ice spikes.
                    bark(listOf("שלושה חודים, שלושה חורפים!", "רקדו, רסיסים!").random())
                    for (i in 0 until 3) {
                        val curve = (i - 1) * 0.5f
                        queued.add(i * 0.3f to { engine.bossCast(Spell.ICE, 3.5f, 1.5f, curve = curve) })
                    }
                } else engine.bossCast(Spell.ICE, 5f, 1.5f)
            }
            Boss.LIGHTNING_LORD -> if (s == Spell.LIGHTNING) engine.bossCast(Spell.LIGHTNING, 4f, 0.65f) else engine.bossCast(Spell.FIREBALL, 7f, 1.2f)
            Boss.MIRROR_SPIRIT -> engine.bossCast(s, 9f, 1.4f)
            Boss.NECROMANCER -> engine.bossCast(Spell.FIREBALL, 7f, 1.4f)
            Boss.DRAGON -> engine.bossCast(Spell.FIREBALL, if (enraged) 9f else 8f, if (flying) 1.1f else 1.3f)
        }
    }

    // ------------------------------------------------------------------
    // Specials
    // ------------------------------------------------------------------

    private fun startSpecial(): Boolean {
        val sp: Special = when (boss) {
            Boss.LIGHTNING_LORD -> Special.BIG_STRIKE
            Boss.MIRROR_SPIRIT -> Special.MIRROR
            Boss.NECROMANCER -> if (Random.nextFloat() < 0.55f || foe.hp > foe.maxHp * 0.85f) Special.MIRROR /* skulls */ else Special.HEAL
            Boss.DRAGON -> when {
                dragonPhase == 2 && flying -> Special.DIVE
                dragonPhase == 2 -> Special.TAKEOFF
                else -> Special.BREATH
            }
            else -> return false
        }
        // The Necromancer reuses MIRROR as "summon skulls" (no charge needed).
        if (boss == Boss.NECROMANCER && sp == Special.MIRROR) {
            summonSkulls()
            specialTimer = 5.5f + Random.nextFloat() * 2f
            return false
        }
        special = sp
        specialTime = 0f
        charge = 0f
        foe.drawing = null
        specialTotal = when (sp) {
            Special.BIG_STRIKE -> BIG_STRIKE_CHARGE
            Special.MIRROR -> MIRROR_WARN
            Special.HEAL -> 1.8f
            Special.BREATH -> if (enraged) 1.2f else 1.6f
            Special.DIVE -> 1.4f
            Special.TAKEOFF -> 1.5f
        }
        when (sp) {
            Special.BIG_STRIKE -> { warn("ברק ענק נטען – הרם מגן!", BIG_STRIKE_CHARGE); bark(listOf("השמיים, תנו לי כוח!", "הרגש את הסערה!").random()) }
            Special.MIRROR -> warn("הרוח מתחילה לנצנץ...", MIRROR_WARN)
            Special.HEAL -> { warn("טקס ריפוי! פגע בו כדי לשבור אותו!", 1.8f); bark("נשמות, החזירו לי את כוחי...") }
            Special.BREATH -> { warn("הדרקון שואף אוויר – הרם מגן!", specialTotal); bark(listOf("בער!", "האש העתיקה תאכל אותך!").random()) }
            Special.DIVE -> { warn("הדרקון צולל – הרם מגן!", 1.4f) }
            Special.TAKEOFF -> { warn("הדרקון ממריא! באוויר רק ברק פוגע בו!", 2.5f); bark("השמיים שייכים לי!") }
        }
        if (sp == Special.HEAL) ritualHp = foe.hp
        onSpecial?.invoke(sp, false)
        return true
    }

    private fun releaseSpecial() {
        val sp = special ?: return
        special = null
        charge = 0f
        when (sp) {
            Special.BIG_STRIKE -> {
                engine.bossCast(Spell.LIGHTNING, BIG_STRIKE_DAMAGE, 0.5f, ShotKind.BIG_STRIKE, curve = 0f)
                specialTimer = BIG_STRIKE_EVERY - BIG_STRIKE_CHARGE
            }
            Special.MIRROR -> {
                mirrored = MIRROR_TIME
                bark(listOf("עכשיו – הכול חוזר.", "הבט בעצמך.").random())
                specialTimer = MIRROR_TIME + 3.5f + Random.nextFloat() * 1.5f
            }
            Special.HEAL -> {
                engine.healFoe(NECRO_HEAL)
                specialTimer = 3f + Random.nextFloat() * 2f
            }
            Special.BREATH -> {
                engine.bossCast(Spell.FIREBALL, BREATH_DAMAGE, 0.6f, ShotKind.BREATH, curve = 0f)
                specialTimer = if (enraged) 6f + Random.nextFloat() * 1.5f else 9f + Random.nextFloat() * 2f
            }
            Special.DIVE -> {
                engine.bossCast(Spell.FIREBALL, DIVE_DAMAGE, 0.8f, ShotKind.DIVE, curve = 0f)
                landedTimer = LANDED_TIME
                specialTimer = 999f
                queued.add(0.8f to { warn("הוא על הקרקע – תקוף עכשיו!", 2f) })
            }
            Special.TAKEOFF -> {
                flyTimer = 0f
                specialTimer = 7f + Random.nextFloat() * 2f
            }
        }
        onSpecial?.invoke(sp, true)
    }

    private fun summonSkulls() {
        val n = if (foe.hp < foe.maxHp * 0.5f) 3 else 2
        bark(listOf("קומו, גולגולות!", "העצמות רעבות.", "לכו אליו, ילדיי.").random())
        warn("גולגולות! צייר לחש תוקף על גולגולת כדי לנפץ אותה", 2.2f)
        for (i in 0 until n) {
            val curve = (i - (n - 1) / 2f) * 0.9f + (Random.nextFloat() - 0.5f) * 0.2f
            queued.add(i * 0.6f to { engine.bossCast(Spell.FIREBALL, SKULL_DAMAGE, SKULL_TRAVEL, ShotKind.SKULL, curve) })
        }
    }

    // ------------------------------------------------------------------
    // Mechanics
    // ------------------------------------------------------------------

    private fun updateMirror(dt: Float) {
        if (mirrored > 0f) {
            // Spells the player casts during the mirror state are doomed to bounce back.
            for (p in engine.projectiles) if (p.from == Side.ME && knownMine.add(p.id)) doomed.add(p.id)
            mirrored = max(0f, mirrored - dt)
        } else {
            for (p in engine.projectiles) if (p.from == Side.ME) knownMine.add(p.id)
        }
    }

    private fun updateDragonPhases(dt: Float) {
        val frac = foe.hp / foe.maxHp
        if (dragonPhase == 1 && frac < PHASE2) {
            dragonPhase = 2
            special = null; charge = 0f; drawing = null; foe.drawing = null
            specialTimer = 0.5f // take off right away
            bark("אתה... מעצבן אותי.")
        } else if (dragonPhase == 2 && frac < PHASE3) {
            dragonPhase = 3
            special = null; charge = 0f; drawing = null; foe.drawing = null
            specialTimer = 3f
            landedTimer = 0f
            warn("הדרקון זועם!", 2.5f)
            bark("די! עכשיו תראה זעם של אלף שנה!")
            onSpecial?.invoke(Special.BREATH, false)
        }
        // Altitude follows the state: flying in phase 2 except while landed after a dive.
        val wantUp = dragonPhase == 2 && landedTimer <= 0f && (special == null || special == Special.DIVE) && flyTimerReady()
        val target = if (special == Special.DIVE) 0.7f - charge * 0.7f else if (wantUp) 1f else 0f
        altitude += (target - altitude) * min(1f, dt * (if (special == Special.DIVE) 6f else 2f))
        if (special == Special.TAKEOFF) altitude = max(altitude, charge)
        if (landedTimer > 0f) {
            landedTimer -= dt
            if (landedTimer <= 0f && dragonPhase == 2) specialTimer = 0.3f // take off again
        }
        if (flying) flyTimer += dt
    }

    private fun flyTimerReady() = special != Special.TAKEOFF || charge > 0f

    /** Normal bosses sometimes shield against the player's projectiles. */
    private fun planDefense(dt: Float) {
        val chance = when (boss) {
            Boss.FIRE_APPRENTICE -> 0.12f
            Boss.ICE_WITCH -> 0.25f
            Boss.LIGHTNING_LORD -> 0.2f
            Boss.NECROMANCER -> 0.2f
            else -> 0f
        } * (if (foe.steam > 0f) 0.5f else 1f)
        for (p in engine.incoming(Side.FOE)) {
            if (p.targetId >= 0 || !seen.add(p.id)) continue
            if (Random.nextFloat() < chance) pendingDefense.add((0.35f + Random.nextFloat() * 0.35f) * (if (foe.steam > 0f) 2f else 1f) to p.id)
        }
        val ready = pendingDefense.filter { it.first <= 0f }
        pendingDefense.replaceAll { (it.first - dt) to it.second }
        for (r in ready) {
            pendingDefense.remove(r)
            if (special != null) continue
            if (engine.incoming(Side.FOE).any { it.id == r.second } && foe.shield <= 0f && foe.vortex <= 0f) {
                engine.bossDefend(if (boss == Boss.LIGHTNING_LORD && Random.nextFloat() < 0.3f) Spell.VORTEX else Spell.SHIELD)
            }
        }
    }

    companion object {
        const val BIG_STRIKE_EVERY = 15f
        const val BIG_STRIKE_CHARGE = 3f
        const val BIG_STRIKE_DAMAGE = 20f
        const val MIRROR_WARN = 0.9f
        const val MIRROR_TIME = 2.2f
        const val NECRO_HEAL = 18f
        const val SKULL_DAMAGE = 6f
        const val SKULL_TRAVEL = 4.5f
        const val BREATH_DAMAGE = 15f
        const val DIVE_DAMAGE = 16f
        const val LANDED_TIME = 4.5f
        const val PHASE2 = 0.65f
        const val PHASE3 = 0.3f
    }
}
