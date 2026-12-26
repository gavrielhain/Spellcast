package com.spellcast.duel.net.online

import android.os.Looper
import android.os.SystemClock
import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.GameEvent
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Spell
import com.spellcast.duel.game.Wizard
import com.spellcast.duel.net.DuelGlue
import com.spellcast.duel.net.DuelLink
import com.spellcast.duel.net.LinkState
import com.spellcast.duel.net.NetMsg
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.random.Random

/** A whole duel between two players' real code (links, engines) over a [SimNet], and what it measured. */
internal class NetBattle(private val seed: Int = 3) {
    class Player(val name: String, val host: Boolean) {
        val link = OnlineDuel()
        lateinit var engine: DuelEngine
        val fighting get() = ::engine.isInitialized
        lateinit var glue: DuelGlue
        var next = 0L
        /** Shot id to the moment it was cast here / first seen here / landed here. */
        val cast = HashMap<Int, Long>(); val seen = HashMap<Int, Long>(); val landed = HashMap<Int, Long>()
        var castDelayMax = 0L
    }
    val a = Player("Merlin", true); val b = Player("Morgana", false)
    val both get() = listOf(a, b)
    private val rnd = Random(seed)
    val spells = listOf(Spell.FIREBALL, Spell.LIGHTNING, Spell.ICE, Spell.SHIELD, Spell.FIREBALL, Spell.METEOR)
    var fightMs = 0L; private set

    private fun hello(n: String) = NetMsg.Hello(n, 1, 2, 30, DuelLink.PROTOCOL_VERSION, 3, 4, 5, "", "", NetMsg.FAIR_ON, appVersion = 1)
    private fun wizard(n: String) = Wizard(n, 0xFF5B2A9E.toInt(), 0xFF7FF3FF.toInt(), 30)

    fun frame(ms: Long = 16) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        for (p in both) if (p.fighting) {
            p.engine.paused = p.link.state.value !is LinkState.Connected
            p.engine.update(ms / 1000f)
            for (e in p.engine.events) when (e) {
                is GameEvent.Cast -> e.projectile?.let { (if (e.side == Side.ME) p.cast else p.seen)[it.id] = SystemClock.elapsedRealtime() }
                is GameEvent.Impact -> p.landed.getOrPut(e.p.id) { SystemClock.elapsedRealtime() }
                else -> Unit
            }
            p.engine.events.clear()
        }
    }

    fun waitFor(what: String, ms: Long = 40_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + 30_000; var t = 0L
        // Keys are made on another thread, in real time.
        while (!until() && t < ms && System.currentTimeMillis() < end) { frame(20); Thread.sleep(1); t += 20 }
        assertTrue(what, until())
    }

    fun meet() {
        a.link.open(hello(a.name))
        waitFor("room") { a.link.ready.value }
        b.link.enter(hello(b.name), a.link.code.value)
        waitFor("duel started") { both.all { it.link.starts.value == 1 } }
        for (p in both) {
            p.glue = DuelGlue(p.link)
            p.engine = DuelEngine(wizard(p.name), wizard(if (p === a) b.name else a.name), p.glue)
            p.glue.engine = p.engine
            p.link.listener = { p.glue.receive(it) }
            p.link.inDuel = true
        }
    }

    /** Lets the links run without the fight (they find the best way meanwhile). */
    fun link(ms: Long = 20) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    /** Both cast by themselves until one falls (or [maxMs] pass). [each] runs every frame. */
    fun fight(maxMs: Long = 90_000, each: (Long) -> Unit = {}) {
        val from = SystemClock.elapsedRealtime()
        while (SystemClock.elapsedRealtime() - from < maxMs && !both.all { it.engine.phase.value == Phase.OVER }) {
            frame()
            val now = SystemClock.elapsedRealtime()
            for (p in both) if (p.engine.phase.value == Phase.FIGHT && now > p.next) {
                p.next = now + 500 + rnd.nextInt(900)
                p.engine.castLocal(spells[rnd.nextInt(spells.size)], true)
            }
            each(now - from)
        }
        fightMs = SystemClock.elapsedRealtime() - from
    }

    /** Milliseconds from a cast on one screen until the other screen shows it. */
    fun shown(): List<Long> = pairs { from, to -> from.cast.mapNotNull { (id, t) -> to.seen[id]?.minus(t) } }
    /** How far apart the same shot lands on the two screens. */
    fun landings(): List<Long> = pairs { from, to -> from.cast.keys.mapNotNull { id -> val x = from.landed[id]; val y = to.landed[id]; if (x != null && y != null) x - y else null } }
    private fun pairs(f: (Player, Player) -> List<Long>) = f(a, b) + f(b, a)

    fun stop() { both.forEach { it.link.stop() }; repeat(100) { frame(20) } }

    companion object {
        fun List<Long>.p(q: Int) = if (isEmpty()) -1 else sorted()[(size - 1) * q / 100]
        fun List<Long>.avg() = if (isEmpty()) -1 else average().toLong()
    }
}
