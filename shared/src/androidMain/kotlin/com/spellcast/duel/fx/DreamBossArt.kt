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

/** Procedural portraits of chapter 13, the Kingdom of Dreams: moonlight, soft fabric, sleepy stars. */
object DreamBossArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()

    const val LAVENDER = 0xFFB89CFF.toInt()
    const val NIGHT = 0xFF1A1640.toInt()
    const val MOON = 0xFFF4ECC8.toInt()
    const val SUN = 0xFFFFC84A.toInt()
    private const val SKIN = 0xFFF0D0B4.toInt()
    private const val WOOL = 0xFFF6F2FF.toInt()

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) = WizardArt.glowSprite(c, x, y, r, color, a)
    private fun ch(p: BossPose) = if (p.charging) p.charge else 0f
    private fun bob(time: Float, s: Float) = sin(time * 1.6f) * 5f * s
    private fun a(c: Int, k: Float) = ParticleSystem.withAlpha(c, k.coerceIn(0f, 1f))

    fun draw(c: Canvas, boss: Boss, cx: Float, cy: Float, s: Float, time: Float, hit: Float, casting: Float, pose: BossPose): Boolean {
        when (boss) {
            Boss.SANDMAN -> sandman(c, cx, cy, s, time, casting, pose)
            Boss.SHEPHERDESS -> shepherdess(c, cx, cy, s, time, casting)
            Boss.GIANT_TEDDY -> teddy(c, cx, cy, s, time, casting, pose)
            Boss.DAY_NIGHT_DANCER -> dancer(c, cx, cy, s, time, casting)
            Boss.UNDER_BED -> underBed(c, cx, cy, s, time, casting, pose)
            Boss.NIGHTMARE_KING -> nightmareKing(c, cx, cy, s, time, casting, pose)
            Boss.MEGA_DREAM -> {
                val ms = s * MegaBossArt.SCALE
                val y = cy + MegaBossArt.DROP * s + sin(time * 0.9f) * 4f * ms
                sleeper(c, cx, y, ms, time, casting, ch(pose))
                if (pose.enraged) glow(c, cx, y, 170f * ms, 0xFFFF4AA0.toInt(), 0.16f + 0.1f * sin(time * 8f))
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
        Boss.GIANT_TEDDY -> 1.4f
        Boss.UNDER_BED -> 1.5f
        Boss.SHEPHERDESS -> 1.25f
        Boss.NIGHTMARE_KING -> 1.2f
        else -> null
    }

    // ------------------------------------------------------------------
    // Shared pieces
    // ------------------------------------------------------------------

    /** A fluffy dream sheep, [r] wide, facing [dir] (1 = right). */
    fun sheep(c: Canvas, x: Float, y: Float, r: Float, time: Float, dir: Float = 1f, hop: Float = 0f) {
        val yy = y - hop * r * 0.8f
        // Legs.
        paint.color = 0xFF3A3450.toInt()
        for (i in 0 until 4) {
            val lx = x + (-0.55f + i * 0.36f) * r
            val swing = sin(time * 8f + i * 1.7f) * r * 0.06f * (1f - hop)
            c.drawRoundRect(lx - r * 0.07f + swing, yy + r * 0.35f, lx + r * 0.07f + swing, yy + r * 0.85f, r * 0.05f, r * 0.05f, paint)
        }
        // The fleece: a cloud of puffs.
        paint.color = WOOL
        for (i in 0 until 7) {
            val ang = i / 7f * 6.283f + time * 0.4f
            c.drawCircle(x + cos(ang) * r * 0.48f, yy + sin(ang) * r * 0.28f, r * 0.36f, paint)
        }
        paint.shader = RadialGradient(x - r * 0.2f, yy - r * 0.25f, r * 0.9f, 0xFFFFFFFF.toInt(), 0xFFD8D0F0.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(x - r * 0.75f, yy - r * 0.45f, x + r * 0.75f, yy + r * 0.45f, paint)
        paint.shader = null
        // Head with sleepy eyes.
        val hx = x + dir * r * 0.78f
        paint.color = 0xFF4A4060.toInt()
        c.drawOval(hx - r * 0.25f, yy - r * 0.32f, hx + r * 0.25f, yy + r * 0.12f, paint)
        paint.color = WOOL
        c.drawCircle(hx, yy - r * 0.32f, r * 0.17f, paint)
        stroke.strokeWidth = r * 0.04f
        stroke.color = 0xFFF0E8FF.toInt()
        c.drawLine(hx - r * 0.12f, yy - r * 0.12f, hx - r * 0.03f, yy - r * 0.12f, stroke)
        c.drawLine(hx + r * 0.04f, yy - r * 0.12f, hx + r * 0.13f, yy - r * 0.12f, stroke)
        paint.color = 0xFF4A4060.toInt()
        c.drawOval(hx - dir * r * 0.36f, yy - r * 0.3f, hx - dir * r * 0.18f, yy - r * 0.18f, paint)
    }

    /** A crescent moon of radius [r] at ([x], [y]), its open side to the right. */
    fun crescent(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        path.reset()
        path.addCircle(x, y, r, Path.Direction.CW)
        val cut = Path().apply { addCircle(x + r * 0.45f, y - r * 0.15f, r * 0.85f, Path.Direction.CW) }
        path.op(cut, Path.Op.DIFFERENCE)
        paint.color = color
        c.drawPath(path, paint)
    }

    /** A sun disc with rays. */
    fun sun(c: Canvas, x: Float, y: Float, r: Float, time: Float) {
        glow(c, x, y, r * 2.4f, SUN, 0.45f)
        stroke.strokeWidth = r * 0.18f
        stroke.color = 0xFFFFE08A.toInt()
        for (i in 0 until 10) {
            val ang = i / 10f * 6.283f + time * 0.6f
            c.drawLine(x + cos(ang) * r * 1.25f, y + sin(ang) * r * 1.25f, x + cos(ang) * r * 1.7f, y + sin(ang) * r * 1.7f, stroke)
        }
        paint.shader = RadialGradient(x - r * 0.3f, y - r * 0.3f, r * 1.3f, 0xFFFFF6C0.toInt(), 0xFFFFA020.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, paint)
        paint.shader = null
    }

    /** Floating "z" letters rising from ([x], [y]). */
    fun zzz(c: Canvas, x: Float, y: Float, s: Float, time: Float, color: Int = LAVENDER) {
        stroke.strokeWidth = 2.5f * s
        for (i in 0 until 3) {
            val t = (time * 0.5f + i / 3f) % 1f
            val zx = x + t * 26f * s + sin(time * 2f + i) * 4f * s
            val zy = y - t * 50f * s
            val z = (5f + t * 7f) * s
            stroke.color = a(color, 1f - t)
            path.reset()
            path.moveTo(zx - z, zy - z); path.lineTo(zx + z, zy - z); path.lineTo(zx - z, zy + z); path.lineTo(zx + z, zy + z)
            c.drawPath(path, stroke)
        }
    }

    private fun stars(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, s: Float, time: Float, n: Int) {
        for (i in 0 until n) {
            val fx = ((i * 37) % 100) / 100f
            val fy = ((i * 61 + 13) % 100) / 100f
            val tw = 0.5f + 0.5f * sin(time * 3f + i * 1.3f)
            paint.color = a(0xFFFFF4C0.toInt(), 0.4f + 0.6f * tw)
            c.drawCircle(x0 + (x1 - x0) * fx, y0 + (y1 - y0) * fy, (1.2f + tw) * s, paint)
        }
    }

    private fun closedEye(c: Canvas, x: Float, y: Float, w: Float, s: Float, color: Int) {
        stroke.strokeWidth = 2.5f * s
        stroke.color = color
        path.reset()
        path.moveTo(x - w, y)
        path.quadTo(x, y + w * 0.7f, x + w, y)
        c.drawPath(path, stroke)
    }

    // ------------------------------------------------------------------
    // 73. The Sandman: a long night robe, a drooping nightcap, a sack of glowing sand.
    // ------------------------------------------------------------------

    private fun sandman(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s)
        val charge = ch(pose)
        // The robe, wide at the hem.
        path.reset()
        path.moveTo(cx - 26f * s, y - 40f * s)
        path.lineTo(cx + 26f * s, y - 40f * s)
        path.lineTo(cx + 48f * s, y + 66f * s)
        path.quadTo(cx, y + 74f * s, cx - 48f * s, y + 66f * s)
        path.close()
        paint.shader = LinearGradient(cx, y - 40f * s, cx, y + 70f * s, 0xFF3A3070.toInt(), 0xFF181238.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        stars(c, cx - 36f * s, y - 30f * s, cx + 36f * s, y + 60f * s, s, time, 14)
        // The sack of sand in the left hand, glowing at its mouth.
        val sx = cx - 48f * s
        val sy = y + 6f * s
        paint.color = 0xFF8A6A40.toInt()
        c.drawOval(sx - 20f * s, sy - 14f * s, sx + 20f * s, sy + 26f * s, paint)
        paint.color = 0xFF6A4A28.toInt()
        c.drawRect(sx - 9f * s, sy - 20f * s, sx + 9f * s, sy - 12f * s, paint)
        glow(c, sx, sy - 18f * s, 26f * s, 0xFFFFE6A0.toInt(), 0.5f + 0.3f * sin(time * 3f) + charge * 0.4f)
        // The right hand sprinkles sand, streaming down.
        val hx = cx + 44f * s
        val hy = y - 10f * s - casting * 26f * s
        stroke.strokeWidth = 11f * s
        stroke.color = 0xFF2E2660.toInt()
        c.drawLine(cx + 22f * s, y - 34f * s, hx, hy, stroke)
        stroke.color = 0xFF2E2660.toInt()
        c.drawLine(cx - 22f * s, y - 34f * s, sx + 8f * s, sy - 10f * s, stroke)
        paint.color = SKIN
        c.drawCircle(hx, hy, 7f * s, paint)
        for (i in 0 until 10) {
            val t = (time * 0.8f + i / 10f) % 1f
            paint.color = a(0xFFFFE6A0.toInt(), (1f - t) * (0.6f + casting))
            c.drawCircle(hx + sin(i * 2.1f + time) * 6f * s, hy + 8f * s + t * 60f * s, (1.6f + (i % 3)) * s, paint)
        }
        // The face, a long white beard and sleepy eyes.
        paint.color = SKIN
        c.drawCircle(cx, y - 58f * s, 19f * s, paint)
        paint.color = 0xFFF4F0FF.toInt()
        path.reset()
        path.moveTo(cx - 18f * s, y - 54f * s)
        path.quadTo(cx - 20f * s, y - 10f * s, cx, y + 6f * s + sin(time * 2f) * 3f * s)
        path.quadTo(cx + 20f * s, y - 10f * s, cx + 18f * s, y - 54f * s)
        path.close()
        c.drawPath(path, paint)
        closedEye(c, cx - 7f * s, y - 62f * s, 5f * s, s, 0xFF3A2A50.toInt())
        closedEye(c, cx + 7f * s, y - 62f * s, 5f * s, s, 0xFF3A2A50.toInt())
        // The nightcap, drooping to one side with a pompom.
        path.reset()
        path.moveTo(cx - 21f * s, y - 66f * s)
        path.quadTo(cx - 6f * s, y - 116f * s, cx + 30f * s, y - 108f * s + sin(time * 1.6f) * 4f * s)
        path.quadTo(cx + 14f * s, y - 92f * s, cx + 21f * s, y - 66f * s)
        path.close()
        paint.shader = LinearGradient(cx - 20f * s, y - 66f * s, cx + 30f * s, y - 110f * s, 0xFF4A3A90.toInt(), 0xFF7A6AC8.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        paint.color = 0xFFE8E0FF.toInt()
        c.drawRoundRect(cx - 23f * s, y - 72f * s, cx + 23f * s, y - 64f * s, 4f * s, 4f * s, paint)
        c.drawCircle(cx + 32f * s, y - 106f * s + sin(time * 1.6f) * 4f * s, 7f * s, paint)
        zzz(c, cx + 24f * s, y - 80f * s, s, time)
    }

    // ------------------------------------------------------------------
    // 74. The Shepherdess of Sleep: a pale dress and bonnet, a crook and a sleepy lamb.
    // ------------------------------------------------------------------

    private fun shepherdess(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val y = cy + bob(time, s)
        // The lamb at her feet.
        sheep(c, cx + 52f * s, y + 44f * s, 24f * s, time, dir = -1f, hop = 0.2f + 0.2f * sin(time * 3f).coerceAtLeast(0f))
        // A bell-shaped dress with a white apron.
        path.reset()
        path.moveTo(cx - 18f * s, y - 40f * s)
        path.lineTo(cx + 18f * s, y - 40f * s)
        path.quadTo(cx + 30f * s, y + 10f * s, cx + 44f * s, y + 66f * s)
        path.lineTo(cx - 44f * s, y + 66f * s)
        path.quadTo(cx - 30f * s, y + 10f * s, cx - 18f * s, y - 40f * s)
        path.close()
        paint.shader = LinearGradient(cx, y - 40f * s, cx, y + 66f * s, 0xFF9AB0F0.toInt(), 0xFF5A6AB8.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        paint.color = 0xF0FFFFFF.toInt()
        path.reset()
        path.moveTo(cx - 12f * s, y - 14f * s); path.lineTo(cx + 12f * s, y - 14f * s)
        path.lineTo(cx + 22f * s, y + 56f * s); path.lineTo(cx - 22f * s, y + 56f * s); path.close()
        c.drawPath(path, paint)
        // The crook in her right hand, its hook glowing with moonlight.
        val hx = cx + 30f * s
        val hy = y - 8f * s - casting * 20f * s
        stroke.strokeWidth = 9f * s
        stroke.color = 0xFF9AB0F0.toInt()
        c.drawLine(cx + 14f * s, y - 34f * s, hx, hy, stroke)
        stroke.strokeWidth = 5f * s
        stroke.color = 0xFF8A6A48.toInt()
        c.drawLine(hx + 4f * s, hy + 60f * s, hx + 4f * s, hy - 70f * s, stroke)
        path.reset()
        path.moveTo(hx + 4f * s, hy - 70f * s)
        path.cubicTo(hx + 4f * s, hy - 96f * s, hx + 34f * s, hy - 96f * s, hx + 32f * s, hy - 74f * s)
        c.drawPath(path, stroke)
        glow(c, hx + 18f * s, hy - 86f * s, 22f * s, 0xFFE8F0FF.toInt(), 0.35f + 0.25f * sin(time * 2.4f) + casting * 0.4f)
        paint.color = SKIN
        c.drawCircle(hx, hy, 6f * s, paint)
        // Left arm counting on the fingers.
        stroke.strokeWidth = 9f * s
        stroke.color = 0xFF9AB0F0.toInt()
        c.drawLine(cx - 14f * s, y - 34f * s, cx - 34f * s, y - 2f * s, stroke)
        paint.color = SKIN
        c.drawCircle(cx - 34f * s, y - 2f * s, 6f * s, paint)
        // Face, braids and a bonnet.
        paint.color = 0xFFE0B060.toInt()
        c.drawRoundRect(cx - 22f * s, y - 64f * s, cx - 14f * s, y - 26f * s, 4f * s, 4f * s, paint)
        c.drawRoundRect(cx + 14f * s, y - 64f * s, cx + 22f * s, y - 26f * s, 4f * s, 4f * s, paint)
        paint.color = SKIN
        c.drawCircle(cx, y - 58f * s, 17f * s, paint)
        paint.color = 0x55FF8AA0
        c.drawCircle(cx - 9f * s, y - 52f * s, 4f * s, paint)
        c.drawCircle(cx + 9f * s, y - 52f * s, 4f * s, paint)
        closedEye(c, cx - 6f * s, y - 60f * s, 4f * s, s, 0xFF3A2A50.toInt())
        closedEye(c, cx + 6f * s, y - 60f * s, 4f * s, s, 0xFF3A2A50.toInt())
        paint.color = 0xFFF4F6FF.toInt()
        c.drawArc(cx - 26f * s, y - 86f * s, cx + 26f * s, y - 42f * s, 180f, 180f, true, paint)
        stroke.strokeWidth = 3f * s
        stroke.color = 0xFF9AB0F0.toInt()
        c.drawArc(cx - 26f * s, y - 86f * s, cx + 26f * s, y - 42f * s, 180f, 180f, false, stroke)
    }

    // ------------------------------------------------------------------
    // 75. The Giant Teddy: patched fur, button eyes and a seam down his belly.
    // ------------------------------------------------------------------

    private fun teddy(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s) * 0.6f
        val squeeze = 1f + 0.05f * sin(time * 2f) + ch(pose) * 0.08f
        val fur = 0xFFA06A3C.toInt()
        val dark = 0xFF6A4220.toInt()
        // Legs.
        paint.color = fur
        c.drawOval(cx - 58f * s, y + 30f * s, cx - 14f * s, y + 72f * s, paint)
        c.drawOval(cx + 14f * s, y + 30f * s, cx + 58f * s, y + 72f * s, paint)
        paint.color = 0xFFE8C090.toInt()
        c.drawOval(cx - 50f * s, y + 44f * s, cx - 24f * s, y + 68f * s, paint)
        c.drawOval(cx + 24f * s, y + 44f * s, cx + 50f * s, y + 68f * s, paint)
        // The round body with a lighter belly.
        paint.shader = RadialGradient(cx - 14f * s, y - 20f * s, 90f * s, 0xFFC08A50.toInt(), dark, Shader.TileMode.CLAMP)
        c.drawOval(cx - 56f * s * squeeze, y - 48f * s, cx + 56f * s * squeeze, y + 52f * s, paint)
        paint.shader = null
        paint.color = 0xFFE8C090.toInt()
        c.drawOval(cx - 32f * s, y - 26f * s, cx + 32f * s, y + 40f * s, paint)
        // A patch and the seam down the middle (stitches).
        paint.color = 0xFF8AA0D8.toInt()
        c.drawRect(cx + 30f * s, y - 30f * s, cx + 48f * s, y - 12f * s, paint)
        stroke.strokeWidth = 2f * s
        stroke.color = 0xFF3A2410.toInt()
        c.drawLine(cx, y - 24f * s, cx, y + 38f * s, stroke)
        for (i in 0 until 7) {
            val sy = y - 20f * s + i * 9f * s
            c.drawLine(cx - 5f * s, sy, cx + 5f * s, sy + 3f * s, stroke)
        }
        // Arms reaching out for a hug.
        val reach = casting * 20f * s + ch(pose) * 26f * s
        paint.color = fur
        c.drawOval(cx - 84f * s - reach, y - 34f * s, cx - 40f * s, y + 2f * s, paint)
        c.drawOval(cx + 40f * s, y - 34f * s, cx + 84f * s + reach, y + 2f * s, paint)
        // The head: round ears, a muzzle, mismatched button eyes.
        val hy = y - 74f * s
        paint.color = fur
        c.drawCircle(cx - 32f * s, hy - 26f * s, 15f * s, paint)
        c.drawCircle(cx + 32f * s, hy - 26f * s, 15f * s, paint)
        paint.color = 0xFFE8C090.toInt()
        c.drawCircle(cx - 32f * s, hy - 26f * s, 8f * s, paint)
        c.drawCircle(cx + 32f * s, hy - 26f * s, 8f * s, paint)
        paint.shader = RadialGradient(cx - 10f * s, hy - 12f * s, 50f * s, 0xFFC08A50.toInt(), fur, Shader.TileMode.CLAMP)
        c.drawCircle(cx, hy, 36f * s, paint)
        paint.shader = null
        paint.color = 0xFFE8C090.toInt()
        c.drawOval(cx - 16f * s, hy + 2f * s, cx + 16f * s, hy + 26f * s, paint)
        paint.color = 0xFF2A1810.toInt()
        c.drawOval(cx - 6f * s, hy + 4f * s, cx + 6f * s, hy + 11f * s, paint)
        stroke.strokeWidth = 2.5f * s
        stroke.color = 0xFF2A1810.toInt()
        c.drawArc(cx - 8f * s, hy + 8f * s, cx + 8f * s, hy + 20f * s, 20f, 140f, false, stroke)
        // A black button eye and a blue one, sewn on with crossed threads.
        for ((ex, col) in listOf(-14f to 0xFF141018.toInt(), 14f to 0xFF3A5AB0.toInt())) {
            paint.color = col
            c.drawCircle(cx + ex * s, hy - 8f * s, 7f * s, paint)
            stroke.strokeWidth = 1.5f * s
            stroke.color = 0xFFE8E0D0.toInt()
            c.drawLine(cx + (ex - 3f) * s, hy - 11f * s, cx + (ex + 3f) * s, hy - 5f * s, stroke)
            c.drawLine(cx + (ex + 3f) * s, hy - 11f * s, cx + (ex - 3f) * s, hy - 5f * s, stroke)
        }
        // A ribbon bow at the neck.
        paint.color = 0xFFFF6A9A.toInt()
        for (side in listOf(-1f, 1f)) {
            path.reset()
            path.moveTo(cx, y - 40f * s)
            path.lineTo(cx + side * 20f * s, y - 50f * s)
            path.lineTo(cx + side * 20f * s, y - 30f * s)
            path.close()
            c.drawPath(path, paint)
        }
        c.drawCircle(cx, y - 40f * s, 5f * s, paint)
    }

    // ------------------------------------------------------------------
    // 76. The Dancer of Day and Night: a dress half sun-gold, half moon-blue, spinning.
    // ------------------------------------------------------------------

    private fun dancer(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val y = cy + bob(time, s)
        val spin = sin(time * 1.4f)
        // The orbiting sun and moon.
        val ang = time * 0.9f
        val ox = cos(ang) * 64f * s
        val oy = sin(ang) * 18f * s
        val back = sin(ang) < 0f
        if (back) { sun(c, cx + ox, y - 70f * s + oy, 11f * s, time); crescent(c, cx - ox, y - 70f * s - oy, 12f * s, MOON) }
        // Legs on tiptoe.
        stroke.strokeWidth = 7f * s
        stroke.color = 0xFFF0D8D0.toInt()
        c.drawLine(cx - 6f * s, y + 30f * s, cx - 10f * s, y + 70f * s, stroke)
        c.drawLine(cx + 6f * s, y + 30f * s, cx + 22f * s + spin * 6f * s, y + 60f * s, stroke)
        // The tutu: two halves that swap sides as she spins.
        val w = 54f * s * (0.85f + 0.15f * kotlin.math.abs(spin))
        for (side in listOf(-1f, 1f)) {
            val dayHalf = (side * spin) >= 0f
            path.reset()
            path.moveTo(cx, y - 4f * s)
            path.lineTo(cx + side * w, y + 26f * s)
            path.quadTo(cx + side * w * 0.5f, y + 40f * s, cx, y + 34f * s)
            path.close()
            paint.shader = LinearGradient(cx, y, cx + side * w, y + 30f * s,
                if (dayHalf) 0xFFFFE08A.toInt() else 0xFF5A6AD8.toInt(), if (dayHalf) 0xFFFF9A30.toInt() else 0xFF1E2470.toInt(), Shader.TileMode.CLAMP)
            c.drawPath(path, paint)
            paint.shader = null
        }
        stars(c, cx - w, y + 4f * s, cx + w, y + 34f * s, s, time, 6)
        // Bodice, split gold and blue.
        paint.color = SUN
        c.drawRect(cx - 14f * s, y - 40f * s, cx, y + 2f * s, paint)
        paint.color = 0xFF3A4AB8.toInt()
        c.drawRect(cx, y - 40f * s, cx + 14f * s, y + 2f * s, paint)
        // Arms raised in an arch over the head.
        val lift = casting * 10f * s
        stroke.strokeWidth = 6f * s
        stroke.color = 0xFFF0D8D0.toInt()
        path.reset()
        path.moveTo(cx - 12f * s, y - 36f * s)
        path.quadTo(cx - 40f * s, y - 70f * s - lift, cx - 6f * s, y - 96f * s - lift)
        c.drawPath(path, stroke)
        path.reset()
        path.moveTo(cx + 12f * s, y - 36f * s)
        path.quadTo(cx + 40f * s, y - 70f * s - lift, cx + 6f * s, y - 96f * s - lift)
        c.drawPath(path, stroke)
        // The head in a bun, half lit.
        paint.color = 0xFFF0D8D0.toInt()
        c.drawCircle(cx, y - 54f * s, 14f * s, paint)
        paint.color = 0x332A2A6A
        c.drawArc(cx - 14f * s, y - 68f * s, cx + 14f * s, y - 40f * s, -90f, 180f, true, paint)
        paint.color = 0xFF2A1A30.toInt()
        c.drawCircle(cx, y - 72f * s, 8f * s, paint)
        closedEye(c, cx - 5f * s, y - 56f * s, 3.5f * s, s, 0xFF2A1A30.toInt())
        closedEye(c, cx + 5f * s, y - 56f * s, 3.5f * s, s, 0xFF2A1A30.toInt())
        if (!back) { sun(c, cx + ox, y - 70f * s + oy, 11f * s, time); crescent(c, cx - ox, y - 70f * s - oy, 12f * s, MOON) }
    }

    // ------------------------------------------------------------------
    // 77. The Shadow Under the Bed: a child's bed, and glowing eyes and long fingers beneath it.
    // ------------------------------------------------------------------

    private fun underBed(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + 20f * s
        val lunge = casting + ch(pose)
        // The darkness under the bed.
        glow(c, cx, y + 30f * s, 110f * s, 0xFF0A0614.toInt(), 0.9f)
        paint.color = 0xFF07040C.toInt()
        c.drawOval(cx - 84f * s, y + 6f * s, cx + 84f * s, y + 60f * s, paint)
        // Long fingers creeping out over the floor.
        stroke.color = 0xFF14101E.toInt()
        for (side in listOf(-1f, 1f)) for (i in 0 until 3) {
            stroke.strokeWidth = (5f - i) * s
            val bx = cx + side * (30f + i * 14f) * s
            val reach = (18f + lunge * 26f + sin(time * 2f + i) * 4f) * s
            path.reset()
            path.moveTo(bx, y + 40f * s)
            path.quadTo(bx + side * reach * 0.6f, y + 50f * s, bx + side * reach, y + 62f * s + i * 3f * s)
            c.drawPath(path, stroke)
        }
        // Two (or four) glowing eyes peeking out.
        val blink = if ((time % 4f) < 0.15f) 0.2f else 1f
        for ((ex, ey, r) in listOf(Triple(-18f, 30f, 7f), Triple(18f, 30f, 7f), Triple(-46f, 40f, 4f), Triple(46f, 40f, 4f))) {
            val k = if (r > 5f) 1f else 0.3f + 0.7f * lunge
            glow(c, cx + ex * s, y + ey * s, r * 3.4f * s, 0xFFB070FF.toInt(), 0.5f * k)
            paint.color = a(0xFFF0E0FF.toInt(), k)
            c.drawOval(cx + (ex - r) * s, y + (ey - r * blink) * s, cx + (ex + r) * s, y + (ey + r * blink) * s, paint)
            paint.color = 0xFF1A0A2A.toInt()
            c.drawCircle(cx + ex * s, y + ey * s, r * 0.35f * s * blink, paint)
        }
        // The bed: wooden legs and frame, a quilt, a pillow.
        paint.color = 0xFF5A3A28.toInt()
        c.drawRect(cx - 86f * s, y - 10f * s, cx - 76f * s, y + 40f * s, paint)
        c.drawRect(cx + 76f * s, y - 10f * s, cx + 86f * s, y + 40f * s, paint)
        c.drawRoundRect(cx - 90f * s, y - 70f * s, cx - 74f * s, y + 8f * s, 6f * s, 6f * s, paint)
        paint.shader = LinearGradient(cx - 80f * s, y - 30f * s, cx + 80f * s, y, 0xFF6A5AC8.toInt(), 0xFF3A2A88.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(cx - 80f * s, y - 34f * s, cx + 84f * s, y + 8f * s, 10f * s, 10f * s, paint)
        paint.shader = null
        // Quilt squares.
        stroke.strokeWidth = 1.5f * s
        stroke.color = 0x55FFFFFF
        for (i in 1 until 6) c.drawLine(cx - 80f * s + i * 27f * s, y - 32f * s, cx - 80f * s + i * 27f * s, y + 6f * s, stroke)
        c.drawLine(cx - 78f * s, y - 14f * s, cx + 82f * s, y - 14f * s, stroke)
        paint.color = 0xFFF0ECFF.toInt()
        c.drawRoundRect(cx - 72f * s, y - 52f * s, cx - 30f * s, y - 30f * s, 10f * s, 10f * s, paint)
        // A thin shadow tendril curls over the edge of the quilt.
        stroke.strokeWidth = 6f * s
        stroke.color = 0xEE0E0A18.toInt()
        val tip = lunge * 30f * s
        path.reset()
        path.moveTo(cx + 60f * s, y + 8f * s)
        path.cubicTo(cx + 74f * s, y - 30f * s - tip, cx + 40f * s, y - 54f * s - tip, cx + 28f * s + sin(time * 2.4f) * 6f * s, y - 40f * s - tip)
        c.drawPath(path, stroke)
    }

    // ------------------------------------------------------------------
    // 78. The Nightmare King: a pale mask, a crown of crescent moons, a cloak full of stars.
    // ------------------------------------------------------------------

    private fun nightmareKing(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s)
        val charge = ch(pose)
        glow(c, cx, y - 10f * s, 120f * s, LAVENDER, 0.14f + 0.2f * charge)
        // The cloak, rippling at the hem.
        path.reset()
        path.moveTo(cx - 30f * s, y - 46f * s)
        path.lineTo(cx + 30f * s, y - 46f * s)
        path.lineTo(cx + 62f * s, y + 60f * s)
        for (i in 0..6) {
            val hx = cx + 62f * s - i * (124f / 6f) * s
            path.lineTo(hx, y + 70f * s + sin(time * 3f + i) * 5f * s)
        }
        path.lineTo(cx - 62f * s, y + 60f * s)
        path.close()
        paint.shader = LinearGradient(cx, y - 46f * s, cx, y + 70f * s, 0xFF2A1A50.toInt(), 0xFF0A0618.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        stars(c, cx - 50f * s, y - 30f * s, cx + 50f * s, y + 60f * s, s, time, 22)
        // A high collar.
        paint.color = 0xFF3A2470.toInt()
        for (side in listOf(-1f, 1f)) {
            path.reset()
            path.moveTo(cx + side * 10f * s, y - 46f * s)
            path.lineTo(cx + side * 44f * s, y - 86f * s)
            path.lineTo(cx + side * 36f * s, y - 40f * s)
            path.close()
            c.drawPath(path, paint)
        }
        // The scepter topped with an eye.
        val hx = cx + 46f * s
        val hy = y - 10f * s - casting * 26f * s
        stroke.strokeWidth = 11f * s
        stroke.color = 0xFF2A1A50.toInt()
        c.drawLine(cx + 26f * s, y - 40f * s, hx, hy, stroke)
        stroke.strokeWidth = 4f * s
        stroke.color = 0xFFC8B8E8.toInt()
        c.drawLine(hx + 6f * s, hy + 60f * s, hx + 6f * s, hy - 46f * s, stroke)
        glow(c, hx + 6f * s, hy - 54f * s, 26f * s, LAVENDER, 0.5f + 0.4f * charge)
        paint.color = 0xFFF0E8FF.toInt()
        c.drawOval(hx - 4f * s, hy - 60f * s, hx + 16f * s, hy - 48f * s, paint)
        paint.color = 0xFF8A2AC8.toInt()
        c.drawCircle(hx + 6f * s + sin(time) * 2f * s, hy - 54f * s, 4f * s, paint)
        stroke.strokeWidth = 11f * s
        stroke.color = 0xFF2A1A50.toInt()
        c.drawLine(cx - 26f * s, y - 40f * s, cx - 52f * s, y + 2f * s, stroke)
        // The pale mask with hollow eyes and a thin smile.
        paint.shader = RadialGradient(cx - 6f * s, y - 70f * s, 30f * s, 0xFFFFFFFF.toInt(), 0xFFC8C0D8.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - 19f * s, y - 86f * s, cx + 19f * s, y - 40f * s, paint)
        paint.shader = null
        paint.color = 0xFF0A0414.toInt()
        c.drawOval(cx - 13f * s, y - 72f * s, cx - 3f * s, y - 62f * s, paint)
        c.drawOval(cx + 3f * s, y - 72f * s, cx + 13f * s, y - 62f * s, paint)
        glow(c, cx - 8f * s, y - 67f * s, 8f * s, 0xFFB070FF.toInt(), 0.7f + 0.3f * charge)
        glow(c, cx + 8f * s, y - 67f * s, 8f * s, 0xFFB070FF.toInt(), 0.7f + 0.3f * charge)
        stroke.strokeWidth = 2f * s
        stroke.color = 0xFF2A1A40.toInt()
        c.drawArc(cx - 9f * s, y - 60f * s, cx + 9f * s, y - 48f * s, 20f, 140f, false, stroke)
        // A crown of crescent moons.
        for (i in -2..2) {
            val mx = cx + i * 11f * s
            val my = y - 94f * s - (2 - kotlin.math.abs(i)) * 5f * s
            crescent(c, mx, my, 6f * s, MOON)
        }
        paint.color = 0xFFC8A0FF.toInt()
        c.drawRect(cx - 24f * s, y - 90f * s, cx + 24f * s, y - 84f * s, paint)
    }

    // ------------------------------------------------------------------
    // Mega: the Endless Dream, a sleeping crescent moon in a nightcap among dream bubbles.
    // ------------------------------------------------------------------

    private fun sleeper(c: Canvas, cx: Float, y: Float, s: Float, time: Float, casting: Float, charge: Float) {
        glow(c, cx, y, 210f * s, LAVENDER, 0.18f + 0.2f * charge)
        // Dream bubbles drifting around it.
        for (i in 0 until 7) {
            val ang = time * 0.35f + i * 0.9f
            val bx = cx + cos(ang) * (130f + (i % 3) * 12f) * s
            val by = y + sin(ang * 1.3f) * 80f * s
            val r = (10f + (i % 4) * 5f) * s
            paint.color = a(0xFFE0D0FF.toInt(), 0.18f)
            c.drawCircle(bx, by, r, paint)
            stroke.strokeWidth = 1.5f * s
            stroke.color = a(0xFFFFFFFF.toInt(), 0.5f)
            c.drawCircle(bx, by, r, stroke)
            paint.color = a(0xFFFFFFFF.toInt(), 0.7f)
            c.drawCircle(bx - r * 0.4f, by - r * 0.4f, r * 0.18f, paint)
        }
        // The great crescent moon.
        val r = 110f * s
        path.reset()
        path.addCircle(cx, y, r, Path.Direction.CW)
        val cut = Path().apply { addCircle(cx + r * 0.55f, y - r * 0.2f, r * 0.82f, Path.Direction.CW) }
        path.op(cut, Path.Op.DIFFERENCE)
        paint.shader = RadialGradient(cx - r * 0.5f, y - r * 0.2f, r * 1.4f, 0xFFFFFBE8.toInt(), 0xFFD8C890.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        // Craters.
        paint.color = 0x33A08A50
        c.drawCircle(cx - r * 0.72f, y + r * 0.25f, r * 0.09f, paint)
        c.drawCircle(cx - r * 0.55f, y + r * 0.62f, r * 0.06f, paint)
        c.drawCircle(cx - r * 0.82f, y - r * 0.2f, r * 0.05f, paint)
        // The face on the inner curve: a sleeping eye that opens when it attacks.
        val ex = cx - r * 0.42f
        val ey = y - r * 0.05f
        val open = (casting + charge).coerceIn(0f, 1f)
        if (open > 0.15f) {
            paint.color = 0xFFFFFFFF.toInt()
            c.drawOval(ex - 18f * s, ey - 12f * s * open, ex + 18f * s, ey + 12f * s * open, paint)
            paint.color = 0xFF6A2AC8.toInt()
            c.drawCircle(ex + 3f * s, ey, 8f * s * open, paint)
            glow(c, ex, ey, 30f * s, 0xFFB070FF.toInt(), 0.6f * open)
        } else closedEye(c, ex, ey, 18f * s, s * 1.6f, 0xFF6A5A30.toInt())
        paint.color = 0x55FF8AA0
        c.drawCircle(ex + 4f * s, ey + 26f * s, 10f * s, paint)
        stroke.strokeWidth = 3f * s
        stroke.color = 0xFF6A5A30.toInt()
        c.drawArc(ex - 6f * s, ey + 30f * s, ex + 18f * s, ey + 46f * s, 0f, 160f, false, stroke)
        // The long nightcap draped over the top horn.
        path.reset()
        path.moveTo(cx - r * 0.1f, y - r * 0.98f)
        path.quadTo(cx + r * 0.5f, y - r * 1.3f, cx + r * 0.95f, y - r * 0.7f + sin(time * 1.2f) * 6f * s)
        path.quadTo(cx + r * 0.45f, y - r * 0.95f, cx + r * 0.32f, y - r * 0.72f)
        path.close()
        paint.shader = LinearGradient(cx, y - r, cx + r, y - r * 0.6f, 0xFF4A3A90.toInt(), 0xFF8A7AD8.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        paint.color = 0xFFF0ECFF.toInt()
        c.drawCircle(cx + r * 0.95f, y - r * 0.7f + sin(time * 1.2f) * 6f * s, 12f * s, paint)
        stars(c, cx - 180f * s, y - 120f * s, cx + 180f * s, y + 120f * s, s, time, 24)
        zzz(c, cx + r * 0.1f, y - r * 0.2f, s * 1.6f, time)
    }
}
