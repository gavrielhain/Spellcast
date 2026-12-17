package com.spellcast.duel.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.fx.CrystalBossArt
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
            else -> Unit
        }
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
            else -> Unit
        }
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
