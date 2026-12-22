package com.spellcast.duel.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.fx.CrystalBossArt
import com.spellcast.duel.fx.DreamBossArt
import com.spellcast.duel.fx.GateBossArt
import com.spellcast.duel.fx.FxAssets
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.fx.WizardArt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Draws the mechanics of the later worlds' bosses (chapter 10 on): every [WorldHud] (a meter
 * under the boss and a badge over it), their lane targets, their projectiles and moments.
 */
internal class WorldsBossLayer(private val sc: DuelScene, private val b: BossBrain) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val add = FxAssets.additive()
    private val addStroke = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD }
    private val path = Path()
    private val rect = RectF()

    private val fx get() = sc.fx
    private val m get() = b.mech
    private val time get() = sc.time
    private val glow get() = b.boss.glow
    private fun dp(x: Float) = sc.dp(x)
    private fun rnd(r: Float) = (Random.nextFloat() - 0.5f) * 2f * r
    private fun laneX(lane: Float) = sc.foeX + lane * sc.laneW
    private fun a(c: Int, k: Float) = ParticleSystem.withAlpha(c, k.coerceIn(0f, 1f))

    // ------------------------------------------------------------------
    // Update
    // ------------------------------------------------------------------

    fun update(dt: Float) {
        val ps = fx.particles
        when (val mm = m) {
            // A hot boiler leaks steam from the golem's valves.
            is SteamGolemMech -> if (Random.nextFloat() < dt * 24f * mm.heat) {
                val side = if (Random.nextBoolean()) -1f else 1f
                ps.spawn(PK.SMOKE, sc.foeX + side * dp(44f), sc.foeY - dp(30f), side * dp(40f + Random.nextFloat() * 40f), -dp(60f), 0.9f,
                    dp(10f), dp(34f), 0xFFE8F0F8.toInt(), 0xFFB0B8C0.toInt(), 0.8f, 0f)
            }
            // Sparks fly off the Forgemaster's anvil.
            is ForgemasterMech -> if (b.special == BossBrain.Special.FORGE && Random.nextFloat() < dt * 30f) {
                ps.sparks(sc.foeX + dp(40f), sc.foeY + dp(20f), 3, dp(400f), 0xFFFFB050.toInt(), dp(2.5f), 0.5f, dp(500f))
            }
            else -> Unit
        }
        // Sleepy sparkles drift around a drowsy player.
        val dm = m as? DreamMech
        if (dm != null && Random.nextFloat() < dt * (4f + 26f * dm.drowsy)) {
            ps.spawn(PK.GLOW, sc.meX + rnd(dp(70f)), sc.meY + rnd(dp(50f)), rnd(dp(15f)), -dp(20f), 1.2f, dp(6f), dp(2f), 0xFFFFE6A0.toInt(), DreamBossArt.LAVENDER, 1f, 0f)
        }
    }

    // ------------------------------------------------------------------
    // Under the boss: lane targets
    // ------------------------------------------------------------------

    fun drawUnder(canvas: Canvas) {
        val mm = m ?: return
        for (t in mm.laneTargets) when (t.kind) {
            MechTarget.Kind.TOY -> drawToy(canvas, t)
            MechTarget.Kind.COG -> drawCog(canvas, t)
            MechTarget.Kind.CRYSTAL -> drawCrystalTarget(canvas, t)
            MechTarget.Kind.BALLOON_RED, MechTarget.Kind.BALLOON_BLACK -> drawBalloon(canvas, t)
            MechTarget.Kind.SHEEP -> drawSheep(canvas, t, (mm as? DreamMech)?.let { DreamMech.SHEEP_JUMP } ?: 0f)
            MechTarget.Kind.STAR_NODE -> drawStarNode(canvas, t)
            else -> Unit
        }
        if (mm is GateMech && mm.line > 0f) drawConstellation(canvas, mm)
        if (mm is CrystalMech && mm.hopping) drawCracks(canvas, mm)
        if (mm is CircusMech && mm.swaying) drawWire(canvas, mm)
    }

    /** The high wire across the arena, sagging under the boss. */
    private fun drawWire(canvas: Canvas, mm: CircusMech) {
        val y = sc.foeY + dp(66f)
        val bx = laneX(mm.swayLane)
        path.reset()
        path.moveTo(0f, y - dp(10f))
        path.quadTo(bx, y + dp(16f), sc.w.toFloat(), y - dp(10f))
        stroke.strokeWidth = dp(3f)
        stroke.color = 0xFFD8C8A0.toInt()
        canvas.drawPath(path, stroke)
        // Poles at both ends.
        paint.color = 0xFF6A4A2A.toInt()
        canvas.drawRect(dp(6f), y - dp(14f), dp(14f), y + dp(120f), paint)
        canvas.drawRect(sc.w - dp(14f), y - dp(14f), sc.w - dp(6f), y + dp(120f), paint)
    }

    /** A lucky (red) or trap (black) balloon; the ring shows how long until it floats off. */
    private fun drawBalloon(canvas: Canvas, t: MechTarget) {
        val s = targetScale(t)
        if (s <= 0.02f) return
        val red = t.kind == MechTarget.Kind.BALLOON_RED
        val x = laneX(t.lane) + sin(time * 1.7f + t.lane) * dp(6f)
        // It rises slowly as it waits.
        val y = sc.foeY + dp(30f) - t.age * dp(4f)
        if (red) WizardArt.glowSprite(canvas, x, y, dp(56f) * s, 0xFFFF4A4A.toInt(), 0.3f + 0.2f * sin(time * 5f))
        else WizardArt.glowSprite(canvas, x, y, dp(50f) * s, 0xFFB070FF.toInt(), 0.2f)
        com.spellcast.duel.fx.CircusBossArt.balloon(canvas, x, y, dp(22f) * s, if (red) 0xFFE8283C.toInt() else 0xFF241A2E.toInt(), sin(time * 2f + t.lane))
        if (!red) {
            // A grinning skull face on the trap.
            text.textSize = dp(16f) * s
            text.color = 0xFFE0C8FF.toInt()
            canvas.drawText("☠", x, y + dp(6f), text)
        }
        val k = (1f - t.age / CircusMech.BALLOON_LIFE).coerceIn(0f, 1f)
        addStroke.strokeWidth = dp(3f)
        addStroke.color = a(if (red) 0xFFFFC04A.toInt() else 0xFFB070FF.toInt(), 0.7f)
        rect.set(x - dp(32f), y - dp(34f), x + dp(32f), y + dp(30f))
        canvas.drawArc(rect, -90f, 360f * k, false, addStroke)
    }

    /**
     * A dream sheep trotting toward a little fence; the ring shows how long until it leaps.
     * [jump] = 0 for a mega boss's minion (it doesn't leap).
     */
    private fun drawSheep(canvas: Canvas, t: MechTarget, jump: Float) {
        val s = targetScale(t)
        if (s <= 0.02f) return
        val x = laneX(t.lane)
        val y = sc.foeY + dp(40f)
        val dir = if (t.lane < 0f) -1f else 1f
        val k = if (jump > 0f) (t.age / jump).coerceIn(0f, 1f) else 0f
        // The fence it will leap, on the outside of the lane.
        val fx0 = x + dir * dp(42f)
        stroke.strokeWidth = dp(3f)
        stroke.color = 0xFFB89A70.toInt()
        canvas.drawLine(fx0, y + dp(6f), fx0, y + dp(34f), stroke)
        canvas.drawLine(fx0 + dir * dp(14f), y + dp(6f), fx0 + dir * dp(14f), y + dp(34f), stroke)
        canvas.drawLine(fx0 - dir * dp(4f), y + dp(14f), fx0 + dir * dp(18f), y + dp(14f), stroke)
        canvas.drawLine(fx0 - dir * dp(4f), y + dp(26f), fx0 + dir * dp(18f), y + dp(26f), stroke)
        // The last second it crouches and starts to hop.
        val hop = if (k > 0.82f) ((k - 0.82f) / 0.18f) * (0.6f + 0.4f * sin(time * 14f)) else 0.15f * kotlin.math.abs(sin(time * 5f + t.lane))
        WizardArt.glowSprite(canvas, x, y, dp(54f) * s, DreamBossArt.LAVENDER, 0.25f + 0.35f * k)
        DreamBossArt.sheep(canvas, x + dir * k * dp(14f), y + dp(8f), dp(26f) * s, time + t.lane, dir, hop)
        if (t.hitFlash > 0f) WizardArt.glowSprite(canvas, x, y, dp(50f), 0xFFFFFFFF.toInt(), t.hitFlash * 0.6f)
        if (jump > 0f) {
            addStroke.strokeWidth = dp(3f)
            addStroke.color = a(if (k > 0.75f) 0xFFFF7A9A.toInt() else 0xFFE8E0FF.toInt(), 0.75f)
            rect.set(x - dp(34f), y - dp(28f), x + dp(34f), y + dp(40f))
            canvas.drawArc(rect, -90f, 360f * (1f - k), false, addStroke)
        }
    }

    private fun starNodeY() = sc.foeY - dp(10f)

    /** A star hung in a side lane, twinkling. */
    private fun drawStarNode(canvas: Canvas, t: MechTarget) {
        val s = targetScale(t)
        if (s <= 0.02f) return
        val x = laneX(t.lane)
        val y = starNodeY() + sin(time * 1.4f + t.lane) * dp(5f)
        val tw = 0.5f + 0.5f * sin(time * 6f + t.lane * 2f)
        WizardArt.glowSprite(canvas, x, y, dp(60f) * s, GateBossArt.WHITE_GOLD, 0.35f + 0.25f * tw)
        GateBossArt.star(canvas, x, y, dp(18f + 3f * tw) * s, GateBossArt.WHITE_GOLD, time * 0.6f + t.lane)
        GateBossArt.star(canvas, x, y, dp(8f) * s, 0xFFFFFFFF.toInt(), -time + t.lane)
        if (t.hitFlash > 0f) WizardArt.glowSprite(canvas, x, y, dp(50f), 0xFFFFFFFF.toInt(), t.hitFlash * 0.6f)
    }

    /** The line of light growing from star to star; the brighter part is how close it is to striking. */
    private fun drawConstellation(canvas: Canvas, mm: GateMech) {
        val stars = mm.laneTargets.filter { it.alive && it.kind == MechTarget.Kind.STAR_NODE }
        if (stars.size < 2) return
        val x0 = laneX(stars[0].lane); val x1 = laneX(stars[1].lane)
        val y = starNodeY()
        val k = mm.line
        // The full path, faint, through the boss.
        addStroke.strokeWidth = dp(2f)
        addStroke.color = a(GateBossArt.WHITE_GOLD, 0.25f)
        canvas.drawLine(x0, y, x1, y, addStroke)
        // Both ends grow toward the middle.
        val mid = (x0 + x1) / 2f
        addStroke.strokeWidth = dp(4f + 4f * k)
        addStroke.color = a(if (k > 0.7f && sin(time * 16f) > 0f) 0xFFFF8A6A.toInt() else GateBossArt.GOLD, 0.6f + 0.4f * k)
        canvas.drawLine(x0, y, x0 + (mid - x0) * k, y, addStroke)
        canvas.drawLine(x1, y, x1 + (mid - x1) * k, y, addStroke)
        WizardArt.glowSprite(canvas, x0 + (mid - x0) * k, y, dp(26f), GateBossArt.GOLD, 0.6f)
        WizardArt.glowSprite(canvas, x1 + (mid - x1) * k, y, dp(26f), GateBossArt.GOLD, 0.6f)
    }

    /** Light cracks in the ground where a hopping boss comes up; brighter as it gets close. */
    private fun drawCracks(canvas: Canvas, mm: CrystalMech) {
        val x = laneX(mm.nextLane)
        val y = sc.foeY + dp(56f)
        val k = (1f - mm.hopLeft / mm.hopTotal).coerceIn(0f, 1f)
        val pulse = 0.5f + 0.5f * sin(time * (8f + 16f * k))
        WizardArt.glowSprite(canvas, x, y, dp(60f + 50f * k), glow, 0.15f + 0.45f * k * pulse)
        addStroke.strokeWidth = dp(2.5f + 2f * k)
        addStroke.color = a(glow, 0.35f + 0.6f * k)
        for (i in 0 until 6) {
            val an = i * 1.047f + 0.3f
            val len = dp(18f + 34f * k) * (0.7f + 0.3f * ((i * 37) % 5) / 4f)
            val mx = x + cos(an) * len * 0.5f + dp(4f) * sin(i * 2.1f)
            val my = y + sin(an) * len * 0.22f
            canvas.drawLine(x, y, mx, my, addStroke)
            canvas.drawLine(mx, my, x + cos(an) * len, y + sin(an) * len * 0.3f, addStroke)
        }
    }

    /** A living crystal shard minion (the Mountain's Heart). */
    private fun drawCrystalTarget(canvas: Canvas, t: MechTarget) {
        val s = targetScale(t)
        if (s <= 0.02f) return
        val x = laneX(t.lane)
        val y = sc.foeY + dp(46f) + sin(time * 2.4f + t.lane) * dp(6f)
        WizardArt.glowSprite(canvas, x, y - dp(24f), dp(70f) * s, CrystalBossArt.TEAL, 0.35f + 0.4f * t.hitFlash)
        CrystalBossArt.cluster(canvas, x, y, dp(44f) * s, 0xFF9AF8E8.toInt(), 3)
        targetBar(canvas, x, y + dp(14f), t)
    }

    private fun targetBar(canvas: Canvas, x: Float, y: Float, t: MechTarget) {
        val w = dp(54f)
        paint.color = 0xAA000000.toInt()
        rect.set(x - w / 2f, y, x + w / 2f, y + dp(6f))
        canvas.drawRoundRect(rect, dp(3f), dp(3f), paint)
        paint.color = glow
        rect.set(x + w / 2f - w * (t.hp / t.maxHp).coerceIn(0f, 1f), y, x + w / 2f, y + dp(6f))
        canvas.drawRoundRect(rect, dp(3f), dp(3f), paint)
    }

    private fun targetScale(t: MechTarget) = t.appear * (1f - t.pop) * (1f + 0.08f * t.hitFlash)

    /** A wind-up toy soldier with a key on its back and a fuse ring that burns down. */
    private fun drawToy(canvas: Canvas, t: MechTarget) {
        val s = targetScale(t)
        if (s <= 0.02f) return
        val x = laneX(t.lane)
        val waddle = sin(time * 9f + t.lane) * dp(3f)
        val y = sc.foeY + dp(40f) + waddle * 0.4f
        val r = dp(24f) * s
        val fuse = (t.age / TinkerMech.FUSE).coerceIn(0f, 1f)
        WizardArt.glowSprite(canvas, x, y, dp(70f) * s, if (fuse > 0.7f) 0xFFFF5A3A.toInt() else 0xFFFFC070.toInt(), 0.3f + 0.3f * fuse * (0.5f + 0.5f * sin(time * 14f)))
        // Body: a little tin drum soldier.
        paint.color = 0xFFB83A2A.toInt()
        rect.set(x - r * 0.6f, y - r * 0.5f, x + r * 0.6f, y + r * 0.7f)
        canvas.drawRoundRect(rect, r * 0.2f, r * 0.2f, paint)
        paint.color = 0xFFE8C060.toInt()
        canvas.drawRect(x - r * 0.6f, y - r * 0.1f, x + r * 0.6f, y + r * 0.05f, paint)
        // Head and tall hat.
        paint.color = 0xFFF0D0B0.toInt()
        canvas.drawCircle(x, y - r * 0.8f, r * 0.35f, paint)
        paint.color = 0xFF1A1A2A.toInt()
        canvas.drawRect(x - r * 0.3f, y - r * 1.6f, x + r * 0.3f, y - r * 1.0f, paint)
        canvas.drawCircle(x - r * 0.12f, y - r * 0.82f, r * 0.05f, paint)
        canvas.drawCircle(x + r * 0.12f, y - r * 0.82f, r * 0.05f, paint)
        // Legs marching.
        stroke.strokeWidth = r * 0.18f
        stroke.color = 0xFF2A2A3A.toInt()
        canvas.drawLine(x - r * 0.25f, y + r * 0.7f, x - r * 0.25f + waddle, y + r * 1.15f, stroke)
        canvas.drawLine(x + r * 0.25f, y + r * 0.7f, x + r * 0.25f - waddle, y + r * 1.15f, stroke)
        // The wind-up key, turning.
        val k = time * 6f
        stroke.strokeWidth = r * 0.12f
        stroke.color = 0xFFD8B060.toInt()
        canvas.drawLine(x + r * 0.6f, y, x + r * 0.95f, y, stroke)
        canvas.drawLine(x + r * 0.95f, y - r * 0.35f * cos(k), x + r * 0.95f, y + r * 0.35f * cos(k), stroke)
        // The fuse: a ring that empties.
        addStroke.strokeWidth = dp(4f) * s
        addStroke.color = a(if (fuse > 0.7f) 0xFFFF5A3A.toInt() else 0xFFFFE08A.toInt(), 0.9f)
        rect.set(x - r * 1.5f, y - r * 1.5f, x + r * 1.5f, y + r * 1.5f)
        canvas.drawArc(rect, -90f, 360f * (1f - fuse), false, addStroke)
        if (fuse > 0.7f && Random.nextFloat() < 0.5f) fx.particles.sparks(x, y - r * 1.6f, 1, dp(200f), 0xFFFFB040.toInt(), dp(2f), 0.3f, 0f)
    }

    /** A great brass gear that turns, with a glowing core feeding the boss's shield. */
    private fun drawCog(canvas: Canvas, t: MechTarget) {
        val s = targetScale(t)
        if (s <= 0.02f) return
        val x = laneX(t.lane)
        val y = sc.foeY + dp(30f)
        val r = dp(30f) * s
        WizardArt.glowSprite(canvas, x, y, dp(90f) * s, glow, 0.3f + 0.1f * sin(time * 3f))
        cog(canvas, x, y, r, time * 50f * (if (t.lane < 0f) 1f else -1f), 0xFFC89A48.toInt())
        WizardArt.glowSprite(canvas, x, y, r * 0.7f, 0xFFFFE6A0.toInt(), 0.8f)
        // A beam of power from the gear to the boss.
        if (t.alive) {
            addStroke.strokeWidth = dp(3f)
            addStroke.color = a(glow, 0.25f + 0.2f * sin(time * 8f))
            canvas.drawLine(x, y, sc.foeX, sc.foeY - dp(20f), addStroke)
        }
        val hp = (t.hp / t.maxHp).coerceIn(0f, 1f)
        paint.color = 0xAA06040C.toInt()
        rect.set(x - dp(28f), y + r * 1.5f, x + dp(28f), y + r * 1.5f + dp(6f))
        canvas.drawRoundRect(rect, dp(3f), dp(3f), paint)
        paint.color = 0xFFFFD070.toInt()
        rect.set(x + dp(28f) - dp(56f) * hp, y + r * 1.5f, x + dp(28f), y + r * 1.5f + dp(6f))
        canvas.drawRoundRect(rect, dp(3f), dp(3f), paint)
    }

    private fun cog(canvas: Canvas, x: Float, y: Float, r: Float, deg: Float, color: Int) {
        canvas.save()
        canvas.rotate(deg, x, y)
        paint.color = color
        for (i in 0 until 10) {
            canvas.save()
            canvas.rotate(i * 36f, x, y)
            canvas.drawRect(x - r * 0.17f, y - r * 1.25f, x + r * 0.17f, y - r * 0.8f, paint)
            canvas.restore()
        }
        canvas.drawCircle(x, y, r, paint)
        paint.color = WizardArt.darken(color, 0.45f)
        for (i in 0 until 4) {
            val an = i * 1.5708f + 0.785f
            canvas.drawCircle(x + cos(an) * r * 0.55f, y + sin(an) * r * 0.55f, r * 0.17f, paint)
        }
        canvas.drawCircle(x, y, r * 0.28f, paint)
        canvas.restore()
    }

    // ------------------------------------------------------------------
    // Over the boss: the shared meter and badge, and a few per-boss overlays
    // ------------------------------------------------------------------

    fun drawOnBoss(canvas: Canvas) {
        // A boss standing in a side lane (the crystal hoppers) is drawn as its one figure.
        val x = sc.foeX + (b.figures.firstOrNull { it.real }?.lane ?: 0f) * sc.laneW
        val y = sc.foeY
        when (val mm = m) {
            is MusicBoxMech -> {
                // The beat ring shrinks onto her; on the beat it flashes gold.
                if (mm.open()) {
                    addStroke.strokeWidth = dp(6f)
                    addStroke.color = a(0xFFFFE070.toInt(), 0.8f)
                    canvas.drawCircle(x, y, dp(95f), addStroke)
                    WizardArt.glowSprite(canvas, x, y, dp(150f), 0xFFFFE070.toInt(), 0.18f)
                } else {
                    val k = mm.beatPhase()
                    addStroke.strokeWidth = dp(3f)
                    addStroke.color = a(0xFFFF9AC8.toInt(), 0.3f + 0.5f * k)
                    canvas.drawCircle(x, y, dp(95f) + dp(110f) * (1f - k), addStroke)
                }
                // Floating notes.
                for (i in 0 until 3) {
                    val an = time * 1.4f + i * 2.094f
                    note(canvas, x + cos(an) * dp(80f), y - dp(40f) + sin(an * 1.3f) * dp(30f), dp(9f), 0xFFFFC8E8.toInt())
                }
            }
            is CuckooOwlMech -> if (b.special == BossBrain.Special.CLOCK_DOOR) {
                // The little door is open: a bright target.
                val pulse = 0.5f + 0.5f * sin(time * 12f)
                addStroke.strokeWidth = dp(5f)
                addStroke.color = a(0xFFFFE6A0.toInt(), 0.6f + 0.4f * pulse)
                canvas.drawCircle(x, y - dp(20f), dp(60f) + pulse * dp(10f), addStroke)
                WizardArt.glowSprite(canvas, x, y - dp(20f), dp(120f), 0xFFFFE6A0.toInt(), 0.25f + 0.2f * pulse)
            }
            is ForgemasterMech -> for (i in 0 until mm.plates) {
                // Armor plates hover in front of him.
                val an = time * 0.8f + i * 2.094f
                val px = x + cos(an) * dp(70f)
                val py = y + sin(an) * dp(24f)
                paint.color = 0xFF8A8C94.toInt()
                rect.set(px - dp(14f), py - dp(18f), px + dp(14f), py + dp(18f))
                canvas.drawRoundRect(rect, dp(4f), dp(4f), paint)
                addStroke.strokeWidth = dp(2f)
                addStroke.color = a(0xFFFF8A2A.toInt(), 0.7f)
                canvas.drawRoundRect(rect, dp(4f), dp(4f), addStroke)
            }
            is SteamGolemMech -> if (mm.heat > 0.6f) WizardArt.glowSprite(canvas, x, y, dp(160f), 0xFFFF6A2A.toInt(), (mm.heat - 0.6f) * 0.7f)
            is GrandClockmakerMech -> if (mm.overclock > 0.05f) {
                // The clock hands race faster with the overclock.
                val sp = time * (2f + mm.overclock * 14f)
                addStroke.strokeWidth = dp(3f)
                addStroke.color = a(glow, 0.5f + 0.4f * mm.overclock)
                canvas.drawLine(x, y - dp(140f), x + cos(sp) * dp(26f), y - dp(140f) + sin(sp) * dp(26f), addStroke)
                canvas.drawLine(x, y - dp(140f), x + cos(sp / 12f) * dp(18f), y - dp(140f) + sin(sp / 12f) * dp(18f), addStroke)
                canvas.drawCircle(x, y - dp(140f), dp(30f), addStroke)
            }
            is ResonantGolemMech -> if (mm.streak >= 2) {
                // The resonance rings louder with every hit of the same element.
                val c = CrystalBossArt.SPECTRUM[listOf(0, 4, 2)[mm.lastElement.coerceIn(0, 2)]]
                for (i in 0 until mm.streak) {
                    val k = (time * 1.6f + i / mm.streak.toFloat()) % 1f
                    addStroke.strokeWidth = dp(3f)
                    addStroke.color = a(c, 0.55f * (1f - k))
                    canvas.drawCircle(x, y - dp(12f), dp(40f) + k * dp(90f), addStroke)
                }
            }
            is PrismFairyMech -> if (mm.locked) {
                // The rainbow lock: three gems over her head; the played ones go dark.
                val order = intArrayOf(mm.lock0, mm.lock1, mm.lock2)
                for (i in 0 until 3) {
                    // A row under her feet; the next color to play pulses.
                    val gx = x + (i - 1) * dp(34f)
                    val gy = y + dp(104f) + sin(time * 3f + i) * dp(3f)
                    val c = CrystalBossArt.SPECTRUM[listOf(0, 4, 2)[order[i]]]
                    val done = i < mm.step
                    if (!done) WizardArt.glowSprite(canvas, gx, gy - dp(10f), dp(30f), c, if (i == mm.step) 0.6f + 0.3f * sin(time * 8f) else 0.3f)
                    CrystalBossArt.gem(canvas, gx, gy, dp(14f), dp(22f), if (done) 0xFF3A3A44.toInt() else c, 0f, if (done) 0.1f else 0.7f)
                }
            } else WizardArt.glowSprite(canvas, x, y, dp(150f), 0xFFFFF0A0.toInt(), 0.2f + 0.1f * sin(time * 6f))
            is FireEaterMech -> if (mm.doused > 0f) {
                // Smoke curls from the doused torches.
                for (i in 0 until 3) {
                    val k = (time * 0.8f + i / 3f) % 1f
                    paint.color = a(0xFF9AA0A8.toInt(), 0.5f * (1f - k))
                    canvas.drawCircle(x + (if (i % 2 == 0) -1f else 1f) * dp(56f), y - dp(50f) - k * dp(50f), dp(8f) + k * dp(14f), paint)
                }
            }
            is KnifeThrowerMech -> if (mm.blind > 0f) {
                // The blindfold pulled over her eyes.
                stroke.strokeWidth = dp(7f)
                stroke.color = 0xFF7A3AC8.toInt()
                canvas.drawLine(x - dp(18f), y - dp(28f), x + dp(18f), y - dp(28f), stroke)
                addStroke.strokeWidth = dp(2f)
                for (i in 0 until 3) {
                    val k = (time * 1.2f + i / 3f) % 1f
                    addStroke.color = a(0xFFB070FF.toInt(), 0.4f * (1f - k))
                    canvas.drawCircle(x, y - dp(28f), dp(30f) + k * dp(70f), addStroke)
                }
            } else if (mm.dazzled > 0f) {
                WizardArt.glowSprite(canvas, x, y - dp(28f), dp(90f), 0xFFFFF0A0.toInt(), 0.45f * (mm.dazzled / KnifeThrowerMech.DAZZLE_TIME))
            }
            is StrongmanMech -> if (mm.stunned > 0f) stars(canvas, x, y - dp(100f))
            is RingmasterMech -> if (mm.stunned > 0f) stars(canvas, x, y - dp(140f))
            is TeddyMech -> {
                // The ring of the second hit: closes as the chance to tear the seams runs out.
                val w = mm.pairWindow / TeddyMech.PAIR_WINDOW
                if (w > 0f) {
                    addStroke.strokeWidth = dp(4f)
                    addStroke.color = a(0xFFFF8AB0.toInt(), 0.4f + 0.5f * w)
                    rect.set(x - dp(90f), y - dp(130f), x + dp(90f), y + dp(80f))
                    canvas.drawArc(rect, -90f, 360f * w, false, addStroke)
                }
                if (mm.torn > 0f) {
                    // Stuffing bursts from the seam.
                    WizardArt.glowSprite(canvas, x, y, dp(60f), 0xFFFFF0F4.toInt(), mm.torn * 0.6f)
                }
            }
            else -> Unit
        }
        if (m is DreamMech) drawDreamExtras(canvas, m as DreamMech, x, y)
        if (m is GateMech) drawGateExtras(canvas, m as GateMech, x, y)
        if (m is CrystalMech) drawCrystalExtras(canvas, m as CrystalMech, x, y)
        val hud = m as? WorldHud ?: return
        hud.gauge?.let { drawGauge(canvas, it) }
        hud.badge?.let { badge ->
            // Beside the boss's shoulder, clear of the name and the HP bar.
            val bx = x + dp(96f)
            val by = y - dp(84f)
            paint.color = 0xAA06040C.toInt()
            rect.set(bx - dp(30f), by - dp(20f), bx + dp(30f), by + dp(8f))
            canvas.drawRoundRect(rect, dp(10f), dp(10f), paint)
            text.textSize = dp(18f)
            text.color = 0xFFFFFFFF.toInt()
            canvas.drawText(badge, bx, by, text)
        }
    }

    /** The sky over a day-and-night boss, fear's darkness, and sleep around the player. */
    private fun drawDreamExtras(canvas: Canvas, mm: DreamMech, x: Float, y: Float) {
        if (mm.skyOn) {
            // The sun or the moon beside the boss; it sinks while the sky is about to turn.
            val k = (mm.turnIn / 1.6f).coerceIn(0f, 1f)
            val sy = y - dp(84f) + (1f - k) * dp(40f)
            val x = x - dp(84f)
            if (mm.night) {
                WizardArt.glowSprite(canvas, x, sy, dp(70f), 0xFF9AA8FF.toInt(), 0.4f * k)
                DreamBossArt.crescent(canvas, x, sy, dp(16f), a(DreamBossArt.MOON, k))
            } else if (k > 0.05f) {
                canvas.saveLayerAlpha(x - dp(60f), sy - dp(60f), x + dp(60f), sy + dp(60f), (255 * k).toInt())
                DreamBossArt.sun(canvas, x, sy, dp(14f), time)
                canvas.restore()
            }
        }
        if (mm.fear > 0.05f) {
            // Fear closes in from the edges of the screen.
            val f = mm.fear
            for (i in 0 until 4) {
                val ex = if (i % 2 == 0) 0f else sc.w.toFloat()
                val ey = if (i < 2) sc.meY else sc.foeY
                WizardArt.glowSprite(canvas, ex, ey, dp(160f + 160f * f), 0xFF06020C.toInt(), 0.55f * f)
            }
            // Eyes open in the dark as it grows.
            val eyes = (f * 6f).toInt()
            for (i in 0 until eyes) {
                val ex = if (i % 2 == 0) dp(30f + (i * 13) % 40) else sc.w - dp(30f + (i * 17) % 40)
                val ey = sc.foeY + dp(40f + i * 70f)
                val blink = if ((time + i) % 3.5f < 0.15f) 0.15f else 1f
                paint.color = a(0xFFE0C8FF.toInt(), 0.5f + 0.4f * f)
                canvas.drawOval(ex - dp(6f), ey - dp(3f) * blink, ex - dp(1f), ey + dp(3f) * blink, paint)
                canvas.drawOval(ex + dp(1f), ey - dp(3f) * blink, ex + dp(6f), ey + dp(3f) * blink, paint)
            }
        }
        if (mm.dozing > 0f || mm.drowsy > 0.4f) {
            // A sleepy veil over the player, and z's rising.
            val k = if (mm.dozing > 0f) 1f else (mm.drowsy - 0.4f) / 0.6f
            WizardArt.glowSprite(canvas, sc.meX, sc.meY, dp(140f), 0xFF3A2A70.toInt(), 0.35f * k)
            if (mm.dozing > 0f) DreamBossArt.zzz(canvas, sc.meX + dp(30f), sc.meY - dp(60f), dp(1.4f), time, 0xFFE8E0FF.toInt())
        }
    }

    /** Scales over the judge, the barrier of light, a star's heat, the archer's sight line. */
    private fun drawGateExtras(canvas: Canvas, mm: GateMech, x: Float, y: Float) {
        val judging = mm is JudgeMech || (mm is ArchonMech && mm.phase == 1)
        if (judging) {
            // Great golden scales over the head, tipped toward the heavier element.
            val sy = y - dp(80f)
            val sx = x - dp(112f)
            val tip = (mm.tilt / mm.tipAt.toFloat()).coerceIn(-1f, 1f) * 0.45f + sin(time * 1.5f) * 0.03f
            val arm = dp(40f)
            stroke.strokeWidth = dp(3f)
            stroke.color = GateBossArt.GOLD
            canvas.drawLine(sx, sy, sx, sy + dp(46f), stroke)
            val lx = sx - arm * cos(tip); val ly = sy + arm * sin(tip)
            val rx = sx + arm * cos(tip); val ry = sy - arm * sin(tip)
            canvas.drawLine(lx, ly, rx, ry, stroke)
            for ((px, py, col) in listOf(Triple(lx, ly, 0xFFFF6A30.toInt()), Triple(rx, ry, 0xFF7FD8FF.toInt()))) {
                stroke.strokeWidth = dp(1.5f)
                canvas.drawLine(px, py, px - dp(10f), py + dp(18f), stroke)
                canvas.drawLine(px, py, px + dp(10f), py + dp(18f), stroke)
                paint.color = GateBossArt.GOLD
                rect.set(px - dp(14f), py + dp(10f), px + dp(14f), py + dp(26f))
                canvas.drawArc(rect, 0f, 180f, true, paint)
                WizardArt.glowSprite(canvas, px, py + dp(18f), dp(22f), col, 0.35f)
            }
            text.textSize = dp(14f)
            text.color = 0xFFFFFFFF.toInt()
            canvas.drawText("🔥", lx, ly + dp(8f), text)
            canvas.drawText("❄", rx, ry + dp(8f), text)
        }
        if (mm.barrierOn) {
            // A dome of hexagons in front of the boss, fading as it weakens.
            val k = mm.barrier / mm.barrierMax
            val r = dp(110f)
            WizardArt.glowSprite(canvas, x, y, r * 1.3f, 0xFFE8F0FF.toInt(), 0.12f + 0.12f * k)
            addStroke.strokeWidth = dp(3f)
            addStroke.color = a(0xFFE8F4FF.toInt(), 0.35f + 0.5f * k)
            rect.set(x - r, y - r, x + r, y + r)
            canvas.drawArc(rect, 180f, 360f, false, addStroke)
            addStroke.strokeWidth = dp(1.5f)
            addStroke.color = a(0xFFC8E0FF.toInt(), 0.25f + 0.35f * k)
            for (row in -2..2) for (col in -3..3) {
                val hx = x + col * dp(30f) + (if (row % 2 == 0) 0f else dp(15f))
                val hy = y + row * dp(26f)
                if ((hx - x) * (hx - x) + (hy - y) * (hy - y) > (r - dp(12f)) * (r - dp(12f))) continue
                path.reset()
                for (i in 0 until 6) {
                    val an = i * 1.047f
                    val px = hx + cos(an) * dp(13f); val py = hy + sin(an) * dp(13f)
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, addStroke)
            }
        } else if (mm.exposed > 0f) stars(canvas, x, y - dp(110f))
        if (mm is NovaMech && mm.heat > 0.05f) {
            val flicker = if (mm.heat > 0.75f) 0.15f * sin(time * 20f) else 0f
            WizardArt.glowSprite(canvas, x, y - dp(20f), dp(120f + 80f * mm.heat), 0xFFFF6A20.toInt(), 0.2f + 0.4f * mm.heat + flicker)
        }
        if (b.special == BossBrain.Special.AIM) {
            // The archer's sight line to the player, brightening as the arrow is drawn.
            val k = b.charge
            addStroke.strokeWidth = dp(1.5f + 2f * k)
            addStroke.color = a(if (k > 0.8f && sin(time * 18f) > 0f) 0xFFFF6A6A.toInt() else GateBossArt.SKY, 0.3f + 0.6f * k)
            canvas.drawLine(x + dp(40f), y - dp(26f), sc.meX, sc.meY, addStroke)
            WizardArt.glowSprite(canvas, sc.meX, sc.meY, dp(40f + 40f * (1f - k)), 0xFFFF6A6A.toInt(), 0.25f * k)
        }
    }

    /** Little stars circling a dazed head. */
    private fun stars(canvas: Canvas, x: Float, y: Float) {
        text.textSize = dp(16f)
        text.color = 0xFFFFE070.toInt()
        for (i in 0 until 3) {
            val an = time * 4f + i * 2.094f
            canvas.drawText("★", x + cos(an) * dp(28f), y + sin(an) * dp(8f), text)
        }
    }

    /** Shards circling the boss and crystals at the player's feet. */
    private fun drawCrystalExtras(canvas: Canvas, mm: CrystalMech, x: Float, y: Float) {
        for (i in 0 until mm.shards) {
            val an = time * 1.5f + i * 6.283f / mm.shards
            val sx = x + cos(an) * dp(78f)
            val sy = y - dp(10f) + sin(an) * dp(28f)
            CrystalBossArt.gem(canvas, sx, sy + dp(10f), dp(10f), dp(24f), 0xFFB8D8FF.toInt(), an * 57.3f, 0.7f)
        }
        if (mm.crystals > 0) {
            val px = sc.meX
            val py = sc.meY + dp(64f)
            val drink = 0.5f + 0.5f * sin(time * 5f)
            for (i in 0 until mm.crystals) {
                val cx = px + (i - (mm.crystals - 1) / 2f) * dp(46f)
                WizardArt.glowSprite(canvas, cx, py - dp(16f), dp(40f), CrystalBossArt.TEAL, 0.25f + 0.2f * drink)
                CrystalBossArt.cluster(canvas, cx, py, dp(34f), 0xFF8AF8E0.toInt(), 3)
            }
            // A thin stream of mana flowing into them.
            addStroke.strokeWidth = dp(2f)
            addStroke.color = a(0xFF7FA8FF.toInt(), 0.3f + 0.3f * drink)
            canvas.drawLine(px, sc.meY - dp(10f), px, py - dp(20f), addStroke)
        }
    }

    /** A small meter under the boss (fills from the right, for RTL). */
    private fun drawGauge(canvas: Canvas, g: Gauge) {
        val w = dp(150f)
        val cx = sc.foeX
        val y = sc.foeY + dp(118f)
        paint.color = 0xAA06040C.toInt()
        rect.set(cx - w / 2f - dp(4f), y - dp(6f), cx + w / 2f + dp(4f), y + dp(6f))
        canvas.drawRoundRect(rect, dp(6f), dp(6f), paint)
        paint.color = if (g.danger && sin(time * 12f) > 0f) 0xFFFF5A5A.toInt() else g.color
        rect.set(cx + w / 2f - w * g.value.coerceIn(0f, 1f), y - dp(4f), cx + w / 2f, y + dp(4f))
        canvas.drawRoundRect(rect, dp(4f), dp(4f), paint)
        text.textSize = dp(13f)
        text.color = g.color
        canvas.drawText(g.label, cx, y + dp(22f), text)
    }

    private fun note(canvas: Canvas, x: Float, y: Float, r: Float, c: Int) {
        paint.color = c
        canvas.drawOval(x - r, y - r * 0.7f, x + r, y + r * 0.7f, paint)
        stroke.strokeWidth = r * 0.3f
        stroke.color = c
        canvas.drawLine(x + r * 0.85f, y, x + r * 0.85f, y - r * 3f, stroke)
        canvas.drawLine(x + r * 0.85f, y - r * 3f, x + r * 2f, y - r * 2.2f, stroke)
    }

    // ------------------------------------------------------------------
    // Projectiles
    // ------------------------------------------------------------------

    /** Draws a projectile of the later worlds; false for kinds it doesn't know. */
    fun drawShot(canvas: Canvas, p: Projectile, x: Float, y: Float): Boolean {
        val spin = time * 6f + p.id
        when (p.kind) {
            ShotKind.BOLT -> {
                // A spinning hex nut with a bolt through it.
                WizardArt.glowSprite(canvas, x, y, dp(46f), 0xFFFFD070.toInt(), 0.45f)
                canvas.save()
                canvas.rotate(spin * 57f, x, y)
                path.rewind()
                for (i in 0 until 6) {
                    val an = i * 1.0472f
                    val px = x + cos(an) * dp(13f)
                    val py = y + sin(an) * dp(13f)
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                paint.color = 0xFFB8A070.toInt()
                canvas.drawPath(path, paint)
                paint.color = 0xFF3A3020.toInt()
                canvas.drawCircle(x, y, dp(5f), paint)
                canvas.restore()
            }
            ShotKind.STEAM -> {
                val big = p.baseDamage > 18f
                val r = if (big) dp(30f) else dp(17f)
                WizardArt.glowSprite(canvas, x, y, r * 3f, 0xFFFFE0C0.toInt(), 0.35f)
                for (i in 0 until 5) {
                    val an = spin * 0.5f + i * 1.2566f
                    paint.color = if (i % 2 == 0) 0xDDF4F8FC.toInt() else 0xCCD8E0E8.toInt()
                    canvas.drawCircle(x + cos(an) * r * 0.5f, y + sin(an) * r * 0.5f, r * 0.6f, paint)
                }
                paint.color = 0xEEFFFFFF.toInt()
                canvas.drawCircle(x, y, r * 0.55f, paint)
            }
            ShotKind.SPRING -> {
                // A coiled spring bouncing at the player.
                WizardArt.glowSprite(canvas, x, y, dp(56f), 0xFFFF8A4A.toInt(), 0.5f)
                val squash = 1f + 0.35f * sin(time * 20f + p.id)
                stroke.strokeWidth = dp(3.5f)
                stroke.color = 0xFFD8D8E0.toInt()
                for (i in 0 until 5) {
                    val yy = y - dp(14f) * squash + i * dp(7f) * squash
                    canvas.drawLine(x - dp(11f), yy, x + dp(11f), yy + dp(3.5f) * squash, stroke)
                }
                WizardArt.glowSprite(canvas, x, y - dp(18f) * squash, dp(10f), 0xFFFF5A3A.toInt(), 1f)
            }
            ShotKind.CHIME -> {
                // A small golden bell.
                WizardArt.glowSprite(canvas, x, y, dp(50f), glow, 0.45f)
                canvas.save()
                canvas.rotate(sin(time * 10f + p.id) * 25f, x, y - dp(12f))
                path.rewind()
                path.moveTo(x - dp(13f), y + dp(9f))
                path.quadTo(x - dp(12f), y - dp(14f), x, y - dp(14f))
                path.quadTo(x + dp(12f), y - dp(14f), x + dp(13f), y + dp(9f))
                path.close()
                paint.color = 0xFFE8C058.toInt()
                canvas.drawPath(path, paint)
                paint.color = 0xFF8A6A20.toInt()
                canvas.drawCircle(x, y + dp(11f), dp(4f), paint)
                canvas.restore()
                addStroke.strokeWidth = dp(1.5f)
                addStroke.color = a(0xFFFFF0B0.toInt(), 0.5f + 0.5f * sin(time * 14f + p.id))
                canvas.drawCircle(x, y, dp(20f) + (time * 30f + p.id) % dp(10f), addStroke)
            }
            ShotKind.INGOT -> {
                // A glowing bar of molten metal, tumbling.
                val big = p.baseDamage > 18f
                val w = if (big) dp(34f) else dp(20f)
                WizardArt.glowSprite(canvas, x, y, w * 3.2f, 0xFFFF7A2A.toInt(), 0.5f)
                canvas.save()
                canvas.rotate(spin * 40f, x, y)
                paint.shader = android.graphics.LinearGradient(x - w, y, x + w, y, 0xFFFFE070.toInt(), 0xFFFF4A10.toInt(), android.graphics.Shader.TileMode.CLAMP)
                rect.set(x - w, y - w * 0.4f, x + w, y + w * 0.4f)
                canvas.drawRoundRect(rect, w * 0.15f, w * 0.15f, paint)
                paint.shader = null
                canvas.restore()
            }
            ShotKind.CRYSTAL, ShotKind.SPLINTER -> {
                val big = p.kind == ShotKind.CRYSTAL
                WizardArt.glowSprite(canvas, x, y, dp(if (big) 46f else 34f), if (big) CrystalBossArt.TEAL else 0xFF9AC8FF.toInt(), 0.45f)
                canvas.save()
                canvas.rotate(spin * 30f, x, y)
                CrystalBossArt.gem(canvas, x, y + dp(if (big) 13f else 10f), dp(if (big) 14f else 9f), dp(if (big) 26f else 22f), if (big) 0xFF9AF8E8.toInt() else 0xFFD0E8FF.toInt(), 0f, 0.8f)
                canvas.restore()
            }
            ShotKind.PRISM -> {
                // A spinning prism that sheds the rainbow.
                val c = CrystalBossArt.SPECTRUM[((time * 8f).toInt() + p.id) % CrystalBossArt.SPECTRUM.size]
                WizardArt.glowSprite(canvas, x, y, dp(48f), c, 0.55f)
                canvas.save()
                canvas.rotate(spin * 40f, x, y)
                path.reset()
                path.moveTo(x, y - dp(13f)); path.lineTo(x + dp(12f), y + dp(9f)); path.lineTo(x - dp(12f), y + dp(9f)); path.close()
                paint.color = 0xDDF0FFFF.toInt()
                canvas.drawPath(path, paint)
                stroke.strokeWidth = dp(2f)
                stroke.color = c
                canvas.drawPath(path, stroke)
                canvas.restore()
            }
            ShotKind.PIE -> {
                // A cream pie, spinning flat.
                canvas.save()
                canvas.rotate(spin * 20f, x, y)
                paint.color = 0xFFC89A5A.toInt()
                canvas.drawOval(x - dp(15f), y - dp(5f), x + dp(15f), y + dp(7f), paint)
                paint.color = 0xFFFFF0D8.toInt()
                canvas.drawOval(x - dp(13f), y - dp(12f), x + dp(13f), y + dp(2f), paint)
                paint.color = 0xFFE8283C.toInt()
                canvas.drawCircle(x, y - dp(11f), dp(3f), paint)
                canvas.restore()
            }
            ShotKind.KNIFE -> {
                WizardArt.glowSprite(canvas, x, y, dp(30f), 0xFFE0E8FF.toInt(), 0.35f)
                canvas.save()
                canvas.rotate(spin * 90f, x, y)
                paint.color = 0xFFE8ECF4.toInt()
                path.reset()
                path.moveTo(x, y - dp(16f)); path.lineTo(x + dp(4f), y); path.lineTo(x - dp(4f), y); path.close()
                canvas.drawPath(path, paint)
                paint.color = 0xFF3A2A1A.toInt()
                canvas.drawRect(x - dp(2.5f), y, x + dp(2.5f), y + dp(9f), paint)
                canvas.restore()
            }
            ShotKind.BALL -> {
                // A striped juggling ball.
                canvas.save()
                canvas.rotate(spin * 30f, x, y)
                paint.color = 0xFFFFC84A.toInt()
                canvas.drawCircle(x, y, dp(11f), paint)
                paint.color = 0xFFE8283C.toInt()
                rect.set(x - dp(11f), y - dp(11f), x + dp(11f), y + dp(11f))
                canvas.drawArc(rect, 0f, 60f, true, paint)
                canvas.drawArc(rect, 120f, 60f, true, paint)
                canvas.drawArc(rect, 240f, 60f, true, paint)
                canvas.restore()
                WizardArt.glowSprite(canvas, x, y, dp(30f), 0xFFFFC84A.toInt(), 0.3f)
            }
            ShotKind.CONFETTI -> {
                // A burst of confetti squares around a popper.
                for (i in 0 until 7) {
                    val an = spin * 0.6f + i * 0.9f
                    paint.color = com.spellcast.duel.fx.CrystalBossArt.SPECTRUM[i % 6]
                    val px = x + cos(an) * dp(12f)
                    val py = y + sin(an * 1.3f) * dp(12f)
                    canvas.drawRect(px - dp(3f), py - dp(3f), px + dp(3f), py + dp(3f), paint)
                }
                WizardArt.glowSprite(canvas, x, y, dp(34f), 0xFFFF8AC0.toInt(), 0.4f)
            }
            ShotKind.TORCH -> {
                WizardArt.glowSprite(canvas, x, y, dp(50f), 0xFFFF7A2A.toInt(), 0.55f)
                com.spellcast.duel.fx.CircusBossArt.flame(canvas, x, y + dp(10f), dp(26f), time + p.id)
            }
            ShotKind.DUMBBELL -> {
                canvas.save()
                canvas.rotate(spin * 25f, x, y)
                stroke.strokeWidth = dp(5f)
                stroke.color = 0xFF8A8C94.toInt()
                canvas.drawLine(x - dp(16f), y, x + dp(16f), y, stroke)
                paint.color = 0xFF2A2A30.toInt()
                canvas.drawCircle(x - dp(16f), y, dp(10f), paint)
                canvas.drawCircle(x + dp(16f), y, dp(10f), paint)
                canvas.restore()
            }
            ShotKind.DREAM_SAND -> {
                // A swirl of glittering sleep sand.
                WizardArt.glowSprite(canvas, x, y, dp(40f), 0xFFFFE6A0.toInt(), 0.45f)
                for (i in 0 until 8) {
                    val an = spin * 0.8f + i * 0.785f
                    val r = dp(6f + (i % 3) * 4f)
                    paint.color = if (i % 2 == 0) 0xFFFFF0C0.toInt() else 0xFFE8C880.toInt()
                    canvas.drawCircle(x + cos(an) * r, y + sin(an) * r, dp(2.4f), paint)
                }
            }
            ShotKind.WOOL -> {
                // A bouncing puff of dream wool.
                WizardArt.glowSprite(canvas, x, y, dp(36f), DreamBossArt.LAVENDER, 0.35f)
                paint.color = 0xFFF6F2FF.toInt()
                for (i in 0 until 5) {
                    val an = spin * 0.5f + i * 1.256f
                    canvas.drawCircle(x + cos(an) * dp(7f), y + sin(an) * dp(7f), dp(7f), paint)
                }
                canvas.drawCircle(x, y, dp(8f), paint)
            }
            ShotKind.COTTON -> {
                // A soft pillow, tumbling.
                canvas.save()
                canvas.rotate(spin * 15f, x, y)
                paint.color = 0xFFF4EEFF.toInt()
                rect.set(x - dp(16f), y - dp(11f), x + dp(16f), y + dp(11f))
                canvas.drawRoundRect(rect, dp(9f), dp(9f), paint)
                stroke.strokeWidth = dp(1.5f)
                stroke.color = 0xFFC8B8E8.toInt()
                canvas.drawRoundRect(rect, dp(9f), dp(9f), stroke)
                canvas.restore()
                WizardArt.glowSprite(canvas, x, y, dp(30f), 0xFFE8E0FF.toInt(), 0.25f)
            }
            ShotKind.MOONBEAM -> {
                WizardArt.glowSprite(canvas, x, y, dp(46f), 0xFF9AA8FF.toInt(), 0.55f)
                canvas.save()
                canvas.rotate(spin * 20f, x, y)
                DreamBossArt.crescent(canvas, x, y, dp(11f), DreamBossArt.MOON)
                canvas.restore()
            }
            ShotKind.DREAD -> {
                // A clawed shadow with two eyes.
                WizardArt.glowSprite(canvas, x, y, dp(46f), 0xFF8A5AC8.toInt(), 0.35f)
                paint.color = 0xF00A0614.toInt()
                canvas.drawCircle(x, y, dp(13f), paint)
                stroke.strokeWidth = dp(2.5f)
                stroke.color = 0xFF0A0614.toInt()
                for (i in -1..1) canvas.drawLine(x + i * dp(6f), y + dp(10f), x + i * dp(9f), y + dp(22f) + sin(spin + i) * dp(3f), stroke)
                paint.color = 0xFFE0C8FF.toInt()
                canvas.drawCircle(x - dp(4f), y - dp(2f), dp(2.2f), paint)
                canvas.drawCircle(x + dp(4f), y - dp(2f), dp(2.2f), paint)
            }
            ShotKind.COMET -> {
                WizardArt.glowSprite(canvas, x, y, dp(46f), GateBossArt.WHITE_GOLD, 0.55f)
                GateBossArt.star(canvas, x, y, dp(12f), GateBossArt.WHITE_GOLD, spin * 0.5f)
                GateBossArt.star(canvas, x, y, dp(5f), 0xFFFFFFFF.toInt(), -spin)
            }
            ShotKind.STAR_ARROW -> {
                val big = p.curve == 0f
                val k = if (big) 1.8f else 1f
                WizardArt.glowSprite(canvas, x, y, dp(34f) * k, GateBossArt.SKY, 0.5f)
                stroke.strokeWidth = dp(2.5f) * k
                stroke.color = GateBossArt.WHITE_GOLD
                canvas.drawLine(x, y - dp(18f) * k, x, y + dp(10f) * k, stroke)
                GateBossArt.star(canvas, x, y + dp(12f) * k, dp(6f) * k, 0xFFFFFFFF.toInt(), 0f, 4)
            }
            ShotKind.WEIGHT -> {
                // A golden weight from the scales.
                WizardArt.glowSprite(canvas, x, y, dp(36f), GateBossArt.GOLD, 0.4f)
                paint.color = GateBossArt.GOLD
                path.reset()
                path.moveTo(x - dp(8f), y - dp(10f)); path.lineTo(x + dp(8f), y - dp(10f))
                path.lineTo(x + dp(14f), y + dp(10f)); path.lineTo(x - dp(14f), y + dp(10f)); path.close()
                canvas.drawPath(path, paint)
                stroke.strokeWidth = dp(2.5f)
                stroke.color = 0xFFC89A30.toInt()
                canvas.drawCircle(x, y - dp(14f), dp(4f), stroke)
            }
            ShotKind.SOLAR -> {
                val big = p.curve == 0f
                val r = if (big) dp(22f) else dp(12f)
                WizardArt.glowSprite(canvas, x, y, r * 3.5f, 0xFFFF8A2A.toInt(), 0.65f)
                paint.color = 0xFFFFF0B0.toInt()
                canvas.drawCircle(x, y, r, paint)
                paint.color = 0xFFFFB040.toInt()
                canvas.drawCircle(x, y, r * 0.6f, paint)
            }
            ShotKind.LIGHT_SPEAR -> {
                WizardArt.glowSprite(canvas, x, y, dp(40f), GateBossArt.GOLD, 0.45f)
                stroke.strokeWidth = dp(3f)
                stroke.color = GateBossArt.WHITE_GOLD
                canvas.drawLine(x, y - dp(26f), x, y + dp(6f), stroke)
                paint.color = 0xFFFFFFFF.toInt()
                path.reset()
                path.moveTo(x, y + dp(18f)); path.lineTo(x + dp(6f), y + dp(4f)); path.lineTo(x - dp(6f), y + dp(4f)); path.close()
                canvas.drawPath(path, paint)
            }
            ShotKind.GEODE -> {
                // A tumbling rock split open on a crystal heart.
                canvas.save()
                canvas.rotate(spin * 25f, x, y)
                paint.color = 0xFF5A4A3C.toInt()
                canvas.drawCircle(x, y, dp(13f), paint)
                paint.color = 0xFF3A2E24.toInt()
                canvas.drawCircle(x + dp(4f), y + dp(3f), dp(7f), paint)
                CrystalBossArt.gem(canvas, x - dp(3f), y + dp(4f), dp(9f), dp(14f), 0xFFB08CFF.toInt(), 0f, 0.7f)
                canvas.restore()
                WizardArt.glowSprite(canvas, x, y, dp(30f), 0xFFB08CFF.toInt(), 0.3f)
            }
            else -> return false
        }
        return true
    }

    fun emitTrail(p: Projectile, x: Float, y: Float, n: Int): Boolean {
        val ps = fx.particles
        when (p.kind) {
            ShotKind.BOLT, ShotKind.CHIME -> if (Random.nextFloat() < 0.7f) {
                ps.spawn(PK.GLOW, x + rnd(dp(8f)), y + rnd(dp(8f)), rnd(dp(30f)), -dp(20f), 0.4f, dp(7f), dp(2f), 0xFFFFE08A.toInt(), 0xFFC89A48.toInt(), 1f, 0f)
            }
            ShotKind.STEAM -> repeat(max(1, n / 2)) {
                ps.spawn(PK.SMOKE, x + rnd(dp(10f)), y + rnd(dp(10f)), rnd(dp(25f)), -dp(25f), 0.7f, dp(10f), dp(28f), 0xFFE8F0F8.toInt(), 0xFFA8B0B8.toInt(), 0.7f, 0f)
            }
            ShotKind.SPRING -> if (Random.nextFloat() < 0.8f) ps.sparks(x, y, 1, dp(200f), 0xFFFFB040.toInt(), dp(2.5f), 0.35f, 0f)
            ShotKind.INGOT -> repeat(max(1, n / 2)) {
                ps.spawn(PK.FIRE, x + rnd(dp(8f)), y + rnd(dp(8f)), rnd(dp(30f)), -dp(30f), 0.45f, dp(9f), dp(3f), 0xFFFFC040.toInt(), 0xFFFF3010.toInt(), 0f, 0f)
            }
            ShotKind.CRYSTAL, ShotKind.SPLINTER -> if (Random.nextFloat() < 0.8f) {
                ps.spawn(PK.SPARK, x + rnd(dp(6f)), y + rnd(dp(6f)), rnd(dp(60f)), rnd(dp(60f)), 0.35f, dp(3f), dp(1f), 0xFFE0FFFF.toInt(), CrystalBossArt.TEAL, 1f, 0f)
            }
            ShotKind.PRISM -> if (Random.nextFloat() < 0.8f) {
                val c = CrystalBossArt.SPECTRUM[Random.nextInt(CrystalBossArt.SPECTRUM.size)]
                ps.spawn(PK.GLOW, x + rnd(dp(8f)), y + rnd(dp(8f)), rnd(dp(30f)), -dp(15f), 0.45f, dp(8f), dp(2f), c, c, 1f, 0f)
            }
            ShotKind.PIE -> if (Random.nextFloat() < 0.5f) {
                ps.spawn(PK.SMOKE, x + rnd(dp(6f)), y + rnd(dp(6f)), rnd(dp(20f)), dp(10f), 0.4f, dp(5f), dp(9f), 0xFFFFF0D8.toInt(), 0xFFE8D8C0.toInt(), 0.8f, dp(200f))
            }
            ShotKind.KNIFE -> if (Random.nextFloat() < 0.7f) {
                ps.spawn(PK.SPARK, x, y, rnd(dp(40f)), rnd(dp(40f)), 0.25f, dp(2f), dp(1f), 0xFFE0E8FF.toInt(), 0xFF9AA0B0.toInt(), 1f, 0f)
            }
            ShotKind.BALL, ShotKind.DUMBBELL -> if (Random.nextFloat() < 0.5f) {
                ps.spawn(PK.GLOW, x + rnd(dp(6f)), y + rnd(dp(6f)), 0f, 0f, 0.3f, dp(7f), dp(2f), 0xFFFFE08A.toInt(), 0xFFFFC84A.toInt(), 1f, 0f)
            }
            ShotKind.CONFETTI -> repeat(max(1, n / 2)) {
                val c = com.spellcast.duel.fx.CrystalBossArt.SPECTRUM[Random.nextInt(6)]
                ps.spawn(PK.SPARK, x + rnd(dp(10f)), y + rnd(dp(10f)), rnd(dp(80f)), rnd(dp(80f)), 0.6f, dp(3f), dp(2f), c, c, 1.5f, dp(300f))
            }
            ShotKind.TORCH -> repeat(max(1, n / 2)) {
                ps.spawn(PK.FIRE, x + rnd(dp(8f)), y + rnd(dp(8f)), rnd(dp(30f)), -dp(40f), 0.45f, dp(10f), dp(3f), 0xFFFFC040.toInt(), 0xFFFF3010.toInt(), 0f, 0f)
            }
            ShotKind.DREAM_SAND -> repeat(max(1, n / 2)) {
                ps.spawn(PK.SPARK, x + rnd(dp(8f)), y + rnd(dp(8f)), rnd(dp(30f)), dp(20f), 0.6f, dp(2.5f), dp(1f), 0xFFFFF0C0.toInt(), 0xFFE8C880.toInt(), 1f, dp(150f))
            }
            ShotKind.WOOL, ShotKind.COTTON -> if (Random.nextFloat() < 0.6f) {
                ps.spawn(PK.SMOKE, x + rnd(dp(6f)), y + rnd(dp(6f)), rnd(dp(15f)), -dp(10f), 0.5f, dp(6f), dp(12f), 0xFFF6F2FF.toInt(), 0xFFD8D0F0.toInt(), 0.7f, 0f)
            }
            ShotKind.MOONBEAM -> if (Random.nextFloat() < 0.8f) {
                ps.spawn(PK.GLOW, x + rnd(dp(6f)), y + rnd(dp(6f)), 0f, 0f, 0.45f, dp(8f), dp(2f), 0xFFE8ECFF.toInt(), 0xFF9AA8FF.toInt(), 1f, 0f)
            }
            ShotKind.DREAD -> repeat(max(1, n / 2)) {
                ps.spawn(PK.SMOKE, x + rnd(dp(8f)), y + rnd(dp(8f)), rnd(dp(20f)), -dp(10f), 0.6f, dp(8f), dp(20f), 0xFF1A1028.toInt(), 0xFF06020C.toInt(), 0.9f, 0f)
            }
            ShotKind.COMET, ShotKind.STAR_ARROW, ShotKind.LIGHT_SPEAR -> if (Random.nextFloat() < 0.85f) {
                ps.spawn(PK.SPARK, x + rnd(dp(5f)), y + rnd(dp(5f)), rnd(dp(40f)), rnd(dp(40f)), 0.4f, dp(3f), dp(1f), 0xFFFFFFFF.toInt(), GateBossArt.GOLD, 1f, 0f)
            }
            ShotKind.WEIGHT -> if (Random.nextFloat() < 0.6f) {
                ps.spawn(PK.GLOW, x + rnd(dp(6f)), y + rnd(dp(6f)), 0f, 0f, 0.35f, dp(8f), dp(2f), GateBossArt.GOLD, 0xFFC89A30.toInt(), 1f, 0f)
            }
            ShotKind.SOLAR -> repeat(max(1, n / 2)) {
                ps.spawn(PK.FIRE, x + rnd(dp(10f)), y + rnd(dp(10f)), rnd(dp(30f)), -dp(30f), 0.5f, dp(12f), dp(3f), 0xFFFFE080.toInt(), 0xFFFF4A10.toInt(), 0f, 0f)
            }
            ShotKind.GEODE -> if (Random.nextFloat() < 0.6f) {
                ps.spawn(PK.SMOKE, x + rnd(dp(8f)), y + rnd(dp(8f)), rnd(dp(20f)), -dp(15f), 0.5f, dp(6f), dp(16f), 0xFF8A7A68.toInt(), 0xFF5A4A3C.toInt(), 0.8f, 0f)
            }
            else -> return false
        }
        return true
    }

    // ------------------------------------------------------------------
    // Moments
    // ------------------------------------------------------------------

    fun onSpecial(sp: BossBrain.Special, released: Boolean) {
        val ps = fx.particles
        when (sp) {
            BossBrain.Special.STEAM_VENT -> if (!released) {
                SoundEngine.play(Sfx.COMBO_STEAM, 0.6f, 0.6f)
                Haptics.tick()
            } else {
                ps.smoke(sc.foeX, sc.foeY, 30, dp(90f), 0xFFE8F0F8.toInt(), 1.4f)
                sc.screen.shake(dp(12f))
                SoundEngine.play(Sfx.COMBO_STEAM, 1f, 0.9f)
            }
            BossBrain.Special.FORGE -> if (!released) {
                for (i in 0 until 3) SoundEngine.play(Sfx.BLOCK, 0.6f, 0.7f + i * 0.05f)
            } else {
                fx.addRing(sc.foeX, sc.foeY, dp(20f), dp(140f), 0xFFFF8A2A.toInt(), 0.5f, dp(6f))
                SoundEngine.play(Sfx.GONG, 0.7f, 1.6f)
            }
            BossBrain.Special.CLOCK_DOOR -> if (!released) {
                fx.addRing(sc.foeX, sc.foeY - dp(20f), dp(20f), dp(120f), 0xFFFFE6A0.toInt(), 0.5f, dp(5f))
                SoundEngine.play(Sfx.TICK, 1f, 1.5f)
                SoundEngine.play(Sfx.CRYSTAL, 0.6f, 1.8f)
            }
            BossBrain.Special.CHIME -> if (released) {
                for (i in 0 until 3) fx.addRing(sc.foeX, sc.foeY - dp(40f), dp(10f), dp(100f + i * 50f), glow, 0.6f + i * 0.15f, dp(4f))
                SoundEngine.play(Sfx.GONG, 0.9f, 1.8f)
            }
            BossBrain.Special.OVERCLOCK -> if (!released) {
                SoundEngine.play(Sfx.TICK, 1f, 2f)
                sc.screen.shake(dp(4f))
            } else {
                sc.screen.flash(glow, 0.3f)
                SoundEngine.play(Sfx.WHOOSH, 1f, 1.6f)
            }
            BossBrain.Special.CRYSTAL_GROW -> if (!released) {
                SoundEngine.play(Sfx.CRYSTAL, 0.6f, 0.7f)
                fx.addRing(sc.meX, sc.meY + dp(60f), dp(10f), dp(90f), glow, 0.6f, dp(4f))
            } else {
                ps.burst(sc.meX, sc.meY + dp(56f), 18, dp(200f), 0xFFC8FFF4.toInt(), dp(10f), 0.5f)
                SoundEngine.play(Sfx.CRYSTAL, 0.9f, 0.9f)
                Haptics.tick()
            }
            BossBrain.Special.FIRE_BREATH -> if (!released) {
                SoundEngine.play(Sfx.FIRE_CAST, 0.6f, 0.6f)
                Haptics.tick()
            } else {
                ps.burst(sc.foeX, sc.foeY - dp(40f), 30, dp(300f), 0xFFFFA030.toInt(), dp(14f), 0.6f, PK.FIRE, 0xFFFF3010.toInt())
                SoundEngine.play(Sfx.COMBO_FIRESTORM, 0.9f, 1.1f)
                sc.screen.shake(dp(6f))
            }
            BossBrain.Special.LIFT -> if (!released) {
                SoundEngine.play(Sfx.RUMBLE, 0.7f, 0.7f)
            } else {
                sc.screen.shake(dp(14f))
                SoundEngine.play(Sfx.BIG_BOOM, 1f, 0.8f)
                Haptics.tick()
            }
            BossBrain.Special.SAND_CLOUD -> if (!released) {
                ps.burst(sc.foeX - dp(48f), sc.foeY - dp(10f), 20, dp(120f), 0xFFFFE6A0.toInt(), dp(8f), 0.8f)
                SoundEngine.play(Sfx.WHOOSH, 0.5f, 0.6f)
            } else {
                ps.smoke(sc.foeX, sc.foeY, 26, dp(80f), 0xFFFFE6A0.toInt(), 1.2f)
                SoundEngine.play(Sfx.VORTEX, 0.7f, 1.4f)
            }
            BossBrain.Special.HUG -> if (!released) {
                SoundEngine.play(Sfx.RUMBLE, 0.5f, 1.3f)
                fx.addRing(sc.foeX, sc.foeY, dp(140f), dp(40f), 0xFFFF8AB0.toInt(), 0.9f, dp(5f))
            } else {
                sc.screen.shake(dp(10f))
                SoundEngine.play(Sfx.BOOM, 0.8f, 0.7f)
            }
            BossBrain.Special.SCARE -> if (!released) {
                sc.screen.flash(0xFF06020C.toInt(), 0.5f)
                SoundEngine.play(Sfx.RUMBLE, 0.9f, 0.5f)
                Haptics.tick()
            } else {
                sc.screen.shake(dp(16f))
                ps.smoke(sc.foeX, sc.foeY + dp(30f), 30, dp(120f), 0xFF1A1028.toInt(), 1.2f)
                SoundEngine.play(Sfx.BIG_BOOM, 1f, 0.6f)
            }
            BossBrain.Special.AIM -> if (!released) {
                SoundEngine.play(Sfx.SHIELD_HUM, 0.6f, 1.6f)
            } else {
                SoundEngine.play(Sfx.WHOOSH, 1f, 1.8f)
                ps.sparks(sc.foeX + dp(80f), sc.foeY - dp(26f), 14, dp(300f), GateBossArt.SKY, dp(2.5f), 0.4f, 0f)
            }
            BossBrain.Special.NOVA_BURST -> if (!released) {
                SoundEngine.play(Sfx.RUMBLE, 1f, 0.8f)
                fx.addRing(sc.foeX, sc.foeY, dp(200f), dp(40f), 0xFFFF8A2A.toInt(), 1.8f, dp(6f))
                Haptics.tick()
            } else {
                sc.screen.flash(0xFFFFF0B0.toInt(), 0.6f)
                sc.screen.shake(dp(16f))
                for (i in 0 until 3) fx.addRing(sc.foeX, sc.foeY, dp(30f), dp(220f + i * 60f), 0xFFFFB040.toInt(), 0.5f + i * 0.15f, dp(8f))
                ps.burst(sc.foeX, sc.foeY, 40, dp(500f), 0xFFFFE080.toInt(), dp(14f), 0.8f, PK.FIRE, 0xFFFF4A10.toInt())
                SoundEngine.play(Sfx.BIG_BOOM, 1f, 0.9f)
            }
            BossBrain.Special.SHARD_VOLLEY -> if (!released) {
                SoundEngine.play(Sfx.CRYSTAL, 0.8f, 1.4f)
                sc.screen.shake(dp(3f))
            } else {
                SoundEngine.play(Sfx.COMBO_SHATTER, 0.9f, 1.2f)
                SoundEngine.play(Sfx.WHOOSH, 0.8f, 1.5f)
            }
            else -> Unit
        }
    }

    fun onCue(c: BossBrain.Cue, lane: Float, amount: Float) {
        val ps = fx.particles
        when (c) {
            BossBrain.Cue.DUG_IN -> {
                val x = laneX(lane)
                ps.smoke(x, sc.foeY + dp(40f), 24, dp(60f), 0xFF6A5642.toInt(), 1.1f)
                ps.sparks(x, sc.foeY + dp(40f), 12, dp(260f), 0xFF8A7A68.toInt(), dp(3f), 0.5f, dp(700f))
                SoundEngine.play(Sfx.RUMBLE, 0.8f, 1.2f)
                sc.screen.shake(dp(5f))
            }
            BossBrain.Cue.TOOK_WING -> {
                val x = laneX(lane)
                ps.burst(x, sc.foeY, 20, dp(260f), 0xFFC8FFF4.toInt(), dp(10f), 0.6f)
                SoundEngine.play(Sfx.WHOOSH, 0.9f, 0.8f)
            }
            BossBrain.Cue.POPPED_UP -> {
                val x = laneX(lane)
                ps.sparks(x, sc.foeY + dp(50f), 26, dp(500f), 0xFFE0D0B0.toInt(), dp(3f), 0.6f, dp(900f))
                ps.smoke(x, sc.foeY + dp(50f), 14, dp(50f), 0xFF6A5642.toInt(), 0.9f)
                fx.addRing(x, sc.foeY + dp(50f), dp(10f), dp(110f), glow, 0.5f, dp(6f))
                SoundEngine.play(Sfx.BOOM, 0.7f, 1.3f)
                sc.screen.shake(dp(8f))
                Haptics.tick()
            }
            BossBrain.Cue.CRYSTAL_GROWN -> fx.addText(sc.meX, sc.meY + dp(20f), "💎", glow, dp(26f), 0.9f)
            BossBrain.Cue.CRYSTALS_SHATTERED -> {
                for (i in 0 until amount.toInt().coerceAtLeast(1)) {
                    val x = sc.meX + (i - (amount - 1f) / 2f) * dp(46f)
                    ps.sparks(x, sc.meY + dp(50f), 22, dp(600f), 0xFFE0FFF8.toInt(), dp(3f), 0.55f, dp(500f))
                }
                stream(sc.meX, sc.meY + dp(40f), sc.foeX, sc.foeY, 0xFFB8FFF0.toInt())
                SoundEngine.play(Sfx.COMBO_SHATTER, 1f, 1.3f)
                Haptics.tick()
            }
            BossBrain.Cue.SHARD_MADE -> {
                ps.sparks(sc.foeX, sc.foeY, 10, dp(300f), 0xFFD0E8FF.toInt(), dp(2.5f), 0.4f, 0f)
                SoundEngine.play(Sfx.CRYSTAL, 0.5f, 1.6f)
            }
            BossBrain.Cue.SHARD_MELTED -> {
                ps.burst(sc.foeX, sc.foeY, 14, dp(180f), 0xFFFFB060.toInt(), dp(10f), 0.5f, PK.FIRE, 0xFFFF4A10.toInt())
                SoundEngine.play(Sfx.FIRE_CAST, 0.5f, 1.5f)
            }
            BossBrain.Cue.RESONANCE -> {
                fx.addRing(sc.foeX, sc.foeY - dp(12f), dp(30f), dp(80f + amount * 20f), 0xFF8AF0FF.toInt(), 0.45f, dp(3f + amount))
                SoundEngine.play(Sfx.CRYSTAL, 0.5f + amount * 0.08f, 0.8f + amount * 0.15f)
            }
            BossBrain.Cue.WOBBLE -> {
                ps.sparks(laneX(lane), sc.foeY + dp(60f), 10, dp(200f), 0xFFFFE08A.toInt(), dp(2f), 0.4f, dp(400f))
                SoundEngine.play(Sfx.WHOOSH, 0.5f, 1.8f)
            }
            BossBrain.Cue.SWALLOWED -> {
                ps.burst(sc.foeX, sc.foeY - dp(50f), 16, dp(120f), 0xFFFFA030.toInt(), dp(10f), 0.5f, PK.FIRE, 0xFFFF3010.toInt())
                fx.addText(sc.foeX, sc.foeY - dp(90f), ExpansionMech.ltr("+${amount.toInt()}"), 0xFF7CFF8A.toInt(), dp(20f), 0.9f)
                SoundEngine.play(Sfx.FIRE_CAST, 0.6f, 0.6f)
            }
            BossBrain.Cue.DOUSED -> {
                ps.smoke(sc.foeX, sc.foeY - dp(40f), 24, dp(60f), 0xFFB0B8C0.toInt(), 1.2f)
                SoundEngine.play(Sfx.COMBO_STEAM, 0.8f, 1.2f)
            }
            BossBrain.Cue.RELIT -> {
                ps.burst(sc.foeX, sc.foeY - dp(50f), 20, dp(200f), 0xFFFFA030.toInt(), dp(12f), 0.5f, PK.FIRE, 0xFFFF3010.toInt())
                SoundEngine.play(Sfx.FIRE_CAST, 0.8f, 0.9f)
            }
            BossBrain.Cue.BALLOON_BOOM -> {
                val x = laneX(lane)
                ps.burst(x, sc.foeY + dp(20f), 26, dp(400f), 0xFFFF4A4A.toInt(), dp(12f), 0.5f)
                stream(x, sc.foeY + dp(20f), sc.foeX, sc.foeY, 0xFFFFC04A.toInt())
                fx.addRing(sc.foeX, sc.foeY, dp(20f), dp(130f), 0xFFFF8A4A.toInt(), 0.5f, dp(6f))
                SoundEngine.play(Sfx.BOOM, 1f, 1.3f)
                sc.screen.shake(dp(6f))
            }
            BossBrain.Cue.BALLOON_TRAP -> {
                val x = laneX(lane)
                ps.burst(x, sc.foeY + dp(20f), 22, dp(300f), 0xFFB070FF.toInt(), dp(10f), 0.5f)
                SoundEngine.play(Sfx.FIZZLE, 1f, 0.8f)
            }
            BossBrain.Cue.LIFT_DROPPED -> {
                ps.sparks(sc.foeX, sc.foeY + dp(20f), 30, dp(500f), 0xFFFFE08A.toInt(), dp(3f), 0.6f, dp(700f))
                sc.screen.shake(dp(16f))
                SoundEngine.play(Sfx.BIG_BOOM, 1f, 1f)
                Haptics.tick()
            }
            BossBrain.Cue.BLINDFOLD_ON -> {
                fx.addRing(sc.foeX, sc.foeY - dp(28f), dp(10f), dp(110f), 0xFFB070FF.toInt(), 0.6f, dp(4f))
                SoundEngine.play(Sfx.WHOOSH, 0.6f, 0.7f)
            }
            BossBrain.Cue.BLINDFOLD_OFF -> {
                sc.screen.flash(0xFFFFF0A0.toInt(), 0.25f)
                ps.burst(sc.foeX, sc.foeY - dp(28f), 20, dp(220f), 0xFFFFF0A0.toInt(), dp(10f), 0.5f)
                SoundEngine.play(Sfx.CRYSTAL, 0.7f, 1.6f)
            }
            BossBrain.Cue.DOZED -> {
                ps.smoke(sc.meX, sc.meY, 24, dp(80f), 0xFF5A4A9A.toInt(), 1.4f)
                sc.screen.flash(0xFF2A1A60.toInt(), 0.4f)
                SoundEngine.play(Sfx.VORTEX, 0.8f, 0.5f)
                Haptics.tick()
            }
            BossBrain.Cue.WOKE -> {
                ps.sparks(sc.meX, sc.meY, 24, dp(500f), 0xFFFFF08A.toInt(), dp(3f), 0.5f, 0f)
                fx.addRing(sc.meX, sc.meY, dp(20f), dp(130f), 0xFFFFF08A.toInt(), 0.45f, dp(5f))
                SoundEngine.play(Sfx.CRYSTAL, 0.7f, 1.7f)
            }
            BossBrain.Cue.SHEEP_JUMPED -> {
                val x = laneX(lane)
                ps.burst(x, sc.foeY + dp(30f), 14, dp(160f), 0xFFF6F2FF.toInt(), dp(10f), 0.6f)
                stream(x, sc.foeY + dp(30f), sc.meX, sc.meY, DreamBossArt.LAVENDER)
                fx.addText(x, sc.foeY - dp(10f), "🐑", 0xFFFFFFFF.toInt(), dp(24f), 0.9f)
                SoundEngine.play(Sfx.WHOOSH, 0.6f, 1.6f)
            }
            BossBrain.Cue.CUSHIONED -> {
                ps.smoke(laneX(lane), sc.foeY, 8, dp(40f), 0xFFF6F2FF.toInt(), 0.6f)
                SoundEngine.play(Sfx.BLOCK, 0.4f, 0.6f)
            }
            BossBrain.Cue.SEAMS_TORN -> {
                ps.burst(sc.foeX, sc.foeY, 26, dp(320f), 0xFFFFF6FA.toInt(), dp(12f), 0.7f)
                fx.addRing(sc.foeX, sc.foeY, dp(20f), dp(120f), 0xFFFF8AB0.toInt(), 0.4f, dp(5f))
                SoundEngine.play(Sfx.COMBO, 0.8f, 1.2f)
                sc.screen.shake(dp(6f))
            }
            BossBrain.Cue.DAY_CAME -> {
                sc.screen.flash(0xFFFFE08A.toInt(), 0.3f)
                fx.addRing(sc.foeX, sc.foeY - dp(140f), dp(10f), dp(160f), 0xFFFFD060.toInt(), 0.6f, dp(5f))
                SoundEngine.play(Sfx.GONG, 0.6f, 1.6f)
            }
            BossBrain.Cue.NIGHT_CAME -> {
                sc.screen.flash(0xFF1A1A60.toInt(), 0.4f)
                ps.sparks(sc.foeX, sc.foeY - dp(140f), 20, dp(300f), 0xFFE8ECFF.toInt(), dp(2f), 0.8f, 0f)
                SoundEngine.play(Sfx.GONG, 0.6f, 0.9f)
            }
            BossBrain.Cue.LINE_BROKEN -> {
                ps.sparks(laneX(lane), starNodeY(), 22, dp(400f), GateBossArt.WHITE_GOLD, dp(3f), 0.5f, dp(300f))
                SoundEngine.play(Sfx.COMBO_SHATTER, 0.7f, 1.6f)
            }
            BossBrain.Cue.LINE_STRUCK -> {
                sc.screen.flash(GateBossArt.WHITE_GOLD, 0.35f)
                SoundEngine.play(Sfx.LIGHTNING, 0.8f, 1.3f)
            }
            BossBrain.Cue.PARRIED -> {
                stream(sc.meX, sc.meY, sc.foeX, sc.foeY, GateBossArt.SKY)
                fx.addRing(sc.meX, sc.meY, dp(20f), dp(140f), GateBossArt.WHITE_GOLD, 0.45f, dp(6f))
                sc.screen.flash(0xFFFFFFFF.toInt(), 0.3f)
                SoundEngine.play(Sfx.REFLECT, 1f, 1.2f)
                Haptics.tick()
            }
            BossBrain.Cue.BALANCED -> {
                fx.addRing(sc.foeX, sc.foeY - dp(150f), dp(10f), dp(80f), 0xFFB0FFB0.toInt(), 0.45f, dp(4f))
                SoundEngine.play(Sfx.CRYSTAL, 0.6f, 1.5f)
            }
            BossBrain.Cue.SCALES_FELL -> {
                ps.sparks(sc.foeX, sc.foeY - dp(150f), 24, dp(400f), GateBossArt.GOLD, dp(3f), 0.6f, dp(700f))
                sc.screen.shake(dp(10f))
                SoundEngine.play(Sfx.GONG, 1f, 0.7f)
            }
            BossBrain.Cue.COOLED -> {
                ps.smoke(sc.foeX, sc.foeY - dp(20f), 16, dp(50f), 0xFFD8F0FF.toInt(), 0.9f)
                SoundEngine.play(Sfx.COMBO_STEAM, 0.6f, 1.3f)
            }
            BossBrain.Cue.BARRIER_HIT -> {
                fx.addRing(sc.foeX + lane * dp(30f), sc.foeY, dp(30f), dp(90f), 0xFFE8F4FF.toInt(), 0.3f, dp(3f))
                SoundEngine.play(Sfx.BLOCK, 0.5f, 1.4f)
            }
            BossBrain.Cue.BARRIER_BROKEN -> {
                ps.sparks(sc.foeX, sc.foeY, 40, dp(600f), 0xFFE8F4FF.toInt(), dp(3f), 0.7f, dp(400f))
                sc.screen.flash(0xFFE8F4FF.toInt(), 0.35f)
                sc.screen.shake(dp(10f))
                SoundEngine.play(Sfx.COMBO_SHATTER, 1f, 1f)
                Haptics.tick()
            }
            BossBrain.Cue.BARRIER_BACK -> {
                fx.addRing(sc.foeX, sc.foeY, dp(140f), dp(110f), 0xFFE8F4FF.toInt(), 0.5f, dp(5f))
                SoundEngine.play(Sfx.SHIELD_HUM, 0.8f, 1f)
            }
            BossBrain.Cue.LOCK_STEP -> SoundEngine.play(Sfx.CRYSTAL, 0.7f, 1.2f + amount * 0.25f)
            BossBrain.Cue.LOCK_BROKEN -> {
                for ((i, col) in CrystalBossArt.SPECTRUM.withIndex()) fx.addRing(sc.foeX, sc.foeY, dp(20f), dp(120f + i * 25f), col, 0.5f + i * 0.08f, dp(5f))
                sc.screen.flash(0xFFFFFFFF.toInt(), 0.35f)
                SoundEngine.play(Sfx.COMBO_SHATTER, 1f, 1.1f)
            }
            else -> Unit
        }
    }

    /** A short line of sparks from one point to another. */
    private fun stream(x0: Float, y0: Float, x1: Float, y1: Float, color: Int) {
        val ps = fx.particles
        for (i in 0 until 16) {
            val k = i / 15f
            ps.spawn(PK.GLOW, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, rnd(dp(30f)), rnd(dp(30f)), 0.4f + k * 0.3f, dp(9f), dp(2f), color, color, 1f, 0f)
        }
    }
}
