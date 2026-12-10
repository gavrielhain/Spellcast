package com.spellcast.duel.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.fx.BarArt
import com.spellcast.duel.fx.BossArt
import com.spellcast.duel.fx.BossPose
import com.spellcast.duel.fx.EffectLayer
import com.spellcast.duel.fx.FxAssets
import com.spellcast.duel.fx.MagicCircle
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.fx.RuneArt
import com.spellcast.duel.fx.Scene
import com.spellcast.duel.fx.ScreenFx
import com.spellcast.duel.fx.SkyBackground
import com.spellcast.duel.fx.WizardArt
import com.spellcast.duel.input.CastInput
import com.spellcast.duel.input.HandTracker
import com.spellcast.duel.input.InputSource
import com.spellcast.duel.input.TwoHandPen
import com.spellcast.duel.recognition.Pt
import com.spellcast.duel.recognition.SpellRecognizer
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Shared camera/air-casting state for scenes that accept casting input. */
class CastingSetup(
    val hand: HandTracker?,
    var mode: InputMode,
) {
    /** Set by the UI when the camera is bound and running. */
    var airActive = false
}

/**
 * The duel arena: simulates the [DuelEngine] and renders everything with particles,
 * lightning, shockwaves, screen shake, slow motion and a glowing HUD.
 */
class DuelScene(
    context: Context,
    val engine: DuelEngine,
    private val ai: FoeBrain?,
    private val casting: CastingSetup,
    private val playerLevel: Int,
    var debug: Boolean,
    private val onCastAttempt: (Spell?) -> Unit,
    private val latencyMs: () -> Int = { -1 },
) : Scene {
    private val density = context.resources.displayMetrics.density
    val fx = EffectLayer()
    val screen = ScreenFx()
    private val sky = SkyBackground()
    private val input = CastInput { pts, src, slot -> onStroke(pts, src, slot) }
    private val handPen = TwoHandPen(input)
    private val dualCaster = DualCaster()
    private var announcedDowngrade = false
    private var time = 0f
    private var w = 1
    private var h = 1

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val add = FxAssets.additive()
    private val addStroke = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = 0xFFFFFFFF.toInt()
    }
    private val flashPaint = Paint()
    private val rect = RectF()
    private val pos = FloatArray(2)

    // Corner rune display after each cast (two runes for a dual cast).
    private var runeSpell2: Spell? = null
    private var runeSpell: Spell? = null
    private var runeLife = 0f
    // AI / opponent speech bubble.
    private var speech: String? = null
    private var speechLife = 0f

    /** Named combos the player has already discovered, and a callback for new ones. */
    var knownCombos: MutableSet<Combo> = HashSet()
    var onComboDiscovered: ((Combo) -> Unit)? = null

    private val smokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    // Steam cloud puffs: (x, y) in 0..1, size factor and phase.
    private val steamPuffs = Array(22) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.7f + Random.nextFloat() * 0.6f, Random.nextFloat() * 6.28f) }

    /** Non-null in a campaign boss fight. */
    private val boss: BossBrain? = ai as? BossBrain
    private val pose = BossPose()
    /** Seconds of victory fireworks left (after beating a boss). */
    private var fireworks = 0f
    private var fireworkTimer = 0f
    private var lastWarning: String? = null

    init {
        ai?.onLine = { line -> speech = line; speechLife = 3f }
        boss?.onSpecial = { sp, released -> onBossSpecial(sp, released) }
    }

    fun say(line: String) { speech = line; speechLife = 3f }

    // ------------------------------------------------------------------
    // Layout helpers
    // ------------------------------------------------------------------

    private fun dp(v: Float) = v * density
    private val foeX get() = w / 2f
    private val foeY get() = h * 0.21f - (boss?.altitude ?: 0f) * h * 0.05f
    private val foeGroundY get() = h * 0.21f + dp(78f)
    private val meX get() = w / 2f
    private val meY get() = h * 0.83f
    private val topPad get() = dp(30f)

    private fun target(side: Side, out: FloatArray) {
        if (side == Side.FOE) { out[0] = foeX; out[1] = foeY + dp(10f) } else { out[0] = meX; out[1] = meY }
    }

    /** Current position of a projectile on its curved path. */
    private fun projectilePos(p: Projectile, out: FloatArray) {
        val t = p.progress
        val sx: Float; val sy: Float; val ex: Float; val ey: Float
        if (p.from == Side.ME) { sx = meX; sy = meY - dp(20f); ex = foeX; ey = foeY + dp(10f) }
        else { sx = foeX + dp(48f); sy = foeY - dp(40f); ex = meX; ey = meY }
        if (p.spell == Spell.METEOR) {
            // Meteors fall from the sky onto the target.
            val dir = if (p.curve >= 0f) 1f else -1f
            val mx0 = ex + dir * w * 0.7f
            val my0 = -h * 0.12f
            val e = t * t
            out[0] = mx0 + (ex - mx0) * e
            out[1] = my0 + (ey - my0) * e
            return
        }
        val cx = (sx + ex) / 2f + p.curve * w * 0.35f
        val cy = (sy + ey) / 2f
        val u = 1f - t
        out[0] = u * u * sx + 2 * u * t * cx + t * t * ex
        out[1] = u * u * sy + 2 * u * t * cy + t * t * ey
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    private val airEnabled: Boolean
        get() = casting.airActive && casting.mode != InputMode.TOUCH

    override fun onTouch(event: MotionEvent): Boolean {
        input.touchEnabled = !(casting.mode == InputMode.AIR && casting.airActive)
        return input.onTouch(event)
    }

    private fun onStroke(points: List<Pt>, src: InputSource, slot: Int) {
        if (engine.phase.value != Phase.FIGHT) return
        val minSize = dp(if (src == InputSource.AIR) 50f else 40f)
        if (points.size < 3) return
        val r = SpellRecognizer.recognize(points, minSize)
        val last = points.last()
        if (r.spell == null) {
            onCastAttempt(null)
            fizzle(last.x, last.y)
        } else {
            onCastAttempt(r.spell)
            if (r.spell.travelTime > 0f && aimAtSkull(points, r.spell)) return
        }
        perform(dualCaster.stroke(r.spell, slot, input.isDrawing(1 - slot)))
    }

    /** Necromancer fights: an attack spell drawn on top of a skull smashes that skull. */
    private fun aimAtSkull(points: List<Pt>, spell: Spell): Boolean {
        if (boss == null) return false
        var cx = 0f; var cy = 0f
        for (p in points) { cx += p.x; cy += p.y }
        cx /= points.size; cy /= points.size
        var best: Projectile? = null
        var bestD = dp(SKULL_AIM_DP) * dp(SKULL_AIM_DP)
        for (p in engine.projectiles) {
            if (p.kind != ShotKind.SKULL) continue
            projectilePos(p, pos)
            val d = (pos[0] - cx) * (pos[0] - cx) + (pos[1] - cy) * (pos[1] - cy)
            if (d < bestD) { bestD = d; best = p }
        }
        val skull = best ?: return false
        val fail = engine.castLocal(spell, playerLevel >= spell.unlockLevel, skull.id)
        if (fail == null) { runeSpell = spell; runeSpell2 = null; runeLife = 1.4f }
        return true
    }

    private fun perform(actions: List<DualCaster.Action>) {
        for (a in actions) when (a) {
            is DualCaster.Action.Single -> castSingle(a.spell)
            is DualCaster.Action.Dual -> castDual(a.first, a.second)
        }
    }

    private fun castSingle(spell: Spell) {
        val fail = engine.castLocal(spell, playerLevel >= spell.unlockLevel)
        if (fail == null) { runeSpell = spell; runeSpell2 = null; runeLife = 1.4f }
    }

    private fun castDual(a: Spell, b: Spell) {
        val fail = engine.castDualLocal(a, b, playerLevel >= a.unlockLevel, playerLevel >= b.unlockLevel)
        if (fail == null) {
            runeSpell = a; runeSpell2 = b; runeLife = 1.8f
            return
        }
        val msg = when (fail) {
            CastFail.NO_MANA -> "אין מספיק מאנה לכישוף כפול"
            CastFail.DUAL_COOLDOWN -> "כישוף כפול עוד נטען..."
            CastFail.DUAL_METEOR -> "מטאור לא נכנס לכישוף כפול"
            else -> null
        }
        if (msg != null) fx.addText(w / 2f, h * 0.64f, msg, 0xFFFFC26A.toInt(), dp(20f), 1.3f, vy = -30f, pop = false)
        // Fall back to casting them one after the other (which can still make a combo).
        castSingle(a)
        castSingle(b)
    }

    private fun fizzle(x: Float, y: Float) {
        fx.particles.smoke(x, y, 10, dp(22f), 0xFF4A4458.toInt(), 1.0f)
        fx.particles.burst(x, y, 12, dp(60f), 0xFF9A8FB0.toInt(), dp(6f), 0.5f)
        fx.addText(x, y - dp(30f), "פוף...", 0xFFB8A8D0.toInt(), dp(20f), 0.9f)
        SoundEngine.play(Sfx.FIZZLE, 0.8f)
        Haptics.fizzle()
    }

    // ------------------------------------------------------------------
    // Update
    // ------------------------------------------------------------------

    override fun update(dt: Float, width: Int, height: Int) {
        w = width; h = height
        screen.update(dt)
        val sdt = dt * screen.timeScale
        time += sdt

        input.enabled = engine.phase.value == Phase.FIGHT && !engine.paused
        if (airEnabled) {
            input.colors[0] = CastInput.LEFT_COLOR
            input.colors[1] = CastInput.RIGHT_COLOR
            handPen.update(casting.hand?.latest?.get(), w, h)
        } else {
            val tc = CastInput.touchColors(engine.me.glow)
            input.colors[0] = tc[0]; input.colors[1] = tc[1]
            if (input.anyHandVisible) handPen.reset()
        }
        casting.hand?.let { hand ->
            hand.renderFps = fpsProvider()
            if (!announcedDowngrade && hand.downgraded.value) {
                announcedDowngrade = true
                fx.addText(w / 2f, h * 0.66f, "המכשיר עמוס – עוברים למעקב אחרי יד אחת", 0xFFB8C4FF.toInt(), dp(16f), 2.5f, vy = -10f, pop = false)
            }
        }
        if (engine.phase.value == Phase.FIGHT && !engine.paused) perform(dualCaster.update(dt, input::isDrawing))
        else dualCaster.reset()

        if (!engine.paused) {
            engine.update(sdt)
            ai?.update(sdt)
        }
        updateBoss(sdt)
        handleEvents()
        emitProjectileTrails(sdt)
        emitAmbient(sdt)
        input.update(sdt, fx)
        fx.update(sdt)
        if (runeLife > 0f) runeLife -= dt
        if (speechLife > 0f) speechLife -= dt
    }

    private fun handleEvents() {
        if (engine.events.isEmpty()) return
        val list = ArrayList(engine.events)
        engine.events.clear()
        for (e in list) when (e) {
            is GameEvent.Cast -> onCast(e)
            is GameEvent.Impact -> onImpact(e)
            is GameEvent.Healed -> onHealed(e)
            is GameEvent.Rejected -> onRejected(e)
            is GameEvent.Tick -> onTick(e)
            is GameEvent.Countdown -> {
                fx.addText(w / 2f, h * 0.5f, e.n.toString(), 0xFFFFE08A.toInt(), dp(110f), 0.9f, vy = 0f)
                fx.addRing(w / 2f, h * 0.47f, dp(20f), dp(160f), 0xFFFFE08A.toInt(), 0.7f, dp(4f))
                SoundEngine.play(Sfx.TICK)
                Haptics.tick()
            }
            is GameEvent.Fight -> {
                fx.addText(w / 2f, h * 0.5f, "הילחמו!", 0xFFFF8A3D.toInt(), dp(72f), 1.2f, vy = -20f)
                fx.addRing(w / 2f, h * 0.48f, dp(30f), w * 0.7f, 0xFFFF8A3D.toInt(), 0.8f, dp(8f))
                fx.particles.burst(w / 2f, h * 0.48f, 120, dp(700f), 0xFFFFB050.toInt(), dp(10f), 1f, PK.FIRE, 0xFFFF3020.toInt())
                screen.shake(dp(8f))
                SoundEngine.play(Sfx.GONG)
                ai?.say(AiLines.Moment.START, force = true)
            }
            is GameEvent.Knockout -> onKnockout(e)
            is GameEvent.SkullSmashed -> onSkullSmashed(e)
        }
    }

    private fun onSkullSmashed(e: GameEvent.SkullSmashed) {
        projectilePos(e.skull, pos)
        val x = pos[0]; val y = pos[1]
        val ps = fx.particles
        ps.sparks(x, y, 70, dp(900f), 0xFFE4E0D0.toInt(), dp(3f), 0.7f, dp(900f))
        ps.burst(x, y, 80, dp(420f), 0xFF5CFF7A.toInt(), dp(12f), 0.7f)
        ps.smoke(x, y, 10, dp(26f), 0xFF1A2A1A.toInt(), 1.0f)
        hitBurst(e.by.spell, x, y, 0.5f)
        fx.addRing(x, y, dp(10f), dp(130f), 0xFF6CFF8A.toInt(), 0.45f, dp(5f))
        fx.addText(x, y - dp(50f), "נופץ!", 0xFFB8FFC8.toInt(), dp(30f), 1.0f)
        screen.shake(dp(6f))
        Haptics.hitDealt()
    }

    /** Big telegraphs and releases of boss specials. */
    private fun onBossSpecial(sp: BossBrain.Special, released: Boolean) {
        val b = boss ?: return
        when (sp) {
            BossBrain.Special.BIG_STRIKE -> if (released) {
                // A huge bolt from the storm cloud.
                fx.addBolt(foeX, foeY - dp(110f), meX, meY, 0xFFE6F6FF.toInt(), 0.5f, dp(7f), dp(90f))
                fx.addBolt(foeX, foeY - dp(110f), meX + rnd(dp(80f)), meY, Spell.LIGHTNING.color, 0.4f, dp(3f), dp(70f))
                screen.flash(0xFFE6F6FF.toInt(), 0.7f)
                screen.shake(dp(14f))
                SoundEngine.play(Sfx.LIGHTNING)
                SoundEngine.play(Sfx.BIG_BOOM, 0.6f)
            } else {
                SoundEngine.play(Sfx.WHOOSH, 0.7f, 1.6f)
                Haptics.tick()
            }
            BossBrain.Special.MIRROR -> if (released) {
                fx.addRing(foeX, foeY, dp(20f), dp(220f), b.boss.theme, 0.6f, dp(6f))
                fx.particles.sparks(foeX, foeY, 80, dp(900f), 0xFFFFFFFF.toInt(), dp(2.5f), 0.6f, 0f)
                fx.addText(foeX, foeY + dp(165f), "מצב מראה – אל תטיל!", 0xFFE6E0FF.toInt(), dp(24f), 1.6f, vy = -10f)
                SoundEngine.play(Sfx.COMBO_MIRROR, 0.8f)
            } else SoundEngine.play(Sfx.SHIELD_HUM, 0.6f, 1.5f)
            BossBrain.Special.HEAL -> if (released) {
                fx.addText(foeX, foeY + dp(110f), "הנקרומנסר מתרפא", 0xFF6CFF8A.toInt(), dp(20f), 1.4f, pop = false)
            } else SoundEngine.play(Sfx.COMBO_SANCTUARY, 0.5f, 0.6f)
            BossBrain.Special.BREATH -> if (released) {
                SoundEngine.play(Sfx.COMBO_FIRESTORM)
                screen.shake(dp(10f))
            } else {
                SoundEngine.play(Sfx.WHOOSH, 0.8f, 0.5f)
                if (b.enraged) {
                    screen.flash(0xFFFF2010.toInt(), 0.6f)
                    screen.shake(dp(20f))
                    Haptics.knockout()
                    fx.addText(w / 2f, h * 0.45f, "זעם הדרקון!", 0xFFFF3D1F.toInt(), dp(54f), 1.8f, vy = -20f)
                }
            }
            BossBrain.Special.DIVE -> if (!released) SoundEngine.play(Sfx.WHOOSH, 1f, 0.7f)
            BossBrain.Special.TAKEOFF -> if (!released) {
                fx.particles.smoke(foeX, foeGroundY, 30, dp(60f), 0xFF3A2A2A.toInt(), 1.6f)
                SoundEngine.play(Sfx.WHOOSH, 1f, 0.5f)
                screen.shake(dp(10f))
            }
        }
    }

    private fun onCast(e: GameEvent.Cast) {
        val partner = e.partner
        if (partner != null) {
            dualBurst(e.side, e.spell, partner)
            castFx(e, e.spell)
            if (partner != e.spell) castFx(e, partner)
        } else {
            castFx(e, e.spell)
        }
        val named = e.named
        if (named != null) {
            comboBurst(e.side, named, e.comboK, lower = partner != null)
        } else if (e.combo) {
            val cy = if (e.side == Side.ME) h * 0.62f else h * 0.38f
            fx.addText(w / 2f, cy, "COMBO!", 0xFFFFD54A.toInt(), dp(60f), 1.3f, vy = -60f)
            fx.particles.burst(w / 2f, cy - dp(20f), 90, dp(600f), 0xFFFFD54A.toInt(), dp(9f), 0.9f)
            fx.particles.sparks(w / 2f, cy - dp(20f), 40, dp(900f), 0xFFFFFFFF.toInt(), dp(2.5f), 0.6f)
            SoundEngine.play(Sfx.COMBO)
            screen.shake(dp(5f))
        }
    }

    /** "DUAL CAST!": two colored streams (one per hand) converge and merge with a flash. */
    private fun dualBurst(side: Side, a: Spell, b: Spell) {
        val cy = if (side == Side.ME) h * 0.42f else h * 0.3f
        val cx = w / 2f
        val ps = fx.particles
        for ((i, sp) in listOf(a, b).withIndex()) {
            val fromX = if (i == 0) w * 0.08f else w * 0.92f
            val col = if (side == Side.ME) input.colors[i] else sp.color
            repeat(60) {
                val sx = fromX + rnd(dp(30f))
                val sy = cy + dp(40f) + rnd(dp(60f))
                val life = 0.35f + Random.nextFloat() * 0.1f
                ps.spawn(PK.GLOW, sx, sy, (cx - sx) / life, (cy - sy) / life, life, dp(10f), dp(4f), col, col, 0f, 0f)
            }
            ps.burst(cx, cy, 70, dp(700f), sp.color, dp(14f), 0.8f)
        }
        ps.sparks(cx, cy, 90, dp(1400f), 0xFFFFFFFF.toInt(), dp(3f), 0.7f)
        fx.addRing(cx, cy, dp(20f), w * 0.6f, a.color, 0.7f, dp(8f))
        fx.addRing(cx, cy, dp(10f), w * 0.45f, b.color, 0.6f, dp(6f))
        fx.addText(cx, cy - dp(10f), "DUAL CAST!", 0xFFFFFFFF.toInt(), dp(52f), 1.6f, vy = -30f)
        fx.addText(cx, cy + dp(34f), "כישוף כפול", 0xFFFFE08A.toInt(), dp(26f), 1.6f, vy = -30f)
        screen.flash(ParticleSystem.lerpColor(a.color, b.color, 0.5f), 0.4f)
        screen.shake(dp(12f))
        SoundEngine.play(Sfx.DUAL_CAST)
        if (side == Side.ME) Haptics.dual()
    }

    /** Burst, ring and sound for one spell of a cast. */
    private fun castFx(e: GameEvent.Cast, spell: Spell) {
        target(e.side, pos)
        val x = if (e.side == Side.FOE) foeX + dp(56f) * 0.85f else pos[0]
        val y = if (e.side == Side.FOE) foeY - dp(60f) * 0.85f else pos[1]
        val c = spell.color
        fx.particles.burst(x, y, 40, dp(260f), c, dp(12f), 0.6f)
        fx.particles.sparks(x, y, 16, dp(500f), spell.glow, dp(2.5f), 0.4f, 0f)
        fx.addRing(x, y, dp(10f), dp(90f), c, 0.4f, dp(4f))
        if (e.side == Side.ME && e.partner == null) Haptics.cast(spell)
        when (spell) {
            Spell.FIREBALL -> SoundEngine.play(Sfx.FIRE_CAST)
            Spell.LIGHTNING -> { SoundEngine.play(Sfx.LIGHTNING, 0.8f); screen.flash(0xFFCFEFFF.toInt(), 0.25f) }
            Spell.ICE -> SoundEngine.play(Sfx.ICE, 0.8f)
            Spell.SHIELD -> {
                SoundEngine.play(Sfx.SHIELD_HUM)
                target(e.side, pos)
                fx.addRing(pos[0], pos[1], dp(30f), dp(150f), c, 0.6f, dp(6f))
            }
            Spell.VORTEX -> {
                SoundEngine.play(Sfx.VORTEX)
                target(e.side, pos)
                swirl(pos[0], pos[1], c, 80)
            }
            Spell.HEAL -> Unit // handled by Healed
            Spell.METEOR -> {
                SoundEngine.play(Sfx.WHOOSH, 1f, 0.6f)
                screen.shake(dp(6f))
                screen.flash(0xFFFF6A20.toInt(), 0.35f)
                fx.addText(w / 2f, h * 0.45f, "מטאור!", 0xFFFF6A20.toInt(), dp(56f), 1.2f)
            }
        }
    }

    /** The big moment of a named combo: glowing name, a unique burst, sound and haptics. */
    private fun comboBurst(side: Side, c: Combo, k: Float, lower: Boolean = false) {
        val cy = (if (side == Side.ME) h * 0.6f else h * 0.4f) + if (lower) dp(30f) else 0f
        val cx = w / 2f
        val ps = fx.particles
        fx.addText(cx, cy, c.hebrewName + (if (k > 1f) " מוגבר!" else "!"), c.color, dp(if (k > 1f) 46f else 56f), 1.7f, vy = -40f)
        fx.addRing(cx, cy - dp(16f), dp(20f), w * 0.55f, c.color, 0.8f, dp(8f))
        fx.addRing(cx, cy - dp(16f), dp(10f), w * 0.35f, c.glow, 0.6f, dp(4f))
        screen.shake(dp(9f))
        SoundEngine.play(Sfx.COMBO, 0.6f)
        when (c) {
            Combo.STEAM -> {
                SoundEngine.play(Sfx.COMBO_STEAM)
                ps.smoke(cx, cy, 30, dp(70f), 0xFFB8C8D4.toInt(), 1.8f)
                ps.burst(cx, cy, 120, dp(500f), 0xFFE6F2FA.toInt(), dp(18f), 1.2f, PK.GLOW, 0, -dp(40f))
                screen.flash(0xFFE8F4FF.toInt(), 0.45f)
            }
            Combo.SHATTER -> {
                SoundEngine.play(Sfx.COMBO_SHATTER, 0.8f)
                ps.sparks(cx, cy, 120, dp(1400f), 0xFFE6FCFF.toInt(), dp(3f), 0.7f, dp(700f))
                ps.burst(cx, cy, 70, dp(500f), c.color, dp(12f), 0.6f)
                repeat(5) {
                    val a = Random.nextFloat() * 6.283f
                    fx.addBolt(cx, cy, cx + cos(a) * dp(150f), cy + sin(a) * dp(110f), 0xFFE6FCFF.toInt(), 0.3f, dp(2f))
                }
            }
            Combo.FIRESTORM -> {
                SoundEngine.play(Sfx.COMBO_FIRESTORM)
                ps.burst(cx, cy, 220, dp(800f), 0xFFFFE070.toInt(), dp(18f), 1.0f, PK.FIRE, 0xFFFF2A10.toInt(), -dp(120f))
                ps.sparks(cx, cy, 70, dp(1200f), 0xFFFFC040.toInt(), dp(3f), 0.8f)
                screen.flash(0xFFFF6A20.toInt(), 0.4f)
            }
            Combo.MIRROR -> {
                SoundEngine.play(Sfx.COMBO_MIRROR)
                repeat(90) {
                    val a = it / 90f * 6.283f
                    ps.spawn(PK.SPARK, cx + cos(a) * dp(40f), cy + sin(a) * dp(40f), cos(a) * dp(700f), sin(a) * dp(700f),
                        0.6f, dp(3f), dp(1f), 0xFFFFFFFF.toInt(), c.color, 3f, 0f)
                }
                ps.burst(cx, cy, 60, dp(300f), c.color, dp(14f), 0.8f)
            }
            Combo.SANCTUARY -> {
                SoundEngine.play(Sfx.COMBO_SANCTUARY)
                repeat(140) {
                    ps.spawn(PK.GLOW, cx + rnd(dp(140f)), cy + dp(60f) + rnd(dp(30f)), rnd(dp(20f)), -dp(200f + Random.nextFloat() * 300f),
                        1.2f, dp(10f), dp(2f), c.color, c.glow, 0.5f, 0f)
                }
                screen.flash(0xFFFFF0C0.toInt(), 0.35f)
            }
        }
        if (side == Side.ME) {
            Haptics.combo(c)
            if (knownCombos.add(c)) {
                fx.addText(cx, cy + dp(44f), "צירוף חדש נחשף בספר הלחשים!", 0xFFFFD54A.toInt(), dp(18f), 2.2f, vy = -20f, pop = false)
                onComboDiscovered?.invoke(c)
            }
        }
    }

    private fun onTick(e: GameEvent.Tick) {
        target(e.side, pos)
        val ox = rnd(dp(50f))
        if (e.heal) {
            fx.addText(pos[0] + dp(50f) + ox, pos[1] - dp(40f), "+${e.amount.toInt()}", Combo.SANCTUARY.color, dp(20f), 0.9f, pop = false)
        } else {
            fx.addText(pos[0] + ox, pos[1] - dp(50f), "-${e.amount.toInt()}", 0xFFFF8A3D.toInt(), dp(22f), 0.9f, pop = false)
            if (e.side == Side.ME) { screen.shake(dp(3f)); Haptics.hitDealt() }
        }
    }

    /** Glass breaking: shards with gravity, crack lines and a cold flash. */
    private fun shatterBurst(x: Float, y: Float) {
        val ps = fx.particles
        repeat(110) {
            val a = Random.nextFloat() * 6.283f
            val sp = dp(300f + Random.nextFloat() * 1100f)
            ps.spawn(PK.SPARK, x, y, cos(a) * sp, sin(a) * sp - dp(200f), 0.5f + Random.nextFloat() * 0.6f,
                dp(2f + Random.nextFloat() * 3f), dp(1f), 0xFFFFFFFF.toInt(), Combo.SHATTER.color, 1.5f, dp(1600f))
        }
        ps.burst(x, y, 60, dp(260f), Combo.SHATTER.glow, dp(16f), 0.5f)
        repeat(7) {
            val a = Random.nextFloat() * 6.283f
            val r = dp(60f + Random.nextFloat() * 90f)
            fx.addBolt(x, y, x + cos(a) * r, y + sin(a) * r, 0xFFFFFFFF.toInt(), 0.45f, dp(1.6f), dp(18f))
        }
        fx.addRing(x, y, dp(10f), dp(200f), Combo.SHATTER.color, 0.5f, dp(6f))
        fx.addText(x, y - dp(100f), "ניפוץ!", Combo.SHATTER.color, dp(40f), 1.2f)
        screen.flash(0xFFDFFBFF.toInt(), 0.55f)
        screen.shake(dp(14f))
        SoundEngine.play(Sfx.COMBO_SHATTER)
    }

    private fun onHealed(e: GameEvent.Healed) {
        target(e.side, pos)
        val x = pos[0]; val y = pos[1]
        repeat(70) {
            val a = Random.nextFloat() * 6.283f
            val r = dp(30f + Random.nextFloat() * 60f)
            fx.particles.spawn(PK.GLOW, x + cos(a) * r, y + sin(a) * r * 0.5f, 0f, -dp(60f + Random.nextFloat() * 140f),
                0.9f + Random.nextFloat() * 0.6f, dp(8f + Random.nextFloat() * 8f), dp(2f), Spell.HEAL.color, Spell.HEAL.color, 0.5f, 0f)
        }
        fx.addRing(x, y, dp(20f), dp(120f), Spell.HEAL.color, 0.6f, dp(5f))
        fx.addText(x + dp(40f), y - dp(30f), "+${e.amount.toInt()}", Spell.HEAL.color, dp(30f), 1.2f)
        SoundEngine.play(Sfx.HEAL)
    }

    private fun onRejected(e: GameEvent.Rejected) {
        val msg = when (e.reason) {
            CastFail.NO_MANA -> if (e.spell == Spell.METEOR) "מטאור דורש מאנה מלאה!" else "אין מספיק מאנה"
            CastFail.COOLDOWN -> "${e.spell.hebrewName} עוד נטען..."
            CastFail.LOCKED -> "${e.spell.hebrewName} נפתח ברמה ${e.spell.unlockLevel}"
            CastFail.NOT_NOW, CastFail.DUAL_COOLDOWN, CastFail.DUAL_METEOR -> return
        }
        fx.addText(w / 2f, h * 0.68f, msg, 0xFFB8C4FF.toInt(), dp(22f), 1.2f, vy = -30f, pop = false)
        fx.particles.smoke(meX, meY - dp(30f), 8, dp(18f))
        SoundEngine.play(Sfx.FIZZLE, 0.7f)
        Haptics.fizzle()
    }

    private fun onImpact(e: GameEvent.Impact) {
        target(e.target, pos)
        val x = pos[0]; val y = pos[1]
        val spell = e.p.spell
        val onMe = e.target == Side.ME
        when (e.outcome) {
            Outcome.MISS -> {
                fx.particles.burst(x, y - dp(80f), 30, dp(300f), spell.color, dp(9f), 0.5f)
                fx.addText(x, y + dp(150f), "פספוס! רק ברק פוגע באוויר", 0xFFFFC26A.toInt(), dp(22f), 1.4f, vy = -20f, pop = false)
                SoundEngine.play(Sfx.FIZZLE, 0.8f)
            }
            Outcome.REFLECT -> {
                swirl(x, y, Spell.VORTEX.color, 120)
                fx.addRing(x, y, dp(20f), dp(140f), Spell.VORTEX.color, 0.5f, dp(6f))
                fx.addText(x, y - dp(70f), "הוחזר!", Spell.VORTEX.glow, dp(34f), 1.1f)
                SoundEngine.play(Sfx.REFLECT)
                screen.shake(dp(6f))
                if (!onMe) ai?.say(AiLines.Moment.BLOCKED)
            }
            Outcome.BLOCK, Outcome.PIERCE -> {
                val sc = Spell.SHIELD.color
                fx.addRing(x, y, dp(40f), dp(170f), sc, 0.45f, dp(7f))
                fx.particles.sparks(x, y - dp(20f), 60, dp(900f), Spell.SHIELD.glow, dp(3f), 0.5f)
                fx.particles.burst(x, y, 50, dp(300f), sc, dp(10f), 0.5f)
                SoundEngine.play(Sfx.BLOCK)
                if (onMe) Haptics.block()
                screen.shake(dp(5f))
                if (e.outcome == Outcome.BLOCK) {
                    fx.addText(x, y - dp(70f), "נחסם!", Spell.SHIELD.glow, dp(32f), 1.0f)
                    if (!onMe) ai?.say(AiLines.Moment.BLOCKED)
                } else {
                    hitBurst(spell, x, y, 0.5f)
                    damageText(x, y, e.damage, "חודר! ")
                    hitFeedback(onMe, e.damage, spell)
                }
            }
            Outcome.HIT -> {
                if (e.p.kind == ShotKind.BREATH || e.p.kind == ShotKind.DIVE) {
                    hitBurst(Spell.METEOR, x, y, 0.5f)
                } else if (e.p.kind == ShotKind.BIG_STRIKE) {
                    hitBurst(Spell.LIGHTNING, x, y, 2f)
                    screen.shake(dp(24f))
                }
                if (e.shatter) shatterBurst(x, y)
                hitBurst(spell, x, y, if (e.p.dual) 1.6f else if (e.p.power > 1f) 1.3f else 1f)
                e.p.partner?.let { if (it != spell) hitBurst(it, x, y, 1.2f) }
                if (e.p.dual) {
                    fx.addRing(x, y, dp(30f), dp(260f), (e.p.partner ?: spell).color, 0.6f, dp(10f))
                    screen.shake(dp(14f))
                }
                damageText(x, y, e.damage, "")
                hitFeedback(onMe, e.damage, spell)
            }
        }
    }

    private fun damageText(x: Float, y: Float, dmg: Float, prefix: String) {
        if (dmg <= 0f) return
        val ox = (Random.nextFloat() - 0.5f) * dp(60f)
        fx.addText(x + ox, y - dp(60f), "$prefix-${dmg.toInt()}", 0xFFFF4A5A.toInt(), dp(if (dmg > 25f) 48f else 36f), 1.2f)
    }

    private fun hitFeedback(onMe: Boolean, dmg: Float, spell: Spell) {
        if (onMe) {
            screen.shake(dp(6f + dmg * 0.9f))
            screen.flash(0xFFFF1A30.toInt(), (0.45f + dmg / 70f).coerceAtMost(0.8f))
            Haptics.hitTaken(dmg > 20f)
            SoundEngine.play(Sfx.HIT)
            ai?.say(AiLines.Moment.HIT_YOU)
        } else {
            screen.shake(dp(3f + dmg * 0.4f))
            Haptics.hitDealt()
            ai?.say(AiLines.Moment.GOT_HIT)
        }
        if (spell == Spell.ICE) {
            fx.addText(if (onMe) meX else foeX, (if (onMe) meY else foeY) + dp(40f), "המאנה קפואה!", Spell.ICE.color, dp(20f), 1.3f, pop = false)
        }
    }

    /** Big explosion, specific to each spell. [k] scales the amount. */
    private fun hitBurst(spell: Spell, x: Float, y: Float, k: Float) {
        val ps = fx.particles
        when (spell) {
            Spell.FIREBALL -> {
                ps.burst(x, y, (160 * k).toInt(), dp(520f), 0xFFFFE070.toInt(), dp(16f), 0.9f, PK.FIRE, 0xFFFF2A10.toInt(), -dp(80f))
                ps.sparks(x, y, (50 * k).toInt(), dp(1100f), 0xFFFFC040.toInt(), dp(3f), 0.7f)
                ps.smoke(x, y, (14 * k).toInt(), dp(36f))
                fx.addRing(x, y, dp(20f), dp(180f), 0xFFFF7A1A.toInt(), 0.5f, dp(8f))
                SoundEngine.play(Sfx.BOOM)
            }
            Spell.LIGHTNING -> {
                repeat(6) {
                    val a = Random.nextFloat() * 6.283f
                    val r = dp(80f + Random.nextFloat() * 90f)
                    fx.addBolt(x, y, x + cos(a) * r, y + sin(a) * r, Spell.LIGHTNING.color, 0.25f, dp(2.5f))
                }
                ps.sparks(x, y, (90 * k).toInt(), dp(1300f), 0xFFE6F6FF.toInt(), dp(2.5f), 0.5f)
                ps.burst(x, y, (60 * k).toInt(), dp(400f), Spell.LIGHTNING.color, dp(12f), 0.5f)
                fx.addRing(x, y, dp(10f), dp(150f), 0xFFE6F6FF.toInt(), 0.35f, dp(5f))
                screen.flash(0xFFE6F6FF.toInt(), 0.45f)
                SoundEngine.play(Sfx.LIGHTNING)
            }
            Spell.ICE -> {
                ps.sparks(x, y, (80 * k).toInt(), dp(900f), 0xFFDFFBFF.toInt(), dp(3.5f), 0.7f, dp(900f))
                ps.burst(x, y, (90 * k).toInt(), dp(350f), Spell.ICE.color, dp(11f), 0.9f)
                ps.burst(x, y, 30, dp(120f), 0xFFFFFFFF.toInt(), dp(20f), 0.5f)
                fx.addRing(x, y, dp(20f), dp(140f), Spell.ICE.color, 0.5f, dp(6f))
                SoundEngine.play(Sfx.ICE)
            }
            Spell.METEOR -> {
                ps.burst(x, y, (420 * k).toInt(), dp(1100f), 0xFFFFE070.toInt(), dp(26f), 1.4f, PK.FIRE, 0xFFFF2010.toInt(), -dp(60f))
                ps.sparks(x, y, (140 * k).toInt(), dp(1800f), 0xFFFFC040.toInt(), dp(4f), 1.0f)
                ps.smoke(x, y, (40 * k).toInt(), dp(70f), 0xFF2A1A1A.toInt(), 2.2f)
                fx.addRing(x, y, dp(30f), dp(320f), 0xFFFF7A1A.toInt(), 0.7f, dp(14f))
                fx.addRing(x, y, dp(10f), dp(500f), 0xFFFFD27A.toInt(), 1.0f, dp(8f))
                fx.addRing(x, y, dp(5f), dp(220f), 0xFFFFFFFF.toInt(), 0.4f, dp(10f))
                screen.shake(dp(45f))
                screen.flash(0xFFFFB060.toInt(), 0.8f)
                SoundEngine.play(Sfx.BIG_BOOM)
            }
            else -> {
                ps.burst(x, y, (80 * k).toInt(), dp(400f), spell.color, dp(12f), 0.7f)
                SoundEngine.play(Sfx.HIT)
            }
        }
    }

    private fun swirl(x: Float, y: Float, color: Int, n: Int) {
        repeat(n) {
            val a = Random.nextFloat() * 6.283f
            val r = dp(40f + Random.nextFloat() * 90f)
            val px = x + cos(a) * r
            val py = y + sin(a) * r * 0.6f
            // Tangential + inward velocity.
            val vx = -sin(a) * dp(380f) - cos(a) * dp(120f)
            val vy = cos(a) * dp(380f) * 0.6f - sin(a) * dp(70f)
            fx.particles.spawn(PK.GLOW, px, py, vx, vy, 0.6f + Random.nextFloat() * 0.4f, dp(9f), dp(2f), color, color, 1.5f, 0f)
        }
    }

    private fun onKnockout(e: GameEvent.Knockout) {
        target(e.loser, pos)
        screen.slowMo(1.8f, 0.25f, 1.35f, pos[0], pos[1])
        screen.flash(0xFFFFFFFF.toInt(), 1f)
        screen.shake(dp(30f))
        Haptics.knockout()
        SoundEngine.play(Sfx.BIG_BOOM)
        val ps = fx.particles
        val c = engine.wizard(e.loser.other).glow
        ps.burst(pos[0], pos[1], 400, dp(1300f), c, dp(18f), 1.6f)
        ps.sparks(pos[0], pos[1], 150, dp(2000f), 0xFFFFFFFF.toInt(), dp(3f), 1.2f)
        fx.addRing(pos[0], pos[1], dp(20f), dp(600f), c, 1.2f, dp(12f))
        fx.addText(w / 2f, h * 0.5f, "נוקאאוט!", 0xFFFFD54A.toInt(), dp(70f), 2.2f, vy = -15f)
        if (e.loser == Side.FOE) {
            ai?.say(AiLines.Moment.LOSE, force = true)
            SoundEngine.play(Sfx.VICTORY)
            if (boss != null) fireworks = if (boss.boss.isFinal) 600f else 3.5f
        } else {
            ai?.say(AiLines.Moment.WIN, force = true)
            SoundEngine.play(Sfx.DEFEAT)
        }
    }

    private fun updateBoss(dt: Float) {
        val b = boss ?: return
        pose.charge = b.charge
        pose.charging = b.special != null
        pose.mirrored = b.mirrored > 0f
        pose.ritual = b.special == BossBrain.Special.HEAL
        pose.breath = b.special == BossBrain.Special.BREATH
        pose.enraged = b.enraged
        pose.altitude = b.altitude
        val warning = b.warning
        if (warning != null && warning != lastWarning) {
            SoundEngine.play(Sfx.TICK)
            Haptics.tick()
        }
        lastWarning = warning
        if (b.enraged && engine.phase.value == Phase.FIGHT) {
            // The arena trembles and embers fly.
            screen.shake(dp(2.5f))
            if (Random.nextFloat() < dt * 30f) {
                fx.particles.spawn(PK.FIRE, Random.nextFloat() * w, h + dp(10f), rnd(dp(40f)), -dp(200f + Random.nextFloat() * 200f),
                    2f, dp(8f), dp(2f), 0xFFFFB040.toInt(), 0xFFFF2010.toInt(), 0f, 0f)
            }
        }
        if (b.flying && Random.nextFloat() < dt * 6f) {
            fx.particles.smoke(foeX + rnd(dp(120f)), foeY + dp(60f), 1, dp(20f), 0xFF2A1A1A.toInt(), 0.8f)
        }
        if (fireworks > 0f) {
            fireworks -= dt
            fireworkTimer -= dt
            if (fireworkTimer <= 0f) {
                fireworkTimer = 0.18f + Random.nextFloat() * 0.25f
                val fx0 = w * (0.12f + Random.nextFloat() * 0.76f)
                val fy0 = h * (0.12f + Random.nextFloat() * 0.45f)
                val cols = intArrayOf(0xFFFFD54A.toInt(), 0xFFFF5A1F.toInt(), 0xFF8FD8FF.toInt(), 0xFF5CFF9A.toInt(), 0xFFE2C6FF.toInt(), 0xFFFF6AD5.toInt())
                val c = cols[Random.nextInt(cols.size)]
                repeat(80) {
                    val a = it / 80f * 6.283f
                    val sp = dp(380f + Random.nextFloat() * 120f)
                    fx.particles.spawn(PK.SPARK, fx0, fy0, cos(a) * sp, sin(a) * sp, 1.1f, dp(3f), dp(1f), 0xFFFFFFFF.toInt(), c, 2.2f, dp(260f))
                }
                fx.particles.burst(fx0, fy0, 40, dp(160f), c, dp(12f), 0.8f)
                fx.addRing(fx0, fy0, dp(6f), dp(110f), c, 0.5f, dp(3f))
                SoundEngine.play(Sfx.BOOM, 0.35f, 1.3f + Random.nextFloat() * 0.4f)
            }
        }
    }

    private fun emitProjectileTrails(dt: Float) {
        val ps = fx.particles
        for (p in engine.projectiles) {
            projectilePos(p, pos)
            val x = pos[0]; val y = pos[1]
            val n = max(1, (dt * 240f).toInt())
            val k = if (p.dual) 1.5f else 1f
            when (p.kind) {
                ShotKind.SKULL -> {
                    if (Random.nextFloat() < 0.6f) ps.spawn(PK.GLOW, x + rnd(dp(10f)), y + rnd(dp(10f)), rnd(dp(30f)), -dp(40f), 0.6f, dp(12f), dp(2f),
                        0xFF5CFF7A.toInt(), 0xFF1A6A2A.toInt(), 1f, 0f)
                    continue
                }
                ShotKind.BREATH, ShotKind.DIVE -> { emitTrail(Spell.METEOR, x, y, n, 1f); continue }
                else -> Unit
            }
            emitTrail(p.spell, x, y, n, k)
            p.partner?.let { if (it != p.spell) emitTrail(it, x, y, n, k) }
            if (p.reflected && Random.nextFloat() < 0.5f) {
                ps.spawn(PK.GLOW, x + rnd(dp(14f)), y + rnd(dp(14f)), rnd(dp(80f)), rnd(dp(80f)), 0.4f, dp(8f), dp(1f),
                    Spell.VORTEX.color, Spell.VORTEX.color, 1f, 0f)
            }
            if (p.dual && Random.nextFloat() < 0.8f) {
                // Two-colored sparks spiralling around a merged dual projectile.
                val a = time * 14f
                val c2 = p.partner ?: p.spell
                ps.spawn(PK.GLOW, x + cos(a) * dp(26f), y + sin(a) * dp(26f), 0f, 0f, 0.35f, dp(8f), dp(2f), p.spell.glow, p.spell.glow, 0f, 0f)
                ps.spawn(PK.GLOW, x - cos(a) * dp(26f), y - sin(a) * dp(26f), 0f, 0f, 0.35f, dp(8f), dp(2f), c2.color, c2.color, 0f, 0f)
            }
        }
    }

    private fun emitTrail(spell: Spell, x: Float, y: Float, n: Int, k: Float) {
        val ps = fx.particles
        when (spell) {
            Spell.FIREBALL -> repeat(n) {
                ps.spawn(PK.FIRE, x + rnd(dp(8f) * k), y + rnd(dp(8f) * k), rnd(dp(60f)), rnd(dp(60f)) - dp(30f),
                    0.45f, dp(16f) * k, dp(3f), 0xFFFFE070.toInt(), 0xFFFF2A10.toInt(), 1.5f, -dp(60f))
                if (Random.nextFloat() < 0.15f) ps.smoke(x, y, 1, dp(14f), 0xFF3A2A2A.toInt(), 0.8f)
            }
            Spell.ICE -> repeat(n) {
                ps.spawn(PK.GLOW, x + rnd(dp(10f) * k), y + rnd(dp(10f) * k), rnd(dp(40f)), rnd(dp(40f)),
                    0.5f, dp(7f) * k, dp(1f), Spell.ICE.color, Spell.ICE.color, 1f, dp(40f))
            }
            Spell.LIGHTNING -> {
                if (Random.nextFloat() < 0.6f) ps.sparks(x, y, 2, dp(500f), 0xFFE6F6FF.toInt(), dp(2f), 0.25f, 0f)
            }
            Spell.METEOR -> repeat(n * 2) {
                ps.spawn(PK.FIRE, x + rnd(dp(26f)), y + rnd(dp(26f)), rnd(dp(80f)), -dp(100f) + rnd(dp(60f)),
                    0.7f, dp(28f), dp(4f), 0xFFFFE070.toInt(), 0xFFFF2010.toInt(), 1.2f, -dp(40f))
                if (Random.nextFloat() < 0.25f) ps.smoke(x, y, 1, dp(30f), 0xFF2A1A1A.toInt(), 1.4f)
            }
            else -> Unit
        }
    }

    private fun emitAmbient(dt: Float) {
        // Embers drifting up through the arena.
        if (Random.nextFloat() < dt * 12f) {
            fx.particles.spawn(PK.GLOW, Random.nextFloat() * w, h + dp(10f), rnd(dp(20f)), -dp(30f + Random.nextFloat() * 50f),
                5f, dp(3f + Random.nextFloat() * 3f), dp(1f), 0xFFB46CFF.toInt(), 0xFFB46CFF.toInt(), 0f, 0f)
        }
        // Mana shimmer on the shield / vortex.
        for (side in Side.entries) {
            val wz = engine.wizard(side)
            if (wz.vortex > 0f && Random.nextFloat() < dt * 40f) {
                target(side, pos); swirl(pos[0], pos[1], Spell.VORTEX.color, 2)
            }
            if (wz.firestorm > 0f) fireRain(side, dt)
            if (wz.sanctuary > 0f && Random.nextFloat() < dt * 50f) {
                target(side, pos)
                val spread = if (side == Side.ME) w * 0.35f else dp(70f)
                fx.particles.spawn(PK.GLOW, pos[0] + rnd(spread), pos[1] + dp(20f), rnd(dp(10f)), -dp(90f + Random.nextFloat() * 120f),
                    1.0f, dp(7f), dp(1.5f), Combo.SANCTUARY.color, Combo.SANCTUARY.glow, 0.3f, 0f)
            }
        }
    }

    /** Fire drops falling from above onto a wizard under a firestorm. */
    private fun fireRain(side: Side, dt: Float) {
        target(side, pos)
        val spread = if (side == Side.ME) w * 0.42f else dp(110f)
        val groundY = pos[1] + if (side == Side.ME) dp(10f) else dp(40f)
        val n = max(1, (dt * 90f).toInt())
        repeat(n) {
            val x = pos[0] + rnd(spread)
            val y0 = groundY - dp(260f + Random.nextFloat() * 200f)
            val vy = dp(900f + Random.nextFloat() * 300f)
            val life = (groundY - y0) / vy
            fx.particles.spawn(PK.FIRE, x, y0, dp(60f), vy, life, dp(11f), dp(6f), 0xFFFFE070.toInt(), 0xFFFF3010.toInt(), 0f, 0f)
            // A bright streak so the falling drops read clearly.
            fx.particles.spawn(PK.SPARK, x, y0, dp(60f), vy, life, dp(3f), dp(2f), 0xFFFFC850.toInt(), 0xFFFF5020.toInt(), 0f, 0f)
        }
        target(side, pos)
        if (Random.nextFloat() < dt * 8f) fx.particles.smoke(pos[0] + rnd(spread), groundY - dp(20f), 1, dp(40f), 0xFF3A1A12.toInt(), 1.4f)
        if (Random.nextFloat() < dt * 25f) {
            fx.particles.burst(pos[0] + rnd(spread), groundY, 8, dp(160f), 0xFFFFB040.toInt(), dp(9f), 0.4f, PK.FIRE, 0xFFFF2A10.toInt(), -dp(100f))
        }
    }

    private fun rnd(v: Float) = (Random.nextFloat() - 0.5f) * 2f * v

    // ------------------------------------------------------------------
    // Draw
    // ------------------------------------------------------------------

    override fun draw(canvas: Canvas, width: Int, height: Int) {
        w = width; h = height
        // The sky stays still so shaking never reveals bare edges.
        sky.draw(canvas, w, h, time, casting.airActive, density)
        canvas.save()
        screen.apply(canvas)

        // Floor circles.
        MagicCircle.draw(canvas, foeX, foeGroundY, dp(90f), dp(22f), engine.foe.glow, time, 0.8f)
        MagicCircle.draw(canvas, meX, meY + dp(10f), w * 0.42f, dp(46f), engine.me.glow, -time, 0.7f)

        fx.drawUnder(canvas)

        // Opponent.
        val foe = engine.foe
        val s = density * 0.85f
        val b = boss
        if (b != null) {
            BossArt.draw(canvas, b.boss, foeX, foeY, s, time, foe.hitFlash, if (foe.drawing != null) foe.drawProgress else 0f, pose, fx)
            drawBossCharge(canvas, b)
        } else {
            WizardArt.draw(canvas, foeX, foeY, s, foe.robe, foe.glow, time, foe.hitFlash, if (foe.drawing != null) foe.drawProgress else 0f)
        }
        drawDefenses(canvas, Side.FOE)
        // AI tell: the rune it is drawing.
        foe.drawing?.let { sp ->
            val tx = foeX - dp(120f)
            val ty = foeY - dp(10f)
            RuneArt.draw(canvas, sp, tx, ty, dp(64f), sp.color, dp(3f), foe.drawProgress)
            val (px, py) = RuneArt.tip(sp, tx, ty, dp(64f), foe.drawProgress)
            WizardArt.glowSprite(canvas, px, py, dp(16f), sp.glow, 0.9f)
        }

        // My focus orb.
        val me = engine.me
        val pulse = 1f + 0.1f * sin(time * 4f)
        WizardArt.glowSprite(canvas, meX, meY - dp(20f), dp(50f) * pulse, me.glow, 0.35f)
        WizardArt.glowSprite(canvas, meX, meY - dp(20f), dp(16f) * pulse, me.glow, 0.9f)
        drawDefenses(canvas, Side.ME)

        drawProjectiles(canvas)
        fx.drawOver(canvas)
        drawComboStates(canvas)
        input.draw(canvas, dp(5f))
        input.drawHandCursors(canvas, density, add)
        canvas.restore()

        drawHud(canvas)
        screen.drawFlash(canvas, flashPaint)
    }

    /** A ring that fills while the boss charges a special attack. */
    private fun drawBossCharge(canvas: Canvas, b: BossBrain) {
        val sp = b.special ?: return
        if (sp == BossBrain.Special.MIRROR || sp == BossBrain.Special.HEAL) return // drawn by the portrait
        val c = when (sp) {
            BossBrain.Special.BIG_STRIKE -> Spell.LIGHTNING.color
            else -> 0xFFFF5A1F.toInt()
        }
        val r = dp(118f)
        rect.set(foeX - r, foeY - r, foeX + r, foeY + r)
        addStroke.strokeWidth = dp(6f)
        addStroke.color = ParticleSystem.withAlpha(c, 0.25f)
        canvas.drawCircle(foeX, foeY, r, addStroke)
        addStroke.color = ParticleSystem.withAlpha(c, 0.9f)
        canvas.drawArc(rect, -90f, 360f * b.charge, false, addStroke)
        if (b.charge > 0.6f) WizardArt.glowSprite(canvas, foeX, foeY, r * 1.4f, c, (b.charge - 0.6f) * (0.6f + 0.4f * sin(time * 30f)))
    }

    private fun drawDefenses(canvas: Canvas, side: Side) {
        val wz = engine.wizard(side)
        target(side, pos)
        if (wz.shield > 0f) {
            val a = min(1f, wz.shield / 0.4f) * (0.75f + 0.25f * sin(time * 12f))
            val c = Spell.SHIELD.color
            if (side == Side.FOE) {
                addStroke.strokeWidth = dp(10f)
                addStroke.color = ParticleSystem.withAlpha(c, 0.25f * a)
                canvas.drawCircle(foeX, foeY + dp(5f), dp(105f), addStroke)
                addStroke.strokeWidth = dp(3f)
                addStroke.color = ParticleSystem.withAlpha(Spell.SHIELD.glow, 0.9f * a)
                canvas.drawCircle(foeX, foeY + dp(5f), dp(105f), addStroke)
                WizardArt.glowSprite(canvas, foeX, foeY, dp(120f), c, 0.15f * a)
            } else {
                // A dome across the bottom of the screen.
                rect.set(w * 0.5f - w * 0.62f, meY - dp(150f), w * 0.5f + w * 0.62f, meY + dp(150f))
                addStroke.strokeWidth = dp(16f)
                addStroke.color = ParticleSystem.withAlpha(c, 0.22f * a)
                canvas.drawArc(rect, 180f, 180f, false, addStroke)
                addStroke.strokeWidth = dp(4f)
                addStroke.color = ParticleSystem.withAlpha(Spell.SHIELD.glow, 0.95f * a)
                canvas.drawArc(rect, 180f, 180f, false, addStroke)
                // Hex shimmer dots along the dome.
                for (i in 0 until 14) {
                    val ang = PI + PI * (i + 0.5) / 14
                    val px = rect.centerX() + cos(ang).toFloat() * rect.width() / 2f
                    val py = rect.centerY() + sin(ang).toFloat() * rect.height() / 2f
                    WizardArt.glowSprite(canvas, px, py, dp(14f), c, 0.5f * a * (0.5f + 0.5f * sin(time * 6f + i)))
                }
            }
        }
        if (wz.vortex > 0f) {
            val a = min(1f, wz.vortex / 0.3f)
            val c = Spell.VORTEX.color
            val r = if (side == Side.FOE) dp(95f) else dp(120f)
            addStroke.strokeWidth = dp(3f)
            for (k in 0 until 4) {
                addStroke.color = ParticleSystem.withAlpha(if (k % 2 == 0) c else Spell.VORTEX.glow, 0.7f * a)
                val start = (time * 400f + k * 90f) % 360f
                rect.set(pos[0] - r * (0.5f + k * 0.15f), pos[1] - r * 0.5f * (0.5f + k * 0.15f),
                    pos[0] + r * (0.5f + k * 0.15f), pos[1] + r * 0.5f * (0.5f + k * 0.15f))
                canvas.drawArc(rect, start, 200f, false, addStroke)
            }
            WizardArt.glowSprite(canvas, pos[0], pos[1], r, c, 0.25f * a)
        }
    }

    private fun drawProjectiles(canvas: Canvas) {
        for (p in engine.projectiles) {
            projectilePos(p, pos)
            val x = pos[0]; val y = pos[1]
            val hover = if (p.awaiting) 0.7f + 0.3f * sin(time * 30f) else 1f
            val k = if (p.dual) 1.45f else 1f
            if (p.dual) {
                // Merged dual projectile: a two-colored halo with counter-rotating rings.
                val c2 = (p.partner ?: p.spell).color
                WizardArt.glowSprite(canvas, x, y, dp(90f), ParticleSystem.lerpColor(p.spell.color, c2, 0.5f), 0.45f)
                addStroke.strokeWidth = dp(2.5f)
                for (i in 0 until 2) {
                    addStroke.color = ParticleSystem.withAlpha(if (i == 0) p.spell.glow else c2, 0.9f)
                    val start = (time * (if (i == 0) 420f else -420f)) % 360f
                    rect.set(x - dp(40f), y - dp(40f), x + dp(40f), y + dp(40f))
                    canvas.drawArc(rect, start, 220f, false, addStroke)
                }
            }
            when (p.kind) {
                ShotKind.SKULL -> { BossArt.skull(canvas, x, y, dp(17f), time, if (p.progress > 0.55f) 0.5f + 0.5f * sin(time * 16f) else 0f); continue }
                ShotKind.BREATH -> { drawBreath(canvas, p, x, y); continue }
                ShotKind.DIVE -> {
                    WizardArt.glowSprite(canvas, x, y, dp(150f), 0xFFFF3D1F.toInt(), 0.5f)
                    WizardArt.glowSprite(canvas, x, y, dp(50f), 0xFFFFD060.toInt(), 0.9f)
                    continue
                }
                ShotKind.BIG_STRIKE -> {
                    WizardArt.glowSprite(canvas, x, y, dp(120f), Spell.LIGHTNING.color, 0.6f)
                    drawShot(canvas, p, p.spell, x, y, hover, 2.2f)
                    continue
                }
                else -> Unit
            }
            drawShot(canvas, p, p.spell, x, y, hover, k)
            p.partner?.let { if (it != p.spell) drawShot(canvas, p, it, x, y, hover, k * 0.8f) }
            if (p.reflected) {
                addStroke.strokeWidth = dp(2f)
                addStroke.color = ParticleSystem.withAlpha(Spell.VORTEX.glow, 0.8f)
                canvas.drawCircle(x, y, dp(34f + 4f * sin(time * 20f)) * k, addStroke)
            }
        }
    }

    private fun drawShot(canvas: Canvas, p: Projectile, spell: Spell, x: Float, y: Float, hover: Float, k: Float) {
        when (spell) {
            Spell.FIREBALL -> {
                WizardArt.glowSprite(canvas, x, y, dp(70f) * hover * k, 0xFFFF6A10.toInt(), 0.55f)
                WizardArt.glowSprite(canvas, x, y, dp(30f) * k, 0xFFFFD060.toInt(), 1f)
                WizardArt.glowSprite(canvas, x, y, dp(12f) * k, 0xFFFFFFFF.toInt(), 1f)
            }
            Spell.LIGHTNING -> {
                val sx = if (p.from == Side.ME) meX else foeX + dp(48f)
                val sy = if (p.from == Side.ME) meY - dp(20f) else foeY - dp(40f)
                fx.drawBolt(canvas, com.spellcast.duel.fx.LightningGen.bolt(sx, sy, x, y, dp(60f)), Spell.LIGHTNING.color, dp(2.5f) * k, 0.9f)
                WizardArt.glowSprite(canvas, x, y, dp(50f) * k, Spell.LIGHTNING.color, 0.7f)
                WizardArt.glowSprite(canvas, x, y, dp(14f) * k, 0xFFFFFFFF.toInt(), 1f)
            }
            Spell.ICE -> drawIceSpike(canvas, p, x, y, k)
            Spell.METEOR -> {
                val grow = 0.6f + 0.6f * p.progress
                WizardArt.glowSprite(canvas, x, y, dp(140f) * grow, 0xFFFF4A10.toInt(), 0.6f)
                paint.color = 0xFF2A1408.toInt()
                canvas.drawCircle(x, y, dp(30f) * grow, paint)
                addStroke.strokeWidth = dp(5f) * grow
                addStroke.color = 0xFFFF8A20.toInt()
                canvas.drawCircle(x, y, dp(30f) * grow, addStroke)
                WizardArt.glowSprite(canvas, x - dp(6f), y - dp(6f), dp(20f) * grow, 0xFFFFD27A.toInt(), 0.8f)
            }
            else -> WizardArt.glowSprite(canvas, x, y, dp(30f) * k, spell.color, 1f)
        }
    }

    /** The dragon's fire breath: a widening cone of flame from its mouth to the front of the shot. */
    private fun drawBreath(canvas: Canvas, p: Projectile, x: Float, y: Float) {
        val sx = foeX
        val sy = foeY - dp(20f)
        val steps = 8
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val px = sx + (x - sx) * t
            val py = sy + (y - sy) * t
            val r = dp(30f + 110f * t)
            WizardArt.glowSprite(canvas, px, py, r, if (i % 2 == 0) 0xFFFF5A1F.toInt() else 0xFFFFA040.toInt(), 0.45f)
        }
        WizardArt.glowSprite(canvas, x, y, dp(90f), 0xFFFFE070.toInt(), 0.7f)
        if (Random.nextFloat() < 0.8f) {
            fx.particles.burst(x, y, 6, dp(200f), 0xFFFFE070.toInt(), dp(16f), 0.4f, PK.FIRE, 0xFFFF2A10.toInt())
        }
    }

    /** Steam clouds, mirror walls and sanctuary halos. */
    private fun drawComboStates(canvas: Canvas) {
        val me = engine.me
        val foe = engine.foe
        // Sanctuary: golden halo pillars.
        for (side in Side.entries) {
            val wz = engine.wizard(side)
            if (wz.sanctuary <= 0f) continue
            target(side, pos)
            val a = min(1f, wz.sanctuary / 0.5f) * (0.75f + 0.25f * sin(time * 5f))
            val r = if (side == Side.ME) w * 0.4f else dp(80f)
            WizardArt.glowSprite(canvas, pos[0], pos[1] - dp(30f), r, Combo.SANCTUARY.color, 0.22f * a)
            addStroke.strokeWidth = dp(2.5f)
            addStroke.color = ParticleSystem.withAlpha(Combo.SANCTUARY.glow, 0.6f * a)
            rect.set(pos[0] - r * 0.8f, pos[1] - r * 0.18f, pos[0] + r * 0.8f, pos[1] + r * 0.18f)
            canvas.drawOval(rect, addStroke)
        }
        // Mirror walls: a faceted crystal arc with a sweeping glint, one gem per charge left.
        for (side in Side.entries) {
            val wz = engine.wizard(side)
            if (wz.mirrorCharges <= 0 || wz.mirrorTime <= 0f) continue
            val a = min(1f, wz.mirrorTime / 0.5f) * (0.8f + 0.2f * sin(time * 7f))
            val c = Combo.MIRROR.color
            val cx: Float; val cy: Float; val rx: Float; val ry: Float; val start: Float; val sweep: Float
            if (side == Side.ME) { cx = meX; cy = meY + dp(30f); rx = w * 0.72f; ry = dp(260f); start = 200f; sweep = 140f }
            else { cx = foeX; cy = foeY + dp(5f); rx = dp(125f); ry = dp(125f); start = 0f; sweep = 360f }
            rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
            addStroke.strokeWidth = dp(18f)
            addStroke.color = ParticleSystem.withAlpha(c, 0.14f * a)
            canvas.drawArc(rect, start, sweep, false, addStroke)
            addStroke.strokeWidth = dp(3f)
            addStroke.color = ParticleSystem.withAlpha(Combo.MIRROR.glow, 0.85f * a)
            canvas.drawArc(rect, start, sweep, false, addStroke)
            rect.inset(dp(9f), dp(9f))
            addStroke.strokeWidth = dp(1.5f)
            addStroke.color = ParticleSystem.withAlpha(c, 0.6f * a)
            canvas.drawArc(rect, start, sweep, false, addStroke)
            // Facet lines across the band.
            val facets = if (side == Side.ME) 12 else 16
            for (i in 0..facets) {
                val ang = Math.toRadians((start + sweep * i / facets).toDouble())
                val x0 = cx + cos(ang).toFloat() * (rx - dp(9f)); val y0 = cy + sin(ang).toFloat() * (ry - dp(9f))
                val x1 = cx + cos(ang).toFloat() * (rx + dp(4f)); val y1 = cy + sin(ang).toFloat() * (ry + dp(4f))
                canvas.drawLine(x0, y0, x1, y1, addStroke)
            }
            // Glint travelling along the arc.
            val g = Math.toRadians((start + sweep * ((time * 0.7f) % 1f)).toDouble())
            WizardArt.glowSprite(canvas, cx + cos(g).toFloat() * rx, cy + sin(g).toFloat() * ry, dp(36f), 0xFFFFFFFF.toInt(), 0.7f * a)
            // Gems = charges left.
            for (i in 0 until wz.mirrorCharges) {
                val ga = Math.toRadians((start + sweep * (if (side == Side.ME) 0.5f + (i - (wz.mirrorCharges - 1) / 2f) * 0.08f else 0.75f + i * 0.06f)).toDouble())
                val gx = cx + cos(ga).toFloat() * rx; val gy = cy + sin(ga).toFloat() * ry
                WizardArt.glowSprite(canvas, gx, gy, dp(16f), c, 0.95f * a)
                add.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), a)
                canvas.drawCircle(gx, gy, dp(3.5f), add)
            }
        }
        // Steam on the opponent: a small cloud around them.
        if (foe.steam > 0f) drawSteam(canvas, foeX, foeY, dp(170f), dp(150f), min(1f, foe.steam / 0.6f) * 0.7f)
        // Steam on me: a thick cloud over the whole arena that hides incoming spells.
        if (me.steam > 0f) drawSteam(canvas, w / 2f, h * 0.45f, w * 0.75f, h * 0.36f, min(1f, me.steam / 0.6f))
    }

    private fun drawSteam(canvas: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float) {
        if (alpha <= 0f) return
        for ((i, p) in steamPuffs.withIndex()) {
            val px = cx + (p[0] - 0.5f) * 2f * rx + sin(time * 0.6f + p[3]) * rx * 0.08f
            val py = cy + (p[1] - 0.5f) * 2f * ry + cos(time * 0.4f + p[3]) * ry * 0.06f
            val r = (rx * 0.55f) * p[2]
            smokePaint.color = ParticleSystem.withAlpha(if (i % 3 == 0) 0xFFF2F7FA.toInt() else 0xFFC4D2DC.toInt(), alpha * 0.85f)
            rect.set(px - r, py - r * 0.8f, px + r, py + r * 0.8f)
            canvas.drawBitmap(FxAssets.puff, null, rect, smokePaint)
        }
    }

    private val icePath = android.graphics.Path()
    private fun drawIceSpike(canvas: Canvas, p: Projectile, x: Float, y: Float, k: Float = 1f) {
        // Point the spike along its direction of travel.
        val back = FloatArray(2)
        val saved = p.t
        p.t = max(0f, p.t - 0.03f)
        projectilePos(p, back)
        p.t = saved
        val ang = atan2(y - back[1], x - back[0])
        val len = dp(46f) * k; val wid = dp(11f) * k
        val cs = cos(ang); val sn = sin(ang)
        icePath.rewind()
        icePath.moveTo(x + cs * len * 0.5f, y + sn * len * 0.5f)
        icePath.lineTo(x - sn * wid, y + cs * wid)
        icePath.lineTo(x - cs * len * 0.5f, y - sn * len * 0.5f)
        icePath.lineTo(x + sn * wid, y - cs * wid)
        icePath.close()
        WizardArt.glowSprite(canvas, x, y, dp(56f), Spell.ICE.color, 0.5f)
        add.color = 0xCCBFF8FF.toInt()
        canvas.drawPath(icePath, add)
        addStroke.strokeWidth = dp(1.5f)
        addStroke.color = 0xFFFFFFFF.toInt()
        canvas.drawPath(icePath, addStroke)
    }

    private fun drawHud(canvas: Canvas) {
        val foe = engine.foe
        val me = engine.me
        // Opponent bars (top).
        val bw = w * 0.72f
        val bx = (w - bw) / 2f
        val b = boss
        if (b != null) {
            drawBossBar(canvas, b, bx, bw)
        } else {
            text.textSize = dp(16f)
            text.color = 0xFFFFFFFF.toInt()
            text.setShadowLayer(dp(6f), 0f, 0f, foe.glow)
            canvas.drawText(foe.name, w / 2f, topPad + dp(14f), text)
            text.clearShadowLayer()
            BarArt.draw(canvas, bx, topPad + dp(22f), bw, dp(14f), foe.hp / foe.maxHp, foe.ghostHp / foe.maxHp,
                0xFFFF3D5A.toInt(), 0xFFFF9A6A.toInt(), time)
            BarArt.draw(canvas, bx + bw * 0.2f, topPad + dp(40f), bw * 0.6f, dp(6f), foe.mana / DuelEngine.MAX_MANA, 0f,
                0xFF3A6BFF.toInt(), 0xFF7FD8FF.toInt(), time)
        }

        // My bars (bottom).
        val by = h - dp(58f)
        BarArt.draw(canvas, bx, by, bw, dp(16f), me.hp / me.maxHp, me.ghostHp / me.maxHp,
            0xFF2BD96B.toInt(), 0xFFB6FF7A.toInt(), time)
        val manaFull = me.mana >= DuelEngine.MAX_MANA - 0.5f
        BarArt.draw(canvas, bx, by + dp(24f), bw, dp(10f), me.mana / DuelEngine.MAX_MANA, 0f,
            if (me.slow > 0f) 0xFF7AA8C8.toInt() else 0xFF3A6BFF.toInt(),
            if (manaFull) 0xFFFFE08A.toInt() else 0xFF7FD8FF.toInt(), time)
        text.textSize = dp(12f)
        text.color = 0xDDFFFFFF.toInt()
        canvas.drawText("${me.hp.toInt()} ❤   ${me.mana.toInt()} ✦", w / 2f, by - dp(6f), text)

        drawSpellChips(canvas, by - dp(42f))

        // Recognized rune in the corner.
        val rs = runeSpell
        if (runeLife > 0f && rs != null) {
            val a = min(1f, runeLife / 0.4f)
            for ((i, sp) in listOfNotNull(rs, runeSpell2).withIndex()) {
                val cx = dp(52f)
                val cy = topPad + dp(110f) + i * dp(100f)
                WizardArt.glowSprite(canvas, cx, cy, dp(56f), sp.color, 0.35f * a)
                RuneArt.draw(canvas, sp, cx, cy, dp(56f), sp.color, dp(3f), 1f, a)
                text.textSize = dp(13f)
                text.color = ParticleSystem.withAlpha(sp.glow, a)
                canvas.drawText(sp.hebrewName, cx, cy + dp(46f), text)
            }
        }

        // Speech bubble.
        val sp = speech
        if (speechLife > 0f && sp != null) {
            val a = min(1f, speechLife / 0.3f)
            text.textSize = dp(15f)
            var tw = text.measureText(sp)
            val maxW = w * 0.86f
            if (tw > maxW) { text.textSize *= maxW / tw; tw = maxW }
            val cy = foeY + dp(112f)
            rect.set(w / 2f - tw / 2f - dp(14f), cy - dp(22f), w / 2f + tw / 2f + dp(14f), cy + dp(12f))
            paint.color = ParticleSystem.withAlpha(0xE01A0E2E.toInt(), a)
            canvas.drawRoundRect(rect, dp(14f), dp(14f), paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1.5f)
            paint.color = ParticleSystem.withAlpha(foe.glow, a * 0.8f)
            canvas.drawRoundRect(rect, dp(14f), dp(14f), paint)
            paint.style = Paint.Style.FILL
            text.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), a)
            canvas.drawText(sp, w / 2f, cy - dp(1f), text)
        }

        if (b != null) drawBossWarning(canvas, b)
        if (b != null && b.enraged) {
            // Red glow around the screen edges.
            val a = 0.35f + 0.15f * sin(time * 6f)
            WizardArt.glowSprite(canvas, 0f, h / 2f, h * 0.45f, 0xFFFF1A10.toInt(), a)
            WizardArt.glowSprite(canvas, w.toFloat(), h / 2f, h * 0.45f, 0xFFFF1A10.toInt(), a)
            WizardArt.glowSprite(canvas, w / 2f, h.toFloat(), w * 0.7f, 0xFFFF1A10.toInt(), a * 0.7f)
        }

        if (me.steam > 0f) {
            text.textSize = dp(15f)
            text.color = 0xCCFFFFFF.toInt()
            canvas.drawText("ענן קיטור! אי אפשר לראות את הלחשים של היריב", w / 2f, h * 0.7f, text)
        }

        // Input hint.
        if (engine.phase.value == Phase.FIGHT && airEnabled && !input.anyHandVisible && casting.mode == InputMode.AIR) {
            text.textSize = dp(14f)
            text.color = 0xAAFFFFFF.toInt()
            canvas.drawText("הראה את היד למצלמה וצבוט כדי לצייר", w / 2f, h * 0.6f, text)
        }

        if (debug) drawDebug(canvas)
    }

    /** Boss HP bar: name, title, HP numbers and phase markers. */
    private fun drawBossBar(canvas: Canvas, b: BossBrain, bx: Float, bw: Float) {
        val foe = engine.foe
        val theme = b.boss.theme
        text.textSize = dp(18f)
        text.color = 0xFFFFFFFF.toInt()
        text.setShadowLayer(dp(8f), 0f, 0f, theme)
        canvas.drawText(b.boss.hebrewName, w / 2f, topPad + dp(12f), text)
        text.clearShadowLayer()
        val y = topPad + dp(20f)
        val bh = dp(18f)
        BarArt.draw(canvas, bx, y, bw, bh, foe.hp / foe.maxHp, foe.ghostHp / foe.maxHp,
            WizardArt.darken(theme, 0.2f), WizardArt.lighten(theme, 0.35f), time)
        // Phase markers (the bar empties from left to right).
        for (m in b.phaseMarkers) {
            val mx = bx + bw * (1f - m)
            val passed = foe.hp / foe.maxHp < m
            paint.color = if (passed) 0x88FFFFFF.toInt() else 0xFFFFFFFF.toInt()
            canvas.drawRect(mx - dp(1.5f), y - dp(4f), mx + dp(1.5f), y + bh + dp(4f), paint)
            WizardArt.glowSprite(canvas, mx, y + bh / 2f, dp(14f), if (passed) 0xFF808080.toInt() else theme, 0.8f)
        }
        text.textSize = dp(11f)
        text.color = 0xEEFFFFFF.toInt()
        canvas.drawText("${foe.hp.toInt()} / ${foe.maxHp.toInt()}", w / 2f, y + bh - dp(4f), text)
        if (b.boss.isFinal) {
            text.textSize = dp(11f)
            text.color = ParticleSystem.withAlpha(theme, 0.9f)
            canvas.drawText("שלב ${b.dragonPhase} מתוך 3", w / 2f, y + bh + dp(14f), text)
        }
    }

    /** The big warning line for the boss's mechanic. */
    private fun drawBossWarning(canvas: Canvas, b: BossBrain) {
        val msg = b.warning ?: return
        val a = min(1f, b.warningLife / 0.3f)
        val pulse = 1f + 0.06f * sin(time * 14f)
        text.textSize = dp(21f) * pulse
        var tw = text.measureText(msg)
        val maxW = w * 0.92f
        if (tw > maxW) { text.textSize *= maxW / tw; tw = maxW }
        val cy = h * 0.47f
        rect.set(w / 2f - tw / 2f - dp(16f), cy - dp(26f), w / 2f + tw / 2f + dp(16f), cy + dp(12f))
        paint.color = ParticleSystem.withAlpha(0xD0200810.toInt(), a)
        canvas.drawRoundRect(rect, dp(12f), dp(12f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(2f)
        paint.color = ParticleSystem.withAlpha(b.boss.theme, a)
        canvas.drawRoundRect(rect, dp(12f), dp(12f), paint)
        paint.style = Paint.Style.FILL
        text.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), a)
        text.setShadowLayer(dp(8f), 0f, 0f, b.boss.theme)
        canvas.drawText(msg, w / 2f, cy - dp(1f), text)
        text.clearShadowLayer()
    }

    private fun drawSpellChips(canvas: Canvas, y: Float) {
        val spells = Spell.entries
        val gap = min(dp(48f), w * 0.9f / spells.size)
        val r = gap * 0.4f
        val total = gap * (spells.size - 1)
        val me = engine.me
        for ((i, sp) in spells.withIndex()) {
            // Right-to-left order.
            val cx = w / 2f + total / 2f - i * gap
            val unlocked = playerLevel >= sp.unlockLevel
            val affordable = if (sp == Spell.METEOR) me.mana >= DuelEngine.MAX_MANA - 0.5f else me.mana >= sp.manaCost
            val cd = me.cooldowns[sp.id] / sp.cooldown
            paint.color = 0xB0140A24.toInt()
            canvas.drawCircle(cx, y, r, paint)
            val ready = unlocked && affordable && cd <= 0f
            if (ready && sp == Spell.METEOR) WizardArt.glowSprite(canvas, cx, y, r * 2.2f, sp.color, 0.4f + 0.3f * sin(time * 6f))
            val col = if (!unlocked) 0xFF555060.toInt() else if (ready) sp.color else ParticleSystem.lerpColor(sp.color, 0xFF303040.toInt(), 0.6f)
            RuneArt.draw(canvas, sp, cx, y, r * 1.15f, col, dp(1.6f), 1f, if (ready) 1f else 0.6f)
            if (unlocked && cd > 0f) {
                paint.color = 0x99000000.toInt()
                rect.set(cx - r, y - r, cx + r, y + r)
                canvas.drawArc(rect, -90f, 360f * cd, true, paint)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1.2f)
            paint.color = if (ready) ParticleSystem.withAlpha(sp.glow, 0.8f) else 0x44FFFFFF
            canvas.drawCircle(cx, y, r, paint)
            paint.style = Paint.Style.FILL
            if (!unlocked) {
                text.textSize = dp(10f)
                text.color = 0xCCFFFFFF.toInt()
                canvas.drawText("${sp.unlockLevel}", cx, y + dp(4f), text)
            }
        }
    }

    var fpsProvider: () -> Float = { 0f }

    private fun drawDebug(canvas: Canvas) {
        val lines = listOf(
            "FPS ${fpsProvider().toInt()}  particles ${fx.particles.count}",
            "latency ${latencyMs()} ms",
            "hand ${casting.hand?.status?.value ?: "-"} gpu=${casting.hand?.usingGpu ?: false} hands=${casting.hand?.maxHands ?: 0} det=${casting.hand?.detectionFps?.toInt() ?: 0}fps visible=${input.anyHandVisible}",
            "mode ${casting.mode} air=${casting.airActive}",
        )
        text.textSize = dp(11f)
        text.color = 0xFF9CFFB0.toInt()
        text.textAlign = Paint.Align.LEFT
        for ((i, l) in lines.withIndex()) canvas.drawText(l, dp(8f), h * 0.42f + i * dp(14f), text)
        text.textAlign = Paint.Align.CENTER
    }

    companion object {
        /** How close (dp) to a skull a stroke's center must be to aim at it. */
        const val SKULL_AIM_DP = 110f
    }
}
