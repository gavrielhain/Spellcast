package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.RobeStyle
import com.spellcast.duel.game.Staff
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What a wizard's body is doing. */
enum class WizardPose { IDLE, CAST, HIT, VICTORY, DEFEAT }

/**
 * A wizard's own features under the gear: skin, hair and beard. The player keeps [PLAYER]; AI
 * wizards pick theirs from a seed (their name) so that opponents look different from each other.
 */
data class WizardLook(val skin: Int, val hair: Int, val hairStyle: Int, val beard: Int) {
    companion object {
        private val SKINS = intArrayOf(
            0xFFF3D2B5.toInt(), 0xFFE9C29C.toInt(), 0xFFD9A57A.toInt(), 0xFFC68B5E.toInt(),
            0xFF9C6644.toInt(), 0xFF6E4630.toInt(), 0xFFF0C8A8.toInt(),
        )
        private val HAIRS = intArrayOf(
            0xFF2A1A10.toInt(), 0xFF5A3A1E.toInt(), 0xFFC8A060.toInt(), 0xFFB04A20.toInt(),
            0xFFDADAE4.toInt(), 0xFF141018.toInt(), 0xFF8A6A50.toInt(),
        )
        private val BEARDS = intArrayOf(0, 0, 0, 0, 1, 2)

        val PLAYER = WizardLook(0xFFE9C29C.toInt(), 0xFF4A2E1A.toInt(), 0, 0)

        fun of(seed: Int): WizardLook {
            val r = java.util.Random(seed.toLong() * 7919L + 13L)
            return WizardLook(SKINS[r.nextInt(SKINS.size)], HAIRS[r.nextInt(HAIRS.size)], r.nextInt(3), BEARDS[r.nextInt(BEARDS.size)])
        }
    }
}

/**
 * The full-body procedural wizard: boots, robe and cape, two arms with hands (one on the staff),
 * a face with eyes, brows, mouth, hair and sometimes a beard, the hat on top. Gear is layered on the
 * body by [GearArt]. The body moves with a [WizardPose]: breathing at rest, leaning into a cast
 * with the free hand raised, recoiling from a hit, jumping with joy, slumping in defeat.
 */
object WizardArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val add = FxAssets.additive()
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    /** The contact-shadow paint (shared with [HeroArt]). */
    internal val shadowPaint get() = shadow
    private val path = Path()
    private val rect = RectF()

    // The pose of the wizard being drawn (the hats redraw the face through [face]).
    private var curPose = WizardPose.IDLE
    private var curK = 0f
    private var curLook = WizardLook.PLAYER
    private var curTime = 0f

    /**
     * [s] = scale in px (roughly density). The figure is about 180*s tall around (cx, cy).
     * Without a [pose], one follows from [hitFlash] and [casting]; [poseT] 0..1 is how far into
     * a victory or defeat the wizard is.
     */
    fun draw(
        canvas: Canvas, cx: Float, cy0: Float, s: Float, robe: Int, glow: Int, time: Float, hitFlash: Float, casting: Float,
        gear: Gear = Gear.DEFAULT, pose: WizardPose? = null, poseT: Float = 1f, look: WizardLook = WizardLook.PLAYER,
    ) {
        if (gear.hero != com.spellcast.duel.game.Hero.CLASSIC) {
            HeroArt.draw(canvas, cx, cy0, s, glow, time, hitFlash, casting, gear, pose, poseT)
            return
        }
        val p = pose ?: when {
            hitFlash > 0.05f -> WizardPose.HIT
            casting > 0f -> WizardPose.CAST
            else -> WizardPose.IDLE
        }
        val k = when {
            pose != null -> poseT.coerceIn(0f, 1f)
            p == WizardPose.HIT -> hitFlash.coerceIn(0f, 1f)
            p == WizardPose.CAST -> casting.coerceIn(0f, 1f)
            else -> 1f
        }
        curPose = p; curK = k; curLook = look; curTime = time

        val bob = if (p == WizardPose.DEFEAT) sin(time * 2.1f) * (1f - k) else sin(time * 2.1f)
        val win = p == WizardPose.VICTORY
        val jump = if (!win) 0f
            else (if (CosmeticArt.victoryBounces(gear.victory)) abs(sin(time * 4.2f)) * 12f * s * k else 0f) +
                CosmeticArt.victoryLift(gear.victory, s, time, k)
        val cy = cy0 + bob * 4f * s - jump
        // A soft contact shadow on the floor: it shrinks as the wizard floats or jumps up.
        shadow.color = ParticleSystem.withAlpha(0xFF000000.toInt(), 0.42f - bob * 0.06f - jump / (100f * s))
        val sw = (54f - bob * 4f) * s - jump * 0.8f
        rect.set(cx - sw, cy0 + 50f * s, cx + sw, cy0 + 64f * s)
        canvas.drawBitmap(FxAssets.glow, null, rect, shadow)
        // Aura, and a full matching set's own aura behind it.
        gear.fullSet?.let { GearArt.setAura(canvas, it, cx, cy, cy0, s, time) }
        glowSprite(canvas, cx, cy, 110f * s, glow, 0.16f + 0.08f * sin(time * 3f) + casting * 0.2f)
        GearArt.legendary(canvas, gear, cx, cy, s, glow, time, front = false)
        CosmeticArt.aura(canvas, gear.aura, cx, cy, s, time, front = false)
        if (win) CosmeticArt.victory(canvas, gear.victory, cx, cy, s, time, k, front = false)

        // Body language, around the feet.
        val fy = cy + 76f * s
        canvas.save()
        when (p) {
            WizardPose.IDLE -> {
                val br = sin(time * 2.6f)
                canvas.scale(1f - 0.008f * br, 1f + 0.014f * br, cx, fy)
            }
            WizardPose.CAST -> {
                // Anticipation: a quick crouch as the spell begins, then the rise into the cast.
                val crouch = if (k < 0.25f) sin(k / 0.25f * Math.PI.toFloat()) else 0f
                canvas.scale(1f + 0.05f * k + 0.035f * crouch, 1f + 0.05f * k - 0.06f * crouch, cx, fy)
                canvas.rotate(-3f * k + 2f * crouch, cx, fy)
            }
            WizardPose.HIT -> {
                canvas.rotate(7f * k + sin(time * 38f) * 2.5f * k, cx, fy)
                canvas.scale(1f + 0.05f * k, 1f - 0.05f * k, cx, fy)
            }
            WizardPose.VICTORY -> {
                if (CosmeticArt.victoryBounces(gear.victory)) canvas.scale(1f - 0.02f * k * abs(cos(time * 4.2f)), 1f + 0.03f * k * abs(cos(time * 4.2f)), cx, fy)
                val spin = CosmeticArt.victorySpin(gear.victory, time, k)
                if (spin != 1f) canvas.scale(spin, 1f, cx, fy)
            }
            WizardPose.DEFEAT -> {
                canvas.rotate(-12f * k, cx, fy)
                canvas.scale(1f + 0.04f * k, 1f - 0.16f * k, cx, fy)
            }
        }

        if (gear.robe != RobeStyle.SHORT) boots(canvas, cx, cy, s, p, k)
        // Cape, robe body and belt.
        GearArt.back(canvas, gear.robe, cx, cy, s, robe, glow, time)
        GearArt.robe(canvas, gear.robe, cx, cy, s, robe, glow, time)

        // The staff arm: the hand rises with the staff while casting or cheering.
        val wand = gear.staff == Staff.WAND || gear.staff == Staff.GLASS
        val gx = cx + (if (wand) 47f else 54f) * s
        val lift = when (p) {
            WizardPose.CAST -> 12f * s * k
            WizardPose.VICTORY -> (14f + 6f * abs(sin(time * 4.2f))) * s * k
            else -> 0f
        }
        val gy = cy + (if (wand) 16f else 14f) * s - lift
        val dropped = p == WizardPose.DEFEAT && k > 0.4f
        val sleeve = GearArt.sleeve(gear.robe, robe)
        if (dropped) arm(canvas, cx + 15f * s, cy - 12f * s, cx + 30f * s, cy + 30f * s, s, sleeve, bendOut = 1f)
        else arm(canvas, cx + 15f * s, cy - 12f * s, gx, gy, s, sleeve, bendOut = 1f)

        // The free arm.
        val (hx, hy) = freeHand(p, k, cx, cy, s, time)
        arm(canvas, cx - 15f * s, cy - 12f * s, hx, hy, s, sleeve, bendOut = -1f)

        // Head: hair behind, the face, then the hat (hoods redraw the face inside themselves).
        face(canvas, cx, cy, s, glow, 0f, 14f)
        GearArt.hat(canvas, gear.hat, cx, cy, s, robe, glow, time)

        canvas.save()
        if (p == WizardPose.DEFEAT) canvas.rotate(38f * k, cx + 52f * s, cy + 82f * s) else canvas.translate(0f, -lift)
        GearArt.staff(canvas, gear.staff, cx, cy, s, glow, time, casting)
        canvas.restore()
        if (dropped) hand(canvas, cx + 30f * s, cy + 30f * s, s, look.skin) else hand(canvas, gx, gy, s, look.skin, grip = true)
        hand(canvas, hx, hy, s, look.skin)
        // The free hand glows while a spell gathers in it.
        if (p == WizardPose.CAST) {
            glowSprite(canvas, hx, hy, 26f * s * (0.6f + k), glow, 0.35f + 0.45f * k)
            add.color = ParticleSystem.withAlpha(glow, 0.8f * k)
            for (i in 0 until 4) {
                val a = time * 4f + i * 1.57f
                canvas.drawCircle(hx + cos(a) * 11f * s, hy + sin(a) * 11f * s, 1.6f * s, add)
            }
        }

        GearArt.legendary(canvas, gear, cx, cy, s, glow, time, front = true)
        CosmeticArt.aura(canvas, gear.aura, cx, cy, s, time, front = true)

        // Casting lights the robe from the front: the glow color creeps over the chest.
        if (casting > 0f) glowSprite(canvas, cx, cy + 6f * s, 46f * s, glow, casting * 0.28f)
        // Victory sparkles.
        if (p == WizardPose.VICTORY) {
            for (i in 0 until 6) {
                val ph = (time * 0.7f + i / 6f) % 1f
                val x = cx + sin(i * 2.4f + time) * 50f * s
                val y = cy - 40f * s - ph * 70f * s
                glowSprite(canvas, x, y, 8f * s, if (i % 2 == 0) glow else 0xFFFFE08A.toInt(), (1f - ph) * 0.8f * k)
            }
        }
        canvas.restore()
        if (win) CosmeticArt.victory(canvas, gear.victory, cx, cy, s, time, k, front = true)

        if (hitFlash > 0f) glowSprite(canvas, cx, cy + 10f * s, 140f * s, 0xFFFFFFFF.toInt(), hitFlash * 0.8f)
    }

    /** Where the free hand is in each pose. */
    private fun freeHand(p: WizardPose, k: Float, cx: Float, cy: Float, s: Float, time: Float): Pair<Float, Float> {
        val restX = cx - 34f * s
        val restY = cy + 18f * s + sin(time * 1.8f) * 1.5f * s
        val (tx, ty) = when (p) {
            WizardPose.IDLE -> return restX to restY
            WizardPose.CAST -> (cx - 46f * s) to (cy - 30f * s + sin(time * 9f) * 1.5f * s)
            WizardPose.HIT -> (cx - 50f * s) to (cy - 12f * s)
            WizardPose.VICTORY -> (cx - 34f * s) to (cy - 62f * s + abs(sin(time * 4.2f)) * 4f * s)
            WizardPose.DEFEAT -> (cx - 28f * s) to (cy + 34f * s)
        }
        return (restX + (tx - restX) * k) to (restY + (ty - restY) * k)
    }

    /** A sleeve from the shoulder to the wrist, bent at the elbow, with a cuff. */
    private fun arm(c: Canvas, sx: Float, sy: Float, hx: Float, hy: Float, s: Float, robe: Int, bendOut: Float) {
        val mx = (sx + hx) / 2f + bendOut * 9f * s
        val my = (sy + hy) / 2f + 6f * s
        path.rewind()
        path.moveTo(sx, sy)
        path.quadTo(mx, my, hx, hy)
        stroke.color = darken(robe, 0.22f)
        stroke.strokeWidth = 12f * s
        c.drawPath(path, stroke)
        stroke.color = darken(robe, 0.05f)
        stroke.strokeWidth = 8f * s
        c.drawPath(path, stroke)
        // Cuff: a short wider band just before the hand.
        val dx = hx - mx
        val dy = hy - my
        val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
        stroke.color = lighten(robe, 0.25f)
        stroke.strokeWidth = 13f * s
        c.drawLine(hx - dx / len * 6f * s, hy - dy / len * 6f * s, hx - dx / len * 3f * s, hy - dy / len * 3f * s, stroke)
    }

    private fun hand(c: Canvas, x: Float, y: Float, s: Float, skin: Int, grip: Boolean = false) {
        paint.color = darken(skin, 0.25f)
        c.drawCircle(x, y, 5.6f * s, paint)
        paint.color = skin
        c.drawCircle(x, y - 0.4f * s, 4.8f * s, paint)
        if (grip) {
            // Knuckles wrapped around the shaft.
            stroke.color = darken(skin, 0.3f)
            stroke.strokeWidth = 1f * s
            for (i in -1..1) c.drawLine(x - 3f * s, y + i * 2.2f * s, x + 1f * s, y + i * 2.2f * s, stroke)
        }
    }

    private fun boots(c: Canvas, cx: Float, cy: Float, s: Float, p: WizardPose, k: Float) {
        // The front foot steps out a little while casting.
        val step = if (p == WizardPose.CAST) 4f * s * k else 0f
        for (side in intArrayOf(-1, 1)) {
            val x0 = cx + side * 15f * s + (if (side < 0) -step else 0f)
            paint.color = 0xFF24160E.toInt()
            rect.set(x0 - 10f * s, cy + 68f * s, x0 + 10f * s, cy + 84f * s)
            c.drawRoundRect(rect, 5f * s, 5f * s, paint)
            // A pointed toe.
            path.rewind()
            path.moveTo(x0 + side * 6f * s, cy + 76f * s)
            path.quadTo(x0 + side * 18f * s, cy + 78f * s, x0 + side * 17f * s, cy + 72f * s)
            path.lineTo(x0 + side * 8f * s, cy + 84f * s)
            path.close()
            c.drawPath(path, paint)
            paint.color = 0xFF4A3020.toInt()
            rect.set(x0 - 8f * s, cy + 77f * s, x0 + 4f * s, cy + 79f * s)
            c.drawRoundRect(rect, 2f * s, 2f * s, paint)
        }
    }

    /**
     * The face, at the head (cx, cy - 26). [shade] darkens it inside a hood. Used by [GearArt] to draw
     * it again inside hoods and headdresses.
     */
    fun face(c: Canvas, cx: Float, cy: Float, s: Float, glow: Int, shade: Float, r: Float = 14f) {
        val look = curLook
        val p = curPose
        val k = curK
        val time = curTime
        val fx = cx
        val fy = cy - 26f * s
        val rr = r * s

        // Hair behind and at the sides of the face.
        paint.color = look.hair
        when (look.hairStyle) {
            0 -> {
                c.drawCircle(fx - rr * 0.92f, fy + 1f * s, rr * 0.48f, paint)
                c.drawCircle(fx + rr * 0.92f, fy + 1f * s, rr * 0.48f, paint)
            }
            1 -> {
                rect.set(fx - rr * 1.22f, fy - rr * 0.6f, fx + rr * 1.22f, fy + rr * 1.55f)
                c.drawRoundRect(rect, rr * 0.7f, rr * 0.7f, paint)
            }
            else -> for (i in 0 until 7) {
                val a = 2.3f + i * 0.31f
                c.drawCircle(fx - cos(a) * rr * 1.02f * (if (i % 2 == 0) 1f else -1f), fy + sin(a) * rr * 0.4f, rr * 0.36f, paint)
            }
        }

        // Skin, lit from the upper left.
        paint.shader = RadialGradient(fx - rr * 0.3f, fy - rr * 0.35f, rr * 1.4f, lighten(look.skin, 0.12f), darken(look.skin, 0.18f), Shader.TileMode.CLAMP)
        rect.set(fx - rr * 0.9f, fy - rr, fx + rr * 0.9f, fy + rr * 1.02f)
        c.drawOval(rect, paint)
        paint.shader = null
        // Ears.
        paint.color = darken(look.skin, 0.08f)
        c.drawCircle(fx - rr * 0.9f, fy + 1f * s, 2.6f * s, paint)
        c.drawCircle(fx + rr * 0.9f, fy + 1f * s, 2.6f * s, paint)
        // A fringe under the hat.
        paint.color = look.hair
        path.rewind()
        path.moveTo(fx - rr * 0.92f, fy - rr * 0.25f)
        path.quadTo(fx - rr * 0.6f, fy - rr * 1.15f, fx + rr * 0.1f, fy - rr * 1.02f)
        path.quadTo(fx + rr * 0.75f, fy - rr * 1.05f, fx + rr * 0.92f, fy - rr * 0.3f)
        path.quadTo(fx + rr * 0.4f, fy - rr * 0.62f, fx + rr * 0.05f, fy - rr * 0.5f)
        path.quadTo(fx - rr * 0.45f, fy - rr * 0.7f, fx - rr * 0.92f, fy - rr * 0.25f)
        path.close()
        c.drawPath(path, paint)
        // Cheeks.
        val blush = if (p == WizardPose.VICTORY) 0.45f * k else 0.18f
        glowSprite(c, fx - rr * 0.5f, fy + rr * 0.35f, 5f * s, 0xFFFF6A6A.toInt(), blush)
        glowSprite(c, fx + rr * 0.5f, fy + rr * 0.35f, 5f * s, 0xFFFF6A6A.toInt(), blush)

        // Eyes.
        val ex = 5.4f * s
        val ey = fy - 1.5f * s
        val blink = p == WizardPose.IDLE && (time % 3.7f) < 0.13f
        stroke.color = 0xFF2A1A14.toInt()
        stroke.strokeWidth = 1.5f * s
        when {
            p == WizardPose.HIT && k > 0.3f -> for (side in intArrayOf(-1, 1)) {
                // Squeezed shut: > <
                val x = fx + side * ex
                c.drawLine(x - side * 2.6f * s, ey - 2.2f * s, x + side * 1.8f * s, ey, stroke)
                c.drawLine(x + side * 1.8f * s, ey, x - side * 2.6f * s, ey + 2.2f * s, stroke)
            }
            p == WizardPose.VICTORY && k > 0.3f -> for (side in intArrayOf(-1, 1)) {
                rect.set(fx + side * ex - 3f * s, ey - 1.5f * s, fx + side * ex + 3f * s, ey + 3.5f * s)
                c.drawArc(rect, 200f, 140f, false, stroke)
            }
            (p == WizardPose.DEFEAT && k > 0.3f) || blink -> for (side in intArrayOf(-1, 1)) {
                rect.set(fx + side * ex - 3f * s, ey - 3f * s, fx + side * ex + 3f * s, ey + 1.5f * s)
                c.drawArc(rect, 20f, 140f, false, stroke)
            }
            else -> for (side in intArrayOf(-1, 1)) {
                val x = fx + side * ex
                // The magic in a wizard's eyes: a soft glow of their color.
                glowSprite(c, x, ey, 7f * s, glow, if (p == WizardPose.CAST) 0.35f + 0.5f * k else 0.3f)
                paint.color = 0xFFFAF6F0.toInt()
                rect.set(x - 3.2f * s, ey - 2.8f * s, x + 3.2f * s, ey + 2.8f * s)
                c.drawOval(rect, paint)
                paint.color = lerp(glow, 0xFF203040.toInt(), 0.25f)
                c.drawCircle(x + 0.3f * s, ey + 0.2f * s, 2.1f * s, paint)
                paint.color = 0xFF0A0610.toInt()
                c.drawCircle(x + 0.3f * s, ey + 0.2f * s, 1f * s, paint)
                paint.color = 0xFFFFFFFF.toInt()
                c.drawCircle(x - 0.5f * s, ey - 0.8f * s, 0.6f * s, paint)
            }
        }
        // Brows.
        stroke.color = darken(look.hair, 0.1f)
        stroke.strokeWidth = 1.7f * s
        val (outer, inner) = when (p) {
            WizardPose.CAST -> -7.5f to (-5f + 1.5f * k)
            WizardPose.HIT, WizardPose.DEFEAT -> -6.5f to (-6.5f - 2.5f * k)
            WizardPose.VICTORY -> -8.5f to -8.5f
            else -> -6.8f to -6.8f
        }
        for (side in intArrayOf(-1, 1)) {
            c.drawLine(fx + side * 8.6f * s, ey + outer * s * 0.85f, fx + side * 2.6f * s, ey + inner * s * 0.85f, stroke)
        }
        // Nose.
        paint.color = darken(look.skin, 0.2f)
        c.drawCircle(fx, fy + 3.4f * s, 1.3f * s, paint)

        // Beard (under the mouth, so a moustache line still shows the mouth).
        if (look.beard > 0) {
            paint.color = look.hair
            val len = if (look.beard == 1) 0.95f else 2.1f
            path.rewind()
            path.moveTo(fx - rr * 0.86f, fy + rr * 0.1f)
            path.quadTo(fx - rr * 0.8f, fy + rr * (0.7f + len * 0.4f), fx, fy + rr * (0.9f + len * 0.6f))
            path.quadTo(fx + rr * 0.8f, fy + rr * (0.7f + len * 0.4f), fx + rr * 0.86f, fy + rr * 0.1f)
            path.quadTo(fx, fy + rr * 0.45f, fx - rr * 0.86f, fy + rr * 0.1f)
            path.close()
            c.drawPath(path, paint)
        }

        // Mouth.
        val my = fy + 7.2f * s
        paint.color = 0xFF4A1A1A.toInt()
        stroke.color = 0xFF4A1A1A.toInt()
        stroke.strokeWidth = 1.4f * s
        when (p) {
            WizardPose.IDLE -> {
                rect.set(fx - 3.2f * s, my - 2.4f * s, fx + 3.2f * s, my + 1.2f * s)
                c.drawArc(rect, 20f, 140f, false, stroke)
            }
            WizardPose.CAST -> {
                rect.set(fx - 2.2f * s, my - 1.2f * s - 1.2f * s * k, fx + 2.2f * s, my + 1.2f * s + 1.2f * s * k)
                c.drawOval(rect, paint)
            }
            WizardPose.HIT -> {
                rect.set(fx - 2.8f * s, my - 1.5f * s - 1.4f * s * k, fx + 2.8f * s, my + 1.5f * s + 1.4f * s * k)
                c.drawOval(rect, paint)
            }
            WizardPose.VICTORY -> {
                rect.set(fx - 4.6f * s, my - 3.4f * s, fx + 4.6f * s, my + 3.4f * s)
                c.drawArc(rect, 0f, 180f, true, paint)
            }
            WizardPose.DEFEAT -> {
                rect.set(fx - 3.4f * s, my, fx + 3.4f * s, my + 3.6f * s)
                c.drawArc(rect, 200f, 140f, false, stroke)
            }
        }

        // Under the brim the top of the face is in shadow; inside a hood all of it is.
        paint.shader = android.graphics.LinearGradient(
            0f, fy - rr, 0f, fy - rr * 0.15f,
            ParticleSystem.withAlpha(0xFF000000.toInt(), 0.42f), 0, Shader.TileMode.CLAMP,
        )
        rect.set(fx - rr, fy - rr, fx + rr, fy + rr * 1.05f)
        c.drawOval(rect, paint)
        paint.shader = null
        if (shade > 0f) {
            paint.color = ParticleSystem.withAlpha(0xFF0A0610.toInt(), shade)
            c.drawOval(rect, paint)
        }
    }

    fun glowSprite(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, alpha: Float) {
        add.color = ParticleSystem.withAlpha(color, alpha.coerceIn(0f, 1f))
        rect.set(x - r, y - r, x + r, y + r)
        canvas.drawBitmap(FxAssets.glow, null, rect, add)
    }

    fun lighten(c: Int, t: Float) = ParticleSystem.lerpColor(c, 0xFFFFFFFF.toInt(), t)
    fun darken(c: Int, t: Float) = ParticleSystem.lerpColor(c, 0xFF000000.toInt(), t)
    private fun lerp(a: Int, b: Int, t: Float) = ParticleSystem.lerpColor(a, b, t)
}
