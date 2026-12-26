package com.spellcast.duel.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.spellcast.duel.fx.Tilt
import com.spellcast.duel.fx.sysCanvas
import com.spellcast.duel.fx.scenery.Place
import com.spellcast.duel.fx.scenery.Stage
import com.spellcast.duel.game.GraphicsQuality

/** The menus' scenes: one [Stage] for each place, shared by the screens that show it, so moving between them is seamless. */
internal object Backdrops {
    var quality by mutableStateOf(GraphicsQuality.HIGH)

    class Entry(val place: Place) {
        val stage = Stage().also { it.place = place }
        var users = 0
        var last = 0L
        /** Moves the scene on, once for each frame however many screens show it. */
        fun step(now: Long) {
            if (now <= last) return
            val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 0.1f)
            last = now
            stage.quality = quality
            stage.tiltX = Tilt.x; stage.tiltY = Tilt.y
            stage.update(dt)
        }
    }

    private val entries = HashMap<Place, Entry>()
    fun of(p: Place) = entries.getOrPut(p) { Entry(p) }
}

/**
 * A menu's living background: the scene of [place], darkened by [calm] so that texts stay easy to read,
 * with a breath of [tint]. It moves slowly, so half the screen's frames are enough.
 */
@Composable
fun SceneBackdrop(place: Place, tint: Color = Color.Transparent, calm: Float = 0.4f, modifier: Modifier = Modifier.fillMaxSize()) {
    val e = remember(place) { Backdrops.of(place) }
    var frame by remember { mutableLongStateOf(0L) }
    DisposableEffect(e) {
        e.users++; e.stage.closed = false; Tilt.hold()
        onDispose { Tilt.drop(); if (--e.users == 0) { e.stage.closed = true; e.stage.release() } }
    }
    LaunchedEffect(e) {
        var shown = 0L
        while (true) withInfiniteAnimationFrameNanos { now -> if (now - shown > 28_000_000L) { shown = now; e.step(now); frame = now } }
    }
    Canvas(modifier) {
        frame // redraw when the scene moved
        drawIntoCanvas {
            val c = it.sysCanvas
            e.stage.quality = Backdrops.quality
            e.stage.draw(c, size.width.toInt(), size.height.toInt())
            e.stage.drawFront(c)
        }
        val ink = Color(0xFF05030C)
        drawRect(Brush.verticalGradient(0f to ink.copy(alpha = calm * 0.45f), 0.3f to ink.copy(alpha = calm), 0.85f to ink.copy(alpha = calm), 1f to ink.copy(alpha = calm * 0.7f)))
        if (tint != Color.Transparent) drawRect(Brush.radialGradient(listOf(tint.copy(alpha = 0.16f), Color.Transparent), Offset(size.width * 0.7f, size.height * 0.16f), size.width * 0.9f))
    }
}
