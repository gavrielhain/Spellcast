package com.spellcast.duel.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.spellcast.duel.fx.GameView
import com.spellcast.duel.fx.Scene

/** A [Scene] hosted in Compose. */
@Composable
fun GameSurface(scene: Scene, modifier: Modifier = Modifier, onView: (GameView) -> Unit = {}) {
    AndroidView(
        modifier = modifier,
        factory = { ctx -> GameView(ctx).also { it.scene = scene; onView(it) } },
        update = { it.scene = scene },
    )
}

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Keeps the screen on while this composable is shown. */
@Composable
fun KeepScreenOn() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}
