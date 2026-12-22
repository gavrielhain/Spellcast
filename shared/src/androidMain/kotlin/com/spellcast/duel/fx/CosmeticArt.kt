package com.spellcast.duel.fx

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.spellcast.duel.game.Aura
import com.spellcast.duel.game.SpellColors
import com.spellcast.duel.game.Victory
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Auras and victory animations, drawn around [WizardArt]'s figure. Everything is a function of
 * time (no particle state), so the same look shows in a battle, the wardrobe preview and the
 * lobby. Coordinates follow the figure: body center (cx, cy), feet near cy + 76s.
 */
object CosmeticArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val add = FxAssets.additive()
    private val addStroke = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()
    private val rect = RectF()
    private const val TAU = (2.0 * PI).toFloat()

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) {
        if (a > 0.01f) WizardArt.glowSprite(c, x, y, r, color, a.coerceAtMost(1f))
    }
    private fun alpha(c: Int, a: Float) = ParticleSystem.withAlpha(c, a.coerceIn(0f, 1f))
    private fun hue(h: Float, sat: Float = 0.75f) = SpellColors.hsv(((h % 360f) + 360f) % 360f, sat, 1f)
    /** A repeating 0..1 phase for particle [i] of [n] moving at [speed] cycles a second. */
    private fun phase(time: Float, speed: Float, i: Int, n: Int) = ((time * speed + i / n.toFloat() + i * 0.137f) % 1f + 1f) % 1f
    /** A stable pseudo-random value in -1..1 for [i]. */
    private fun jitter(i: Int, salt: Int = 0) = sin(i * 12.9898f + salt * 78.233f) * 0.5f + sin(i * 4.1f + salt) * 0.5f

    // ------------------------------------------------------------------
    // Auras.
    // ------------------------------------------------------------------

    /**
     * Draws [aura] around the wizard. Called twice: [front] false behind the body (glows, rings on
     * the floor, the far half of anything that circles), then [front] true over it.
     */
    fun aura(c: Canvas, aura: Aura, cx: Float, cy: Float, s: Float, time: Float, front: Boolean) {
        if (aura == Aura.NONE) return
        val feet = cy + 76f * s
        if (!front) glow(c, cx, cy + 10f * s, 100f * s, aura.c1, 0.14f + 0.05f * sin(time * 2f))
        when (aura) {
            Aura.NONE -> {}
            Aura.EMBERS -> rising(c, cx, feet, s, time, 10, aura.c1, aura.c2, 0.55f, front, size = 5f)
            Aura.FROST -> {
                if (!front) {
                    // Cold mist pooling at the feet.
                    for (i in 0 until 4) glow(c, cx + (i - 1.5f) * 24f * s + sin(time + i) * 6f * s, feet - 2f * s, 22f * s, aura.c1, 0.22f)
                }
                for (i in 0 until 9) {
                    val ph = phase(time, 0.18f, i, 9)
                    val x = cx + jitter(i) * 64f * s + sin(time * 1.3f + i) * 8f * s
                    val y = cy - 80f * s + ph * 160f * s
                    if ((i % 2 == 0) != front) continue
                    flake(c, x, y, (3f + (i % 3)) * s, time * 40f + i * 30f, aura.c2, sin(ph * PI.toFloat()) * 0.9f)
                }
            }
            Aura.SPARKS -> {
                if (!front) return
                // Little arcs jumping around the body, each one a few frames long.
                for (i in 0 until 5) {
                    val slot = (time * 6f + i * 0.37f).toInt()
                    val live = (time * 6f + i * 0.37f) % 1f
                    if (live > 0.45f) continue
                    val a = jitter(slot * 7 + i) * PI.toFloat()
                    val r = (50f + 14f * jitter(slot + i, 3)) * s
                    val x0 = cx + cos(a) * r; val y0 = cy + 6f * s + sin(a) * r * 1.2f
                    addStroke.strokeWidth = 1.6f * s
                    addStroke.color = alpha(aura.c2, 1f - live * 2f)
                    path.rewind(); path.moveTo(x0, y0)
                    var x = x0; var y = y0
                    for (k in 1..4) {
                        x += (cos(a + PI.toFloat() / 2f) * 6f + jitter(slot + k, i) * 6f) * s
                        y += (sin(a + PI.toFloat() / 2f) * 6f + jitter(slot - k, i) * 6f) * s
                        path.lineTo(x, y)
                    }
                    c.drawPath(path, addStroke)
                    glow(c, x0, y0, 9f * s, aura.c1, 0.6f * (1f - live * 2f))
                }
            }
            Aura.PETALS -> {
                for (i in 0 until 10) {
                    val a = time * 0.7f + i * (TAU / 10f)
                    val inFront = sin(a) > 0f
                    if (inFront != front) continue
                    val r = (56f + 8f * sin(time + i)) * s
                    val y = cy + 10f * s + sin(a) * 14f * s + sin(time * 1.7f + i * 2f) * 26f * s
                    petal(c, cx + cos(a) * r, y, (3.5f + (i % 3)) * s, time * 100f + i * 50f, if (i % 3 == 0) aura.c2 else aura.c1, if (inFront) 0.95f else 0.55f)
                }
            }
            Aura.RUNES -> {
                ring(c, cx, feet, 62f * s, 14f * s, aura.c1, 0.5f, 1.6f * s, front)
                for (i in 0 until 8) {
                    val a = time * 0.8f + i * (TAU / 8f)
                    val inFront = sin(a) > 0f
                    if (inFront != front) continue
                    val x = cx + cos(a) * 62f * s
                    val y = feet + sin(a) * 14f * s - 6f * s - abs(sin(time * 2f + i)) * 6f * s
                    addStroke.strokeWidth = 1.6f * s
                    addStroke.color = alpha(if (i % 2 == 0) aura.c2 else aura.c1, if (inFront) 0.95f else 0.5f)
                    rune(c, x, y, 5f * s, i)
                    glow(c, x, y, 10f * s, aura.c1, if (inFront) 0.45f else 0.2f)
                }
            }
            Aura.STARFIELD -> {
                for (i in 0 until 14) {
                    if ((i % 2 == 0) != front) continue
                    val x = cx + jitter(i) * 80f * s
                    val y = cy - 20f * s + jitter(i, 5) * 90f * s
                    val tw = 0.5f + 0.5f * sin(time * (2f + (i % 3)) + i * 1.9f)
                    star(c, x, y, (2f + 2.5f * tw) * s, if (i % 3 == 0) aura.c2 else aura.c1, 0.35f + 0.65f * tw)
                }
            }
            Aura.SHADOW -> {
                if (!front) {
                    // Dark smoke curling up behind the wizard.
                    for (i in 0 until 7) {
                        val ph = phase(time, 0.3f, i, 7)
                        val x = cx + jitter(i) * 46f * s + sin(time + i) * 10f * s
                        val y = feet - ph * 150f * s
                        paint.color = alpha(aura.c2, 0.5f * sin(ph * PI.toFloat()))
                        c.drawCircle(x, y, (10f + 16f * ph) * s, paint)
                    }
                }
                rising(c, cx, feet, s, time, 6, aura.c1, aura.c1, 0.3f, front, size = 4f)
            }
            Aura.HALO -> {
                val hy = cy - 92f * s + sin(time * 1.5f) * 2f * s
                if (!front) {
                    // Slow light rays behind the wizard.
                    for (i in 0 until 10) {
                        val a = time * 0.25f + i * (TAU / 10f)
                        addStroke.strokeWidth = 6f * s
                        addStroke.color = alpha(aura.c1, 0.12f + 0.06f * sin(time * 2f + i))
                        c.drawLine(cx + cos(a) * 30f * s, cy + sin(a) * 30f * s, cx + cos(a) * 120f * s, cy + sin(a) * 120f * s, addStroke)
                    }
                }
                ring(c, cx, hy, 24f * s, 6f * s, aura.c1, 0.95f, 2.6f * s, front)
                if (front) glow(c, cx, hy, 26f * s, aura.c1, 0.35f)
            }
            Aura.PHOENIX -> {
                ring(c, cx, feet, 58f * s, 13f * s, aura.c1, 0.6f, 2.4f * s, front)
                for (i in 0 until 12) {
                    val a = i * (TAU / 12f) + time * 0.5f
                    val inFront = sin(a) > 0f
                    if (inFront != front) continue
                    val x = cx + cos(a) * 58f * s
                    val y = feet + sin(a) * 13f * s
                    flame(c, x, y, (10f + 6f * sin(time * 9f + i * 1.7f)) * s, if (i % 2 == 0) aura.c1 else aura.c2, if (inFront) 0.85f else 0.45f)
                }
                rising(c, cx, feet, s, time, 6, aura.c2, aura.c1, 0.7f, front, size = 4f)
            }
            Aura.PRISM -> {
                // A turning rainbow ring at the feet, prismatic shards orbiting, rainbow light.
                for (k in 0 until 3) {
                    val r = (52f + k * 10f) * s
                    ring(c, cx, feet, r, r * 0.22f, hue(time * 60f + k * 120f), 0.55f, 2f * s, front)
                }
                for (i in 0 until 8) {
                    val a = time * 1.2f + i * (TAU / 8f)
                    val inFront = sin(a) > 0f
                    if (inFront != front) continue
                    val x = cx + cos(a) * 70f * s
                    val y = cy + 4f * s + sin(a) * 20f * s + sin(time * 2f + i) * 12f * s
                    val col = hue(time * 90f + i * 45f)
                    shard(c, x, y, 6f * s, time * 80f + i * 40f, col, if (inFront) 1f else 0.5f)
                    glow(c, x, y, 14f * s, col, if (inFront) 0.5f else 0.25f)
                }
                if (front) for (i in 0 until 6) {
                    val ph = phase(time, 0.4f, i, 6)
                    glow(c, cx + jitter(i) * 50f * s, feet - ph * 140f * s, (5f - 3f * ph) * s, hue(time * 120f + i * 60f), 0.9f * sin(ph * PI.toFloat()))
                }
            }
            Aura.VOID -> {
                if (!front) {
                    // A dark vortex on the floor, sucking in light.
                    rect.set(cx - 70f * s, feet - 16f * s, cx + 70f * s, feet + 16f * s)
                    paint.color = alpha(aura.c2, 0.75f)
                    c.drawOval(rect, paint)
                    for (k in 0 until 3) {
                        val r = (64f - k * 18f) * s
                        ring(c, cx, feet, r, r * 0.22f, if (k % 2 == 0) aura.c1 else 0xFF00FFC8.toInt(), 0.5f, 1.6f * s, false)
                        ring(c, cx, feet, r, r * 0.22f, if (k % 2 == 0) aura.c1 else 0xFF00FFC8.toInt(), 0.5f, 1.6f * s, true)
                    }
                }
                // Motes spiralling inward and down into it.
                for (i in 0 until 12) {
                    val ph = phase(time, 0.35f, i, 12)
                    val a = i * (TAU / 12f) + ph * 5f + time * 0.4f
                    val inFront = sin(a) > 0f
                    if (inFront != front) continue
                    val r = (90f * (1f - ph) + 6f) * s
                    val x = cx + cos(a) * r
                    val y = feet - 70f * s * (1f - ph) + sin(a) * r * 0.25f
                    glow(c, x, y, (6f - 3f * ph) * s, if (i % 2 == 0) aura.c1 else 0xFF00FFC8.toInt(), 0.9f * sin(ph * PI.toFloat()))
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Victory animations.
    // ------------------------------------------------------------------

    /** Extra height the wizard rises by in the victory pose (levitation). */
    fun victoryLift(v: Victory, s: Float, time: Float, k: Float): Float = when (v) {
        Victory.LEVITATE, Victory.THRONE -> (22f + 5f * sin(time * 2f)) * s * k
        else -> 0f
    }

    /** Whether the wizard keeps the default happy bounce (levitating wizards float instead). */
    fun victoryBounces(v: Victory) = v != Victory.LEVITATE && v != Victory.THRONE

    /** The horizontal squash of a pirouette (1 = facing front), for the spin victory. */
    fun victorySpin(v: Victory, time: Float, k: Float): Float {
        if (v != Victory.SPIN) return 1f
        val ph = (time * 0.6f) % 1f
        if (ph > 0.4f) return 1f
        val a = (ph / 0.4f) * TAU
        return 1f - (1f - cos(a)).coerceAtMost(2f) * 0.5f * k * 0.92f
    }

    /** Draws [v]'s celebration: [front] false behind the body, true over it. [k] eases it in. */
    fun victory(c: Canvas, v: Victory, cx: Float, cy: Float, s: Float, time: Float, k: Float, front: Boolean) {
        if (k <= 0f) return
        val feet = cy + 76f * s
        when (v) {
            Victory.NONE -> {}
            Victory.SPIN -> if (!front) {
                // A swirl of light circling the wizard as it spins.
                for (i in 0 until 10) {
                    val a = time * 5f + i * (TAU / 10f)
                    glow(c, cx + cos(a) * 46f * s, feet - 10f * s - i * 8f * s, 7f * s, if (i % 2 == 0) v.c1 else v.c2, 0.7f * k)
                }
            }
            Victory.FIREWORKS -> if (!front) {
                for (i in 0 until 4) {
                    val ph = phase(time, 0.45f, i, 4)
                    val bx = cx + jitter(i, 2) * 90f * s
                    val by = cy - 110f * s - abs(jitter(i, 4)) * 50f * s
                    val col = if (i % 2 == 0) v.c1 else v.c2
                    if (ph < 0.3f) {
                        // The rocket climbing.
                        val t = ph / 0.3f
                        glow(c, bx, feet + (by - feet) * t, 5f * s, 0xFFFFF0C0.toInt(), 0.9f * k)
                    } else {
                        // The burst: a ring of sparks falling as it fades.
                        val t = (ph - 0.3f) / 0.7f
                        val r = (10f + 46f * (1f - (1f - t) * (1f - t))) * s
                        for (j in 0 until 14) {
                            val a = j * (TAU / 14f)
                            glow(c, bx + cos(a) * r, by + sin(a) * r + t * t * 30f * s, (5f - 3f * t) * s, if (j % 3 == 0) 0xFFFFFFFF.toInt() else col, (1f - t) * k)
                        }
                        if (t < 0.15f) glow(c, bx, by, 40f * s, col, (1f - t / 0.15f) * 0.6f * k)
                    }
                }
            }
            Victory.LEVITATE -> if (!front) {
                // A turning magic circle under the floating wizard.
                val y = feet + 18f * s
                ring(c, cx, y, 54f * s, 12f * s, v.c1, 0.8f * k, 2.2f * s, false)
                ring(c, cx, y, 54f * s, 12f * s, v.c1, 0.8f * k, 2.2f * s, true)
                ring(c, cx, y, 40f * s, 9f * s, v.c2, 0.6f * k, 1.4f * s, true)
                for (i in 0 until 6) {
                    val a = -time * 1.2f + i * (TAU / 6f)
                    addStroke.strokeWidth = 1.4f * s
                    addStroke.color = alpha(v.c2, 0.8f * k)
                    rune(c, cx + cos(a) * 47f * s, y + sin(a) * 10.5f * s, 3.2f * s, i)
                }
                glow(c, cx, y, 50f * s, v.c1, 0.35f * k)
            }
            Victory.STAR_RAIN -> {
                for (i in 0 until 12) {
                    if ((i % 2 == 0) != front) continue
                    val ph = phase(time, 0.5f, i, 12)
                    val x = cx + jitter(i, 1) * 100f * s - ph * 20f * s
                    val y = cy - 140f * s + ph * 230f * s
                    star(c, x, y, (3f + (i % 3) * 1.5f) * s, if (i % 3 == 0) v.c2 else v.c1, k * sin(ph * PI.toFloat()))
                }
            }
            Victory.PHOENIX -> if (!front) {
                // Fiery wings unfolding behind the wizard, beating slowly.
                val beat = sin(time * 3f) * 0.12f
                for (side in intArrayOf(-1, 1)) {
                    for (f in 0 until 6) {
                        val a = (-0.25f - f * 0.22f - beat) * k
                        val len = (70f + f * 10f) * s * k
                        val bx = cx + side * 10f * s
                        val by = cy - 10f * s
                        val tx = bx + side * cos(a) * len
                        val ty = by + sin(a) * len
                        path.rewind()
                        path.moveTo(bx, by)
                        path.quadTo((bx + tx) / 2f + side * 6f * s, (by + ty) / 2f - 14f * s, tx, ty)
                        path.quadTo((bx + tx) / 2f, (by + ty) / 2f + 8f * s, bx, by + 8f * s)
                        path.close()
                        add.color = alpha(if (f % 2 == 0) v.c1 else v.c2, 0.75f * k)
                        c.drawPath(path, add)
                        glow(c, tx, ty, 10f * s, v.c2, 0.6f * k)
                    }
                }
                rising(c, cx, feet, s, time, 10, v.c2, v.c1, 0.9f, true, size = 5f, spread = 70f)
            }
            Victory.THRONE -> {
                if (!front) {
                    // Turning golden rays and a floating royal dais.
                    for (i in 0 until 12) {
                        val a = time * 0.4f + i * (TAU / 12f)
                        addStroke.strokeWidth = 7f * s
                        addStroke.color = alpha(if (i % 2 == 0) v.c1 else v.c2, 0.18f * k)
                        c.drawLine(cx + cos(a) * 30f * s, cy + sin(a) * 30f * s, cx + cos(a) * 150f * s, cy + sin(a) * 150f * s, addStroke)
                    }
                    val y = feet + 20f * s
                    rect.set(cx - 50f * s, y - 6f * s, cx + 50f * s, y + 12f * s)
                    paint.color = alpha(0xFF8A2A6A.toInt(), k)
                    c.drawRoundRect(rect, 6f * s, 6f * s, paint)
                    rect.set(cx - 56f * s, y - 10f * s, cx + 56f * s, y)
                    paint.color = alpha(v.c1, k)
                    c.drawRoundRect(rect, 4f * s, 4f * s, paint)
                    glow(c, cx, y, 60f * s, v.c1, 0.35f * k)
                } else {
                    // A crown of light above the head, and golden confetti.
                    val hy = cy - 104f * s + sin(time * 2f) * 3f * s
                    for (i in 0 until 5) {
                        val x = cx + (i - 2) * 9f * s
                        val h = (if (i == 2) 16f else if (i % 2 == 1) 9f else 12f) * s
                        addStroke.strokeWidth = 2.4f * s
                        addStroke.color = alpha(v.c1, 0.95f * k)
                        c.drawLine(x, hy, x, hy - h, addStroke)
                        glow(c, x, hy - h, 5f * s, if (i == 2) v.c2 else v.c1, 0.9f * k)
                    }
                    addStroke.strokeWidth = 2.4f * s
                    c.drawLine(cx - 20f * s, hy, cx + 20f * s, hy, addStroke)
                    for (i in 0 until 10) {
                        val ph = phase(time, 0.4f, i, 10)
                        val x = cx + jitter(i, 9) * 90f * s + sin(time * 3f + i) * 6f * s
                        val y = cy - 130f * s + ph * 200f * s
                        rect.set(x - 2.5f * s, y - 1.2f * s, x + 2.5f * s, y + 1.2f * s)
                        c.save(); c.rotate(time * 200f + i * 40f, x, y)
                        paint.color = alpha(if (i % 2 == 0) v.c1 else v.c2, k * sin(ph * PI.toFloat()))
                        c.drawRect(rect, paint)
                        c.restore()
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Previews (the wardrobe shop).
    // ------------------------------------------------------------------

    /**
     * A spell orb looping around the wizard on an ellipse (rx, ry), leaving [trail] behind it, so a
     * trail can be seen before buying it. [core] is the orb's own color.
     */
    fun trailPreview(c: Canvas, trail: com.spellcast.duel.game.Trail, cx: Float, cy: Float, rx: Float, ry: Float, s: Float, time: Float, core: Int) {
        val speed = 1.4f
        val n = 22
        for (i in n downTo 1) {
            val a = time * speed - i * 0.07f
            val x = cx + cos(a) * rx
            val y = cy + sin(a) * ry
            val f = 1f - i / (n + 1f)
            val col = when (trail) {
                com.spellcast.duel.game.Trail.RAINBOW -> hue(time * 200f + i * 16f)
                else -> if (i % 2 == 0) trail.c1 else trail.c2
            }
            when (trail) {
                com.spellcast.duel.game.Trail.NONE -> glow(c, x, y, 8f * s * f, core, 0.25f * f)
                com.spellcast.duel.game.Trail.BUBBLES -> {
                    addStroke.strokeWidth = 1.2f * s; addStroke.color = alpha(col, 0.8f * f)
                    c.drawCircle(x + jitter(i) * 6f * s, y - (1f - f) * 18f * s, (2f + (1f - f) * 5f) * s, addStroke)
                }
                com.spellcast.duel.game.Trail.PETALS -> petal(c, x + jitter(i) * 8f * s, y + (1f - f) * 20f * s, 3.4f * s, time * 120f + i * 40f, col, f)
                com.spellcast.duel.game.Trail.RUNES -> if (i % 3 == 0) {
                    addStroke.strokeWidth = 1.4f * s; addStroke.color = alpha(col, f)
                    rune(c, x, y - (1f - f) * 8f * s, 4f * s, i)
                }
                com.spellcast.duel.game.Trail.LIGHTNING -> if (i < n - 1) {
                    val a2 = time * speed - (i + 1) * 0.07f
                    addStroke.strokeWidth = 2f * s * f; addStroke.color = alpha(col, f)
                    c.drawLine(x + jitter(i + (time * 20f).toInt()) * 5f * s, y + jitter(i, 2) * 5f * s, cx + cos(a2) * rx, cy + sin(a2) * ry, addStroke)
                }
                com.spellcast.duel.game.Trail.RIBBON -> {
                    val w = sin(a * 7f) * 9f * s
                    glow(c, x, y + w, 6f * s * f + 2f * s, trail.c1, 0.8f * f)
                    glow(c, x, y - w, 6f * s * f + 2f * s, trail.c2, 0.8f * f)
                }
                com.spellcast.duel.game.Trail.STARDUST -> glow(c, x + jitter(i) * 5f * s, y + (1f - f) * 16f * s, 3.5f * s, col, f)
                com.spellcast.duel.game.Trail.SPARKLE -> if (i % 2 == 0) star(c, x + jitter(i) * 6f * s, y + jitter(i, 3) * 6f * s, 3.5f * s * f + 1f, col, f) else glow(c, x, y, 5f * s, col, 0.5f * f)
                else -> glow(c, x, y, (12f * f + 2f) * s, col, 0.85f * f)
            }
        }
        val x = cx + cos(time * speed) * rx
        val y = cy + sin(time * speed) * ry
        glow(c, x, y, 22f * s, core, 0.7f)
        add.color = 0xFFFFFFFF.toInt()
        c.drawCircle(x, y, 4f * s, add)
    }

    // ------------------------------------------------------------------
    // Shapes.
    // ------------------------------------------------------------------

    /** Glowing motes rising from the floor around the wizard. */
    private fun rising(
        c: Canvas, cx: Float, feet: Float, s: Float, time: Float, n: Int, c1: Int, c2: Int, speed: Float, front: Boolean,
        size: Float, spread: Float = 56f,
    ) {
        for (i in 0 until n) {
            if ((i % 2 == 0) != front) continue
            val ph = phase(time, speed * (0.8f + 0.4f * abs(jitter(i, 7))), i, n)
            val x = cx + jitter(i) * spread * s + sin(time * 2f + i * 1.3f) * 6f * s
            val y = feet - ph * 170f * s
            glow(c, x, y, (size - 2.5f * ph) * s, if (i % 3 == 0) c2 else c1, 0.95f * sin(ph * PI.toFloat()))
        }
    }

    /** Half of a flat ellipse on the floor: the far half when [front] is false. */
    private fun ring(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int, a: Float, w: Float, front: Boolean) {
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        addStroke.strokeWidth = w
        addStroke.color = alpha(color, a)
        c.drawArc(rect, if (front) 0f else 180f, 180f, false, addStroke)
    }

    private fun star(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) {
        if (a <= 0.01f) return
        path.rewind()
        for (i in 0 until 8) {
            val rr = if (i % 2 == 0) r else r * 0.32f
            val ang = -PI.toFloat() / 2f + i * (PI.toFloat() / 4f)
            if (i == 0) path.moveTo(x + cos(ang) * rr, y + sin(ang) * rr) else path.lineTo(x + cos(ang) * rr, y + sin(ang) * rr)
        }
        path.close()
        add.color = alpha(color, a)
        c.drawPath(path, add)
        glow(c, x, y, r * 2.4f, color, a * 0.45f)
    }

    private fun petal(c: Canvas, x: Float, y: Float, r: Float, rot: Float, color: Int, a: Float) {
        if (a <= 0.01f) return
        c.save()
        c.rotate(rot, x, y)
        rect.set(x - r, y - r * 0.55f, x + r, y + r * 0.55f)
        paint.color = alpha(color, a)
        c.drawOval(rect, paint)
        c.restore()
    }

    private fun flake(c: Canvas, x: Float, y: Float, r: Float, rot: Float, color: Int, a: Float) {
        if (a <= 0.01f) return
        addStroke.strokeWidth = r * 0.3f
        addStroke.color = alpha(color, a)
        for (i in 0 until 3) {
            val ang = rot * PI.toFloat() / 180f + i * (PI.toFloat() / 3f)
            c.drawLine(x - cos(ang) * r, y - sin(ang) * r, x + cos(ang) * r, y + sin(ang) * r, addStroke)
        }
        glow(c, x, y, r * 2f, color, a * 0.3f)
    }

    private fun flame(c: Canvas, x: Float, y: Float, h: Float, color: Int, a: Float) {
        path.rewind()
        path.moveTo(x - h * 0.3f, y)
        path.quadTo(x - h * 0.25f, y - h * 0.6f, x, y - h)
        path.quadTo(x + h * 0.25f, y - h * 0.6f, x + h * 0.3f, y)
        path.close()
        add.color = alpha(color, a)
        c.drawPath(path, add)
    }

    private fun shard(c: Canvas, x: Float, y: Float, r: Float, rot: Float, color: Int, a: Float) {
        c.save()
        c.rotate(rot, x, y)
        path.rewind()
        path.moveTo(x, y - r * 1.4f); path.lineTo(x + r * 0.6f, y); path.lineTo(x, y + r * 1.4f); path.lineTo(x - r * 0.6f, y); path.close()
        paint.color = alpha(0xFFFFFFFF.toInt(), a * 0.85f)
        c.drawPath(path, paint)
        add.color = alpha(color, a)
        c.drawPath(path, add)
        c.restore()
    }

    /** A small glowing rune glyph (one of four shapes), drawn with [addStroke]. */
    private fun rune(c: Canvas, x: Float, y: Float, r: Float, kind: Int) {
        when (kind % 4) {
            0 -> { c.drawLine(x, y - r, x, y + r, addStroke); c.drawLine(x, y - r * 0.2f, x + r * 0.8f, y - r, addStroke) }
            1 -> { c.drawLine(x - r * 0.7f, y + r, x, y - r, addStroke); c.drawLine(x, y - r, x + r * 0.7f, y + r, addStroke) }
            2 -> { c.drawLine(x - r * 0.7f, y - r, x + r * 0.7f, y + r, addStroke); c.drawLine(x + r * 0.7f, y - r, x - r * 0.7f, y + r, addStroke) }
            else -> { c.drawLine(x, y - r, x, y + r, addStroke); c.drawLine(x - r * 0.7f, y, x + r * 0.7f, y, addStroke) }
        }
    }
}
