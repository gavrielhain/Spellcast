package com.spellcast.duel.input

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The browser version casts by drawing only: there is no camera here, just the same shape. */
class HandTracker(context: Context) {
    class Latest { fun get(): HandFrame? = null }

    val status: StateFlow<HandStatus> = MutableStateFlow(HandStatus.NO_MODEL)
    val latest = Latest()
    val downgraded: StateFlow<Boolean> = MutableStateFlow(false)
    val usingGpu = false
    val maxHands = 0
    val detectionFps = 0f
    var renderFps = 60f

    companion object { fun modelAvailable(context: Context) = false }
}
