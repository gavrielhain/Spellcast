package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.spellcast.duel.game.Boss
import kotlin.math.cos
import kotlin.math.sin

/** Procedural portraits of chapter 14, the Celestial Gate: starlight, white gold and wings. */
object GateBossArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()

    const val GOLD = 0xFFFFD86A.toInt()
    const val WHITE_GOLD = 0xFFFFF4D0.toInt()
    const val SKY = 0xFF8AD8FF.toInt()
    private const val SKIN = 0xFFF2D6BC.toInt()

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) = WizardArt.glowSprite(c, x, y, r, color, a)
    private fun ch(p: BossPose) = if (p.charging) p.charge else 0f
    private fun bob(time: Float, s: Float) = sin(time * 1.8f) * 4f * s
    private fun a(c: Int, k: Float) = ParticleSystem.withAlpha(c, k.coerceIn(0f, 1f))

    fun draw(c: Canvas, boss: Boss, cx: Float, cy: Float, s: Float, time: Float, hit: Float, casting: Float, pose: BossPose): Boolean {
        when (boss) {
            Boss.STAR_WEAVER -> weaver(c, cx, cy, s, time, casting)
            Boss.CELESTIAL_ARCHER -> archer(c, cx, cy, s, time, casting, pose)
            Boss.SCALES_JUDGE -> judge(c, cx, cy, s, time, casting)
            Boss.NOVA -> nova(c, cx, cy, s, time, casting, pose)
            Boss.GATE_GUARDIAN -> guardian(c, cx, cy, s, time, casting)
            Boss.ARCHON -> archon(c, cx, cy, s, time, casting, pose)
            Boss.MEGA_STAR -> {
                val ms = s * MegaBossArt.SCALE
                val y = cy + MegaBossArt.DROP * s + sin(time * 1f) * 4f * ms
                firstStar(c, cx, y, ms, time, casting, ch(pose))
                if (pose.enraged) glow(c, cx, y, 180f * ms, 0xFFFF6A4A.toInt(), 0.16f + 0.1f * sin(time * 8f))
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
        Boss.ARCHON -> 1.6f
        Boss.GATE_GUARDIAN -> 1.3f
        Boss.CELESTIAL_ARCHER -> 1.25f
        Boss.NOVA -> 1.2f
        else -> null
    }

    // ------------------------------------------------------------------
    // Shared pieces
    // ------------------------------------------------------------------

    /** A sparkling star with [n] points. */
    fun star(c: Canvas, x: Float, y: Float, r: Float, color: Int, spin: Float = 0f, n: Int = 5) {
        path.reset()
        for (i in 0 until n * 2) {
            val ang = spin + i * Math.PI.toFloat() / n - Math.PI.toFloat() / 2f
            val rr = if (i % 2 == 0) r else r * 0.45f
            val px = x + cos(ang) * rr
            val py = y + sin(ang) * rr
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        paint.color = color
        c.drawPath(path, paint)
    }

    private fun wing(c: Canvas, x: Float, y: Float, s: Float, side: Float, len: Float, flap: Float, color: Int) {
        for (i in 0 until 4) {
            val k = 1f - i * 0.18f
            path.reset()
            path.moveTo(x, y)
            path.quadTo(x + side * len * 0.5f * k, y - len * (0.55f + flap) * k, x + side * len * k, y - len * (0.25f + flap * 0.6f) * k + i * 8f * s)
            path.quadTo(x + side * len * 0.55f * k, y + 6f * s + i * 6f * s, x, y + 10f * s)
            path.close()
            paint.color = a(color, 0.75f - i * 0.12f)
            c.drawPath(path, paint)
        }
    }

    // ------------------------------------------------------------------
    // 79. The Star Weaver: a starry veil and a silver needle trailing light.
    // ------------------------------------------------------------------

    private fun weaver(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val y = cy + bob(time, s)
        // The veil-cloak, full of tiny stars.
        path.reset()
        path.moveTo(cx, y - 92f * s)
        path.cubicTo(cx - 40f * s, y - 80f * s, cx - 50f * s, y + 20f * s, cx - 52f * s, y + 66f * s)
        path.lineTo(cx + 52f * s, y + 66f * s)
        path.cubicTo(cx + 50f * s, y + 20f * s, cx + 40f * s, y - 80f * s, cx, y - 92f * s)
        path.close()
        paint.shader = LinearGradient(cx, y - 90f * s, cx, y + 66f * s, 0xFF2A3A8A.toInt(), 0xFF0E1236.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        for (i in 0 until 16) {
            val fx = ((i * 37) % 100) / 100f - 0.5f
            val fy = ((i * 53 + 11) % 100) / 100f
            val tw = 0.5f + 0.5f * sin(time * 3f + i)
            star(c, cx + fx * 80f * s * (0.4f + fy), y - 70f * s + fy * 130f * s, (2f + tw * 2f) * s, a(WHITE_GOLD, 0.5f + 0.5f * tw), time * 0.5f + i)
        }
        // Face under the veil.
        paint.color = SKIN
        c.drawOval(cx - 14f * s, y - 74f * s, cx + 14f * s, y - 42f * s, paint)
        paint.color = 0xFF2A2050.toInt()
        c.drawCircle(cx - 5f * s, y - 60f * s, 2f * s, paint)
        c.drawCircle(cx + 5f * s, y - 60f * s, 2f * s, paint)
        // A crescent clasp and a circlet of stars.
        for (i in -2..2) star(c, cx + i * 7f * s, y - 80f * s + kotlin.math.abs(i) * 2f * s, 3.5f * s, GOLD, time + i)
        // The needle hand, stitching a glowing thread through the air.
        val hx = cx + 46f * s + sin(time * 2.4f) * 6f * s
        val hy = y - 16f * s - casting * 24f * s
        stroke.strokeWidth = 9f * s
        stroke.color = 0xFF1E2870.toInt()
        c.drawLine(cx + 22f * s, y - 30f * s, hx, hy, stroke)
        paint.color = SKIN
        c.drawCircle(hx, hy, 6f * s, paint)
        stroke.strokeWidth = 3f * s
        stroke.color = 0xFFE8ECF4.toInt()
        c.drawLine(hx, hy, hx + 14f * s, hy - 26f * s, stroke)
        stroke.strokeWidth = 2f * s
        stroke.color = a(WHITE_GOLD, 0.85f)
        path.reset()
        path.moveTo(hx + 14f * s, hy - 26f * s)
        path.cubicTo(hx + 40f * s, hy - 60f * s, cx - 20f * s, y - 120f * s, cx - 60f * s, y - 70f * s + sin(time * 1.5f) * 10f * s)
        c.drawPath(path, stroke)
        glow(c, hx + 14f * s, hy - 26f * s, 16f * s, WHITE_GOLD, 0.6f + casting * 0.4f)
        // The embroidery hoop in the other hand, a small constellation inside.
        val ox = cx - 46f * s
        val oy = y - 4f * s
        stroke.strokeWidth = 9f * s
        stroke.color = 0xFF1E2870.toInt()
        c.drawLine(cx - 22f * s, y - 30f * s, ox, oy, stroke)
        stroke.strokeWidth = 4f * s
        stroke.color = 0xFFC8A060.toInt()
        c.drawCircle(ox, oy - 4f * s, 18f * s, stroke)
        stroke.strokeWidth = 1.5f * s
        stroke.color = a(WHITE_GOLD, 0.8f)
        c.drawLine(ox - 9f * s, oy - 10f * s, ox + 2f * s, oy - 2f * s, stroke)
        c.drawLine(ox + 2f * s, oy - 2f * s, ox + 10f * s, oy - 12f * s, stroke)
        for ((px, py) in listOf(-9f to -10f, 2f to -2f, 10f to -12f)) star(c, ox + px * s, oy + py * s, 3f * s, WHITE_GOLD, time)
    }

    // ------------------------------------------------------------------
    // 80. The Celestial Archer: silver armor and a great bow of light.
    // ------------------------------------------------------------------

    private fun archer(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s)
        val draw = (ch(pose) + casting * 0.5f).coerceIn(0f, 1f)
        // Legs and a short silver skirt of plates.
        paint.color = 0xFF3A4A70.toInt()
        c.drawRect(cx - 16f * s, y + 20f * s, cx - 4f * s, y + 66f * s, paint)
        c.drawRect(cx + 4f * s, y + 20f * s, cx + 16f * s, y + 66f * s, paint)
        paint.shader = LinearGradient(cx - 30f * s, y, cx + 30f * s, y, 0xFFB8C4D8.toInt(), 0xFFF0F4FF.toInt(), Shader.TileMode.MIRROR)
        path.reset()
        path.moveTo(cx - 22f * s, y - 42f * s); path.lineTo(cx + 22f * s, y - 42f * s)
        path.lineTo(cx + 28f * s, y + 28f * s); path.lineTo(cx - 28f * s, y + 28f * s); path.close()
        c.drawPath(path, paint)
        paint.shader = null
        star(c, cx, y - 20f * s, 8f * s, SKY, 0f)
        // A cape behind.
        paint.color = 0xFF2A5AA0.toInt()
        path.reset()
        path.moveTo(cx - 20f * s, y - 40f * s)
        path.quadTo(cx - 50f * s, y + 10f * s, cx - 40f * s + sin(time * 2f) * 6f * s, y + 60f * s)
        path.lineTo(cx - 26f * s, y + 20f * s)
        path.close()
        c.drawPath(path, paint)
        // The bow of light held out in front, its string drawn back.
        val bx = cx + 48f * s
        val by = y - 26f * s
        glow(c, bx, by, 70f * s, SKY, 0.25f + 0.35f * draw)
        stroke.strokeWidth = 5f * s
        stroke.color = WHITE_GOLD
        path.reset()
        path.moveTo(bx - 8f * s, by - 62f * s)
        path.quadTo(bx + 24f * s, by, bx - 8f * s, by + 62f * s)
        c.drawPath(path, stroke)
        val pull = 10f * s + draw * 34f * s
        stroke.strokeWidth = 1.5f * s
        stroke.color = a(0xFFFFFFFF.toInt(), 0.9f)
        c.drawLine(bx - 8f * s, by - 62f * s, bx - pull, by, stroke)
        c.drawLine(bx - 8f * s, by + 62f * s, bx - pull, by, stroke)
        // The arrow, glowing brighter as she aims.
        if (draw > 0.05f || casting > 0f) {
            stroke.strokeWidth = 3f * s
            stroke.color = a(WHITE_GOLD, 0.6f + 0.4f * draw)
            c.drawLine(bx - pull, by, bx + 34f * s, by, stroke)
            star(c, bx + 38f * s, by, (6f + draw * 6f) * s, WHITE_GOLD, time * 3f, 4)
            glow(c, bx + 38f * s, by, (20f + 30f * draw) * s, SKY, 0.4f + 0.5f * draw)
        }
        // Arms: one holding the bow, one drawing.
        stroke.strokeWidth = 8f * s
        stroke.color = 0xFFD8E0F0.toInt()
        c.drawLine(cx + 18f * s, y - 36f * s, bx + 6f * s, by, stroke)
        c.drawLine(cx + 14f * s, y - 32f * s, bx - pull, by, stroke)
        // A hooded head with a star on the brow.
        paint.color = 0xFF2A5AA0.toInt()
        c.drawCircle(cx, y - 60f * s, 21f * s, paint)
        paint.color = SKIN
        c.drawOval(cx - 12f * s, y - 66f * s, cx + 14f * s, y - 42f * s, paint)
        paint.color = 0xFF1A2440.toInt()
        c.drawRect(cx + 1f * s, y - 58f * s, cx + 9f * s, y - 56f * s, paint)
        c.drawCircle(cx - 5f * s, y - 57f * s, 2f * s, paint)
        star(c, cx, y - 74f * s, 5f * s, GOLD, time)
        // The quiver of arrows on the back.
        paint.color = 0xFF6A4A2A.toInt()
        c.drawRoundRect(cx - 34f * s, y - 56f * s, cx - 22f * s, y - 6f * s, 4f * s, 4f * s, paint)
        for (i in 0 until 3) star(c, cx - 28f * s + (i - 1) * 4f * s, y - 60f * s - i * 2f * s, 3f * s, WHITE_GOLD, time + i, 4)
    }

    // ------------------------------------------------------------------
    // 81. The Judge of Scales: white and gold robes, a blindfold and a gavel-staff.
    // ------------------------------------------------------------------

    private fun judge(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val y = cy + bob(time, s) * 0.6f
        // A wide, stiff robe.
        path.reset()
        path.moveTo(cx - 28f * s, y - 44f * s); path.lineTo(cx + 28f * s, y - 44f * s)
        path.lineTo(cx + 52f * s, y + 68f * s); path.lineTo(cx - 52f * s, y + 68f * s); path.close()
        paint.shader = LinearGradient(cx, y - 44f * s, cx, y + 68f * s, 0xFFF4F0E8.toInt(), 0xFFC8C0B0.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        // A gold stole down the front.
        paint.color = GOLD
        c.drawRect(cx - 18f * s, y - 44f * s, cx - 8f * s, y + 66f * s, paint)
        c.drawRect(cx + 8f * s, y - 44f * s, cx + 18f * s, y + 66f * s, paint)
        // The staff topped with a small balance, in the right hand.
        val hx = cx + 42f * s
        val hy = y - 6f * s - casting * 20f * s
        stroke.strokeWidth = 11f * s
        stroke.color = 0xFFE8E0D0.toInt()
        c.drawLine(cx + 24f * s, y - 38f * s, hx, hy, stroke)
        stroke.strokeWidth = 4f * s
        stroke.color = GOLD
        c.drawLine(hx + 4f * s, hy + 64f * s, hx + 4f * s, hy - 70f * s, stroke)
        val sway = sin(time * 1.3f) * 0.15f
        stroke.strokeWidth = 3f * s
        c.drawLine(hx + 4f * s - 22f * s, hy - 70f * s + 22f * s * sway, hx + 4f * s + 22f * s, hy - 70f * s - 22f * s * sway, stroke)
        for (side in listOf(-1f, 1f)) {
            val px = hx + 4f * s + side * 22f * s
            val py = hy - 70f * s - side * 22f * s * sway
            stroke.strokeWidth = 1.5f * s
            c.drawLine(px, py, px - 7f * s, py + 14f * s, stroke)
            c.drawLine(px, py, px + 7f * s, py + 14f * s, stroke)
            paint.color = GOLD
            c.drawArc(px - 9f * s, py + 8f * s, px + 9f * s, py + 20f * s, 0f, 180f, true, paint)
        }
        glow(c, hx + 4f * s, hy - 70f * s, 30f * s, GOLD, 0.3f + 0.3f * casting)
        stroke.strokeWidth = 11f * s
        stroke.color = 0xFFE8E0D0.toInt()
        c.drawLine(cx - 24f * s, y - 38f * s, cx - 44f * s, y + 4f * s, stroke)
        paint.color = SKIN
        c.drawCircle(hx, hy, 6.5f * s, paint)
        c.drawCircle(cx - 44f * s, y + 4f * s, 6.5f * s, paint)
        // Head: a stern face, a white blindfold, a tall gold headdress.
        c.drawCircle(cx, y - 62f * s, 19f * s, paint)
        paint.color = 0xFFF8F8FF.toInt()
        c.drawRect(cx - 20f * s, y - 70f * s, cx + 20f * s, y - 61f * s, paint)
        paint.color = 0xFFE8E0F0.toInt()
        c.drawRect(cx + 16f * s, y - 68f * s, cx + 26f * s, y - 50f * s, paint)
        stroke.strokeWidth = 2f * s
        stroke.color = 0xFF5A3A28.toInt()
        c.drawLine(cx - 7f * s, y - 52f * s, cx + 7f * s, y - 52f * s, stroke)
        paint.color = GOLD
        path.reset()
        path.moveTo(cx - 20f * s, y - 76f * s); path.lineTo(cx - 14f * s, y - 112f * s); path.lineTo(cx, y - 98f * s)
        path.lineTo(cx + 14f * s, y - 112f * s); path.lineTo(cx + 20f * s, y - 76f * s); path.close()
        c.drawPath(path, paint)
        star(c, cx, y - 92f * s, 6f * s, WHITE_GOLD, time * 0.5f)
    }

    // ------------------------------------------------------------------
    // 82. Nova: a girl of living fire inside a blazing corona.
    // ------------------------------------------------------------------

    private fun nova(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s)
        val burst = ch(pose)
        // The corona: rotating rays behind her.
        glow(c, cx, y - 20f * s, (110f + 50f * burst) * s, 0xFFFF8A2A.toInt(), 0.45f + 0.3f * burst)
        stroke.strokeWidth = 5f * s
        for (i in 0 until 16) {
            val ang = i / 16f * 6.283f + time * 0.5f
            val len = (60f + (i % 3) * 14f + sin(time * 5f + i) * 8f + burst * 30f) * s
            stroke.color = a(if (i % 2 == 0) 0xFFFFC040.toInt() else 0xFFFF6A20.toInt(), 0.75f)
            c.drawLine(cx + cos(ang) * 40f * s, y - 20f * s + sin(ang) * 40f * s, cx + cos(ang) * len, y - 20f * s + sin(ang) * len, stroke)
        }
        // A body of fire: a flame-shaped dress.
        path.reset()
        path.moveTo(cx - 16f * s, y - 40f * s)
        path.lineTo(cx + 16f * s, y - 40f * s)
        path.quadTo(cx + 36f * s, y + 20f * s, cx + 30f * s + sin(time * 6f) * 5f * s, y + 64f * s)
        path.quadTo(cx + 10f * s, y + 44f * s, cx, y + 66f * s)
        path.quadTo(cx - 10f * s, y + 44f * s, cx - 30f * s + sin(time * 6f + 1f) * 5f * s, y + 64f * s)
        path.quadTo(cx - 36f * s, y + 20f * s, cx - 16f * s, y - 40f * s)
        path.close()
        paint.shader = LinearGradient(cx, y - 40f * s, cx, y + 66f * s, 0xFFFFF0A0.toInt(), 0xFFFF4A10.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        // Arms raised, a sun forming between her hands when she attacks.
        val lift = casting * 20f * s
        stroke.strokeWidth = 7f * s
        stroke.color = 0xFFFFD080.toInt()
        c.drawLine(cx - 14f * s, y - 36f * s, cx - 36f * s, y - 64f * s - lift, stroke)
        c.drawLine(cx + 14f * s, y - 36f * s, cx + 36f * s, y - 64f * s - lift, stroke)
        if (casting > 0.05f || burst > 0.05f) {
            val r = (8f + 10f * casting + 14f * burst) * s
            glow(c, cx, y - 96f * s - lift, r * 3f, 0xFFFFC040.toInt(), 0.7f)
            paint.color = 0xFFFFF6D0.toInt()
            c.drawCircle(cx, y - 96f * s - lift, r, paint)
        }
        // The face, and hair that is all flame.
        for (i in 0 until 7) {
            val ang = -Math.PI.toFloat() * (0.1f + i * 0.8f / 6f)
            val fx = cx + cos(ang) * 18f * s
            val fy = y - 62f * s + sin(ang) * 18f * s
            CircusBossArt.flame(c, fx, fy + 6f * s, (16f + (i % 2) * 8f) * s, time + i)
        }
        paint.color = 0xFFFFE8C8.toInt()
        c.drawCircle(cx, y - 60f * s, 17f * s, paint)
        paint.color = 0xFFFF6A20.toInt()
        c.drawCircle(cx - 6f * s, y - 62f * s, 2.5f * s, paint)
        c.drawCircle(cx + 6f * s, y - 62f * s, 2.5f * s, paint)
        stroke.strokeWidth = 2f * s
        stroke.color = 0xFFFF6A20.toInt()
        c.drawArc(cx - 6f * s, y - 58f * s, cx + 6f * s, y - 50f * s, 20f, 140f, false, stroke)
    }

    // ------------------------------------------------------------------
    // 83. The Gate Guardian: a towering knight with a tower shield and a spear of dawn.
    // ------------------------------------------------------------------

    private fun guardian(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val y = cy + bob(time, s) * 0.4f
        val steel = 0xFFC8D0E0.toInt()
        // Legs in greaves.
        paint.color = 0xFF8A94A8.toInt()
        c.drawRect(cx - 24f * s, y + 24f * s, cx - 6f * s, y + 70f * s, paint)
        c.drawRect(cx + 6f * s, y + 24f * s, cx + 24f * s, y + 70f * s, paint)
        // A broad breastplate with a sun emblem.
        paint.shader = LinearGradient(cx - 40f * s, y, cx + 40f * s, y, 0xFF9AA4B8.toInt(), 0xFFF0F4FF.toInt(), Shader.TileMode.MIRROR)
        c.drawRoundRect(cx - 38f * s, y - 50f * s, cx + 38f * s, y + 30f * s, 14f * s, 14f * s, paint)
        paint.shader = null
        DreamBossArt.sun(c, cx, y - 14f * s, 9f * s, time)
        // Pauldrons.
        paint.color = steel
        c.drawCircle(cx - 40f * s, y - 44f * s, 16f * s, paint)
        c.drawCircle(cx + 40f * s, y - 44f * s, 16f * s, paint)
        // The spear of dawn, raised.
        val hx = cx + 52f * s
        val hy = y - 10f * s - casting * 16f * s
        stroke.strokeWidth = 12f * s
        stroke.color = steel
        c.drawLine(cx + 38f * s, y - 40f * s, hx, hy, stroke)
        stroke.strokeWidth = 4f * s
        stroke.color = GOLD
        c.drawLine(hx, hy + 70f * s, hx, hy - 80f * s, stroke)
        paint.color = WHITE_GOLD
        path.reset()
        path.moveTo(hx, hy - 108f * s); path.lineTo(hx + 8f * s, hy - 80f * s); path.lineTo(hx - 8f * s, hy - 80f * s); path.close()
        c.drawPath(path, paint)
        glow(c, hx, hy - 94f * s, 30f * s, GOLD, 0.4f + 0.4f * casting)
        // The tower shield on the left arm.
        val sx = cx - 50f * s
        paint.shader = LinearGradient(sx - 26f * s, y, sx + 26f * s, y, 0xFFE8ECF8.toInt(), 0xFF8A94A8.toInt(), Shader.TileMode.CLAMP)
        path.reset()
        path.moveTo(sx - 26f * s, y - 56f * s); path.lineTo(sx + 26f * s, y - 56f * s)
        path.lineTo(sx + 26f * s, y + 30f * s); path.quadTo(sx, y + 62f * s, sx - 26f * s, y + 30f * s); path.close()
        c.drawPath(path, paint)
        paint.shader = null
        stroke.strokeWidth = 3f * s
        stroke.color = GOLD
        c.drawPath(path, stroke)
        star(c, sx, y - 8f * s, 12f * s, GOLD, 0f, 8)
        // The helmet with a crest and a T-shaped visor of light.
        paint.color = steel
        c.drawRoundRect(cx - 20f * s, y - 92f * s, cx + 20f * s, y - 50f * s, 10f * s, 10f * s, paint)
        paint.color = 0xFF1A1E2A.toInt()
        c.drawRect(cx - 14f * s, y - 76f * s, cx + 14f * s, y - 70f * s, paint)
        c.drawRect(cx - 3f * s, y - 76f * s, cx + 3f * s, y - 58f * s, paint)
        glow(c, cx, y - 73f * s, 18f * s, SKY, 0.6f)
        for (side in listOf(-1f, 1f)) wing(c, cx + side * 18f * s, y - 82f * s, s, side, 26f * s, 0.2f, WHITE_GOLD)
    }

    // ------------------------------------------------------------------
    // 84. The Archon: a six-winged figure of light behind a golden mask, crowned with a halo.
    // ------------------------------------------------------------------

    private fun archon(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy - 6f * s + sin(time * 1.2f) * 6f * s
        val charge = ch(pose)
        glow(c, cx, y - 20f * s, 150f * s, WHITE_GOLD, 0.25f + 0.25f * charge)
        // Six wings, three pairs.
        val flap = sin(time * 1.6f) * 0.12f
        for (pair in 0 until 3) for (side in listOf(-1f, 1f)) {
            wing(c, cx + side * 12f * s, y - 40f * s + pair * 34f * s, s, side, (110f - pair * 22f) * s, flap + 0.1f - pair * 0.25f, if (pair == 1) GOLD else WHITE_GOLD)
        }
        // A robe of pure light that fades to nothing at the hem.
        path.reset()
        path.moveTo(cx - 22f * s, y - 48f * s); path.lineTo(cx + 22f * s, y - 48f * s)
        path.lineTo(cx + 34f * s, y + 70f * s); path.lineTo(cx - 34f * s, y + 70f * s); path.close()
        paint.shader = LinearGradient(cx, y - 48f * s, cx, y + 70f * s, 0xFFFFF8E8.toInt(), 0x00FFE8A0, Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        // An open hand raised, a rune turning above it.
        val hx = cx + 40f * s
        val hy = y - 30f * s - casting * 20f * s
        stroke.strokeWidth = 8f * s
        stroke.color = 0xFFFFF0D0.toInt()
        c.drawLine(cx + 18f * s, y - 42f * s, hx, hy, stroke)
        glow(c, hx, hy - 16f * s, (20f + 26f * casting) * s, GOLD, 0.6f + 0.4f * casting)
        star(c, hx, hy - 16f * s, (7f + 5f * casting) * s, WHITE_GOLD, time * 2f, 6)
        // The golden mask: smooth, featureless but for two slits of light.
        paint.shader = RadialGradient(cx - 6f * s, y - 74f * s, 30f * s, 0xFFFFF4C0.toInt(), 0xFFD8A040.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - 17f * s, y - 92f * s, cx + 17f * s, y - 48f * s, paint)
        paint.shader = null
        paint.color = 0xFFFFFFFF.toInt()
        c.drawRect(cx - 11f * s, y - 74f * s, cx - 3f * s, y - 71f * s, paint)
        c.drawRect(cx + 3f * s, y - 74f * s, cx + 11f * s, y - 71f * s, paint)
        glow(c, cx, y - 72f * s, 18f * s, 0xFFFFFFFF.toInt(), 0.5f + 0.5f * charge)
        // A halo of turning runes.
        stroke.strokeWidth = 3f * s
        stroke.color = a(GOLD, 0.9f)
        c.drawOval(cx - 34f * s, y - 116f * s, cx + 34f * s, y - 100f * s, stroke)
        for (i in 0 until 8) {
            val ang = i / 8f * 6.283f + time * 0.8f
            star(c, cx + cos(ang) * 34f * s, y - 108f * s + sin(ang) * 8f * s, 3f * s, WHITE_GOLD, ang, 4)
        }
    }

    // ------------------------------------------------------------------
    // Mega: the First Star, a vast eight-pointed star around a cracked crystal heart.
    // ------------------------------------------------------------------

    private fun firstStar(c: Canvas, cx: Float, y: Float, s0: Float, time: Float, casting: Float, charge: Float) {
        val s = s0 * 0.74f
        val pulse = 1f + 0.04f * sin(time * 2.2f) + 0.08f * charge
        glow(c, cx, y, 230f * s, WHITE_GOLD, 0.3f + 0.25f * charge)
        // Long rays turning slowly.
        stroke.strokeWidth = 4f * s
        for (i in 0 until 24) {
            val ang = i / 24f * 6.283f + time * 0.15f
            val len = (150f + (i % 4) * 22f + sin(time * 3f + i) * 10f) * s * pulse
            stroke.color = a(if (i % 2 == 0) WHITE_GOLD else SKY, 0.35f)
            c.drawLine(cx + cos(ang) * 60f * s, y + sin(ang) * 60f * s, cx + cos(ang) * len, y + sin(ang) * len, stroke)
        }
        // Two stacked stars: the outer gold, the inner white.
        star(c, cx, y, 130f * s * pulse, 0xFFFFD86A.toInt(), time * 0.1f, 8)
        star(c, cx, y, 96f * s * pulse, 0xFFFFF4D0.toInt(), -time * 0.12f, 8)
        // The crystal heart, cracked, where every shard broke away.
        paint.shader = RadialGradient(cx - 10f * s, y - 10f * s, 60f * s, 0xFFFFFFFF.toInt(), 0xFF8AD8FF.toInt(), Shader.TileMode.CLAMP)
        path.reset()
        path.moveTo(cx, y - 46f * s); path.lineTo(cx + 34f * s, y); path.lineTo(cx, y + 46f * s); path.lineTo(cx - 34f * s, y); path.close()
        c.drawPath(path, paint)
        paint.shader = null
        stroke.strokeWidth = 2f * s
        stroke.color = 0xFF3A6AA0.toInt()
        c.drawLine(cx - 6f * s, y - 30f * s, cx + 6f * s, y - 4f * s, stroke)
        c.drawLine(cx + 6f * s, y - 4f * s, cx - 4f * s, y + 18f * s, stroke)
        c.drawLine(cx + 6f * s, y - 4f * s, cx + 22f * s, y + 2f * s, stroke)
        // An eye of light opens in the heart when it strikes.
        val open = (casting + charge).coerceIn(0f, 1f)
        if (open > 0.1f) {
            paint.color = 0xFFFFFFFF.toInt()
            c.drawOval(cx - 16f * s, y - 9f * s * open, cx + 16f * s, y + 9f * s * open, paint)
            paint.color = 0xFF2A6AC8.toInt()
            c.drawCircle(cx, y, 6f * s * open, paint)
        }
        // The lost shards orbiting, drawn back toward it.
        for (i in 0 until 8) {
            val ang = time * 0.6f + i * 0.785f
            val r = (170f - 10f * sin(time + i)) * s
            CrystalBossArt.gem(c, cx + cos(ang) * r, y + sin(ang) * r * 0.45f + 10f * s, 9f * s, 20f * s, if (i % 2 == 0) SKY else WHITE_GOLD, ang * 57.3f, 0.6f)
        }
    }
}
