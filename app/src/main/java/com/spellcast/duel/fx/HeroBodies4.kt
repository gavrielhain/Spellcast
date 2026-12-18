package com.spellcast.duel.fx

import com.spellcast.duel.fx.HeroArt.Eyes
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
import com.spellcast.duel.fx.HeroBodies.fringe
import com.spellcast.duel.fx.HeroBodies.hairCap
import com.spellcast.duel.fx.HeroBodies.hand
import com.spellcast.duel.fx.HeroBodies.head
import com.spellcast.duel.fx.HeroBodies.headBase
import com.spellcast.duel.fx.HeroBodies.held
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.SpellColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The heroes from the mega bosses and events: the clock warden, crystal princess, dream weaver, lantern spirit. */
internal object HeroBodies4 {

    // ---------------------------------------------------------------- 22. the clock warden

    fun clockWarden(r: Rig, gear: Gear) {
        val p = r.pal
        val brass = p.main
        // A big gear behind, turning; it spins backwards in the signature.
        val spin = r.t * 0.4f - r.sig * r.sigT * 14f
        HeroArt.gear(-10f, -2f, 34f, spin, mix(brass, BLACK, 0.15f))
        HeroArt.gear(24f, -26f, 16f, -spin * 2.1f, mix(brass, WHITE, 0.1f))
        HeroArt.legs(r, mix(p.accent, BLACK, 0.2f), 0xFF2A1A12.toInt(), 3f)
        HeroArt.arm(r, true, p.accent, p.skin, w = 10f, cuff = brass, hand = false)
        // A long waistcoat-coat with tails.
        val sw = r.swing(0.3f) * 3f
        val coat = path().apply {
            moveTo(-15f, -10f); cubicTo(-24f, 12f, -24f, 44f, -22f + sw, 64f); lineTo(-4f, 58f); lineTo(4f, 58f); lineTo(22f + sw, 64f)
            cubicTo(24f, 44f, 24f, 12f, 15f, -10f); quadTo(0f, -14f, -15f, -10f); close()
        }
        part(coat, p.accent, gloss = 0.2f)
        part(round(-12f, -8f, 12f, 40f, 5f), mix(brass, WHITE, 0.05f), ow = 1.2f, gloss = 0.4f)
        // The clock face on the chest; its hands keep time (and race in the signature).
        val cx = 0f; val cy = 14f
        part(oval(cx, cy, 11f, 11f), brass, ow = 1.3f, gloss = 0.5f)
        part(oval(cx, cy, 8.6f, 8.6f), 0xFFF8F0DC.toInt(), ow = 0.8f, gloss = 0.3f, rim = 0f)
        for (i in 0 until 12) {
            val a = i * PI.toFloat() / 6f
            dot(cx + cos(a) * 7f, cy + sin(a) * 7f, if (i % 3 == 0) 1.1f else 0.6f, 0xFF3A2A1A.toInt())
        }
        val hourA = r.t * 0.2f - r.sig * r.sigT * 20f
        val minA = r.t * 2.4f - r.sig * r.sigT * 60f
        inkLine(cx, cy, cx + cos(hourA) * 4.2f, cy + sin(hourA) * 4.2f, 0xFF2A1A12.toInt(), 1.6f)
        inkLine(cx, cy, cx + cos(minA) * 6.5f, cy + sin(minA) * 6.5f, 0xFF2A1A12.toInt(), 1.1f)
        dot(cx, cy, 1.3f, brass)
        glow(cx, cy, 16f, p.glow, 0.2f + 0.4f * r.sig)
        for (j in 0 until 3) part(oval(0f, 30f + j * 5f, 1.6f, 1.6f), brass, ow = 0.6f, gloss = 0.5f)
        HeroBodies.belt(40f, 17f, 0xFF3A2418.toInt(), brass)
        hand(r, true, p.skin)
        head(r) {
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.15f, -0.55f)
            face(r, 0f, 3f, HR, brow = mix(p.hair, BLACK, 0.25f))
            // A curly white moustache.
            for (side in intArrayOf(-1, 1)) {
                val m = path().apply {
                    moveTo(0f, HR * 0.45f)
                    cubicTo(side * HR * 0.25f, HR * 0.32f, side * HR * 0.6f, HR * 0.5f, side * HR * 0.62f, HR * 0.35f)
                    quadTo(side * HR * 0.72f, HR * 0.25f, side * HR * 0.62f, HR * 0.22f)
                    quadTo(side * HR * 0.5f, HR * 0.65f, 0f, HR * 0.56f)
                    close()
                }
                part(m, p.hair, ow = 1f, gloss = 0.3f)
            }
            fringe(r, HR, p.hair, 4, 0.3f, 6f)
            // Brass goggles on the brow, the lenses glinting.
            part(HeroArt.round(-HR * 1.05f, -HR * 0.62f, HR * 1.05f, -HR * 0.44f, 3f), 0xFF5A3A24.toInt(), ow = 1f, gloss = 0.2f)
            for (side in intArrayOf(-1, 1)) {
                part(oval(side * HR * 0.38f, -HR * 0.62f, 8.5f, 7.5f), brass, ow = 1.2f, gloss = 0.5f)
                part(oval(side * HR * 0.38f, -HR * 0.62f, 5.6f, 4.8f), mix(p.glow, 0xFF1A3A3A.toInt(), 0.5f), ow = 0.8f, gloss = 0.7f)
                glow(side * HR * 0.38f, -HR * 0.62f, 8f, p.glow, 0.25f + 0.2f * sin(r.t * 2f + side))
            }
            // A small top hat with a gear on the band.
            part(round(-HR * 0.75f, -HR * 0.98f, HR * 0.75f, -HR * 0.86f, 2f), 0xFF2A2028.toInt(), ow = 1.2f, gloss = 0.2f)
            part(round(-HR * 0.5f, -HR * 1.6f, HR * 0.5f, -HR * 0.92f, 3f), 0xFF2A2028.toInt(), gloss = 0.3f)
            part(round(-HR * 0.5f, -HR * 1.12f, HR * 0.5f, -HR * 0.98f, 1f), brass, ow = 1f, gloss = 0.4f)
            HeroArt.gear(HR * 0.3f, -HR * 1.05f, 5f, r.t * 2f, mix(brass, WHITE, 0.15f))
        }
        HeroArt.arm(r, false, p.accent, p.skin, w = 10f, cuff = brass, hand = false)
        held(r, gear) {
            // A giant wind-up key.
            val x = r.handRx; val y = r.handRy
            c.save(); c.rotate(-10f + r.cast * -20f, x, y)
            part(limb(x, y + 16f, x, y - 36f, 4f, 4f, 0f), brass, ow = 1.1f, gloss = 0.5f)
            for (side in intArrayOf(-1, 1)) part(oval(x + side * 7f, y - 42f, 7.5f, 6f), brass, ow = 1.2f, gloss = 0.5f)
            for (side in intArrayOf(-1, 1)) part(oval(x + side * 7f, y - 42f, 3f, 2.4f), p.accent, ow = 0.6f, gloss = 0f, rim = 0f)
            part(round(x - 5f, y + 12f, x + 5f, y + 20f, 1.5f), brass, ow = 1f, gloss = 0.5f)
            c.restore()
            glow(x, y - 40f, 12f + 6f * r.cast, p.glow, 0.4f)
        }
        hand(r, false, p.skin)
        // Signature: rings of clock marks expand outward.
        if (r.sig > 0f) for (k in 0 until 2) {
            val ph = (r.sigT + k * 0.5f) % 1f
            val rr = 20f + ph * 60f
            for (i in 0 until 12) {
                val a = i * PI.toFloat() / 6f + r.t
                inkLine(cos(a) * rr, 14f + sin(a) * rr * 0.8f, cos(a) * (rr + 5f), 14f + sin(a) * (rr + 5f) * 0.8f, alpha(p.glow, (1f - ph) * r.sig), 1.6f)
            }
        }
    }

    // ---------------------------------------------------------------- 23. the crystal princess

    fun crystalPrincess(r: Rig, gear: Gear) {
        val p = r.pal
        // Long wavy hair behind.
        head(r) {
            for (i in 0 until 6) {
                val x = -HR * 0.9f + i * HR * 0.36f
                part(lock(x, 0f, x * 1.2f + r.swing(0.3f + i * 0.06f) * 4f, HR * 2.2f, HR * 0.55f, if (i % 2 == 0) 7f else -7f), mix(p.hair, BLACK, 0.08f), ow = 1.2f, gloss = 0f)
            }
        }
        // Floating crystal shards orbit behind.
        shards(r, front = false)
        HeroArt.arm(r, true, mix(p.main, WHITE, 0.3f), p.skin, w = 8f, hand = false)
        // A faceted crystal gown: a bell of flat facets with sharp highlights.
        val sw = r.swing(0.25f) * 2f
        val g = path().apply {
            moveTo(-11f, -8f); lineTo(-16f, 22f); lineTo(-30f + sw, 72f); lineTo(-14f + sw, 80f); lineTo(0f + sw, 76f); lineTo(14f + sw, 80f)
            lineTo(30f + sw, 72f); lineTo(16f, 22f); lineTo(11f, -8f); quadTo(0f, -12f, -11f, -8f); close()
        }
        part(g, p.main, gloss = 0.25f)
        c.save(); c.clipPath(g)
        val facets = floatArrayOf(-30f, 22f, -8f, 78f, -16f, 22f, 6f, 78f, 0f, 22f, 22f, 78f, 16f, 22f, 34f, 70f)
        for (i in 0 until 4) {
            val f = path().apply {
                moveTo(facets[i * 4] + sw, facets[i * 4 + 3]); lineTo(facets[i * 4 + 2] * 0.5f, facets[i * 4 + 1]); lineTo(facets[i * 4 + 2] + sw, facets[i * 4 + 3])
                close()
            }
            HeroArt.flat(f, alpha(if (i % 2 == 0) WHITE else HeroArt.tone(p.main).shade, if (i % 2 == 0) 0.22f else 0.35f))
            ink(f, alpha(mix(p.main, WHITE, 0.6f), 0.7f), 0.8f)
        }
        c.restore()
        // A gem bodice.
        val v = path().apply { moveTo(-11f, -6f); lineTo(0f, 22f); lineTo(11f, -6f); close() }
        part(v, mix(p.main, WHITE, 0.25f), ow = 1f, gloss = 0.5f)
        gem(0f, 4f, 4.5f, p.glow)
        hand(r, true, p.skin)
        head(r) {
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.3f, -0.5f)
            face(r, 0f, 3f, HR, lashes = true)
            fringe(r, HR, p.hair, 6, 0.5f, 7f)
            // A tiara of crystal spires.
            for (i in -2..2) {
                val hgt = 10f + (2 - kotlin.math.abs(i)) * 6f
                val x = i * 7f
                val spire = path().apply { moveTo(x - 3.5f, -HR * 0.74f); lineTo(x, -HR * 0.74f - hgt); lineTo(x + 3.5f, -HR * 0.74f); close() }
                part(spire, mix(p.accent, p.main, 0.25f), ow = 1f, gloss = 0.6f)
            }
            part(HeroArt.round(-HR * 0.7f, -HR * 0.8f, HR * 0.7f, -HR * 0.68f, 2f), p.accent, ow = 1f, gloss = 0.5f)
            gem(0f, -HR * 1.12f, 3.6f, p.glow)
            // Crystal clips in the hair.
            for (side in intArrayOf(-1, 1)) gem(side * HR * 0.85f, -HR * 0.25f, 3f, p.glow)
        }
        HeroArt.arm(r, false, mix(p.main, WHITE, 0.3f), p.skin, w = 8f, hand = false)
        held(r, gear) {
            // A prism wand.
            val x = r.handRx; val y = r.handRy
            part(limb(x, y + 10f, x + 2f, y - 32f, 3f, 2.6f, 0f), 0xFFE8ECF8.toInt(), ow = 1f, gloss = 0.5f)
            val pr = path().apply { moveTo(x + 2f, y - 50f); lineTo(x + 10f, y - 34f); lineTo(x - 6f, y - 34f); close() }
            part(pr, mix(p.accent, p.main, 0.2f), ow = 1.1f, gloss = 0.7f)
            glow(x + 2f, y - 40f, 14f + 6f * r.cast, p.glow, 0.5f)
        }
        hand(r, false, p.skin)
        shards(r, front = true)
        // Signature: the prism throws a fan of rainbow light.
        if (r.sig > 0f) for (i in 0 until 6) {
            val a = -2.2f + i * 0.18f
            val x0 = r.handRx + 2f; val y0 = r.handRy - 40f
            val len = 70f * r.sig
            inkLine(x0, y0, x0 + cos(a) * len, y0 + sin(a) * len, alpha(SpellColors.hsv(i * 55f, 0.7f, 1f), 0.6f * r.sig), 3f)
        }
    }

    private fun shards(r: Rig, front: Boolean) {
        val p = r.pal
        for (i in 0 until 5) {
            val a = r.t * (0.7f + r.sig * 1.5f) + i * 1.2566f
            if ((sin(a) > 0f) != front) continue
            val x = cos(a) * 46f; val y = 10f + sin(a) * 12f + sin(r.t * 2f + i) * 6f
            c.save(); c.rotate(a * 40f, x, y)
            val s = path().apply { moveTo(x, y - 8f); lineTo(x + 4f, y); lineTo(x, y + 6f); lineTo(x - 4f, y); close() }
            part(s, mix(p.main, WHITE, 0.35f), ow = 1f, gloss = 0.6f)
            c.restore()
            glow(x, y, 8f, p.glow, 0.4f)
        }
    }

    /** A cut gem with a sparkle. */
    fun gem(x: Float, y: Float, s: Float, color: Int) {
        val g = path().apply { moveTo(x, y - s); lineTo(x + s * 0.85f, y - s * 0.2f); lineTo(x, y + s); lineTo(x - s * 0.85f, y - s * 0.2f); close() }
        part(g, color, ow = 0.9f, gloss = 0.7f)
        inkLine(x - s * 0.85f, y - s * 0.2f, x + s * 0.85f, y - s * 0.2f, alpha(WHITE, 0.6f), 0.7f)
        glow(x, y, s * 2.4f, color, 0.4f)
    }

    // ---------------------------------------------------------------- 24. the dream weaver

    fun dreamWeaver(r: Rig, gear: Gear) {
        val p = r.pal
        // A little cloud cushion it floats on.
        HeroBodies3.cloud(0f, 70f + sin(r.t * 2f) * 2f, 1.5f, mix(p.accent, WHITE, 0.5f))
        HeroArt.arm(r, true, p.main, p.skin, w = 10f, cuff = p.accent, hand = false)
        // A soft pajama robe with moons and stars.
        HeroBodies.robe(r, p.main, 22f, 62f)
        HeroBodies.hemTrim(r, p.accent, 22f, 62f)
        for (i in 0 until 3) HeroBodies2.crescent(-12f + i * 11f, 22f + (i % 2) * 16f, 3.4f, p.accent, 0.9f)
        for (i in 0 until 4) star(-15f + i * 10f, 32f + (i % 2) * 14f + 8f, 1.8f, mix(p.accent, WHITE, 0.4f), 0.9f)
        hand(r, true, p.skin)
        // Sleepy: eyes shut at rest, open when it casts or is hit.
        val awake = r.pose == WizardPose.CAST || r.pose == WizardPose.HIT
        head(r) {
            // The long nightcap's tail falls behind and sways.
            val tsw = r.swing(0.4f) * 6f
            val tail = path().apply {
                moveTo(-HR * 0.6f, -HR * 0.85f)
                cubicTo(-HR * 1.4f, -HR * 1.3f, -HR * 2.0f + tsw, -HR * 0.5f, -HR * 1.8f + tsw, HR * 0.6f)
                lineTo(-HR * 1.5f + tsw, HR * 0.55f)
                cubicTo(-HR * 1.6f, -HR * 0.3f, -HR * 1.1f, -HR * 0.7f, -HR * 0.2f, -HR * 0.6f)
                close()
            }
            part(tail, mix(p.main, WHITE, 0.15f), gloss = 0.2f)
            part(oval(-HR * 1.66f + tsw, HR * 0.72f, 6f, 6f), WHITE, ow = 1.1f, gloss = 0.3f)
            headBase(HR, p.skin)
            hairCap(HR, p.hair, 0.3f, -0.4f)
            face(r, 0f, 3f, HR, if (awake) Eyes.ROUND else Eyes.CLOSED_HAPPY, lashes = true)
            fringe(r, HR, p.hair, 5, 0.5f, 8f)
            // The cap itself with a fluffy band.
            val cap = path().apply { moveTo(-HR * 1.02f, -HR * 0.45f); cubicTo(-HR * 0.9f, -HR * 1.3f, HR * 0.6f, -HR * 1.35f, HR * 1.02f, -HR * 0.45f); quadTo(0f, -HR * 0.7f, -HR * 1.02f, -HR * 0.45f); close() }
            part(cap, mix(p.main, WHITE, 0.15f), gloss = 0.3f)
            for (i in 0 until 9) {
                val x = -HR * 1.0f + i * HR * 0.25f
                part(oval(x, -HR * 0.5f - kotlin.math.abs(x) * -0.0f - (1f - (x / HR) * (x / HR)) * HR * 0.12f, 5f, 4.5f), WHITE, ow = 0.9f, gloss = 0.3f, rim = 0.3f)
            }
            for (i in 0 until 3) star(-HR * 0.4f + i * HR * 0.4f, -HR * 0.95f, 2.6f, p.accent, 0.95f)
        }
        HeroArt.arm(r, false, p.main, p.skin, w = 10f, cuff = p.accent, hand = false)
        if (!r.dropped) {
            // A spindle trailing a glowing thread that loops around.
            val x = r.handRx; val y = r.handRy
            part(limb(x, y + 8f, x + 1f, y - 24f, 3f, 2.6f, 0f), 0xFFC8A070.toInt(), ow = 1f, gloss = 0.3f)
            part(oval(x + 0.5f, y - 10f, 6f, 8f), p.accent, ow = 1.1f, gloss = 0.4f)
            val th = path().apply {
                moveTo(x + 4f, y - 12f)
                for (i in 1..10) {
                    val a = r.t * 1.5f + i * 0.8f
                    lineTo(x + 4f - i * 5f + cos(a) * 6f, y - 12f + sin(a * 1.3f) * 10f - i * 2f)
                }
            }
            ink(th, alpha(p.glow, 0.8f), 1.4f)
            glow(x, y - 12f, 14f + 6f * r.cast, p.glow, 0.45f)
        }
        hand(r, false, p.skin)
        // Z's drift up while it dozes; the signature weaves a starry web.
        if (!awake) for (i in 0 until 3) {
            val ph = (r.t * 0.35f + i / 3f) % 1f
            HeroBodies.zee(r.hx + 26f + ph * 16f, r.hy - 20f - ph * 40f, 3f + ph * 3f, mix(p.accent, WHITE, 0.4f), 1f - ph)
        }
        if (r.sig > 0f) {
            val n = 7
            for (i in 0 until n) {
                val a1 = i * 2f * PI.toFloat() / n + r.t * 0.6f
                val a2 = (i + 3) * 2f * PI.toFloat() / n + r.t * 0.6f
                val rr = 44f * r.sig
                inkLine(cos(a1) * rr, -20f + sin(a1) * rr, cos(a2) * rr, -20f + sin(a2) * rr, alpha(p.glow, 0.7f * r.sig), 1.3f)
                star(cos(a1) * rr, -20f + sin(a1) * rr, 3f, p.glow, r.sig)
            }
        }
    }

    // ---------------------------------------------------------------- 25. the lantern spirit

    fun lantern(r: Rig, gear: Gear) {
        val p = r.pal
        val paper = p.accent
        val bright = 0.75f + 0.15f * sin(r.t * 5f) + 0.25f * r.cast + 0.4f * r.sig
        val wob = sin(r.t * 1.7f) * 4f + r.hit * 10f * sin(r.t * 20f)
        c.save(); c.rotate(wob, 0f, -60f)
        glow(0f, -10f, 70f, paper, 0.3f * bright)
        // The tassel underneath, swinging.
        val ts = r.swing(0.5f) * 6f
        part(round(-4f, 52f, 4f, 58f, 2f), p.main, ow = 1f, gloss = 0.3f)
        for (j in -2..2) inkLine(j * 1.5f, 58f, j * 2.4f + ts, 76f, mix(paper, 0xFFD03A3A.toInt(), 0.6f), 1.6f)
        // Tiny flame arms reaching out.
        for (left in booleanArrayOf(true, false)) {
            val hx = if (left) r.handLx else r.handRx; val hy = if (left) r.handLy else r.handRy
            val sx = if (left) -26f else 26f
            part(limb(sx, 0f, hx, hy, 7f, 5f, if (left) -6f else 6f), mix(paper, 0xFFFFF0A0.toInt(), 0.35f), ow = 1f, gloss = 0f, rim = 0f)
            HeroBodies.foxfire(hx, hy + 2f, 4f, paper, r.t + (if (left) 0f else 1f))
        }
        // The paper lantern: a round body between two dark rims, with ribs.
        val body = path().apply {
            moveTo(-16f, -56f); cubicTo(-38f, -48f, -40f, 40f, -16f, 50f); lineTo(16f, 50f); cubicTo(40f, 40f, 38f, -48f, 16f, -56f); close()
        }
        part(body, mix(paper, 0xFFFFF4D0.toInt(), 0.3f), gloss = 0.2f, rim = 0.4f)
        c.save(); c.clipPath(body)
        glow(0f, 0f, 44f, 0xFFFFF0B0.toInt(), 0.55f * bright)
        for (i in -2..2) {
            val rib = path().apply { moveTo(i * 6f, -56f); cubicTo(i * 15f, -40f, i * 15f, 34f, i * 6f, 50f) }
            ink(rib, alpha(mix(paper, 0xFF8A3A1A.toInt(), 0.5f), 0.5f), 1.2f)
        }
        for (j in 0 until 4) inkLine(-40f, -36f + j * 24f, 40f, -36f + j * 24f, alpha(mix(paper, 0xFF8A3A1A.toInt(), 0.5f), 0.25f), 1f)
        c.restore()
        part(round(-17f, -62f, 17f, -52f, 3f), p.main, gloss = 0.3f)
        part(round(-17f, 46f, 17f, 56f, 3f), p.main, gloss = 0.3f)
        // A flame on top, like hair.
        for (i in 0 until 3) {
            val fs = sin(r.t * 7f + i * 2f) * 2f
            part(lock(-5f + i * 5f, -62f, -4f + i * 4f + fs, -80f - (if (i == 1) 8f else 0f) - 6f * r.sig, 9f, 2f), mix(paper, 0xFFFFF0A0.toInt(), 0.3f + i * 0.1f), ow = 0f, gloss = 0f, rim = 0f)
        }
        glow(0f, -74f, 14f, paper, 0.6f)
        // The face on the paper.
        face(r, 0f, -10f, 24f, Eyes.ROUND, eyeColor = p.eye, skin = mix(paper, 0xFFFFF4D0.toInt(), 0.3f), brow = mix(p.main, BLACK, 0.2f), nose = false, size = 1.15f, spread = 0.5f)
        c.restore()
        // Signature: little sky lanterns float up.
        if (r.sig > 0f) for (i in 0 until 4) {
            val ph = (r.sigT + i / 4f) % 1f
            val x = -40f + i * 26f + sin(ph * 6f + i) * 6f
            val y = 20f - ph * 130f
            glow(x, y, 10f, paper, (1f - ph) * r.sig)
            part(round(x - 4f, y - 5f, x + 4f, y + 5f, 2f), mix(paper, 0xFFFFF4D0.toInt(), 0.4f), ow = 0.8f, gloss = 0.3f)
        }
        // Embers rise.
        for (i in 0 until 3) {
            val ph = (r.t * 0.6f + i / 3f) % 1f
            spark(sin(i * 2.2f + r.t) * 18f, -70f - ph * 40f, 1.8f, paper, (1f - ph) * 0.8f)
        }
    }
}
