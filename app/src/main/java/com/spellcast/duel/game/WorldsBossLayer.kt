package com.spellcast.duel.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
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
            else -> Unit
        }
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
        val x = sc.foeX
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
            else -> Unit
        }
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
            else -> Unit
        }
    }
}
