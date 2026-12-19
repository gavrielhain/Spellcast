package com.spellcast.duel.diag

import android.os.Handler
import android.os.Looper
import kotlin.random.Random

/**
 * The network lab on the way out: each message to another phone waits the set delay (plus a
 * random jitter, so messages can arrive out of order) or is dropped at the set rate. Nothing
 * changes while the lab is at zero or the extras are closed.
 */
object NetShaper {
    private val handler by lazy { Handler(Looper.getMainLooper()) }

    fun send(block: () -> Unit) {
        val n = Bench.liveNet
        if (n.isOff) { block(); return }
        if (n.lossPct > 0 && Random.nextInt(100) < n.lossPct) return
        val wait = n.delayMs + if (n.jitterMs > 0) Random.nextInt(n.jitterMs + 1) else 0
        if (wait <= 0) block() else handler.postDelayed({ block() }, wait.toLong())
    }
}
