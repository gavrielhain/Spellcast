package com.spellcast.duel.game

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Moments sent to every phone of a duel or group battle by the test tools: match events,
 * pause / slow for everyone and gifts. Every value is checked and kept inside safe limits on the
 * phone that receives it; older versions ignore the message.
 */
object LiveOps {
    const val METEORS = 1
    const val DOUBLE = 2
    const val MANA = 3
    const val HEAL = 4
    const val PAUSE = 10
    const val SLOW = 11
    const val GIFT = 20

    const val METEOR_DAMAGE = 10f
    const val HEAL_AMOUNT = 25f
    const val DOUBLE_SECONDS = 20f
    const val SLOW_SECONDS = 10f
    const val MAX_GIFT = 500
    const val GIFTS_PER_DAY = 3

    val events = listOf(METEORS, DOUBLE, MANA, HEAL)

    fun valid(kind: Int, value: Int): Boolean = when (kind) {
        in events -> true
        PAUSE -> value == 0 || value == 1
        SLOW -> value in 25..100
        GIFT -> value in 1..MAX_GIFT
        else -> false
    }

    private val _paused = MutableStateFlow(false)
    /** Paused for everyone by a test tool (cleared when a fight screen closes). */
    val paused: StateFlow<Boolean> = _paused
    /** Time factor for everyone (1 = normal) and how long it lasts. */
    @Volatile var slowK = 1f
        private set
    private var slowLeft = 0f
    private val _banner = MutableStateFlow<Pair<Int, Long>?>(null)
    /** The last moment received (kind, when) for a short banner. */
    val banner: StateFlow<Pair<Int, Long>?> = _banner

    /** Applies a received (or sent) moment to this phone; [engine] = this phone's fight, if any. */
    fun receive(kind: Int, value: Int, engine: DuelEngine?, both: Boolean) {
        if (!valid(kind, value)) return
        when (kind) {
            PAUSE -> _paused.value = value == 1
            SLOW -> { slowK = value / 100f; slowLeft = if (value >= 100) 0f else SLOW_SECONDS }
            GIFT -> Unit
            else -> engine?.liveEvent(kind, both)
        }
        _banner.value = kind to System.currentTimeMillis()
    }

    /** Real time passing (the slow ends by itself). */
    fun tick(realDt: Float) {
        if (slowLeft <= 0f) return
        slowLeft -= realDt
        if (slowLeft <= 0f) slowK = 1f
    }

    fun reset() { _paused.value = false; slowK = 1f; slowLeft = 0f; _banner.value = null }

    /** A gift's id for today's [n]th gift (at most [GIFTS_PER_DAY] a day, each paid once). */
    fun giftId(day: String, n: Int) = "g:$day:$n"
}
