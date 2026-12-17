package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.game.Boss
import kotlin.math.cos
import kotlin.math.sin

/** Procedural portraits of chapter 12, the Cursed Circus: stripes, spotlights, greasepaint. */
object CircusBossArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()
    private val rect = RectF()

    const val RED = 0xFFE8283C.toInt()
    const val CREAM = 0xFFFFF0D8.toInt()
    const val GOLD = 0xFFFFC84A.toInt()
    private const val SKIN = 0xFFF0C8A0.toInt()

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) = WizardArt.glowSprite(c, x, y, r, color, a)
    private fun ch(p: BossPose) = if (p.charging) p.charge else 0f
    private fun bob(time: Float, s: Float) = sin(time * 2.1f) * 4f * s
    private fun a(c: Int, k: Float) = ParticleSystem.withAlpha(c, k.coerceIn(0f, 1f))

    fun draw(c: Canvas, boss: Boss, cx: Float, cy: Float, s: Float, time: Float, hit: Float, casting: Float, pose: BossPose): Boolean {
        when (boss) {
            Boss.TIGHTROPE_WALKER -> tightrope(c, cx, cy, s, time, casting)
            Boss.FIRE_EATER -> fireEater(c, cx, cy, s, time, casting, pose)
            Boss.BALLOON_CLOWN -> clown(c, cx, cy, s, time, casting)
            Boss.STRONGMAN -> strongman(c, cx, cy, s, time, casting, pose)
            Boss.KNIFE_THROWER -> knifeThrower(c, cx, cy, s, time, casting)
            Boss.RINGMASTER -> ringmaster(c, cx, cy, s, time, casting, pose)
            Boss.MEGA_CIRCUS -> {
                val ms = s * MegaBossArt.SCALE
                val y = cy + MegaBossArt.DROP * s + 12f * ms + sin(time * 1.1f) * 3f * ms
                bigTop(c, cx, y, ms, time, casting, ch(pose))
                if (pose.enraged) glow(c, cx, y, 170f * ms, 0xFFFF2A2A.toInt(), 0.18f + 0.1f * sin(time * 9f))
                if (hit > 0f) glow(c, cx, y, 170f * ms, 0xFFFFFFFF.toInt(), hit * 0.8f)
                return true
            }
            else -> return false
        }
        if (hit > 0f) glow(c, cx, cy + 10f * s, 150f * s, 0xFFFFFFFF.toInt(), hit * 0.8f)
        return true
    }

    /** How wide a portrait is, relative to a wizard. */
    fun widthFactor(boss: Boss): Float? = when (boss) {
        Boss.TIGHTROPE_WALKER -> 1.4f
        Boss.STRONGMAN -> 1.35f
        Boss.FIRE_EATER, Boss.BALLOON_CLOWN -> 1.2f
        else -> null
    }

    // ------------------------------------------------------------------
    // Shared pieces
    // ------------------------------------------------------------------

    /** A balloon on a string, [r] wide, its knot at the bottom. */
    fun balloon(c: Canvas, x: Float, y: Float, r: Float, color: Int, sway: Float) {
        stroke.strokeWidth = r * 0.06f
        stroke.color = 0xCCFFFFFF.toInt()
        path.reset()
        path.moveTo(x, y + r * 1.1f)
        path.quadTo(x + sway * r * 0.6f, y + r * 1.8f, x - sway * r * 0.2f, y + r * 2.6f)
        c.drawPath(path, stroke)
        paint.shader = RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 1.4f, WizardArt.lighten(color, 0.45f), color, Shader.TileMode.CLAMP)
        c.drawOval(x - r, y - r * 1.15f, x + r, y + r * 1.05f, paint)
        paint.shader = null
        paint.color = color
        path.reset()
        path.moveTo(x - r * 0.15f, y + r * 1.15f); path.lineTo(x + r * 0.15f, y + r * 1.15f); path.lineTo(x, y + r * 0.95f); path.close()
        c.drawPath(path, paint)
        paint.color = 0x99FFFFFF.toInt()
        c.drawOval(x - r * 0.55f, y - r * 0.75f, x - r * 0.2f, y - r * 0.25f, paint)
    }

    /** A flame licking upwards from ([x], [y]). */
    fun flame(c: Canvas, x: Float, y: Float, h: Float, time: Float) {
        glow(c, x, y - h * 0.4f, h * 1.1f, 0xFFFF8A2A.toInt(), 0.5f)
        for ((i, col) in intArrayOf(0xFFFF4A10.toInt(), 0xFFFFA030.toInt(), 0xFFFFF0A0.toInt()).withIndex()) {
            val k = 1f - i * 0.28f
            val flick = sin(time * 14f + i) * h * 0.08f
            path.reset()
            path.moveTo(x - h * 0.32f * k, y)
            path.quadTo(x - h * 0.4f * k, y - h * 0.5f * k, x + flick, y - h * k)
            path.quadTo(x + h * 0.4f * k, y - h * 0.5f * k, x + h * 0.32f * k, y)
            path.close()
            paint.color = col
            c.drawPath(path, paint)
        }
    }

    private fun dumbbell(c: Canvas, x: Float, y: Float, s: Float, w: Float) {
        stroke.strokeWidth = 7f * s
        stroke.color = 0xFF8A8C94.toInt()
        c.drawLine(x - w, y, x + w, y, stroke)
        for (side in listOf(-1f, 1f)) {
            paint.shader = RadialGradient(x + side * w - 6f * s, y - 8f * s, 30f * s, 0xFF6A6C74.toInt(), 0xFF1A1A20.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(x + side * w, y, 22f * s, paint)
            paint.shader = null
            paint.color = 0xFFE8E8F0.toInt()
            c.drawCircle(x + side * w - 6f * s, y - 7f * s, 4f * s, paint)
        }
    }

    private fun mustache(c: Canvas, x: Float, y: Float, s: Float, color: Int) {
        stroke.strokeWidth = 4f * s
        stroke.color = color
        for (side in listOf(-1f, 1f)) {
            path.reset()
            path.moveTo(x, y)
            path.quadTo(x + side * 10f * s, y + 4f * s, x + side * 16f * s, y - 4f * s)
            c.drawPath(path, stroke)
        }
    }

    // ------------------------------------------------------------------
    // 67. The Tightrope Walker: a slim acrobat with a striped parasol and a long balancing pole.
    // ------------------------------------------------------------------

    private fun tightrope(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val b = Boss.TIGHTROPE_WALKER
        val tilt = sin(time * 1.05f) * 10f
        c.save()
        c.rotate(tilt, cx, cy + 60f * s)
        // The balancing pole across her hands.
        stroke.strokeWidth = 4f * s
        stroke.color = 0xFFD8B070.toInt()
        c.drawLine(cx - 110f * s, cy + 4f * s, cx + 110f * s, cy + 4f * s, stroke)
        paint.color = RED
        c.drawCircle(cx - 110f * s, cy + 4f * s, 6f * s, paint)
        c.drawCircle(cx + 110f * s, cy + 4f * s, 6f * s, paint)
        WizardArt.draw(c, cx, cy, s * 0.95f, b.robe, b.glow, time, 0f, casting)
        // A frilly tutu.
        paint.color = 0xFFFFB8D8.toInt()
        for (i in -3..3) c.drawCircle(cx + i * 9f * s, cy + 22f * s + (i % 2) * 3f * s, 10f * s, paint)
        // The parasol over her head, spinning when she casts.
        val px = cx + 22f * s
        val py = cy - 78f * s
        stroke.strokeWidth = 2.5f * s
        stroke.color = 0xFF3A2A1A.toInt()
        c.drawLine(cx + 10f * s, cy - 8f * s, px, py, stroke)
        val spin = time * (1f + casting * 6f)
        for (i in 0 until 8) {
            val a0 = 180f + i * 22.5f
            // The stripes run round as it spins.
            paint.color = if ((i + (spin * 3f).toInt()) % 2 == 0) RED else CREAM
            rect.set(px - 46f * s, py - 26f * s, px + 46f * s, py + 26f * s)
            c.drawArc(rect, a0, 22.5f, true, paint)
        }
        glow(c, px, py, 30f * s, 0xFFFFD0E8.toInt(), 0.2f + casting * 0.4f)
        c.restore()
    }

    // ------------------------------------------------------------------
    // 68. The Fire Eater: a bald giant with a curled mustache and a torch in each hand.
    // ------------------------------------------------------------------

    private fun fireEater(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s)
        val belly = 0.5f + 0.5f * sin(time * 3f) + ch(pose)
        // Baggy striped trousers.
        for (side in listOf(-1f, 1f)) {
            paint.color = if (side < 0f) RED else 0xFFB01828.toInt()
            c.drawRoundRect(cx + (if (side < 0f) -40f else 4f) * s, y + 20f * s, cx + (if (side < 0f) -4f else 40f) * s, y + 66f * s, 10f * s, 10f * s, paint)
        }
        // The broad bare chest with a sash, glowing from the fire inside.
        paint.shader = RadialGradient(cx - 10f * s, y - 20f * s, 70f * s, 0xFFE8A070.toInt(), 0xFF8A4A2A.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - 46f * s, y - 52f * s, cx + 46f * s, y + 30f * s, paint)
        paint.shader = null
        glow(c, cx, y - 6f * s, 40f * s, 0xFFFF7A2A.toInt(), 0.25f + 0.3f * belly)
        paint.color = GOLD
        c.drawRect(cx - 44f * s, y + 10f * s, cx + 44f * s, y + 22f * s, paint)
        // Arms raising torches.
        for (side in listOf(-1f, 1f)) {
            val hx = cx + side * 62f * s
            val hy = y - 20f * s - (if (side > 0f) casting * 30f * s else 0f)
            stroke.strokeWidth = 14f * s
            stroke.color = 0xFFC88A5A.toInt()
            c.drawLine(cx + side * 38f * s, y - 36f * s, hx, hy, stroke)
            stroke.strokeWidth = 5f * s
            stroke.color = 0xFF5A3A1A.toInt()
            c.drawLine(hx, hy + 10f * s, hx, hy - 30f * s, stroke)
            flame(c, hx, hy - 30f * s, 34f * s, time + side)
        }
        // The head: bald, a curled mustache and a big grin.
        paint.color = 0xFFD89A6A.toInt()
        c.drawCircle(cx, y - 72f * s, 24f * s, paint)
        paint.color = 0xFF1A0A04.toInt()
        c.drawCircle(cx - 8f * s, y - 76f * s, 3f * s, paint)
        c.drawCircle(cx + 8f * s, y - 76f * s, 3f * s, paint)
        mustache(c, cx, y - 64f * s, s, 0xFF2A1408.toInt())
        // Fire leaking from his mouth while he charges.
        if (casting + ch(pose) > 0.2f) flame(c, cx, y - 58f * s, 20f * s * (casting + ch(pose)).coerceAtMost(1f), time)
    }

    // ------------------------------------------------------------------
    // 69. The Balloon Clown: a white face, red nose, wild hair and a fistful of balloons.
    // ------------------------------------------------------------------

    private fun clown(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val y = cy + bob(time, s)
        // A bunch of balloons behind him.
        for (i in 0 until 4) {
            val bx = cx - 50f * s + i * 14f * s
            val by = y - 100f * s - (i % 2) * 18f * s + sin(time * 2f + i) * 4f * s
            balloon(c, bx, by, 14f * s, intArrayOf(RED, 0xFF4AB0FF.toInt(), GOLD, 0xFF7AE05A.toInt())[i], sin(time + i))
        }
        stroke.strokeWidth = 1.5f * s
        stroke.color = 0xCCFFFFFF.toInt()
        // Baggy polka-dot suit.
        paint.color = 0xFF6A3AC8.toInt()
        c.drawOval(cx - 44f * s, y - 30f * s, cx + 44f * s, y + 62f * s, paint)
        paint.color = GOLD
        for (i in 0 until 6) c.drawCircle(cx - 24f * s + (i % 3) * 24f * s, y - 6f * s + (i / 3) * 30f * s, 6f * s, paint)
        // Huge shoes.
        paint.color = RED
        c.drawOval(cx - 54f * s, y + 54f * s, cx - 8f * s, y + 70f * s, paint)
        c.drawOval(cx + 8f * s, y + 54f * s, cx + 54f * s, y + 70f * s, paint)
        // Ruff collar.
        paint.color = CREAM
        for (i in -3..3) c.drawCircle(cx + i * 10f * s, y - 34f * s, 9f * s, paint)
        // The face.
        paint.color = 0xFFFFFFFF.toInt()
        c.drawCircle(cx, y - 62f * s, 26f * s, paint)
        // Wild orange hair.
        paint.color = 0xFFFF7A20.toInt()
        for (side in listOf(-1f, 1f)) for (i in 0 until 3) c.drawCircle(cx + side * (24f + i * 6f) * s, y - 70f * s + i * 8f * s, 11f * s, paint)
        // Eyes with painted diamonds, a red nose and a wide grin.
        for (side in listOf(-1f, 1f)) {
            paint.color = 0xFF4A6AFF.toInt()
            path.reset()
            val ex = cx + side * 10f * s
            path.moveTo(ex, y - 80f * s); path.lineTo(ex + 5f * s, y - 70f * s); path.lineTo(ex, y - 60f * s); path.lineTo(ex - 5f * s, y - 70f * s); path.close()
            c.drawPath(path, paint)
            paint.color = 0xFF1A1A1A.toInt()
            c.drawCircle(ex, y - 70f * s, 3f * s, paint)
        }
        paint.color = RED
        c.drawCircle(cx, y - 58f * s, 7f * s + casting * 2f * s, paint)
        glow(c, cx, y - 58f * s, 16f * s, RED, 0.3f + casting * 0.4f)
        stroke.strokeWidth = 4f * s
        stroke.color = RED
        rect.set(cx - 16f * s, y - 62f * s, cx + 16f * s, y - 40f * s)
        c.drawArc(rect, 20f, 140f, false, stroke)
        // A cream pie in his hand.
        val hx = cx + 52f * s
        val hy = y - 4f * s - casting * 26f * s
        paint.color = 0xFFC89A5A.toInt()
        c.drawOval(hx - 16f * s, hy - 4f * s, hx + 16f * s, hy + 6f * s, paint)
        paint.color = CREAM
        c.drawOval(hx - 14f * s, hy - 12f * s, hx + 14f * s, hy + 2f * s, paint)
        paint.color = RED
        c.drawCircle(hx, hy - 12f * s, 3f * s, paint)
    }

    // ------------------------------------------------------------------
    // 70. The Strongman: a barrel-chested giant in a leopard singlet with a great dumbbell.
    // ------------------------------------------------------------------

    private fun strongman(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + sin(time * 1.8f) * 3f * s
        val lift = ch(pose).coerceIn(0f, 1f)
        val strain = if (lift > 0f) sin(time * 30f) * 2f * s * lift else 0f
        // Legs.
        paint.color = 0xFF2A1A12.toInt()
        c.drawRect(cx - 34f * s, y + 26f * s, cx - 10f * s, y + 66f * s, paint)
        c.drawRect(cx + 10f * s, y + 26f * s, cx + 34f * s, y + 66f * s, paint)
        // The torso in a leopard singlet.
        paint.shader = RadialGradient(cx - 10f * s, y - 20f * s, 70f * s, 0xFFF0C070.toInt(), 0xFFB07A30.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - 50f * s + strain, y - 56f * s, cx + 50f * s + strain, y + 34f * s, paint)
        paint.shader = null
        paint.color = 0xFF3A2010.toInt()
        for (i in 0 until 9) c.drawCircle(cx - 30f * s + (i % 3) * 30f * s + (i / 3 % 2) * 8f * s, y - 30f * s + (i / 3) * 22f * s, 4.5f * s, paint)
        // Arms: up over the head with the dumbbell while lifting, else at the sides.
        val armY = y - 40f * s
        val handY = armY + (30f - 100f * lift) * s - casting * 10f * s
        for (side in listOf(-1f, 1f)) {
            stroke.strokeWidth = 18f * s
            stroke.color = 0xFFD89A6A.toInt()
            c.drawLine(cx + side * 44f * s + strain, armY, cx + side * (60f - 10f * lift) * s + strain, handY, stroke)
            paint.color = 0xFFD89A6A.toInt()
            c.drawCircle(cx + side * 48f * s + strain, armY + 4f * s, 16f * s, paint) // shoulder
        }
        // The head with a curled mustache and slicked hair.
        paint.color = 0xFFD89A6A.toInt()
        c.drawCircle(cx + strain, y - 74f * s, 22f * s, paint)
        paint.color = 0xFF1A0A04.toInt()
        rect.set(cx - 22f * s + strain, y - 98f * s, cx + 22f * s + strain, y - 74f * s)
        c.drawArc(rect, 180f, 180f, true, paint)
        c.drawCircle(cx - 8f * s + strain, y - 76f * s, 2.5f * s, paint)
        c.drawCircle(cx + 8f * s + strain, y - 76f * s, 2.5f * s, paint)
        mustache(c, cx + strain, y - 66f * s, s * 1.2f, 0xFF1A0A04.toInt())
        if (lift > 0.3f) glow(c, cx, y - 74f * s, 30f * s, 0xFFFF5A3A.toInt(), lift * 0.5f)
        dumbbell(c, cx + strain, handY - 4f * s, s, (60f - 10f * lift) * s)
    }

    // ------------------------------------------------------------------
    // 71. The Knife Thrower: a sleek performer with a fan of knives and a ribbon blindfold on her brow.
    // ------------------------------------------------------------------

    private fun knifeThrower(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val b = Boss.KNIFE_THROWER
        val y = cy + bob(time, s)
        // The spinning target wheel behind her.
        val spin = time * 30f
        c.save()
        c.rotate(spin, cx, y - 10f * s)
        for (i in 0 until 8) {
            paint.color = if (i % 2 == 0) RED else CREAM
            rect.set(cx - 72f * s, y - 82f * s, cx + 72f * s, y + 62f * s)
            c.drawArc(rect, i * 45f, 45f, true, paint)
        }
        c.restore()
        paint.color = 0x88000000.toInt()
        c.drawCircle(cx, y - 10f * s, 72f * s, paint)
        WizardArt.draw(c, cx, cy, s, b.robe, b.glow, time, 0f, casting)
        // The ribbon blindfold pushed up on her brow, its tails fluttering.
        stroke.strokeWidth = 5f * s
        stroke.color = 0xFFB070FF.toInt()
        c.drawLine(cx - 14f * s, y - 38f * s, cx + 14f * s, y - 38f * s, stroke)
        stroke.strokeWidth = 3f * s
        c.drawLine(cx + 14f * s, y - 38f * s, cx + 30f * s, y - 30f * s + sin(time * 6f) * 4f * s, stroke)
        c.drawLine(cx + 14f * s, y - 38f * s, cx + 26f * s, y - 24f * s + sin(time * 6f + 1f) * 4f * s, stroke)
        // A fan of knives in her hand.
        val hx = cx + 40f * s
        val hy = y - 4f * s - casting * 24f * s
        for (i in -2..2) {
            c.save()
            c.rotate(-60f + i * 14f, hx, hy)
            paint.color = 0xFFE8ECF4.toInt()
            path.reset()
            path.moveTo(hx, hy); path.lineTo(hx + 3f * s, hy - 30f * s); path.lineTo(hx, hy - 36f * s); path.lineTo(hx - 3f * s, hy - 30f * s); path.close()
            c.drawPath(path, paint)
            paint.color = 0xFF3A2A1A.toInt()
            c.drawRect(hx - 2f * s, hy, hx + 2f * s, hy + 9f * s, paint)
            c.restore()
        }
        glow(c, hx, hy - 20f * s, 30f * s, 0xFFE0E8FF.toInt(), 0.2f + casting * 0.5f)
    }

    // ------------------------------------------------------------------
    // 72. The Ringmaster: a tall top hat, a red tailcoat with gold frogging and a cracking whip.
    // ------------------------------------------------------------------

    private fun ringmaster(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s)
        // Black boots and white breeches.
        paint.color = CREAM
        c.drawRect(cx - 22f * s, y + 18f * s, cx + 22f * s, y + 48f * s, paint)
        paint.color = 0xFF1A1014.toInt()
        c.drawRect(cx - 24f * s, y + 44f * s, cx - 4f * s, y + 68f * s, paint)
        c.drawRect(cx + 4f * s, y + 44f * s, cx + 24f * s, y + 68f * s, paint)
        // The red tailcoat.
        path.reset()
        path.moveTo(cx - 34f * s, y - 42f * s); path.lineTo(cx + 34f * s, y - 42f * s)
        path.lineTo(cx + 42f * s, y + 40f * s); path.lineTo(cx + 22f * s, y + 30f * s); path.lineTo(cx + 12f * s, y + 20f * s)
        path.lineTo(cx - 12f * s, y + 20f * s); path.lineTo(cx - 22f * s, y + 30f * s); path.lineTo(cx - 42f * s, y + 40f * s); path.close()
        paint.shader = LinearGradient(cx - 40f * s, y, cx + 40f * s, y, 0xFFB01020.toInt(), RED, Shader.TileMode.MIRROR)
        c.drawPath(path, paint)
        paint.shader = null
        stroke.strokeWidth = 2.5f * s
        stroke.color = GOLD
        for (i in 0 until 4) c.drawLine(cx - 12f * s, y - 30f * s + i * 12f * s, cx + 12f * s, y - 30f * s + i * 12f * s, stroke)
        paint.color = GOLD
        c.drawCircle(cx - 34f * s, y - 40f * s, 7f * s, paint)
        c.drawCircle(cx + 34f * s, y - 40f * s, 7f * s, paint)
        // The cane hand and the whip hand.
        stroke.strokeWidth = 10f * s
        stroke.color = 0xFFB01020.toInt()
        c.drawLine(cx - 34f * s, y - 36f * s, cx - 50f * s, y + 4f * s, stroke)
        val wx = cx + 50f * s
        val wy = y - 6f * s - casting * 30f * s
        c.drawLine(cx + 34f * s, y - 36f * s, wx, wy, stroke)
        // The whip, cracking in a long curl.
        stroke.strokeWidth = 3f * s
        stroke.color = 0xFF3A2410.toInt()
        path.reset()
        path.moveTo(wx, wy)
        val crack = casting + ch(pose)
        path.cubicTo(wx + 40f * s, wy - 50f * s - crack * 20f * s, wx + 80f * s, wy + 10f * s, wx + 60f * s + sin(time * 4f) * 10f * s, wy + 40f * s)
        c.drawPath(path, stroke)
        if (crack > 0.3f) glow(c, wx + 60f * s, wy + 40f * s, 20f * s, 0xFFFFF0A0.toInt(), crack)
        // The face, a waxed mustache and the tall top hat with a gleaming band.
        paint.color = SKIN
        c.drawCircle(cx, y - 60f * s, 20f * s, paint)
        paint.color = 0xFF1A0A04.toInt()
        c.drawCircle(cx - 7f * s, y - 63f * s, 2.5f * s, paint)
        c.drawCircle(cx + 7f * s, y - 63f * s, 2.5f * s, paint)
        mustache(c, cx, y - 53f * s, s * 1.1f, 0xFF1A0A04.toInt())
        paint.color = 0xFF14080E.toInt()
        c.drawRect(cx - 30f * s, y - 80f * s, cx + 30f * s, y - 74f * s, paint)
        c.drawRect(cx - 19f * s, y - 128f * s, cx + 19f * s, y - 78f * s, paint)
        paint.color = RED
        c.drawRect(cx - 19f * s, y - 90f * s, cx + 19f * s, y - 82f * s, paint)
        glow(c, cx, y - 104f * s, 30f * s, Boss.RINGMASTER.glow, 0.25f + 0.25f * sin(time * 3f))
    }

    // ------------------------------------------------------------------
    // Mega: the Big Top, a living striped tent with a grinning clown face over its entrance.
    // ------------------------------------------------------------------

    private fun bigTop(c: Canvas, cx: Float, y: Float, s: Float, time: Float, casting: Float, charge: Float) {
        val breathe = 1f + 0.03f * sin(time * 2f) + 0.04f * charge
        glow(c, cx, y, 200f * s, RED, 0.12f + 0.15f * charge)
        val top = y - 120f * s * breathe
        val base = y + 90f * s
        val half = 140f * s * breathe
        // Stripes of the tent: a cone from the top pole to a wavy hem.
        for (i in 0 until 10) {
            val x0 = cx - half + i * 2f * half / 10f
            val x1 = x0 + 2f * half / 10f
            path.reset()
            path.moveTo(cx, top)
            path.lineTo(x0, base - 20f * s)
            path.quadTo((x0 + x1) / 2f, base + 6f * s, x1, base - 20f * s)
            path.close()
            paint.color = if (i % 2 == 0) RED else CREAM
            c.drawPath(path, paint)
        }
        // The pole and a pennant on top.
        stroke.strokeWidth = 4f * s
        stroke.color = GOLD
        c.drawLine(cx, top, cx, top - 34f * s, stroke)
        paint.color = 0xFF4AB0FF.toInt()
        path.reset()
        val wave = sin(time * 5f) * 6f * s
        path.moveTo(cx, top - 34f * s); path.lineTo(cx + 34f * s, top - 26f * s + wave); path.lineTo(cx, top - 18f * s); path.close()
        c.drawPath(path, paint)
        // The entrance flap is the mouth: a wide grin with teeth that opens as it charges.
        val open = 0.3f + 0.7f * (casting + charge).coerceIn(0f, 1f)
        paint.color = 0xFF14040A.toInt()
        rect.set(cx - 70f * s, base - 70f * s, cx + 70f * s, base - 70f * s + 70f * s * open)
        c.drawArc(rect, 0f, 180f, true, paint)
        paint.color = CREAM
        for (i in 0 until 6) {
            val tx = cx - 55f * s + i * 22f * s
            path.reset()
            path.moveTo(tx - 8f * s, base - 36f * s); path.lineTo(tx + 8f * s, base - 36f * s); path.lineTo(tx, base - 36f * s + 12f * s * open); path.close()
            c.drawPath(path, paint)
        }
        glow(c, cx, base - 30f * s, 60f * s, 0xFFFF6A2A.toInt(), 0.2f + 0.4f * open)
        // Clown eyes and a round red nose painted on the canvas.
        for (side in listOf(-1f, 1f)) {
            val ex = cx + side * 44f * s
            val ey = y - 20f * s
            paint.color = 0xFFFFFFFF.toInt()
            c.drawOval(ex - 18f * s, ey - 22f * s, ex + 18f * s, ey + 22f * s, paint)
            paint.color = 0xFF14040A.toInt()
            c.drawCircle(ex + sin(time * 0.8f) * 6f * s, ey + 4f * s, 8f * s, paint)
            stroke.strokeWidth = 4f * s
            stroke.color = 0xFF4A6AFF.toInt()
            c.drawLine(ex - 10f * s, ey - 34f * s, ex + 10f * s, ey - 26f * s + side * 0f, stroke)
        }
        paint.color = RED
        c.drawCircle(cx, y + 8f * s, 18f * s, paint)
        paint.color = 0x88FFFFFF.toInt()
        c.drawCircle(cx - 6f * s, y + 2f * s, 5f * s, paint)
        // Little lights along the hem.
        for (i in 0 until 12) {
            val lx = cx - half + i * 2f * half / 11f
            val on = ((time * 4f).toInt() + i) % 3 != 0
            glow(c, lx, base - 14f * s, 12f * s, GOLD, if (on) 0.8f else 0.2f)
        }
    }
}
