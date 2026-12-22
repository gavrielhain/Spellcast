package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.game.CastStyle
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.Hero
import com.spellcast.duel.game.HeroPalette
import com.spellcast.duel.game.Rarity
import com.spellcast.duel.game.SpellColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The playable characters ([Hero]): chibi figures on a small 2D skeleton (root, body, head, two
 * arms, two legs, and swinging parts: hair, capes, tails, ears, wings), drawn in code with smooth
 * Bézier paths and cel shading: every material has a light, base, shadow and rim tone, a soft
 * highlight, and a dark outline that is thicker on the shadow side.
 *
 * Coordinates are local units: the figure stands on y = 84 around x = 0 and is about 180 units
 * tall (the same footprint as [WizardArt]), and the canvas is scaled by s.
 *
 * Every body moves the same way: breathing and blinking at rest, a float or a walk, an anticipation
 * crouch then a lean into a cast with the free hand raised, a recoil when hit, a jump with joy, a
 * slump in defeat. Hair, capes and tails follow the body a moment late (a lagged spring, worked
 * out from the time so the drawing needs no state), and each hero has its own signature animation,
 * played now and then at rest and all through a victory.
 */
object HeroArt {
    // ---------------------------------------------------------------- paints and tones

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val add = FxAssets.additive()
    private val addLine = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val m = Matrix()
    internal val b = RectF()
    internal val r2 = RectF()

    /** A small pool of paths, rewound and reused every frame. */
    private val pool = Array(24) { Path() }
    private var next = 0
    internal fun path(): Path { val p = pool[next]; next = (next + 1) % pool.size; p.rewind(); return p }

    /** The four tones of a material and its outline, with its shaders (cached per color). */
    class Tone(val base: Int) {
        val light = mix(base, 0xFFFFF6E6.toInt(), 0.34f)
        val shade = mix(base, 0xFF2C2050.toInt(), 0.34f)
        val deep = mix(base, 0xFF180E30.toInt(), 0.55f)
        val rim = mix(base, 0xFFEAF6FF.toInt(), 0.62f)
        val ink = mix(base, 0xFF120A1C.toInt(), 0.74f)
        /** A unit diagonal gradient (light at the top left), mapped onto each part's bounds. */
        val grad = LinearGradient(0f, 0f, 0.55f, 1f, intArrayOf(light, base, base), floatArrayOf(0f, 0.42f, 1f), Shader.TileMode.CLAMP)
        /** A unit horizontal gradient for the rim light on the right side. */
        val rimGrad = LinearGradient(0f, 0f, 1f, 0f, intArrayOf(0x00FFFFFF and rim, 0x00FFFFFF and rim, rim), floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
    }
    private val tones = HashMap<Int, Tone>()
    fun tone(c: Int): Tone = tones.getOrPut(c) { if (tones.size > 400) tones.clear(); Tone(c) }

    fun mix(a: Int, b: Int, t: Float) = ParticleSystem.lerpColor(a, b, t)
    fun alpha(c: Int, a: Float) = ParticleSystem.withAlpha(c, a.coerceIn(0f, 1f))

    // ---------------------------------------------------------------- the canvas being drawn

    internal lateinit var c: Canvas

    /**
     * Fills [p] as one shaded part: outline (heavier at the bottom right), the shadow tone, the base
     * lit from the top left over it, a rim light on the right edge and a soft highlight.
     * [ow] is the outline width; [gloss] the highlight's strength (0 for none).
     */
    fun part(p: Path, color: Int, ow: Float = 1.7f, gloss: Float = 0.32f, rim: Float = 0.75f, shadeOff: Float = 2.4f) {
        val t = tone(color)
        p.computeBounds(b, true)
        val w = max(b.width(), 0.01f)
        val h = max(b.height(), 0.01f)
        // Outline: a stroke all around and an offset copy, so the line is thicker on the shadow side.
        if (ow > 0f) {
            fill.color = t.ink
            c.save(); c.translate(ow * 0.35f, ow * 0.55f); c.drawPath(p, fill); c.restore()
            line.color = t.ink; line.strokeWidth = ow * 2f
            c.drawPath(p, line)
        }
        fill.color = t.shade
        c.drawPath(p, fill)
        c.save()
        c.clipPath(p)
        // The base, lit from the top left, shifted up-left so the shadow shows at the bottom right.
        val so = min(shadeOff, min(w, h) * 0.18f)
        m.setScale(w, h); m.postTranslate(b.left - so, b.top - so)
        t.grad.setLocalMatrix(m)
        fill.shader = t.grad
        c.save(); c.translate(-so * 0.55f, -so); c.drawPath(p, fill); c.restore()
        fill.shader = null
        // Rim light: the inner edge on the right side.
        if (rim > 0f) {
            m.setScale(w, 1f); m.postTranslate(b.left, 0f)
            t.rimGrad.setLocalMatrix(m)
            rimP.shader = t.rimGrad
            rimP.alpha = (255 * rim).toInt()
            rimP.strokeWidth = min(2.6f, min(w, h) * 0.22f)
            c.drawPath(p, rimP)
            rimP.shader = null
            rimP.alpha = 255
        }
        if (gloss > 0f) {
            shine.color = alpha(0xFFFFFFFF.toInt(), gloss)
            r2.set(b.left + w * 0.16f, b.top + h * 0.1f, b.left + w * 0.5f, b.top + h * 0.28f)
            c.drawOval(r2, shine)
        }
        c.restore()
    }

    /** A flat area inside a part (a pattern, a stripe), no outline. */
    fun flat(p: Path, color: Int) { fill.color = color; c.drawPath(p, fill) }

    /** A drawn line in a material's outline color (folds, seams, whiskers). */
    fun ink(p: Path, color: Int, w: Float) { line.color = color; line.strokeWidth = w; c.drawPath(p, line) }
    fun inkLine(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, w: Float) { line.color = color; line.strokeWidth = w; c.drawLine(x0, y0, x1, y1, line) }

    fun glow(x: Float, y: Float, r: Float, color: Int, a: Float) = WizardArt.glowSprite(c, x, y, r, color, a)
    fun dot(x: Float, y: Float, r: Float, color: Int) { fill.color = color; c.drawCircle(x, y, r, fill) }
    /** An outlined ellipse (rings, bubbles), no fill. */
    fun ring(x: Float, y: Float, rx: Float, ry: Float, color: Int, w: Float) { line.color = color; line.strokeWidth = w; r2.set(x - rx, y - ry, x + rx, y + ry); c.drawOval(r2, line) }
    fun rect(l: Float, t: Float, r: Float, b: Float, color: Int) { fill.color = color; c.drawRect(l, t, r, b, fill) }
    fun spark(x: Float, y: Float, r: Float, color: Int, a: Float) {
        addLine.color = alpha(color, a); addLine.strokeWidth = r * 0.35f
        c.drawLine(x - r, y, x + r, y, addLine); c.drawLine(x, y - r, x, y + r, addLine)
        glow(x, y, r * 1.6f, color, a * 0.6f)
    }

    // ---------------------------------------------------------------- shapes

    fun oval(x: Float, y: Float, rx: Float, ry: Float): Path = path().apply { addOval(x - rx, y - ry, x + rx, y + ry, Path.Direction.CW) }
    fun round(l: Float, t: Float, r: Float, bt: Float, rr: Float): Path = path().apply { addRoundRect(l, t, r, bt, rr, rr, Path.Direction.CW) }

    /** A tapering limb from (x0, y0) to (x1, y1), [w0] wide at the start and [w1] at the end, bent by [bend]. */
    fun limb(x0: Float, y0: Float, x1: Float, y1: Float, w0: Float, w1: Float, bend: Float): Path {
        val dx = x1 - x0; val dy = y1 - y0
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
        val nx = -dy / len; val ny = dx / len
        val mx = (x0 + x1) / 2f + nx * bend; val my = (y0 + y1) / 2f + ny * bend
        val wm = (w0 + w1) / 2f
        return path().apply {
            moveTo(x0 + nx * w0 / 2f, y0 + ny * w0 / 2f)
            quadTo(mx + nx * wm / 2f, my + ny * wm / 2f, x1 + nx * w1 / 2f, y1 + ny * w1 / 2f)
            quadTo(x1 + dx / len * w1 * 0.6f, y1 + dy / len * w1 * 0.6f, x1 - nx * w1 / 2f, y1 - ny * w1 / 2f)
            quadTo(mx - nx * wm / 2f, my - ny * wm / 2f, x0 - nx * w0 / 2f, y0 - ny * w0 / 2f)
            close()
        }
    }

    /**
     * A tuft or lock of hair / fur / flame from its root (x0, y0) to its tip, curving by [bend]
     * (positive curls to the right of the direction of travel), [w] wide at the root.
     */
    fun lock(x0: Float, y0: Float, tx: Float, ty: Float, w: Float, bend: Float): Path {
        val dx = tx - x0; val dy = ty - y0
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
        val nx = -dy / len; val ny = dx / len
        val mx = (x0 + tx) / 2f + nx * bend; val my = (y0 + ty) / 2f + ny * bend
        return path().apply {
            moveTo(x0 + nx * w / 2f, y0 + ny * w / 2f)
            quadTo(mx + nx * w * 0.32f, my + ny * w * 0.32f, tx, ty)
            quadTo(mx - nx * w * 0.32f, my - ny * w * 0.32f, x0 - nx * w / 2f, y0 - ny * w / 2f)
            close()
        }
    }

    // ---------------------------------------------------------------- the rig

    /** How the face looks. */
    enum class Mood { CALM, FOCUS, OUCH, JOY, SAD }

    /** The state of the figure being drawn (local units). */
    class Rig {
        var t = 0f
        var pose = WizardPose.IDLE
        var k = 0f
        var hit = 0f
        var cast = 0f
        var walk = 0f
        lateinit var hero: Hero
        lateinit var pal: HeroPalette
        var glow = 0
        var mood = Mood.CALM
        /** 0 open .. 1 shut. */
        var blink = 0f
        var breath = 0f
        /** Root offset (a float, a jump, a slump). */
        var rootY = 0f
        /** The head's center and tilt (degrees). */
        var hx = 0f; var hy = -38f; var tilt = 0f
        /** Shoulders, hands and feet. */
        var shLx = -15f; var shLy = -2f; var shRx = 15f; var shRy = -2f
        var handLx = -28f; var handLy = 22f; var handRx = 30f; var handRy = 20f
        var footLx = -11f; var footLy = 82f; var footRx = 11f; var footRy = 82f
        /** The signature animation: 0 not playing, else its envelope 0..1 and its own clock. */
        var sig = 0f; var sigT = 0f
        /** A body that floats (no feet on the ground). */
        var floating = false
        /** Hands holding nothing at all fall back to the hero's own item drawing. */
        var dropped = false

        /** Secondary motion: how far a part [lag] seconds behind the body swings now (about ±1). */
        fun swing(lag: Float, speed: Float = 1.7f): Float {
            val tl = t - lag
            var v = sin(tl * speed) * 0.55f + sin(tl * speed * 2.3f + 1.3f) * 0.18f
            if (hit > 0f) v += 1.6f * hit * sin(t * 18f - lag * 9f)
            if (walk > 0f) v += 0.6f * walk * sin(tl * 9f)
            if (pose == WizardPose.CAST) v -= 0.9f * k
            if (pose == WizardPose.VICTORY) v += 0.5f * k * sin(tl * 8.4f)
            return v
        }
    }

    val rig = Rig()

    /** The signature animation's period at rest, in seconds. */
    private const val SIG_EVERY = 8.5f
    private const val SIG_LEN = 1.9f

    // ---------------------------------------------------------------- drawing

    /**
     * Draws [gear]'s hero. Same arguments as [WizardArt.draw]; [walk] 0..1 plays a walk (or a
     * drift, for those who float) for previews and the campaign map.
     */
    fun draw(
        canvas: Canvas, cx: Float, cy0: Float, s: Float, glowC: Int, time: Float, hitFlash: Float, casting: Float,
        gear: Gear, pose: WizardPose?, poseT: Float, walk: Float = 0f,
    ) {
        c = canvas
        val hero = gear.hero
        val r = rig
        r.hero = hero
        r.pal = hero.palette(gear.heroVariant)
        r.glow = r.pal.glow
        r.t = time
        r.walk = walk
        r.floating = hero.floats
        val p = pose ?: when {
            hitFlash > 0.05f -> WizardPose.HIT
            casting > 0f -> WizardPose.CAST
            else -> WizardPose.IDLE
        }
        r.pose = p
        r.k = when {
            pose != null -> poseT.coerceIn(0f, 1f)
            p == WizardPose.HIT -> hitFlash.coerceIn(0f, 1f)
            p == WizardPose.CAST -> casting.coerceIn(0f, 1f)
            else -> 1f
        }
        r.hit = if (p == WizardPose.HIT) r.k else 0f
        r.cast = if (p == WizardPose.CAST) r.k else 0f
        pose(r)

        canvas.save()
        canvas.translate(cx, cy0)
        canvas.scale(s, s)
        // Contact shadow: smaller and fainter the higher the figure is.
        val lift = -r.rootY
        val sh = (0.42f - lift / 120f).coerceIn(0.12f, 0.45f)
        val shadowPaint = WizardArt.shadowPaint
        shadowPaint.color = alpha(0xFF000000.toInt(), sh)
        val sw = (46f - lift * 0.35f).coerceAtLeast(18f)
        r2.set(-sw, 76f, sw, 90f)
        canvas.drawBitmap(FxAssets.glow, null, r2, shadowPaint)

        // Effects behind: the hero's magic, rarity, aura, victory.
        glow(0f, r.rootY + 10f, 110f, r.glow, 0.13f + 0.06f * sin(time * 3f) + r.cast * 0.22f)
        rarityFx(hero.rarity, r, front = false)
        // Auras and victories come from the shared cosmetics, drawn in screen units.
        canvas.restore()
        val cy = cy0 + r.rootY * s
        CosmeticArt.aura(canvas, gear.aura, cx, cy, s, time, front = false)
        if (p == WizardPose.VICTORY) CosmeticArt.victory(canvas, gear.victory, cx, cy, s, time, r.k, front = false)
        canvas.save()
        canvas.translate(cx, cy0)
        canvas.scale(s, s)

        // Body language around the feet: squash and stretch, lean, recoil, slump.
        canvas.save()
        canvas.translate(0f, r.rootY)
        val fy = 84f
        when (p) {
            WizardPose.IDLE -> canvas.scale(1f - 0.01f * r.breath, 1f + 0.018f * r.breath, 0f, fy)
            WizardPose.CAST -> {
                val k = r.k
                val crouch = if (k < 0.25f) sin(k / 0.25f * PI.toFloat()) else 0f
                canvas.scale(1f + 0.04f * k + 0.05f * crouch, 1f + 0.05f * k - 0.08f * crouch, 0f, fy)
                canvas.rotate(-4f * k + 2f * crouch, 0f, fy)
            }
            WizardPose.HIT -> {
                canvas.rotate(8f * r.k + sin(time * 38f) * 2.5f * r.k, 0f, fy)
                canvas.scale(1f + 0.07f * r.k, 1f - 0.07f * r.k, 0f, fy)
            }
            WizardPose.VICTORY -> {
                val b = abs(cos(time * 4.2f)) * r.k
                canvas.scale(1f - 0.03f * b, 1f + 0.04f * b, 0f, fy)
            }
            WizardPose.DEFEAT -> {
                canvas.rotate(-10f * r.k, 0f, fy)
                canvas.scale(1f + 0.05f * r.k, 1f - 0.14f * r.k, 0f, fy)
            }
        }
        HeroBodies.draw(r, gear)
        canvas.restore()

        castFx(hero.castStyle, r)
        rarityFx(hero.rarity, r, front = true)
        if (p == WizardPose.VICTORY) for (i in 0 until 6) {
            val ph = (time * 0.7f + i / 6f) % 1f
            glow(sin(i * 2.4f + time) * 50f, r.rootY - 40f - ph * 70f, 8f, if (i % 2 == 0) r.glow else 0xFFFFE08A.toInt(), (1f - ph) * 0.8f * r.k)
        }
        canvas.restore()
        CosmeticArt.aura(canvas, gear.aura, cx, cy, s, time, front = true)
        if (p == WizardPose.VICTORY) CosmeticArt.victory(canvas, gear.victory, cx, cy, s, time, r.k, front = true)
        if (hitFlash > 0f) WizardArt.glowSprite(canvas, cx, cy + 10f * s, 140f * s, 0xFFFFFFFF.toInt(), hitFlash * 0.75f)
    }

    /** Works out the skeleton for this moment. */
    private fun pose(r: Rig) {
        val t = r.t
        val k = r.k
        r.breath = sin(t * 2.6f)
        // Blinks: a quick shut every few seconds (each hero on its own beat), sometimes twice.
        val bt = (t + r.hero.id * 0.77f) % 3.9f
        r.blink = when {
            bt < 0.07f -> bt / 0.07f
            bt < 0.14f -> 1f - (bt - 0.07f) / 0.07f
            bt in 0.3f..0.37f && r.hero.id % 3 == 0 -> 1f - abs(bt - 0.335f) / 0.035f
            else -> 0f
        }
        // The signature animation: now and then at rest, all the time in a victory.
        val st = (t + r.hero.id * 1.31f) % SIG_EVERY
        when {
            r.pose == WizardPose.VICTORY -> { r.sigT = (t % 2.4f) / 2.4f; r.sig = k }
            r.pose == WizardPose.IDLE && st < SIG_LEN -> { r.sigT = st / SIG_LEN; r.sig = sin(r.sigT * PI.toFloat()) }
            else -> { r.sig = 0f; r.sigT = 0f }
        }
        r.mood = when (r.pose) {
            WizardPose.IDLE -> Mood.CALM
            WizardPose.CAST -> Mood.FOCUS
            WizardPose.HIT -> if (k > 0.2f) Mood.OUCH else Mood.CALM
            WizardPose.VICTORY -> Mood.JOY
            WizardPose.DEFEAT -> if (k > 0.25f) Mood.SAD else Mood.CALM
        }
        if (r.pose == WizardPose.IDLE && r.sig > 0.4f) r.mood = Mood.JOY
        // Root: a float, a hop with joy, a slump.
        val walkBob = r.walk * abs(sin(t * 4.5f)) * 3f
        r.rootY = when {
            r.floating -> -10f + sin(t * 2f) * 5f - r.walk * 2f
            else -> -walkBob
        }
        if (r.pose == WizardPose.VICTORY) r.rootY -= abs(sin(t * 4.2f)) * 12f * k
        if (r.pose == WizardPose.DEFEAT && r.floating) r.rootY += 12f * k
        // Head: breathing, a slow look around, a tilt into the cast, a snap back when hit.
        r.hx = 0f + sin(t * 0.7f) * 0.8f
        r.hy = -38f + r.breath * 0.7f
        r.tilt = sin(t * 0.9f) * 2.5f
        when (r.pose) {
            WizardPose.CAST -> { r.tilt = -6f * k; r.hx -= 2f * k }
            WizardPose.HIT -> { r.tilt = 12f * k; r.hx += 3f * k }
            WizardPose.VICTORY -> r.tilt = sin(t * 4.2f) * 6f * k
            WizardPose.DEFEAT -> { r.tilt = -14f * k; r.hy += 7f * k }
            else -> {}
        }
        // Shoulders follow the breath.
        r.shLx = -15f; r.shRx = 15f
        r.shLy = -4f + r.breath * 0.5f; r.shRy = r.shLy
        // Hands: the free (left) one, the item (right) one.
        val restLx = -27f; val restLy = 22f + sin(t * 1.8f) * 1.2f
        val restRx = 29f; val restRy = 18f + sin(t * 1.8f + 0.6f) * 1.2f
        val swingArm = r.walk * sin(t * 4.5f) * 8f
        var lx = restLx - swingArm * 0.3f; var ly = restLy + swingArm
        var rx = restRx; var ry = restRy - swingArm
        when (r.pose) {
            WizardPose.CAST -> { lx += (-42f - lx) * k; ly += (-30f + sin(t * 9f) * 1.5f - ly) * k; ry += (6f - ry) * k * 0.6f }
            WizardPose.HIT -> { lx += (-44f - lx) * k; ly += (-6f - ly) * k; rx += (40f - rx) * k; ry += (-4f - ry) * k }
            WizardPose.VICTORY -> {
                val b = abs(sin(t * 4.2f)) * 4f
                lx += (-32f - lx) * k; ly += (-56f + b - ly) * k; rx += (34f - rx) * k; ry += (-50f + b - ry) * k
            }
            WizardPose.DEFEAT -> { lx += (-24f - lx) * k; ly += (36f - ly) * k; rx += (26f - rx) * k; ry += (38f - ry) * k }
            else -> {}
        }
        r.handLx = lx; r.handLy = ly; r.handRx = rx; r.handRy = ry
        r.dropped = r.pose == WizardPose.DEFEAT && k > 0.45f
        // Feet: a step while walking, the front foot forward in a cast.
        val step = r.walk * sin(t * 4.5f) * 5f
        r.footLx = -11f - (if (r.pose == WizardPose.CAST) 4f * k else 0f) + step
        r.footRx = 11f - step
        r.footLy = 82f - r.walk * max(0f, sin(t * 4.5f)) * 4f
        r.footRy = 82f - r.walk * max(0f, -sin(t * 4.5f)) * 4f
    }

    // ---------------------------------------------------------------- shared body parts

    /** Two stubby legs with shoes (skipped by those who float). */
    fun legs(r: Rig, leg: Int, shoe: Int, shoeTip: Float = 0f) {
        if (r.floating) return
        for (side in intArrayOf(-1, 1)) {
            val fx = if (side < 0) r.footLx else r.footRx
            val fyy = if (side < 0) r.footLy else r.footRy
            part(limb(side * 8f, 58f, fx, fyy - 6f, 11f, 9f, side * 1.5f), leg, gloss = 0f)
            val sp = path().apply {
                moveTo(fx - 8f + (if (side > 0) 0f else -shoeTip), fyy - 7f)
                cubicTo(fx - 9f - (if (side < 0) shoeTip else 0f), fyy + 1f, fx - 6f, fyy + 3f, fx, fyy + 3f)
                cubicTo(fx + 6f, fyy + 3f, fx + 10f + (if (side > 0) shoeTip else 0f), fyy + 1f, fx + 8f + (if (side > 0) shoeTip else 0f), fyy - 5f)
                cubicTo(fx + 6f, fyy - 10f, fx - 6f, fyy - 10f, fx - 8f, fyy - 7f)
                close()
            }
            part(sp, shoe, gloss = 0.4f)
        }
    }

    /** An arm from the shoulder to the hand: a sleeve and a mitten hand. */
    fun arm(r: Rig, left: Boolean, sleeve: Int, skin: Int, w: Float = 10f, cuff: Int? = null, hand: Boolean = true) {
        val sx = if (left) r.shLx else r.shRx; val sy = if (left) r.shLy else r.shRy
        val hx = if (left) r.handLx else r.handRx; val hy = if (left) r.handLy else r.handRy
        part(limb(sx, sy, hx, hy, w + 2f, w - 1f, if (left) -4f else 4f), sleeve, gloss = 0.18f)
        if (cuff != null) {
            val dx = hx - sx; val dy = hy - sy; val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
            part(oval(hx - dx / len * 4.5f, hy - dy / len * 4.5f, w * 0.62f, w * 0.62f), cuff, ow = 1.2f, gloss = 0.3f)
        }
        if (hand) part(oval(hx, hy, 5.2f, 5f), skin, ow = 1.3f, gloss = 0.35f, rim = 0.5f)
    }

    /** Big chibi eyes and the rest of a face, centered at (x, y) on a head of radius [hr]. */
    enum class Eyes { ROUND, ALMOND, SLIT, GLOW, VISOR, CLOSED_HAPPY }

    fun face(
        r: Rig, x: Float, y: Float, hr: Float, eyes: Eyes = Eyes.ROUND, eyeColor: Int = r.pal.eye, skin: Int = r.pal.skin,
        brow: Int = mix(r.pal.hair, 0xFF000000.toInt(), 0.3f), lashes: Boolean = false, mouth: Boolean = true,
        blush: Boolean = true, nose: Boolean = true, spread: Float = 0.42f, eyeY: Float = 0.12f, size: Float = 1f,
    ) {
        val ex = hr * spread
        val ey = y + hr * eyeY
        val ew = hr * 0.19f * size
        val eh = hr * 0.25f * size
        val inkC = 0xFF2A1420.toInt()
        val mood = r.mood
        // Cheeks first, under the eyes.
        if (blush) {
            val bl = when (mood) { Mood.JOY -> 0.55f; Mood.OUCH -> 0.35f; else -> 0.26f }
            glow(x - ex * 1.05f, ey + eh * 1.35f, hr * 0.22f, 0xFFFF6A7A.toInt(), bl)
            glow(x + ex * 1.05f, ey + eh * 1.35f, hr * 0.22f, 0xFFFF6A7A.toInt(), bl)
        }
        for (side in intArrayOf(-1, 1)) {
            val cx = x + side * ex
            when {
                eyes == Eyes.VISOR -> {}
                eyes == Eyes.GLOW -> {
                    // Hollow sockets with a light inside (undead, constructs).
                    val open = (1f - r.blink).coerceIn(0.15f, 1f) * (if (mood == Mood.OUCH) 0.5f else 1f)
                    part(oval(cx, ey, ew * 1.1f, eh * 0.95f), mix(skin, 0xFF0A0614.toInt(), 0.8f), ow = 0.8f, gloss = 0f, rim = 0f)
                    glow(cx, ey, ew * 2.6f, eyeColor, 0.55f + 0.25f * sin(r.t * 4f + side))
                    dot(cx, ey, ew * 0.55f * open, mix(eyeColor, 0xFFFFFFFF.toInt(), 0.5f))
                }
                mood == Mood.OUCH -> {
                    // > <
                    inkLine(cx - side * ew * 1.0f, ey - eh * 0.55f, cx + side * ew * 0.7f, ey, inkC, 1.7f)
                    inkLine(cx + side * ew * 0.7f, ey, cx - side * ew * 1.0f, ey + eh * 0.55f, inkC, 1.7f)
                }
                mood == Mood.JOY || eyes == Eyes.CLOSED_HAPPY -> {
                    // ^ ^
                    val pp = path().apply { moveTo(cx - ew, ey + eh * 0.2f); quadTo(cx, ey - eh * 0.9f, cx + ew, ey + eh * 0.2f) }
                    ink(pp, inkC, 2f)
                }
                r.blink > 0.6f || (mood == Mood.SAD && r.k > 0.6f && r.hero.id % 2 == 0) -> {
                    val pp = path().apply { moveTo(cx - ew, ey); quadTo(cx, ey + eh * 0.5f, cx + ew, ey) }
                    ink(pp, inkC, 1.8f)
                }
                else -> eye(r, cx, ey, ew, eh, side, eyes, eyeColor, lashes, inkC)
            }
        }
        // Brows tell the mood.
        if (eyes != Eyes.VISOR) for (side in intArrayOf(-1, 1)) {
            val cx = x + side * ex
            val (outer, inner) = when (mood) {
                Mood.FOCUS -> -1.25f to -0.95f
                Mood.OUCH, Mood.SAD -> -1.15f to -1.6f
                Mood.JOY -> -1.55f to -1.5f
                Mood.CALM -> -1.38f to -1.42f
            }
            val pp = path().apply {
                moveTo(cx + side * ew * 1.15f, ey + eh * outer)
                quadTo(cx, ey + eh * (min(outer, inner) - 0.22f), cx - side * ew * 0.85f, ey + eh * inner)
            }
            ink(pp, brow, 1.9f)
        }
        if (nose) inkLine(x - 0.6f, ey + eh * 1.25f, x + 0.6f, ey + eh * 1.3f, mix(skin, 0xFF3A1A1A.toInt(), 0.45f), 1.4f)
        if (mouth) mouth(r, x, ey + eh * 2.05f, hr * 0.16f, inkC)
    }

    private fun eye(r: Rig, cx: Float, ey: Float, ew: Float, eh: Float, side: Int, eyes: Eyes, eyeColor: Int, lashes: Boolean, inkC: Int) {
        val open = 1f - r.blink * 0.85f
        val h = eh * open * (if (r.mood == Mood.FOCUS) 0.88f else 1f)
        val w = if (eyes == Eyes.ALMOND) ew * 1.12f else ew
        // The white, with a shadow under the lid.
        val white = path().apply {
            if (eyes == Eyes.ALMOND) {
                moveTo(cx - w, ey + h * 0.1f)
                cubicTo(cx - w * 0.6f, ey - h * 1.05f, cx + w * 0.7f, ey - h * 1.1f, cx + w, ey - h * 0.15f)
                cubicTo(cx + w * 0.7f, ey + h * 0.95f, cx - w * 0.6f, ey + h * 1.0f, cx - w, ey + h * 0.1f)
                close()
            } else addOval(cx - w, ey - h, cx + w, ey + h, Path.Direction.CW)
        }
        fill.color = 0xFFFBF8F4.toInt()
        c.drawPath(white, fill)
        c.save(); c.clipPath(white)
        // Iris: dark at the top, light at the bottom, with a ring.
        val ix = cx + side * 0.2f + (if (r.pose == WizardPose.CAST) -w * 0.18f * r.k else 0f)
        val iy = ey + h * 0.12f
        val ir = w * 0.78f
        fill.shader = LinearGradient(0f, iy - ir, 0f, iy + ir, mix(eyeColor, 0xFF0A0614.toInt(), 0.45f), mix(eyeColor, 0xFFFFFFFF.toInt(), 0.25f), Shader.TileMode.CLAMP)
        c.drawOval(ix - ir, iy - ir * 1.15f, ix + ir, iy + ir * 1.15f, fill)
        fill.shader = null
        if (eyes == Eyes.SLIT) {
            fill.color = 0xFF0A0610.toInt()
            c.drawOval(ix - ir * 0.22f, iy - ir * 0.95f, ix + ir * 0.22f, iy + ir * 0.95f, fill)
        } else {
            fill.color = 0xFF0A0610.toInt()
            c.drawOval(ix - ir * 0.45f, iy - ir * 0.55f, ix + ir * 0.45f, iy + ir * 0.55f, fill)
        }
        // The lid's shadow over the top of the eye.
        fill.color = 0x33201030
        c.drawRect(cx - w, ey - h, cx + w, ey - h * 0.55f, fill)
        c.restore()
        // Highlights: a big one at the top left, a small one at the bottom right.
        dot(ix - ir * 0.38f, iy - ir * 0.5f, ir * 0.36f, 0xFFFFFFFF.toInt())
        dot(ix + ir * 0.4f, iy + ir * 0.45f, ir * 0.16f, 0xDDFFFFFF.toInt())
        // The magic in the eyes while casting.
        if (r.pose == WizardPose.CAST) glow(ix, iy, ew * 2f, r.glow, 0.45f * r.k)
        // Upper lid line, thicker at the outer corner, with a lash flick.
        val lid = path().apply {
            if (eyes == Eyes.ALMOND) {
                moveTo(cx - w * 1.05f, ey + h * 0.1f)
                cubicTo(cx - w * 0.6f, ey - h * 1.1f, cx + w * 0.7f, ey - h * 1.15f, cx + w * 1.05f, ey - h * 0.15f)
            } else {
                moveTo(cx - w * 1.05f, ey - h * 0.15f)
                cubicTo(cx - w * 0.7f, ey - h * 1.15f, cx + w * 0.7f, ey - h * 1.15f, cx + w * 1.05f, ey - h * 0.15f)
            }
        }
        ink(lid, inkC, 2.1f)
        val ox = cx + side * w * 1.02f
        if (lashes) {
            inkLine(ox, ey - h * 0.25f, ox + side * w * 0.45f, ey - h * 0.75f, inkC, 1.5f)
            inkLine(ox - side * w * 0.2f, ey - h * 0.6f, ox + side * w * 0.2f, ey - h * 1.15f, inkC, 1.3f)
        } else inkLine(ox, ey - h * 0.25f, ox + side * w * 0.3f, ey - h * 0.5f, inkC, 1.5f)
        // A soft lower line.
        val low = path().apply { moveTo(cx - w * 0.6f, ey + h * 0.95f); quadTo(cx, ey + h * 1.1f, cx + w * 0.6f, ey + h * 0.95f) }
        ink(low, alpha(inkC, 0.35f), 1f)
    }

    private fun mouth(r: Rig, x: Float, y: Float, mw: Float, inkC: Int) {
        val k = r.k
        when (r.mood) {
            Mood.CALM -> {
                val pp = path().apply { moveTo(x - mw, y - mw * 0.2f); quadTo(x, y + mw * 0.65f, x + mw, y - mw * 0.2f) }
                ink(pp, inkC, 1.6f)
            }
            Mood.FOCUS -> {
                val o = 0.55f + 0.45f * k
                part(oval(x, y + mw * 0.1f, mw * 0.55f, mw * 0.5f * o), 0xFF6A1A2A.toInt(), ow = 1.1f, gloss = 0f, rim = 0f)
            }
            Mood.OUCH -> part(oval(x, y + mw * 0.2f, mw * 0.65f, mw * (0.45f + 0.45f * k)), 0xFF6A1A2A.toInt(), ow = 1.1f, gloss = 0f, rim = 0f)
            Mood.JOY -> {
                val pp = path().apply {
                    moveTo(x - mw * 1.15f, y - mw * 0.3f)
                    quadTo(x, y - mw * 0.05f, x + mw * 1.15f, y - mw * 0.3f)
                    cubicTo(x + mw * 0.9f, y + mw * 1.3f, x - mw * 0.9f, y + mw * 1.3f, x - mw * 1.15f, y - mw * 0.3f)
                    close()
                }
                part(pp, 0xFF8A2030.toInt(), ow = 1.1f, gloss = 0f, rim = 0f)
                // The tongue.
                c.save(); c.clipPath(pp); dot(x, y + mw * 0.95f, mw * 0.6f, 0xFFFF7A8A.toInt()); c.restore()
            }
            Mood.SAD -> {
                val pp = path().apply { moveTo(x - mw, y + mw * 0.45f); quadTo(x, y - mw * 0.45f, x + mw, y + mw * 0.45f) }
                ink(pp, inkC, 1.6f)
            }
        }
    }

    // ---------------------------------------------------------------- effects

    /** The free hand's spell while casting, in the hero's own style. */
    private fun castFx(style: CastStyle, r: Rig) {
        if (r.pose != WizardPose.CAST) return
        val k = r.k
        val x = r.handLx; val y = r.handLy + r.rootY
        val t = r.t
        val g = r.glow
        glow(x, y, 26f * (0.6f + k), g, 0.35f + 0.45f * k)
        when (style) {
            CastStyle.SPARKS -> for (i in 0 until 5) {
                val a = t * 5f + i * 1.26f
                spark(x + cos(a) * 12f, y + sin(a) * 12f, 2.6f * k, g, 0.9f * k)
            }
            CastStyle.RUNES -> {
                addLine.color = alpha(g, 0.85f * k); addLine.strokeWidth = 1.4f
                c.drawCircle(x, y, 13f * k, addLine)
                for (i in 0 until 6) {
                    val a = -t * 2f + i * 1.047f
                    val px = x + cos(a) * 13f * k; val py = y + sin(a) * 13f * k
                    c.drawLine(px - 2f, py - 2f, px + 2f, py + 2f, addLine); c.drawLine(px + 2f, py - 2f, px, py + 2.5f, addLine)
                }
            }
            CastStyle.FLAME -> for (i in 0 until 4) {
                val ph = (t * 2.2f + i * 0.25f) % 1f
                part(lock(x + sin(i * 2.1f) * 4f, y + 2f, x + sin(t * 9f + i) * 3f, y - 12f - 14f * ph * k, 7f * (1f - ph * 0.6f), 3f), mix(g, 0xFFFFF0A0.toInt(), 0.4f), ow = 0f, gloss = 0f, rim = 0f)
            }
            CastStyle.FROST -> for (i in 0 until 6) {
                val a = t * 1.5f + i * 1.047f
                val px = x + cos(a) * 14f * k; val py = y + sin(a) * 14f * k
                addLine.color = alpha(0xFFE8FAFF.toInt(), 0.9f * k); addLine.strokeWidth = 1.2f
                for (j in 0 until 3) { val b = j * 1.047f; c.drawLine(px - cos(b) * 3f, py - sin(b) * 3f, px + cos(b) * 3f, py + sin(b) * 3f, addLine) }
            }
            CastStyle.STARS -> for (i in 0 until 5) {
                val ph = (t * 1.4f + i / 5f) % 1f
                star(x + cos(i * 1.26f + t) * 14f * ph, y + sin(i * 1.26f + t) * 14f * ph - 6f * ph, 3.2f * k * (1f - ph * 0.5f), mix(g, 0xFFFFF4C0.toInt(), 0.5f), 1f - ph)
            }
            CastStyle.PETALS -> for (i in 0 until 6) {
                val a = t * 2.4f + i * 1.047f
                val px = x + cos(a) * 13f * k; val py = y + sin(a) * 9f * k
                c.save(); c.rotate(a * 57f, px, py)
                part(oval(px, py, 3.4f, 1.8f), mix(g, 0xFFFFC0E0.toInt(), 0.5f), ow = 0.6f, gloss = 0f, rim = 0f)
                c.restore()
            }
            CastStyle.LIGHTNING -> {
                addLine.color = alpha(0xFFFFFFFF.toInt(), 0.9f * k); addLine.strokeWidth = 1.6f
                for (i in 0 until 3) {
                    val a = t * 7f + i * 2.1f
                    var px = x; var py = y
                    repeat(3) { j ->
                        val nx = x + cos(a) * (6f + j * 5f) + sin(t * 40f + j + i) * 2.5f
                        val ny = y + sin(a) * (6f + j * 5f)
                        c.drawLine(px, py, nx, ny, addLine); px = nx; py = ny
                    }
                }
            }
            CastStyle.VOID -> {
                part(oval(x, y, 7f * k, 7f * k), 0xFF0A0614.toInt(), ow = 0f, gloss = 0f, rim = 0f)
                addLine.color = alpha(g, 0.8f * k); addLine.strokeWidth = 1.4f
                for (i in 0 until 3) c.drawArc(x - 12f * k, y - 12f * k, x + 12f * k, y + 12f * k, t * 200f + i * 120f, 70f, false, addLine)
            }
            CastStyle.GEARS -> {
                gear(x, y, 9f * k, t * 3f, mix(g, 0xFFFFFFFF.toInt(), 0.3f))
                gear(x + 9f * k, y - 8f * k, 5f * k, -t * 5f, g)
            }
            CastStyle.LIGHT -> for (i in 0 until 8) {
                val a = i * 0.785f + t
                addLine.color = alpha(0xFFFFF6D0.toInt(), 0.7f * k); addLine.strokeWidth = 1.5f
                c.drawLine(x + cos(a) * 6f, y + sin(a) * 6f, x + cos(a) * (14f + 4f * sin(t * 8f + i)) * k, y + sin(a) * (14f + 4f * sin(t * 8f + i)) * k, addLine)
            }
            CastStyle.BUBBLES -> for (i in 0 until 5) {
                val ph = (t * 0.9f + i / 5f) % 1f
                val px = x + sin(i * 2.3f + t * 2f) * 8f; val py = y - ph * 22f
                addLine.color = alpha(mix(g, 0xFFFFFFFF.toInt(), 0.4f), 0.8f * (1f - ph) * k); addLine.strokeWidth = 1f
                c.drawCircle(px, py, 2.5f + 2.5f * ph, addLine)
                dot(px - 1f, py - 1.2f, 0.7f, alpha(0xFFFFFFFF.toInt(), 0.8f * (1f - ph)))
            }
            CastStyle.SAND -> for (i in 0 until 10) {
                val a = t * 4f + i * 0.628f
                val rr = 6f + (i % 3) * 4f
                dot(x + cos(a) * rr * k, y + sin(a) * rr * 0.6f * k, 1.2f, alpha(mix(g, 0xFFE8C880.toInt(), 0.5f), 0.9f * k))
            }
        }
    }

    /** Legendary heroes trail gold motes; mythic ones shift through the rainbow. */
    private fun rarityFx(rar: Rarity, r: Rig, front: Boolean) {
        if (rar < Rarity.LEGENDARY) return
        for (i in 0 until 5) {
            val a = r.t * 0.8f + i * 1.2566f
            if ((sin(a) > 0f) != front) continue
            val x = cos(a) * 56f
            val y = r.rootY + 6f + sin(a) * 14f + sin(r.t * 2f + i) * 5f
            val col = if (rar == Rarity.MYTHIC) SpellColors.hsv((r.t * 70f + i * 72f) % 360f, 0.65f, 1f) else Rarity.LEGENDARY.color
            spark(x, y, 3f, col, if (front) 0.75f else 0.4f)
        }
    }

    // ---------------------------------------------------------------- little shapes

    fun star(x: Float, y: Float, rr: Float, color: Int, a: Float) {
        val p = path()
        for (i in 0 until 10) {
            val ang = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
            val d = if (i % 2 == 0) rr else rr * 0.45f
            if (i == 0) p.moveTo(x + cos(ang) * d, y + sin(ang) * d) else p.lineTo(x + cos(ang) * d, y + sin(ang) * d)
        }
        p.close()
        fill.color = alpha(color, a)
        c.drawPath(p, fill)
        glow(x, y, rr * 2.2f, color, a * 0.5f)
    }

    fun gear(x: Float, y: Float, rr: Float, ang: Float, color: Int) {
        val p = path()
        val n = 8
        for (i in 0 until n * 2) {
            val a = ang + i * PI.toFloat() / n
            val d = if (i % 2 == 0) rr else rr * 0.78f
            val a2 = a + PI.toFloat() / n
            if (i == 0) p.moveTo(x + cos(a) * d, y + sin(a) * d) else p.lineTo(x + cos(a) * d, y + sin(a) * d)
            p.lineTo(x + cos(a2) * d, y + sin(a2) * d)
        }
        p.close()
        p.addCircle(x, y, rr * 0.35f, Path.Direction.CCW)
        part(p, color, ow = 1f, gloss = 0.2f, rim = 0.4f)
    }

    /** The hero's own spell trail when the player wears none. */
    fun trailOf(gear: Gear) = if (gear.trail != com.spellcast.duel.game.Trail.NONE || gear.hero == Hero.CLASSIC) gear.trail else gear.hero.trail

    /** Whether a hat or a staff is drawn on this hero's body. */
    fun shows(gear: Gear, slot: GearSlot) = gear.hero.wears(slot, if (slot == GearSlot.HAT) gear.hat else null) &&
        when (slot) {
            GearSlot.HAT -> gear.hat != com.spellcast.duel.game.Hat.CLASSIC
            GearSlot.STAFF -> gear.staff != com.spellcast.duel.game.Staff.CLASSIC
            else -> true
        }
}
