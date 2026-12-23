package com.spellcast.duel.trailer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.audio.Vocal
import com.spellcast.duel.fx.ArenaBackground
import com.spellcast.duel.fx.BossArt
import com.spellcast.duel.fx.BossPose
import com.spellcast.duel.fx.Cinematic
import com.spellcast.duel.fx.Ease
import com.spellcast.duel.fx.EffectLayer
import com.spellcast.duel.fx.FxAssets
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.fx.RuneArt
import com.spellcast.duel.fx.SpellArt
import com.spellcast.duel.fx.WizardArt
import com.spellcast.duel.fx.WizardPose
import com.spellcast.duel.game.Arena
import com.spellcast.duel.game.Boss
import com.spellcast.duel.game.Combo
import com.spellcast.duel.game.Element
import com.spellcast.duel.game.Gear
import com.spellcast.duel.game.GraphicsQuality
import com.spellcast.duel.game.Hero
import com.spellcast.duel.game.Skin
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.SpellTheme
import com.spellcast.duel.game.Wizard
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The film, cut to a 120 BPM grid (a beat is half a second). To change the trailer, edit this list;
 * the music (trailer/music.py) and the narration (trailer/voice.py) follow the same times.
 */
object Film {
    const val LENGTH = 45f
    const val SITE = "gavrielhain.github.io/Spellcast"

    private fun hero(h: Hero, v: Int = 0) = Wizard(h.hebrewName, h.palette(v).main, h.palette(v).glow, 60, Gear(hero = h, heroVariant = v))

    /** A round number taken from the game itself, so it can never be wrong. */
    val combos get() = Combo.entries.size / 100 * 100

    fun shots(): List<Shot> = listOf(
        Opening(0f, 7f),
        Card("card_draw", 7f, 8f, listOf("DRAW", "YOUR", "MAGIC"), listOf("DRAW YOUR", "MAGIC"), VIOLET),
        SpellShot("fireball", 8f, 9f, Spell.FIREBALL, Arena.TOWER) { hero(Hero.NINJA_MAGE) },
        SpellShot("lightning", 9f, 10f, Spell.LIGHTNING, Arena.SKY) { hero(Hero.RED_IMP) },
        SpellShot("ice", 10f, 11f, Spell.ICE, Arena.CAVE) { hero(Hero.DRAGON_KIN, 1) },
        SpellShot("vortex", 11f, 12f, Spell.VORTEX, Arena.LIBRARY) { hero(Hero.ROYAL_LICH) },
        SpellShot("meteor", 12f, 14f, Spell.METEOR, Arena.VOLCANO) { hero(Hero.RUNE_GOLEM) },
        Card("card_combos", 14f, 15f, listOf("MASTER", "$combos+", "COMBOS"), listOf("MASTER", "$combos+ COMBOS"), 0xFFFF7A2A.toInt()),
        ComboShot("combo1", 15f, 16.5f, listOf(Spell.FIREBALL, Spell.VORTEX), Arena.TOWER) { hero(Hero.VOID_LORD) },
        ComboShot("combo2", 16.5f, 18f, listOf(Spell.LIGHTNING, Spell.ICE), Arena.CAVE) { hero(Hero.WIZARD_CAT) },
        TripleShot("triple", 18f, 22f, listOf(Spell.METEOR, Spell.VORTEX, Spell.LIGHTNING), Arena.VOLCANO) { hero(Hero.LIGHT_KNIGHT, 1) },
        Card("card_bosses", 22f, 23f, listOf("DEFEAT", "LEGENDARY", "BOSSES"), listOf("DEFEAT LEGENDARY", "BOSSES"), 0xFFFF2A3A.toInt()),
        BossShot("boss1", 23f, 23.75f, Boss.DRAGON, Arena.VOLCANO),
        BossShot("boss2", 23.75f, 24.5f, Boss.LEVIATHAN, Arena.CAVE),
        BossShot("boss3", 24.5f, 25.25f, Boss.DEATH_KNIGHT, Arena.TOWER),
        BossShot("boss4", 25.25f, 26f, Boss.CHAOS_GOD, Arena.LIBRARY),
        BossShot("mega", 26f, 29f, Boss.MEGA_NIGHT, Arena.TOWER),
        Heroes("heroes", 29f, 33f),
        Phones("phones", 33f, 36.5f),
        Finale("finale", 36.5f, LENGTH),
    )
}

/** Lettering made of light: particles fly in and become the word. */
class Logo(private val kit: Kit, val cx: Float, val cy: Float, maxW: Float, maxSize: Float, val color: Int = GOLD) {
    val text = "SPELLCAST"
    private val u = kit.f.u
    val size = Titles.fit(kit.titleFont, text, maxW, maxSize, 0.03f)
    private val n = 2600
    private val tx = FloatArray(n); private val ty = FloatArray(n)
    private val sx = FloatArray(n); private val sy = FloatArray(n)
    private val lag = FloatArray(n); private val col = IntArray(n)
    private val r = Random(7)

    init {
        // Points inside the letters, found on a small mask.
        val k = 4f
        val mw = (kit.f.w / k).toInt(); val mh = (size * 1.6f / k).toInt()
        val m = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = kit.titleFont; textSize = size / k; letterSpacing = 0.03f; textAlign = Paint.Align.CENTER; color = WHITE }
        Canvas(m).drawText(text, mw / 2f, mh * 0.75f, p)
        val px = IntArray(mw * mh); m.getPixels(px, 0, mw, 0, 0, mw, mh)
        val on = px.indices.filter { Color.alpha(px[it]) > 128 }
        for (i in 0 until n) {
            val q = on[r.nextInt(on.size)]
            tx[i] = cx - kit.f.w / 2f + (q % mw + r.nextFloat()) * k
            ty[i] = cy + (q / mw + r.nextFloat() - mh * 0.75f) * k
            val a = r.nextFloat() * 6.283f; val d = (0.35f + r.nextFloat() * 0.75f) * max(kit.f.w, kit.f.h) * 0.6f
            sx[i] = cx + cos(a) * d; sy[i] = cy + sin(a) * d
            lag[i] = r.nextFloat() * 0.35f
            col[i] = ParticleSystem.lerpColor(if (i % 3 == 0) GOLD else VIOLET, WHITE, r.nextFloat() * 0.5f)
        }
    }

    /** [k] 0..1: from a cloud around the word to the word itself, on a swirl. */
    fun gather(c: Canvas, k: Float) {
        for (i in 0 until n) {
            val v = ((k - lag[i] * 0.6f) / (1f - lag[i] * 0.6f)).coerceIn(0f, 1f)
            val e = v * v * (3f - 2f * v)
            val x0 = sx[i] - cx; val y0 = sy[i] - cy
            val a = (1f - e) * 1.5f
            val rx = x0 * cos(a) - y0 * sin(a); val ry = x0 * sin(a) + y0 * cos(a)
            val x = cx + rx * (1f - e) + (tx[i] - cx) * e; val y = cy + ry * (1f - e) + (ty[i] - cy) * e
            glow(c, x, y, (5f + 8f * (1f - e) + (i % 5)) * u, col[i], min(1f, k * 5f) * (0.35f + 0.6f * e))
        }
    }

    /** The finished word, [t] seconds after it slammed into place. */
    fun solid(c: Canvas, t: Float, alpha: Float = 1f) {
        val s = 1f + 0.22f * Math.exp(-9.0 * t).toFloat() + 0.02f * min(t, 1.5f)
        c.save(); c.scale(s, s, cx, cy - size * 0.35f)
        Titles.line(c, kit.titleFont, text, cx, cy, size, color, alpha, 0.03f, shine = ((t - 0.35f) / 0.9f), glow = 1f + 0.8f * Math.exp(-4.0 * t).toFloat())
        c.restore()
    }
}

/** 0-7 s: a finger of light draws a rune in the dark, it explodes, and the sparks become the title. */
class Opening(from: Float, to: Float) : Shot("opening", from, to) {
    private lateinit var fx: EffectLayer
    private lateinit var big: SpellArt
    private lateinit var back: Backdrop
    private lateinit var logo: Logo
    private val cam = Cam()
    private val spell = Spell.METEOR
    private val drawFrom = 0.5f; private val drawTo = 3.05f; private val boom = 3.5f; private val slam = 5f
    private val hue = 0xFFB07CFF.toInt()
    private val size get() = 640f * u
    private val cy get() = h * 0.47f
    private var spin = 0f

    override fun start() {
        fx = EffectLayer(); big = SpellArt(7f * u).apply { quality = GraphicsQuality.HIGH }
        back = Backdrop(w, h, VIOLET)
        logo = Logo(kit, w / 2, h * f.pick(0.49f, 0.54f), w * f.pick(0.88f, 0.8f), 280f * u)
    }

    /** The pen slows down in the corners and hurries along the lines. */
    private fun pen(t: Float) = track(t, drawFrom to 0f, 1.2f to 0.21f, 1.85f to 0.5f, 2.5f to 0.81f, drawTo to 1f)
    private fun tip(t: Float) = RuneArt.tip(spell, w / 2, cy, size, pen(t))
    private fun once(t: Float, dt: Float, at: Float) = t >= at && t - dt < at

    override fun step(t: Float, dt: Float) {
        cam.update(dt)
        if (t in drawFrom..drawTo) {
            SoundEngine.setPen(true)
            val (x, y) = tip(t)
            repeat(5) { fx.particles.spawn(PK.GLOW, x, y, (Random.nextFloat() - 0.5f) * 260f * u, (Random.nextFloat() - 0.6f) * 260f * u, 0.5f + Random.nextFloat() * 0.7f, (6f + Random.nextFloat() * 14f) * u, 0f, if (Random.nextInt(3) == 0) WHITE else hue, gravity = 260f * u) }
            fx.particles.sparks(x, y, 2, 420f * u, 0xFFE8D0FF.toInt(), 3f * u, 0.45f)
        } else SoundEngine.setPen(false)
        if (once(t, dt, drawFrom)) SoundEngine.castLayers(Element.ARCANE, 0.4f, travel = false)
        if (once(t, dt, drawTo)) { SoundEngine.playSpell(Spell.NOVA, 0.6f); fx.addRing(w / 2, cy, 60f * u, 640f * u, hue, 0.4f, 10f * u) }
        if (once(t, dt, boom)) {
            cam.kick(46f * u)
            big.blast(Element.FIRE, w / 2, cy, 0xFFFF7A1A.toInt(), 1f)
            big.blast(Element.ARCANE, w / 2, cy, hue, 1f)
            for ((i, col) in intArrayOf(0xFFFF8A20.toInt(), GOLD, hue, WHITE).withIndex()) {
                fx.particles.burst(w / 2, cy, 260, (900f + i * 420f) * u, col, (16f + i * 5f) * u, 1.3f + 0.2f * i)
                fx.addRing(w / 2, cy, 40f * u, (900f + 420f * i) * u, col, 0.55f + 0.14f * i, 26f * u)
            }
            fx.particles.sparks(w / 2, cy, 260, 2400f * u, 0xFFFFE0A0.toInt(), 6f * u, 1f)
            SoundEngine.impact(Element.FIRE, 1f); SoundEngine.impact(Element.ARCANE, 0.9f); SoundEngine.play(Sfx.BIG_BOOM, 1f)
        }
        if (once(t, dt, slam)) {
            cam.kick(26f * u)
            fx.addRing(w / 2, logo.cy - logo.size * 0.35f, 80f * u, 1500f * u, WHITE, 0.6f, 22f * u)
            fx.addRing(w / 2, logo.cy - logo.size * 0.35f, 40f * u, 1100f * u, VIOLET, 0.8f, 30f * u)
            repeat(240) {
                val x = w / 2 + (Random.nextFloat() - 0.5f) * w * 0.85f
                fx.particles.spawn(PK.GLOW, x, logo.cy - logo.size * 0.35f, (Random.nextFloat() - 0.5f) * 700f * u, (Random.nextFloat() - 0.5f) * 900f * u, 0.8f + Random.nextFloat(), (8f + Random.nextFloat() * 14f) * u, 0f, if (it % 3 == 0) GOLD else VIOLET, dragK = 1.6f)
            }
        }
        fx.update(dt); big.updateBlasts(dt)
        if (t > boom + 0.5f) back.step(dt)
        spin += dt
    }

    override fun draw(c: Canvas, t: Float) {
        blur = max(0.16f * (1f - abs(t - boom - 0.06f) / 0.2f), max(0.07f * (1f - (t - slam) / 0.16f) * (if (t >= slam) 1f else 0f), 0.12f * ((t - 6.9f) / 0.1f).coerceIn(0f, 1f)))
        split = max(0f, 0.012f * (1f - abs(t - boom - 0.12f) / 0.3f)) + (if (t >= slam) 0.007f * max(0f, 1f - (t - slam) / 0.3f) else 0f)
        cam.zoom = if (t < boom) track(t, 0f to 1f, 3.1f to 1.14f, boom to 1.35f) else track(t, boom to 1.0f, slam - 0.05f to 1.05f, slam to 1.0f, 7f to 1.07f)
        c.drawColor(0xFF000000.toInt())
        val title = ((t - boom - 0.4f) / 0.6f).coerceIn(0f, 1f)
        cam.through(c, w, h) {
            if (title > 0f) back.draw(c, t, title * (if (t < slam) 0.45f else 1f))
            if (t < boom) {
                val p = pen(t)
                val fold = ((t - drawTo - 0.08f) / (boom - drawTo - 0.08f)).coerceIn(0f, 1f)
                val s = size * (1f + 0.06f * sin(spin * 9f) * (if (t > drawTo) 1f else 0f)) * (1f - 0.93f * fold * fold)
                val hot = ParticleSystem.lerpColor(hue, WHITE, fold)
                glow(c, w / 2, cy, 620f * u, hue, 0.10f + 0.25f * p + 0.4f * fold)
                c.save(); c.rotate(fold * 140f, w / 2, cy)
                RuneArt.draw(c, spell, w / 2, cy, s, hot, (13f + 12f * fold) * u, p)
                if (t > drawTo) RuneArt.draw(c, spell, w / 2, cy, s, WHITE, 7f * u, 1f, 0.5f + 0.5f * fold)
                c.restore()
                if (fold > 0f) { glow(c, w / 2, cy, (140f + 380f * fold) * u, WHITE, fold); glow(c, w / 2, cy, 900f * u * fold, hue, 0.6f * fold) }
                if (t < drawTo + 0.05f) {
                    val (x, y) = tip(max(t, drawFrom))
                    val a = ((t - 0.1f) / 0.25f).coerceIn(0f, 1f)
                    hand(c, x, y, a)
                    glow(c, x, y, 190f * u, hue, 0.55f * a); glow(c, x, y, 70f * u, WHITE, a); glow(c, x, y, 26f * u, WHITE, a)
                }
            }
            if (t >= boom && t < slam + 0.6f) {
                val a = t - boom
                val e = Ease.outCubic(a / 0.5f)
                glow(c, w / 2, cy, (500f + 1500f * e) * u, 0xFFFF7A2A.toInt(), 0.9f * (1f - a / 0.9f))
                glow(c, w / 2, cy, (300f + 900f * e) * u, 0xFFFFE8B0.toInt(), 1f - a / 0.55f)
                val k = 1f - (a - 0.25f) / 0.35f
                if (k > 0f) { c.saveLayerAlpha(null, (255 * min(1f, k)).toInt()); big.drawBlasts(c); c.restore() }
            }
            fx.drawUnder(c); fx.drawOver(c)
            if (t in boom + 0.5f..slam) logo.gather(c, (t - boom - 0.5f) / (slam - boom - 0.5f))
            if (t >= slam) logo.solid(c, t - slam)
        }
        if (t >= boom) veil(c, 0xFFFFF4E0.toInt(), 1f - (t - boom) / 0.34f)
        if (t >= slam) veil(c, 0xFFE8D8FF.toInt(), 0.85f * (1f - (t - slam) / 0.28f))
    }

    private val path = Path()
    private val skin = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }

    /** A dark hand lit only by its own spell: the index finger touches ([x], [y]). */
    private fun hand(c: Canvas, x: Float, y: Float, a: Float) {
        c.save(); c.translate(x, y); c.rotate(-24f); c.scale(1.5f * u, 1.5f * u)
        path.rewind()
        path.moveTo(-15f, 6f)
        path.cubicTo(-16f, -8f, 14f, -10f, 16f, 6f) // fingertip
        path.lineTo(20f, 118f)
        path.cubicTo(34f, 106f, 58f, 108f, 62f, 128f) // folded fingers
        path.cubicTo(78f, 120f, 98f, 126f, 100f, 146f)
        path.cubicTo(116f, 142f, 130f, 152f, 128f, 172f)
        path.cubicTo(130f, 230f, 118f, 268f, 92f, 300f)
        path.lineTo(96f, 420f); path.lineTo(-22f, 420f); path.lineTo(-18f, 306f) // wrist
        path.cubicTo(-52f, 274f, -84f, 232f, -86f, 196f) // thumb
        path.cubicTo(-84f, 176f, -62f, 176f, -52f, 192f)
        path.lineTo(-22f, 214f); path.close()
        skin.shader = LinearGradient(0f, 0f, 30f, 330f, intArrayOf(ParticleSystem.withAlpha(0xFFE8C8FF.toInt(), a), ParticleSystem.withAlpha(0xFF6A4A9A.toInt(), a), ParticleSystem.withAlpha(0xFF1A1030.toInt(), a), 0), floatArrayOf(0f, 0.22f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(path, skin)
        rim.strokeWidth = 3.5f
        rim.shader = LinearGradient(0f, 0f, 20f, 360f, intArrayOf(ParticleSystem.withAlpha(WHITE, a), ParticleSystem.withAlpha(hue, 0.8f * a), 0), null, Shader.TileMode.CLAMP)
        c.drawPath(path, rim)
        // The folds between the fingers.
        rim.strokeWidth = 2.5f
        for ((x0, y1) in listOf(61f to 200f, 99f to 214f)) c.drawLine(x0, 132f, x0 - 3f, y1, rim)
        c.restore()
    }
}

/** A title card: words slam in on half beats over a dark, glowing stage. */
class Card(id: String, from: Float, to: Float, private val tall: List<String>, private val wide: List<String>, private val color: Int) : Shot(id, from, to) {
    private lateinit var back: Backdrop
    private val cam = Cam()
    private val lines get() = f.pick(tall, wide)
    private val beats get() = lines.indices.map { it * (if (lines.size > 2) 0.17f else 0.25f) }

    override fun start() { back = Backdrop(w, h, color); repeat(60) { back.step(1 / 60f) } }

    override fun step(t: Float, dt: Float) {
        for (b in beats) if (t >= b + 0.1f && t - dt < b + 0.1f) {
            cam.kick(20f * u)
            back.fx.particles.sparks(w / 2, h / 2, 70, 1500f * u, ParticleSystem.lerpColor(color, WHITE, 0.5f), 4f * u, 0.6f)
            back.fx.addRing(w / 2, h / 2, 200f * u, 1100f * u, color, 0.5f, 14f * u)
        }
        cam.update(dt); back.step(dt)
    }

    override fun draw(c: Canvas, t: Float) {
        cutBlur(t, 0.06f, 0.22f)
        cam.zoom = 1.03f + 0.05f * t
        var hit = 0f
        cam.through(c, w, h) {
            back.draw(c, t)
            hit = Titles.slam(c, kit.titleFont, lines, beats, t, len - 0.13f, w / 2, h / 2, w * f.pick(0.84f, 0.8f), f.pick(280f, 260f) * u, color)
        }
        split = 0.008f * hit
        veil(c, ParticleSystem.lerpColor(color, WHITE, 0.6f), 0.22f * hit)
        veil(c, 0xFF000000.toInt(), 0.7f * (1f - t / 0.08f))
    }
}

/** A name under the action. */
internal fun Shot.caption(c: Canvas, text: String, t: Float, color: Int, out: Float = len, size: Float = 130f) {
    val a = min((t / 0.1f).coerceIn(0f, 1f), ((out - t) / 0.1f).coerceIn(0f, 1f))
    val s = Titles.fit(kit.titleFont, text, w * f.pick(0.88f, 0.7f), size * u, 0.06f)
    val y = h * f.pick(0.84f, 0.91f)
    c.save(); val k = 1f + 0.5f * (1f - Ease.outCubic(t / 0.16f)); c.scale(k, k, w / 2, y)
    Titles.line(c, kit.titleFont, text, w / 2, y, s, color, a, 0.06f, shine = (t - 0.15f) / 0.5f)
    c.restore()
}

/** One spell: its shape is drawn, it flies at speed, and lands in slow motion. */
class SpellShot(id: String, from: Float, to: Float, private val spell: Spell, private val arena: Arena, private val foe: () -> Wizard) : Shot(id, from, to) {
    private lateinit var s: Stage
    private var castAt = -1f
    private var hitAt = -1f
    private var foeHp = 0f
    private val meteor get() = spell == Spell.METEOR
    private val drawn get() = if (meteor) 0.5f else 0.34f

    override fun start() {
        s = Stage(kit, kit.f.w, kit.f.h, arena, id.hashCode(), foe())
        s.warm()
        if (spell == Spell.VORTEX) { s.engine.foe.mana = 100f; s.engine.castFoe(Spell.FIREBALL); s.run(0.35f) }
        foeHp = s.engine.foe.hp
    }

    override fun step(t: Float, dt: Float) {
        s.drawShape(spell, t / drawn, w / 2, h * 0.6f, f.pick(0.46f * w, 0.42f * h))
        if (castAt < 0f && t >= drawn) { castAt = t; if (s.engine.me.lastSpell != spell) s.engine.castLocal(spell, true) }
        if (hitAt < 0f && s.engine.foe.hp < foeHp - 1f) { hitAt = t; s.cam.kick(f.pick(24f, 18f) * u) }
        s.speed = when {
            castAt < 0f -> if (spell == Spell.VORTEX) 0.9f else 1f
            hitAt < 0f -> when (spell) { Spell.METEOR -> 1.75f; Spell.VORTEX -> 4.6f; Spell.LIGHTNING -> 1.6f; else -> 3.3f }
            else -> track(t - hitAt, 0f to 0.9f, 0.08f to 0.3f, 0.5f to 0.45f)
        }
        s.scene.fx.clearTexts(); s.step(dt); s.scene.fx.clearTexts()
        if (hitAt < 0f) foeHp = max(foeHp, s.engine.foe.hp)
    }

    override fun draw(c: Canvas, t: Float) {
        cutBlur(t)
        val fly = if (castAt < 0f) 0f else Ease.inOutSine((t - castAt) / (if (meteor) 0.7f else 0.3f))
        val y0 = f.pick(0.63f, 0.62f); val y1 = f.pick(0.27f, 0.32f)
        s.cam.y = y0 + (y1 - y0) * fly
        s.cam.zoom = f.pick(1.3f, 1.6f) + (if (hitAt > 0f) f.pick(0.32f, 0.45f) * Ease.outCubic((t - hitAt) / 0.35f) + 0.1f * (t - hitAt) else 0.06f * t)
        s.cam.roll = if (id.length % 2 == 0) 2.2f * fly else -2.2f * fly
        if (hitAt > 0f) split = 0.008f * max(0f, 1f - (t - hitAt) / 0.2f)
        s.draw(c)
        if (castAt > 0f) caption(c, spell.hebrewName.uppercase(), t - castAt, spell.baseColor, len - castAt)
    }
}

/** Two shapes, one named combo, and its moment in slow motion. */
class ComboShot(id: String, from: Float, to: Float, private val spells: List<Spell>, private val arena: Arena, private val foe: () -> Wizard) : Shot(id, from, to) {
    private lateinit var s: Stage
    private var idx = 0
    private var comboAt = -1f
    private var hitAt = -1f
    private var hp = 0f
    private val each = 0.25f
    private val combo get() = Combo.entries.first { !it.isTriple && it.spells.toSet() == spells.toSet() }

    override fun start() { s = Stage(kit, kit.f.w, kit.f.h, arena, id.hashCode(), foe()); s.warm(); hp = s.engine.foe.hp }

    override fun step(t: Float, dt: Float) {
        if (idx < spells.size) {
            s.drawShape(spells[idx], (t - idx * each) / (each - 0.02f), w / 2, h * 0.6f, f.pick(0.42f * w, 0.4f * h))
            if (t >= (idx + 1) * each - dt) {
                if (s.engine.me.lastSpell != spells[idx]) s.engine.castLocal(spells[idx], true)
                idx++; s.newShape()
                if (idx == spells.size) { comboAt = t; s.cam.kick(22f * u) }
            }
        }
        if (comboAt > 0f && hitAt < 0f && s.engine.foe.hp < hp - 3f) { hitAt = t; s.cam.kick(30f * u) }
        s.speed = when {
            comboAt < 0f -> 1f
            hitAt < 0f -> track(t - comboAt, 0f to 1.2f, 0.12f to 2.6f, 0.6f to 2.8f)
            else -> track(t - hitAt, 0f to 0.8f, 0.1f to 0.28f, 0.6f to 0.5f)
        }
        s.scene.fx.clearTexts(); s.step(dt); s.scene.fx.clearTexts()
    }

    override fun draw(c: Canvas, t: Float) {
        cutBlur(t)
        val fly = if (comboAt < 0f) 0f else Ease.inOutSine((t - comboAt - 0.05f) / 0.4f)
        s.cam.y = 0.62f + (f.pick(0.29f, 0.33f) - 0.62f) * fly
        s.cam.zoom = f.pick(1.25f, 1.5f) + 0.3f * fly * Ease.outCubic((t - comboAt) / 0.9f)
        s.cam.roll = if (id.last() == '1') -2.5f * fly else 2.5f * fly
        s.draw(c)
        if (comboAt > 0f) {
            val a = t - comboAt
            split = 0.012f * max(0f, 1f - a / 0.25f)
            val col = combo.color
            val y = h * f.pick(0.77f, 0.745f)
            Titles.slam(c, kit.titleFont, listOf("COMBO!"), listOf(0f), a, len - comboAt - 0.12f, w / 2, y, w * 0.84f, f.pick(230f, 200f) * u, col)
            if (a > 0.16f) name(c, combo.hebrewName.uppercase(), a - 0.16f, y + f.pick(212f, 192f) * u, col)
            veil(c, col, 0.3f * (1f - a / 0.2f))
        }
    }

    private fun name(c: Canvas, text: String, t: Float, y: Float, color: Int) {
        val s = Titles.fit(kit.titleFont, text, w * 0.8f, 96f * u, 0.1f)
        Titles.line(c, kit.titleFont, text, w / 2, y, s, ParticleSystem.lerpColor(color, WHITE, 0.4f), min(min(1f, t / 0.12f), ((len - comboAt - 0.28f - t) / 0.12f).coerceIn(0f, 1f)), 0.10f)
    }
}

/** Three shapes: the game's own legendary cinematic, then the hit in deep slow motion. */
class TripleShot(id: String, from: Float, to: Float, private val spells: List<Spell>, private val arena: Arena, private val foe: () -> Wizard) : Shot(id, from, to) {
    private lateinit var s: Stage
    private var idx = 0
    private var goAt = -1f
    private var hitAt = -1f
    private var hp = 0f
    private val each = 1f / 3f
    private val combo get() = Combo.entries.first { it.isTriple && it.spells.toSet() == spells.toSet() }

    override fun start() { s = Stage(kit, kit.f.w, kit.f.h, arena, id.hashCode(), foe()); s.warm(); hp = s.engine.foe.hp }

    override fun step(t: Float, dt: Float) {
        if (idx < spells.size) {
            s.drawShape(spells[idx], (t - idx * each) / (each - 0.02f), w / 2, h * 0.6f, f.pick(0.42f * w, 0.4f * h))
            if (t >= (idx + 1) * each - dt) {
                if (s.engine.me.lastSpell != spells[idx]) s.engine.castLocal(spells[idx], true)
                idx++; s.newShape()
                if (idx == spells.size) { goAt = t; hp = s.engine.foe.hp; s.cam.kick(20f * u); s.burst.start(Cinematic.Style.LEGENDARY, IntArray(3) { spells[it].baseColor }, false, combo.color) }
            }
        }
        if (goAt > 0f && hitAt < 0f && t - goAt > 0.8f && s.engine.foe.hp < hp - 8f) { hitAt = t; s.cam.kick(48f * u) }
        s.speed = when {
            goAt < 0f -> 0.8f
            hitAt < 0f -> track(t - goAt, 0f to 1f, 1.4f to 1f, 1.7f to 1.6f)
            else -> track(t - hitAt, 0f to 0.7f, 0.1f to 0.22f, 0.8f to 0.35f, 1.4f to 0.7f)
        }
        s.scene.fx.clearTexts(); s.step(dt); s.scene.fx.clearTexts()
    }

    override fun draw(c: Canvas, t: Float) {
        cutBlur(t)
        val fly = if (goAt < 0f) 0f else Ease.inOutSine((t - goAt) / 1.2f)
        s.cam.y = 0.6f - 0.2f * fly
        s.cam.zoom = f.pick(1.18f, 1.4f) - 0.16f * fly + (if (hitAt > 0f) 0.4f * Ease.outCubic((t - hitAt) / 1f) else 0f)
        if (hitAt > 0f) {
            s.cam.y = 0.4f - 0.1f * Ease.outCubic((t - hitAt) / 0.5f)
            split = 0.014f * max(0f, 1f - (t - hitAt) / 0.5f)
            blur = max(blur, 0.1f * max(0f, 1f - (t - hitAt) / 0.2f))
        }
        s.draw(c)
        if (goAt > 0f) {
            val a = t - goAt - 1f
            val name = combo.hebrewName.uppercase()
            if (a > 0f) Titles.slam(c, kit.titleFont, f.pick(listOf("LEGENDARY", name), listOf("LEGENDARY $name")), listOf(0f, 0.25f), a, len - goAt - 1.12f, w / 2, h * f.pick(0.76f, 0.84f), w * 0.88f, f.pick(190f, 150f) * u, GOLD)
        }
        if (hitAt > 0f) veil(c, 0xFFFFF0E0.toInt(), 0.9f * (1f - (t - hitAt) / 0.22f))
    }
}

/** A boss close-up: a flash, a roar, its name. A mega boss first watches from the dark. */
class BossShot(id: String, from: Float, to: Float, private val boss: Boss, private val place: Arena) : Shot(id, from, to) {
    private val arena = ArenaBackground()
    private val pose = BossPose(charge = 0f, charging = false, enraged = true)
    private lateinit var fx: EffectLayer
    private lateinit var art: SpellArt
    private val cam = Cam()
    private val mega get() = boss.isMega
    private val roarAt get() = if (mega) 0.75f else 0.02f
    private val cy get() = h * f.pick(if (mega) 0.45f else 0.43f, if (mega) 0.5f else 0.44f)
    private val size get() = f.pick(if (mega) 3.9f else 4.7f, if (mega) 3.0f else 3.5f) * u
    private var time = 4f
    private val lines = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; xfermode = FxAssets.additive().xfermode }

    override fun start() {
        fx = EffectLayer(); art = SpellArt(u * 2.6f)
        arena.arena = place; arena.quality = GraphicsQuality.HIGH
        voice(boss)
        repeat(30) { arena.update(1 / 60f) }
    }

    override fun step(t: Float, dt: Float) {
        time += dt * (if (t < roarAt) 0.6f else 1f)
        arena.update(dt)
        if (t >= roarAt && t - dt < roarAt) {
            SoundEngine.vocal(Vocal.BOSS_ROAR, if (mega) 1.5f else 1.1f, if (mega) 0.8f else 1f)
            cam.kick((if (mega) 50f else 24f) * u)
            pose.phaseFlash = 1f
            fx.particles.burst(w / 2, cy, if (mega) 220 else 90, 1500f * u, boss.glow, 18f * u, 1f)
            fx.particles.sparks(w / 2, cy, 90, 1900f * u, ParticleSystem.lerpColor(boss.glow, WHITE, 0.5f), 5f * u, 0.8f)
        }
        val roaring = t >= roarAt && t < roarAt + (if (mega) 1.3f else 0.4f)
        if (roaring) {
            if (mega) cam.kick(17f * u)
            if ((t * 60f).toInt() % 8 == 0) fx.addRing(w / 2, cy - 60f * size * 0.4f, 420f * u, 1700f * u, boss.glow, 0.7f, 20f * u)
        }
        pose.charging = t >= roarAt; pose.charge = if (t >= roarAt) 1f else 0f
        pose.phaseFlash = max(0f, pose.phaseFlash - dt / (if (mega) 1.3f else 0.9f))
        repeat(2) { fx.particles.spawn(PK.GLOW, Random.nextFloat() * w, h * (0.4f + Random.nextFloat() * 0.6f), (Random.nextFloat() - 0.5f) * 90f * u, -(120f + Random.nextFloat() * 300f) * u, 1.2f, (6f + Random.nextFloat() * 12f) * u, 0f, boss.glow) }
        cam.update(dt); fx.update(dt)
    }

    override fun draw(c: Canvas, t: Float) {
        cutBlur(t, 0.16f, 0.12f)
        val a = t - roarAt
        val left = if (id.last().isDigit() && id.last().digitToInt() % 2 == 0) 1f else -1f
        if (mega) {
            // Its eyes in the dark, then the roar throws the camera back.
            val out = Ease.outCubic(a / 0.35f)
            cam.y = if (a < 0f) f.pick(0.36f, 0.27f) else f.pick(0.36f, 0.27f) + (0.5f - f.pick(0.36f, 0.27f)) * out
            cam.zoom = if (a < 0f) 2.3f + 0.25f * t else 2.5f - 1.45f * out + 0.10f * a
            cam.roll = if (a < 0f) 0f else sin(a * 1.6f) * 1.4f
        } else {
            cam.zoom = 1.32f - 0.26f * Ease.outCubic(t / 0.3f) + 0.10f * t
            cam.roll = left * (4f - 2.5f * t)
            cam.y = 0.47f
        }
        split = if (a >= 0f) (if (mega) 0.012f else 0.007f) * max(0f, 1f - a / (if (mega) 0.9f else 0.3f)) else 0f
        val dark = if (mega && a < 0f) 0.82f else 0.38f
        cam.through(c, w, h) {
            arena.draw(c, kit.f.w, kit.f.h)
            veil(c, 0xFF05030B.toInt(), dark)
            glow(c, w / 2, cy, 900f * u, boss.glow, (if (a < 0f) 0.12f else 0.45f + 0.35f * max(0f, 1f - a / 0.5f)))
            art.runeRing(c, w / 2, cy, 500f * u, boss.glow, time * 30f, if (a < 0f) 0.12f else 0.5f, 12)
            if (a >= 0f) {
                // The roar itself: lines of force around it.
                val k = max(0f, 1f - a / (if (mega) 1.4f else 0.6f))
                for (i in 0 until 40) {
                    val g = i * 0.15708f + (i * 37 % 11) * 0.02f
                    val r0 = (430f + (i * 53 % 160) + 500f * ((time * 2.4f + i * 0.31f) % 1f)) * u
                    lines.strokeWidth = (4f + i % 4 * 2f) * u; lines.color = ParticleSystem.withAlpha(ParticleSystem.lerpColor(boss.glow, WHITE, 0.4f), 0.6f * k)
                    c.drawLine(w / 2 + cos(g) * r0, cy + sin(g) * r0, w / 2 + cos(g) * (r0 + 220f * u), cy + sin(g) * (r0 + 220f * u), lines)
                }
            }
            fx.drawUnder(c)
            BossArt.draw(c, boss, w / 2, cy, size, time, 0f, if (a >= 0f) 1f else 0f, pose, fx)
            if (mega && a < 0f) veil(c, 0xFF020108.toInt(), 0.45f)
            fx.drawOver(c)
        }
        val name = boss.hebrewName.uppercase()
        if (!mega) {
            caption(c, name, max(0f, t - 0.06f), boss.glow, len, 170f)
            veil(c, ParticleSystem.lerpColor(boss.glow, WHITE, 0.5f), 0.75f * (1f - t / 0.14f))
        } else {
            val words = f.pick(name.split(' ').let { p -> if (p.size > 2) listOf(p.dropLast(1).joinToString(" "), p.last()) else p }, listOf(name))
            if (a > 0.25f) Titles.slam(c, kit.titleFont, words, words.indices.map { it * 0.25f }, a - 0.25f, len - roarAt - 0.38f, w / 2, h * f.pick(0.80f, 0.84f), w * 0.88f, f.pick(200f, 170f) * u, boss.glow)
            veil(c, 0xFF000000.toInt(), 1f - t / 0.3f)
            if (a >= 0f) veil(c, ParticleSystem.lerpColor(boss.glow, WHITE, 0.6f), 0.85f * (1f - a / 0.28f))
        }
    }
}

/** Builds [boss]'s own voice at once (the game does it in the background). */
internal fun voice(boss: Boss) {
    if (!TrailerRender.withSound) return
    SoundEngine.setBossVoice(boss)
    SoundEngine.make(SoundEngine.Job.BOSS, boss.ordinal) { kind, id, parts -> SoundEngine.accept(kind, id, parts) }
}

/** Characters on a glowing floor: a new one every beat, a new outfit in between. */
class Heroes(id: String, from: Float, to: Float) : Shot(id, from, to) {
    private val arena = ArenaBackground()
    private lateinit var fx: EffectLayer
    private lateinit var art: SpellArt
    private val cam = Cam()
    private var time = 3f
    private var last = -1

    /** Every quarter second: a character in one of its color sets, then the wizard's own skins. */
    private val looks: List<Pair<String, Gear>> by lazy {
        val h = listOf(Hero.FOX_SPIRIT, Hero.LIGHT_KNIGHT, Hero.MOON_WITCH, Hero.ROBO_MAGE, Hero.ANGEL, Hero.SPELL_PIRATE)
        h.flatMap { x -> listOf(0, 1).map { x.hebrewName to Gear(hero = x, heroVariant = it) } } +
            listOf(Skin.CELESTIAL_SAGE, Skin.SUN_KING, Skin.ABYSS_SOVEREIGN, Skin.STORMCALLER).map { it.hebrewName to it.gear(SpellTheme.NONE) }
    }
    private val each = 0.25f
    private fun glowOf(g: Gear) = if (g.hero != Hero.CLASSIC) g.hero.palette(g.heroVariant).glow else GOLD

    override fun start() {
        fx = EffectLayer(); art = SpellArt(u * 2.4f)
        arena.arena = Arena.TOWER; arena.quality = GraphicsQuality.HIGH
    }

    override fun step(t: Float, dt: Float) {
        time += dt; cam.update(dt); arena.update(dt)
        val i = (t / each).toInt().coerceAtMost(looks.lastIndex)
        if (i != last) {
            last = i
            val fresh = i % 2 == 0
            val col = glowOf(looks[i].second)
            cam.kick((if (fresh) 16f else 6f) * u)
            fx.particles.burst(w / 2, h * 0.5f, if (fresh) 110 else 60, 900f * u, col, 16f * u, 0.6f)
            fx.addRing(w / 2, h * 0.5f, 330f * u, (if (fresh) 1100f else 700f) * u, col, 0.4f, 16f * u)
            SoundEngine.play(if (fresh) Sfx.WHOOSH else Sfx.REWARD, if (fresh) 0.9f else 0.35f, 1f + (i % 4) * 0.06f)
        }
        fx.update(dt)
    }

    override fun draw(c: Canvas, t: Float) {
        cutBlur(t)
        val i = (t / each).toInt().coerceAtMost(looks.lastIndex)
        val a = t - i * each
        val (name, g) = looks[i]
        val col = glowOf(g)
        cam.zoom = 1.06f + 0.05f * max(0f, 1f - a / 0.2f)
        cam.roll = sin(t * 1.7f) * 1.2f
        cam.through(c, w, h) {
            arena.draw(c, kit.f.w, kit.f.h)
            veil(c, 0xFF0A0518.toInt(), 0.45f)
            glow(c, w / 2, h * 0.5f, f.pick(760f, 700f) * u, col, 0.5f)
            val s = f.pick(4.5f, 3.5f) * u * (if (g.hero == Hero.CLASSIC) 0.84f else 1f)
            val y = h * f.pick(0.5f, 0.51f)
            art.runeRing(c, w / 2, y, f.pick(470f, 430f) * u, col, time * 40f, 0.55f, 10)
            // The neighbours wait at the sides.
            for (d in intArrayOf(-2, 2)) looks.getOrNull((i / 2) * 2 + d)?.let { (_, o) ->
                val x = w / 2 + d / 2 * w * f.pick(0.40f, 0.27f)
                WizardArt.draw(c, x, y + 60f * u, s * 0.5f, 0xFF5B2A9E.toInt(), glowOf(o), time + d, 0f, 0f, o)
            }
            veilEdges(c)
            fx.drawUnder(c)
            val pop = 1f + 0.16f * Math.exp(-14.0 * a).toFloat()
            val pose = if ((i / 2) % 3 == 1) WizardPose.VICTORY else WizardPose.CAST
            WizardArt.draw(c, w / 2, y, s * pop, 0xFF5B2A9E.toInt(), col, time, 0f, if (pose == WizardPose.CAST) 0.8f else 0f, g, pose, min(1f, 0.5f + a * 2f))
            fx.drawOver(c)
        }
        veil(c, ParticleSystem.lerpColor(col, WHITE, 0.6f), (if (i % 2 == 0) 0.3f else 0f) * (1f - a / 0.12f))
        val s = Titles.fit(kit.titleFont, name.uppercase(), w * f.pick(0.86f, 0.5f), 110f * u, 0.05f)
        Titles.line(c, kit.titleFont, name.uppercase(), w / 2, h * f.pick(0.815f, 0.95f), s, col, 1f, 0.05f)
        // The headline stays on top the whole time.
        val head = f.pick(listOf("CHOOSE", "YOUR LEGEND"), listOf("CHOOSE YOUR LEGEND"))
        Titles.slam(c, kit.titleFont, head, listOf(0f, 0.25f), t, len - 0.13f, w / 2, h * f.pick(0.15f, 0.1f), w * f.pick(0.86f, 0.8f), f.pick(180f, 130f) * u, VIOLET)
    }

    private val edge = Paint()
    private fun veilEdges(c: Canvas) {
        edge.shader = LinearGradient(0f, 0f, w, 0f, intArrayOf(0xCC05030B.toInt(), 0x3305030B, 0, 0x3305030B, 0xCC05030B.toInt()), floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(-100f, 0f, w + 100f, h, edge)
    }
}

/** Two phones, two players, one duel: each screen runs the real game from its own side. */
class Phones(id: String, from: Float, to: Float) : Shot(id, from, to) {
    private lateinit var back: Backdrop
    private lateinit var left: Stage
    private lateinit var right: Stage
    private lateinit var fx: EffectLayer
    private lateinit var art: SpellArt
    private val cam = Cam()
    private val sw = 540; private val sh = 1140
    private val bmpL by lazy { Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888) }
    private val bmpR by lazy { Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888) }
    private var time = 0f

    /** A spell flying from one phone to the other: when, which way, what. */
    private class Volley(val at: Float, val toRight: Boolean, val spell: Spell) { var hit = false }
    private val volleys = listOf(Volley(0.7f, true, Spell.FIREBALL), Volley(1.35f, false, Spell.ICE), Volley(2.0f, true, Spell.LIGHTNING), Volley(2.3f, false, Spell.FIREBALL), Volley(2.6f, true, Spell.METEOR))
    private val flight = 0.45f
    private var nudgeL = 0f; private var nudgeR = 0f

    private fun a() = Wizard("Alex", 0xFF2A5AC8.toInt(), CYAN, 30, Gear(hero = Hero.FOX_SPIRIT))
    private fun b() = Wizard("Maya", 0xFFB02A4A.toInt(), 0xFFFF6A8A.toInt(), 30, Gear(hero = Hero.STORM_SHAMAN))

    override fun start() {
        back = Backdrop(w, h, 0xFF3A7AFF.toInt()); repeat(60) { back.step(1 / 60f) }
        left = Stage(kit, sw, sh, Arena.TOWER, 11, b(), me = a())
        right = Stage(kit, sw, sh, Arena.TOWER, 12, a(), me = b())
        for (s in listOf(left, right)) { s.scene.hideHud = false; s.warm(0.2f) }
        fx = EffectLayer(); art = SpellArt(1.9f * u)
    }

    private fun phoneX(r: Boolean) = w * f.pick(if (r) 0.745f else 0.255f, if (r) 0.815f else 0.185f)
    private val phoneY get() = h * f.pick(0.56f, 0.52f)
    private val scale get() = f.pick(0.86f, 0.80f) * u

    private fun pos(s: Volley, k: Float): Pair<Float, Float> {
        val x0 = phoneX(!s.toRight); val x1 = phoneX(s.toRight)
        val lift = sin(k * PI.toFloat()) * f.pick(270f, 120f) * u
        return (x0 + (x1 - x0) * k) to (phoneY - 190f * u - lift)
    }

    override fun step(t: Float, dt: Float) {
        time += dt
        for ((i, s) in volleys.withIndex()) {
            val from = if (s.toRight) left else right
            val to = if (s.toRight) right else left
            val d = (t - (s.at - 0.32f)) / 0.3f
            if (d in 0f..0.2f) from.alone()
            if (d in 0f..1.2f) from.drawShape(s.spell, d, sw / 2f, sh * 0.62f, sw * 0.5f)
            if (d >= 1f && d - dt / 0.3f < 1f) {
                from.newShape(); to.alone()
                if (from.engine.me.lastSpell != s.spell) from.engine.castLocal(s.spell, true)
                to.engine.foe.cooldowns.fill(0f); to.engine.foe.mana = 100f; to.engine.castFoe(s.spell)
            }
            val k = (t - s.at) / flight
            if (k in 0f..1f) {
                val (x, y) = pos(s, k)
                art.track(100 + i, x, y, dt)
                fx.particles.burst(x, y, 4, 160f * u, s.spell.baseGlow, 14f * u, 0.5f)
            }
            if (!s.hit && k >= 1f) {
                s.hit = true
                val (x, y) = pos(s, 1f)
                art.blast(s.spell.element, x, y, s.spell.baseColor, 0.8f)
                fx.particles.burst(x, y, 90, 900f * u, s.spell.baseGlow, 14f * u, 0.7f)
                SoundEngine.impact(s.spell.element, 0.8f, if (s.toRight) 0.6f else -0.6f)
                cam.kick(18f * u)
                if (s.toRight) nudgeR = 1f else nudgeL = -1f
            }
        }
        nudgeL *= 0.9f; nudgeR *= 0.9f
        for (p in listOf(left, right)) { p.scene.fx.clearTexts(); p.step(dt); p.scene.fx.clearTexts() }
        fx.update(dt); art.sweep(); art.updateBlasts(dt); back.step(dt); cam.update(dt)
    }

    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val pic = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val clip = Path()

    private fun phone(c: Canvas, st: Stage, bmp: Bitmap, right: Boolean, t: Float) {
        val pc = Canvas(bmp); pc.drawColor(0xFF000000.toInt()); st.draw(pc)
        val inK = Ease.outBack((t - 0.02f) / 0.4f, 1.2f)
        val side = if (right) 1f else -1f
        val nudge = if (right) nudgeR else nudgeL
        val x = phoneX(right) + side * (1f - inK) * w * 0.6f + nudge * 34f * u
        val y = phoneY + sin(time * 2f + side) * 9f * u
        c.save(); c.translate(x, y); c.rotate(side * f.pick(5f, 7f) + nudge * 3f); c.scale(scale, scale)
        val hw = sw / 2f; val hh = sh / 2f
        glow(c, 0f, 0f, 820f, if (right) 0xFFFF5A7A.toInt() else CYAN, 0.5f)
        val r = RectF(-hw - 20f, -hh - 20f, hw + 20f, hh + 20f)
        body.color = WHITE
        body.shader = LinearGradient(-hw, -hh, hw, hh, 0xFF3A3A48.toInt(), 0xFF0C0C12.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 74f, 74f, body)
        edge.color = if (right) 0xFFFF9AB0.toInt() else 0xFFA8F0FF.toInt(); edge.strokeWidth = 4f
        c.drawRoundRect(r, 74f, 74f, edge)
        clip.rewind(); clip.addRoundRect(-hw, -hh, hw, hh, 56f, 56f, Path.Direction.CW)
        c.save(); c.clipPath(clip); c.drawBitmap(bmp, -hw, -hh, pic); c.restore()
        body.shader = null; body.color = 0xFF050508.toInt(); c.drawRoundRect(-62f, -hh + 14f, 62f, -hh + 40f, 13f, 13f, body)
        c.restore()
    }

    override fun draw(c: Canvas, t: Float) {
        cutBlur(t)
        cam.zoom = 1.02f + 0.02f * t
        cam.through(c, w, h) {
            back.draw(c, t, rune = false)
            phone(c, left, bmpL, false, t); phone(c, right, bmpR, true, t)
            // The spells between them.
            fx.drawUnder(c)
            for ((i, s) in volleys.withIndex()) {
                val k = (t - s.at) / flight
                if (k !in 0f..1f) continue
                val (x, y) = pos(s, k)
                art.under(c, 100 + i, s.spell.element, s.spell.element2, x, y, s.spell.baseColor, 1f, time)
                when (s.spell) {
                    Spell.FIREBALL -> art.fireball(c, 100 + i, x, y, 1f, time)
                    Spell.METEOR -> art.meteor(c, 100 + i, x, y, 0.8f, time)
                    Spell.ICE -> art.iceSpike(c, 100 + i, x, y, 1f, time, s.spell.baseColor)
                    else -> art.lightningHead(c, 100 + i, x, y, 1f, time, s.spell.baseColor)
                }
                art.over(c, s.spell.element, x, y, s.spell.baseColor, 1f, time)
            }
            art.drawBlasts(c); fx.drawOver(c)
        }
        val lines = f.pick(listOf("DUEL", "YOUR FRIENDS"), listOf("DUEL", "YOUR", "FRIENDS"))
        val hit = Titles.slam(c, kit.titleFont, lines, f.pick(listOf(0.25f, 0.5f), listOf(0.25f, 0.5f, 0.75f)), t, len - 0.13f, w / 2, h * f.pick(0.16f, 0.45f), w * f.pick(0.9f, 0.33f), f.pick(210f, 150f) * u, 0xFF4A9AFF.toInt())
        split = 0.006f * hit
        if (t > 0.9f) {
            val a = min((t - 0.9f) / 0.15f, (len - 0.13f - t) / 0.13f).coerceIn(0f, 1f)
            Titles.line(c, kit.titleFont, "APP  VS  BROWSER", w / 2, h * f.pick(0.925f, 0.72f), Titles.fit(kit.titleFont, "APP  VS  BROWSER", w * f.pick(0.7f, 0.28f), 70f * u, 0.08f), WHITE, a, 0.08f)
        }
    }
}

/** 36.5-45 s: everything at once on a mega boss, a white flash, the logo and where to play. */
class Finale(id: String, from: Float, to: Float) : Shot(id, from, to) {
    private lateinit var s: Stage
    private lateinit var back: Backdrop
    private lateinit var logo: Logo
    private lateinit var fx: EffectLayer
    private val cam = Cam()
    private val salvo = listOf(Spell.METEOR, Spell.ICE, Spell.LAVA_BURST, Spell.FIREBALL, Spell.SHADOW_BOLT, Spell.FIREBALL, Spell.ICE)
    private val white = 2.5f
    private val slam = 3f
    private val cta = 5f
    private lateinit var huge: SpellArt

    override fun start() {
        s = Stage(kit, kit.f.w, kit.f.h, Arena.VOLCANO, 77, boss = Boss.MEGA_TITAN)
        voice(Boss.MEGA_TITAN)
        s.warm(0.2f)
        s.engine.castLocal(Spell.FIREBALL, true); s.run(0.3f)
        back = Backdrop(w, h, VIOLET); repeat(60) { back.step(1 / 60f) }
        logo = Logo(kit, w / 2, h * f.pick(0.42f, 0.38f), w * f.pick(0.88f, 0.74f), 250f * u)
        fx = EffectLayer(); huge = SpellArt(6.5f * u).apply { quality = GraphicsQuality.HIGH }
    }

    private fun once(t: Float, dt: Float, at: Float) = t >= at && t - dt < at

    override fun step(t: Float, dt: Float) {
        cam.update(dt)
        if (t < white + 0.1f) {
            if (once(t, dt, 0.02f)) { SoundEngine.vocal(Vocal.BOSS_ROAR, 1.2f, 0.75f); s.cam.kick(30f * u) }
            // Everything the wizard has, one after the other, all landing before the flash.
            for ((i, sp) in salvo.withIndex()) if (once(t, dt, 0.02f + i * 0.25f)) { s.alone(); s.engine.castLocal(sp, true); s.cam.kick((14f + 3f * i) * u) }
            s.speed = track(t, 0f to 1.5f, 1.5f to 1.9f, 2.05f to 1.4f, 2.2f to 0.35f, 2.5f to 0.25f)
            s.scene.fx.clearTexts(); s.step(dt); s.scene.fx.clearTexts()
        } else back.step(dt)
        if (once(t, dt, 2.1f)) {
            // The last hit is bigger than the screen.
            val y = h * f.pick(0.36f, 0.42f)
            huge.blast(Element.FIRE, w / 2, y, 0xFFFF8A2A.toInt(), 1f); huge.blast(Element.LIGHT, w / 2, y, GOLD, 1f)
            for (i in 0..3) { fx.addRing(w / 2, y, 60f * u, (1200f + 400f * i) * u, if (i % 2 == 0) GOLD else WHITE, 0.5f + 0.12f * i, 28f * u); fx.particles.burst(w / 2, y, 150, (900f + 500f * i) * u, if (i % 2 == 0) GOLD else 0xFFFF7A2A.toInt(), 20f * u, 1f) }
            fx.particles.sparks(w / 2, y, 220, 2400f * u, 0xFFFFE0A0.toInt(), 6f * u, 0.9f)
            s.cam.kick(60f * u); SoundEngine.impact(Element.FIRE, 1f)
        }
        huge.updateBlasts(dt)
        if (once(t, dt, white)) { SoundEngine.impact(Element.FIRE, 1f); SoundEngine.impact(Element.LIGHT, 1f); SoundEngine.play(Sfx.BIG_BOOM, 1f) }
        if (once(t, dt, slam)) {
            cam.kick(26f * u)
            fx.addRing(w / 2, logo.cy - logo.size * 0.35f, 80f * u, 1500f * u, WHITE, 0.7f, 22f * u)
            repeat(260) { fx.particles.spawn(PK.GLOW, w / 2 + (Random.nextFloat() - 0.5f) * w * 0.85f, logo.cy - logo.size * 0.35f, (Random.nextFloat() - 0.5f) * 700f * u, (Random.nextFloat() - 0.5f) * 900f * u, 0.9f + Random.nextFloat(), (8f + Random.nextFloat() * 14f) * u, 0f, if (it % 3 == 0) GOLD else VIOLET, dragK = 1.6f) }
        }
        if (once(t, dt, cta)) { cam.kick(14f * u); SoundEngine.play(Sfx.REWARD, 0.9f) }
        fx.update(dt)
    }

    private val btn = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(c: Canvas, t: Float) {
        blur = max(0.12f * (1f - t / 0.13f), max(0.2f * ((t - white + 0.35f) / 0.35f).coerceIn(0f, 1f) * (if (t < white) 1f else 0f), if (t >= slam) 0.07f * (1f - (t - slam) / 0.16f) else 0f)).coerceAtLeast(0f)
        split = if (t < white) 0.012f * (t / white) else 0.007f * max(0f, 1f - abs(t - slam - 0.1f) / 0.3f)
        if (t < white) {
            s.cam.y = track(t, 0f to 0.35f, 1.6f to 0.42f, 2.5f to 0.27f)
            s.cam.zoom = track(t, 0f to 1.12f, 1.2f to 1.05f, 2.0f to 1.15f, 2.5f to 1.7f) * f.pick(1f, 1.2f)
            s.cam.roll = sin(t * 2.2f) * 2f
            s.draw(c)
            huge.drawBlasts(c); fx.drawUnder(c); fx.drawOver(c)
            veil(c, WHITE, ((t - white + 0.28f) / 0.28f).coerceIn(0f, 1f).let { it * it })
            return
        }
        cam.zoom = 1f + 0.006f * (t - white)
        cam.through(c, w, h) {
            back.draw(c, t, 0.9f - 0.45f * ((t - cta) / 0.5f).coerceIn(0f, 1f))
            fx.drawOver(c)
            if (t < slam) logo.gather(c, 0.55f + 0.45f * (t - white) / (slam - white)) else logo.solid(c, t - slam)
            if (t > slam + 1f) {
                val k = t - slam - 1f
                val s = Titles.fit(kit.titleFont, "DRAW YOUR DESTINY", w * f.pick(0.8f, 0.46f), 84f * u, 0.16f)
                Titles.line(c, kit.titleFont, "DRAW YOUR DESTINY", w / 2, logo.cy + f.pick(150f, 120f) * u, s, GOLD, min(1f, k / 0.3f), 0.16f - 0.06f * Ease.outCubic(k / 1.2f), glow = 0.7f)
            }
            if (t >= cta) button(c, t - cta)
        }
        veil(c, WHITE, 1f - (t - white) / 0.5f)
        veil(c, 0xFF000000.toInt(), (t - (len - 0.6f)) / 0.55f)
    }

    private fun button(c: Canvas, t: Float) {
        val y = h * f.pick(0.62f, 0.67f)
        val k = Ease.outBack(t / 0.3f, 2.4f) * (1f + 0.025f * sin(t * 6.283f))
        val bw = 300f * u; val bh = 84f * u
        glow(c, w / 2, y, 560f * u, GOLD, 0.35f + 0.12f * sin(t * 6.283f))
        c.save(); c.scale(k, k, w / 2, y)
        btn.style = Paint.Style.FILL; btn.color = WHITE
        btn.shader = LinearGradient(0f, y - bh, 0f, y + bh, intArrayOf(0xFFFFE9A0.toInt(), 0xFFFFB627.toInt(), 0xFFD9790F.toInt()), null, Shader.TileMode.CLAMP)
        c.drawRoundRect(w / 2 - bw, y - bh, w / 2 + bw, y + bh, bh, bh, btn)
        btn.shader = null; btn.style = Paint.Style.STROKE; btn.strokeWidth = 6f * u; btn.color = 0xFFFFF6D8.toInt()
        c.drawRoundRect(w / 2 - bw, y - bh, w / 2 + bw, y + bh, bh, bh, btn)
        btn.style = Paint.Style.FILL; btn.color = 0xFF3A1A04.toInt(); btn.typeface = kit.titleFont; btn.textSize = 86f * u; btn.textAlign = Paint.Align.CENTER; btn.letterSpacing = 0.03f
        c.drawText("PLAY NOW", w / 2, y + 31f * u, btn)
        c.restore()
        val a = ((t - 0.3f) / 0.3f).coerceIn(0f, 1f)
        btn.typeface = kit.plainFont; btn.letterSpacing = 0.01f; btn.color = ParticleSystem.withAlpha(WHITE, a)
        btn.textSize = Titles.fit(kit.plainFont, Film.SITE, w * 0.86f, 72f * u, 0.01f)
        c.drawText(Film.SITE, w / 2, y + f.pick(190f, 172f) * u, btn)
        btn.textSize = 50f * u; btn.color = ParticleSystem.withAlpha(0xFFD8CCFF.toInt(), a)
        c.drawText("Free  ·  Android & browser", w / 2, y + f.pick(270f, 246f) * u, btn)
    }
}
