package com.spellcast.duel.net.online

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spellcast.duel.net.NetLog
import com.spellcast.duel.net.online.NetBattle.Companion.avg
import com.spellcast.duel.net.online.NetBattle.Companion.p
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** Measures a whole online duel through a far and a near broker; the numbers go to build/net-delay.txt. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NetDelayTest {
    private val out = File("build/net-delay.txt")
    @After fun tearDown() = SimNet.uninstall()

    private fun run(title: String, vararg legs: SimNet.Leg, direct: SimNet.Leg? = null) {
        val net = SimNet()
        net.direct = direct
        legs.forEachIndexed { i, l -> net.broker("b$i", l) }
        net.install()
        val f = NetBattle()
        f.meet()
        if (direct != null) f.waitFor("a direct connection") { f.both.all { it.link.way.value?.direct == true } }
        repeat(200) { f.link() }
        net.brokers.forEach { it.messages = 0; it.bytes = 0; it.sizes.clear() }
        f.fight()
        val s = f.fightMs / 1000f
        val sent = net.brokers.sumOf { it.messages }
        val way = f.a.link.way.value
        val sizes = net.brokers.flatMap { it.sizes }.map { it.toLong() }
        out.appendText("$title: fight ${s.toInt()} s, ping ${way?.ping} ${if (way?.direct == true) "direct" else way?.server} (${f.a.link.rttMs.value}), cast shown after avg ${f.shown().avg()} p95 ${f.shown().p(95)} ms, " +
            "landing apart avg ${f.landings().map { kotlin.math.abs(it) }.avg()} p95 ${f.landings().map { kotlin.math.abs(it) }.p(95)} ms, " +
            "${"%.1f".format(sent / s)} msg/s, ${sizes.avg()} bytes each, per broker ${net.brokers.map { it.messages }}, corrected ${f.a.corrected + f.b.corrected} of ${f.a.cast.size + f.b.cast.size}, jump ${f.both.map { it.jump }}\n")
        f.assertAgreed(title)
        f.stop()
    }

    @Test fun near() = run("near 20 ms legs", SimNet.Leg(20, 5))
    @Test fun farFirst() = run("far 75 ms legs", SimNet.Leg(75, 20))
    @Test fun farLossy() = run("far 75 ms legs, 5% loss", SimNet.Leg(75, 20, 5))
    @Test fun direct() = run("direct 25 ms, brokers 75 ms", SimNet.Leg(75, 20), direct = SimNet.Leg(25, 8))
    @Test fun directLossy() = run("direct 40 ms + 5% loss, brokers 75 ms", SimNet.Leg(75, 20, 5), direct = SimNet.Leg(40, 20, 5))
    @Test fun mixed() = run("mixed 20/75/110 ms legs", SimNet.Leg(110, 60), SimNet.Leg(20, 60), SimNet.Leg(75, 60))
}
