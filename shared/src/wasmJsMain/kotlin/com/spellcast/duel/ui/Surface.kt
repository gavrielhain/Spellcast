package com.spellcast.duel.ui

import android.app.Activity
import android.content.Context
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import com.spellcast.duel.fx.GameView
import com.spellcast.duel.fx.Scene
import com.spellcast.duel.fx.sysCanvas

/** A [Scene] hosted in Compose: stepped and drawn every browser frame, with touches and the mouse. */
@Composable
fun GameSurface(scene: Scene, modifier: Modifier = Modifier, onView: (GameView) -> Unit = {}) {
    val view = remember { GameView().also(onView) }
    view.scene = scene
    val frame = remember { mutableLongStateOf(0L) }
    val size = remember { IntArray(2) }
    LaunchedEffect(view) {
        view.begin()
        while (true) withFrameNanos { now ->
            view.step(now, size[0], size[1])
            frame.longValue = now
        }
    }
    Canvas(
        modifier.pointerInput(view) {
            awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); touch(e, view) } }
        }
    ) {
        frame.longValue
        size[0] = this.size.width.toInt()
        size[1] = this.size.height.toInt()
        drawIntoCanvas { view.draw(it.sysCanvas, size[0], size[1]) }
    }
}

/** A Compose pointer event as the [MotionEvent]s it stands for (one per finger that went down or up). */
private fun touch(e: PointerEvent, view: GameView) {
    val down = e.changes.filter { it.pressed || it.previousPressed }
    if (down.isEmpty()) return
    val ids = IntArray(down.size) { down[it].id.value.toInt() }
    val xs = FloatArray(down.size) { down[it].position.x }
    val ys = FloatArray(down.size) { down[it].position.y }
    fun send(action: Int, index: Int) {
        val used = view.touch(MotionEvent(action, index, down[index].uptimeMillis, ids, xs, ys))
        if (used) down.forEach { it.consume() }
    }
    var changed = false
    for ((i, c) in down.withIndex()) {
        // Another part of the screen (a button over the arena) already took this finger.
        if (c.isConsumed) continue
        if (c.pressed && !c.previousPressed) { changed = true; send(if (down.size == 1) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_POINTER_DOWN, i) }
        else if (!c.pressed && c.previousPressed) {
            changed = true
            send(MotionEvent.ACTION_MOVE, i)
            send(if (down.size == 1) MotionEvent.ACTION_UP else MotionEvent.ACTION_POINTER_UP, i)
        }
    }
    if (!changed && e.type == PointerEventType.Move) send(MotionEvent.ACTION_MOVE, 0)
}

fun Context.findActivity(): Activity? = this as? Activity

private fun jsAwake(on: Boolean): Unit = js(
    """{
    window.scAwake = on;
    var ask = function () { if (window.scAwake && navigator.wakeLock && document.visibilityState === 'visible') navigator.wakeLock.request('screen').then(function (l) { window.scLock = l; if (!window.scAwake) l.release(); }).catch(function () {}); };
    if (on) { ask(); if (!window.scAwakeAgain) { window.scAwakeAgain = true; document.addEventListener('visibilitychange', ask); } }
    else if (window.scLock) { window.scLock.release().catch(function () {}); window.scLock = null; }
    }"""
)

/** Keeps the screen on while this composable is shown (where the browser can). */
@Composable
fun KeepScreenOn() {
    DisposableEffect(Unit) {
        jsAwake(true)
        onDispose { jsAwake(false) }
    }
}
