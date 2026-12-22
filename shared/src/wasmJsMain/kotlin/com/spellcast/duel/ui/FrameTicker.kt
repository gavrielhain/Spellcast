package com.spellcast.duel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos

/** Calls [onFrame] with the seconds since the last frame, every browser frame while on screen. */
@Composable
internal fun FrameTicker(key: Any?, onFrame: (dt: Float) -> Unit) {
    val callback = rememberUpdatedState(onFrame)
    LaunchedEffect(key) {
        var last = 0L
        while (true) withFrameNanos { now ->
            callback.value(if (last == 0L) 1f / 60f else ((now - last) / 1e9f).coerceIn(0f, 0.1f))
            last = now
        }
    }
}
