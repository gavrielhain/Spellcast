package com.spellcast.duel.trailer

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.fx.Cinematic
import com.spellcast.duel.fx.Ease
import com.spellcast.duel.fx.EffectLayer
import com.spellcast.duel.fx.FxAssets
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.fx.RuneArt
import com.spellcast.duel.fx.SpellArt
import com.spellcast.duel.fx.WizardArt
import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.BossBrain
import com.spellcast.duel.game.CastingSetup
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.DuelScene
import com.spellcast.duel.game.GameRandom
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GraphicsQuality
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.input.InputSource
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** The size of a finished video. */
class Fmt(val name: String, val w: Int, val h: Int) {
    val tall get() = h > w
    /** 1 for a 1080 px short side. */
    val u get() = min(w, h) / 1080f
    fun <T> pick(tall: T, wide: T): T = if (this.tall) tall else wide

    companion object {
        val VERTICAL = Fmt("vertical", 1080, 1920)
        val HORIZONTAL = Fmt("horizontal", 1920, 1080)
        fun of(name: String) = if (name == "horizontal") HORIZONTAL else VERTICAL
    }
}

const val WHITE = -1
const val GOLD = 0xFFFFC857.toInt()
const val VIOLET = 0xFF9A5CFF.toInt()
const val CYAN = 0xFF6AE8FF.toInt()

/** What every shot shares: the context, the size, the title font. */
class Kit(val ctx: Context, val f: Fmt) {
    val titleFont: Typeface = Typeface.createFromFile(File(root, "fonts/Cinzel-Black.ttf"))
    val plainFont: Typeface = Typeface.create(ctx.resources.getFont(com.spellcast.duel.R.font.rubik), 700, false)

    companion object {
        /** The trailer folder of the repository (tests run inside shared/). */
        val root = File("../trailer")
    }
}

/** One piece of the film: [from]..[to] in seconds. Everything is a function of simulated time. */
abstract class Shot(val id: String, val from: Float, val to: Float) {
    lateinit var kit: Kit
    val f get() = kit.f
    val w get() = kit.f.w.toFloat()
    val h get() = kit.f.h.toFloat()
    val u get() = kit.f.u
    val len get() = to - from

    /** Zoom blur and color split of the finished picture, 0 = none (set by [draw]). */
    var blur = 0f
    var split = 0f

    abstract fun start()
    /** Moves the world by one frame ([dt] = 1/60 s of film); game sounds are triggered here. */
    abstract fun step(t: Float, dt: Float)
    abstract fun draw(c: Canvas, t: Float)

    /** A hit of blur at the first frames of a shot and a rush of it at the end: whip cuts. */
    protected fun cutBlur(t: Float, inK: Float = 0.10f, outK: Float = 0.10f) {
        val a = (1f - t / 0.13f).coerceIn(0f, 1f)
        val b = ((t - (len - 0.10f)) / 0.10f).coerceIn(0f, 1f)
        blur = a * a * inK + b * b * outK
    }
}

/** Smooth keyframes: pairs of time to value. */
fun track(t: Float, vararg k: Pair<Float, Float>): Float {
    if (t <= k.first().first) return k.first().second
    for (i in 1 until k.size) if (t <= k[i].first) {
        val (t0, a) = k[i - 1]; val (t1, b) = k[i]
        val x = ((t - t0) / (t1 - t0)).coerceIn(0f, 1f)
        return a + (b - a) * x * x * (3f - 2f * x)
    }
    return k.last().second
}

/** A camera over a picture: what it looks at (0..1 of the picture), how close, and its roll. */
class Cam(var x: Float = 0.5f, var y: Float = 0.5f, var zoom: Float = 1f, var roll: Float = 0f) {
    private var sx = 0f; private var sy = 0f; private var shake = 0f

    fun kick(px: Float) { shake = max(shake, px) }

    fun update(dt: Float) {
        shake *= Math.exp(-7.0 * dt).toFloat()
        sx = (Random.nextFloat() - 0.5f) * 2f * shake
        sy = (Random.nextFloat() - 0.5f) * 2f * shake
    }

    /** Draws [body] through the camera; the picture always covers the whole frame. */
    inline fun through(c: Canvas, w: Float, h: Float, body: () -> Unit) {
        c.save()
        aim(c, w, h)
        body()
        c.restore()
    }

    fun aim(c: Canvas, w: Float, h: Float) {
        val r = Math.toRadians(roll.toDouble())
        val need = (kotlin.math.abs(cos(r)) + max(w / h, h / w) * kotlin.math.abs(sin(r))).toFloat() + 2f * shake / min(w, h)
        val z = max(zoom, need)
        // Keep the view inside the picture.
        val mx = 0.5f / z * need; val my = 0.5f / z * need
        val fx = x.coerceIn(min(mx, 0.5f), max(1f - mx, 0.5f)); val fy = y.coerceIn(min(my, 0.5f), max(1f - my, 0.5f))
        c.translate(w / 2f + sx, h / 2f + sy)
        c.rotate(roll)
        c.scale(z, z)
        c.translate(-fx * w, -fy * h)
    }
}

/** A real fight of the game (engine, scene, sounds) driven frame by frame. */
class Stage(
    private val kit: Kit, val w: Int, val h: Int, arena: Arena, seed: Int, foe: Wizard? = null, val boss: Boss? = null,
    dpWide: Float = if (h > w) 411f else 1080f, me: Wizard = Wizard("Merlin", 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 60),
) {
    /** How fast the fight runs compared to the film. */
    var speed = 1f
    val engine: DuelEngine
    val brain: BossBrain?
    val scene: DuelScene
    /** The camera of the fight: set by the shot, moved by impacts. */
    val cam = Cam()

    init {
        GameRandom.source = Random(seed)
        val density = w / dpWide
        val conf = Configuration(kit.ctx.resources.configuration).apply { densityDpi = (density * 160f).toInt() }
        val ctx = kit.ctx.createConfigurationContext(conf)
        val other = foe ?: boss?.let { Wizard(it.hebrewName, it.robe, it.glow, 60) } ?: Wizard("Rival", 0xFF9E1F3A.toInt(), 0xFFFF5C8A.toInt(), 60)
        engine = DuelEngine(me, other)
        brain = boss?.let { BossBrain(engine, it) }
        scene = DuelScene(ctx, engine, brain, CastingSetup(null, InputMode.TOUCH), 60, false, {})
        scene.graphics = GraphicsQuality.HIGH
        scene.arena = arena
        scene.hideHud = true
        scene.activeSpells = Spell.entries
    }

    private fun tick(dt: Float) {
        engine.me.mana = engine.me.maxMana; engine.me.cooldowns.fill(0f); engine.me.hp = max(engine.me.hp, 45f)
        engine.foe.hp = max(engine.foe.hp, engine.foe.maxHp * 0.4f)
        scene.update(dt, w, h)
        scene.cinematic.stop() // it dims the picture and adds film bars that a moving camera would show; see [burst]
    }

    /** Runs the fight silently until the countdown is over, plus [extra] seconds. */
    fun warm(extra: Float = 0.3f) {
        var n = 0
        while (engine.phase.value != Phase.FIGHT && n++ < 600) tick(1f / 60f)
        run(extra)
        scene.fx.clearTexts()
    }

    fun run(sec: Float) {
        var left = sec
        while (left > 1e-5f) { val d = min(left, 1f / 60f); tick(d); left -= d }
    }

    fun step(dt: Float) { cam.update(dt); run(dt * speed); burst.update(dt * speed) }

    /** The game's big-moment effect, drawn as light only: no dimming and no bars. */
    val burst = Cinematic(w / dpWide)
    private val light = FxAssets.additive()

    /** The next spell stands alone, whatever came before it. */
    fun alone() { for (x in listOf(engine.me, engine.foe)) { x.lastSpell = null; x.prevSpell = null } }

    fun draw(c: Canvas) = cam.through(c, w.toFloat(), h.toFloat()) {
        scene.draw(c, w, h)
        if (burst.active) { c.saveLayer(null, light); c.scale(1.22f, 1.22f, w / 2f, h / 2f); burst.draw(c, w, h); c.restore() }
    }

    /** The finger drawing [spell]'s shape on the screen: [k] 0..1 along it, 1 lifts the finger. */
    private var pen = -1f
    fun drawShape(spell: Spell, k: Float, cx: Float, cy: Float, size: Float, slot: Int = 0) {
        val v = k.coerceIn(0f, 1f)
        if (pen < 0f) {
            if (v <= 0f) return
            val (x, y) = RuneArt.tip(spell, cx, cy, size, 0f)
            scene.input.begin(slot, x, y, InputSource.TOUCH); pen = 0f
        }
        if (pen >= 1f) return
        // Several points a frame, like a phone's touch screen.
        for (i in 1..6) { val (x, y) = RuneArt.tip(spell, cx, cy, size, pen + (v - pen) * i / 6f); scene.input.move(slot, x, y) }
        pen = v
        if (v >= 1f) scene.input.end(slot)
    }
    fun newShape() { pen = -1f }
}

/** Big trailer titles. */
object Titles {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; xfermode = FxAssets.additive().xfermode }

    fun fit(font: Typeface, text: String, maxW: Float, maxSize: Float, spacing: Float = 0.02f): Float {
        fill.typeface = font; fill.letterSpacing = spacing; fill.textSize = 100f
        return min(maxSize, 100f * maxW / fill.measureText(text))
    }

    /** One line of metal lettering with a colored glow; ([x], [y]) is the baseline's center. */
    fun line(c: Canvas, font: Typeface, text: String, x: Float, y: Float, size: Float, color: Int, alpha: Float = 1f, spacing: Float = 0.02f, shine: Float = -1f, glow: Float = 1f) {
        if (alpha <= 0.01f || size < 2f) return
        for (p in arrayOf(fill, edge, halo)) { p.typeface = font; p.textSize = size; p.letterSpacing = spacing }
        halo.maskFilter = BlurMaskFilter(size * 0.32f, BlurMaskFilter.Blur.NORMAL)
        halo.color = ParticleSystem.withAlpha(color, 0.75f * alpha * glow)
        c.drawText(text, x, y, halo)
        halo.maskFilter = BlurMaskFilter(size * 0.1f, BlurMaskFilter.Blur.NORMAL)
        halo.color = ParticleSystem.withAlpha(color, 0.6f * alpha * glow)
        c.drawText(text, x, y, halo)
        edge.color = ParticleSystem.withAlpha(0xFF0A0514.toInt(), 0.9f * alpha); edge.strokeWidth = size * 0.075f
        c.drawText(text, x, y + size * 0.03f, edge)
        val top = ParticleSystem.withAlpha(WHITE, alpha)
        val mid = ParticleSystem.withAlpha(ParticleSystem.lerpColor(color, WHITE, 0.62f), alpha)
        val low = ParticleSystem.withAlpha(ParticleSystem.lerpColor(color, WHITE, 0.15f), alpha)
        fill.color = WHITE
        fill.shader = LinearGradient(0f, y - size * 0.75f, 0f, y + size * 0.05f, intArrayOf(top, mid, low, mid), floatArrayOf(0f, 0.45f, 0.56f, 1f), Shader.TileMode.CLAMP)
        c.drawText(text, x, y, fill)
        if (shine in 0f..1f) {
            // A band of light sliding across the letters.
            val half = fill.measureText(text) / 2f; val sx = x - half * 1.3f + shine * half * 2.6f
            fill.shader = LinearGradient(sx - size * 0.5f, y, sx + size * 0.5f, y - size * 0.3f, intArrayOf(0x00FFFFFF, ParticleSystem.withAlpha(WHITE, 0.95f * alpha), 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawText(text, x, y, fill)
        }
        fill.shader = null
    }

    /**
     * Lines that slam in one after the other on [beats] (seconds into the shot), then rush at the
     * camera when they leave at [out]. Returns the strength of a slam landing right now (0..1).
     */
    fun slam(c: Canvas, font: Typeface, lines: List<String>, beats: List<Float>, t: Float, out: Float, cx: Float, cy: Float, maxW: Float, maxSize: Float, color: Int, gap: Float = 1.0f): Float {
        val sizes = lines.map { fit(font, it, maxW, maxSize) }
        val total = sizes.sum() * gap
        var y = cy - total / 2f
        var hit = 0f
        val leave = ((t - out) / 0.13f).coerceIn(0f, 1f)
        for ((i, s) in lines.withIndex()) {
            y += sizes[i] * gap
            val a = t - beats[i]
            if (a < -0.001f) continue
            val k = (a / 0.13f).coerceIn(0f, 1f)
            val fall = 1f - (1f - k) * (1f - k) * (1f - k)
            val scale = (3.2f - 2.2f * fall) * (1f + 0.035f * min(a, 1f)) * (1f + 1.6f * leave * leave)
            val al = min(1f, k * 2.5f) * (1f - leave)
            c.save()
            c.scale(scale, scale, cx, y - sizes[i] * 0.35f)
            if (k < 1f || leave > 0f) for (g in 1..3) { // a trail of ghosts while it moves
                val gs = 1f + g * 0.10f * (if (k < 1f) 1f - k else leave)
                c.save(); c.scale(gs, gs, cx, y - sizes[i] * 0.35f)
                line(c, font, s, cx, y - sizes[i] * 0.04f, sizes[i], color, al * 0.22f, glow = 0.4f)
                c.restore()
            }
            line(c, font, s, cx, y - sizes[i] * 0.04f, sizes[i], color, al, shine = (a - 0.18f) / 0.5f)
            c.restore()
            hit = max(hit, 1f - ((a - 0.10f) / 0.25f).coerceIn(0f, 1f)).takeIf { a > 0.08f } ?: hit
        }
        return hit
    }
}

/** Dark stage for title cards: a colored haze, turning rays, a rune circle and drifting embers. */
class Backdrop(private val w: Float, private val h: Float, private val color: Int) {
    val fx = EffectLayer()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val add = FxAssets.additive()
    private val art = SpellArt(min(w, h) / 411f)
    private val path = Path()
    private val u = min(w, h) / 1080f

    fun step(dt: Float) {
        repeat(3) {
            fx.particles.spawn(PK.GLOW, Random.nextFloat() * w, h * (0.3f + Random.nextFloat() * 0.8f), (Random.nextFloat() - 0.5f) * 90f * u, -(80f + Random.nextFloat() * 260f) * u,
                1.2f + Random.nextFloat(), (5f + Random.nextFloat() * 11f) * u, 0f, ParticleSystem.lerpColor(color, WHITE, Random.nextFloat() * 0.5f))
        }
        fx.update(dt)
    }

    fun draw(c: Canvas, t: Float, k: Float = 1f, rune: Boolean = true) {
        c.drawColor(0xFF05030B.toInt())
        val r = max(w, h) * 0.75f
        p.shader = RadialGradient(w / 2, h / 2, r, intArrayOf(ParticleSystem.withAlpha(color, 0.42f * k), ParticleSystem.withAlpha(color, 0.12f * k), 0), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p); p.shader = null
        c.save(); c.translate(w / 2, h / 2)
        for (i in 0 until 14) {
            val a = i * (2 * PI.toFloat() / 14) + t * 0.22f + (i % 3) * 0.13f
            val half = 0.035f + 0.03f * (i % 4)
            path.rewind(); path.moveTo(0f, 0f)
            path.lineTo(cos(a - half) * r * 1.4f, sin(a - half) * r * 1.4f); path.lineTo(cos(a + half) * r * 1.4f, sin(a + half) * r * 1.4f); path.close()
            add.shader = RadialGradient(0f, 0f, r * 1.2f, intArrayOf(ParticleSystem.withAlpha(color, 0.16f * k), 0), null, Shader.TileMode.CLAMP)
            c.drawPath(path, add)
        }
        add.shader = null
        if (rune) {
            art.runeRing(c, 0f, 0f, 470f * u, color, t * 26f, 0.45f * k, 12)
            art.runeRing(c, 0f, 0f, 330f * u, ParticleSystem.lerpColor(color, WHITE, 0.4f), -t * 40f, 0.3f * k, 7)
        }
        c.restore()
        fx.drawOver(c)
    }
}

/** Blur toward the center and a red/blue split, drawn from the finished frame. */
class Lens(private val w: Int, private val h: Int) {
    private val p = Paint(Paint.FILTER_BITMAP_FLAG)
    private val chan = arrayOf(0, 1, 2).map { ch ->
        Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = FxAssets.additive().xfermode
            colorFilter = ColorMatrixColorFilter(ColorMatrix(FloatArray(20) { i -> if (i == ch * 6 || i == 18) 1f else 0f }))
        }
    }

    fun apply(src: Bitmap, out: Canvas, blur: Float, split: Float) {
        val cx = w / 2f; val cy = h / 2f
        if (split > 0.0005f) {
            out.drawColor(0xFF000000.toInt())
            for ((i, q) in chan.withIndex()) {
                val s = 1f + split * (i - 1) + split
                out.save(); out.scale(s, s, cx, cy); out.drawBitmap(src, 0f, 0f, q); out.restore()
            }
        } else out.drawBitmap(src, 0f, 0f, null)
        if (blur > 0.002f) for (i in 1..7) {
            val s = 1f + blur * i / 3.5f
            p.alpha = 255 / (i + 1)
            out.save(); out.scale(s, s, cx, cy); out.drawBitmap(src, 0f, 0f, p); out.restore()
        }
    }
}

/** A full-screen color, for flashes and fades. */
fun veil(c: Canvas, color: Int, a: Float) {
    if (a > 0.004f) c.drawColor(ParticleSystem.withAlpha(color, a.coerceIn(0f, 1f)))
}

fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) = WizardArt.glowSprite(c, x, y, r, color, a.coerceIn(0f, 1f))
