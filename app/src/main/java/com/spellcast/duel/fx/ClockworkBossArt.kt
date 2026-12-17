package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.game.Boss
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Procedural portraits of chapter 10, the Clockwork Factory: brass, steam and springs. */
object ClockworkBossArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val addStroke = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val rect = RectF()

    private const val BRASS = 0xFFC89A48.toInt()
    private const val BRASS_DARK = 0xFF7A5A24.toInt()
    private const val IRON = 0xFF5A5C64.toInt()
    private const val IRON_DARK = 0xFF2A2C32.toInt()

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) = WizardArt.glowSprite(c, x, y, r, color, a)
    private fun ch(p: BossPose) = if (p.charging) p.charge else 0f
    private fun bob(time: Float, s: Float) = sin(time * 2.1f) * 4f * s
    private fun darken(c: Int, t: Float) = WizardArt.darken(c, t)
    private fun a(c: Int, k: Float) = ParticleSystem.withAlpha(c, k.coerceIn(0f, 1f))

    fun draw(c: Canvas, boss: Boss, cx: Float, cy: Float, s: Float, time: Float, hit: Float, casting: Float, pose: BossPose): Boolean {
        when (boss) {
            Boss.TINKER -> tinker(c, cx, cy, s, time, casting)
            Boss.STEAM_GOLEM -> steamGolem(c, cx, cy, s, time, casting, pose)
            Boss.MUSIC_BOX -> musicBox(c, cx, cy, s, time, casting)
            Boss.FORGEMASTER -> forgemaster(c, cx, cy, s, time, casting, pose)
            Boss.CUCKOO_OWL -> cuckoo(c, cx, cy, s, time, casting, pose)
            Boss.GRAND_CLOCKMAKER -> clockmaker(c, cx, cy, s, time, casting)
            Boss.MEGA_CLOCKWORK -> {
                val ms = s * MegaBossArt.SCALE
                val y = cy + MegaBossArt.DROP * s + 14f * ms + sin(time * 1.3f) * 5f * ms
                engineHeart(c, cx, y, ms, time, casting, ch(pose))
                if (pose.enraged) glow(c, cx, y, 170f * ms, 0xFFFF3030.toInt(), 0.18f + 0.1f * sin(time * 9f))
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
        Boss.STEAM_GOLEM, Boss.FORGEMASTER -> 1.3f
        Boss.CUCKOO_OWL, Boss.GRAND_CLOCKMAKER -> 1.25f
        else -> null
    }

    // ------------------------------------------------------------------
    // Shared pieces
    // ------------------------------------------------------------------

    fun gear(c: Canvas, x: Float, y: Float, r: Float, deg: Float, color: Int, teeth: Int = 10) {
        c.save()
        c.rotate(deg, x, y)
        paint.color = color
        val step = 360f / teeth
        for (i in 0 until teeth) {
            c.save()
            c.rotate(i * step, x, y)
            c.drawRect(x - r * 0.16f, y - r * 1.25f, x + r * 0.16f, y - r * 0.8f, paint)
            c.restore()
        }
        c.drawCircle(x, y, r, paint)
        paint.color = darken(color, 0.45f)
        c.drawCircle(x, y, r * 0.3f, paint)
        c.restore()
    }

    private fun rivets(c: Canvas, x0: Float, x1: Float, y: Float, n: Int, r: Float) {
        paint.color = 0xFFB8BCC4.toInt()
        for (i in 0 until n) c.drawCircle(x0 + (x1 - x0) * i / (n - 1).coerceAtLeast(1), y, r, paint)
    }

    private fun clockFace(c: Canvas, x: Float, y: Float, r: Float, time: Float, speed: Float, rim: Int, face: Int) {
        paint.color = rim
        c.drawCircle(x, y, r * 1.12f, paint)
        paint.color = face
        c.drawCircle(x, y, r, paint)
        stroke.color = 0xFF2A2018.toInt()
        for (i in 0 until 12) {
            val an = i * 0.5236f
            stroke.strokeWidth = if (i % 3 == 0) r * 0.08f else r * 0.04f
            c.drawLine(x + cos(an) * r * 0.78f, y + sin(an) * r * 0.78f, x + cos(an) * r * 0.92f, y + sin(an) * r * 0.92f, stroke)
        }
        val m = time * speed
        stroke.strokeWidth = r * 0.07f
        c.drawLine(x, y, x + cos(m - 1.571f) * r * 0.75f, y + sin(m - 1.571f) * r * 0.75f, stroke)
        stroke.strokeWidth = r * 0.1f
        c.drawLine(x, y, x + cos(m / 12f - 1.571f) * r * 0.5f, y + sin(m / 12f - 1.571f) * r * 0.5f, stroke)
        paint.color = 0xFF2A2018.toInt()
        c.drawCircle(x, y, r * 0.08f, paint)
    }

    // ------------------------------------------------------------------
    // 55. The Tinker: a young inventor with goggles, a wrench and a wind-up key on his back.
    // ------------------------------------------------------------------

    private fun tinker(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val b = Boss.TINKER
        val y = cy + bob(time, s)
        // The backpack with a big turning key, behind the body.
        paint.color = 0xFF6A4A2A.toInt()
        rect.set(cx - 34f * s, y - 20f * s, cx - 6f * s, y + 18f * s)
        c.drawRoundRect(rect, 6f * s, 6f * s, paint)
        val turn = cos(time * 4f)
        stroke.strokeWidth = 5f * s
        stroke.color = BRASS
        c.drawLine(cx - 34f * s, y - 2f * s, cx - 52f * s, y - 2f * s, stroke)
        c.drawLine(cx - 52f * s, y - 2f * s - 14f * s * turn, cx - 52f * s, y - 2f * s + 14f * s * turn, stroke)
        gear(c, cx - 30f * s, y - 30f * s, 9f * s, time * 90f, BRASS)
        WizardArt.draw(c, cx, cy, s, b.robe, b.glow, time, 0f, casting)
        // Goggles over the glowing eyes.
        for (side in listOf(-1f, 1f)) {
            paint.color = BRASS
            c.drawCircle(cx + side * 6.5f * s, y - 27f * s, 6.5f * s, paint)
            paint.color = 0xFF2A4A5A.toInt()
            c.drawCircle(cx + side * 6.5f * s, y - 27f * s, 4.5f * s, paint)
            glow(c, cx + side * 6.5f * s, y - 27f * s, 9f * s, b.glow, 0.8f)
        }
        stroke.strokeWidth = 2f * s
        stroke.color = 0xFF3A2A1A.toInt()
        c.drawLine(cx - 15f * s, y - 27f * s, cx - 13f * s, y - 27f * s, stroke)
        c.drawLine(cx + 13f * s, y - 27f * s, cx + 15f * s, y - 27f * s, stroke)
        // A big wrench in the free hand, lifted when casting.
        val wx = cx - 40f * s
        val wy = y + 14f * s - casting * 18f * s
        c.save()
        c.rotate(-30f - casting * 30f, wx, wy)
        paint.color = 0xFFB8BCC8.toInt()
        c.drawRect(wx - 3f * s, wy - 30f * s, wx + 3f * s, wy + 6f * s, paint)
        c.drawCircle(wx, wy - 32f * s, 8f * s, paint)
        paint.color = darken(b.robe, 0.6f)
        c.drawRect(wx - 3f * s, wy - 42f * s, wx + 3f * s, wy - 32f * s, paint)
        c.restore()
    }

    // ------------------------------------------------------------------
    // 56. The Steam Golem: a walking boiler with a chimney and a glowing firebox.
    // ------------------------------------------------------------------

    private fun steamGolem(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val b = Boss.STEAM_GOLEM
        val y = cy + sin(time * 1.6f) * 3f * s
        val heat = 0.4f + 0.6f * ch(pose) + casting * 0.3f
        glow(c, cx, y, 150f * s, 0xFFFF8A3A.toInt(), 0.1f + 0.2f * heat)
        // Legs.
        paint.color = IRON_DARK
        c.drawRect(cx - 36f * s, y + 40f * s, cx - 14f * s, y + 66f * s, paint)
        c.drawRect(cx + 14f * s, y + 40f * s, cx + 36f * s, y + 66f * s, paint)
        // Arms: thick pipes with pistons.
        for (side in listOf(-1f, 1f)) {
            stroke.strokeWidth = 16f * s
            stroke.color = IRON
            val hx = cx + side * 86f * s
            val hy = y + 30f * s - (if (side > 0f) casting * 40f * s else 0f)
            c.drawLine(cx + side * 50f * s, y - 20f * s, hx, hy, stroke)
            paint.color = IRON_DARK
            c.drawCircle(hx, hy, 14f * s, paint)
        }
        // The boiler body.
        paint.shader = LinearGradient(cx - 55f * s, y, cx + 55f * s, y, 0xFF3A3C44.toInt(), 0xFF8A8C94.toInt(), Shader.TileMode.MIRROR)
        rect.set(cx - 55f * s, y - 60f * s, cx + 55f * s, y + 48f * s)
        c.drawRoundRect(rect, 26f * s, 26f * s, paint)
        paint.shader = null
        for (i in 0 until 3) rivets(c, cx - 46f * s, cx + 46f * s, y - 40f * s + i * 36f * s, 7, 2.2f * s)
        // The firebox window.
        paint.color = 0xFF1A0A04.toInt()
        rect.set(cx - 22f * s, y - 2f * s, cx + 22f * s, y + 30f * s)
        c.drawRoundRect(rect, 6f * s, 6f * s, paint)
        paint.shader = RadialGradient(cx, y + 18f * s, 26f * s, 0xFFFFE070.toInt(), 0xFFFF3A10.toInt(), Shader.TileMode.CLAMP)
        rect.set(cx - 18f * s, y + 2f * s, cx + 18f * s, y + 26f * s)
        c.drawRoundRect(rect, 4f * s, 4f * s, paint)
        paint.shader = null
        glow(c, cx, y + 14f * s, 60f * s, 0xFFFF7A2A.toInt(), 0.4f + 0.4f * heat)
        stroke.strokeWidth = 2.5f * s
        stroke.color = IRON_DARK
        for (i in -1..1) c.drawLine(cx + i * 9f * s, y + 2f * s, cx + i * 9f * s, y + 26f * s, stroke)
        // The pressure dial.
        clockFace(c, cx + 30f * s, y - 34f * s, 11f * s, 0f, 0f, BRASS, 0xFFF0E8D8.toInt())
        val needle = -2.4f + heat * 2.8f
        stroke.strokeWidth = 2f * s
        stroke.color = 0xFFD02A1A.toInt()
        c.drawLine(cx + 30f * s, y - 34f * s, cx + 30f * s + cos(needle) * 9f * s, y - 34f * s + sin(needle) * 9f * s, stroke)
        // Head: a riveted dome with a visor slit.
        paint.color = IRON
        c.drawCircle(cx - 8f * s, y - 70f * s, 22f * s, paint)
        paint.color = 0xFF0A0A0E.toInt()
        c.drawRect(cx - 24f * s, y - 74f * s, cx + 8f * s, y - 66f * s, paint)
        glow(c, cx - 8f * s, y - 70f * s, 26f * s, b.glow, 0.7f + heat * 0.3f)
        // The chimney.
        paint.color = IRON_DARK
        c.drawRect(cx + 20f * s, y - 96f * s, cx + 36f * s, y - 56f * s, paint)
        c.drawRect(cx + 16f * s, y - 102f * s, cx + 40f * s, y - 94f * s, paint)
        for (i in 0 until 3) {
            val k = (time * 0.7f + i / 3f) % 1f
            paint.color = a(0xFFE8F0F8.toInt(), 0.6f * (1f - k))
            c.drawCircle(cx + 28f * s + k * 20f * s, y - 104f * s - k * 50f * s, (8f + k * 16f) * s, paint)
        }
    }

    // ------------------------------------------------------------------
    // 57. The Music Box Dancer: a brass ballerina spinning on an open music box.
    // ------------------------------------------------------------------

    private fun musicBox(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val b = Boss.MUSIC_BOX
        val y = cy
        glow(c, cx, y - 20f * s, 140f * s, b.glow, 0.18f + casting * 0.2f)
        // The box.
        paint.color = 0xFF6A2A3A.toInt()
        rect.set(cx - 56f * s, y + 26f * s, cx + 56f * s, y + 64f * s)
        c.drawRoundRect(rect, 6f * s, 6f * s, paint)
        stroke.strokeWidth = 3f * s
        stroke.color = BRASS
        c.drawRoundRect(rect, 6f * s, 6f * s, stroke)
        c.drawLine(cx - 56f * s, y + 36f * s, cx + 56f * s, y + 36f * s, stroke)
        // The open lid behind her.
        paint.color = 0xFF5A2030.toInt()
        path.rewind()
        path.moveTo(cx - 56f * s, y + 26f * s); path.lineTo(cx - 50f * s, y - 40f * s)
        path.lineTo(cx + 50f * s, y - 40f * s); path.lineTo(cx + 56f * s, y + 26f * s); path.close()
        c.drawPath(path, paint)
        paint.color = 0x33FFFFFF
        rect.set(cx - 42f * s, y - 32f * s, cx + 42f * s, y + 18f * s)
        c.drawRoundRect(rect, 4f * s, 4f * s, paint)
        // The turning key on the side.
        val turn = cos(time * 3f)
        stroke.strokeWidth = 4f * s
        stroke.color = BRASS
        c.drawLine(cx + 56f * s, y + 45f * s, cx + 70f * s, y + 45f * s, stroke)
        c.drawLine(cx + 70f * s, y + 45f * s - 10f * s * turn, cx + 70f * s, y + 45f * s + 10f * s * turn, stroke)
        // The dancer: she spins (her width follows the turn).
        val spin = cos(time * 3.2f)
        val w = 0.55f + 0.45f * abs(spin)
        val dy = y - 8f * s
        // Pole and leg.
        stroke.strokeWidth = 3f * s
        stroke.color = 0xFFF0D8C8.toInt()
        c.drawLine(cx, y + 26f * s, cx, dy + 10f * s, stroke)
        c.drawLine(cx, dy + 12f * s, cx + 14f * s * spin, dy + 4f * s, stroke)
        // Tutu.
        paint.color = 0xFFFFC8E8.toInt()
        c.drawOval(cx - 30f * s * w, dy - 4f * s, cx + 30f * s * w, dy + 10f * s, paint)
        paint.color = 0xFFFFE6F4.toInt()
        c.drawOval(cx - 22f * s * w, dy - 6f * s, cx + 22f * s * w, dy + 4f * s, paint)
        // Body.
        paint.color = 0xFFFF9AC8.toInt()
        rect.set(cx - 8f * s * w, dy - 34f * s, cx + 8f * s * w, dy - 2f * s)
        c.drawRoundRect(rect, 6f * s, 6f * s, paint)
        // Arms raised in a circle over her head.
        stroke.strokeWidth = 3f * s
        stroke.color = 0xFFF0D8C8.toInt()
        rect.set(cx - 20f * s * w, dy - 70f * s, cx + 20f * s * w, dy - 30f * s)
        c.drawArc(rect, 180f, 180f, false, stroke)
        // Head with a bun, and glowing porcelain eyes.
        paint.color = 0xFFF8E8E0.toInt()
        c.drawCircle(cx, dy - 44f * s, 9f * s, paint)
        paint.color = 0xFF4A2A1A.toInt()
        c.drawCircle(cx, dy - 55f * s, 5f * s, paint)
        if (spin > -0.2f) {
            glow(c, cx - 3f * s * w, dy - 45f * s, 6f * s, b.glow, 0.9f)
            glow(c, cx + 3f * s * w, dy - 45f * s, 6f * s, b.glow, 0.9f)
        }
    }

    // ------------------------------------------------------------------
    // 58. The Forgemaster: a huge smith with a leather apron, a hammer and a glowing anvil.
    // ------------------------------------------------------------------

    private fun forgemaster(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val b = Boss.FORGEMASTER
        val y = cy + bob(time, s) * 0.5f
        val swing = (casting + ch(pose)).coerceIn(0f, 1f)
        glow(c, cx, y, 140f * s, b.glow, 0.15f + 0.15f * swing)
        // The anvil in front, hot metal on it.
        paint.color = IRON_DARK
        path.rewind()
        path.moveTo(cx + 18f * s, y + 30f * s); path.lineTo(cx + 92f * s, y + 30f * s)
        path.lineTo(cx + 80f * s, y + 42f * s); path.lineTo(cx + 66f * s, y + 42f * s)
        path.lineTo(cx + 70f * s, y + 62f * s); path.lineTo(cx + 40f * s, y + 62f * s)
        path.lineTo(cx + 44f * s, y + 42f * s); path.lineTo(cx + 26f * s, y + 42f * s); path.close()
        c.drawPath(path, paint)
        paint.color = 0xFFFFA040.toInt()
        c.drawRect(cx + 42f * s, y + 24f * s, cx + 70f * s, y + 30f * s, paint)
        glow(c, cx + 56f * s, y + 27f * s, 34f * s, 0xFFFF8A2A.toInt(), 0.7f)
        // Body: broad shoulders, apron.
        paint.color = 0xFF8A5A3A.toInt()
        path.rewind()
        path.moveTo(cx - 50f * s, y - 30f * s); path.lineTo(cx + 50f * s, y - 30f * s)
        path.lineTo(cx + 36f * s, y + 60f * s); path.lineTo(cx - 36f * s, y + 60f * s); path.close()
        c.drawPath(path, paint)
        paint.color = 0xFF4A2A18.toInt()
        rect.set(cx - 30f * s, y - 10f * s, cx + 30f * s, y + 58f * s)
        c.drawRoundRect(rect, 8f * s, 8f * s, paint)
        rivets(c, cx - 22f * s, cx + 22f * s, y - 4f * s, 4, 2f * s)
        // Head: bald with a big ember-lit beard.
        paint.color = 0xFFC08A6A.toInt()
        c.drawCircle(cx, y - 48f * s, 20f * s, paint)
        paint.color = 0xFF5A2A10.toInt()
        path.rewind()
        path.moveTo(cx - 18f * s, y - 44f * s)
        path.quadTo(cx, y - 2f * s, cx + 18f * s, y - 44f * s)
        path.close()
        c.drawPath(path, paint)
        glow(c, cx - 7f * s, y - 52f * s, 8f * s, b.glow, 1f)
        glow(c, cx + 7f * s, y - 52f * s, 8f * s, b.glow, 1f)
        // Arm and hammer: raised high while charging, down on the anvil otherwise.
        val ang = -0.4f - swing * 2.0f
        val sx = cx + 40f * s
        val sy = y - 24f * s
        val hx = sx + cos(ang) * 50f * s
        val hy = sy - sin(ang) * 50f * s * -1f
        stroke.strokeWidth = 14f * s
        stroke.color = 0xFFC08A6A.toInt()
        c.drawLine(sx, sy, hx, hy, stroke)
        stroke.strokeWidth = 6f * s
        stroke.color = 0xFF5A3A20.toInt()
        val tx = hx + cos(ang - 0.3f) * 30f * s
        val ty = hy + sin(ang - 0.3f) * 30f * s
        c.drawLine(hx, hy, tx, ty, stroke)
        c.save()
        c.rotate(Math.toDegrees((ang - 0.3f).toDouble()).toFloat(), tx, ty)
        paint.color = 0xFF6A6C74.toInt()
        c.drawRect(tx - 6f * s, ty - 16f * s, tx + 16f * s, ty + 16f * s, paint)
        c.restore()
        // The other arm on the hip.
        stroke.strokeWidth = 14f * s
        stroke.color = 0xFFC08A6A.toInt()
        c.drawLine(cx - 44f * s, y - 24f * s, cx - 60f * s, y + 10f * s, stroke)
    }

    // ------------------------------------------------------------------
    // 59. The Cuckoo Owl: a mechanical owl with clock-face eyes and a swinging pendulum.
    // ------------------------------------------------------------------

    private fun cuckoo(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val b = Boss.CUCKOO_OWL
        val y = cy + bob(time, s)
        glow(c, cx, y, 130f * s, b.glow, 0.15f + casting * 0.2f)
        // Pendulum.
        val sw = sin(time * 3f) * 0.4f
        stroke.strokeWidth = 3f * s
        stroke.color = BRASS
        c.drawLine(cx, y + 30f * s, cx + sin(sw) * 50f * s, y + 30f * s + cos(sw) * 50f * s, stroke)
        paint.color = BRASS
        c.drawCircle(cx + sin(sw) * 54f * s, y + 30f * s + cos(sw) * 54f * s, 9f * s, paint)
        // Wings (open wider when charging).
        val open = ch(pose) * 30f * s + casting * 14f * s
        for (side in listOf(-1f, 1f)) {
            paint.color = 0xFF6A4A28.toInt()
            path.rewind()
            path.moveTo(cx + side * 30f * s, y - 30f * s)
            path.quadTo(cx + side * (80f * s + open), y - 10f * s, cx + side * (60f * s + open), y + 40f * s)
            path.lineTo(cx + side * 30f * s, y + 30f * s)
            path.close()
            c.drawPath(path, paint)
            stroke.strokeWidth = 2f * s
            stroke.color = BRASS_DARK
            for (i in 0 until 3) c.drawLine(cx + side * 36f * s, y - 10f * s + i * 14f * s, cx + side * (56f * s + open), y + i * 14f * s, stroke)
        }
        // Body: a round wooden owl with brass feathers.
        paint.shader = RadialGradient(cx, y - 10f * s, 60f * s, 0xFF9A6A3A.toInt(), 0xFF4A3018.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - 40f * s, y - 70f * s, cx + 40f * s, y + 40f * s, paint)
        paint.shader = null
        paint.color = 0xFFD8B880.toInt()
        c.drawOval(cx - 22f * s, y - 12f * s, cx + 22f * s, y + 34f * s, paint)
        stroke.strokeWidth = 1.5f * s
        stroke.color = BRASS_DARK
        for (r in 0 until 3) for (i in -1..1) {
            rect.set(cx + i * 12f * s - 6f * s, y - 2f * s + r * 11f * s, cx + i * 12f * s + 6f * s, y + 8f * s + r * 11f * s)
            c.drawArc(rect, 0f, 180f, false, stroke)
        }
        // Ear tufts.
        paint.color = 0xFF4A3018.toInt()
        for (side in listOf(-1f, 1f)) {
            path.rewind()
            path.moveTo(cx + side * 16f * s, y - 62f * s)
            path.lineTo(cx + side * 34f * s, y - 86f * s)
            path.lineTo(cx + side * 34f * s, y - 56f * s)
            path.close()
            c.drawPath(path, paint)
        }
        // Clock-face eyes with ticking hands.
        clockFace(c, cx - 16f * s, y - 38f * s, 13f * s, time, 3f, BRASS, 0xFFFFF4D8.toInt())
        clockFace(c, cx + 16f * s, y - 38f * s, 13f * s, time + 1.7f, 3f, BRASS, 0xFFFFF4D8.toInt())
        glow(c, cx - 16f * s, y - 38f * s, 20f * s, b.glow, 0.3f + casting * 0.4f)
        glow(c, cx + 16f * s, y - 38f * s, 20f * s, b.glow, 0.3f + casting * 0.4f)
        // Beak.
        paint.color = 0xFFE8B040.toInt()
        path.rewind()
        path.moveTo(cx - 5f * s, y - 26f * s); path.lineTo(cx + 5f * s, y - 26f * s); path.lineTo(cx, y - 14f * s); path.close()
        c.drawPath(path, paint)
    }

    // ------------------------------------------------------------------
    // 60. The Grand Clockmaker: an old master before the face of the Great Clock.
    // ------------------------------------------------------------------

    private fun clockmaker(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val b = Boss.GRAND_CLOCKMAKER
        val y = cy + bob(time, s)
        // The Great Clock behind him, with gears turning around it.
        glow(c, cx, y - 40f * s, 170f * s, b.glow, 0.15f + casting * 0.2f)
        gear(c, cx - 78f * s, y - 70f * s, 20f * s, time * 30f, BRASS_DARK, 12)
        gear(c, cx + 82f * s, y - 50f * s, 16f * s, -time * 38f, BRASS_DARK, 10)
        gear(c, cx + 64f * s, y - 96f * s, 10f * s, time * 60f, BRASS, 8)
        clockFace(c, cx, y - 50f * s, 62f * s, time, 1.2f, BRASS, 0xFF2A2218.toInt())
        addStroke.strokeWidth = 2f * s
        addStroke.color = a(b.glow, 0.5f + 0.3f * sin(time * 2f))
        c.drawCircle(cx, y - 50f * s, 70f * s, addStroke)
        WizardArt.draw(c, cx, cy, s, b.robe, b.glow, time, 0f, casting)
        // A long white beard and a monocle.
        paint.color = 0xFFF0ECE4.toInt()
        path.rewind()
        path.moveTo(cx - 12f * s, y - 20f * s)
        path.quadTo(cx, y + 30f * s + sin(time * 2f) * 3f * s, cx + 12f * s, y - 20f * s)
        path.close()
        c.drawPath(path, paint)
        stroke.strokeWidth = 1.8f * s
        stroke.color = BRASS
        c.drawCircle(cx + 5.5f * s, y - 26f * s, 6f * s, stroke)
        c.drawLine(cx + 11f * s, y - 24f * s, cx + 14f * s, y - 8f * s, stroke)
    }

    // ------------------------------------------------------------------
    // Mega: the Engine Heart, the whole factory risen as one giant.
    // ------------------------------------------------------------------

    private fun engineHeart(c: Canvas, cx: Float, y: Float, s: Float, time: Float, casting: Float, ch: Float) {
        val b = Boss.MEGA_CLOCKWORK
        glow(c, cx, y, 230f * s, b.glow, 0.16f + 0.05f * sin(time * 2f) + (casting + ch) * 0.18f)
        // Gears turning behind the shoulders.
        gear(c, cx - 96f * s, y - 70f * s, 34f * s, time * 25f, BRASS_DARK, 12)
        gear(c, cx + 96f * s, y - 70f * s, 34f * s, -time * 25f, BRASS_DARK, 12)
        gear(c, cx, y - 136f * s, 20f * s, time * 40f, BRASS, 10)
        // Piston arms.
        for (side in listOf(-1f, 1f)) {
            val lift = if (side > 0f) casting * 40f * s else ch * 30f * s
            stroke.strokeWidth = 26f * s
            stroke.color = IRON
            c.drawLine(cx + side * 74f * s, y - 30f * s, cx + side * 128f * s, y + 40f * s - lift, stroke)
            stroke.strokeWidth = 12f * s
            stroke.color = 0xFFB8BCC4.toInt()
            val ext = 0.5f + 0.5f * sin(time * 4f + side)
            c.drawLine(cx + side * 128f * s, y + 40f * s - lift, cx + side * 128f * s, y + (60f + ext * 26f) * s - lift, stroke)
            paint.color = IRON_DARK
            c.drawCircle(cx + side * 128f * s, y + (90f + ext * 26f) * s - lift, 18f * s, paint)
        }
        // Torso: an iron hull with brass bands.
        paint.shader = LinearGradient(cx - 80f * s, y, cx + 80f * s, y, 0xFF2A2C32.toInt(), 0xFF6A6C74.toInt(), Shader.TileMode.MIRROR)
        path.rewind()
        path.moveTo(cx - 80f * s, y - 70f * s); path.lineTo(cx + 80f * s, y - 70f * s)
        path.lineTo(cx + 60f * s, y + 90f * s); path.lineTo(cx - 60f * s, y + 90f * s); path.close()
        c.drawPath(path, paint)
        paint.shader = null
        paint.color = BRASS
        c.drawRect(cx - 76f * s, y - 46f * s, cx + 76f * s, y - 38f * s, paint)
        c.drawRect(cx - 66f * s, y + 56f * s, cx + 66f * s, y + 64f * s, paint)
        for (i in 0 until 2) rivets(c, cx - 66f * s, cx + 66f * s, y - 56f * s + i * 116f * s, 9, 3f * s)
        // The heart: a clock behind glass that beats.
        val beat = 1f + 0.08f * sin(time * 6f).coerceAtLeast(0f) + ch * 0.1f
        glow(c, cx, y + 6f * s, 90f * s * beat, b.glow, 0.45f + ch * 0.4f)
        clockFace(c, cx, y + 6f * s, 34f * s * beat, time, 4f + ch * 10f, BRASS, 0xFFFFE8B0.toInt())
        // Head: a furnace with a grill mouth and two smokestacks.
        paint.color = IRON_DARK
        rect.set(cx - 38f * s, y - 128f * s, cx + 38f * s, y - 70f * s)
        c.drawRoundRect(rect, 10f * s, 10f * s, paint)
        paint.color = 0xFF1A0804.toInt()
        c.drawRect(cx - 26f * s, y - 92f * s, cx + 26f * s, y - 78f * s, paint)
        glow(c, cx, y - 85f * s, 40f * s, 0xFFFF6A2A.toInt(), 0.6f + 0.3f * sin(time * 5f))
        stroke.strokeWidth = 3f * s
        stroke.color = IRON
        for (i in -2..2) c.drawLine(cx + i * 10f * s, y - 92f * s, cx + i * 10f * s, y - 78f * s, stroke)
        glow(c, cx - 14f * s, y - 108f * s, 14f * s, b.glow, 1f)
        glow(c, cx + 14f * s, y - 108f * s, 14f * s, b.glow, 1f)
        for (side in listOf(-1f, 1f)) {
            paint.color = IRON_DARK
            c.drawRect(cx + side * 30f * s - 7f * s, y - 146f * s, cx + side * 30f * s + 7f * s, y - 124f * s, paint)
            for (i in 0 until 2) {
                val k = (time * 0.6f + i * 0.5f + (if (side > 0f) 0.25f else 0f)) % 1f
                paint.color = a(0xFFD8E0E8.toInt(), 0.5f * (1f - k))
                c.drawCircle(cx + side * (30f + k * 24f) * s, y - 150f * s - k * 24f * s, (8f + k * 12f) * s, paint)
            }
        }
    }
}
