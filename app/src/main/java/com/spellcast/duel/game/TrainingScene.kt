package com.spellcast.duel.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.fx.EffectLayer
import com.spellcast.duel.fx.MagicCircle
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.fx.RuneArt
import com.spellcast.duel.fx.Scene
import com.spellcast.duel.fx.ScreenFx
import com.spellcast.duel.fx.SkyBackground
import com.spellcast.duel.fx.WizardArt
import com.spellcast.duel.input.CastInput
import com.spellcast.duel.input.HandPen
import com.spellcast.duel.input.InputSource
import com.spellcast.duel.recognition.Pt
import com.spellcast.duel.recognition.SpellRecognizer
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Practice: an animated demo traces the selected rune; the player copies it and gets
 * recognition + accuracy feedback. Successful casts detonate on a floating practice crystal.
 */
class TrainingScene(
    context: Context,
    private val casting: CastingSetup,
    private val glowColor: Int,
    private val onResult: (target: Spell, got: Spell?, accuracy: Int) -> Unit,
) : Scene {
    private val density = context.resources.displayMetrics.density
    private val fx = EffectLayer()
    private val screen = ScreenFx()
    private val sky = SkyBackground()
    private val input = CastInput { pts, src -> onStroke(pts, src) }
    private val handPen = HandPen(input)
    private var time = 0f
    private var w = 1
    private var h = 1
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val flashPaint = Paint()
    private val add = com.spellcast.duel.fx.FxAssets.additive()

    var target: Spell = Spell.FIREBALL
        set(v) { field = v; demoT = 0f }
    private var demoT = 0f
    private var crystalFlash = 0f

    private fun dp(v: Float) = v * density
    private val demoX get() = w / 2f
    private val demoY get() = h * 0.3f
    private val demoSize get() = min(w * 0.5f, dp(190f))

    override fun onTouch(event: MotionEvent): Boolean {
        input.touchEnabled = !(casting.mode == InputMode.AIR && casting.airActive)
        return input.onTouch(event)
    }

    private fun onStroke(points: List<Pt>, src: InputSource) {
        val r = SpellRecognizer.recognize(points, dp(if (src == InputSource.AIR) 50f else 40f))
        val acc = SpellRecognizer.accuracyPercent(r.score)
        val last = points.lastOrNull() ?: return
        val got = r.spell
        onResult(target, got, acc)
        when {
            got == null -> {
                fx.particles.smoke(last.x, last.y, 10, dp(22f), 0xFF4A4458.toInt())
                fx.addText(w / 2f, h * 0.62f, "פוף... נסה שוב", 0xFFB8A8D0.toInt(), dp(26f), 1.2f)
                SoundEngine.play(Sfx.FIZZLE)
                Haptics.fizzle()
            }
            got == target -> {
                val label = when {
                    acc >= 85 -> "מושלם!"
                    acc >= 65 -> "מעולה!"
                    else -> "עבד!"
                }
                fx.addText(w / 2f, h * 0.6f, "$label  דיוק $acc%", 0xFF9CFFB0.toInt(), dp(30f), 1.5f)
                celebrate(got)
            }
            else -> {
                fx.addText(w / 2f, h * 0.6f, "זה היה ${got.hebrewName}, לא ${target.hebrewName}", 0xFFFFC26A.toInt(), dp(22f), 1.5f, pop = false)
                fx.particles.burst(last.x, last.y, 30, dp(200f), got.color, dp(9f), 0.6f)
                SoundEngine.play(Sfx.WHOOSH, 0.6f)
            }
        }
    }

    private fun celebrate(spell: Spell) {
        val x = demoX; val y = demoY
        val ps = fx.particles
        Haptics.cast(spell)
        crystalFlash = 1f
        when (spell) {
            Spell.FIREBALL, Spell.METEOR -> {
                ps.burst(x, y, if (spell == Spell.METEOR) 400 else 160, dp(if (spell == Spell.METEOR) 1000f else 500f),
                    0xFFFFE070.toInt(), dp(18f), 1f, PK.FIRE, 0xFFFF2A10.toInt(), -dp(80f))
                ps.smoke(x, y, 16, dp(40f))
                screen.shake(dp(if (spell == Spell.METEOR) 35f else 12f))
                SoundEngine.play(if (spell == Spell.METEOR) Sfx.BIG_BOOM else Sfx.BOOM)
            }
            Spell.LIGHTNING -> {
                repeat(5) { fx.addBolt(x + (Random.nextFloat() - 0.5f) * w * 0.6f, -dp(10f), x, y, spell.color, 0.3f, dp(3f)) }
                ps.sparks(x, y, 90, dp(1200f), spell.glow, dp(2.5f), 0.5f)
                screen.flash(0xFFE6F6FF.toInt(), 0.5f)
                screen.shake(dp(10f))
                SoundEngine.play(Sfx.LIGHTNING)
            }
            Spell.ICE -> {
                ps.sparks(x, y, 90, dp(900f), 0xFFDFFBFF.toInt(), dp(3.5f), 0.7f, dp(900f))
                ps.burst(x, y, 90, dp(350f), spell.color, dp(11f), 0.9f)
                SoundEngine.play(Sfx.ICE)
            }
            Spell.SHIELD -> {
                fx.addRing(x, y, dp(30f), dp(200f), spell.color, 0.7f, dp(8f))
                fx.addRing(x, y, dp(10f), dp(140f), spell.glow, 0.5f, dp(4f))
                SoundEngine.play(Sfx.SHIELD_HUM)
            }
            Spell.VORTEX -> {
                repeat(150) {
                    val a = Random.nextFloat() * 6.283f
                    val r = dp(40f + Random.nextFloat() * 110f)
                    ps.spawn(PK.GLOW, x + cos(a) * r, y + sin(a) * r, -sin(a) * dp(420f) - cos(a) * dp(150f),
                        cos(a) * dp(420f) - sin(a) * dp(150f), 0.8f, dp(9f), dp(2f), spell.color, spell.color, 1.5f, 0f)
                }
                SoundEngine.play(Sfx.VORTEX)
            }
            Spell.HEAL -> {
                repeat(90) {
                    ps.spawn(PK.GLOW, x + (Random.nextFloat() - 0.5f) * dp(200f), y + dp(60f), 0f, -dp(80f + Random.nextFloat() * 160f),
                        1.2f, dp(10f), dp(2f), spell.color, spell.color, 0.4f, 0f)
                }
                SoundEngine.play(Sfx.HEAL)
            }
        }
        fx.addRing(x, y, dp(20f), dp(160f), spell.color, 0.5f, dp(6f))
    }

    override fun update(dt: Float, width: Int, height: Int) {
        w = width; h = height
        screen.update(dt)
        time += dt
        val air = casting.airActive && casting.mode != InputMode.TOUCH
        if (air) handPen.update(casting.hand?.latest?.get(), w, h) else if (input.handVisible) handPen.reset()
        demoT += dt
        crystalFlash = (crystalFlash - dt * 2f).coerceAtLeast(0f)
        // Sparkles following the demo pen.
        val cycle = DEMO_DRAW + DEMO_PAUSE
        val p = ((demoT % cycle) / DEMO_DRAW).coerceAtMost(1f)
        if (p < 1f) {
            val (tx, ty) = RuneArt.tip(target, demoX, demoY, demoSize, p)
            fx.particles.spawn(PK.GLOW, tx, ty, (Random.nextFloat() - 0.5f) * dp(60f), (Random.nextFloat() - 0.5f) * dp(60f),
                0.5f, dp(8f), dp(1f), target.color, target.color, 2f, 0f)
        }
        input.update(dt, fx, glowColor)
        fx.update(dt)
    }

    override fun draw(canvas: Canvas, width: Int, height: Int) {
        w = width; h = height
        canvas.save()
        screen.apply(canvas)
        sky.draw(canvas, w, h, time, casting.airActive, density)
        MagicCircle.draw(canvas, demoX, demoY + demoSize * 0.62f, demoSize * 0.6f, demoSize * 0.14f, target.color, time, 0.7f)
        fx.drawUnder(canvas)

        // Practice crystal behind the demo.
        val bob = sin(time * 1.6f) * dp(6f)
        WizardArt.glowSprite(canvas, demoX, demoY + bob, demoSize * 0.75f, target.color, 0.15f + crystalFlash * 0.5f)

        // Animated demo: the rune traces itself, then lingers.
        val cycle = DEMO_DRAW + DEMO_PAUSE
        val local = demoT % cycle
        val p = (local / DEMO_DRAW).coerceAtMost(1f)
        val fade = if (local > DEMO_DRAW + DEMO_PAUSE * 0.6f) 1f - (local - DEMO_DRAW - DEMO_PAUSE * 0.6f) / (DEMO_PAUSE * 0.4f) else 1f
        RuneArt.draw(canvas, target, demoX, demoY, demoSize, target.color, dp(5f), 1f, 0.12f)
        RuneArt.draw(canvas, target, demoX, demoY, demoSize, target.color, dp(5f), p, fade.coerceIn(0f, 1f))
        val (tx, ty) = RuneArt.tip(target, demoX, demoY, demoSize, p)
        if (p < 1f) {
            WizardArt.glowSprite(canvas, tx, ty, dp(28f), target.glow, 0.9f)
            add.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(tx, ty, dp(4f), add)
        }
        // Start marker.
        val (sx, sy) = RuneArt.tip(target, demoX, demoY, demoSize, 0f)
        WizardArt.glowSprite(canvas, sx, sy, dp(14f), 0xFFFFFFFF.toInt(), 0.5f + 0.5f * sin(time * 6f))

        fx.drawOver(canvas)
        input.draw(canvas, glowColor, dp(5f))
        input.drawHandCursor(canvas, glowColor, density, add)
        canvas.restore()

        text.textSize = dp(26f)
        text.color = target.glow
        text.setShadowLayer(dp(10f), 0f, 0f, target.color)
        canvas.drawText("${target.hebrewName} — ${target.shapeName}", w / 2f, demoY + demoSize * 0.62f + dp(56f), text)
        text.clearShadowLayer()
        text.textSize = dp(14f)
        text.color = 0xCCFFFFFF.toInt()
        val hint = if (casting.airActive && casting.mode != InputMode.TOUCH) "צבוט אגודל+אצבע כדי לצייר באוויר, שחרר כדי להטיל" else "צייר את הצורה באצבע על המסך"
        canvas.drawText(hint, w / 2f, demoY + demoSize * 0.62f + dp(84f), text)
        text.color = ParticleSystem.withAlpha(0xFFFFFFFF.toInt(), 0.6f)
        canvas.drawText("הנקודה המהבהבת = נקודת ההתחלה", w / 2f, demoY + demoSize * 0.62f + dp(106f), text)
        screen.drawFlash(canvas, flashPaint)
    }

    companion object {
        const val DEMO_DRAW = 1.6f
        const val DEMO_PAUSE = 1.0f
    }
}

/** Menu background: drifting rune particles, embers and a starry sky. */
class MenuScene(context: Context) : Scene {
    private val density = context.resources.displayMetrics.density
    private val sky = SkyBackground()
    private val fx = EffectLayer()
    private var time = 0f
    private var w = 1
    private var h = 1

    private class Rune(var x: Float, var y: Float, val spell: Spell, val size: Float, val speed: Float, var rot: Float, val spin: Float, val alpha: Float)
    private val runes = ArrayList<Rune>()

    private fun spawnRune(anywhere: Boolean) {
        val sp = Spell.entries.random()
        runes.add(
            Rune(
                Random.nextFloat() * w, if (anywhere) Random.nextFloat() * h else h + 60f * density, sp,
                (26f + Random.nextFloat() * 40f) * density, (14f + Random.nextFloat() * 26f) * density,
                Random.nextFloat() * 360f, (Random.nextFloat() - 0.5f) * 30f, 0.25f + Random.nextFloat() * 0.45f
            )
        )
    }

    override fun update(dt: Float, width: Int, height: Int) {
        val first = w == 1
        w = width; h = height
        time += dt
        if (first) repeat(14) { spawnRune(true) }
        if (runes.size < 16 && Random.nextFloat() < dt * 2f) spawnRune(false)
        for (r in runes) { r.y -= r.speed * dt; r.rot += r.spin * dt }
        runes.removeAll { it.y < -80f * density }
        if (Random.nextFloat() < dt * 18f) {
            fx.particles.spawn(PK.GLOW, Random.nextFloat() * w, h + 10f, (Random.nextFloat() - 0.5f) * 20f * density,
                -(20f + Random.nextFloat() * 50f) * density, 7f, (2f + Random.nextFloat() * 4f) * density, 1f,
                if (Random.nextBoolean()) 0xFFB46CFF.toInt() else 0xFF7FF3FF.toInt(), 0, 0f, 0f)
        }
        fx.update(dt)
    }

    override fun draw(canvas: Canvas, width: Int, height: Int) {
        sky.draw(canvas, width, height, time, false, density)
        MagicCircle.draw(canvas, width / 2f, height * 0.86f, width * 0.45f, 40f * density, 0xFFB46CFF.toInt(), time, 0.6f)
        for (r in runes) {
            canvas.save()
            canvas.rotate(r.rot, r.x, r.y)
            RuneArt.draw(canvas, r.spell, r.x, r.y, r.size, r.spell.color, 2f * density, 1f, r.alpha)
            canvas.restore()
        }
        fx.drawOver(canvas)
    }
}
