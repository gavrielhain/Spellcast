package com.spellcast.duel.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.fx.BossArt
import com.spellcast.duel.fx.BossPose
import com.spellcast.duel.fx.FxAssets
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.fx.WizardArt
import com.spellcast.duel.recognition.Pt
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Draws the mechanics of the bosses after chapter 1 on top of the duel scene: boss copies,
 * darkness, puppet strings, bats, shadow hands, their projectiles and their one-off moments.
 */
internal class BossLayer(private val sc: DuelScene, private val b: BossBrain) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val add = FxAssets.additive()
    private val addStroke = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val cut = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    private val path = Path()
    private val rect = RectF()
    private val pos = FloatArray(2)
    private var fireWeakCooldown = 0f

    private val fx get() = sc.fx
    private val v get() = b.visuals
    private val time get() = sc.time
    private fun dp(x: Float) = sc.dp(x)
    private fun rnd(r: Float) = (Random.nextFloat() - 0.5f) * 2f * r
    private fun laneX(lane: Float) = sc.foeX + lane * sc.laneW

    /** Later bosses are drawn here (copies, vanishing...). */
    val drawsBoss: Boolean get() = b.mech != null

    // ------------------------------------------------------------------
    // Aiming
    // ------------------------------------------------------------------

    /** The lane of the boss copy a stroke was drawn over (0 when the boss is alone). */
    fun aimLane(points: List<Pt>): Float {
        val alive = b.figures.filter { it.alive }
        if (alive.isEmpty()) return 0f
        var cx = 0f
        for (p in points) cx += p.x
        cx /= points.size
        return alive.minByOrNull { abs(laneX(it.lane) - cx) }!!.lane
    }

    // ------------------------------------------------------------------
    // Update
    // ------------------------------------------------------------------

    fun update(dt: Float) {
        fireWeakCooldown -= dt
        val ps = fx.particles
        // The real copy sparkles when it shimmers.
        for (f in b.figures) if (f.real && f.alive && f.shimmer > 0.3f && Random.nextFloat() < dt * 40f * f.shimmer) {
            ps.spawn(PK.SPARK, laneX(f.lane) + rnd(dp(60f)), sc.foeY + rnd(dp(80f)), rnd(dp(40f)), -dp(60f), 0.5f, dp(3f), dp(1f),
                0xFFFFE08A.toInt(), 0xFFFFD54A.toInt(), 1f, 0f)
        }
        if (v.vanish > 0.2f && Random.nextFloat() < dt * 30f) {
            ps.smoke(sc.foeX + rnd(dp(60f)), sc.foeY + rnd(dp(60f)), 1, dp(30f), 0xFF2A1A3A.toInt(), 0.9f)
        }
        if (v.strings > 0f && Random.nextFloat() < dt * 20f) {
            ps.spawn(PK.GLOW, sc.meX + rnd(dp(70f)), sc.meY - dp(20f) + rnd(dp(30f)), 0f, -dp(40f), 0.6f, dp(8f), dp(2f),
                b.boss.theme, b.boss.glow, 1f, 0f)
        }
        if (v.darkness > 0.5f && Random.nextFloat() < dt * 10f) {
            ps.smoke(Random.nextFloat() * sc.w, sc.h * (0.2f + Random.nextFloat() * 0.6f), 1, dp(50f), 0xFF100818.toInt(), 2f)
        }
    }

    // ------------------------------------------------------------------
    // The boss and its copies
    // ------------------------------------------------------------------

    fun drawBoss(canvas: Canvas, s: Float, pose: BossPose) {
        val foe = sc.engine.foe
        val casting = if (foe.drawing != null) foe.drawProgress else 0f
        if (b.figures.isEmpty()) {
            val alpha = 1f - v.vanish * 0.9f
            if (alpha < 0.99f) canvas.saveLayerAlpha(0f, 0f, sc.w.toFloat(), sc.h.toFloat(), (alpha * 255).toInt())
            BossArt.draw(canvas, b.boss, sc.foeX, sc.foeY, s, time, foe.hitFlash, casting, pose, fx)
            if (alpha < 0.99f) canvas.restore()
            drawGrabHands(canvas)
            return
        }
        for ((i, f) in b.figures.withIndex()) {
            val x = laneX(f.lane)
            val a = f.appear * (1f - f.pop)
            if (a <= 0.02f) continue
            if (f.shimmer > 0.05f) {
                WizardArt.glowSprite(canvas, x, sc.foeY, dp(130f), 0xFFFFD54A.toInt(), 0.45f * f.shimmer)
                addStroke.strokeWidth = dp(2.5f)
                addStroke.color = ParticleSystem.withAlpha(0xFFFFE08A.toInt(), 0.8f * f.shimmer)
                canvas.drawCircle(x, sc.foeY, dp(92f) + f.shimmer * dp(8f), addStroke)
            }
            val restore = a < 0.99f
            if (restore) canvas.saveLayerAlpha(0f, 0f, sc.w.toFloat(), sc.h.toFloat(), (a * 255).toInt())
            val jitter = if (!f.alive) rnd(dp(8f)) else 0f
            BossArt.draw(canvas, b.boss, x + jitter, sc.foeY, s * 0.82f, time + i * 1.7f, if (f.real) foe.hitFlash else 0f, casting, pose, fx)
            if (restore) canvas.restore()
        }
    }

    /** Shadow Lord: claws rising toward the player's spells while the grab charges. */
    private fun drawGrabHands(canvas: Canvas) {
        val g = v.grab
        if (g <= 0f) return
        for (side in listOf(-1f, 1f)) {
            val bx = sc.foeX + side * dp(70f)
            val by = sc.foeY + dp(40f)
            val tx = sc.foeX + side * dp(110f)
            val ty = sc.foeY + dp(40f) + g * sc.h * 0.25f
            stroke.strokeWidth = dp(14f)
            stroke.color = ParticleSystem.withAlpha(0xFF0A0412.toInt(), 0.9f)
            path.rewind()
            path.moveTo(bx, by)
            path.quadTo(bx + side * dp(60f), (by + ty) / 2f, tx, ty)
            canvas.drawPath(path, stroke)
            addStroke.strokeWidth = dp(3f)
            addStroke.color = ParticleSystem.withAlpha(b.boss.glow, 0.5f + 0.4f * g)
            canvas.drawPath(path, addStroke)
            // Fingers.
            for (k in -2..2) {
                val a = 1.57f + k * 0.35f + sin(time * 6f + k) * 0.1f
                val len = dp(28f) * (0.6f + g * 0.6f)
                stroke.strokeWidth = dp(5f)
                canvas.drawLine(tx, ty, tx + cos(a) * len, ty + sin(a) * len, stroke)
                WizardArt.glowSprite(canvas, tx + cos(a) * len, ty + sin(a) * len, dp(8f), b.boss.glow, 0.7f * g)
            }
        }
    }

    // ------------------------------------------------------------------
    // Mechanic overlays
    // ------------------------------------------------------------------

    fun drawUnder(canvas: Canvas) {
        drawStrings(canvas)
        drawLatchedBats(canvas)
    }

    /** Puppeteer: strings from his hands to the player, and a copy of your stroke at his side. */
    private fun drawStrings(canvas: Canvas) {
        val charging = b.special == BossBrain.Special.PUPPET
        val k = if (v.strings > 0f) 1f else if (charging) b.charge else 0f
        if (k <= 0f) return
        val c = b.boss.theme
        for (i in 0 until 4) {
            val sx = sc.foeX + (i - 1.5f) * dp(26f)
            val sy = sc.foeY - dp(70f)
            val ex = sc.meX + (i - 1.5f) * dp(60f)
            val ey = sc.meY - dp(30f)
            val my = sc.foeY + (sc.meY - sc.foeY) * k
            path.rewind()
            path.moveTo(sx, sy)
            path.quadTo((sx + ex) / 2f + sin(time * 3f + i) * dp(30f), (sy + my) / 2f + dp(40f), sx + (ex - sx) * k, sy + (ey - sy) * k)
            addStroke.strokeWidth = dp(1.6f)
            addStroke.color = ParticleSystem.withAlpha(c, 0.85f)
            canvas.drawPath(path, addStroke)
            addStroke.strokeWidth = dp(5f)
            addStroke.color = ParticleSystem.withAlpha(c, 0.18f)
            canvas.drawPath(path, addStroke)
        }
        if (v.strings > 0f) {
            // The puppeteer mirrors what you draw, in purple, next to him.
            add.color = ParticleSystem.withAlpha(c, 0.85f)
            sc.input.forEachTrailPoint(2) { x, y, _ ->
                val mx = sc.foeX + (x - sc.w / 2f) * 0.45f
                val my = sc.foeY + dp(40f) - (y - sc.h * 0.6f) * 0.35f
                canvas.drawCircle(mx, my, dp(3f), add)
            }
        }
    }

    /** Bats circling the player and draining them. */
    private fun drawLatchedBats(canvas: Canvas) {
        val n = v.bats
        for (i in 0 until n) {
            val a = time * 2.4f + i * (6.283f / max(1, n))
            val x = sc.meX + cos(a) * dp(90f)
            val y = sc.meY - dp(20f) + sin(a) * dp(34f)
            bat(canvas, x, y, dp(13f), time * 18f + i, 0xFF1A1420.toInt())
        }
    }

    /** Shadow Lord's darkness: only the player's trail, orb and spells give light. */
    fun drawDarkness(canvas: Canvas) {
        val d = v.darkness
        if (d <= 0.02f) return
        val w = sc.w.toFloat()
        val h = sc.h.toFloat()
        canvas.saveLayer(0f, 0f, w, h, null)
        paint.color = ParticleSystem.withAlpha(0xFF030108.toInt(), 0.94f * d)
        canvas.drawRect(0f, 0f, w, h, paint)
        fun light(x: Float, y: Float, r: Float, a: Float) {
            cut.alpha = (255 * a.coerceIn(0f, 1f)).toInt()
            rect.set(x - r, y - r, x + r, y + r)
            canvas.drawBitmap(FxAssets.glow, null, rect, cut)
        }
        light(sc.meX, sc.meY - dp(20f), dp(150f), 1f)
        sc.input.forEachTrailPoint(3) { x, y, live -> light(x, y, dp(if (live) 90f else 60f), if (live) 1f else 0.6f) }
        for (p in sc.engine.projectiles) {
            sc.projectilePos(p, pos)
            if (p.from == Side.ME) light(pos[0], pos[1], dp(80f), 0.9f)
            else light(pos[0], pos[1], dp(30f) + dp(40f) * p.progress, 0.25f + 0.5f * p.progress) // faint until close
        }
        canvas.restore()
        // His eyes burn through the dark.
        for (side in listOf(-1f, 1f)) {
            WizardArt.glowSprite(canvas, sc.foeX + side * dp(9f), sc.foeY - dp(24f), dp(16f), b.boss.glow, 0.9f * d)
        }
    }

    // ------------------------------------------------------------------
    // Projectiles
    // ------------------------------------------------------------------

    fun drawShot(canvas: Canvas, p: Projectile, x: Float, y: Float) {
        when (p.kind) {
            ShotKind.DAGGER -> {
                WizardArt.glowSprite(canvas, x, y, dp(46f), b.boss.glow, 0.55f)
                canvas.save()
                canvas.rotate(time * 900f + p.id * 37f, x, y)
                path.rewind()
                path.moveTo(x, y - dp(20f))
                path.lineTo(x + dp(5f), y + dp(4f))
                path.lineTo(x - dp(5f), y + dp(4f))
                path.close()
                paint.color = 0xFFE6E0F0.toInt()
                canvas.drawPath(path, paint)
                paint.color = 0xFF3A2050.toInt()
                canvas.drawRect(x - dp(8f), y + dp(4f), x + dp(8f), y + dp(7f), paint)
                canvas.drawRect(x - dp(2f), y + dp(7f), x + dp(2f), y + dp(15f), paint)
                canvas.restore()
            }
            ShotKind.BAT -> bat(canvas, x, y, dp(15f), time * 20f + p.id, 0xFF20161E.toInt())
            ShotKind.SHADOW -> {
                WizardArt.glowSprite(canvas, x, y, dp(70f), b.boss.glow, 0.5f)
                paint.color = 0xFF07030C.toInt()
                canvas.drawCircle(x, y, dp(15f), paint)
                addStroke.strokeWidth = dp(2.5f)
                addStroke.color = ParticleSystem.withAlpha(b.boss.glow, 0.9f)
                for (i in 0 until 3) {
                    val st = (time * 300f + i * 120f) % 360f
                    rect.set(x - dp(20f), y - dp(20f), x + dp(20f), y + dp(20f))
                    canvas.drawArc(rect, st, 70f, false, addStroke)
                }
            }
            else -> Unit
        }
    }

    fun emitTrail(p: Projectile, x: Float, y: Float, n: Int) {
        val ps = fx.particles
        when (p.kind) {
            ShotKind.DAGGER -> if (Random.nextFloat() < 0.7f) ps.spawn(PK.GLOW, x, y, rnd(dp(20f)), -dp(30f), 0.3f, dp(8f), dp(1f), b.boss.glow, b.boss.theme, 1f, 0f)
            ShotKind.SHADOW -> repeat(max(1, n / 2)) {
                ps.spawn(PK.SMOKE, x + rnd(dp(10f)), y + rnd(dp(10f)), rnd(dp(30f)), -dp(20f), 0.6f, dp(12f), dp(26f), 0xFF140A20.toInt(), 0xFF140A20.toInt(), 1f, 0f)
            }
            else -> Unit
        }
    }

    /** A bat silhouette with flapping wings and red eyes. */
    private fun bat(canvas: Canvas, x: Float, y: Float, r: Float, phase: Float, body: Int) {
        val flap = sin(phase)
        paint.color = body
        for (side in listOf(-1f, 1f)) {
            path.rewind()
            path.moveTo(x, y)
            path.quadTo(x + side * r * 1.2f, y - r * (0.9f + flap * 0.8f), x + side * r * 2.2f, y - r * flap * 0.6f)
            path.quadTo(x + side * r * 1.6f, y + r * 0.1f, x + side * r * 1.3f, y + r * 0.5f)
            path.quadTo(x + side * r * 0.9f, y + r * 0.1f, x, y + r * 0.4f)
            path.close()
            canvas.drawPath(path, paint)
        }
        canvas.drawCircle(x, y, r * 0.55f, paint)
        WizardArt.glowSprite(canvas, x - r * 0.2f, y - r * 0.1f, r * 0.4f, 0xFFFF3030.toInt(), 0.95f)
        WizardArt.glowSprite(canvas, x + r * 0.2f, y - r * 0.1f, r * 0.4f, 0xFFFF3030.toInt(), 0.95f)
    }

    // ------------------------------------------------------------------
    // Moments
    // ------------------------------------------------------------------

    fun onSpecial(sp: BossBrain.Special, released: Boolean) {
        val c = b.boss.theme
        when (sp) {
            BossBrain.Special.VANISH -> if (!released) {
                fx.particles.smoke(sc.foeX, sc.foeY, 26, dp(50f), 0xFF2A1A3A.toInt(), 1.2f)
                SoundEngine.play(Sfx.WHOOSH, 0.8f, 1.4f)
            } else SoundEngine.play(Sfx.WHOOSH, 0.9f, 1.8f)
            BossBrain.Special.PUPPET -> if (!released) {
                SoundEngine.play(Sfx.SHIELD_HUM, 0.6f, 0.7f)
            } else {
                sc.screen.flash(c, 0.35f)
                fx.addText(sc.w / 2f, sc.h * 0.62f, "החוטים מחוברים!", c, dp(30f), 1.4f, vy = -10f)
                SoundEngine.play(Sfx.COMBO_MIRROR, 0.8f, 0.8f)
                Haptics.tick()
            }
            BossBrain.Special.SPLIT -> if (released) {
                fx.addRing(sc.foeX, sc.foeY, dp(20f), sc.w * 0.5f, c, 0.6f, dp(6f))
                fx.particles.sparks(sc.foeX, sc.foeY, 60, dp(900f), 0xFFFFFFFF.toInt(), dp(2.5f), 0.6f, 0f)
                SoundEngine.play(Sfx.COMBO_MIRROR, 0.7f, 1.3f)
            }
            BossBrain.Special.BITE -> if (!released) {
                SoundEngine.play(Sfx.WHOOSH, 0.7f, 0.6f)
                Haptics.tick()
            } else SoundEngine.play(Sfx.FIRE_CAST, 0.9f, 0.6f)
            BossBrain.Special.SWARM -> if (!released) {
                SoundEngine.play(Sfx.WHOOSH, 0.9f, 2f)
            } else {
                fx.particles.smoke(sc.foeX, sc.foeY, 16, dp(40f), 0xFF1A1420.toInt(), 1f)
                SoundEngine.play(Sfx.WHOOSH, 1f, 1.7f)
            }
            BossBrain.Special.GRAB -> if (!released) {
                SoundEngine.play(Sfx.VORTEX, 0.7f, 0.6f)
            } else {
                sc.screen.shake(dp(10f))
                SoundEngine.play(Sfx.VORTEX, 1f, 0.8f)
            }
            else -> Unit
        }
    }

    fun onCue(c: BossBrain.Cue, lane: Float, amount: Float) {
        val ps = fx.particles
        val theme = b.boss.theme
        when (c) {
            BossBrain.Cue.MANA_STOLEN -> {
                fx.addText(sc.meX, sc.meY - dp(90f), "⁦-${amount.toInt()}⁩ מאנה נגנבה!", 0xFFB46CFF.toInt(), dp(22f), 1.2f)
                stream(sc.meX, sc.meY - dp(20f), sc.foeX, sc.foeY, 0xFF7FA8FF.toInt(), 30)
                SoundEngine.play(Sfx.VORTEX, 0.6f, 1.5f)
            }
            BossBrain.Cue.ILLUSION_POP -> {
                val x = laneX(lane)
                ps.sparks(x, sc.foeY, 70, dp(900f), 0xFFE6E0FF.toInt(), dp(3f), 0.7f, dp(500f))
                fx.addRing(x, sc.foeY, dp(20f), dp(140f), theme, 0.5f, dp(5f))
                fx.addText(x, sc.foeY + dp(110f), "אשליה!", 0xFFE6E0FF.toInt(), dp(26f), 1.0f)
                SoundEngine.play(Sfx.REFLECT, 0.8f, 1.5f)
            }
            BossBrain.Cue.SPELL_COPIED -> {
                fx.addRing(sc.foeX, sc.foeY, dp(20f), dp(150f), theme, 0.5f, dp(5f))
                fx.addText(sc.foeX, sc.foeY + dp(120f), "הועתק!", theme, dp(24f), 1.0f)
                SoundEngine.play(Sfx.COMBO_MIRROR, 0.6f, 1.2f)
            }
            BossBrain.Cue.BATS_CLEARED -> {
                ps.burst(sc.meX, sc.meY - dp(20f), 80, dp(700f), 0xFFFFE6A0.toInt(), dp(12f), 0.6f)
                ps.smoke(sc.meX, sc.meY - dp(20f), 14, dp(30f), 0xFF1A1420.toInt(), 1f)
                fx.addText(sc.meX, sc.meY - dp(100f), "העטלפים ברחו!", 0xFFFFE08A.toInt(), dp(26f), 1.2f)
                SoundEngine.play(Sfx.WHOOSH, 1f, 1.6f)
            }
            BossBrain.Cue.BAT_LATCHED -> {
                fx.addText(sc.meX, sc.meY - dp(80f), "עטלף נצמד!", 0xFFFF8A8A.toInt(), dp(18f), 0.9f)
                Haptics.hitTaken(false)
            }
            BossBrain.Cue.SPELLS_GRABBED -> {
                sc.screen.flash(theme, 0.4f)
                fx.addText(sc.w / 2f, sc.h * 0.55f, "ידי הצל חטפו ⁦${amount.toInt()}⁩ לחשים!", theme, dp(26f), 1.5f, vy = -10f)
                SoundEngine.play(Sfx.REFLECT, 1f, 0.7f)
            }
            BossBrain.Cue.PHASE -> {
                sc.screen.flash(theme, 0.7f)
                sc.screen.shake(dp(16f))
                fx.addRing(sc.foeX, sc.foeY, dp(30f), sc.w * 0.8f, theme, 0.9f, dp(10f))
                fx.addText(sc.w / 2f, sc.h * 0.42f, "שלב ${amount.toInt()}!", theme, dp(60f), 1.6f, vy = -15f)
                SoundEngine.play(Sfx.BIG_BOOM, 0.8f, 0.8f)
                Haptics.knockout()
            }
            BossBrain.Cue.FIRE_WEAK -> if (fireWeakCooldown <= 0f) {
                fireWeakCooldown = 2f
                fx.addText(laneX(lane), sc.foeY + dp(130f), "חולשה לאש!", 0xFFFF9A3A.toInt(), dp(22f), 1.0f)
            }
            BossBrain.Cue.LIFESTEAL -> {
                stream(sc.meX, sc.meY - dp(20f), sc.foeX, sc.foeY, 0xFFFF2A4A.toInt(), 24)
                fx.addText(sc.foeX + dp(70f), sc.foeY, "⁦+${amount.toInt()}⁩", 0xFFFF5A6A.toInt(), dp(22f), 1.0f)
            }
            BossBrain.Cue.SPLIT -> ps.smoke(sc.foeX, sc.foeY, 10, dp(40f), 0xFF2A1A3A.toInt(), 0.8f)
            BossBrain.Cue.VANISHED -> Unit
        }
    }

    /** Particles flowing from (x0, y0) to (x1, y1) (stolen mana, drained blood). */
    private fun stream(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, n: Int) {
        val ang = atan2(y1 - y0, x1 - x0)
        repeat(n) {
            val sp = dp(500f + Random.nextFloat() * 400f)
            val a = ang + rnd(0.25f)
            fx.particles.spawn(PK.GLOW, x0 + rnd(dp(20f)), y0 + rnd(dp(20f)), cos(a) * sp, sin(a) * sp, 0.9f, dp(10f), dp(3f), color, color, 0.3f, 0f)
        }
    }

    fun onBossDefeated() {
        v.darkness = min(v.darkness, 0.5f)
        v.bats = 0
        v.strings = 0f
    }
}
