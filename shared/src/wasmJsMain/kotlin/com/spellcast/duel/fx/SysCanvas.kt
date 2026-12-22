package com.spellcast.duel.fx

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.nativeCanvas

/** The Skia canvas under a Compose one, with android.graphics' functions. */
val Canvas.sysCanvas: android.graphics.Canvas get() = android.graphics.Canvas(nativeCanvas)
