package com.spellcast.duel.fx

import android.graphics.Path
import com.spellcast.duel.fx.HeroArt.Eyes
import com.spellcast.duel.fx.HeroArt.Rig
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
import com.spellcast.duel.fx.HeroArt.spark
import com.spellcast.duel.fx.HeroArt.star
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GearSlot
import com.spellcast.duel.game.Hero
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The bodies of the [Hero]s, drawn on [HeroArt]'s rig in local units (the canvas is already moved
 * to the figure's root). Shared pieces first (chibi head, hair, robes, held items), then one
 * function per hero; the others are in HeroBodies2..4.
 */
internal object HeroBodies {
    const val HR = 27f
    val WHITE = 0xFFFFFFFF.toInt()
    val BLACK = 0xFF000000.toInt()

    fun draw(r: Rig, gear: Gear) {
        when (r.hero) {
            Hero.CLASSIC, Hero.YOUNG_MAGE -> youngMage(r, gear, gilded = false)
            Hero.GILDED -> youngMage(r, gear, gilded = true)
            Hero.ELF_SORCERESS -> elf(r, gear)
            Hero.DWARF_RUNESMITH -> dwarf(r, gear)
            Hero.FOX_SPIRIT -> fox(r, gear)
            Hero.DRAGON_KIN -> dragonKin(r, gear)
            Hero.ROYAL_LICH -> lich(r, gear)
            Hero.STAR_FAIRY -> HeroBodies2.fairy(r, gear)
            Hero.RUNE_GOLEM -> HeroBodies2.golem(r, gear)
            Hero.NINJA_MAGE -> HeroBodies2.ninja(r, gear)
            Hero.MOON_WITCH -> HeroBodies2.moonWitch(r, gear)
            Hero.LIGHT_KNIGHT -> HeroBodies2.knight(r, gear)
            Hero.ICE_QUEEN -> HeroBodies2.iceQueen(r, gear)
            Hero.SPELL_PIRATE -> HeroBodies2.pirate(r, gear)
            Hero.WIZARD_CAT -> HeroBodies3.cat(r, gear)
            Hero.ROBO_MAGE -> HeroBodies3.robot(r, gear)
            Hero.RED_IMP -> HeroBodies3.imp(r, gear)
            Hero.ANGEL -> HeroBodies3.angel(r, gear)
            Hero.STORM_SHAMAN -> HeroBodies3.shaman(r, gear)
            Hero.ANCIENT_MUMMY -> HeroBodies3.mummy(r, gear)
            Hero.VOID_LORD -> HeroBodies3.voidLord(r, gear)
            Hero.CLOCK_WARDEN -> HeroBodies4.clockWarden(r, gear)
            Hero.CRYSTAL_PRINCESS -> HeroBodies4.crystalPrincess(r, gear)
            Hero.DREAM_WEAVER -> HeroBodies4.dreamWeaver(r, gear)
            Hero.LANTERN_SPIRIT -> HeroBodies4.lantern(r, gear)
        }
    }

    // ---------------------------------------------------------------- shared pieces

    /** Runs [body] in the head's frame: (0, 0) is the head's center, tilted with it. */
    inline fun head(r: Rig, body: () -> Unit) {
        c.save()
        c.translate(r.hx, r.hy)
        c.rotate(r.tilt)
        body()
        c.restore()
    }

    /** A chibi head: round at the top, soft full cheeks, a small chin. */
    fun skull(hr: Float, skin: Int, squash: Float = 1f): Path = path().apply {
        moveTo(0f, -hr)
        cubicTo(hr * 0.78f, -hr, hr * 1.04f, -hr * 0.52f, hr * 1.02f, hr * 0.02f)
        cubicTo(hr * 1.0f, hr * 0.58f * squash, hr * 0.58f, hr * 0.94f * squash, 0f, hr * 0.96f * squash)
        cubicTo(-hr * 0.58f, hr * 0.94f * squash, -hr * 1.0f, hr * 0.58f * squash, -hr * 1.02f, hr * 0.02f)
        cubicTo(-hr * 1.04f, -hr * 0.52f, -hr * 0.78f, -hr, 0f, -hr)
        close()
    }

    fun headBase(hr: Float, skin: Int, ears: Boolean = true) {
        if (ears) for (side in intArrayOf(-1, 1)) part(oval(side * hr * 0.98f, hr * 0.12f, hr * 0.17f, hr * 0.22f), skin, ow = 1.4f, gloss = 0f)
        part(skull(hr, skin), skin, gloss = 0.22f)
    }

    /** The hair over the top of the head, with its edge along the hairline. */
    fun hairCap(hr: Float, color: Int, low: Float = 0.15f, line: Float = -0.5f) {
        val p = path().apply {
            moveTo(-hr * 1.08f, hr * low)
            cubicTo(-hr * 1.16f, -hr * 1.2f, hr * 1.16f, -hr * 1.2f, hr * 1.08f, hr * low)
            quadTo(hr * 0.62f, hr * (line - 0.02f), 0f, hr * line)
            quadTo(-hr * 0.62f, hr * (line - 0.02f), -hr * 1.08f, hr * low)
            close()
        }
        part(p, color, gloss = 0.3f)
    }

    /** Locks of a fringe hanging from the hairline over the forehead. */
    fun fringe(r: Rig, hr: Float, color: Int, n: Int = 5, len: Float = 0.62f, curl: Float = 5f, from: Float = -1f, to: Float = 1f) {
        for (i in 0 until n) {
            val u = if (n == 1) 0.5f else i / (n - 1f)
            val x = hr * (from + (to - from) * u) * 0.86f
            val rootY = -hr * 0.92f + abs(x) / hr * hr * 0.4f
            val sway = r.swing(0.12f + i * 0.04f) * 1.2f
            val tipY = -hr * 0.2f + hr * len * (0.35f + 0.25f * ((i * 37) % 3) / 2f) - hr * 0.3f
            val dir = if (x < 0f) -1f else 1f
            part(lock(x * 0.8f, rootY, x * 1.05f + dir * 2f + sway, tipY, hr * 0.42f, dir * curl), color, ow = 1.3f, gloss = 0f)
        }
    }

    /** A cowlick sticking up from the crown. */
    fun cowlick(r: Rig, hr: Float, color: Int) {
        val sw = r.swing(0.2f) * 2.5f
        part(lock(hr * 0.05f, -hr * 0.92f, hr * 0.32f + sw, -hr * 1.45f, hr * 0.2f, -6f), color, ow = 1.3f, gloss = 0f)
    }

    /** A cape behind the body, its hem swinging. */
    fun cape(r: Rig, color: Int, lining: Int, len: Float = 66f, width: Float = 30f) {
        val sw = r.swing(0.35f) * 6f
        val p = path().apply {
            moveTo(-12f, -8f)
            cubicTo(-width * 0.9f, 10f, -width - sw * 0.5f, len * 0.7f, -width - 2f + sw, len)
            quadTo(-width * 0.4f + sw, len + 6f, 0f + sw, len + 2f)
            quadTo(width * 0.4f + sw, len + 6f, width + 2f + sw, len)
            cubicTo(width - sw * 0.5f, len * 0.7f, width * 0.9f, 10f, 12f, -8f)
            close()
        }
        part(p, lining, gloss = 0f)
        // The outside shows at the edges.
        val o = path().apply {
            moveTo(-12f, -8f)
            cubicTo(-width * 0.95f, 10f, -width - 3f - sw * 0.5f, len * 0.7f, -width - 3f + sw, len + 1f)
            quadTo(-width + 4f + sw, len * 0.6f, -10f, -4f)
            close()
            moveTo(12f, -8f)
            cubicTo(width * 0.95f, 10f, width + 3f - sw * 0.5f, len * 0.7f, width + 3f + sw, len + 1f)
            quadTo(width - 4f + sw, len * 0.6f, 10f, -4f)
            close()
        }
        part(o, color, ow = 1.2f, gloss = 0.1f)
    }

    /** A robe or tunic from the shoulders, flaring to [hem] wide at y = [bottom]. */
    fun robe(r: Rig, color: Int, hem: Float = 24f, bottom: Float = 62f, top: Float = -10f, shoulders: Float = 14f): Path {
        val sw = r.swing(0.25f) * 2.2f
        val p = path().apply {
            moveTo(-shoulders, top)
            cubicTo(-shoulders - 6f, top + 20f, -hem + 2f, bottom - 18f, -hem + sw, bottom)
            quadTo(-hem * 0.5f + sw, bottom + 4f, sw * 0.5f, bottom + 2f)
            quadTo(hem * 0.5f + sw, bottom + 4f, hem + sw, bottom)
            cubicTo(hem - 2f, bottom - 18f, shoulders + 6f, top + 20f, shoulders, top)
            quadTo(0f, top - 5f, -shoulders, top)
            close()
        }
        part(p, color, gloss = 0.18f)
        return p
    }

    /** A trim band along a robe's hem. */
    fun hemTrim(r: Rig, color: Int, hem: Float, bottom: Float) {
        val sw = r.swing(0.25f) * 2.2f
        val p = path().apply {
            moveTo(-hem + sw, bottom - 1f)
            quadTo(-hem * 0.5f + sw, bottom + 3f, sw * 0.5f, bottom + 1f)
            quadTo(hem * 0.5f + sw, bottom + 3f, hem + sw, bottom - 1f)
            lineTo(hem + sw - 0.5f, bottom + 4f)
            quadTo(hem * 0.5f + sw, bottom + 8f, sw * 0.5f, bottom + 6f)
            quadTo(-hem * 0.5f + sw, bottom + 8f, -hem + sw + 0.5f, bottom + 4f)
            close()
        }
        part(p, color, ow = 1.1f, gloss = 0.35f)
    }

    /** A belt with a buckle. */
    fun belt(y: Float, w: Float, color: Int, buckle: Int) {
        part(HeroArt.round(-w, y - 3f, w, y + 3f, 2.5f), color, ow = 1.2f, gloss = 0.2f)
        part(HeroArt.round(-4f, y - 4f, 4f, y + 4f, 1.5f), buckle, ow = 1f, gloss = 0.5f)
    }

    /**
     * What the right hand holds: the player's staff when this body wears one, else the hero's own
     * item from [own]. A hand that dropped it (defeat) holds nothing.
     */
    inline fun held(r: Rig, gear: Gear, own: () -> Unit) {
        if (r.dropped) return
        if (HeroArt.shows(gear, GearSlot.STAFF)) {
            val k = 0.9f
            GearArt.staff(c, gear.staff, r.handRx - 54f * k, r.handRy - 14f * k, k, r.glow, r.t, r.cast)
        } else own()
    }

    /** The player's hat on this body, if it wears one; true when drawn. */
    fun hat(r: Rig, gear: Gear, hr: Float): Boolean {
        if (!HeroArt.shows(gear, GearSlot.HAT)) return false
        val k = hr / 14f * 0.8f
        GearArt.hat(c, gear.hat, 0f, 26f * k - hr * 0.05f, k, r.pal.main, r.glow, r.t)
        return true
    }

    /** A plain wooden wand with a star (the young mage's own). */
    fun starWand(r: Rig, wood: Int, starC: Int) {
        val x = r.handRx; val y = r.handRy
        val a = if (r.pose == com.spellcast.duel.fx.WizardPose.CAST) -0.9f else -0.55f
        val tx = x + cos(a) * 30f; val ty = y + sin(a) * 30f - 6f
        part(limb(x - 4f, y + 6f, tx, ty, 3.6f, 2.6f, 0f), wood, ow = 1.1f, gloss = 0f)
        val pulse = 1f + 0.15f * sin(r.t * 5f) + r.cast * 0.5f
        star(tx, ty - 2f, 6f * pulse, starC, 1f)
        glow(tx, ty - 2f, 14f * pulse, starC, 0.5f)
    }

    fun hand(r: Rig, left: Boolean, skin: Int) {
        val x = if (left) r.handLx else r.handRx
        val y = if (left) r.handLy else r.handRy
        part(oval(x, y, 5.2f, 5f), skin, ow = 1.3f, gloss = 0.35f, rim = 0.5f)
    }

    /** Soft fabric folds on a robe. */
    fun folds(r: Rig, color: Int, top: Float, bottom: Float, xs: FloatArray) {
        val sw = r.swing(0.25f) * 2f
        for (x in xs) {
            val p = path().apply { moveTo(x * 0.5f, top); quadTo(x * 0.85f + sw * 0.3f, (top + bottom) / 2f, x + sw, bottom) }
            ink(p, HeroArt.alpha(HeroArt.tone(color).deep, 0.55f), 1.2f)
        }
    }

    // ---------------------------------------------------------------- 1. the young mage (and the gilded one)

    fun youngMage(r: Rig, gear: Gear, gilded: Boolean) {
        val p = r.pal
        val main = p.main; val acc = p.accent
        // A scarf whose ends trail behind.
        val sw = r.swing(0.4f)
        part(lock(-6f, -6f, -24f + sw * 6f, 22f + sw * 3f, 9f, -6f), acc, gloss = 0f)
        cape(r, main, mix(main, 0xFF1A1030.toInt(), 0.45f), 62f, 29f)
        HeroArt.legs(r, mix(main, 0xFF2A2030.toInt(), 0.55f), 0xFF5A3A24.toInt(), 3f)
        HeroArt.arm(r, true, main, p.skin, cuff = acc, hand = false)
        // A short tunic and a belt.
        robe(r, mix(main, 0xFFFFFFFF.toInt(), 0.12f), 22f, 60f)
        folds(r, main, 20f, 58f, floatArrayOf(-12f, 0f, 12f))
        hemTrim(r, acc, 22f, 60f)
        belt(30f, 17f, 0xFF5A3A24.toInt(), acc)
        // The cape's clasp: a star.
        star(0f, -6f, 5.5f, acc, 1f)
        HeroBodies.hand(r, true, p.skin)
        head(r) {
            headBase(HR, p.skin)
            hairCap(HR, p.hair)
            face(r, 0f, 2f, HR)
            fringe(r, HR, p.hair, 6, 0.6f, 6f)
            cowlick(r, HR, p.hair)
            if (!hat(r, gear, HR) && !gilded) apprenticeHat(r, p.main, p.accent)
            else if (gilded && !HeroArt.shows(gear, GearSlot.HAT)) {
                // A small crown for the golden one.
                val cr = path().apply {
                    moveTo(-15f, -22f); lineTo(-17f, -36f); lineTo(-8f, -28f); lineTo(0f, -40f); lineTo(8f, -28f); lineTo(17f, -36f); lineTo(15f, -22f); close()
                }
                part(cr, 0xFFFFD040.toInt(), gloss = 0.5f)
                dot(0f, -30f, 2.4f, 0xFFFF4A6A.toInt())
            }
        }
        HeroArt.arm(r, false, main, p.skin, cuff = acc, hand = false)
        held(r, gear) { starWand(r, 0xFF8A5A30.toInt(), if (gilded) 0xFFFFF0A0.toInt() else 0xFFFFE27A.toInt()) }
        HeroBodies.hand(r, false, p.skin)
        // Signature: three sparks juggled over the free hand.
        if (r.sig > 0f) for (i in 0 until 3) {
            val a = r.sigT * PI.toFloat() * 4f + i * 2.094f
            spark(r.handLx + cos(a) * 9f, r.handLy - 16f - abs(sin(a)) * 16f, 3.4f * r.sig, if (i == 1) acc else r.glow, r.sig)
        }
        if (gilded) for (i in 0 until 4) {
            val ph = (r.t * 0.6f + i / 4f) % 1f
            spark(sin(i * 2.7f + r.t) * 30f, 40f - ph * 110f, 2.4f, 0xFFFFE07A.toInt(), (1f - ph) * 0.8f)
        }
    }

    /** A soft, floppy apprentice hat whose tip flops behind the head and bounces. */
    private fun apprenticeHat(r: Rig, main: Int, acc: Int) {
        val sw = r.swing(0.25f) * 4f
        val p = path().apply {
            moveTo(-HR * 0.92f, -HR * 0.42f)
            cubicTo(-HR * 0.9f, -HR * 1.25f, -HR * 0.2f, -HR * 1.7f, HR * 0.35f, -HR * 1.75f)
            cubicTo(HR * 0.85f + sw, -HR * 1.8f, HR * 1.35f + sw, -HR * 1.45f, HR * 1.45f + sw, -HR * 1.05f)
            quadTo(HR * 1.1f + sw, -HR * 1.25f, HR * 0.8f, -HR * 1.15f)
            cubicTo(HR * 0.95f, -HR * 0.9f, HR * 0.95f, -HR * 0.6f, HR * 0.92f, -HR * 0.42f)
            quadTo(0f, -HR * 0.62f, -HR * 0.92f, -HR * 0.42f)
            close()
        }
        part(p, main, gloss = 0.3f)
        // A band, a pom-pom at the tip and a star patch.
        val band = path().apply {
            moveTo(-HR * 0.98f, -HR * 0.42f); quadTo(0f, -HR * 0.66f, HR * 0.98f, -HR * 0.42f)
            lineTo(HR * 0.96f, -HR * 0.24f); quadTo(0f, -HR * 0.46f, -HR * 0.96f, -HR * 0.24f); close()
        }
        part(band, acc, ow = 1.2f, gloss = 0.4f)
        part(oval(HR * 1.47f + sw, -HR * 1.02f, 4.6f, 4.6f), mix(acc, WHITE, 0.4f), ow = 1.1f, gloss = 0.5f)
        star(-HR * 0.25f, -HR * 1.0f, 5f, acc, 1f)
    }

    // ---------------------------------------------------------------- 2. the elf sorceress

    fun elf(r: Rig, gear: Gear) {
        val p = r.pal
        // Long hair behind the body, in locks that sway one after another.
        head(r) {
            for (i in 0 until 7) {
                val x = -HR * 0.95f + i * HR * 0.32f
                val sw = r.swing(0.3f + i * 0.06f) * 4f
                part(lock(x * 0.9f, -HR * 0.2f, x * 1.25f + sw, HR * 2.6f + (i % 2) * 6f, HR * 0.5f, if (x < 0) -5f else 5f), mix(p.hair, BLACK, 0.12f), ow = 1.3f, gloss = 0f)
            }
        }
        HeroArt.legs(r, p.skin, mix(p.main, BLACK, 0.4f), 2f)
        HeroArt.arm(r, true, p.main, p.skin, w = 8.5f, hand = false)
        // A long dress with leaf points at the hem.
        val sw = r.swing(0.25f) * 2.5f
        val dress = path().apply {
            moveTo(-12f, -10f)
            cubicTo(-18f, 14f, -24f, 44f, -27f + sw, 66f)
            var x = -27f + sw
            for (i in 0 until 6) { val nx = x + 9f; quadTo(x + 4.5f, 74f, nx, 67f + (i % 2) * 2f); x = nx }
            lineTo(27f + sw, 66f)
            cubicTo(24f, 44f, 18f, 14f, 12f, -10f)
            quadTo(0f, -14f, -12f, -10f)
            close()
        }
        part(dress, p.main, gloss = 0.2f)
        folds(r, p.main, 24f, 64f, floatArrayOf(-14f, -4f, 6f, 16f))
        // A golden bodice trim and a leaf at the waist.
        val v = path().apply { moveTo(-12f, -8f); quadTo(0f, 16f, 12f, -8f); lineTo(10f, -4f); quadTo(0f, 10f, -10f, -4f); close() }
        part(v, p.accent, ow = 1f, gloss = 0.4f)
        leaf(0f, 22f, 7f, 0.3f, mix(p.main, 0xFFB0FF80.toInt(), 0.35f))
        HeroBodies.hand(r, true, p.skin)
        head(r) {
            // Long pointed ears that twitch.
            for (side in intArrayOf(-1, 1)) {
                val tw = if (r.sig > 0f) sin(r.sigT * 30f) * 2f * r.sig else 0f
                val e = path().apply {
                    moveTo(side * HR * 0.85f, -HR * 0.05f)
                    quadTo(side * HR * 1.6f, -HR * 0.5f + tw, side * HR * 2.05f, -HR * 0.95f + tw)
                    quadTo(side * HR * 1.5f, HR * 0.05f, side * HR * 0.9f, HR * 0.35f)
                    close()
                }
                part(e, p.skin, gloss = 0f)
                inkLine(side * HR * 1.05f, HR * 0.05f, side * HR * 1.6f, -HR * 0.45f + tw, mix(p.skin, 0xFF8A4A4A.toInt(), 0.4f), 1.2f)
            }
            headBase(HR, p.skin, ears = false)
            hairCap(HR, p.hair, 0.4f, -0.45f)
            face(r, 0f, 2f, HR, Eyes.ALMOND, lashes = true)
            // Parted fringe with two long locks framing the face.
            fringe(r, HR, p.hair, 4, 0.5f, 7f, -1f, -0.1f)
            fringe(r, HR, p.hair, 3, 0.45f, 7f, 0.25f, 1f)
            for (side in intArrayOf(-1, 1)) {
                val sw2 = r.swing(0.2f) * 2f
                part(lock(side * HR * 0.85f, -HR * 0.3f, side * HR * 1.0f + sw2, HR * 1.6f, HR * 0.34f, side * -4f), p.hair, ow = 1.2f, gloss = 0f)
            }
            // A circlet of leaves with a gem.
            for (i in -3..3) leaf(i * HR * 0.26f, -HR * 0.7f - (3 - abs(i)) * 1.2f, 5f, i * 0.25f - PI.toFloat() / 2f, mix(p.main, 0xFF9AE86A.toInt(), 0.45f))
            part(oval(0f, -HR * 0.78f, 3.2f, 4f), p.glow, ow = 1f, gloss = 0.7f)
            glow(0f, -HR * 0.78f, 9f, p.glow, 0.5f)
        }
        HeroArt.arm(r, false, p.main, p.skin, w = 8.5f, hand = false)
        held(r, gear) { vineStaff(r, p) }
        HeroBodies.hand(r, false, p.skin)
        // Signature: leaves swirl up around her.
        if (r.sig > 0f) for (i in 0 until 8) {
            val a = r.sigT * 9f + i * 0.785f
            val y = 70f - r.sigT * 110f + i * 4f
            leaf(cos(a) * 34f, y, 4.5f * r.sig, a, mix(p.main, 0xFFC8FF8A.toInt(), 0.4f))
        }
    }

    fun leaf(x: Float, y: Float, len: Float, ang: Float, color: Int) {
        c.save(); c.rotate(ang * 57.2958f, x, y)
        val p = path().apply { moveTo(x - len, y); quadTo(x, y - len * 0.6f, x + len, y); quadTo(x, y + len * 0.6f, x - len, y); close() }
        part(p, color, ow = 0.8f, gloss = 0.25f, rim = 0.3f)
        inkLine(x - len * 0.8f, y, x + len * 0.8f, y, HeroArt.tone(color).deep, 0.6f)
        c.restore()
    }

    private fun vineStaff(r: Rig, p: com.spellcast.duel.game.HeroPalette) {
        val x = r.handRx; val y = r.handRy
        val wood = 0xFF6A4A2A.toInt()
        part(limb(x + 1f, y + 34f, x + 4f, y - 58f, 4.6f, 4f, 2f), wood, ow = 1.2f, gloss = 0.1f)
        // A vine winding up it.
        val v = path().apply {
            moveTo(x + 2f, y + 26f)
            for (i in 0 until 6) quadTo(x + (if (i % 2 == 0) 8f else -4f), y + 18f - i * 13f, x + 3f, y + 12f - i * 13f)
        }
        ink(v, mix(p.main, 0xFF9AE86A.toInt(), 0.3f), 1.6f)
        leaf(x + 8f, y - 20f, 4f, -0.6f, mix(p.main, 0xFF9AE86A.toInt(), 0.4f))
        leaf(x - 2f, y - 40f, 4f, 3.6f, mix(p.main, 0xFF9AE86A.toInt(), 0.4f))
        // A flower bud on top, opening as she casts.
        val open = 0.3f + 0.7f * r.cast + 0.1f * sin(r.t * 3f)
        val fx = x + 4f; val fy = y - 62f
        for (i in 0 until 5) {
            val a = -PI.toFloat() / 2f + (i - 2) * (0.45f + 0.35f * open)
            part(lock(fx, fy + 3f, fx + cos(a) * 11f, fy + sin(a) * 11f, 6f, 0f), mix(p.glow, WHITE, 0.35f), ow = 1f, gloss = 0.2f)
        }
        glow(fx, fy - 2f, 14f + 8f * r.cast, p.glow, 0.55f + 0.3f * r.cast)
        dot(fx, fy - 1f, 2.4f, mix(p.accent, WHITE, 0.3f))
    }

    // ---------------------------------------------------------------- 3. the dwarf runesmith

    fun dwarf(r: Rig, gear: Gear) {
        val p = r.pal
        // Stocky: short legs, wide body, a big head low on the shoulders.
        HeroArt.legs(r, mix(p.main, BLACK, 0.35f), 0xFF3A2418.toInt(), 4f)
        HeroArt.arm(r, true, mix(p.main, WHITE, 0.08f), p.skin, w = 12f, cuff = p.accent, hand = false)
        val body = path().apply {
            moveTo(-20f, -6f)
            cubicTo(-30f, 10f, -30f, 50f, -24f, 64f)
            quadTo(0f, 70f, 24f, 64f)
            cubicTo(30f, 50f, 30f, 10f, 20f, -6f)
            quadTo(0f, -12f, -20f, -6f)
            close()
        }
        part(body, p.main, gloss = 0.15f)
        // A leather apron with rune stitching.
        val apron = path().apply { moveTo(-15f, 16f); quadTo(0f, 12f, 15f, 16f); lineTo(17f, 62f); quadTo(0f, 66f, -17f, 62f); close() }
        part(apron, 0xFF7A4A2A.toInt(), ow = 1.2f, gloss = 0.1f)
        runeMark(0f, 44f, 6f, p.glow, 0.6f + 0.4f * r.sig)
        belt(18f, 26f, 0xFF3A2418.toInt(), p.accent)
        HeroBodies.hand(r, true, p.skin)
        head(r) {
            c.translate(0f, 8f)
            headBase(HR * 0.95f, p.skin)
            face(r, 0f, -1f, HR * 0.95f, size = 0.85f, eyeY = 0.0f, brow = mix(p.hair, BLACK, 0.1f))
            // A big round nose.
            part(oval(0f, HR * 0.28f, 5f, 4.2f), mix(p.skin, 0xFFE07A6A.toInt(), 0.25f), ow = 1.1f, gloss = 0.5f)
            // Bushy brows over the eyes.
            for (side in intArrayOf(-1, 1)) part(lock(side * 3f, -HR * 0.32f, side * HR * 0.72f, -HR * 0.42f + (if (r.mood == HeroArt.Mood.FOCUS) 2f else 0f), 6f, side * -2f), p.hair, ow = 1f, gloss = 0f)
            // The beard: two braids that swing, over a full beard.
            val bsw = r.swing(0.3f) * 3f
            val beard = path().apply {
                moveTo(-HR * 0.95f, -HR * 0.05f)
                cubicTo(-HR * 1.05f, HR * 0.9f, -HR * 0.5f, HR * 1.45f, bsw * 0.4f, HR * 1.5f)
                cubicTo(HR * 0.5f, HR * 1.45f, HR * 1.05f, HR * 0.9f, HR * 0.95f, -HR * 0.05f)
                quadTo(HR * 0.6f, HR * 0.55f, 0f, HR * 0.45f)
                quadTo(-HR * 0.6f, HR * 0.55f, -HR * 0.95f, -HR * 0.05f)
                close()
            }
            part(beard, p.hair, gloss = 0.2f)
            // The mouth shows through the moustache.
            part(oval(0f, HR * 0.62f, 3.6f, if (r.mood == HeroArt.Mood.FOCUS || r.mood == HeroArt.Mood.JOY) 3f else 1.4f), 0xFF6A1A2A.toInt(), ow = 0.8f, gloss = 0f, rim = 0f)
            for (side in intArrayOf(-1, 1)) part(lock(side * 1f, HR * 0.45f, side * HR * 0.75f, HR * 0.55f + 2f, 7f, side * 3f), mix(p.hair, WHITE, 0.08f), ow = 1f, gloss = 0f)
            for (side in intArrayOf(-1, 1)) {
                val bx = side * HR * 0.35f + bsw
                for (j in 0 until 3) part(oval(bx + bsw * j * 0.3f, HR * (1.45f + j * 0.28f), 4f - j * 0.5f, 4.4f), p.hair, ow = 1f, gloss = 0.2f)
                part(HeroArt.round(bx + bsw - 3f, HR * 2.2f, bx + bsw + 3f, HR * 2.2f + 4f, 1.4f), p.accent, ow = 0.9f, gloss = 0.5f)
            }
            // A round helmet with a rune and a nose guard.
            val helm = path().apply {
                moveTo(-HR * 1.08f, -HR * 0.2f)
                cubicTo(-HR * 1.1f, -HR * 1.3f, HR * 1.1f, -HR * 1.3f, HR * 1.08f, -HR * 0.2f)
                quadTo(0f, -HR * 0.42f, -HR * 1.08f, -HR * 0.2f)
                close()
            }
            part(helm, mix(p.accent, 0xFF8A8A9A.toInt(), 0.35f), gloss = 0.45f)
            part(HeroArt.round(-HR * 1.12f, -HR * 0.34f, HR * 1.12f, -HR * 0.16f, 3f), mix(p.accent, BLACK, 0.15f), ow = 1.2f, gloss = 0.4f)
            runeMark(0f, -HR * 0.75f, 4.5f, p.glow, 0.7f + 0.3f * sin(r.t * 3f))
        }
        HeroArt.arm(r, false, mix(p.main, WHITE, 0.08f), p.skin, w = 12f, cuff = p.accent, hand = false)
        if (!r.dropped) hammer(r, p)
        HeroBodies.hand(r, false, p.skin)
        // Signature: the hammer strikes and a ring of runes flashes out.
        if (r.sig > 0f && r.sigT > 0.45f) {
            val ph = (r.sigT - 0.45f) / 0.55f
            for (i in 0 until 8) {
                val a = i * 0.785f
                runeMark(cos(a) * (14f + 40f * ph), 80f + sin(a) * (4f + 10f * ph), 3.5f, p.glow, (1f - ph) * r.sig)
            }
            for (i in 0 until 6) spark(30f + cos(i * 1.05f) * 14f * ph, 72f - abs(sin(i * 1.05f)) * 20f * ph, 2.5f, 0xFFFFC060.toInt(), 1f - ph)
        }
    }

    fun runeMark(x: Float, y: Float, s: Float, color: Int, a: Float) {
        HeroArt.glow(x, y, s * 2.4f, color, a * 0.5f)
        val p = path().apply { moveTo(x, y - s); lineTo(x, y + s); moveTo(x, y - s * 0.3f); lineTo(x + s * 0.7f, y - s); moveTo(x, y + s * 0.1f); lineTo(x - s * 0.7f, y - s * 0.6f) }
        ink(p, HeroArt.alpha(mix(color, WHITE, 0.4f), a), 1.4f)
    }

    private fun hammer(r: Rig, p: com.spellcast.duel.game.HeroPalette) {
        val x = r.handRx; val y = r.handRy
        // In the signature the hammer swings down to the ground.
        val swingA = if (r.sig > 0f) (if (r.sigT < 0.45f) -40f * (r.sigT / 0.45f) else -40f + 110f * ((r.sigT - 0.45f) / 0.2f).coerceAtMost(1f)) * r.sig else 0f
        c.save(); c.rotate(swingA + (if (r.pose == WizardPose.CAST) -20f * r.k else 0f), x, y)
        part(limb(x, y + 10f, x, y - 34f, 4.5f, 4.5f, 0f), 0xFF6A4A2A.toInt(), ow = 1.2f, gloss = 0.1f)
        part(HeroArt.round(x - 13f, y - 48f, x + 13f, y - 30f, 3f), mix(p.accent, 0xFF9A9AAA.toInt(), 0.4f), gloss = 0.5f)
        part(HeroArt.round(x - 14f, y - 42f, x + 14f, y - 36f, 1.5f), mix(p.accent, BLACK, 0.1f), ow = 1f, gloss = 0.3f)
        runeMark(x, y - 39f, 4f, p.glow, 0.8f + 0.2f * sin(r.t * 4f) + r.cast * 0.5f)
        c.restore()
    }

    // ---------------------------------------------------------------- 4. the fox spirit

    fun fox(r: Rig, gear: Gear) {
        val p = r.pal
        val fur = p.hair
        // Three big tails fanning out behind, wider in the signature.
        val fan = 0.42f + 0.3f * r.sig + 0.12f * r.cast
        for (i in 2 downTo 0) {
            val a = -0.45f - i * fan
            val sw = r.swing(0.5f + i * 0.15f) * 6f
            val len = 62f - i * 4f
            tail(6f, 46f, 6f + cos(a) * len + sw, 46f + sin(a) * len, 26f, if (i == 1) mix(fur, BLACK, 0.08f) else fur, mix(fur, WHITE, 0.85f))
        }
        HeroArt.legs(r, p.main, mix(p.accent, BLACK, 0.3f), 1f)
        HeroArt.arm(r, true, p.main, p.skin, w = 11f, cuff = p.accent, hand = false)
        // A short kimono-style robe with a red sash and wide sleeves.
        robe(r, p.main, 23f, 58f)
        val wrap = path().apply { moveTo(-13f, -9f); lineTo(6f, 26f); lineTo(10f, 22f); lineTo(-6f, -9f); close() }
        part(wrap, p.accent, ow = 1f, gloss = 0.3f)
        part(HeroArt.round(-21f, 22f, 21f, 31f, 3f), p.accent, gloss = 0.3f)
        part(lock(10f, 28f, 16f + r.swing(0.3f) * 3f, 48f, 7f, 3f), p.accent, ow = 1f, gloss = 0.2f)
        hemTrim(r, p.accent, 23f, 58f)
        HeroBodies.hand(r, true, p.skin)
        head(r) {
            // Fox ears (they flick in the signature).
            for (side in intArrayOf(-1, 1)) {
                val fl = if (r.sig > 0f) sin(r.sigT * 26f + side) * 3f * r.sig else 0f
                val e = path().apply {
                    moveTo(side * HR * 0.25f, -HR * 0.85f)
                    quadTo(side * HR * 0.7f, -HR * 1.9f + fl, side * HR * 1.05f, -HR * 1.75f + fl)
                    quadTo(side * HR * 1.05f, -HR * 1.0f, side * HR * 0.95f, -HR * 0.45f)
                    close()
                }
                part(e, fur, gloss = 0.2f)
                val inner = path().apply {
                    moveTo(side * HR * 0.45f, -HR * 0.9f)
                    quadTo(side * HR * 0.72f, -HR * 1.6f + fl, side * HR * 0.92f, -HR * 1.5f + fl)
                    quadTo(side * HR * 0.9f, -HR * 1.0f, side * HR * 0.85f, -HR * 0.7f)
                    close()
                }
                part(inner, 0xFFFFE4E0.toInt(), ow = 0f, gloss = 0f, rim = 0f)
            }
            headBase(HR, p.skin, ears = false)
            // Red markings on the cheeks and brow.
            for (side in intArrayOf(-1, 1)) {
                part(lock(side * HR * 0.95f, HR * 0.3f, side * HR * 0.62f, HR * 0.38f, 4f, 0f), p.accent, ow = 0f, gloss = 0f, rim = 0f)
            }
            part(oval(0f, -HR * 0.55f, 2.4f, 4f), p.accent, ow = 0f, gloss = 0f, rim = 0f)
            hairCap(HR, fur, 0.1f, -0.55f)
            face(r, 0f, 2f, HR, Eyes.SLIT, eyeColor = p.eye, lashes = true, brow = mix(fur, BLACK, 0.4f))
            fringe(r, HR, fur, 5, 0.55f, 6f)
            // Side tufts of fur.
            for (side in intArrayOf(-1, 1)) part(lock(side * HR * 0.9f, -HR * 0.2f, side * HR * 1.25f + r.swing(0.2f) * 2f, HR * 0.55f, HR * 0.4f, side * 4f), fur, ow = 1.2f, gloss = 0f)
        }
        HeroArt.arm(r, false, p.main, p.skin, w = 11f, cuff = p.accent, hand = false)
        HeroBodies.hand(r, false, p.skin)
        // Foxfire: blue flames floating around (more of them in the signature).
        val n = 2 + (3 * r.sig).toInt()
        for (i in 0 until n) {
            val a = r.t * 1.6f + i * (2f * PI.toFloat() / n)
            val x = cos(a) * 40f; val y = 6f + sin(a) * 18f + sin(r.t * 3f + i) * 4f
            foxfire(x, y, 6f + 2f * r.sig, p.glow, r.t + i)
        }
    }

    /** A fluffy tail from (x0, y0) to its tip, with a white tip. */
    fun tail(x0: Float, y0: Float, tx: Float, ty: Float, w: Float, fur: Int, tip: Int) {
        val dx = tx - x0; val dy = ty - y0
        val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
        val nx = -dy / len; val ny = dx / len
        val mx = (x0 + tx) / 2f + nx * len * 0.18f; val my = (y0 + ty) / 2f + ny * len * 0.18f
        val p = path().apply {
            moveTo(x0 + nx * w * 0.3f, y0 + ny * w * 0.3f)
            quadTo(mx + nx * w, my + ny * w, tx, ty)
            quadTo(mx - nx * w * 0.7f, my - ny * w * 0.7f, x0 - nx * w * 0.3f, y0 - ny * w * 0.3f)
            close()
        }
        part(p, fur, gloss = 0.2f)
        // The white tip.
        val tp = path().apply {
            val bx = tx - dx / len * len * 0.3f; val by = ty - dy / len * len * 0.3f
            moveTo(bx + nx * w * 0.75f, by + ny * w * 0.75f)
            quadTo(tx + nx * w * 0.2f, ty + ny * w * 0.2f, tx, ty)
            quadTo(tx - nx * w * 0.3f, ty - ny * w * 0.3f, bx - nx * w * 0.5f, by - ny * w * 0.5f)
            quadTo(bx - dx / len * 3f, by - dy / len * 3f, bx + nx * w * 0.75f, by + ny * w * 0.75f)
            close()
        }
        part(tp, tip, ow = 1f, gloss = 0.3f)
    }

    fun foxfire(x: Float, y: Float, s: Float, color: Int, t: Float) {
        glow(x, y, s * 3f, color, 0.5f)
        val w1 = sin(t * 6f) * s * 0.5f; val w2 = sin(t * 7.3f + 1f) * s * 0.4f
        val p = path().apply {
            moveTo(x - s, y + s * 0.3f)
            quadTo(x - s * 1.1f, y - s * 0.8f, x - s * 0.6f + w2, y - s * 1.7f)
            quadTo(x - s * 0.3f, y - s * 0.9f, x - s * 0.05f, y - s * 0.8f)
            quadTo(x - s * 0.2f, y - s * 1.6f, x + w1 * 0.6f + s * 0.2f, y - s * 2.6f)
            quadTo(x + s * 1.1f, y - s * 1.2f, x + s, y + s * 0.3f)
            quadTo(x, y + s * 1.3f, x - s, y + s * 0.3f)
            close()
        }
        part(p, mix(color, WHITE, 0.2f), ow = 0f, gloss = 0f, rim = 0f)
        c.save(); c.scale(0.55f, 0.55f, x, y + s * 0.4f); part(p, mix(color, WHITE, 0.7f), ow = 0f, gloss = 0f, rim = 0f); c.restore()
        dot(x, y, s * 0.4f, mix(color, WHITE, 0.8f))
    }

    // ---------------------------------------------------------------- 5. the dragon kin

    fun dragonKin(r: Rig, gear: Gear) {
        val p = r.pal
        val scale = p.skin
        // Small wings that beat, and a tail with a spade tip.
        val beat = sin(r.t * 5f) * 0.18f + r.sig * 0.35f * sin(r.sigT * 30f)
        for (side in intArrayOf(-1, 1)) wing(side, 0f, 4f, 0.65f + beat, mix(p.main, BLACK, 0.1f), mix(p.accent, WHITE, 0.25f), 1.25f)
        val ts = r.swing(0.6f) * 8f
        val tl = path().apply {
            moveTo(8f, 48f); cubicTo(30f, 60f, 44f + ts, 72f, 50f + ts, 54f)
            lineTo(54f + ts, 58f); cubicTo(46f + ts, 80f, 26f, 70f, 2f, 56f); close()
        }
        part(tl, scale)
        val spade = path().apply { moveTo(50f + ts, 54f); lineTo(60f + ts, 44f); lineTo(60f + ts, 58f); close() }
        part(spade, p.accent, ow = 1.1f)
        HeroArt.legs(r, scale, mix(scale, BLACK, 0.3f), 3f)
        HeroArt.arm(r, true, scale, scale, w = 10f, hand = false)
        // A round belly with plates.
        val body = path().apply {
            moveTo(-15f, -8f); cubicTo(-28f, 12f, -26f, 52f, -16f, 62f); quadTo(0f, 68f, 16f, 62f); cubicTo(26f, 52f, 28f, 12f, 15f, -8f); quadTo(0f, -13f, -15f, -8f); close()
        }
        part(body, scale)
        val belly = path().apply { moveTo(-9f, 2f); cubicTo(-16f, 24f, -12f, 52f, 0f, 58f); cubicTo(12f, 52f, 16f, 24f, 9f, 2f); quadTo(0f, -2f, -9f, 2f); close() }
        part(belly, p.accent, ow = 1f, gloss = 0.35f)
        for (j in 1..4) inkLine(-9f + j * 0.6f, 6f + j * 11f, 9f - j * 0.6f, 6f + j * 11f, HeroArt.tone(p.accent).shade, 1.2f)
        // A little scarf of the main color.
        part(HeroArt.round(-15f, -11f, 15f, -3f, 4f), p.main, ow = 1.2f, gloss = 0.3f)
        HeroBodies.hand(r, true, scale)
        head(r) {
            // Horns and a crest.
            for (side in intArrayOf(-1, 1)) {
                val h = path().apply {
                    moveTo(side * HR * 0.45f, -HR * 0.8f)
                    quadTo(side * HR * 0.8f, -HR * 1.5f, side * HR * 1.15f, -HR * 1.55f)
                    quadTo(side * HR * 0.85f, -HR * 1.1f, side * HR * 0.85f, -HR * 0.6f)
                    close()
                }
                part(h, mix(p.accent, WHITE, 0.3f), gloss = 0.45f)
            }
            for (i in 0 until 3) part(lock(0f, -HR * (0.95f - i * 0.05f), -4f - i * 3f + r.swing(0.2f) * 2f, -HR * (1.38f - i * 0.12f), 6f, -4f), p.hair, ow = 1f, gloss = 0f)
            // Frills at the cheeks.
            for (side in intArrayOf(-1, 1)) {
                val f = path().apply {
                    moveTo(side * HR * 0.9f, -HR * 0.2f); lineTo(side * HR * 1.4f, -HR * 0.35f); lineTo(side * HR * 1.05f, HR * 0.05f)
                    lineTo(side * HR * 1.38f, HR * 0.15f); lineTo(side * HR * 0.92f, HR * 0.35f); close()
                }
                part(f, p.hair, ow = 1.1f, gloss = 0f)
            }
            headBase(HR, scale, ears = false)
            // Scale spots.
            for (i in 0 until 5) dot(-HR * 0.55f + i * 4f, -HR * 0.55f - (i % 2) * 3f, 1.6f, HeroArt.tone(scale).shade)
            face(r, 0f, 1f, HR, Eyes.SLIT, eyeColor = p.eye, nose = false, brow = mix(scale, BLACK, 0.5f))
            // Nostrils and a little fang.
            dot(-3f, HR * 0.32f, 0.9f, HeroArt.tone(scale).deep); dot(3f, HR * 0.32f, 0.9f, HeroArt.tone(scale).deep)
            if (r.mood == HeroArt.Mood.CALM || r.mood == HeroArt.Mood.JOY) {
                val f = path().apply { moveTo(4f, HR * 0.5f); lineTo(6.5f, HR * 0.5f); lineTo(5.3f, HR * 0.66f); close() }
                part(f, WHITE, ow = 0.7f, gloss = 0f, rim = 0f)
            }
        }
        HeroArt.arm(r, false, scale, scale, w = 10f, hand = false)
        HeroBodies.hand(r, false, scale)
        // Signature: a puff of fire breath.
        if (r.sig > 0f && r.sigT > 0.3f) {
            val ph = (r.sigT - 0.3f) / 0.7f
            for (i in 0 until 6) {
                val d = ph * 46f - i * 6f
                if (d < 0f) continue
                val x = r.hx + 4f + d * 0.9f; val y = r.hy + 14f - d * 0.15f + sin(i * 2f + r.t * 10f) * 2f
                glow(x, y, 10f - i, p.glow, (1f - ph) * r.sig)
                dot(x, y, (6f - i * 0.6f) * (1f - ph * 0.5f), HeroArt.alpha(mix(p.glow, 0xFFFFF0A0.toInt(), 0.4f + i * 0.08f), (1f - ph) * r.sig))
            }
        }
    }

    /** A bat or dragon wing on [side], from the back at (x, y). */
    fun wing(side: Int, x: Float, y: Float, open: Float, skin: Int, bone: Int, size: Float = 1f) {
        c.save()
        c.translate(side * 8f + x, y)
        c.rotate(side * (-20f + 30f * (1f - open)))
        c.scale(side * size, size)
        val p = path().apply {
            moveTo(0f, 0f)
            lineTo(14f, -26f)
            lineTo(36f, -30f)
            quadTo(34f, -18f, 40f, -10f)
            quadTo(30f, -10f, 30f, 0f)
            quadTo(22f, -4f, 18f, 6f)
            quadTo(12f, 0f, 0f, 10f)
            close()
        }
        part(p, skin, ow = 1.4f, gloss = 0.1f)
        inkLine(0f, 2f, 14f, -26f, bone, 2f)
        inkLine(14f, -26f, 36f, -30f, bone, 2f)
        inkLine(14f, -26f, 30f, 0f, bone, 1.2f)
        inkLine(14f, -26f, 18f, 6f, bone, 1.2f)
        c.restore()
    }

    // ---------------------------------------------------------------- 6. the royal lich

    fun lich(r: Rig, gear: Gear) {
        val p = r.pal
        val bone = p.skin
        // Floating: the robe ends in ragged wisps.
        cape(r, mix(p.main, BLACK, 0.35f), mix(p.main, 0xFF0A0614.toInt(), 0.6f), 70f, 32f)
        HeroArt.arm(r, true, p.main, bone, w = 11f, cuff = p.accent, hand = false)
        val sw = r.swing(0.3f) * 3f
        val robeP = path().apply {
            moveTo(-15f, -10f)
            cubicTo(-24f, 14f, -26f, 46f, -24f + sw, 64f)
            for (i in 0 until 5) {
                val x0 = -24f + i * 9.6f + sw
                quadTo(x0 + 2f, 82f + (i % 2) * 6f + sin(r.t * 3f + i) * 3f, x0 + 9.6f, 64f + (if (i == 4) 0f else 4f))
            }
            cubicTo(26f, 46f, 24f, 14f, 15f, -10f)
            quadTo(0f, -15f, -15f, -10f)
            close()
        }
        part(robeP, p.main, gloss = 0.15f)
        // The royal front panel and the collar.
        val panel = path().apply { moveTo(-6f, -6f); lineTo(6f, -6f); lineTo(9f, 62f); lineTo(-9f, 62f); close() }
        part(panel, p.accent, ow = 1.1f, gloss = 0.35f)
        for (j in 0 until 4) HeroArt.dot(0f, 8f + j * 13f, 2f, mix(p.glow, WHITE, 0.3f))
        // A ribcage peeks out above the panel.
        for (j in 0 until 3) inkLine(-7f + j, -3f + j * 4f, 7f - j, -3f + j * 4f, mix(bone, BLACK, 0.2f), 1.6f)
        HeroBodies.hand(r, true, bone)
        head(r) {
            // A high royal collar behind the skull.
            val col = path().apply { moveTo(-HR * 1.3f, HR * 0.9f); lineTo(-HR * 1.5f, -HR * 0.3f); quadTo(0f, HR * 0.4f, HR * 1.5f, -HR * 0.3f); lineTo(HR * 1.3f, HR * 0.9f); close() }
            part(col, mix(p.main, BLACK, 0.2f), gloss = 0.1f)
            // The skull: a rounded top, hollow cheeks and a jaw.
            val sk = path().apply {
                moveTo(0f, -HR)
                cubicTo(HR * 0.85f, -HR, HR * 1.0f, -HR * 0.35f, HR * 0.92f, HR * 0.25f)
                quadTo(HR * 0.7f, HR * 0.45f, HR * 0.55f, HR * 0.55f)
                lineTo(HR * 0.5f, HR * 0.9f)
                quadTo(0f, HR * 1.05f, -HR * 0.5f, HR * 0.9f)
                lineTo(-HR * 0.55f, HR * 0.55f)
                quadTo(-HR * 0.7f, HR * 0.45f, -HR * 0.92f, HR * 0.25f)
                cubicTo(-HR * 1.0f, -HR * 0.35f, -HR * 0.85f, -HR, 0f, -HR)
                close()
            }
            part(sk, bone, gloss = 0.35f)
            face(r, 0f, -1f, HR, Eyes.GLOW, eyeColor = p.eye, skin = bone, mouth = false, blush = false, nose = false, brow = mix(bone, BLACK, 0.4f))
            // The nose hole and teeth (the jaw drops when it speaks or laughs).
            val nose = path().apply { moveTo(0f, HR * 0.28f); lineTo(-2.6f, HR * 0.46f); lineTo(2.6f, HR * 0.46f); close() }
            part(nose, mix(bone, BLACK, 0.75f), ow = 0f, gloss = 0f, rim = 0f)
            val open = when (r.mood) { HeroArt.Mood.JOY -> 3f; HeroArt.Mood.FOCUS -> 2f * r.k; HeroArt.Mood.OUCH -> 2.5f; else -> 0.5f }
            part(HeroArt.round(-HR * 0.42f, HR * 0.6f, HR * 0.42f, HR * 0.72f + open, 2f), mix(bone, BLACK, 0.75f), ow = 0f, gloss = 0f, rim = 0f)
            for (i in -2..2) part(HeroArt.round(i * 4.4f - 1.8f, HR * 0.58f, i * 4.4f + 1.8f, HR * 0.68f, 0.8f), mix(bone, WHITE, 0.2f), ow = 0.6f, gloss = 0f, rim = 0f)
            // A tall crown of gold with jewels that glow (brighter in the signature).
            val cr = path().apply {
                moveTo(-HR * 0.85f, -HR * 0.55f)
                lineTo(-HR * 1.0f, -HR * 1.35f); lineTo(-HR * 0.5f, -HR * 1.0f); lineTo(0f, -HR * 1.6f)
                lineTo(HR * 0.5f, -HR * 1.0f); lineTo(HR * 1.0f, -HR * 1.35f); lineTo(HR * 0.85f, -HR * 0.55f)
                quadTo(0f, -HR * 0.75f, -HR * 0.85f, -HR * 0.55f)
                close()
            }
            part(cr, p.accent, gloss = 0.5f)
            for ((i, jx) in floatArrayOf(-HR * 0.55f, 0f, HR * 0.55f).withIndex()) {
                val jy = if (i == 1) -HR * 1.05f else -HR * 0.85f
                part(oval(jx, jy, 2.8f, 3.4f), p.glow, ow = 0.9f, gloss = 0.7f)
                glow(jx, jy, 8f + 8f * r.sig, p.glow, 0.45f + 0.5f * r.sig)
            }
        }
        HeroArt.arm(r, false, p.main, bone, w = 11f, cuff = p.accent, hand = false)
        held(r, gear) { scepter(r, p) }
        HeroBodies.hand(r, false, bone)
        // Bony fingers on both hands.
        for (side in intArrayOf(-1, 1)) {
            val hx = if (side < 0) r.handLx else r.handRx; val hy = if (side < 0) r.handLy else r.handRy
            for (j in -1..1) inkLine(hx + j * 2f, hy + 3f, hx + j * 2.6f, hy + 7f, mix(bone, BLACK, 0.35f), 1.2f)
        }
        // Signature: ghostly skulls circle the crown.
        if (r.sig > 0f) for (i in 0 until 3) {
            val a = r.sigT * PI.toFloat() * 4f + i * 2.094f
            val x = r.hx + cos(a) * 40f; val y = r.hy - 30f + sin(a) * 10f
            glow(x, y, 10f, p.glow, 0.5f * r.sig)
            HeroArt.dot(x, y, 4.5f * r.sig, HeroArt.alpha(mix(p.glow, WHITE, 0.5f), 0.8f * r.sig))
            HeroArt.dot(x - 1.5f, y - 0.5f, 1f * r.sig, HeroArt.alpha(0xFF0A0614.toInt(), r.sig))
            HeroArt.dot(x + 1.5f, y - 0.5f, 1f * r.sig, HeroArt.alpha(0xFF0A0614.toInt(), r.sig))
        }
    }

    private fun scepter(r: Rig, p: com.spellcast.duel.game.HeroPalette) {
        val x = r.handRx; val y = r.handRy
        part(limb(x, y + 30f, x + 2f, y - 50f, 4f, 3.6f, 0f), mix(p.main, BLACK, 0.3f), ow = 1.1f, gloss = 0.2f)
        // A gold cage around a floating orb.
        val ox = x + 2f; val oy = y - 60f
        val pulse = 1f + 0.12f * sin(r.t * 4f) + r.cast * 0.4f
        glow(ox, oy, 18f * pulse, p.glow, 0.6f)
        part(oval(ox, oy, 7f * pulse, 7f * pulse), mix(p.glow, WHITE, 0.2f), ow = 1f, gloss = 0.6f)
        for (side in intArrayOf(-1, 1)) {
            val cg = path().apply { moveTo(ox, oy + 10f); quadTo(ox + side * 13f, oy, ox, oy - 11f) }
            ink(cg, p.accent, 2f)
        }
        part(oval(ox, oy - 12f, 2.4f, 2.4f), p.accent, ow = 0.8f, gloss = 0.5f)
    }

    /** A spiky "Z" for sleepers and a few others. */
    fun zee(x: Float, y: Float, s: Float, color: Int, a: Float) {
        val p = path().apply { moveTo(x - s, y - s); lineTo(x + s, y - s); lineTo(x - s, y + s); lineTo(x + s, y + s) }
        ink(p, HeroArt.alpha(color, a), s * 0.45f)
    }

    fun dot2(x: Float, y: Float, r: Float, color: Int) = dot(x, y, r, color)
}
