package com.spellcast.duel.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spellcast.duel.audio.Music
import com.spellcast.duel.audio.Sfx
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.diag.Bench
import com.spellcast.duel.diag.FrameLog
import com.spellcast.duel.diag.Lx
import com.spellcast.duel.diag.NetSim
import com.spellcast.duel.fx.PK
import com.spellcast.duel.fx.ParticleSystem
import com.spellcast.duel.game.Chapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Every sound with its own pitch and volume, and every music theme. */
@Composable
internal fun SoundLabPage() {
    var pitch by remember { mutableFloatStateOf(1f) }
    var volume by remember { mutableFloatStateOf(1f) }
    Text("🎚 " + Lx.t(Lx.X_PITCH), color = Palette.text, fontSize = 14.sp)
    ValueSlider(pitch, 0.5f..2f, 14, { "×" + fmt1(it) }, "slPitch") { pitch = it }
    Text("🔊 " + Lx.t(Lx.X_VOLUME), color = Palette.text, fontSize = 14.sp)
    ValueSlider(volume, 0f..1f, 9, { ltr("${(it * 100).toInt()}%") }, "slVolume") { volume = it }
    Section("🔔 " + Lx.t(Lx.X_SOUND)) {
        for (row in Sfx.entries.chunked(3)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (s in row) XChip(s.name.lowercase().replace('_', ' '), Palette.cyan, "snd_${s.name}") { SoundEngine.play(s, volume, pitch) }
        }
    }
    Section("🎵 " + Lx.t(Lx.X_MUSIC)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            XChip("🏠", Palette.gold, "musMenu") { SoundEngine.setTheme(Music.MENU) }
            for (c in Chapter.entries) XChip(c.hebrewName, Palette.violet, "mus_${c.ordinal}") { SoundEngine.setTheme(c.ordinal) }
        }
    }
    // Leaving the lab: back to the menu's music.
    DisposableEffect(Unit) { onDispose { SoundEngine.setTheme(Music.MENU) } }
}

private val KINDS = listOf(PK.GLOW to "✨", PK.SPARK to "⚡", PK.SMOKE to "💨", PK.FIRE to "🔥")

/** Bursts with chosen kind, count, spread, size, gravity and colors, on a tap. */
@Composable
internal fun ParticleLabPage() {
    val ps = remember { ParticleSystem(4000) }
    var kind by remember { mutableIntStateOf(PK.GLOW) }
    var count by remember { mutableIntStateOf(60) }
    var spread by remember { mutableFloatStateOf(500f) }
    var size by remember { mutableFloatStateOf(12f) }
    var gravity by remember { mutableFloatStateOf(0f) }
    var color by remember { mutableIntStateOf(0xFF5CF0FF.toInt()) }
    var color2 by remember { mutableIntStateOf(0xFFFF4A4A.toInt()) }
    var frame by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current.density
    var bursts by remember { mutableIntStateOf(0) }
    // Runs only while particles are alive (the screen rests, and goes idle, in between).
    LaunchedEffect(bursts) {
        var last = 0L
        while (ps.count > 0) withFrameNanos { now ->
            val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
            ps.update(dt)
            frame++
        }
        frame++
    }
    Canvas(
        Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A0618))
            .pointerInput(Unit) {
                detectTapGestures { p -> labBurst(ps, kind, p.x, p.y, count, spread * density, size * density, gravity * density, color, color2); bursts++ }
            }.testTag("plCanvas"),
    ) {
        @Suppress("UNUSED_VARIABLE") val tick = frame // redraw every frame
        drawIntoCanvas { c -> ps.drawSmoke(c.nativeCanvas); ps.drawGlow(c.nativeCanvas) }
    }
    Text("👆 " + Lx.t(Lx.X_TAP) + " · " + ltr("${frame.let { ps.count }}"), color = Palette.dim, fontSize = 12.sp, modifier = Modifier.testTag("plCount"))
    Choice(Lx.t(Lx.X_KIND), KINDS, KINDS.first { it.first == kind }, { it.second }) { kind = it.first }
    Text(Lx.t(Lx.X_COUNT), color = Palette.text, fontSize = 14.sp)
    ValueSlider(count.toFloat(), 5f..400f, 0, { ltr("${it.toInt()}") }, "plCountS") { count = it.toInt() }
    Text(Lx.t(Lx.X_SPEED), color = Palette.text, fontSize = 14.sp)
    ValueSlider(spread, 50f..1500f, 0, { ltr("${it.toInt()}") }, "plSpread") { spread = it }
    Text(Lx.t(Lx.X_SIZE), color = Palette.text, fontSize = 14.sp)
    ValueSlider(size, 2f..40f, 0, { ltr("${it.toInt()}") }, "plSize") { size = it }
    Text(Lx.t(Lx.X_GRAVITY), color = Palette.text, fontSize = 14.sp)
    ValueSlider(gravity, -1000f..2000f, 0, { ltr("${it.toInt()}") }, "plGravity") { gravity = it }
    ColorField("🎨 1", color) { color = it }
    ColorField("🎨 2", color2) { color2 = it }
}

internal fun labBurst(ps: ParticleSystem, kind: Int, x: Float, y: Float, n: Int, spread: Float, size: Float, gravity: Float, c: Int, c2: Int) {
    when (kind) {
        PK.SPARK -> ps.sparks(x, y, n, spread, c, size * 0.3f, 0.7f, gravity)
        PK.SMOKE -> ps.smoke(x, y, n, size * 2f, c)
        else -> ps.burst(x, y, n, spread, c, size, 0.9f, kind, c2, gravity)
    }
}

/** Delay, jitter and lost messages for games with other phones (from this phone). */
@Composable
internal fun NetLabPage() {
    val net by Bench.net.collectAsState()
    Text(Lx.t(Lx.X_NET_NOTE), color = Palette.dim, fontSize = 12.sp)
    Text("⏳ " + Lx.t(Lx.X_DELAY), color = Palette.text, fontSize = 14.sp)
    ValueSlider(net.delayMs.toFloat(), 0f..2000f, 19, { ltr("${it.toInt()}") }, "nlDelay") { Bench.setNet(net.copy(delayMs = it.toInt())) }
    Text("〰 " + Lx.t(Lx.X_JITTER), color = Palette.text, fontSize = 14.sp)
    ValueSlider(net.jitterMs.toFloat(), 0f..1000f, 19, { ltr("${it.toInt()}") }, "nlJitter") { Bench.setNet(net.copy(jitterMs = it.toInt())) }
    Text("✂ " + Lx.t(Lx.X_LOSS), color = Palette.text, fontSize = 14.sp)
    ValueSlider(net.lossPct.toFloat(), 0f..50f, 9, { ltr("${it.toInt()}%") }, "nlLoss") { Bench.setNet(net.copy(lossPct = it.toInt())) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        XChip("📶 3G", Palette.cyan, "nlBad") { Bench.setNet(NetSim(300, 150, 3)) }
        XChip("📵", Palette.red, "nlAwful") { Bench.setNet(NetSim(900, 600, 20)) }
        XChip("↺", Palette.gold, "nlOff") { Bench.setNet(NetSim()) }
    }
}

/** A quick drawing test on this phone: many glowing particles drawn into an off-screen picture. */
internal object PerfTest {
    data class Result(val avgMs: Float, val slowestMs: Float, val particles: Int)

    fun run(frames: Int = 90, w: Int = 720, h: Int = 1280): Result {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val ps = ParticleSystem(6000)
        val times = FloatArray(frames)
        var peak = 0
        for (i in 0 until frames) {
            if (i % 6 == 0) ps.burst(Random.nextFloat() * w, Random.nextFloat() * h, 260, 600f, 0xFF5CF0FF.toInt(), 18f, 1.2f, PK.FIRE, 0xFFFF4A4A.toInt())
            if (i % 9 == 0) ps.sparks(w / 2f, h / 2f, 120, 900f, 0xFFFFD54A.toInt())
            val t0 = System.nanoTime()
            ps.update(1f / 60f)
            canvas.drawColor(0xFF0A0618.toInt())
            ps.drawSmoke(canvas); ps.drawGlow(canvas)
            times[i] = (System.nanoTime() - t0) / 1e6f
            peak = maxOf(peak, ps.count)
        }
        bmp.recycle()
        return Result(times.average().toFloat(), times.max(), peak)
    }
}

/** The last game screen's frame times as numbers and a graph, and the drawing test. */
@Composable
internal fun PerfPage() {
    val scope = rememberCoroutineScope()
    val s = remember { FrameLog.summary() }
    var test by remember { mutableStateOf<PerfTest.Result?>(null) }
    var busy by remember { mutableStateOf(false) }
    Section("🎮 " + Lx.t(Lx.X_LAST)) {
        if (s == null) Text("—", color = Palette.dim, fontSize = 13.sp) else {
            Text(Lx.t(Lx.X_FRAMES, ltr("${s.frames}"), ltr("${s.overPct}")), color = Palette.text, fontSize = 13.sp, modifier = Modifier.testTag("pfFrames"))
            Text(Lx.t(Lx.X_RESULT, ltr(fmt1(s.avgGap)), ltr(fmt1(s.slowest)), ltr("—")), color = Palette.dim, fontSize = 12.sp)
            val max = s.recent.maxOrNull()?.coerceAtLeast(33f) ?: 33f
            Canvas(Modifier.fillMaxWidth().height(90.dp).testTag("pfGraph")) {
                val step = size.width / s.recent.size.coerceAtLeast(1)
                val line = size.height * (1f - 16.7f / max)
                drawLine(Color(0x88FFD54A), Offset(0f, line), Offset(size.width, line), 2f)
                s.recent.forEachIndexed { i, v ->
                    val hgt = size.height * (v / max).coerceAtMost(1f)
                    drawLine(if (v > 16.7f) Color(0xFFFF4A4A) else Color(0xFF5CF0FF), Offset(i * step, size.height), Offset(i * step, size.height - hgt), step.coerceAtLeast(1f))
                }
            }
        }
    }
    MagicButton(if (busy) Lx.t(Lx.P_RUNNING) else "⏱ " + Lx.t(Lx.X_RUN), color = Palette.gold, height = 50.dp, modifier = Modifier.testTag("pfRun")) {
        if (busy) return@MagicButton
        busy = true
        scope.launch { test = withContext(Dispatchers.Default) { PerfTest.run() }; busy = false }
    }
    test?.let { Text(Lx.t(Lx.X_RESULT, ltr(fmt1(it.avgMs)), ltr(fmt1(it.slowestMs)), ltr("${it.particles}")), color = Palette.gold, fontSize = 13.sp, modifier = Modifier.testTag("pfResult")) }
}
