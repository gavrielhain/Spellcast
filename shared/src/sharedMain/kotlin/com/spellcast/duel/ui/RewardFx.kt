package com.spellcast.duel.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.audio.Sfx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Reward juice above every screen: gold coins that fly along an arc into a counter (each one
 * clinks as it lands), and bursts of rays and sparkles for level-ups and rewards. Positions are
 * in root coordinates; [RewardLayer] in AppRoot draws them.
 */
object RewardFx {
    internal class Coin(
        val from: Offset, val to: Offset, val bend: Offset, val delay: Float, val dur: Float, val spin: Float,
        val onLand: (() -> Unit)?,
    ) { var t = 0f; var landed = false }

    internal class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val max: Float, val size: Float, val color: Color)

    internal class Burst(val at: Offset, val color: Color, var t: Float = 0f)

    internal val coins = ArrayList<Coin>()
    internal val sparks = ArrayList<Spark>()
    internal val bursts = ArrayList<Burst>()
    /** Bumped every frame while anything moves, so the layer redraws. */
    internal var frame by mutableLongStateOf(0L)
    internal var active by mutableStateOf(false)
    /** Bumped when a coin lands, so counters can pulse. */
    var landings by mutableIntStateOf(0)
        private set

    /**
     * Sends [count] coins flying from [from] to [to]; [onLand] runs as each one lands (the
     * counter counts up by its share).
     */
    fun flyCoins(from: Offset, to: Offset, count: Int, onLand: ((Int) -> Unit)? = null) {
        val n = count.coerceIn(1, 18)
        for (i in 0 until n) {
            val side = if (Random.nextBoolean()) 1f else -1f
            val dx = to.x - from.x; val dy = to.y - from.y
            // Each coin bows out to one side of the straight line, by a random amount.
            val bend = Offset(-dy, dx) * (0.25f + Random.nextFloat() * 0.35f) * side
            val start = from + Offset((Random.nextFloat() - 0.5f) * 90f, (Random.nextFloat() - 0.5f) * 60f)
            coins.add(Coin(start, to, bend, i * 0.055f, 0.55f + Random.nextFloat() * 0.25f, Random.nextFloat() * 6f) { onLand?.invoke(i) })
            // A small puff where the coins come from.
            repeat(2) { sparkAt(start, Color(0xFFFFE08A), 140f) }
        }
        active = true
    }

    /** A burst of golden rays and sparkles at [at] (level-up, reward). */
    fun burst(at: Offset, color: Color = Color(0xFFFFD54A), sparks: Int = 40) {
        bursts.add(Burst(at, color))
        repeat(sparks) { sparkAt(at, if (Random.nextFloat() < 0.3f) Color.White else color, 520f) }
        active = true
    }

    private fun sparkAt(at: Offset, color: Color, speed: Float) {
        val a = Random.nextFloat() * 2f * PI.toFloat()
        val v = speed * (0.3f + Random.nextFloat() * 0.7f)
        val life = 0.5f + Random.nextFloat() * 0.7f
        sparks.add(Spark(at.x, at.y, cos(a) * v, sin(a) * v, life, life, 3f + Random.nextFloat() * 5f, color))
    }

    internal fun step(dt: Float) {
        val it = coins.iterator()
        while (it.hasNext()) {
            val c = it.next()
            c.t += dt
            val k = (c.t - c.delay) / c.dur
            if (k >= 1f && !c.landed) {
                c.landed = true
                landings++
                SoundEngine.play(Sfx.COIN, 0.55f, 0.92f + Random.nextFloat() * 0.2f)
                repeat(5) { sparkAt(c.to, Color(0xFFFFE9A0), 200f) }
                c.onLand?.invoke()
            }
            if (c.landed) it.remove()
        }
        val sp = sparks.iterator()
        while (sp.hasNext()) {
            val s = sp.next()
            s.life -= dt
            if (s.life <= 0f) { sp.remove(); continue }
            s.x += s.vx * dt; s.y += s.vy * dt
            s.vx *= 0.93f; s.vy = s.vy * 0.93f + 260f * dt
        }
        val b = bursts.iterator()
        while (b.hasNext()) { val x = b.next(); x.t += dt; if (x.t > 1.1f) b.remove() }
        if (coins.isEmpty() && sparks.isEmpty() && bursts.isEmpty()) active = false
        frame++
    }

    /** Clears everything (tests, screen changes). */
    fun clear() { coins.clear(); sparks.clear(); bursts.clear(); active = false }
}

/** Draws the reward effects; put it last in the root Box so it is above every screen. */
@Composable
fun RewardLayer() {
    val active = RewardFx.active
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (RewardFx.active) {
            val now = withFrameNanos { it }
            RewardFx.step(((now - last) / 1e9f).coerceAtMost(0.05f))
            last = now
        }
    }
    if (!active) return
    Canvas(Modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION") RewardFx.frame
        for (b in RewardFx.bursts) drawBurst(b)
        for (s in RewardFx.sparks) {
            val a = (s.life / s.max).coerceIn(0f, 1f)
            drawCircle(s.color.copy(alpha = a * 0.35f), s.size * 2.4f, Offset(s.x, s.y), blendMode = BlendMode.Plus)
            drawCircle(s.color.copy(alpha = a), s.size * 0.6f, Offset(s.x, s.y), blendMode = BlendMode.Plus)
        }
        for (c in RewardFx.coins) {
            val k = ((c.t - c.delay) / c.dur).coerceIn(0f, 1f)
            if (c.t < c.delay) continue
            // Ease in and out along a quadratic arc, shrinking a little as it reaches the counter.
            val e = k * k * (3f - 2f * k)
            val mid = (c.from + c.to) / 2f + c.bend
            val p = c.from * ((1 - e) * (1 - e)) + mid * (2 * (1 - e) * e) + c.to * (e * e)
            drawCoin(p, 13f * (1.15f - 0.4f * e), c.spin + c.t * 9f)
        }
    }
}

private fun DrawScope.drawBurst(b: RewardFx.Burst) {
    val k = (b.t / 1.1f).coerceIn(0f, 1f)
    val a = (1f - k)
    val r = 60f + 260f * (1f - (1f - k) * (1f - k))
    drawCircle(
        Brush.radialGradient(listOf(b.color.copy(alpha = 0.55f * a), Color.Transparent), b.at, r),
        r, b.at, blendMode = BlendMode.Plus,
    )
    // Twelve rays that rotate slowly as they fade.
    for (i in 0 until 12) {
        val ang = i * (PI.toFloat() / 6f) + k * 0.6f
        val r0 = r * 0.25f; val r1 = r * (0.9f + 0.2f * (i % 2))
        drawLine(
            b.color.copy(alpha = 0.6f * a), b.at + Offset(cos(ang) * r0, sin(ang) * r0), b.at + Offset(cos(ang) * r1, sin(ang) * r1),
            strokeWidth = 6f * a + 1f, blendMode = BlendMode.Plus,
        )
    }
    drawCircle(Color.White.copy(alpha = 0.5f * a), r * 0.55f, b.at, style = Stroke(3f * a + 0.5f), blendMode = BlendMode.Plus)
}

/** A gold coin seen at an angle [spin] (it turns as it flies). */
private fun DrawScope.drawCoin(at: Offset, r: Float, spin: Float) {
    val w = r * (0.35f + 0.65f * kotlin.math.abs(cos(spin)))
    drawCircle(Color(0x66FFD54A), r * 2.2f, at, blendMode = BlendMode.Plus)
    drawOval(Color(0xFF7A4A08), Offset(at.x - w, at.y - r), androidx.compose.ui.geometry.Size(w * 2, r * 2))
    drawOval(
        Brush.linearGradient(listOf(Color(0xFFFFF2B0), Color(0xFFFFC23A), Color(0xFFB87810)), Offset(at.x - w, at.y - r), Offset(at.x + w, at.y + r)),
        Offset(at.x - w * 0.86f, at.y - r * 0.86f), androidx.compose.ui.geometry.Size(w * 1.72f, r * 1.72f),
    )
    drawOval(Color(0xAAFFFFFF), Offset(at.x - w * 0.5f, at.y - r * 0.6f), androidx.compose.ui.geometry.Size(w * 0.5f, r * 0.45f))
}

/** Calls [onPlaced] with this element's center in root coordinates once it is laid out. */
fun Modifier.rootCenter(onPlaced: (Offset) -> Unit): Modifier = onGloballyPositioned { c ->
    onPlaced(c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f))
}

/** A golden burst behind this element the first time it shows (level-up lines and banners). */
fun Modifier.burstOnShow(key: Any, color: Color = Color(0xFFFFD54A)): Modifier = composed {
    var done by remember(key) { mutableStateOf(false) }
    val pop = remember(key) { Animatable(0.6f) }
    LaunchedEffect(key) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
    this.graphicsLayer { scaleX = pop.value; scaleY = pop.value }
        .rootCenter { c -> if (!done) { done = true; RewardFx.burst(c, color) } }
}

/** A number that counts toward [target] (used by counters receiving flying coins). */
@Composable
fun rememberCountUp(target: Int, from: Int = 0): Int = rememberCountUp(target.toLong(), from.toLong()).toInt()

/** The same for balances: exact at both ends, however big the number is. */
@Composable
fun rememberCountUp(target: Long, from: Long = 0L): Long {
    val anim = remember { Animatable(1f) }
    var start by remember { androidx.compose.runtime.mutableLongStateOf(from) }
    var end by remember { androidx.compose.runtime.mutableLongStateOf(from) }
    LaunchedEffect(target) {
        val f = anim.value
        start = between(start, end, f); end = target
        anim.snapTo(0f)
        anim.animateTo(1f, tween(1100))
    }
    return between(start, end, anim.value)
}

private fun between(a: Long, b: Long, f: Float): Long = when {
    f >= 1f -> b
    f <= 0f -> a
    // Both are balances (never negative), so the difference always fits.
    else -> (a + ((b - a).toDouble() * f).toLong()).coerceIn(minOf(a, b), maxOf(a, b))
}
