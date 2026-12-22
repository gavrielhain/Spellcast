package com.spellcast.duel.input

enum class HandStatus { IDLE, STARTING, RUNNING, NO_MODEL, FAILED }

/**
 * One hand. Coordinates are normalized (0..1) in the upright, mirrored camera image
 * (the same orientation the user sees in the front camera preview).
 */
class HandObs(
    val tipX: Float,
    val tipY: Float,
    /** Thumb-to-index distance divided by palm length. Small = pinching. */
    val pinch: Float,
    /** True for the user's real left hand. */
    val left: Boolean,
)

/** All hands seen in one camera frame (0, 1 or 2). */
class HandFrame(
    val hands: List<HandObs>,
    val imageW: Int,
    val imageH: Int,
    val timeMs: Long,
) {
    val present: Boolean get() = hands.isNotEmpty()
}
