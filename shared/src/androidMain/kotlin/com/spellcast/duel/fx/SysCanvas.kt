package com.spellcast.duel.fx

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.nativeCanvas

/** The android.graphics canvas under a Compose one (in the browser: a Skia one with the same functions). */
val Canvas.sysCanvas: android.graphics.Canvas get() = nativeCanvas
