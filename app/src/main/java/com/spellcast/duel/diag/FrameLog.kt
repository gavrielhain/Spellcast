package com.spellcast.duel.diag

/**
 * Frame times of the last game screen (time between frames and the time a frame's work took),
 * kept only while the extras are open. Read by the performance page.
 */
object FrameLog {
    const val SIZE = 3600
    private val gap = FloatArray(SIZE)
    private val work = FloatArray(SIZE)
    @Volatile var count = 0
        private set
    private var next = 0

    fun begin() = synchronized(this) { count = 0; next = 0 }

    fun add(gapMs: Float, workMs: Float) {
        if (!Extras.active.value) return
        synchronized(this) {
            gap[next] = gapMs; work[next] = workMs
            next = (next + 1) % SIZE
            if (count < SIZE) count++
        }
    }

    data class Summary(val frames: Int, val avgGap: Float, val slowest: Float, val overPct: Int, val avgWork: Float, val recent: List<Float>)

    fun summary(): Summary? = synchronized(this) {
        if (count == 0) return null
        val start = (next - count + SIZE) % SIZE
        val g = FloatArray(count) { gap[(start + it) % SIZE] }
        val w = FloatArray(count) { work[(start + it) % SIZE] }
        Summary(count, g.average().toFloat(), g.max(), g.count { it > 16.7f } * 100 / count, w.average().toFloat(), g.takeLast(240))
    }
}
