package com.spellcast.duel.fx

import android.graphics.Path
import com.spellcast.duel.fx.HeroArt.Eyes
import com.spellcast.duel.fx.HeroArt.Mood
import com.spellcast.duel.fx.HeroArt.Rig
import com.spellcast.duel.fx.HeroArt.alpha
import com.spellcast.duel.fx.HeroArt.c
import com.spellcast.duel.fx.HeroArt.dot
import com.spellcast.duel.fx.HeroArt.face
import com.spellcast.duel.fx.HeroArt.flat
import com.spellcast.duel.fx.HeroArt.glow
import com.spellcast.duel.fx.HeroArt.ink
import com.spellcast.duel.fx.HeroArt.inkLine
import com.spellcast.duel.fx.HeroArt.limb
import com.spellcast.duel.fx.HeroArt.lock
import com.spellcast.duel.fx.HeroArt.mix
import com.spellcast.duel.fx.HeroArt.oval
import com.spellcast.duel.fx.HeroArt.part
import com.spellcast.duel.fx.HeroArt.path
import com.spellcast.duel.fx.HeroArt.round
import com.spellcast.duel.fx.HeroArt.spark
import com.spellcast.duel.fx.HeroArt.star
import com.spellcast.duel.fx.HeroBodies.BLACK
import com.spellcast.duel.fx.HeroBodies.HR
import com.spellcast.duel.fx.HeroBodies.WHITE
import com.spellcast.duel.fx.HeroBodies.head
import com.spellcast.duel.fx.HeroBodies.headBase
import com.spellcast.duel.fx.HeroBodies.hairCap
import com.spellcast.duel.fx.HeroBodies.fringe
import com.spellcast.duel.fx.HeroBodies.hand
import com.spellcast.duel.fx.HeroBodies.held
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.HeroPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Heroes 7-13: the star fairy, rune golem, ninja mage, moon witch, knight of light, ice queen, spell pirate. */
internal object HeroBodies2 {

    /** A see-through wing: a tinted fill, a light edge and veins. */
    fun glassWing(p: Path, color: Int, a: Float = 0.5f) {
        flat(p, alpha(mix(color, WHITE, 0.55f), a))
        ink(p, alpha(mix(color, WHITE, 0.55f), 0.95f), 1.5f)
        ink(p, alpha(HeroArt.tone(color).ink, 0.5f), 0.7f)
    }

    /** Little legs dangling under a floating body, swinging a moment late. */
    fun dangle(r: Rig, leg: Int, shoe: Int, y0: Float = 52f, len: Float = 20f) {
        for (side in intArrayOf(-1, 1)) {
            val sw = r.swing(0.3f + side * 0.1f) * 3f
            val fx = side * 6f + sw; val fy = y0 + len
            part(limb(side * 5f, y0, fx, fy, 6.5f, 5.5f, side * 1f), leg, ow = 1.3f, gloss = 0f)
            part(oval(fx + side * 1.5f, fy + 2f, 5f, 3.6f), shoe, ow = 1.2f, gloss = 0.4f)
        }
    }

    // ---------------------------------------------------------------- 7. the star fairy

    fun fairy(r: Rig, gear: Gear) {
        val p = r.pal
        // Four glassy wings beating fast (faster still in the signature).
        val flap = sin(r.t * (16f + 10f * r.sig)) * (0.22f + 0.12f * r.cast)
        for (side in intArrayOf(-1, 1)) {
            c.save(); c.translate(side * 4f, -4f); c.scale(side * 1f, 1f); c.rotate(-10f + flap * 57f)
            val up = path().apply { moveTo(0f, 0f); cubicTo(6f, -34f, 34f, -52f, 46f, -40f); cubicTo(54f, -28f, 36f, -6f, 0f, 2f); close() }
            glassWing(up, p.main)
            val lo = path().apply { moveTo(0f, 4f); cubicTo(16f, 6f, 38f, 16f, 34f, 30f); cubicTo(28f, 40f, 10f, 30f, 0f, 8f); close() }
            glassWing(lo, p.accent)
            inkLine(4f, -2f, 36f, -36f, alpha(WHITE, 0.6f), 0.8f)
            dot(36f, -34f, 2.4f, alpha(p.accent, 0.9f))
            c.restore()
        }
        dangle(r, p.skin, p.main)
        HeroArt.arm(r, true, p.skin, p.skin, w = 7f, hand = false)
        // A puffy petal dress.
        val sw = r.swing(0.25f) * 2f
        for (layer in 0 until 2) {
            val hem = 26f - layer * 5f; val bot = 54f - layer * 7f
            val d = path().apply {
                moveTo(-10f, -8f)
                cubicTo(-14f, 10f, -hem, bot - 14f, -hem + sw, bot)
                for (i in 0 until 5) {
                    val x0 = -hem + sw + i * hem * 0.4f
                    quadTo(x0 + hem * 0.2f, bot + 7f, x0 + hem * 0.4f, bot)
                }
                cubicTo(hem, bot - 14f, 14f, 10f, 10f, -8f)
                quadTo(0f, -12f, -10f, -8f)
                close()
            }
            part(d, if (layer == 0) mix(p.main, WHITE, 0.25f) else p.main, gloss = 0.3f)
        }
        for (i in 0 until 5) star(-12f + i * 6f, 30f + (i % 2) * 6f, 2.4f, mix(p.accent, WHITE, 0.3f), 0.9f)
        hand(r, true, p.skin)
        head(r) {
            // Two buns behind the head.
            for (side in intArrayOf(-1, 1)) part(oval(side * HR * 0.8f, -HR * 0.78f, HR * 0.38f, HR * 0.36f), p.hair, gloss = 0.3f)
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.25f, -0.5f)
            face(r, 0f, 2f, HR, lashes = true)
            fringe(r, HR, p.hair, 5, 0.5f, 5f)
            // Little locks by the ears.
            for (side in intArrayOf(-1, 1)) part(lock(side * HR * 0.88f, -HR * 0.1f, side * HR * 0.95f + r.swing(0.2f) * 2f, HR * 0.75f, 7f, -side * 3f), p.hair, ow = 1.1f, gloss = 0f)
            // Star clips on the buns and antennae with stars.
            for (side in intArrayOf(-1, 1)) {
                star(side * HR * 0.8f, -HR * 0.86f, 5f, p.accent, 1f)
                val ax = side * HR * 0.4f + r.swing(0.15f) * 2f
                val ant = path().apply { moveTo(side * HR * 0.15f, -HR * 0.92f); quadTo(side * HR * 0.2f, -HR * 1.5f, ax, -HR * 1.62f) }
                ink(ant, HeroArt.tone(p.hair).ink, 1.5f)
                star(ax, -HR * 1.66f, 4.2f + sin(r.t * 5f + side) * 0.8f, p.glow, 1f)
            }
        }
        HeroArt.arm(r, false, p.skin, p.skin, w = 7f, hand = false)
        held(r, gear) { HeroBodies.starWand(r, mix(p.accent, BLACK, 0.2f), p.glow) }
        hand(r, false, p.skin)
        // A sprinkle of stars always falls from the wings; the signature spins a spiral of them.
        for (i in 0 until 4) {
            val ph = (r.t * 0.5f + i / 4f) % 1f
            star(sin(i * 2.3f) * 30f, -10f + ph * 80f, 2.2f * (1f - ph), p.glow, (1f - ph) * 0.8f)
        }
        if (r.sig > 0f) for (i in 0 until 12) {
            val u = i / 12f
            val a = r.sigT * 12f - u * 6f
            val rad = 20f + u * 26f
            star(cos(a) * rad, 10f - r.sigT * 30f + sin(a) * rad * 0.35f + u * 20f, 3.4f * r.sig * (1f - u * 0.6f), if (i % 2 == 0) p.glow else p.accent, r.sig * (1f - u * 0.5f))
        }
    }

    // ---------------------------------------------------------------- 8. the rune golem

    fun golem(r: Rig, gear: Gear) {
        val p = r.pal
        val stone = p.main
        val moss = p.accent
        val lit = 0.55f + 0.25f * sin(r.t * 2.2f) + 0.5f * r.cast + 0.6f * r.sig
        // Stumpy legs.
        for (side in intArrayOf(-1, 1)) {
            val fx = if (side < 0) r.footLx else r.footRx
            part(round(fx - 11f, 58f, fx + 11f, 86f, 6f), mix(stone, BLACK, 0.12f), gloss = 0.1f)
        }
        // A heavy rounded boulder of a body.
        val body = path().apply {
            moveTo(-24f, -14f)
            cubicTo(-38f, -6f, -38f, 50f, -24f, 64f)
            quadTo(0f, 72f, 24f, 64f)
            cubicTo(38f, 50f, 38f, -6f, 24f, -14f)
            quadTo(0f, -22f, -24f, -14f)
            close()
        }
        part(body, stone, gloss = 0.18f)
        // Cracks and a big rune on the chest that glow.
        val cracks = path().apply {
            moveTo(-20f, 10f); lineTo(-12f, 18f); lineTo(-16f, 30f)
            moveTo(18f, 40f); lineTo(10f, 48f); lineTo(14f, 58f)
            moveTo(-6f, 54f); lineTo(0f, 60f)
        }
        glow(0f, 26f, 26f, p.glow, 0.35f * lit)
        ink(cracks, alpha(mix(p.glow, WHITE, 0.3f), lit.coerceIn(0f, 1f)), 1.6f)
        HeroBodies.runeMark(0f, 26f, 10f, p.glow, lit.coerceIn(0f, 1f))
        // Moss on the shoulders with tiny leaves.
        for (side in intArrayOf(-1, 1)) {
            val m = path().apply {
                moveTo(side * 30f, -2f); cubicTo(side * 30f, -16f, side * 10f, -22f, side * 4f, -16f)
                quadTo(side * 14f, -10f, side * 18f, -6f); quadTo(side * 24f, 0f, side * 30f, -2f); close()
            }
            part(m, moss, ow = 1.1f, gloss = 0.2f)
            HeroBodies.leaf(side * 16f, -20f, 4f, -PI.toFloat() / 2f + side * 0.6f, mix(moss, 0xFFA8F07A.toInt(), 0.3f))
        }
        // Big stone arms that swing out from the shoulders, with fists.
        for (left in booleanArrayOf(true, false)) {
            val side = if (left) -1f else 1f
            val sx = side * 30f; val sy = -6f
            val hx = (if (left) r.handLx else r.handRx) * 1.3f; val hy = (if (left) r.handLy else r.handRy) + 4f
            part(oval(sx, sy, 12f, 11f), mix(stone, WHITE, 0.04f), gloss = 0.3f)
            part(limb(sx, sy + 2f, hx, hy, 15f, 13f, side * 6f), mix(stone, WHITE, 0.06f), gloss = 0.15f)
            inkLine(sx + side * 2f, sy + 12f, (sx + hx) / 2f + side * 4f, (sy + hy) / 2f + 2f, alpha(mix(p.glow, WHITE, 0.3f), lit.coerceIn(0f, 1f) * 0.8f), 1.3f)
            part(oval(hx, hy + 2f, 13f, 12f), mix(stone, WHITE, 0.1f), gloss = 0.3f)
            for (j in -1..1) inkLine(hx + j * 5f, hy - 2f, hx + j * 5f, hy + 5f, HeroArt.tone(stone).ink, 1.3f)
            dot(hx - side * 5f, hy + 8f, 2f, alpha(p.glow, lit.coerceIn(0f, 1f)))
        }
        head(r) {
            c.translate(0f, 8f)
            val hr = HR * 0.88f
            val hd = path().apply {
                moveTo(-hr, hr * 0.5f); cubicTo(-hr * 1.1f, -hr * 0.4f, -hr * 0.7f, -hr, 0f, -hr * 1.02f)
                cubicTo(hr * 0.7f, -hr, hr * 1.1f, -hr * 0.4f, hr, hr * 0.5f)
                quadTo(hr * 0.7f, hr * 0.95f, 0f, hr * 0.95f); quadTo(-hr * 0.7f, hr * 0.95f, -hr, hr * 0.5f); close()
            }
            part(hd, mix(stone, WHITE, 0.08f), gloss = 0.3f)
            part(lock(-hr * 0.6f, -hr * 0.85f, hr * 0.5f, -hr * 1.05f, 7f, -2f), moss, ow = 1f, gloss = 0f)
            // A tiny flower grows on top.
            val fs = r.swing(0.2f) * 2f
            ink(path().apply { moveTo(hr * 0.1f, -hr * 0.95f); quadTo(hr * 0.15f, -hr * 1.3f, hr * 0.3f + fs, -hr * 1.45f) }, mix(moss, BLACK, 0.3f), 1.4f)
            for (i in 0 until 5) { val a = i * 1.257f + r.t * 0.3f; part(oval(hr * 0.3f + fs + cos(a) * 3.2f, -hr * 1.45f + sin(a) * 3.2f, 2.6f, 2.6f), 0xFFFFE0F0.toInt(), ow = 0.7f, gloss = 0f, rim = 0f) }
            dot(hr * 0.3f + fs, -hr * 1.45f, 1.8f, 0xFFFFD23A.toInt())
            // A heavy brow ridge and two glowing eyes.
            part(round(-hr * 0.85f, -hr * 0.28f, hr * 0.85f, -hr * 0.08f, 4f), mix(stone, BLACK, 0.1f), ow = 1.1f, gloss = 0f)
            val shut = if (r.blink > 0.6f) 0.2f else 1f
            for (side in intArrayOf(-1, 1)) {
                val ex = side * hr * 0.42f; val ey = hr * 0.18f
                glow(ex, ey, 12f, p.glow, 0.6f * lit.coerceAtMost(1f))
                val eh = when (r.mood) { Mood.JOY -> 1.2f; Mood.OUCH -> 1.4f; else -> 4.4f } * shut
                part(oval(ex, ey, 4.4f, eh), mix(p.glow, WHITE, 0.5f), ow = 1f, gloss = 0f, rim = 0f)
            }
            val mw = 6f
            val mp = path().apply {
                when (r.mood) {
                    Mood.SAD, Mood.OUCH -> { moveTo(-mw, hr * 0.62f); quadTo(0f, hr * 0.48f, mw, hr * 0.62f) }
                    else -> { moveTo(-mw, hr * 0.55f); quadTo(0f, hr * (if (r.mood == Mood.JOY) 0.85f else 0.68f), mw, hr * 0.55f) }
                }
            }
            ink(mp, HeroArt.tone(stone).ink, 2f)
        }
        // Signature: a stomp that throws up pebbles and rings the runes.
        if (r.sig > 0f) {
            val ph = r.sigT
            for (i in 0 until 7) {
                val a = i * 0.9f
                val up = sin(ph * PI.toFloat()) * (20f + (i % 3) * 10f)
                part(oval(cos(a) * (24f + ph * 18f), 82f - up, 3f + (i % 2), 2.6f), mix(stone, WHITE, 0.15f), ow = 0.8f, gloss = 0f, rim = 0f)
            }
            for (i in 0 until 3) {
                val rr = 30f + i * 14f + ph * 20f
                HeroArt.ring(0f, 76f, rr, rr * 0.2f, alpha(p.glow, r.sig * (1f - i * 0.3f) * 0.8f), 1.5f)
            }
        }
    }

    // ---------------------------------------------------------------- 9. the ninja mage

    fun ninja(r: Rig, gear: Gear) {
        val p = r.pal
        // Signature: a puff of smoke, the ninja fades out and back.
        val poof = r.pose == WizardPose.IDLE && r.sig > 0f
        val fade = if (poof) (1f - 0.8f * r.sig) else 1f
        val layer = fade < 0.98f
        if (layer) c.saveLayerAlpha(-120f, -160f, 120f, 120f, (255 * fade).toInt())
        // The headband's long tails fly behind.
        HeroArt.legs(r, p.main, mix(p.main, BLACK, 0.3f), 0f)
        // Wrapped shins.
        for (side in intArrayOf(-1, 1)) {
            val fx = if (side < 0) r.footLx else r.footRx
            for (j in 0 until 3) inkLine(fx - 5f, 68f + j * 4f, fx + 5f, 66f + j * 4f, mix(p.main, WHITE, 0.25f), 1.3f)
        }
        HeroArt.arm(r, true, p.main, p.skin, w = 9f, cuff = p.accent, hand = false)
        // A short tunic, crossed at the front, and a sash.
        HeroBodies.robe(r, p.main, 19f, 56f, shoulders = 13f)
        val cross = path().apply { moveTo(-11f, -8f); lineTo(7f, 22f); lineTo(11f, 20f); lineTo(-5f, -9f); close() }
        part(cross, mix(p.main, WHITE, 0.15f), ow = 1f, gloss = 0.2f)
        part(round(-18f, 24f, 18f, 31f, 3f), p.accent, gloss = 0.3f)
        val sw = r.swing(0.35f) * 4f
        part(lock(-12f, 28f, -20f + sw, 48f, 6f, -3f), p.accent, ow = 1f, gloss = 0f)
        // A scroll tucked in the sash.
        part(round(8f, 16f, 14f, 36f, 3f), 0xFFF2E6C8.toInt(), ow = 1f, gloss = 0.3f)
        hand(r, true, p.skin)
        head(r) {
            // Headband tails.
            for (i in 0 until 2) {
                val s2 = r.swing(0.4f + i * 0.12f) * 7f
                part(lock(-HR * 0.9f, -HR * 0.45f, -HR * 2.1f + s2, -HR * 0.2f + i * 9f + s2 * 0.5f, 7f, 6f), p.accent, ow = 1.1f, gloss = 0f)
            }
            headBase(HR, p.skin)
            // Spiky hair.
            val spikes = path().apply {
                moveTo(-HR * 1.05f, -HR * 0.1f)
                lineTo(-HR * 1.2f, -HR * 0.85f); lineTo(-HR * 0.7f, -HR * 0.9f)
                lineTo(-HR * 0.75f, -HR * 1.45f); lineTo(-HR * 0.2f, -HR * 1.05f)
                lineTo(HR * 0.1f, -HR * 1.6f); lineTo(HR * 0.4f, -HR * 1.05f)
                lineTo(HR * 0.95f, -HR * 1.35f); lineTo(HR * 0.85f, -HR * 0.8f)
                lineTo(HR * 1.25f, -HR * 0.75f); lineTo(HR * 1.05f, -HR * 0.1f)
                quadTo(0f, -HR * 0.6f, -HR * 1.05f, -HR * 0.1f)
                close()
            }
            part(spikes, p.hair, gloss = 0.25f)
            face(r, 0f, 1f, HR, Eyes.ALMOND, mouth = false, blush = false, nose = false, brow = mix(p.hair, BLACK, 0.2f))
            // The mask over the nose and mouth.
            val mask = path().apply {
                moveTo(-HR * 1.02f, HR * 0.25f)
                quadTo(0f, HR * 0.12f, HR * 1.02f, HR * 0.25f)
                cubicTo(HR * 0.95f, HR * 0.75f, HR * 0.5f, HR * 1.0f, 0f, HR * 1.0f)
                cubicTo(-HR * 0.5f, HR * 1.0f, -HR * 0.95f, HR * 0.75f, -HR * 1.02f, HR * 0.25f)
                close()
            }
            part(mask, mix(p.main, WHITE, 0.08f), gloss = 0.15f)
            inkLine(-HR * 0.5f, HR * 0.55f, HR * 0.5f, HR * 0.55f, alpha(HeroArt.tone(p.main).deep, 0.6f), 1f)
            // The headband with a metal plate.
            val band = path().apply {
                moveTo(-HR * 1.06f, -HR * 0.52f); quadTo(0f, -HR * 0.78f, HR * 1.06f, -HR * 0.52f)
                lineTo(HR * 1.04f, -HR * 0.28f); quadTo(0f, -HR * 0.54f, -HR * 1.04f, -HR * 0.28f); close()
            }
            part(band, p.accent, ow = 1.2f, gloss = 0.3f)
            part(round(-8f, -HR * 0.7f, 8f, -HR * 0.36f, 2f), 0xFFB8C0D0.toInt(), ow = 1f, gloss = 0.6f)
            HeroBodies.runeMark(0f, -HR * 0.53f, 3f, p.glow, 0.9f)
        }
        HeroArt.arm(r, false, p.main, p.skin, w = 9f, cuff = p.accent, hand = false)
        if (!r.dropped) {
            // A short glowing blade held low.
            val x = r.handRx; val y = r.handRy
            part(limb(x, y + 4f, x + 3f, y - 30f, 4.5f, 1f, 0f), mix(p.glow, WHITE, 0.55f), ow = 1.1f, gloss = 0.6f)
            glow(x + 2f, y - 16f, 14f, p.glow, 0.35f + 0.4f * r.cast)
            part(round(x - 6f, y - 1f, x + 6f, y + 3f, 1.5f), p.accent, ow = 1f, gloss = 0.3f)
        }
        hand(r, false, p.skin)
        if (layer) c.restore()
        if (r.sig > 0f) for (i in 0 until 8) {
            // Smoke puffs burst out in a ring (just a few sparks of it in a victory).
            val a = i * 0.785f + 0.3f
            val ph = r.sigT
            val rr = (5f + 9f * sin(ph * PI.toFloat())) * (if (poof) 1f else 0.5f)
            val d = 26f + ph * 24f
            dot(cos(a) * d, 20f + sin(a) * d * 0.9f, rr, alpha(0xFFE2DEEE.toInt(), 0.55f * r.sig))
            dot(cos(a) * d - rr * 0.3f, 20f + sin(a) * d * 0.9f - rr * 0.3f, rr * 0.55f, alpha(WHITE, 0.4f * r.sig))
        }
    }

    // ---------------------------------------------------------------- 10. the moon witch

    fun moonWitch(r: Rig, gear: Gear) {
        val p = r.pal
        // Signature: a crescent moon rises behind her.
        if (r.sig > 0f) {
            val my = -60f - r.sigT * 40f
            glow(-30f, my, 40f, p.glow, 0.5f * r.sig)
            crescent(-30f, my, 18f, mix(p.accent, 0xFFFFF4C0.toInt(), 0.4f), r.sig)
        }
        // Long wavy hair behind.
        head(r) {
            for (i in 0 until 6) {
                val x = -HR * 0.9f + i * HR * 0.36f
                val sw = r.swing(0.3f + i * 0.07f) * 4f
                part(lock(x, -HR * 0.1f, x * 1.25f + sw, HR * 2.3f, HR * 0.55f, if (i % 2 == 0) 6f else -6f), mix(p.hair, BLACK, 0.1f), ow = 1.3f, gloss = 0f)
            }
        }
        HeroArt.legs(r, 0xFF2A2030.toInt(), 0xFF3A2A48.toInt(), 5f)
        HeroArt.arm(r, true, p.main, p.skin, w = 9f, cuff = p.accent, hand = false)
        // A dress with a jagged hem and stars.
        val sw = r.swing(0.25f) * 2.5f
        val d = path().apply {
            moveTo(-12f, -9f)
            cubicTo(-18f, 14f, -26f, 44f, -26f + sw, 62f)
            for (i in 0 until 6) {
                val x0 = -26f + sw + i * 52f / 6f
                lineTo(x0 + 4.3f, 70f - (i % 2) * 2f); lineTo(x0 + 52f / 6f, 62f)
            }
            cubicTo(26f, 44f, 18f, 14f, 12f, -9f)
            quadTo(0f, -13f, -12f, -9f)
            close()
        }
        part(d, p.main, gloss = 0.2f)
        HeroBodies.folds(r, p.main, 20f, 60f, floatArrayOf(-14f, -3f, 9f))
        for (i in 0 until 6) {
            val tw = 0.6f + 0.4f * sin(r.t * 3f + i * 1.7f)
            star(-16f + (i * 37 % 30), 22f + (i * 23 % 34), 2.2f, p.accent, tw)
        }
        HeroBodies.belt(20f, 15f, mix(p.main, BLACK, 0.4f), p.accent)
        crescent(0f, 20f, 4f, p.accent, 1f)
        hand(r, true, p.skin)
        head(r) {
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.3f, -0.45f)
            face(r, 0f, 3f, HR, Eyes.ALMOND, lashes = true)
            fringe(r, HR, p.hair, 6, 0.55f, 7f)
            // The great floppy witch hat, its tip bent and bobbing.
            val tip = r.swing(0.3f) * 5f
            val brim = path().apply {
                moveTo(-HR * 1.75f, -HR * 0.45f)
                cubicTo(-HR * 1.3f, -HR * 0.85f, HR * 1.3f, -HR * 0.85f, HR * 1.75f, -HR * 0.45f)
                cubicTo(HR * 1.3f, -HR * 0.2f, -HR * 1.3f, -HR * 0.2f, -HR * 1.75f, -HR * 0.45f)
                close()
            }
            part(brim, mix(p.main, BLACK, 0.2f), gloss = 0.15f)
            val cone = path().apply {
                moveTo(-HR * 0.95f, -HR * 0.6f)
                cubicTo(-HR * 0.7f, -HR * 1.4f, -HR * 0.2f, -HR * 2.0f, HR * 0.15f, -HR * 2.25f)
                quadTo(HR * 0.9f + tip, -HR * 2.5f, HR * 1.3f + tip, -HR * 2.05f)
                quadTo(HR * 0.7f + tip * 0.5f, -HR * 2.05f, HR * 0.5f, -HR * 1.75f)
                cubicTo(HR * 0.7f, -HR * 1.3f, HR * 0.9f, -HR * 0.9f, HR * 0.95f, -HR * 0.6f)
                quadTo(0f, -HR * 0.78f, -HR * 0.95f, -HR * 0.6f)
                close()
            }
            part(cone, mix(p.main, BLACK, 0.1f), gloss = 0.25f)
            val band = path().apply {
                moveTo(-HR * 0.97f, -HR * 0.62f); quadTo(0f, -HR * 0.82f, HR * 0.97f, -HR * 0.62f)
                lineTo(HR * 0.88f, -HR * 0.86f); quadTo(0f, -HR * 1.04f, -HR * 0.88f, -HR * 0.86f); close()
            }
            part(band, p.accent, ow = 1.1f, gloss = 0.35f)
            crescent(HR * 0.35f, -HR * 0.8f, 5f, mix(p.accent, 0xFFFFF0B0.toInt(), 0.5f), 1f)
            glow(HR * 0.35f, -HR * 0.8f, 10f, p.glow, 0.5f)
        }
        HeroArt.arm(r, false, p.main, p.skin, w = 9f, cuff = p.accent, hand = false)
        held(r, gear) { moonStaff(r, p) }
        hand(r, false, p.skin)
    }

    private val cut = Path()

    /** A crescent moon (the dark side cut away). */
    fun crescent(x: Float, y: Float, rr: Float, color: Int, a: Float) {
        val p = path().apply {
            addCircle(x, y, rr, Path.Direction.CW)
            cut.rewind(); cut.addCircle(x + rr * 0.45f, y - rr * 0.25f, rr * 0.85f, Path.Direction.CW)
            op(cut, Path.Op.DIFFERENCE)
        }
        flat(p, alpha(color, a))
        ink(p, alpha(HeroArt.tone(color).shade, a * 0.7f), 0.8f)
    }

    private fun moonStaff(r: Rig, p: HeroPalette) {
        val x = r.handRx; val y = r.handRy
        val wood = 0xFF4A3A5A.toInt()
        part(limb(x - 1f, y + 32f, x + 2f, y - 52f, 4.2f, 3.6f, -2f), wood, ow = 1.1f, gloss = 0.1f)
        val pulse = 1f + 0.1f * sin(r.t * 3f) + 0.4f * r.cast
        glow(x + 2f, y - 62f, 18f * pulse, p.glow, 0.55f)
        crescent(x + 2f, y - 62f, 10f * pulse, mix(p.accent, 0xFFFFF4C0.toInt(), 0.4f), 1f)
        for (i in 0 until 3) {
            val a = r.t * 2f + i * 2.09f
            star(x + 2f + cos(a) * 15f, y - 62f + sin(a) * 6f, 2f, p.glow, 0.9f)
        }
    }

    // ---------------------------------------------------------------- 11. the knight of light

    fun knight(r: Rig, gear: Gear) {
        val p = r.pal
        val metal = p.main
        val gold = p.accent
        // A cape with a golden edge.
        HeroBodies.cape(r, mix(gold, 0xFFC03030.toInt(), 0.55f), mix(gold, 0xFF801A2A.toInt(), 0.6f), 60f, 28f)
        HeroArt.legs(r, mix(metal, BLACK, 0.1f), mix(metal, BLACK, 0.2f), 3f)
        // Knee guards.
        for (side in intArrayOf(-1, 1)) part(oval((if (side < 0) r.footLx else r.footRx) * 0.85f, 66f, 6f, 5f), metal, ow = 1.1f, gloss = 0.6f)
        HeroArt.arm(r, true, metal, p.skin, w = 11f, cuff = gold, hand = false)
        // The breastplate, a tabard and a belt.
        val chest = path().apply {
            moveTo(-17f, -10f); cubicTo(-24f, 6f, -22f, 30f, -16f, 40f)
            quadTo(0f, 46f, 16f, 40f); cubicTo(22f, 30f, 24f, 6f, 17f, -10f); quadTo(0f, -15f, -17f, -10f); close()
        }
        part(chest, metal, gloss = 0.6f)
        val tabard = path().apply { moveTo(-11f, 34f); lineTo(11f, 34f); lineTo(13f, 62f); lineTo(0f, 66f + r.swing(0.3f) * 2f); lineTo(-13f, 62f); close() }
        part(tabard, mix(gold, WHITE, 0.55f), ow = 1.2f, gloss = 0.3f)
        sun(0f, 12f, 7f, gold, r.t)
        HeroBodies.belt(36f, 18f, mix(gold, BLACK, 0.45f), gold)
        // Pauldrons.
        for (side in intArrayOf(-1, 1)) part(oval(side * 17f, -6f, 10f, 7f), metal, ow = 1.3f, gloss = 0.6f)
        hand(r, true, p.skin)
        head(r) {
            // A plume that streams back.
            for (i in 0 until 4) {
                val s2 = r.swing(0.35f + i * 0.08f) * 6f
                part(lock(0f, -HR * 1.12f, -HR * 1.0f - i * 6f + s2, -HR * 1.4f + i * 9f, 10f, 4f), mix(p.glow, 0xFFE83A4A.toInt(), 0.65f + i * 0.05f), ow = 1f, gloss = 0f)
            }
            // The helmet around the face, an open visor raised on top.
            val helm = path().apply {
                moveTo(-HR * 1.1f, HR * 0.75f)
                cubicTo(-HR * 1.25f, -HR * 0.5f, -HR * 0.75f, -HR * 1.15f, 0f, -HR * 1.15f)
                cubicTo(HR * 0.75f, -HR * 1.15f, HR * 1.25f, -HR * 0.5f, HR * 1.1f, HR * 0.75f)
                quadTo(HR * 0.8f, HR * 0.95f, HR * 0.7f, HR * 0.65f)
                lineTo(HR * 0.72f, -HR * 0.25f)
                quadTo(0f, -HR * 0.55f, -HR * 0.72f, -HR * 0.25f)
                lineTo(-HR * 0.7f, HR * 0.65f)
                quadTo(-HR * 0.8f, HR * 0.95f, -HR * 1.1f, HR * 0.75f)
                close()
            }
            // The face inside the helmet.
            part(oval(0f, HR * 0.18f, HR * 0.78f, HR * 0.75f), p.skin, ow = 1f, gloss = 0.2f)
            // A little hair at the forehead.
            for (i in 0 until 4) part(lock(-HR * 0.5f + i * HR * 0.32f, -HR * 0.4f, -HR * 0.45f + i * HR * 0.32f + 3f, -HR * 0.05f, 8f, 2f), p.hair, ow = 1f, gloss = 0f)
            face(r, 0f, 4f, HR, spread = 0.36f, size = 0.92f)
            part(helm, metal, gloss = 0.65f)
            part(round(-HR * 0.15f, -HR * 1.1f, HR * 0.15f, -HR * 0.35f, 3f), gold, ow = 1f, gloss = 0.5f)
            for (side in intArrayOf(-1, 1)) dot(side * HR * 0.92f, HR * 0.2f, 2f, gold)
        }
        HeroArt.arm(r, false, metal, p.skin, w = 11f, cuff = gold, hand = false)
        if (!r.dropped) sword(r, p)
        hand(r, false, p.skin)
        // The shield on the left forearm (behind the cast hand when it rises).
        if (r.pose != WizardPose.CAST) shield(r.handLx + 2f, r.handLy + 4f, metal, gold, p.glow, r)
        // Signature: a beam of light from above onto the raised sword.
        if (r.sig > 0f) {
            val bx = r.handRx + 2f
            for (i in 0 until 7) glow(bx, -150f + i * 16f, 14f + i * 2f, 0xFFFFF4C8.toInt(), 0.4f * r.sig)
            for (i in 0 until 4) spark(bx + cos(r.t * 6f + i * 1.6f) * 16f, r.handRy - 56f + sin(r.t * 6f + i * 1.6f) * 8f, 3f, 0xFFFFF0A0.toInt(), r.sig)
        }
    }

    fun sun(x: Float, y: Float, rr: Float, color: Int, t: Float) {
        for (i in 0 until 8) {
            val a = i * 0.785f + t * 0.4f
            part(lock(x + cos(a) * rr * 0.6f, y + sin(a) * rr * 0.6f, x + cos(a) * rr * 1.6f, y + sin(a) * rr * 1.6f, 3.4f, 0f), color, ow = 0.7f, gloss = 0f, rim = 0f)
        }
        part(oval(x, y, rr * 0.75f, rr * 0.75f), mix(color, WHITE, 0.25f), ow = 1f, gloss = 0.5f)
    }

    private fun shield(x: Float, y: Float, metal: Int, gold: Int, glowC: Int, r: Rig) {
        val p = path().apply {
            moveTo(x - 15f, y - 18f); quadTo(x, y - 23f, x + 15f, y - 18f)
            cubicTo(x + 16f, y + 2f, x + 10f, y + 16f, x, y + 23f)
            cubicTo(x - 10f, y + 16f, x - 16f, y + 2f, x - 15f, y - 18f); close()
        }
        part(p, gold, gloss = 0.55f)
        c.save(); c.scale(0.8f, 0.8f, x, y - 1f); part(p, metal, ow = 0.8f, gloss = 0.5f); c.restore()
        sun(x, y - 1f, 5f, gold, r.t)
        glow(x, y, 20f, glowC, 0.2f + 0.2f * r.hit)
    }

    private fun sword(r: Rig, p: HeroPalette) {
        val x = r.handRx; val y = r.handRy
        val up = r.pose == WizardPose.VICTORY || r.sig > 0.2f
        val a = if (up) 0f else 14f
        c.save(); c.rotate(a, x, y)
        val blade = path().apply { moveTo(x - 3.5f, y - 8f); lineTo(x - 3f, y - 50f); lineTo(x, y - 57f); lineTo(x + 3f, y - 50f); lineTo(x + 3.5f, y - 8f); close() }
        part(blade, mix(p.main, 0xFFF4F8FF.toInt(), 0.6f), ow = 1.2f, gloss = 0.7f)
        inkLine(x, y - 10f, x, y - 50f, alpha(WHITE, 0.8f), 1f)
        glow(x, y - 32f, 22f, p.glow, 0.3f + 0.4f * r.cast + 0.4f * r.sig)
        part(round(x - 10f, y - 10f, x + 10f, y - 5f, 2f), p.accent, ow = 1f, gloss = 0.5f)
        part(round(x - 2.5f, y - 6f, x + 2.5f, y + 8f, 1.5f), 0xFF5A3A2A.toInt(), ow = 1f, gloss = 0.2f)
        part(oval(x, y + 10f, 3.2f, 3.2f), p.accent, ow = 0.9f, gloss = 0.5f)
        c.restore()
    }

    // ---------------------------------------------------------------- 12. the ice queen

    fun iceQueen(r: Rig, gear: Gear) {
        val p = r.pal
        // A fan of ice shards behind the head and a long train.
        head(r) {
            // A tall collar of ice shards fanning out behind the neck.
            for (i in 0 until 9) {
                val a = -PI.toFloat() / 2f + (i - 4) * 0.36f
                val len = HR * (1.75f + (if (i % 2 == 0) 0.35f else 0f) - abs(i - 4) * 0.06f)
                val cy = HR * 0.85f
                val sh = path().apply {
                    moveTo(cos(a - 0.16f) * HR * 0.5f, cy + sin(a - 0.16f) * HR * 0.5f)
                    lineTo(cos(a) * len, cy + sin(a) * len)
                    lineTo(cos(a + 0.16f) * HR * 0.5f, cy + sin(a + 0.16f) * HR * 0.5f)
                    close()
                }
                part(sh, mix(p.main, WHITE, if (i % 2 == 0) 0.55f else 0.35f), ow = 1.1f, gloss = 0.5f)
            }
            for (i in 0 until 6) {
                val x = -HR * 0.85f + i * HR * 0.34f
                part(lock(x, 0f, x * 1.3f + r.swing(0.3f + i * 0.06f) * 3f, HR * 2.4f, HR * 0.55f, if (i < 3) -4f else 4f), p.hair, ow = 1.2f, gloss = 0f)
            }
        }
        val sw = r.swing(0.3f) * 4f
        val train = path().apply { moveTo(-14f, 0f); cubicTo(-40f, 40f, -46f + sw, 70f, -50f + sw, 86f); quadTo(0f, 92f, 40f + sw, 86f); cubicTo(36f, 60f, 30f, 30f, 14f, 0f); close() }
        part(train, mix(p.main, WHITE, 0.3f), gloss = 0.15f)
        HeroArt.arm(r, true, mix(p.main, WHITE, 0.2f), p.skin, w = 8f, hand = false)
        // The gown, with snowflakes and a white fur trim.
        val g = path().apply {
            moveTo(-12f, -9f); cubicTo(-18f, 16f, -28f, 50f, -30f + sw * 0.5f, 80f)
            quadTo(0f, 88f, 30f + sw * 0.5f, 80f); cubicTo(28f, 50f, 18f, 16f, 12f, -9f); quadTo(0f, -14f, -12f, -9f); close()
        }
        part(g, p.main, gloss = 0.3f)
        HeroBodies.folds(r, p.main, 24f, 78f, floatArrayOf(-16f, -5f, 6f, 17f))
        for (i in 0 until 4) snowflake(-14f + i * 9.5f, 40f + (i % 2) * 14f, 4f, mix(p.accent, WHITE, 0.5f), 0.9f)
        val trim = path().apply { moveTo(-31f + sw * 0.5f, 78f); quadTo(0f, 86f, 31f + sw * 0.5f, 78f); lineTo(31f + sw * 0.5f, 84f); quadTo(0f, 92f, -31f + sw * 0.5f, 84f); close() }
        part(trim, 0xFFF8FAFF.toInt(), ow = 1.2f, gloss = 0.4f)
        // A bodice with a gem.
        val v = path().apply { moveTo(-12f, -8f); quadTo(0f, 20f, 12f, -8f); lineTo(9f, 14f); quadTo(0f, 22f, -9f, 14f); close() }
        part(v, mix(p.main, BLACK, 0.12f), ow = 1f, gloss = 0.3f)
        part(oval(0f, 6f, 3.4f, 4.2f), p.glow, ow = 0.9f, gloss = 0.8f)
        hand(r, true, p.skin)
        head(r) {
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.3f, -0.5f)
            face(r, 0f, 3f, HR, Eyes.ALMOND, lashes = true, brow = mix(p.hair, 0xFF5A6A8A.toInt(), 0.5f))
            fringe(r, HR, p.hair, 4, 0.45f, 8f, -1f, -0.15f)
            fringe(r, HR, p.hair, 3, 0.4f, 8f, 0.3f, 1f)
            // A crown of ice spikes.
            val cr = path().apply {
                moveTo(-HR * 0.8f, -HR * 0.62f)
                for (i in 0..6) {
                    val x = -HR * 0.8f + i * HR * 1.6f / 6f
                    val hgt = if (i == 3) 1.05f else if (i % 2 == 1) 0.75f else 0.55f
                    lineTo(x, -HR * (0.62f + hgt))
                    if (i < 6) lineTo(x + HR * 0.8f / 6f, -HR * 0.75f)
                }
                lineTo(HR * 0.8f, -HR * 0.62f)
                quadTo(0f, -HR * 0.8f, -HR * 0.8f, -HR * 0.62f)
                close()
            }
            part(cr, mix(p.accent, p.glow, 0.25f), gloss = 0.6f)
            part(oval(0f, -HR * 0.9f, 3f, 3.8f), p.glow, ow = 0.9f, gloss = 0.8f)
            glow(0f, -HR * 1.2f, 18f, p.glow, 0.35f + 0.15f * sin(r.t * 3f))
        }
        HeroArt.arm(r, false, mix(p.main, WHITE, 0.2f), p.skin, w = 8f, hand = false)
        if (!r.dropped) {
            // A floating snowflake over the open palm.
            val x = r.handRx; val y = r.handRy - 16f + sin(r.t * 2.4f) * 2f
            glow(x, y, 16f + 8f * r.cast, p.glow, 0.5f)
            c.save(); c.rotate(r.t * 40f, x, y); snowflake(x, y, 8f + 3f * r.cast, mix(p.glow, WHITE, 0.4f), 1f); c.restore()
        }
        hand(r, false, p.skin)
        // Snow falls around her; the signature grows ice crystals at her feet.
        for (i in 0 until 5) {
            val ph = (r.t * 0.25f + i / 5f) % 1f
            dot(sin(i * 2.9f + r.t * 0.7f) * 44f, -60f + ph * 140f, 1.6f, alpha(WHITE, (1f - ph) * 0.8f))
        }
        if (r.sig > 0f) for (i in 0 until 6) {
            val x = -40f + i * 16f
            val h = (10f + (i * 7 % 3) * 8f) * r.sig
            val cp = path().apply { moveTo(x - 4f, 86f); lineTo(x, 86f - h); lineTo(x + 4f, 86f); close() }
            part(cp, mix(p.glow, WHITE, 0.5f), ow = 1f, gloss = 0.6f)
        }
    }

    fun snowflake(x: Float, y: Float, rr: Float, color: Int, a: Float) {
        val col = alpha(color, a)
        for (i in 0 until 3) {
            val ang = i * PI.toFloat() / 3f
            val dx = cos(ang) * rr; val dy = sin(ang) * rr
            inkLine(x - dx, y - dy, x + dx, y + dy, col, rr * 0.22f)
            for (s in intArrayOf(-1, 1)) {
                val bx = x + s * dx * 0.6f; val by = y + s * dy * 0.6f
                val b1 = ang + 0.6f; val b2 = ang - 0.6f
                inkLine(bx, by, bx - s * cos(b1) * rr * 0.3f, by - s * sin(b1) * rr * 0.3f, col, rr * 0.14f)
                inkLine(bx, by, bx - s * cos(b2) * rr * 0.3f, by - s * sin(b2) * rr * 0.3f, col, rr * 0.14f)
            }
        }
    }

    // ---------------------------------------------------------------- 13. the spell pirate

    fun pirate(r: Rig, gear: Gear) {
        val p = r.pal
        HeroArt.legs(r, 0xFF3A3040.toInt(), 0xFF2A1A14.toInt(), 3f)
        // Boot cuffs.
        for (side in intArrayOf(-1, 1)) {
            val fx = if (side < 0) r.footLx else r.footRx
            part(round(fx - 8f, 64f, fx + 8f, 70f, 2f), 0xFF3A2418.toInt(), ow = 1.1f, gloss = 0.3f)
        }
        HeroArt.arm(r, true, p.main, p.skin, w = 10f, cuff = 0xFFF4EEE0.toInt(), hand = false)
        // A long coat with tails, open over a striped shirt.
        val sw = r.swing(0.3f) * 3f
        val coat = path().apply {
            moveTo(-15f, -9f); cubicTo(-24f, 14f, -26f, 44f, -24f + sw, 66f)
            lineTo(-6f + sw * 0.5f, 60f); lineTo(6f + sw * 0.5f, 60f); lineTo(24f + sw, 66f)
            cubicTo(26f, 44f, 24f, 14f, 15f, -9f); quadTo(0f, -14f, -15f, -9f); close()
        }
        part(coat, p.main, gloss = 0.2f)
        val shirt = path().apply { moveTo(-7f, -8f); lineTo(7f, -8f); lineTo(6f, 36f); lineTo(-6f, 36f); close() }
        part(shirt, 0xFFF4EEE0.toInt(), ow = 1f, gloss = 0.2f)
        for (j in 0 until 5) inkLine(-6.5f, -2f + j * 8f, 6.5f, -2f + j * 8f, mix(p.accent, 0xFF2A4A8A.toInt(), 0.6f), 1.6f)
        for (side in intArrayOf(-1, 1)) for (j in 0 until 3) part(oval(side * 10f, 4f + j * 11f, 2f, 2f), p.accent, ow = 0.7f, gloss = 0.6f)
        HeroBodies.belt(34f, 20f, 0xFF3A2418.toInt(), p.accent)
        hand(r, true, p.skin)
        head(r) {
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.25f, -0.4f)
            // A scruffy little beard.
            val bd = path().apply { moveTo(-HR * 0.5f, HR * 0.65f); quadTo(0f, HR * 1.25f, HR * 0.5f, HR * 0.65f); quadTo(0f, HR * 0.95f, -HR * 0.5f, HR * 0.65f); close() }
            part(bd, p.hair, ow = 1f, gloss = 0f)
            face(r, 0f, 2f, HR, brow = mix(p.hair, BLACK, 0.2f))
            // The eye patch over the right eye.
            val ex = HR * 0.42f; val ey = 2f + HR * 0.12f
            inkLine(-HR * 0.3f, -HR * 0.62f, ex, ey, 0xFF1A1014.toInt(), 1.6f)
            inkLine(ex, ey, HR * 1.0f, ey + 2f, 0xFF1A1014.toInt(), 1.6f)
            part(oval(ex, ey, 6.5f, 6f), 0xFF1E1418.toInt(), ow = 1f, gloss = 0.3f)
            // Sideburn curls.
            for (side in intArrayOf(-1, 1)) part(lock(side * HR * 0.95f, -HR * 0.25f, side * HR * 1.0f, HR * 0.45f, 8f, -side * 3f), p.hair, ow = 1f, gloss = 0f)
            // The tricorn hat with a feather.
            val fsw = r.swing(0.25f) * 4f
            part(lock(-HR * 0.4f, -HR * 1.05f, -HR * 1.6f + fsw, -HR * 1.75f, 9f, -5f), mix(p.glow, WHITE, 0.25f), ow = 1f, gloss = 0f)
            val tri = path().apply {
                moveTo(-HR * 1.45f, -HR * 0.6f)
                quadTo(-HR * 1.0f, -HR * 0.8f, -HR * 0.85f, -HR * 1.3f)
                quadTo(0f, -HR * 1.62f, HR * 0.85f, -HR * 1.3f)
                quadTo(HR * 1.0f, -HR * 0.8f, HR * 1.45f, -HR * 0.6f)
                quadTo(0f, -HR * 0.95f, -HR * 1.45f, -HR * 0.6f)
                close()
            }
            part(tri, 0xFF2A1E28.toInt(), gloss = 0.25f)
            val trim = path().apply { moveTo(-HR * 1.45f, -HR * 0.6f); quadTo(0f, -HR * 0.95f, HR * 1.45f, -HR * 0.6f) }
            ink(trim, p.accent, 2.2f)
            star(0f, -HR * 1.12f, 5.5f, p.accent, 1f)
        }
        // The parrot on the shoulder (in front of the shoulder); it flies a loop in the signature.
        val fly = r.sig
        val bx = 27f + if (fly > 0f) cos(r.sigT * 2f * PI.toFloat()) * 40f * fly - 0f else 0f
        val by = -16f + if (fly > 0f) -sin(r.sigT * 2f * PI.toFloat()) * 30f * fly - 30f * fly else 0f
        parrot(bx, by, r, fly > 0.1f)
        HeroArt.arm(r, false, p.main, p.skin, w = 10f, cuff = 0xFFF4EEE0.toInt(), hand = false)
        if (!r.dropped) {
            // A curved cutlass with a glowing edge.
            val x = r.handRx; val y = r.handRy
            c.save(); c.rotate(if (r.pose == WizardPose.CAST) -40f * r.k else -15f, x, y)
            val bl = path().apply { moveTo(x - 3f, y - 6f); quadTo(x - 6f, y - 30f, x + 6f, y - 50f); quadTo(x + 2f, y - 28f, x + 4f, y - 6f); close() }
            part(bl, 0xFFE0E6F0.toInt(), ow = 1.1f, gloss = 0.7f)
            glow(x + 1f, y - 28f, 18f, p.glow, 0.3f + 0.4f * r.cast)
            val guard = path().apply { moveTo(x - 7f, y - 6f); quadTo(x - 10f, y + 8f, x + 6f, y + 8f) }
            ink(guard, p.accent, 2.4f)
            part(round(x - 8f, y - 8f, x + 8f, y - 4f, 1.5f), p.accent, ow = 1f, gloss = 0.5f)
            c.restore()
        }
        hand(r, false, p.skin)
        // Bubbles drift up from the sea-magic around the pirate.
        for (i in 0 until 3) {
            val ph = (r.t * 0.4f + i / 3f) % 1f
            val x = -36f + i * 30f + sin(r.t * 2f + i) * 4f
            val br = 2f + ph * 3f
            HeroArt.ring(x, 60f - ph * 90f, br, br, alpha(mix(p.glow, WHITE, 0.4f), (1f - ph) * 0.7f), 1f)
        }
    }

    private fun parrot(x: Float, y: Float, r: Rig, flying: Boolean) {
        val red = 0xFFE83A3A.toInt(); val blue = 0xFF3A7AE8.toInt(); val yellow = 0xFFFFD23A.toInt()
        val flap = if (flying) sin(r.t * 22f) * 0.6f else 0.1f * sin(r.t * 3f)
        // Tail.
        part(lock(x - 2f, y + 8f, x - 6f, y + 24f, 6f, 2f), blue, ow = 1.1f, gloss = 0f)
        // Body and head.
        part(oval(x, y + 2f, 7f, 10f), red, gloss = 0.35f)
        part(oval(x + 2f, y - 9f, 6.5f, 6.5f), red, gloss = 0.35f)
        // Wing.
        c.save(); c.rotate(flap * 57f, x - 2f, y - 2f)
        val w = path().apply { moveTo(x - 2f, y - 2f); quadTo(x - 14f, y + 2f, x - 6f, y + 14f); quadTo(x + 2f, y + 6f, x - 2f, y - 2f); close() }
        part(w, blue, ow = 1.1f, gloss = 0.2f)
        inkLine(x - 8f, y + 6f, x - 5f, y + 11f, yellow, 1.6f)
        c.restore()
        // Beak and eye.
        val bk = path().apply { moveTo(x + 7f, y - 11f); quadTo(x + 13f, y - 10f, x + 10f, y - 4f); lineTo(x + 7f, y - 6f); close() }
        part(bk, 0xFFF2E0B8.toInt(), ow = 1f, gloss = 0.3f)
        part(oval(x + 3.5f, y - 10.5f, 2.4f, 2.4f), WHITE, ow = 0.7f, gloss = 0f, rim = 0f)
        if (r.blink < 0.6f) dot(x + 4f, y - 10.5f, 1.2f, 0xFF140A10.toInt())
        else inkLine(x + 2f, y - 10.5f, x + 5.5f, y - 10.5f, 0xFF140A10.toInt(), 1f)
    }
}
