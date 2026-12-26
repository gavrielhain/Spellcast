package com.spellcast.duel.fx.scenery

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.spellcast.duel.fx.FxAssets
import com.spellcast.duel.game.Element
import com.spellcast.duel.game.GraphicsQuality
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Shows a [Place]: six painted layers that slide against each other, and everything alive between them.
 *
 *  0 sky, 1 distant scenery, 2 middle scenery, 3 the ground, 4 near scenery (both sides), 5 foreground
 *  (drawn after the fighters, see [drawFront]).
 *
 * The layers are painted once, on a background thread, into bitmaps: distant ones small (they are soft
 * anyway), near ones sharp. The last places stay cached until [release].
 */
class Stage {
    var place: Place = Place.TOWER
        set(v) { if (field != v) { field = v; dirty = true } }
    internal var look = Look(false, false, 0)
        private set
    var quality = GraphicsQuality.HIGH
        set(v) { if (field != v) { field = v; dirty = true } }
    /** Over the camera picture: the scenery frames it instead of covering it. */
    var camera = false
    /** 0..1: how busy the spells are. */
    var load = 0f
    /** Where the player's hand is, -1..1. */
    var lean = 0f
    /** How the phone is held, -1..1 each way. */
    var tiltX = 0f
    var tiltY = 0f
    /** Pixels: where the opponent's feet are (0 = the usual place). */
    var standY = 0f
        set(v) { if (abs(field - v) > 1f) { field = v; dirty = true } }

    var waveX = 0f; var waveY = 0f; var waveR = 0f; var waveAmp = 0f

    fun boss(on: Boolean, mega: Boolean, accent: Int) {
        val n = Look(on, mega, accent)
        if (n.key != look.key) { look = n; dirty = true }
    }

    // ------------------------------------------------------------------ painting

    internal class Built(val key: String, val boss: Boolean, val quality: Int) {
        val layers = arrayOfNulls<Bitmap>(LAYERS)
        /** The part of the height each layer really covers (0..1): empty strips are not kept nor drawn. */
        val top = FloatArray(LAYERS)
        val bottom = FloatArray(LAYERS) { 1f }
        val live = Live()
        /** Where the ground meets the scenery (units). */
        var horizon = 300f
        @Volatile var ready = false
        @Volatile var dropped = false
        var users = 0
        fun free() { dropped = true; for (i in layers.indices) { layers[i]?.recycle(); layers[i] = null }; for (p in live.pieces) p.bmp.recycle(); ready = false }
    }

    private var dirty = true
    private var w = 0
    private var h = 0
    /** Pixels per unit. */
    private var u = 1f
    private var hu = 867f
    private var built: Built? = null
    /** 0..1: the painted place fading in over the first quick picture. */
    private var fadeIn = 0f
    private var dusk: Shader? = null

    private fun key() = "$place/${look.key}/$w/$h/${if (quality >= GraphicsQuality.HIGH) 3 else quality.ordinal}/${standY.toInt() / 4}"

    private fun prepare(width: Int, height: Int) {
        if (width == w && height == h && !dirty) return
        w = width; h = height; dirty = false
        u = w / 400f; hu = h / u
        val old = built
        val k = key()
        if (old?.key == k) return
        // Quality lowered in the middle of a fight: the painted layers stay, only the moving things get fewer.
        if (old != null && old.ready && old.key.substringBeforeLast('/').substringBeforeLast('/') == k.substringBeforeLast('/').substringBeforeLast('/') && standY.toInt() / 4 == old.key.substringAfterLast('/').toInt() && quality.ordinal < old.quality) return
        built = take(k, look.boss, min(quality.ordinal, GraphicsQuality.HIGH.ordinal))
        old?.let { drop(it) }
        val d = Scenery.of(place).dusk(look)
        dusk = LinearGradient(0f, 0f, 0f, h.toFloat(), d, null, Shader.TileMode.CLAMP)
        if (built!!.ready) fadeIn = 1f else { fadeIn = 0f; start(built!!) }
        if (sync) fadeIn = 1f
        dots = 0
        for (i in 0 until LIGHTS) ll[i] = 0f
        for (i in 0 until MARKS) markLife[i] = 0f
    }

    private fun start(b: Built) {
        val s = Scenery.of(place); val v = look; val q = quality
        val gyPx = if (standY > 0f) standY / u else hu * 0.21f + 76f
        val width = w; val unit = u; val height = hu
        b.horizon = gyPx + 44f
        if (sync) { for (i in 0 until LAYERS) paint(b, s, v, q, i, width, unit, height, gyPx); finish(b); return }
        fun step(i: Int) {
            // One layer at a time: on the web each is a pause between two frames.
            Thread({
                try {
                    if (!b.dropped) paint(b, s, v, q, i, width, unit, height, gyPx)
                    if (b.dropped) b.free() else if (i + 1 < LAYERS) step(i + 1) else finish(b)
                } catch (e: Throwable) { com.spellcast.duel.diag.ErrorLog.note("scenery ${b.key} $i", e) }
            }, "scenery").apply { priority = Thread.MIN_PRIORITY + 1; isDaemon = true; start() }
        }
        step(0)
    }

    private fun paint(b: Built, s: Scenery, v: Look, q: GraphicsQuality, i: Int, width: Int, unit: Float, height: Float, gyU: Float) {
        val cut = when (q) { GraphicsQuality.LOW -> 0.55f; GraphicsQuality.MEDIUM -> 0.8f; else -> 1f }
        // No layer needs more than 1080 pixels across, however sharp the screen.
        val base = min(unit, 2.7f)
        val res = (base * RES[i] * cut).coerceAtLeast(min(unit, 0.6f))
        val bw = ((400f + 2 * MX) * res).toInt().coerceAtLeast(8)
        val bh = ((height + 2 * MY) * res).toInt().coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(res, res); c.translate(MX, MY)
        val k = Ink(c, height, 7919 * (i + 1) + b.key.substringBefore('/').hashCode())
        k.gy = gyU; k.hz = gyU + 44f; k.layer = i; k.res = res; k.live = b.live
        with(s) {
            with(k) {
                air(v)
                k.haze = when (i) { 0 -> 0f; 1 -> 0.5f; 2 -> 0.2f; else -> 0f }
                when (i) { 0 -> sky(v); 1 -> far(v); 2 -> mid(v); 3 -> ground(v); 4 -> { near(v); frame(0.72f) }; else -> { front(v); frame(0.5f) } }
            }
        }
        b.layers[i] = if (i == 0) bmp else trimmed(b, i, bmp)
    }

    /** Cuts the empty strips above and below a painted layer: less memory, and fewer pixels to draw in every frame. */
    private fun trimmed(b: Built, i: Int, bmp: Bitmap): Bitmap {
        val row = IntArray(bmp.width); val n = bmp.height; val step = 4
        fun empty(y: Int): Boolean { bmp.getPixels(row, 0, bmp.width, 0, y, bmp.width, 1); for (p in row) if (p ushr 24 > 2) return false; return true }
        var a = 0; while (a < n - step && empty(a)) a += step
        var z = n - 1; while (z > a + step && empty(z)) z -= step
        a = max(0, a - step); z = min(n, z + 1 + step)
        if (z - a > n * 0.9f) return bmp
        val out = Bitmap.createBitmap(bmp.width, z - a, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(bmp, 0f, -a.toFloat(), null)
        bmp.recycle()
        b.top[i] = a / n.toFloat(); b.bottom[i] = z / n.toFloat()
        return out
    }

    private fun finish(b: Built) {
        // Every boss brings a storm of its own in its later phases.
        val l = b.live
        if (b.boss && l.storms.none { it.phase > 0 }) l.storms.add(Storm(1, 60f, 340f, 0f, 230f, 3.4f, light(l.anger, 0.45f), 2, true))
        b.ready = true
    }

    /** Stops using the painted place (leaving the fight); its memory is freed when nothing else shows it. */
    fun release() { built?.let { drop(it) }; built = null; dirty = true }

    // ------------------------------------------------------------------ the camera

    private var time = 0f
    private var camX = 0f
    private var camY = 0f
    private var handX = 0f
    private var phaseK = 0f
    /** The boss's phase, 1..; each new one changes the arena. */
    var phase = 1
        set(v) { if (v > field && field >= 1) { turning = 1f; crumble(v) }; if (v < field) phaseK = 0f; field = v }
    private var turning = 0f
    private var rumble = false
    private var rumbleWait = 14f
    private var flash = 0f

    /** -1..1, how far the view is moved sideways. */
    val view get() = camX.coerceIn(-1f, 1f)
    /** The last rumble was the ground's own (not a boss's new phase). */
    var quake = false
        private set
    /** Set while no screen shows this stage: nothing is painted. */
    var closed = false
    fun takeRumble(): Boolean { val r = rumble; rumble = false; return r }
    val moteCount get() = dots
    val ready get() = built?.ready == true
    /** Memory of the painted layers. */
    val bytes get() = built?.layers?.sumOf { (it?.width ?: 0) * (it?.height ?: 0) * 4 } ?: 0

    /** Moves the spots of hot air (pixels) to [out]; only places with fire have any. */
    fun heatSpots(out: (Float, Float, Float) -> Unit) { val b = built ?: return; if (b.ready) for (s in b.live.heat) out(s[0] * u, s[1] * u, s[2] * u) }

    fun update(dt0: Float) {
        val dt = min(dt0, 0.1f)
        time += dt
        handX += (lean.coerceIn(-1f, 1f) - handX) * min(1f, dt * 1.6f)
        camX = (handX * 0.7f + tiltX * 0.75f + 0.3f * sin(time * 0.23f)).coerceIn(-1.2f, 1.2f)
        camY = (tiltY * 0.8f + 0.35f * sin(time * 0.17f + 1f)).coerceIn(-1f, 1f)
        phaseK += ((phase - 1).coerceIn(0, 2) / 2f - phaseK) * min(1f, dt * 1.2f)
        turning = max(0f, turning - dt * 0.5f)
        flash = max(0f, flash - dt * 3f)
        val b = built ?: return
        if (!b.ready || w == 0) return
        if (fadeIn < 1f) fadeIn = min(1f, fadeIn + dt * 2.5f)
        val l = b.live
        val busy = 1f - 0.75f * load.coerceIn(0f, 1f)
        val detail = when (quality) { GraphicsQuality.LOW -> 0.3f; GraphicsQuality.MEDIUM -> 0.65f; else -> 1f }
        for (e in l.emitters) {
            if (e.phase > phase) continue
            e.due += e.rate * dt * detail * busy * (1f + 0.6f * phaseK)
            while (e.due >= 1f) { e.due -= 1f; spawn(e) }
        }
        moveDots(dt)
        val calm = dt * 1.6f
        for (f in l.flames) f.flare = max(0f, f.flare - calm)
        for (p in l.pulses) p.flare = max(0f, p.flare - calm * 0.7f)
        for (p in l.pieces) if (p.falling && !p.gone) { p.vy += 520f * dt; p.dy += p.vy * dt; p.rot += dt * 24f * p.amp; if (p.y + p.dy > hu + p.h) p.gone = true }
        for (s in l.storms) if (phase >= s.phase) {
            if (s.life > 0f) s.life = max(0f, s.life - dt * 2.4f)
            s.wait -= dt * (1f + 1.5f * phaseK)
            if (s.wait <= 0f) { s.wait = s.every * (0.4f + Random.nextFloat() * 1.2f); s.life = 1f; bolt(s) }
        }
        for (i in 0 until LIGHTS) ll[i] = max(0f, ll[i] - dt * 1.8f)
        for (i in 0 until MARKS) markLife[i] = max(0f, markLife[i] - dt)
        if (l.rumbles) {
            rumbleWait -= dt
            if (rumbleWait <= 0f) { rumbleWait = 11f + Random.nextFloat() * 6f; rumble = true; quake = true; flash = 0.8f; shed(8, 1f); for (p in l.pulses) p.flare = max(p.flare, 0.8f) }
        }
    }

    // ------------------------------------------------------------------ the arena feels the fight

    private val lx = FloatArray(LIGHTS); private val ly = FloatArray(LIGHTS); private val ll = FloatArray(LIGHTS); private val ls = FloatArray(LIGHTS); private val lc = IntArray(LIGHTS)
    private var lNext = 0
    private val markX = FloatArray(MARKS); private val markY = FloatArray(MARKS); private val markR = FloatArray(MARKS); private val markLife = FloatArray(MARKS)
    private val markKind = IntArray(MARKS); private val markCol = IntArray(MARKS); private val markRot = FloatArray(MARKS)
    private var mNext = 0

    /** A spell lands at (x, y) pixels: its color lights the scenery, fires and crystals flare, dust falls, and the ground at [floorY] keeps a mark. */
    fun onImpact(x: Float, y: Float, color: Int, strength: Float, element: Element? = null, floorY: Float = 0f) {
        val i = lNext; lNext = (lNext + 1) % LIGHTS
        lx[i] = x; ly[i] = y; lc[i] = color; ll[i] = 1f; ls[i] = strength.coerceIn(0.3f, 2f)
        val b = built ?: return
        if (!b.ready) return
        val ux = x / u; val uy = y / u
        for (p in b.live.pulses) if (p.react > 0f) { val d = near(p.x - ux, p.y - uy); p.flare = max(p.flare, min(1.3f, (0.2f + d) * strength * p.react)) }
        for (f in b.live.flames) f.flare = max(f.flare, min(1f, (0.15f + near(f.x - ux, f.y - uy)) * strength))
        if (strength >= 0.9f) shed((3 * strength).toInt() + 1, strength)
        if (floorY > 0f && strength > 0.6f) {
            val m = mNext; mNext = (mNext + 1) % MARKS
            markX[m] = x + (Random.nextFloat() - 0.5f) * u * 40f; markY[m] = floorY + (Random.nextFloat() - 0.5f) * u * 14f
            // Nearer marks are bigger.
            markR[m] = u * (34f + 50f * (floorY / h)) * (0.7f + 0.35f * strength)
            markLife[m] = MARK_TIME; markRot[m] = Random.nextFloat() * 360f; markCol[m] = color
            markKind[m] = when (element) { Element.ICE, Element.WATER -> 1; Element.EARTH, Element.TIME, Element.ARCANE, Element.AIR -> 2; else -> 0 }
        }
    }

    private fun near(dx: Float, dy: Float) = (1f - sqrt(dx * dx + dy * dy) / 330f).coerceIn(0f, 1f)

    /** Dust and chips shaken loose from above. */
    private fun shed(n: Int, strength: Float) {
        val c = built?.live?.rubble ?: return
        if (quality == GraphicsQuality.LOW) return
        repeat(n) {
            val side = Random.nextFloat() < 0.5f
            val x = if (side) Random.nextFloat() * 90f else 310f + Random.nextFloat() * 90f
            dot(4, Dot.CHIP, x, -6f - Random.nextFloat() * 40f, (Random.nextFloat() - 0.5f) * 30f, 60f * strength, 3f, 1.6f + Random.nextFloat() * 3.2f, mix(c, 0xFF000000.toInt(), Random.nextFloat() * 0.4f))
            if (it % 2 == 0) dot(4, Dot.DUST, x, Random.nextFloat() * 60f, 0f, 26f, 2.6f, 16f + Random.nextFloat() * 14f, c)
        }
    }

    private fun crumble(to: Int) {
        val l = built?.live ?: return
        flash = 1f; rumble = true; quake = false
        shed(14, 1.4f)
        for (p in l.pieces) if (p.move == Move.LOOSE && !p.falling && p.phase <= to) { p.falling = true; repeat(3) { dot(p.layer, Dot.DUST, p.x + (Random.nextFloat() - 0.5f) * p.w, p.y, 0f, 20f, 2.4f, 22f, l.rubble) } }
        for (p in l.pulses) p.flare = 0.7f
        for (f in l.flames) f.flare = 1f
        if (quality == GraphicsQuality.LOW) return
        // Big pieces break off at both sides, and the ground splits.
        repeat(9) { val side = if (it % 2 == 0) Random.nextFloat() * 80f else 320f + Random.nextFloat() * 80f; dot(4, Dot.CHIP, side, -20f - Random.nextFloat() * 220f, (Random.nextFloat() - 0.5f) * 30f, 60f, 3f, 6f + Random.nextFloat() * 8f, mix(l.rubble, 0xFF000000.toInt(), 0.25f)) }
        for (i in 0 until 3) {
            val m = mNext; mNext = (mNext + 1) % MARKS
            markX[m] = w * (0.2f + 0.3f * i); markY[m] = h * (0.46f + 0.1f * ((i + to) % 3)); markR[m] = w * (0.16f + 0.05f * i)
            markLife[m] = MARK_TIME * 3f; markRot[m] = Random.nextFloat() * 360f; markCol[m] = l.anger; markKind[m] = 3
        }
    }

    // ------------------------------------------------------------------ dots: all small moving things

    private var dots = 0
    private val dx = FloatArray(CAP); private val dy = FloatArray(CAP); private val dvx = FloatArray(CAP); private val dvy = FloatArray(CAP)
    private val dl = FloatArray(CAP); private val dm = FloatArray(CAP); private val ds = FloatArray(CAP); private val dp = FloatArray(CAP)
    private val dc = IntArray(CAP); private val dk = arrayOfNulls<Dot>(CAP); private val dlay = IntArray(CAP)

    private fun dot(layer: Int, kind: Dot, x: Float, y: Float, vx: Float, vy: Float, life: Float, size: Float, col: Int) {
        if (dots >= CAP) return
        val i = dots++
        dlay[i] = layer; dk[i] = kind; dx[i] = x; dy[i] = y; dvx[i] = vx; dvy[i] = vy; dl[i] = life; dm[i] = life; ds[i] = size; dc[i] = col; dp[i] = Random.nextFloat() * 6.283f
    }

    private fun spawn(e: Emitter) {
        val k = 0.6f + Random.nextFloat() * 0.8f
        dot(e.layer, e.kind, e.x0 + (e.x1 - e.x0) * Random.nextFloat(), e.y0 + (e.y1 - e.y0) * Random.nextFloat(), e.vx * k, e.vy * (0.7f + Random.nextFloat() * 0.6f), e.life * (0.7f + Random.nextFloat() * 0.6f), e.size * (0.6f + Random.nextFloat() * 0.8f), if (e.col2 != e.col) mix(e.col, e.col2, Random.nextFloat()) else e.col)
    }

    private fun moveDots(dt: Float) {
        var i = 0
        while (i < dots) {
            dl[i] -= dt
            if (dl[i] <= 0f || dy[i] > hu + 40f || dx[i] < -80f || dx[i] > 480f) {
                val l = --dots
                if (i != l) { dlay[i] = dlay[l]; dk[i] = dk[l]; dx[i] = dx[l]; dy[i] = dy[l]; dvx[i] = dvx[l]; dvy[i] = dvy[l]; dl[i] = dl[l]; dm[i] = dm[l]; ds[i] = ds[l]; dc[i] = dc[l]; dp[i] = dp[l] }
                continue
            }
            val p = dp[i]
            when (dk[i]!!) {
                Dot.GLOW -> dvx[i] += sin(time * 0.9f + p) * 6f * dt
                Dot.EMBER -> { dvx[i] += sin(time * 2.3f + p) * 40f * dt; dvy[i] -= 8f * dt }
                Dot.SNOW, Dot.ASH -> dx[i] += sin(time * 1.3f + p) * 12f * dt
                Dot.LEAF, Dot.PAGE, Dot.CONFETTI -> { dp[i] += dt * 2.2f; dx[i] += sin(time * 1.1f + p * 0.4f) * 22f * dt }
                Dot.BUBBLE -> dx[i] += sin(time * 2.6f + p) * 9f * dt
                Dot.CHIP -> { dvy[i] += 620f * dt; dp[i] += dt * 5f }
                Dot.DUST -> ds[i] += dt * 9f
                Dot.DROP -> dvy[i] += 700f * dt
                Dot.SAND, Dot.RAIN, Dot.STAR -> Unit
            }
            dx[i] += dvx[i] * dt; dy[i] += dvy[i] * dt
            i++
        }
    }

    // ------------------------------------------------------------------ drawing

    private val bmp = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val soft = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val add = FxAssets.additive()
    private val addLine = FxAssets.additive().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val rect = RectF()
    private val src = Rect()
    private val m = Matrix()
    private val mesh = FloatArray((MESH_W + 1) * (MESH_H + 1) * 2)
    private val cloth = FloatArray(3 * 9 * 2)

    private fun offX(layer: Int) = -camX * SHIFT[layer] * u
    private fun offY(layer: Int) = -camY * SHIFT[layer] * 0.55f * u

    /** Everything behind the fighters. */
    fun draw(c: Canvas, width: Int, height: Int) {
        if (width <= 0 || height <= 0 || closed) return
        prepare(width, height)
        val b = built ?: return
        if (fadeIn < 1f || !b.ready) {
            fill.shader = dusk; fill.alpha = if (camera) 90 else 255
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fill)
            fill.shader = null; fill.alpha = 255
            if (!b.ready) return
        }
        for (i in 0..4) layer(c, b, i)
        reaction(c, b)
    }

    /** The foreground, after the fighters and before the signs and bars. */
    fun drawFront(c: Canvas) {
        val b = built ?: return
        if (!b.ready || w == 0) return
        if (quality != GraphicsQuality.LOW) layer(c, b, 5) else dots(c, 5, 1f)
    }

    private fun layer(c: Canvas, b: Built, i: Int) {
        val k = fadeIn * if (camera) CAMERA[i] else 1f
        if (k <= 0.01f) return
        val ox = offX(i); val oy = offY(i)
        val l = b.live
        c.save(); c.translate(ox, oy)
        // Over the camera nothing stands behind the ground, so the player and their hands stay clear.
        if (camera && (i == 1 || i == 2)) c.clipRect(-MX * u, -MY * u, (400f + MX) * u, (b.horizon + 9f) * u)
        // Water and lava run under the ground's edges.
        for (f in l.flows) if (f.layer == i && f.clip == null) flow(c, f, k)
        val img = b.layers[i]
        if (img != null) {
            bmp.alpha = (255 * k).toInt()
            val tall = h + 2 * MY * u
            rect.set(-MX * u, -MY * u + tall * b.top[i], (400f + MX) * u, -MY * u + tall * b.bottom[i])
            if (waveAmp > 0f && i in 1..4) warped(c, img, ox, oy) else c.drawBitmap(img, null, rect, bmp)
        }
        for (f in l.flows) if (f.layer == i && f.clip != null) flow(c, f, k)
        for (s in l.storms) if (s.layer == i && s.life > 0f) storm(c, s, k)
        for (p in l.pieces) if (p.layer == i && !p.gone) piece(c, p, k)
        val lightK = if (camera) min(1f, k * 1.2f) else k
        for (p in l.pulses) if (p.layer == i) {
            val a = p.a * (1f - p.depth + p.depth * sin(time * p.speed + p.ph)) + p.flare * 0.4f
            glow(c, p.x * u, p.y * u, p.rx * u * (1f + p.flare * 0.25f), p.ry * u * (1f + p.flare * 0.25f), p.col, a * lightK)
        }
        for (f in l.flames) if (f.layer == i) flame(c, f, lightK)
        for (g in l.glyphs) if (g.layer == i) glyph(c, g, lightK)
        if (quality >= GraphicsQuality.MEDIUM) for (r in l.rays) if (r.layer == i) ray(c, r, lightK)
        for (q in l.bands) if (q.layer == i) band(c, q, k)
        dots(c, i, k)
        c.restore()
        // After the distant layers: the sky's mood in the boss's later phases, and lightning in the air.
        if (i == 2 && !camera) {
            if (phaseK > 0.01f || turning > 0f) {
                fill.color = fade(l.anger, 0.2f * phaseK + 0.25f * turning * turning)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fill)
                glow(c, w / 2f, h * 0.1f, w * 1.1f, h * 0.35f, l.anger, 0.35f * phaseK * (0.8f + 0.2f * sin(time * 1.7f)))
            }
            if (flash > 0f) glow(c, w / 2f, h * 0.2f, w * 1.3f, h * 0.5f, 0xFFFFE0C0.toInt(), flash * flash * 0.4f)
        }
        if (i == 3) marks(c, k)
    }

    private fun warped(c: Canvas, b: Bitmap, ox: Float, oy: Float) {
        val band = waveR * 0.3f + u * 26f
        val push = waveAmp * u * 22f
        var k = 0
        for (j in 0..MESH_H) for (i in 0..MESH_W) {
            var x = rect.left + rect.width() * i / MESH_W
            var y = rect.top + rect.height() * j / MESH_H
            val ex = x + ox - waveX; val ey = y + oy - waveY
            val d = sqrt(ex * ex + ey * ey); val f = (d - waveR) / band
            if (f > -1f && f < 1f && d > 1f) { val p = push * sin(f * PI.toFloat()) * (1f - abs(f)); x += ex / d * p; y += ey / d * p }
            mesh[k++] = x; mesh[k++] = y
        }
        c.drawBitmapMesh(b, MESH_W, MESH_H, mesh, 0, null, 0, bmp)
    }

    private fun glow(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, col: Int, a: Float) {
        if (a <= 0.004f) return
        add.color = fade(col, a)
        rect.set(x - rx, y - ry, x + rx, y + ry)
        c.drawBitmap(FxAssets.glow, null, rect, add)
    }

    private fun flow(c: Canvas, f: Flow, k: Float) {
        m.setScale(f.span * f.k * u, f.span * f.sy * f.k * u)
        m.postTranslate((f.vx * time) % f.span * u, (f.vy * time) % (f.span * f.sy) * u)
        f.shader.setLocalMatrix(m)
        val p = if (f.lit) add else soft
        p.shader = f.shader; p.colorFilter = f.tint
        p.color = fade(-1, f.a * k)
        if (f.clip != null) { c.save(); c.scale(u, u); m.setScale(f.span * f.k, f.span * f.sy * f.k); m.postTranslate((f.vx * time) % f.span, (f.vy * time) % (f.span * f.sy)); f.shader.setLocalMatrix(m); c.drawPath(f.clip, p); c.restore() } else c.drawRect(f.l * u, f.t * u, f.r * u, f.b * u, p)
        p.shader = null; p.colorFilter = null
    }

    private fun piece(c: Canvas, p: Piece, k: Float) {
        val t = time * p.speed + p.ph
        var x = p.x; var y = p.y + p.dy; var rot = p.rot; var sx = 1f
        val q = if (p.lit) add else bmp
        q.color = fade(-1, k); q.colorFilter = null
        when (p.move) {
            Move.WAVE -> {
                val l = (p.x - p.w * p.ax) * u; val tp = (p.y - p.h * p.ay) * u; var n = 0
                for (j in 0..8) { val v = j / 8f; val s = sin(t * 1.7f - v * 4.2f) * p.amp * v * u + sin(t * 0.7f) * p.amp * 0.9f * v * u
                    for (i in 0..2) { cloth[n++] = l + p.w * u * i / 2f + s; cloth[n++] = tp + p.h * u * v + sin(t * 1.7f - v * 4.2f + i) * p.amp * 0.25f * v * u } }
                c.drawBitmapMesh(p.bmp, 2, 8, cloth, 0, null, 0, q)
                return
            }
            Move.SWAY -> rot += sin(t) * p.amp + sin(t * 2.3f) * p.amp * 0.25f
            Move.SPIN -> rot += t * p.amp
            Move.BOB -> { y += sin(t) * p.amp; x += sin(t * 0.6f) * p.amp * 0.4f; rot += sin(t * 0.8f) * 0.8f }
            Move.CROSS -> { val span = 400f + p.w * 2f + p.amp; val d = (t * 10f) % span; x = (if (p.speed >= 0f) d else span + d) - p.w; y += sin(t * 0.9f) * 5f }
            Move.LOOSE -> if (!p.falling && turning > 0f) x += sin(time * 60f) * turning
        }
        if (p.flap) sx = 0.72f + 0.28f * sin(time * 9f + p.ph)
        c.save()
        c.translate(x * u, y * u)
        if (rot != 0f) c.rotate(rot)
        if (sx != 1f) c.scale(1f, sx)
        rect.set(-p.w * p.ax * u, -p.h * p.ay * u, p.w * (1f - p.ax) * u, p.h * (1f - p.ay) * u)
        c.drawBitmap(p.bmp, null, rect, q)
        c.restore()
    }

    private fun flame(c: Canvas, f: Flame, k: Float) {
        val t = time * 11f + f.ph * 7f
        val a = ((t.toInt()) % 12); val s = f.s * (1f + 0.08f * sin(t * 0.9f) + 0.5f * f.flare) * u
        val bt = time * f.bobSpeed + f.bobPh
        val x = (f.x + sin(bt * 0.6f) * f.bob * 0.4f) * u; val y = (f.y + sin(bt) * f.bob) * u
        val fl = 0.85f + 0.15f * sin(t * 1.3f) * sin(t * 0.37f)
        glow(c, x, y - s * 0.7f, s * 3.2f, s * 3.2f, f.col, (0.34f * fl + 0.3f * f.flare) * k)
        add.color = fade(f.col, 0.95f * k)
        rect.set(x - s * 0.62f, y - s * 1.9f, x + s * 0.62f, y + s * 0.16f)
        c.drawBitmap(Tex.flame[a], null, rect, add)
        add.color = fade(f.core, 0.9f * k)
        rect.set(x - s * 0.36f, y - s * 1.25f, x + s * 0.36f, y + s * 0.08f)
        c.drawBitmap(Tex.flame[(a + 5) % 12], null, rect, add)
    }

    private fun glyph(c: Canvas, g: Glyph, k: Float) {
        val a = (0.45f + 0.35f * sin(time * 1.1f + g.ph)) * k
        val x = g.x * u; val y = (g.y + sin(time * 0.7f + g.ph) * g.bob) * u
        glow(c, x, y, g.s * 1.5f * u, g.s * 1.5f * u, g.col, a * 0.4f)
        c.save(); c.translate(x, y); c.scale(u, u)
        addLine.color = fade(g.col, a * 0.4f); addLine.strokeWidth = g.s * 0.28f; c.drawPath(g.path, addLine)
        addLine.color = fade(light(g.col, 0.5f), a); addLine.strokeWidth = g.s * 0.1f; c.drawPath(g.path, addLine)
        c.restore()
    }

    private fun ray(c: Canvas, r: Ray, k: Float) {
        val a = r.a * (0.75f + 0.25f * sin(time * 0.4f + r.ph)) * k
        add.color = fade(r.col, a)
        c.save()
        c.translate(r.x * u, r.y * u); c.rotate(-r.ang + sin(time * 0.21f + r.ph) * r.sway)
        rect.set(-r.w * u, 0f, r.w * u, r.len * u)
        c.drawBitmap(Tex.beam, null, rect, add)
        c.restore()
    }

    private fun band(c: Canvas, q: Band, k: Float) {
        val p = if (q.lit) add else soft
        p.color = fade(q.col, q.a * (1f - q.breathe + q.breathe * sin(time * 0.31f + q.ph)) * k)
        val span = q.span * u
        var x = (((time * q.speed + q.ph) % q.span) * u - span)
        if (q.speed < 0f) x += 0f
        while (x > -MX * u) x -= span
        val t = q.y * u - q.h * u; val bt = q.y * u + q.h * u
        while (x < w + MX * u) {
            // Whole pixels, so the copies meet without a seam.
            rect.set(kotlin.math.floor(x), t, kotlin.math.floor(x + span), bt)
            c.drawBitmap(q.bmp, null, rect, p)
            x += span
        }
    }

    private fun bolt(s: Storm) {
        s.x = s.x0 + (s.x1 - s.x0) * Random.nextFloat()
        s.path.rewind()
        var x = s.x; var y = s.y0
        s.path.moveTo(x * u, y * u)
        while (y < s.y1) {
            x += (Random.nextFloat() - 0.5f) * 26f; y += 8f + Random.nextFloat() * 14f
            s.path.lineTo(x * u, y * u)
            if (Random.nextFloat() < 0.28f) { val d = if (Random.nextBoolean()) 1f else -1f; s.path.lineTo((x + d * 16f) * u, (y + 15f) * u); s.path.lineTo((x + d * 22f) * u, (y + 34f) * u); s.path.moveTo(x * u, y * u) }
        }
    }

    private fun storm(c: Canvas, s: Storm, k: Float) {
        val a = s.life * s.life * (0.7f + 0.3f * sin(time * 70f)) * k
        glow(c, s.x * u, (s.y0 + s.y1) * 0.5f * u, 220f * u, 170f * u, s.col, a * 0.55f)
        if (!s.bolt || s.life < 0.35f) return
        addLine.color = fade(s.col, a * 0.35f); addLine.strokeWidth = 5f * u; c.drawPath(s.path, addLine)
        addLine.color = fade(light(s.col, 0.7f), a); addLine.strokeWidth = 1.5f * u; c.drawPath(s.path, addLine)
    }

    private fun shape(vararg q: Float) = Path().apply { moveTo(q[0], q[1]); for (i in 2 until q.size step 2) lineTo(q[i], q[i + 1]); close() }
    private val shard = shape(-1f, 0.1f, -0.5f, -0.8f, 0.3f, -1f, 1f, -0.3f, 0.8f, 0.6f, 0f, 1f, -0.7f, 0.7f)
    private val shardMid = shape(-1f, 0.1f, -0.5f, -0.8f, 0.3f, -1f, 0.4f, -0.1f, 0f, 1f, -0.7f, 0.7f)
    private val shardTop = shape(-1f, 0.1f, -0.5f, -0.8f, 0.3f, -1f, 0.4f, -0.1f, -0.3f, 0.1f)

    private fun dots(c: Canvas, layer: Int, k: Float) {
        for (i in 0 until dots) {
            if (dlay[i] != layer) continue
            val t = dl[i] / dm[i]
            val a = min(1f, min(t * 4f, (1f - t) * 8f)) * k
            val x = dx[i] * u; val y = dy[i] * u; val s = ds[i] * u; val col = dc[i]; val p = dp[i]
            when (dk[i]!!) {
                Dot.GLOW -> glow(c, x, y, s * 2.4f, s * 2.4f, col, a * (0.65f + 0.35f * sin(time * 2f + p)))
                Dot.EMBER -> { glow(c, x, y, s * 2.6f, s * 2.6f, col, a * 0.6f); fill.color = fade(light(col, 0.5f), a); c.drawCircle(x, y, s * 0.42f, fill) }
                Dot.SNOW -> { soft.color = fade(col, a * 0.95f); rect.set(x - s, y - s, x + s, y + s); c.drawBitmap(FxAssets.puff, null, rect, soft) }
                Dot.ASH -> { fill.color = fade(col, a * 0.7f); c.save(); c.rotate(p * 57f + time * 40f, x, y); c.drawRect(x - s * 0.5f, y - s * 0.3f, x + s * 0.5f, y + s * 0.3f, fill); c.restore() }
                Dot.LEAF, Dot.PAGE, Dot.CONFETTI -> {
                    val f = sin(p * 1.3f)
                    fill.color = fade(if (f > 0f) col else dark(col, 0.3f), a)
                    c.save(); c.translate(x, y); c.rotate(p * 40f); c.scale(1f, 0.25f + 0.75f * abs(f))
                    if (dk[i] == Dot.LEAF) { rect.set(-s, -s * 0.45f, s, s * 0.45f); c.drawOval(rect, fill) } else c.drawRect(-s * 0.6f, -s * 0.8f * (if (dk[i] == Dot.PAGE) 1f else 0.5f), s * 0.6f, s * 0.8f * (if (dk[i] == Dot.PAGE) 1f else 0.5f), fill)
                    c.restore()
                }
                Dot.BUBBLE -> { line.color = fade(col, a * 0.7f); line.strokeWidth = max(1f, s * 0.14f); c.drawCircle(x, y, s, line); fill.color = fade(-1, a * 0.8f); c.drawCircle(x - s * 0.35f, y - s * 0.35f, s * 0.18f, fill) }
                Dot.SAND, Dot.RAIN, Dot.STAR -> { val d = if (dk[i] == Dot.STAR) 0.14f else 0.05f; addLine.color = fade(col, a * 0.7f); addLine.strokeWidth = s * 0.5f; c.drawLine(x, y, x - dvx[i] * d * u, y - dvy[i] * d * u, addLine); if (dk[i] == Dot.STAR) glow(c, x, y, s * 4f, s * 4f, col, a) }
                Dot.DROP -> { addLine.color = fade(col, a); addLine.strokeWidth = s * 0.6f; c.drawLine(x, y, x, y - s * 3f, addLine) }
                Dot.CHIP -> {
                    // A splinter of rock: dark underneath, lit on top.
                    c.save(); c.translate(x, y); c.rotate(p * 57f); c.scale(s, s * (0.7f + 0.3f * sin(p * 7f)))
                    fill.color = fade(dark(col, 0.35f), a); c.drawPath(shard, fill)
                    fill.color = fade(col, a); c.drawPath(shardMid, fill)
                    fill.color = fade(light(col, 0.4f), a); c.drawPath(shardTop, fill)
                    c.restore()
                }
                Dot.DUST -> { soft.color = fade(col, a * 0.3f); rect.set(x - s, y - s, x + s, y + s); c.drawBitmap(FxAssets.puff, null, rect, soft) }
            }
        }
    }

    private fun marks(c: Canvas, k: Float) {
        for (i in 0 until MARKS) if (markLife[i] > 0f) {
            val t = markLife[i]; val a = min(1f, t / 3f) * k; val r = markR[i]; val hot = ((t - MARK_TIME + 2.5f) / 2.5f).coerceIn(0f, 1f)
            c.save(); c.translate(markX[i], markY[i]); c.scale(1f, 0.34f); c.rotate(markRot[i])
            rect.set(-r, -r, r, r)
            when (markKind[i]) {
                1 -> { soft.color = fade(-1, a * 0.9f); c.drawBitmap(Tex.frost, null, rect, soft) }
                // The ground split by a boss's new phase: its light glows from below.
                3 -> { soft.color = fade(0, a * 0.85f); c.drawBitmap(Tex.cracks, null, rect, soft); add.color = fade(markCol[i], a * (0.3f + 0.12f * sin(time * 3f + i))); c.drawBitmap(Tex.cracks, null, rect, add) }
                2 -> { soft.color = fade(0, a * 0.8f); c.drawBitmap(Tex.cracks, null, rect, soft); add.color = fade(markCol[i], a * (0.15f + hot * 0.85f)); c.drawBitmap(Tex.cracks, null, rect, add) }
                else -> { soft.color = fade(-1, a * 0.85f); c.drawBitmap(Tex.scorch, null, rect, soft); if (hot > 0f) { add.color = fade(markCol[i], a * hot * 0.8f); c.drawBitmap(Tex.cracks, null, rect, add) } }
            }
            c.restore()
        }
    }

    /** Spells light the scenery around them in their own color. */
    private fun reaction(c: Canvas, b: Built) {
        for (i in 0 until LIGHTS) if (ll[i] > 0f) {
            val e = ll[i] * ll[i]; val s = ls[i]
            glow(c, lx[i], ly[i], 230f * u * s, 230f * u * s, lc[i], 0.34f * e * fadeIn)
            glow(c, lx[i], ly[i] + 60f * u, 190f * u * s, 60f * u * s, lc[i], 0.3f * e * fadeIn)
        }
    }

    companion object {
        internal const val LAYERS = 6
        /** Extra picture beyond the screen's edges, in units, for the parallax. */
        internal const val MX = 26f
        internal const val MY = 16f
        /** Resolution of each layer: distant ones are soft, the foreground is out of focus. */
        private val RES = floatArrayOf(0.34f, 0.5f, 0.72f, 0.72f, 0.9f, 0.3f)
        /** How far each layer slides: distant ones with the camera, near ones against it. */
        private val SHIFT = floatArrayOf(-13f, -10f, -6f, 0f, 9f, 21f)
        private val CAMERA = floatArrayOf(0f, 0.3f, 0.55f, 0.34f, 0.9f, 1f)
        private const val CAP = 300
        private const val LIGHTS = 6
        private const val MARKS = 8
        private const val MARK_TIME = 8f
        private const val MESH_W = 18
        private const val MESH_H = 30

        /** Tests paint at once, on the calling thread. */
        var sync = android.os.Build.FINGERPRINT == "robolectric"

        private val cache = LinkedHashMap<String, Built>()

        /** The painted place with this key, or a new empty one. */
        private fun take(key: String, boss: Boolean, quality: Int): Built = synchronized(cache) {
            cache.getOrPut(key) { Built(key, boss, quality) }.also { it.users++ }
        }

        /** One unused place stays (the same fight again opens at once); older ones are freed. */
        private fun drop(b: Built) = synchronized(cache) {
            b.users--
            val idle = cache.values.filter { it.users <= 0 }
            for (x in idle.filter { it !== b || !it.ready }) { cache.remove(x.key); if (x.ready) x.free() else x.dropped = true }
        }
        /** Frees every place that is not on screen. */
        fun trim() = synchronized(cache) { for (x in cache.values.filter { it.users <= 0 }) { cache.remove(x.key); if (x.ready) x.free() else x.dropped = true } }
    }
}
