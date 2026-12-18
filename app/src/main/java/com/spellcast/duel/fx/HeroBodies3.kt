package com.spellcast.duel.fx

import com.spellcast.duel.fx.HeroArt.Eyes
import com.spellcast.duel.fx.HeroArt.Mood
import com.spellcast.duel.fx.HeroArt.Rig
import com.spellcast.duel.fx.HeroArt.alpha
import com.spellcast.duel.fx.HeroArt.c
import com.spellcast.duel.fx.HeroArt.dot
import com.spellcast.duel.fx.HeroArt.face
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
import com.spellcast.duel.fx.HeroBodies.hand
import com.spellcast.duel.fx.HeroBodies.head
import com.spellcast.duel.fx.HeroBodies.headBase
import com.spellcast.duel.fx.HeroBodies.hairCap
import com.spellcast.duel.fx.HeroBodies.fringe
import com.spellcast.duel.fx.HeroBodies.held
import com.spellcast.duel.game.Gear
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Heroes 14-20: the wizard cat, robo mage, red imp, angel, storm shaman, ancient mummy, void lord. */
internal object HeroBodies3 {

    /** Pointed ears on a head of radius [hr] (cats, imps), with a light inner ear. */
    fun pointyEars(r: Rig, hr: Float, outer: Int, inner: Int, h: Float = 1.75f, out: Float = 1.0f, flick: Float = 0f) {
        for (side in intArrayOf(-1, 1)) {
            val f = flick * sin(r.t * 20f + side)
            val e = path().apply {
                moveTo(side * hr * 0.2f, -hr * 0.88f)
                quadTo(side * hr * 0.6f, -hr * (h - 0.1f) + f, side * hr * out, -hr * h + f)
                quadTo(side * hr * (out + 0.08f), -hr * 1.0f, side * hr * 0.98f, -hr * 0.35f)
                close()
            }
            part(e, outer, gloss = 0.2f)
            val i = path().apply {
                moveTo(side * hr * 0.38f, -hr * 0.88f)
                quadTo(side * hr * 0.64f, -hr * (h - 0.32f) + f, side * hr * (out - 0.08f), -hr * (h - 0.22f) + f)
                quadTo(side * hr * (out - 0.02f), -hr * 1.0f, side * hr * 0.85f, -hr * 0.6f)
                close()
            }
            part(i, inner, ow = 0f, gloss = 0f, rim = 0f)
        }
    }

    // ---------------------------------------------------------------- 14. the wizard cat

    fun cat(r: Rig, gear: Gear) {
        val p = r.pal
        val fur = p.hair
        val cream = p.skin
        // An S-shaped tail that swishes (fast in the signature).
        val sw = sin(r.t * (2.2f + 6f * r.sig)) * (6f + 6f * r.sig) + r.swing(0.4f) * 3f
        val tl = path().apply {
            moveTo(10f, 52f)
            cubicTo(34f, 56f, 40f + sw * 0.4f, 34f, 32f + sw, 14f)
            cubicTo(28f + sw, 4f, 40f + sw * 1.4f, -4f, 44f + sw * 1.4f, 0f)
            lineTo(42f + sw * 1.4f, 6f)
            cubicTo(36f + sw, 6f, 36f + sw, 14f, 40f + sw * 0.6f, 28f)
            cubicTo(44f, 48f, 32f, 64f, 8f, 58f)
            close()
        }
        part(tl, fur, gloss = 0.2f)
        part(oval(43f + sw * 1.4f, 2f, 4.5f, 4.5f), cream, ow = 1f, gloss = 0.2f)
        HeroArt.legs(r, fur, cream, 0f)
        HeroArt.arm(r, true, p.main, cream, w = 9f, cuff = p.accent, hand = false)
        // A little robe with moons and a collar bell.
        HeroBodies.robe(r, p.main, 21f, 58f, shoulders = 12f)
        HeroBodies.hemTrim(r, p.accent, 21f, 58f)
        for (i in 0 until 3) HeroBodies2.crescent(-10f + i * 10f, 24f + (i % 2) * 14f, 3.2f, p.accent, 0.9f)
        part(round(-12f, -10f, 12f, -5f, 2.5f), 0xFFD03A4A.toInt(), ow = 1f, gloss = 0.3f)
        part(oval(0f, -2f, 3.6f, 3.6f), 0xFFFFD23A.toInt(), ow = 1f, gloss = 0.6f)
        // Paws with toe beans.
        paw(r.handLx, r.handLy, cream)
        head(r) {
            pointyEars(r, HR, fur, 0xFFFFC8D0.toInt(), 1.6f, 0.95f, if (r.sig > 0f) 2f * r.sig else 0f)
            // A rounder, wider head with cheek fluff.
            val hd = path().apply {
                moveTo(0f, -HR)
                cubicTo(HR * 0.85f, -HR, HR * 1.1f, -HR * 0.45f, HR * 1.12f, HR * 0.1f)
                lineTo(HR * 1.3f, HR * 0.35f); lineTo(HR * 1.05f, HR * 0.45f); lineTo(HR * 1.18f, HR * 0.65f)
                cubicTo(HR * 0.7f, HR * 0.95f, HR * 0.3f, HR * 0.92f, 0f, HR * 0.92f)
                cubicTo(-HR * 0.3f, HR * 0.92f, -HR * 0.7f, HR * 0.95f, -HR * 1.18f, HR * 0.65f)
                lineTo(-HR * 1.05f, HR * 0.45f); lineTo(-HR * 1.3f, HR * 0.35f); lineTo(-HR * 1.12f, HR * 0.1f)
                cubicTo(-HR * 1.1f, -HR * 0.45f, -HR * 0.85f, -HR, 0f, -HR)
                close()
            }
            part(hd, fur, gloss = 0.25f)
            // Tabby stripes on the forehead.
            for (i in -1..1) part(lock(i * 6f, -HR * 0.98f, i * 4.5f, -HR * 0.6f, 4.5f, 0f), mix(fur, BLACK, 0.3f), ow = 0f, gloss = 0f, rim = 0f)
            // The cream muzzle.
            part(oval(0f, HR * 0.5f, HR * 0.5f, HR * 0.32f), cream, ow = 0f, gloss = 0.1f, rim = 0f)
            face(r, 0f, 0f, HR, Eyes.ROUND, mouth = false, nose = false, spread = 0.46f, size = 1.12f, brow = mix(fur, BLACK, 0.35f))
            // A pink nose and a ":3" mouth (wide open when happy or hurt).
            val nz = path().apply { moveTo(-3.4f, HR * 0.36f); lineTo(3.4f, HR * 0.36f); lineTo(0f, HR * 0.47f); close() }
            part(nz, 0xFFFF8AA0.toInt(), ow = 0.8f, gloss = 0.4f, rim = 0f)
            val inkC = 0xFF2A1420.toInt()
            if (r.mood == Mood.JOY || r.mood == Mood.OUCH || r.mood == Mood.FOCUS) {
                val o = path().apply { moveTo(-4.5f, HR * 0.56f); quadTo(0f, HR * 0.5f, 4.5f, HR * 0.56f); quadTo(0f, HR * 0.9f, -4.5f, HR * 0.56f); close() }
                part(o, 0xFF8A2030.toInt(), ow = 1f, gloss = 0f, rim = 0f)
            }
            val m = path().apply {
                moveTo(0f, HR * 0.47f); lineTo(0f, HR * 0.55f)
                moveTo(-6f, HR * 0.55f); quadTo(-3f, HR * 0.66f, 0f, HR * 0.55f); quadTo(3f, HR * 0.66f, 6f, HR * 0.55f)
            }
            ink(m, inkC, 1.5f)
            // Whiskers.
            for (side in intArrayOf(-1, 1)) for (j in 0 until 3) {
                val wy = HR * (0.42f + j * 0.1f)
                inkLine(side * HR * 0.48f, wy, side * HR * 1.22f, wy - HR * 0.08f + j * HR * 0.08f, alpha(WHITE, 0.85f), 1.1f)
            }
            if (!HeroBodies.hat(r, gear, HR)) {
                // A tiny wizard hat between the ears, tilted.
                c.save(); c.rotate(-12f, 0f, -HR * 0.8f)
                val brim = path().apply { moveTo(-HR * 0.6f, -HR * 0.82f); quadTo(0f, -HR * 1.0f, HR * 0.6f, -HR * 0.82f); quadTo(0f, -HR * 0.68f, -HR * 0.6f, -HR * 0.82f); close() }
                part(brim, p.main, ow = 1.2f, gloss = 0.2f)
                val tip = r.swing(0.25f) * 3f
                val cone = path().apply { moveTo(-HR * 0.38f, -HR * 0.86f); quadTo(-HR * 0.1f, -HR * 1.5f, HR * 0.1f + tip, -HR * 1.85f); quadTo(HR * 0.2f, -HR * 1.4f, HR * 0.38f, -HR * 0.86f); close() }
                part(cone, p.main, gloss = 0.3f)
                star(0f, -HR * 1.15f, 3.6f, p.accent, 1f)
                c.restore()
            }
        }
        HeroArt.arm(r, false, p.main, cream, w = 9f, cuff = p.accent, hand = false)
        held(r, gear) {
            // A little spellbook, opening and flipping its pages in the signature.
            val x = r.handRx; val y = r.handRy - 6f
            val open = 0.25f + 0.75f * maxOf(r.sig, r.cast)
            part(round(x - 9f, y - 6f, x + 9f, y + 6f, 2f), 0xFF7A3A2A.toInt(), ow = 1.2f, gloss = 0.3f)
            for (i in 0 until 2) {
                val a = (-90f - open * 70f + i * open * 40f) + (if (r.sig > 0f) sin(r.t * 14f + i) * 20f * r.sig else 0f)
                c.save(); c.rotate(a + 90f, x, y - 6f)
                part(round(x - 8f, y - 8f, x + 8f, y - 6f, 1f), 0xFFF8F0DC.toInt(), ow = 0.8f, gloss = 0f, rim = 0f)
                c.restore()
            }
            star(x, y - 12f - 6f * open, 3f * open, r.glow, open)
        }
        paw(r.handRx, r.handRy, cream)
    }

    private fun paw(x: Float, y: Float, cream: Int) {
        part(oval(x, y, 5.6f, 5.2f), cream, ow = 1.3f, gloss = 0.35f, rim = 0.5f)
        for (j in -1..1) dot(x + j * 2.2f, y + 2.2f - abs(j) * 0.6f, 1f, 0xFFFF9AAA.toInt())
    }

    // ---------------------------------------------------------------- 15. the robo mage

    fun robot(r: Rig, gear: Gear) {
        val p = r.pal
        val metal = p.main
        val joint = p.skin
        // A gear on the back, turning (spinning fast in the signature).
        HeroArt.gear(0f, 6f, 24f, r.t * (0.6f + 6f * r.sig), mix(p.hair, BLACK, 0.1f))
        // Piston legs and round feet.
        for (side in intArrayOf(-1, 1)) {
            val fx = if (side < 0) r.footLx else r.footRx
            part(round(fx - 4f, 56f, fx + 4f, 74f, 2f), joint, ow = 1.1f, gloss = 0.4f)
            part(oval(fx, 66f, 5.5f, 5f), mix(metal, BLACK, 0.2f), ow = 1f, gloss = 0.5f)
            part(round(fx - 10f, 74f, fx + 10f, 86f, 5f), metal, gloss = 0.5f)
        }
        // Segmented arms with ball joints.
        robotArm(r, true, metal, joint)
        // A rounded barrel body with a chest panel of blinking lights.
        val body = path().apply {
            moveTo(-18f, -12f); quadTo(-26f, -12f, -26f, 0f); lineTo(-24f, 48f); quadTo(-24f, 60f, -12f, 60f)
            lineTo(12f, 60f); quadTo(24f, 60f, 24f, 48f); lineTo(26f, 0f); quadTo(26f, -12f, 18f, -12f); close()
        }
        part(body, metal, gloss = 0.55f)
        part(round(-14f, 4f, 14f, 36f, 4f), mix(metal, 0xFF1A2030.toInt(), 0.75f), ow = 1.2f, gloss = 0.2f)
        for (i in 0 until 6) {
            val on = ((r.t * (2f + 6f * r.sig)).toInt() + i) % 3 == 0
            val col = listOf(p.accent, p.glow, 0xFFFFD23A.toInt())[i % 3]
            dot(-8f + (i % 3) * 8f, 13f + (i / 3) * 10f, 2.4f, if (on) col else alpha(col, 0.3f))
            if (on) glow(-8f + (i % 3) * 8f, 13f + (i / 3) * 10f, 6f, col, 0.5f)
        }
        part(round(-26f, 42f, 26f, 48f, 2f), p.accent, ow = 1f, gloss = 0.4f)
        // Rivets.
        for (side in intArrayOf(-1, 1)) for (j in 0 until 3) dot(side * 21f, -2f + j * 16f, 1.4f, mix(metal, BLACK, 0.35f))
        // A wizard cape clipped to the shoulders (it's a mage after all).
        head(r) {
            c.translate(0f, 2f)
            // The antenna with a bobbing bulb.
            val bob = r.swing(0.25f) * 4f
            val ant = path().apply { moveTo(0f, -HR * 0.9f); quadTo(bob * 0.3f, -HR * 1.3f, bob, -HR * 1.55f) }
            ink(ant, HeroArt.tone(joint).ink, 3.2f); ink(ant, joint, 1.6f)
            part(oval(bob, -HR * 1.6f, 4.6f, 4.6f), p.hair, ow = 1.1f, gloss = 0.6f)
            glow(bob, -HR * 1.6f, 10f + 6f * r.sig, p.hair, 0.5f + 0.4f * sin(r.t * 6f))
            // Ear bolts.
            for (side in intArrayOf(-1, 1)) part(round(side * HR * 1.08f - 5f, -HR * 0.2f, side * HR * 1.08f + 5f, HR * 0.3f, 2.5f), joint, ow = 1.1f, gloss = 0.4f)
            // The boxy head and its screen face.
            part(round(-HR * 1.08f, -HR * 0.95f, HR * 1.08f, HR * 0.85f, HR * 0.38f), metal, gloss = 0.5f)
            part(round(-HR * 0.85f, -HR * 0.62f, HR * 0.85f, HR * 0.6f, HR * 0.26f), 0xFF101824.toInt(), ow = 1.2f, gloss = 0.25f, rim = 0.3f)
            screenFace(r, p.eye)
            // A little wizard-hat-shaped vent on top.
            star(-HR * 0.55f, -HR * 0.78f, 3f, p.accent, 1f)
        }
        robotArm(r, false, metal, joint)
        held(r, gear) {
            // A tuning-fork wand crackling with energy.
            val x = r.handRx; val y = r.handRy
            part(limb(x, y + 6f, x + 2f, y - 30f, 3.6f, 3f, 0f), joint, ow = 1.1f, gloss = 0.4f)
            for (side in intArrayOf(-1, 1)) part(limb(x + 2f, y - 30f, x + 2f + side * 6f, y - 44f, 3f, 2.4f, -side * 2f), p.accent, ow = 1f, gloss = 0.4f)
            val j = sin(r.t * 30f) * 2f
            inkLine(x - 4f, y - 44f, x + 2f + j, y - 38f, alpha(mix(p.glow, WHITE, 0.4f), 0.9f), 1.3f)
            inkLine(x + 2f + j, y - 38f, x + 8f, y - 44f, alpha(mix(p.glow, WHITE, 0.4f), 0.9f), 1.3f)
            glow(x + 2f, y - 42f, 12f + 6f * r.cast, p.glow, 0.55f)
        }
        // Signature: a puff of steam from the ears and sparks from the antenna.
        if (r.sig > 0f) for (i in 0 until 6) {
            val ph = (r.sigT * 2f + i / 6f) % 1f
            val side = if (i % 2 == 0) -1f else 1f
            dot(r.hx + side * (HR * 1.2f + ph * 14f), r.hy - ph * 24f, 3f + ph * 6f, alpha(WHITE, (1f - ph) * 0.6f * r.sig))
            spark(r.hx + cos(i * 1.05f + r.t * 8f) * 10f, r.hy - HR * 1.6f + sin(i * 1.05f + r.t * 8f) * 10f, 2.6f, p.hair, r.sig)
        }
    }

    private fun robotArm(r: Rig, left: Boolean, metal: Int, joint: Int) {
        val sx = if (left) r.shLx - 8f else r.shRx + 8f; val sy = r.shLy - 4f
        val hx = if (left) r.handLx else r.handRx; val hy = if (left) r.handLy else r.handRy
        val ex = (sx + hx) / 2f + (if (left) -4f else 4f); val ey = (sy + hy) / 2f + 2f
        part(limb(sx, sy, ex, ey, 7f, 6f, 0f), joint, ow = 1.1f, gloss = 0.4f)
        part(limb(ex, ey, hx, hy, 8f, 7f, 0f), metal, ow = 1.2f, gloss = 0.5f)
        part(oval(sx, sy, 7f, 7f), metal, ow = 1.2f, gloss = 0.5f)
        part(oval(ex, ey, 4.5f, 4.5f), mix(metal, BLACK, 0.2f), ow = 1f, gloss = 0.5f)
        // A three-finger claw.
        part(oval(hx, hy, 5.5f, 5f), mix(metal, BLACK, 0.12f), ow = 1.2f, gloss = 0.5f)
        for (j in -1..1) part(limb(hx + j * 3f, hy + 2f, hx + j * 4f, hy + 8f, 2.6f, 2f, 0f), joint, ow = 0.8f, gloss = 0f, rim = 0f)
    }

    /** The robot's eyes and mouth on its screen, as light. */
    private fun screenFace(r: Rig, eye: Int) {
        val col = mix(eye, WHITE, 0.25f)
        glow(0f, 0f, HR * 0.9f, eye, 0.18f)
        for (side in intArrayOf(-1, 1)) {
            val ex = side * HR * 0.38f; val ey = -HR * 0.08f
            when {
                r.mood == Mood.JOY || r.sig > 0.5f -> ink(path().apply { moveTo(ex - 6f, ey + 2f); lineTo(ex, ey - 4f); lineTo(ex + 6f, ey + 2f) }, col, 2.6f)
                r.mood == Mood.OUCH -> {
                    inkLine(ex - 5f, ey - 5f, ex + 5f, ey + 5f, 0xFFFF5A5A.toInt(), 2.6f)
                    inkLine(ex - 5f, ey + 5f, ex + 5f, ey - 5f, 0xFFFF5A5A.toInt(), 2.6f)
                }
                r.blink > 0.5f || r.mood == Mood.SAD -> inkLine(ex - 5f, ey + 1f, ex + 5f, ey + 1f, col, 2.6f)
                else -> {
                    HeroArt.rect(ex - 4.5f, ey - 6f, ex + 4.5f, ey + 6f, col)
                    HeroArt.rect(ex - 3.5f, ey - 5f, ex - 1f, ey - 2.5f, WHITE)
                }
            }
            glow(ex, ey, 9f, eye, 0.45f)
        }
        val my = HR * 0.32f
        val m = path().apply {
            when (r.mood) {
                Mood.JOY -> { moveTo(-7f, my - 2f); quadTo(0f, my + 6f, 7f, my - 2f) }
                Mood.FOCUS -> { moveTo(-6f, my); lineTo(-3f, my - 2f); lineTo(0f, my + 2f); lineTo(3f, my - 2f); lineTo(6f, my) }
                Mood.SAD, Mood.OUCH -> { moveTo(-6f, my + 2f); quadTo(0f, my - 3f, 6f, my + 2f) }
                Mood.CALM -> { moveTo(-5f, my); quadTo(0f, my + 3f, 5f, my) }
            }
        }
        ink(m, col, 2f)
    }

    // ---------------------------------------------------------------- 16. the red imp

    fun imp(r: Rig, gear: Gear) {
        val p = r.pal
        val skin = p.skin
        // Bat wings flapping and a tail with an arrow tip, flicking.
        val beat = sin(r.t * 7f) * 0.2f + r.sig * 0.3f * sin(r.sigT * 40f)
        for (side in intArrayOf(-1, 1)) HeroBodies.wing(side, 0f, 0f, 0.6f + beat, mix(skin, BLACK, 0.25f), mix(skin, 0xFFFFC0A0.toInt(), 0.3f), 1.05f)
        val ts = r.swing(0.5f, 2.6f) * 10f
        val tail = path().apply { moveTo(6f, 50f); cubicTo(30f, 62f, 40f + ts, 40f, 36f + ts, 22f) }
        ink(tail, HeroArt.tone(skin).ink, 6f); ink(tail, skin, 3.4f)
        val tip = path().apply { moveTo(36f + ts, 14f); lineTo(43f + ts, 26f); lineTo(36f + ts, 23f); lineTo(29f + ts, 26f); close() }
        part(tip, skin, ow = 1.2f, gloss = 0.3f)
        // Goat legs with little hooves.
        HeroArt.legs(r, skin, p.accent, 0f)
        HeroArt.arm(r, true, skin, skin, w = 8f, hand = false)
        // A round tummy and dark shorts.
        val body = path().apply {
            moveTo(-13f, -10f); cubicTo(-24f, 4f, -24f, 46f, -14f, 58f); quadTo(0f, 64f, 14f, 58f); cubicTo(24f, 46f, 24f, 4f, 13f, -10f); quadTo(0f, -14f, -13f, -10f); close()
        }
        part(body, skin, gloss = 0.3f)
        part(oval(0f, 28f, 11f, 14f), mix(skin, 0xFFFFD0A0.toInt(), 0.35f), ow = 0f, gloss = 0.2f, rim = 0f)
        val shorts = path().apply { moveTo(-20f, 42f); quadTo(0f, 38f, 20f, 42f); lineTo(19f, 60f); lineTo(3f, 62f); lineTo(0f, 54f); lineTo(-3f, 62f); lineTo(-19f, 60f); close() }
        part(shorts, p.accent, ow = 1.3f, gloss = 0.2f)
        HeroBodies.belt(43f, 20f, mix(p.accent, BLACK, 0.3f), 0xFFFFC23A.toInt())
        hand(r, true, skin)
        head(r) {
            pointyEars(r, HR, skin, mix(skin, 0xFFFFC0A0.toInt(), 0.35f), 0.95f, 1.45f)
            headBase(HR, skin, ears = false)
            // Horns.
            for (side in intArrayOf(-1, 1)) {
                val h = path().apply {
                    moveTo(side * HR * 0.3f, -HR * 0.85f)
                    cubicTo(side * HR * 0.35f, -HR * 1.4f, side * HR * 0.75f, -HR * 1.6f, side * HR * 0.95f, -HR * 1.55f)
                    cubicTo(side * HR * 0.7f, -HR * 1.35f, side * HR * 0.7f, -HR * 1.0f, side * HR * 0.72f, -HR * 0.7f)
                    close()
                }
                part(h, mix(p.hair, 0xFFE8D8C8.toInt(), 0.75f), gloss = 0.4f)
            }
            // A tuft of dark hair.
            for (i in 0 until 3) part(lock(-4f + i * 4f, -HR * 0.9f, -6f + i * 6f + r.swing(0.2f) * 2f, -HR * 1.25f, 7f, 3f), p.hair, ow = 1f, gloss = 0f)
            face(r, 0f, 1f, HR, Eyes.SLIT, mouth = false, nose = false, blush = false, brow = p.hair)
            // A huge grin with two fangs.
            val open = when (r.mood) { Mood.JOY -> 1f; Mood.FOCUS -> 0.7f; Mood.OUCH -> 0.6f; Mood.SAD -> 0f; Mood.CALM -> 0.35f }
            val gy = HR * 0.52f
            if (r.mood == Mood.SAD) ink(path().apply { moveTo(-8f, gy + 3f); quadTo(0f, gy - 3f, 8f, gy + 3f) }, 0xFF2A0A10.toInt(), 1.8f)
            else {
                val g = path().apply { moveTo(-HR * 0.55f, gy - 2f); quadTo(0f, gy + 2f, HR * 0.55f, gy - 2f); quadTo(0f, gy + 4f + 10f * open, -HR * 0.55f, gy - 2f); close() }
                part(g, 0xFF5A0A1A.toInt(), ow = 1.1f, gloss = 0f, rim = 0f)
                for (side in intArrayOf(-1, 1)) {
                    val f = path().apply { moveTo(side * 6f, gy - 0.5f); lineTo(side * 9.5f, gy - 0.5f); lineTo(side * 7.8f, gy + 4.5f); close() }
                    part(f, WHITE, ow = 0.6f, gloss = 0f, rim = 0f)
                }
            }
        }
        HeroArt.arm(r, false, skin, skin, w = 8f, hand = false)
        held(r, gear) {
            // A little pitchfork.
            val x = r.handRx; val y = r.handRy
            part(limb(x, y + 24f, x + 2f, y - 34f, 3.4f, 3f, 0f), mix(p.accent, 0xFF6A4A3A.toInt(), 0.5f), ow = 1f, gloss = 0.2f)
            val fork = path().apply {
                moveTo(x - 8f, y - 46f); lineTo(x - 7f, y - 34f); quadTo(x + 2f, y - 30f, x + 11f, y - 34f); lineTo(x + 12f, y - 46f)
                lineTo(x + 9f, y - 38f); lineTo(x + 3.5f, y - 37f); lineTo(x + 2f, y - 50f); lineTo(x + 0.5f, y - 37f); lineTo(x - 5f, y - 38f); close()
            }
            part(fork, 0xFFC8CCD8.toInt(), ow = 1f, gloss = 0.6f)
        }
        hand(r, false, skin)
        // Signature: juggles a fireball from hand to hand.
        if (r.sig > 0f) {
            val u = r.sigT * 3f % 1f
            val fx = r.handLx + (r.handRx - r.handLx) * u
            val fy = minOf(r.handLy, r.handRy) - 12f - sin(u * PI.toFloat()) * 40f
            glow(fx, fy, 18f, p.glow, 0.7f * r.sig)
            HeroBodies.foxfire(fx, fy, 5f * r.sig, p.glow, r.t)
        }
    }

    // ---------------------------------------------------------------- 17. the angel

    fun angel(r: Rig, gear: Gear) {
        val p = r.pal
        // Two big feathered wings, beating slowly (spread wide in the signature).
        val spread = 0.15f * sin(r.t * 2.2f) + 0.35f * r.sig + 0.1f * r.cast
        for (side in intArrayOf(-1, 1)) featherWing(side, spread, mix(p.main, WHITE, 0.4f), p.accent)
        // A long robe ending in a soft fade (it floats).
        HeroArt.arm(r, true, p.main, p.skin, w = 10f, hand = false)
        val sw = r.swing(0.3f) * 3f
        val robe = path().apply {
            moveTo(-13f, -9f); cubicTo(-20f, 16f, -24f, 46f, -20f + sw, 70f)
            quadTo(-10f + sw, 78f, 0f + sw, 72f); quadTo(10f + sw, 78f, 20f + sw, 70f)
            cubicTo(24f, 46f, 20f, 16f, 13f, -9f); quadTo(0f, -14f, -13f, -9f); close()
        }
        part(robe, p.main, gloss = 0.3f)
        HeroBodies.folds(r, p.main, 20f, 68f, floatArrayOf(-12f, 0f, 12f))
        val sash = path().apply { moveTo(-13f, -6f); lineTo(14f, 30f); lineTo(10f, 34f); lineTo(-15f, -1f); close() }
        part(sash, p.accent, ow = 1f, gloss = 0.4f)
        HeroBodies.belt(30f, 15f, p.accent, mix(p.accent, WHITE, 0.4f))
        hand(r, true, p.skin)
        head(r) {
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.3f, -0.45f)
            face(r, 0f, 2f, HR, lashes = true)
            // Soft golden curls.
            for (i in 0 until 7) {
                val a = PI.toFloat() + i * PI.toFloat() / 6f
                part(oval(cos(a) * HR * 0.95f, -HR * 0.15f + sin(a) * HR * 0.85f, HR * 0.26f, HR * 0.24f), p.hair, ow = 1.1f, gloss = 0.35f)
            }
            fringe(r, HR, p.hair, 5, 0.45f, 8f)
            for (side in intArrayOf(-1, 1)) part(oval(side * HR * 0.98f, HR * 0.35f, HR * 0.22f, HR * 0.3f), p.hair, ow = 1.1f, gloss = 0.3f)
            // The halo, glowing and bobbing.
            val hy = -HR * 1.45f + sin(r.t * 2.4f) * 2f
            glow(0f, hy, 26f + 14f * r.sig, p.glow, 0.55f + 0.3f * r.sig)
            HeroArt.ring(0f, hy, HR * 0.72f, HR * 0.2f, HeroArt.tone(p.accent).ink, 5f)
            HeroArt.ring(0f, hy, HR * 0.72f, HR * 0.2f, mix(p.accent, WHITE, 0.35f), 3f)
        }
        HeroArt.arm(r, false, p.main, p.skin, w = 10f, hand = false)
        held(r, gear) {
            // A small golden harp.
            val x = r.handRx + 4f; val y = r.handRy - 8f
            val frame = path().apply { moveTo(x - 8f, y + 10f); cubicTo(x - 12f, y - 6f, x - 2f, y - 20f, x + 8f, y - 18f); quadTo(x + 2f, y - 10f, x + 6f, y + 10f) }
            ink(frame, HeroArt.tone(p.accent).ink, 4.4f); ink(frame, p.accent, 2.6f)
            inkLine(x - 8f, y + 10f, x + 6f, y + 10f, p.accent, 2.6f)
            for (j in 0 until 4) inkLine(x - 5f + j * 3f, y + 9f, x - 5f + j * 3f, y - 10f + j * 2f, alpha(WHITE, 0.85f), 0.8f)
            if (r.cast > 0f || r.sig > 0f) for (j in 0 until 3) {
                val ph = (r.t * 1.2f + j / 3f) % 1f
                val note = path().apply { val nx = x + 10f + ph * 16f; val ny = y - 10f - ph * 20f; moveTo(nx, ny); lineTo(nx, ny - 7f); lineTo(nx + 4f, ny - 5f) }
                ink(note, alpha(p.glow, 1f - ph), 1.4f)
                dot(x + 8.5f + ph * 16f, y - 10f - ph * 20f, 2f, alpha(p.glow, 1f - ph))
            }
        }
        hand(r, false, p.skin)
        // Feathers drift down.
        for (i in 0 until 3) {
            val ph = (r.t * 0.3f + i / 3f) % 1f
            val fx = (if (i % 2 == 0) -1f else 1f) * (40f + 10f * sin(i * 2.4f + r.t)) + sin(ph * 12f) * 6f
            c.save(); c.rotate(sin(ph * 10f) * 40f, fx, ph * 120f - 40f)
            part(oval(fx, ph * 120f - 40f, 2.5f, 6f), alpha(WHITE, 1f), ow = 0.6f, gloss = 0f, rim = 0f)
            c.restore()
        }
    }

    /** A feathered wing on [side]: rows of rounded feathers. */
    fun featherWing(side: Int, spread: Float, color: Int, edge: Int, size: Float = 1f) {
        c.save()
        c.translate(side * 6f, -4f)
        c.rotate(side * (-8f - spread * 30f))
        c.scale(side * size, size)
        val rows = intArrayOf(7, 6, 4)
        for ((ri, n) in rows.withIndex()) {
            for (i in n - 1 downTo 0) {
                val u = i / (n - 1f)
                val bx = 6f + u * (40f - ri * 8f)
                val by = -18f - sin(u * PI.toFloat() * 0.9f) * (16f - ri * 4f) + ri * 9f
                val len = 24f + u * 18f - ri * 6f
                val a = 1.15f + u * 0.25f
                part(lock(bx, by, bx + cos(a) * len * 0.35f + 4f, by + sin(a) * len, 15f - ri * 2f, -5f),
                    if (ri == 0) color else mix(color, edge, 0.12f * ri), ow = 1f, gloss = 0.15f, rim = 0.5f)
            }
        }
        c.restore()
    }

    // ---------------------------------------------------------------- 18. the storm shaman

    fun shaman(r: Rig, gear: Gear) {
        val p = r.pal
        // A cloak of grey cloud-fur behind.
        val sw = r.swing(0.35f) * 4f
        val cloak = path().apply {
            moveTo(-16f, -10f); cubicTo(-34f, 10f, -34f + sw, 50f, -30f + sw, 66f)
            for (i in 0 until 6) { val x0 = -30f + sw + i * 10f; quadTo(x0 + 5f, 74f, x0 + 10f, 66f) }
            cubicTo(34f + sw, 50f, 34f, 10f, 16f, -10f); close()
        }
        part(cloak, 0xFF6A7488.toInt(), gloss = 0.15f)
        HeroArt.legs(r, mix(p.main, BLACK, 0.3f), 0xFF5A3A24.toInt(), 2f)
        HeroArt.arm(r, true, p.main, p.skin, w = 10f, cuff = p.accent, hand = false)
        HeroBodies.robe(r, p.main, 22f, 58f)
        // Zigzag lightning trim and a bead necklace.
        val zz = path().apply { moveTo(-21f, 50f); for (i in 0 until 7) lineTo(-21f + i * 7f, if (i % 2 == 0) 44f else 50f) }
        ink(zz, p.accent, 2.4f)
        for (i in 0 until 3) {
            val a = 0.95f + i * 0.6f
            part(oval(cos(a) * 11f, -4f + sin(a) * 9f, 3f, 3.6f), 0xFF8A8478.toInt(), ow = 0.8f, gloss = 0.4f)
            HeroBodies.runeMark(cos(a) * 11f, -4f + sin(a) * 9f, 2f, p.glow, 0.9f)
        }
        HeroBodies.belt(30f, 18f, 0xFF5A3A24.toInt(), p.accent)
        hand(r, true, p.skin)
        head(r) {
            // The back of a hood of grey cloud-fur.
            val fur = 0xFF8A94A8.toInt()
            part(oval(0f, -HR * 0.1f, HR * 1.35f, HR * 1.3f), mix(fur, BLACK, 0.15f), gloss = 0.1f)
            headBase(HR, p.skin, ears = false)
            hairCap(HR, p.hair, 0.1f, -0.5f)
            face(r, 0f, 3f, HR, brow = p.hair)
            // A lightning bolt painted on one cheek.
            val bx = HR * 0.62f
            val bolt = path().apply { moveTo(bx - 1f, HR * 0.12f); lineTo(bx + 3f, HR * 0.3f); lineTo(bx - 0.5f, HR * 0.34f); lineTo(bx + 3.5f, HR * 0.58f) }
            ink(bolt, p.glow, 2f)
            // Wind-blown hair streaming out of the hood.
            for (i in 0 until 5) {
                val ws = r.swing(0.2f + i * 0.07f, 3f) * 3f
                part(lock(-HR * 0.7f + i * HR * 0.3f, -HR * 0.7f, -HR * 1.05f + i * HR * 0.22f - 6f + ws, -HR * 0.42f + (i % 2) * 3f, 8f, -5f), p.hair, ow = 1.1f, gloss = 0f)
            }
            // The hood's fluffy cloud rim around the face.
            for (i in 0 until 11) {
                val a = PI.toFloat() * (0.92f + i * 0.116f)
                val puff = 1f + 0.08f * sin(r.t * 2f + i)
                part(oval(cos(a) * HR * 1.08f, -HR * 0.08f + sin(a) * HR * 1.08f, HR * 0.3f * puff, HR * 0.26f * puff), if (i % 2 == 0) fur else mix(fur, WHITE, 0.25f), ow = 1.1f, gloss = 0.3f)
            }
            // A little lightning-bolt pin on the hood.
            val pin = path().apply { moveTo(HR * 0.1f, -HR * 1.25f); lineTo(-HR * 0.15f, -HR * 0.95f); lineTo(HR * 0.05f, -HR * 0.95f); lineTo(-HR * 0.12f, -HR * 0.68f); lineTo(HR * 0.22f, -HR * 1.02f); lineTo(HR * 0.02f, -HR * 1.02f); close() }
            part(pin, p.accent, ow = 1f, gloss = 0.5f)
            glow(0f, -HR * 0.95f, 10f, p.glow, 0.4f + 0.3f * r.sig)
        }
        HeroArt.arm(r, false, p.main, p.skin, w = 10f, cuff = p.accent, hand = false)
        held(r, gear) {
            // A gnarled staff with a ring and rattling charms.
            val x = r.handRx; val y = r.handRy
            part(limb(x, y + 34f, x + 3f, y - 48f, 4.6f, 4f, 3f), 0xFF6A4A2A.toInt(), ow = 1.2f, gloss = 0.1f)
            HeroArt.ring(x + 3f, y - 56f, 9f, 9f, HeroArt.tone(p.accent).ink, 4.6f)
            HeroArt.ring(x + 3f, y - 56f, 9f, 9f, p.accent, 2.6f)
            glow(x + 3f, y - 56f, 12f + 6f * r.cast, p.glow, 0.5f)
            for (j in 0 until 3) {
                val cs = sin(r.t * 7f + j) * 2f
                inkLine(x + 3f - 6f + j * 6f, y - 48f, x + 3f - 7f + j * 6f + cs, y - 38f, 0xFF3A2418.toInt(), 1f)
                part(oval(x + 3f - 7f + j * 6f + cs, y - 37f, 2.2f, 2.6f), if (j == 1) p.glow else 0xFFF4F0E8.toInt(), ow = 0.7f, gloss = 0.4f)
            }
        }
        hand(r, false, p.skin)
        // A small storm cloud over the head, which zaps the ground in the signature.
        val cx = -18f + sin(r.t * 0.8f) * 4f; val cy = -100f + sin(r.t * 1.3f) * 2f
        cloud(cx, cy, 1f + 0.3f * r.sig, 0xFF8A94A8.toInt())
        for (i in 0 until 4) {
            val ph = (r.t * 1.6f + i / 4f) % 1f
            inkLine(cx - 10f + i * 7f, cy + 8f + ph * 18f, cx - 11f + i * 7f, cy + 12f + ph * 18f, alpha(p.glow, 1f - ph), 1.2f)
        }
        if (r.sig > 0.3f && ((r.t * 12f).toInt() % 3 != 0)) {
            var px = cx; var py = cy + 8f
            for (j in 0 until 6) {
                val nx = cx + sin(j * 2.7f + r.t * 30f) * 10f - j * 3f
                val ny = cy + 8f + (j + 1) * 30f
                inkLine(px, py, nx, ny, alpha(WHITE, r.sig), 2.4f)
                inkLine(px, py, nx, ny, alpha(p.glow, r.sig), 1.2f)
                px = nx; py = ny
            }
            glow(px, py, 26f, p.glow, 0.7f * r.sig)
        }
    }

    fun cloud(x: Float, y: Float, k: Float, color: Int) {
        val pth = path().apply {
            addCircle(x - 10f * k, y + 2f * k, 8f * k, android.graphics.Path.Direction.CW)
            addCircle(x, y - 4f * k, 10f * k, android.graphics.Path.Direction.CW)
            addCircle(x + 11f * k, y + 1f * k, 8f * k, android.graphics.Path.Direction.CW)
            addRoundRect(x - 18f * k, y, x + 19f * k, y + 9f * k, 4f * k, 4f * k, android.graphics.Path.Direction.CW)
        }
        part(pth, color, ow = 1.2f, gloss = 0.3f)
    }

    // ---------------------------------------------------------------- 19. the ancient mummy

    fun mummy(r: Rig, gear: Gear) {
        val p = r.pal
        val wrap = p.main
        // Loose bandage ends that flutter (all unravelling in the signature).
        for (i in 0 until 3) {
            val s2 = r.swing(0.4f + i * 0.15f) * (6f + 10f * r.sig)
            part(lock(-10f + i * 10f, 40f + i * 6f, -26f - i * 6f + s2, 56f + i * 10f + s2 * 0.3f, 6f, 4f), mix(wrap, BLACK, 0.06f), ow = 1f, gloss = 0f)
        }
        HeroArt.legs(r, wrap, mix(wrap, BLACK, 0.15f), 0f)
        for (side in intArrayOf(-1, 1)) {
            val fx = if (side < 0) r.footLx else r.footRx
            for (j in 0 until 3) inkLine(fx - 6f, 62f + j * 6f, fx + 6f, 60f + j * 6f + 2f, HeroArt.tone(wrap).shade, 1.1f)
        }
        HeroArt.arm(r, true, wrap, wrap, w = 9f, hand = false)
        // A wrapped body crossed with bandage lines.
        val body = path().apply {
            moveTo(-14f, -10f); cubicTo(-22f, 6f, -22f, 44f, -17f, 60f); quadTo(0f, 66f, 17f, 60f); cubicTo(22f, 44f, 22f, 6f, 14f, -10f); quadTo(0f, -14f, -14f, -10f); close()
        }
        part(body, wrap, gloss = 0.2f)
        c.save(); c.clipPath(body)
        for (j in 0 until 10) inkLine(-24f, -4f + j * 7f, 24f, -10f + j * 7f + (j % 2) * 5f, HeroArt.tone(wrap).shade, 1.3f)
        c.restore()
        // A broad collar of gold and blue bands.
        for (band in 2 downTo 0) {
            val rr = 18f + band * 6f
            val col = path().apply {
                moveTo(-rr, -8f); quadTo(0f, -8f + rr * 1.1f, rr, -8f)
                lineTo(rr - 5f, -10f); quadTo(0f, -10f + (rr - 5f) * 1.0f, -rr + 5f, -10f); close()
            }
            part(col, if (band % 2 == 0) p.hair else p.accent, ow = 1f, gloss = 0.4f)
        }
        HeroBodies.belt(36f, 16f, p.hair, p.accent)
        hand(r, true, wrap)
        head(r) {
            headBase(HR, wrap, ears = false)
            // Bandage lines over the head, leaving a gap for the eyes.
            val hd = HeroBodies.skull(HR, wrap)
            c.save(); c.clipPath(hd)
            for (j in 0 until 7) {
                val y = -HR * 0.95f + j * HR * 0.3f
                if (j == 3) continue
                inkLine(-HR * 1.1f, y + (j % 2) * 4f, HR * 1.1f, y - 4f + (j % 2) * 6f, HeroArt.tone(wrap).shade, 1.4f)
            }
            // The dark gap the eyes peer from.
            part(round(-HR * 1.05f, -HR * 0.08f, HR * 1.05f, HR * 0.42f, 4f), mix(wrap, 0xFF1A1010.toInt(), 0.8f), ow = 0f, gloss = 0f, rim = 0f)
            c.restore()
            face(r, 0f, -1f, HR, Eyes.GLOW, skin = wrap, mouth = false, blush = false, nose = false, brow = HeroArt.tone(wrap).deep)
            // A diagonal strip half covering one eye.
            part(lock(-HR * 1.0f, -HR * 0.35f, HR * 0.2f, HR * 0.45f, 9f, 2f), mix(wrap, WHITE, 0.08f), ow = 1f, gloss = 0f)
            // A gold circlet with a scarab.
            val circ = path().apply {
                moveTo(-HR * 1.02f, -HR * 0.5f); quadTo(0f, -HR * 0.78f, HR * 1.02f, -HR * 0.5f)
                lineTo(HR * 1.0f, -HR * 0.36f); quadTo(0f, -HR * 0.64f, -HR * 1.0f, -HR * 0.36f); close()
            }
            part(circ, p.hair, ow = 1.1f, gloss = 0.5f)
            part(oval(0f, -HR * 0.62f, 5f, 4f), p.accent, ow = 1f, gloss = 0.6f)
            for (side in intArrayOf(-1, 1)) part(lock(side * 3f, -HR * 0.64f, side * 10f, -HR * 0.8f, 4f, 0f), p.accent, ow = 0.8f, gloss = 0.3f)
        }
        HeroArt.arm(r, false, wrap, wrap, w = 9f, hand = false)
        held(r, gear) {
            // A crook staff with a scarab.
            val x = r.handRx; val y = r.handRy
            part(limb(x, y + 30f, x + 1f, y - 44f, 4f, 3.6f, 0f), p.hair, ow = 1.1f, gloss = 0.4f)
            for (j in 0 until 5) inkLine(x - 2f, y + 22f - j * 14f, x + 3f, y + 22f - j * 14f, p.accent, 2.2f)
            val crook = path().apply { moveTo(x + 1f, y - 44f); cubicTo(x + 1f, y - 60f, x + 16f, y - 60f, x + 15f, y - 48f) }
            ink(crook, HeroArt.tone(p.hair).ink, 6f); ink(crook, p.hair, 3.6f)
            glow(x + 8f, y - 54f, 12f + 6f * r.cast, p.glow, 0.45f)
        }
        hand(r, false, wrap)
        // Sand swirls around the feet.
        for (i in 0 until 10) {
            val a = r.t * (1.2f + 2f * r.sig) + i * 0.628f
            val rr = 30f + (i % 3) * 6f
            dot(cos(a) * rr, 80f + sin(a) * 5f - (if (r.sig > 0f) r.sig * (i % 4) * 10f else 0f), 1.4f, alpha(mix(p.glow, 0xFFE8C880.toInt(), 0.5f), 0.7f))
        }
    }

    // ---------------------------------------------------------------- 20. the void lord

    fun voidLord(r: Rig, gear: Gear) {
        val p = r.pal
        // A tattered cloak, the night sky inside it.
        val sw = r.swing(0.35f) * 5f
        val open = 0.2f * r.sig
        val cloak = path().apply {
            moveTo(-14f, -16f)
            cubicTo(-30f - open * 40f, 0f, -34f - open * 40f + sw * 0.5f, 40f, -30f - open * 30f + sw, 70f)
            for (i in 0 until 6) {
                val x0 = -30f - open * 30f + sw + i * (60f + open * 60f) / 6f
                quadTo(x0 + 5f, 84f + (i % 2) * 8f + sin(r.t * 3f + i) * 3f, x0 + (60f + open * 60f) / 6f, 70f)
            }
            cubicTo(34f + open * 40f + sw * 0.5f, 40f, 30f + open * 40f, 0f, 14f, -16f)
            quadTo(0f, -22f, -14f, -16f)
            close()
        }
        part(cloak, p.main, gloss = 0.1f, rim = 1f)
        c.save(); c.clipPath(cloak)
        // Stars and a swirl of galaxy dust in the dark.
        glow(0f, 30f, 40f + 30f * r.sig, p.accent, 0.25f + 0.3f * r.sig)
        for (i in 0 until 14) {
            val x = ((i * 53) % 56) - 28f
            val y = ((i * 37) % 80) - 6f
            val tw = 0.5f + 0.5f * sin(r.t * 3f + i * 1.3f)
            dot(x + sw * 0.3f, y, 0.9f + (i % 3) * 0.4f, alpha(if (i % 4 == 0) p.glow else WHITE, tw))
        }
        if (r.sig > 0f) for (i in 0 until 18) {
            val a = i * 0.7f + r.t * 2f
            val d = i * 1.6f
            dot(cos(a) * d, 30f + sin(a) * d * 0.6f, 1.2f, alpha(mix(p.glow, WHITE, 0.4f), r.sig))
        }
        c.restore()
        // An inner rim of the cloak.
        val edge = path().apply { moveTo(-14f, -16f); quadTo(0f, -22f, 14f, -16f) }
        ink(edge, p.accent, 2f)
        // Floating gauntlets (no arms).
        for (left in booleanArrayOf(true, false)) {
            val hx = if (left) r.handLx else r.handRx; val hy = if (left) r.handLy else r.handRy
            glow(hx, hy, 14f, p.glow, 0.35f + 0.4f * r.cast)
            val g = path().apply {
                moveTo(hx - 6f, hy - 8f); lineTo(hx + 6f, hy - 8f); lineTo(hx + 7f, hy + 3f)
                lineTo(hx + 4f, hy + 9f); lineTo(hx, hy + 6f); lineTo(hx - 4f, hy + 9f); lineTo(hx - 7f, hy + 3f); close()
            }
            part(g, mix(p.hair, BLACK, 0.2f), ow = 1.2f, gloss = 0.5f)
            part(round(hx - 7f, hy - 12f, hx + 7f, hy - 7f, 2f), p.accent, ow = 1f, gloss = 0.5f)
        }
        head(r) {
            // A deep hood with only two eyes of light inside.
            val hood = path().apply {
                moveTo(0f, -HR * 1.45f)
                cubicTo(HR * 0.5f, -HR * 1.2f, HR * 1.25f, -HR * 0.8f, HR * 1.2f, HR * 0.2f)
                cubicTo(HR * 1.15f, HR * 0.8f, HR * 0.8f, HR * 1.1f, HR * 0.6f, HR * 1.1f)
                lineTo(-HR * 0.6f, HR * 1.1f)
                cubicTo(-HR * 0.8f, HR * 1.1f, -HR * 1.15f, HR * 0.8f, -HR * 1.2f, HR * 0.2f)
                cubicTo(-HR * 1.25f, -HR * 0.8f, -HR * 0.5f, -HR * 1.2f, 0f, -HR * 1.45f)
                close()
            }
            part(hood, mix(p.main, p.hair, 0.4f), gloss = 0.15f, rim = 1f)
            val dark = path().apply {
                moveTo(0f, -HR * 0.75f)
                cubicTo(HR * 0.7f, -HR * 0.75f, HR * 0.85f, 0f, HR * 0.75f, HR * 0.55f)
                quadTo(0f, HR * 0.95f, -HR * 0.75f, HR * 0.55f)
                cubicTo(-HR * 0.85f, 0f, -HR * 0.7f, -HR * 0.75f, 0f, -HR * 0.75f)
                close()
            }
            part(dark, 0xFF06040C.toInt(), ow = 0f, gloss = 0f, rim = 0f)
            for (side in intArrayOf(-1, 1)) {
                val ex = side * HR * 0.34f; val ey = HR * 0.05f
                val h = when {
                    r.blink > 0.5f -> 0.8f
                    r.mood == Mood.JOY -> 2f
                    r.mood == Mood.OUCH -> 1.5f
                    else -> 4.5f
                }
                glow(ex, ey, 12f, p.eye, 0.7f)
                val e = path().apply {
                    moveTo(ex - 6f, ey); quadTo(ex, ey - h - (if (r.mood == Mood.FOCUS) 0f else 1f), ex + 6f, ey + (if (side < 0) -1.5f else 1.5f))
                    quadTo(ex, ey + h * 0.6f, ex - 6f, ey); close()
                }
                part(e, mix(p.eye, WHITE, 0.45f), ow = 0f, gloss = 0f, rim = 0f)
            }
        }
        // A crown of floating shards orbiting the head (faster in the signature).
        for (i in 0 until 6) {
            val a = r.t * (0.8f + 2.5f * r.sig) + i * 1.047f
            val x = r.hx + cos(a) * HR * 1.2f
            val y = r.hy - HR * 1.15f + sin(a) * HR * 0.3f
            run {
                val sh = path().apply { moveTo(x, y - 8f); lineTo(x + 3f, y); lineTo(x, y + 4f); lineTo(x - 3f, y); close() }
                part(sh, p.accent, ow = 0.9f, gloss = 0.5f)
                glow(x, y, 7f, p.glow, 0.5f)
            }
        }
        // A small black hole hovering by the right hand.
        if (!r.dropped) {
            val bx = r.handRx + 6f; val by = r.handRy - 22f + sin(r.t * 2f) * 3f
            glow(bx, by, 22f + 8f * r.cast, p.glow, 0.5f)
            for (i in 0 until 3) HeroArt.ring(bx, by, 9f + i * 3f, (9f + i * 3f) * 0.4f, alpha(mix(p.glow, WHITE, 0.3f), 0.6f - i * 0.15f), 1.3f)
            dot(bx, by, 6.5f + 2f * r.cast, 0xFF000000.toInt())
        }
    }
}
