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

/** Procedural portraits of chapter 11, the Crystal Mountains: faceted gems, rock and bent light. */
object CrystalBossArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()
    private val rect = RectF()

    const val TEAL = 0xFF6AF0D0.toInt()
    private const val ICE_BLUE = 0xFF9AE8FF.toInt()
    private const val ROCK = 0xFF4A4038.toInt()
    private const val ROCK_DARK = 0xFF2A2420.toInt()
    /** The rainbow of the prism (fire, gold, ice, violet). */
    val SPECTRUM = intArrayOf(0xFFFF5A5A.toInt(), 0xFFFFC04A.toInt(), 0xFFFFF07A.toInt(), 0xFF7AF0A0.toInt(), 0xFF6AC8FF.toInt(), 0xFFB08CFF.toInt())

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) = WizardArt.glowSprite(c, x, y, r, color, a)
    private fun ch(p: BossPose) = if (p.charging) p.charge else 0f
    private fun bob(time: Float, s: Float) = sin(time * 2.1f) * 4f * s
    private fun darken(c: Int, t: Float) = WizardArt.darken(c, t)
    private fun a(c: Int, k: Float) = ParticleSystem.withAlpha(c, k.coerceIn(0f, 1f))

    fun draw(c: Canvas, boss: Boss, cx: Float, cy: Float, s: Float, time: Float, hit: Float, casting: Float, pose: BossPose): Boolean {
        when (boss) {
            Boss.MINE_MOLE -> mole(c, cx, cy, s, time, casting)
            Boss.RESONANT_GOLEM -> golem(c, cx, cy, s, time, casting, pose)
            Boss.PRISM_FAIRY -> fairy(c, cx, cy, s, time, casting)
            Boss.CRYSTAL_WITCH -> witch(c, cx, cy, s, time, casting)
            Boss.SHARD_LORD -> shardLord(c, cx, cy, s, time, casting, pose)
            Boss.CRYSTAL_DRAGON -> dragon(c, cx, cy, s, time, casting, pose)
            Boss.MEGA_CRYSTAL -> {
                val ms = s * MegaBossArt.SCALE
                val y = cy + MegaBossArt.DROP * s + 10f * ms + sin(time * 1.2f) * 5f * ms
                geode(c, cx, y, ms, time, casting, ch(pose))
                if (pose.enraged) glow(c, cx, y, 170f * ms, 0xFFFF3A6A.toInt(), 0.18f + 0.1f * sin(time * 9f))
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
        Boss.MINE_MOLE, Boss.RESONANT_GOLEM -> 1.3f
        Boss.PRISM_FAIRY -> 1.35f
        Boss.SHARD_LORD -> 1.2f
        Boss.CRYSTAL_DRAGON -> 1.6f
        else -> null
    }

    // ------------------------------------------------------------------
    // Shared pieces
    // ------------------------------------------------------------------

    /**
     * A faceted crystal standing on ([x], [y]): [w] wide, [h] tall, tilted [deg] degrees, with
     * a light face on the left and a dark one on the right.
     */
    fun gem(c: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int, deg: Float = 0f, shine: Float = 0.6f) {
        c.save()
        c.rotate(deg, x, y)
        val tip = y - h
        val shoulder = y - h * 0.72f
        // Dark right face.
        path.reset()
        path.moveTo(x, tip); path.lineTo(x + w / 2f, shoulder); path.lineTo(x + w / 2f, y); path.lineTo(x, y); path.close()
        paint.color = darken(color, 0.35f)
        c.drawPath(path, paint)
        // Light left face.
        path.reset()
        path.moveTo(x, tip); path.lineTo(x - w / 2f, shoulder); path.lineTo(x - w / 2f, y); path.lineTo(x, y); path.close()
        paint.color = color
        c.drawPath(path, paint)
        // A bright edge and a glint.
        stroke.strokeWidth = w * 0.06f
        stroke.color = a(0xFFFFFFFF.toInt(), shine)
        c.drawLine(x, tip, x, y, stroke)
        c.drawLine(x - w / 2f, shoulder, x, tip, stroke)
        c.restore()
    }

    /** A spray of crystals, as growing from rock. */
    fun cluster(c: Canvas, x: Float, y: Float, size: Float, color: Int, n: Int = 3) {
        for (i in 0 until n) {
            val k = if (n == 1) 0f else i / (n - 1f) - 0.5f
            gem(c, x + k * size * 0.9f, y, size * (0.42f - kotlin.math.abs(k) * 0.12f), size * (1.1f - kotlin.math.abs(k) * 0.6f), color, k * 40f)
        }
    }

    // ------------------------------------------------------------------
    // 61. The Mole King: a stout mole in a miner's helmet with a lamp, gem-studded claws and a tiny crown.
    // ------------------------------------------------------------------

    private fun mole(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val y = cy + bob(time, s) + 6f * s
        // Dirt mound under him.
        paint.color = 0xFF3A2E22.toInt()
        c.drawOval(cx - 70f * s, y + 44f * s, cx + 70f * s, y + 72f * s, paint)
        for (i in 0 until 4) {
            paint.color = 0xFF5A4632.toInt()
            c.drawCircle(cx - 50f * s + i * 33f * s, y + 52f * s + (i % 2) * 6f * s, 9f * s, paint)
        }
        // The round body.
        paint.shader = RadialGradient(cx - 14f * s, y - 10f * s, 70f * s, 0xFF7A6250.toInt(), 0xFF3A2C22.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - 52f * s, y - 52f * s, cx + 52f * s, y + 56f * s, paint)
        paint.shader = null
        // Pink belly.
        paint.color = 0xFFC89A8A.toInt()
        c.drawOval(cx - 30f * s, y - 10f * s, cx + 30f * s, y + 48f * s, paint)
        // Snout and whiskers.
        paint.color = 0xFF6A5040.toInt()
        c.drawOval(cx - 18f * s, y - 34f * s, cx + 18f * s, y - 10f * s, paint)
        paint.color = 0xFFFF8AA0.toInt()
        c.drawCircle(cx, y - 18f * s, 7f * s, paint)
        stroke.strokeWidth = 1.5f * s
        stroke.color = 0xFFE8D8C8.toInt()
        for (side in listOf(-1f, 1f)) for (i in -1..1) {
            c.drawLine(cx + side * 10f * s, y - 18f * s, cx + side * 34f * s, y - 20f * s + i * 6f * s, stroke)
        }
        // Tiny squinting eyes.
        stroke.strokeWidth = 2.5f * s
        stroke.color = 0xFF1A1008.toInt()
        c.drawLine(cx - 20f * s, y - 36f * s, cx - 12f * s, y - 34f * s, stroke)
        c.drawLine(cx + 12f * s, y - 34f * s, cx + 20f * s, y - 36f * s, stroke)
        // The miner's helmet with a lamp and a small crown on top.
        paint.color = 0xFFD0A040.toInt()
        rect.set(cx - 38f * s, y - 74f * s, cx + 38f * s, y - 30f * s)
        c.drawArc(rect, 180f, 180f, true, paint)
        paint.color = 0xFF9A7428.toInt()
        c.drawRect(cx - 42f * s, y - 54f * s, cx + 42f * s, y - 48f * s, paint)
        paint.color = 0xFFF0F0E0.toInt()
        c.drawCircle(cx, y - 62f * s, 7f * s, paint)
        val lamp = 0.6f + 0.3f * sin(time * 5f) + casting * 0.4f
        glow(c, cx, y - 62f * s, 40f * s, 0xFFFFF0B0.toInt(), lamp)
        // The lamp's beam.
        paint.color = a(0xFFFFF0B0.toInt(), 0.12f * lamp)
        path.reset()
        path.moveTo(cx - 5f * s, y - 62f * s); path.lineTo(cx - 40f * s, y + 80f * s); path.lineTo(cx + 40f * s, y + 80f * s); path.lineTo(cx + 5f * s, y - 62f * s); path.close()
        c.drawPath(path, paint)
        for (i in -1..1) gem(c, cx + i * 10f * s, y - 74f * s, 7f * s, (12f - kotlin.math.abs(i) * 3f) * s, if (i == 0) 0xFFFF5A7A.toInt() else 0xFFFFD050.toInt())
        // Big digging claws, raised when casting.
        for (side in listOf(-1f, 1f)) {
            val hx = cx + side * 58f * s
            val hy = y + 10f * s - (if (side < 0f) casting * 36f * s else 0f)
            paint.color = 0xFF5A4434.toInt()
            c.drawCircle(hx, hy, 16f * s, paint)
            for (i in -1..1) gem(c, hx + side * 10f * s + i * 7f * s, hy - 8f * s, 5f * s, 18f * s, 0xFFE8E0D0.toInt(), side * 50f + i * 15f, 0.4f)
        }
    }

    // ------------------------------------------------------------------
    // 62. The Resonant Golem: stacked crystal blocks around a humming tuning crystal.
    // ------------------------------------------------------------------

    private fun golem(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + sin(time * 1.5f) * 3f * s
        val hum = 0.5f + 0.5f * sin(time * 8f)
        // Legs: two rock pillars.
        paint.color = ROCK_DARK
        c.drawRect(cx - 38f * s, y + 36f * s, cx - 12f * s, y + 66f * s, paint)
        c.drawRect(cx + 12f * s, y + 36f * s, cx + 38f * s, y + 66f * s, paint)
        // Arms: long crystal clubs.
        for (side in listOf(-1f, 1f)) {
            val up = if (side > 0f) casting * 40f else 0f
            gem(c, cx + side * 74f * s, y + 40f * s - up * s, 26f * s, 84f * s, 0xFF5AC8D8.toInt(), side * 14f - (if (side > 0f) up else 0f))
        }
        // The body: a slab of rock with crystal plates.
        paint.shader = LinearGradient(cx - 56f * s, y, cx + 56f * s, y, 0xFF3A3430.toInt(), 0xFF6A5E54.toInt(), Shader.TileMode.MIRROR)
        rect.set(cx - 56f * s, y - 56f * s, cx + 56f * s, y + 42f * s)
        c.drawRoundRect(rect, 14f * s, 14f * s, paint)
        paint.shader = null
        for (i in 0 until 4) gem(c, cx - 42f * s + i * 28f * s, y + 40f * s, 16f * s, 24f * s, 0xFF7AD8E8.toInt(), 0f, 0.4f)
        // The tuning crystal in its chest, ringing.
        val ring = 0.4f + 0.6f * hum + ch(pose) * 0.5f
        glow(c, cx, y - 12f * s, 70f * s, 0xFF8AF0FF.toInt(), 0.25f + 0.3f * ring)
        gem(c, cx, y + 14f * s, 26f * s, 54f * s, 0xFFB8FFFF.toInt(), 0f, 0.9f)
        stroke.strokeWidth = 2f * s
        for (i in 0 until 3) {
            val k = (time * 0.9f + i / 3f) % 1f
            stroke.color = a(0xFF8AF0FF.toInt(), 0.6f * (1f - k))
            c.drawCircle(cx, y - 12f * s, (24f + k * 60f) * s, stroke)
        }
        // A head of one block with two glowing slits.
        paint.color = 0xFF5A4E46.toInt()
        rect.set(cx - 26f * s, y - 96f * s, cx + 26f * s, y - 56f * s)
        c.drawRoundRect(rect, 8f * s, 8f * s, paint)
        paint.color = 0xFFB8FFFF.toInt()
        c.drawRect(cx - 17f * s, y - 82f * s, cx - 5f * s, y - 77f * s, paint)
        c.drawRect(cx + 5f * s, y - 82f * s, cx + 17f * s, y - 77f * s, paint)
        glow(c, cx, y - 80f * s, 30f * s, 0xFF8AF0FF.toInt(), 0.5f)
        cluster(c, cx + 14f * s, y - 94f * s, 22f * s, 0xFF7AD8E8.toInt())
    }

    // ------------------------------------------------------------------
    // 63. The Prism Fairy: a small sprite with rainbow wings and a prism that splits the light.
    // ------------------------------------------------------------------

    private fun fairy(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val b = Boss.PRISM_FAIRY
        val y = cy + sin(time * 3f) * 7f * s - 8f * s
        // Four wings fluttering, each a band of the spectrum.
        val flap = 0.75f + 0.25f * sin(time * 14f)
        for ((i, side) in listOf(-1f, 1f, -1f, 1f).withIndex()) {
            val upper = i < 2
            c.save()
            c.translate(cx, y - 20f * s)
            c.scale(side * flap, 1f)
            path.reset()
            if (upper) {
                path.moveTo(0f, 0f)
                path.cubicTo(30f * s, -70f * s, 100f * s, -80f * s, 96f * s, -20f * s)
                path.cubicTo(80f * s, 10f * s, 30f * s, 10f * s, 0f, 0f)
            } else {
                path.moveTo(0f, 10f * s)
                path.cubicTo(40f * s, 20f * s, 80f * s, 60f * s, 50f * s, 80f * s)
                path.cubicTo(20f * s, 70f * s, 6f * s, 40f * s, 0f, 10f * s)
            }
            paint.shader = LinearGradient(0f, -80f * s, 90f * s, 80f * s, SPECTRUM, null, Shader.TileMode.CLAMP)
            paint.alpha = 120
            c.drawPath(path, paint)
            paint.shader = null
            paint.alpha = 255
            stroke.strokeWidth = 1.5f * s
            stroke.color = a(0xFFFFFFFF.toInt(), 0.7f)
            c.drawPath(path, stroke)
            c.restore()
        }
        WizardArt.draw(c, cx, cy - 8f * s, s * 0.85f, b.robe, b.glow, time, 0f, casting)
        // A circlet of tiny gems.
        for (i in 0 until 3) gem(c, cx - 9f * s + i * 9f * s, y - 52f * s, 6f * s, 10f * s, SPECTRUM[i * 2], 0f)
        // The prism in her hand, splitting a beam into a rainbow.
        val px = cx + 44f * s
        val py = y - 6f * s - casting * 26f * s
        path.reset()
        path.moveTo(px, py - 16f * s); path.lineTo(px + 14f * s, py + 10f * s); path.lineTo(px - 14f * s, py + 10f * s); path.close()
        paint.color = a(0xFFE8FFFF.toInt(), 0.85f)
        c.drawPath(path, paint)
        stroke.strokeWidth = 1.5f * s
        stroke.color = 0xFFFFFFFF.toInt()
        c.drawPath(path, stroke)
        val spread = 0.6f + casting * 0.8f + 0.1f * sin(time * 4f)
        for ((i, col) in SPECTRUM.withIndex()) {
            stroke.strokeWidth = 3f * s
            stroke.color = a(col, 0.55f)
            val an = 0.15f + (i - 2.5f) * 0.08f * spread
            c.drawLine(px + 6f * s, py, px + cos(an) * 60f * s, py + sin(an) * 60f * s, stroke)
        }
        glow(c, px, py, 30f * s, 0xFFFFFFFF.toInt(), 0.5f + casting * 0.4f)
    }

    // ------------------------------------------------------------------
    // 64. The Crystal Witch: a robed witch with crystals growing from her shoulders and a gem staff.
    // ------------------------------------------------------------------

    private fun witch(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float) {
        val b = Boss.CRYSTAL_WITCH
        val y = cy + bob(time, s)
        // The staff behind her: a twisted rod with a crystal cluster on top.
        val sx = cx - 46f * s
        stroke.strokeWidth = 5f * s
        stroke.color = 0xFF2A3A3A.toInt()
        c.drawLine(sx, y + 60f * s, sx + 4f * s, y - 70f * s, stroke)
        cluster(c, sx + 4f * s, y - 66f * s, 30f * s, TEAL)
        glow(c, sx + 4f * s, y - 86f * s, 40f * s + casting * 30f * s, TEAL, 0.4f + casting * 0.5f)
        WizardArt.draw(c, cx, cy, s, b.robe, b.glow, time, 0f, casting)
        // Crystals growing from her shoulders.
        cluster(c, cx - 26f * s, y - 6f * s, 22f * s, 0xFF8AF8E0.toInt())
        cluster(c, cx + 26f * s, y - 6f * s, 22f * s, 0xFF8AF8E0.toInt())
        // A crown of tall crystal spikes.
        for (i in -2..2) gem(c, cx + i * 7f * s, y - 46f * s, 7f * s, (20f - kotlin.math.abs(i) * 4f) * s, TEAL, i * 12f)
        // Slow sparkles around her.
        for (i in 0 until 4) {
            val an = time * 0.8f + i * 1.571f
            glow(c, cx + cos(an) * 60f * s, y - 10f * s + sin(an * 1.4f) * 30f * s, 10f * s, 0xFFC8FFF4.toInt(), 0.6f)
        }
    }

    // ------------------------------------------------------------------
    // 65. The Shard Lord: a tall knight of jagged blue crystal with a shard blade.
    // ------------------------------------------------------------------

    private fun shardLord(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + bob(time, s)
        val col = 0xFF7AB0F0.toInt()
        glow(c, cx, y, 130f * s, 0xFF9AC8FF.toInt(), 0.12f + 0.2f * ch(pose))
        // Legs: two long shards.
        gem(c, cx - 14f * s, y + 24f * s, 18f * s, 50f * s, darken(col, 0.2f), 180f)
        gem(c, cx + 14f * s, y + 24f * s, 18f * s, 50f * s, darken(col, 0.2f), 180f)
        // A tattered cape of dark crystal behind the body.
        path.reset()
        path.moveTo(cx - 40f * s, y - 46f * s); path.lineTo(cx + 40f * s, y - 46f * s)
        path.lineTo(cx + 34f * s, y + 60f * s); path.lineTo(cx + 18f * s, y + 44f * s); path.lineTo(cx, y + 64f * s)
        path.lineTo(cx - 18f * s, y + 44f * s); path.lineTo(cx - 34f * s, y + 60f * s); path.close()
        paint.color = 0xFF1A2A4A.toInt()
        c.drawPath(path, paint)
        // Torso: an inverted crystal.
        path.reset()
        path.moveTo(cx - 48f * s, y - 50f * s); path.lineTo(cx + 48f * s, y - 50f * s); path.lineTo(cx + 14f * s, y + 30f * s); path.lineTo(cx - 14f * s, y + 30f * s); path.close()
        paint.shader = LinearGradient(cx - 48f * s, y, cx + 48f * s, y, 0xFFB8D8FF.toInt(), 0xFF2A4A8A.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
        stroke.strokeWidth = 2f * s
        stroke.color = a(0xFFFFFFFF.toInt(), 0.6f)
        c.drawLine(cx, y - 50f * s, cx, y + 30f * s, stroke)
        c.drawLine(cx - 48f * s, y - 50f * s, cx, y - 10f * s, stroke)
        c.drawLine(cx + 48f * s, y - 50f * s, cx, y - 10f * s, stroke)
        // Spiked pauldrons.
        for (side in listOf(-1f, 1f)) cluster(c, cx + side * 44f * s, y - 46f * s, 22f * s, col)
        // The blade arm, raised when casting.
        val up = casting * 50f
        stroke.strokeWidth = 10f * s
        stroke.color = 0xFF4A6AA8.toInt()
        c.drawLine(cx + 40f * s, y - 36f * s, cx + 56f * s, y + 4f * s - casting * 20f * s, stroke)
        c.drawLine(cx - 40f * s, y - 36f * s, cx - 54f * s, y + 6f * s, stroke)
        gem(c, cx + 56f * s, y + 6f * s - casting * 20f * s, 12f * s, 90f * s, 0xFFD8ECFF.toInt(), 24f - up, 0.9f)
        // The helm: a sharp crystal with a single glowing eye slit.
        gem(c, cx, y - 46f * s, 34f * s, 60f * s, 0xFF5A88D0.toInt())
        paint.color = 0xFFFFFFFF.toInt()
        c.drawRect(cx - 11f * s, y - 72f * s, cx + 11f * s, y - 68f * s, paint)
        glow(c, cx, y - 70f * s, 26f * s, 0xFF9AC8FF.toInt(), 0.7f)
    }

    // ------------------------------------------------------------------
    // 66. The Crystal Dragon: a dragon of living quartz with prism wings.
    // ------------------------------------------------------------------

    private fun dragon(c: Canvas, cx: Float, cy: Float, s: Float, time: Float, casting: Float, pose: BossPose) {
        val y = cy + sin(time * 1.7f) * 5f * s
        val beat = sin(time * 3f)
        val charge = ch(pose)
        // Prism wings behind.
        for (side in listOf(-1f, 1f)) {
            c.save()
            c.translate(cx + side * 30f * s, y - 30f * s)
            c.scale(side, 1f)
            c.rotate(-10f * beat)
            path.reset()
            path.moveTo(0f, 0f)
            path.lineTo(70f * s, -80f * s)
            path.lineTo(150f * s, -40f * s)
            path.lineTo(120f * s, 0f)
            path.lineTo(140f * s, 40f * s)
            path.lineTo(60f * s, 30f * s)
            path.close()
            paint.shader = LinearGradient(0f, -80f * s, 150f * s, 40f * s, SPECTRUM, null, Shader.TileMode.CLAMP)
            paint.alpha = 90
            c.drawPath(path, paint)
            paint.shader = null
            paint.alpha = 255
            stroke.strokeWidth = 3f * s
            stroke.color = a(0xFFC8FFF4.toInt(), 0.8f)
            c.drawLine(0f, 0f, 70f * s, -80f * s, stroke)
            c.drawLine(0f, 0f, 150f * s, -40f * s, stroke)
            c.drawLine(0f, 0f, 140f * s, 40f * s, stroke)
            c.restore()
        }
        // The body: a heavy crystal chest.
        paint.shader = RadialGradient(cx - 10f * s, y - 10f * s, 70f * s, 0xFFB8FFF0.toInt(), 0xFF1A5A5A.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - 50f * s, y - 40f * s, cx + 50f * s, y + 56f * s, paint)
        paint.shader = null
        // Gem scales along the belly.
        for (i in 0 until 4) gem(c, cx, y + 50f * s - i * 20f * s, 22f * s, 16f * s, 0xFF8AF8E0.toInt(), 0f, 0.4f)
        // Claws.
        for (side in listOf(-1f, 1f)) cluster(c, cx + side * 34f * s, y + 66f * s, 18f * s, 0xFFE0FFF8.toInt())
        // The long neck and the head.
        stroke.strokeWidth = 22f * s
        stroke.color = 0xFF2A7A78.toInt()
        val hx = cx + 6f * s
        val hy = y - 86f * s - casting * 8f * s
        c.drawLine(cx, y - 30f * s, hx, hy + 14f * s, stroke)
        paint.color = 0xFF3A9A90.toInt()
        c.drawOval(hx - 30f * s, hy - 20f * s, hx + 30f * s, hy + 18f * s, paint)
        // Snout and jaw, opening as the breath charges.
        val open = (casting + charge).coerceIn(0f, 1f)
        paint.color = 0xFF2A8078.toInt()
        c.drawRect(hx - 16f * s, hy + 4f * s, hx + 16f * s, hy + 14f * s + open * 10f * s, paint)
        if (open > 0.1f) glow(c, hx, hy + 14f * s, 40f * s, 0xFFE0FFFF.toInt(), open)
        // Crystal horns.
        gem(c, hx - 18f * s, hy - 14f * s, 10f * s, 34f * s, 0xFFC8FFF4.toInt(), -28f)
        gem(c, hx + 18f * s, hy - 14f * s, 10f * s, 34f * s, 0xFFC8FFF4.toInt(), 28f)
        // Eyes.
        paint.color = 0xFFFFFFFF.toInt()
        c.drawCircle(hx - 12f * s, hy - 4f * s, 4f * s, paint)
        c.drawCircle(hx + 12f * s, hy - 4f * s, 4f * s, paint)
        glow(c, hx, hy - 4f * s, 30f * s, TEAL, 0.6f)
    }

    // ------------------------------------------------------------------
    // Mega: the Mountain's Heart, a living geode split open around a crystal eye.
    // ------------------------------------------------------------------

    private fun geode(c: Canvas, cx: Float, y: Float, s: Float, time: Float, casting: Float, charge: Float) {
        val open = 0.5f + 0.5f * (casting + charge).coerceIn(0f, 1f)
        glow(c, cx, y, 200f * s, TEAL, 0.15f + 0.2f * open)
        // Floating rock fragments around it.
        for (i in 0 until 6) {
            val an = time * 0.4f + i * 1.047f
            val fx = cx + cos(an) * 150f * s
            val fy = y + sin(an) * 50f * s
            paint.color = ROCK
            c.drawCircle(fx, fy, (10f + i % 3 * 4f) * s, paint)
            gem(c, fx, fy - 4f * s, 8f * s, 14f * s, SPECTRUM[i], 0f)
        }
        // The outer shell: two halves of rough rock.
        for (side in listOf(-1f, 1f)) {
            c.save()
            c.translate(cx + side * open * 16f * s, y)
            path.reset()
            path.moveTo(0f, -100f * s)
            path.cubicTo(side * 80f * s, -110f * s, side * 120f * s, -40f * s, side * 112f * s, 20f * s)
            path.cubicTo(side * 104f * s, 80f * s, side * 50f * s, 100f * s, 0f, 96f * s)
            path.lineTo(side * 10f * s, 50f * s)
            path.lineTo(-side * 4f * s, 10f * s)
            path.lineTo(side * 8f * s, -40f * s)
            path.close()
            paint.shader = RadialGradient(side * 40f * s, -30f * s, 140f * s, 0xFF6A5A4C.toInt(), ROCK_DARK, Shader.TileMode.CLAMP)
            c.drawPath(path, paint)
            paint.shader = null
            c.restore()
        }
        // The crystal heart inside, ringed with purple amethyst points.
        val inner = 70f * s
        paint.shader = RadialGradient(cx, y, inner, 0xFFE8FFFF.toInt(), 0xFF5A2A8A.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(cx - inner * 0.6f * open - 10f * s, y - inner, cx + inner * 0.6f * open + 10f * s, y + inner, paint)
        paint.shader = null
        for (i in 0 until 8) {
            val an = i * 0.785f
            val gx = cx + cos(an) * 30f * s * open
            val gy = y + sin(an) * 62f * s
            gem(c, gx, gy + 10f * s, 12f * s, 24f * s, if (i % 2 == 0) 0xFFB08CFF.toInt() else TEAL, an * 57.3f + 90f, 0.5f)
        }
        // The eye.
        paint.color = 0xFFFFFFFF.toInt()
        c.drawOval(cx - 22f * s * open, y - 14f * s, cx + 22f * s * open, y + 14f * s, paint)
        paint.color = 0xFF2A0A4A.toInt()
        val look = sin(time * 0.9f) * 6f * s * open
        c.drawCircle(cx + look, y, 9f * s, paint)
        glow(c, cx, y, 60f * s, 0xFFE0D0FF.toInt(), 0.4f + 0.4f * charge)
        // Light leaking out of the crack.
        for ((i, col) in SPECTRUM.withIndex()) {
            stroke.strokeWidth = 3f * s
            stroke.color = a(col, 0.25f * open)
            val an = -1.571f + (i - 2.5f) * 0.12f
            c.drawLine(cx, y - 90f * s, cx + cos(an) * 150f * s, y - 90f * s + sin(an) * 150f * s, stroke)
        }
    }
}
