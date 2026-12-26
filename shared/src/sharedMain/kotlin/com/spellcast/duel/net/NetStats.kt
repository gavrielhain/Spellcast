package com.spellcast.duel.net

import kotlin.math.abs

/** How two devices reach each other over the internet, for the player to see. [ping] is -1 until measured. */
data class NetWay(val direct: Boolean, val ping: Int, val server: String = "", val trying: Boolean = false, val stalled: Boolean = false)

/**
 * Measurements of the running online battle: round trips, traffic, and how long a spell takes from
 * the cast to the other screen. A line goes to [NetLog] every ten seconds, so "report a problem"
 * carries them. Nothing here says anything about the player.
 */
object NetStats {
    private const val EVERY_MS = 10_000L
    private var since = 0L
    private val trips = ArrayList<Int>()
    private val shown = ArrayList<Int>()
    private var messages = 0
    private var bytes = 0
    private var fast = 0
    private var received = 0
    private var dropped = 0
    private var queue = 0

    private var last: NetWay? = null
    /** The running numbers, for a report made between two lines. */
    fun now(): String = last?.let { "${if (it.direct) "direct" else "server ${it.server}"} ping ${it.ping} | trips ${trips.sum()} | cast to shown ${shown.sum()} | queue $queue, skipped $dropped" } ?: "-"

    fun trip(ms: Int) { trips.add(ms) }
    fun sent(size: Int, isFast: Boolean) { messages++; bytes += size; if (isFast) fast++ }
    fun received() { received++ }
    /** An update that was not sent because a newer one will do. */
    fun dropped() { dropped++ }
    /** Messages still waiting to be confirmed. */
    fun queued(n: Int) { if (n > queue) queue = n }
    /** A spell reached this screen [ms] after it was cast on the other one (by the shared clock). */
    fun shown(ms: Int) { shown.add(ms) }

    private fun MutableList<Int>.sum(): String {
        if (isEmpty()) return "-"
        val all = sorted()
        val jitter = zipWithNext { a, b -> abs(a - b) }.let { if (it.isEmpty()) 0 else it.sum() / it.size }
        return "avg ${all.sum() / all.size} p95 ${all[(all.size - 1) * 95 / 100]} jitter $jitter"
    }

    /** Writes the line when it is time. [way]: what carries the battle now. */
    fun tick(now: Long, way: NetWay) {
        if (since == 0L) { since = now; return }
        last = way
        val ms = now - since
        if (ms < EVERY_MS) return
        since = now
        if (messages + received > 0) NetLog.log(
            "stats",
            "${if (way.direct) "direct" else "server ${way.server}"} ping ${trips.sum()} | cast to shown ${shown.sum()} | " +
                "out ${messages * 1000 / ms}/s (fast ${fast * 1000 / ms}/s) in ${received * 1000 / ms}/s, ${if (messages > 0) bytes / messages else 0} B, queue $queue, skipped $dropped",
        )
        trips.clear(); shown.clear(); messages = 0; bytes = 0; fast = 0; received = 0; dropped = 0; queue = 0
    }

    fun reset() { since = 0L; trips.clear(); shown.clear(); messages = 0; bytes = 0; fast = 0; received = 0; dropped = 0; queue = 0 }
}
