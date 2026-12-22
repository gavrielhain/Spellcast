package com.spellcast.duel.net.online

import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.spellcast.duel.net.DuelLink
import com.spellcast.duel.net.GroupLink
import com.spellcast.duel.net.GroupMember
import com.spellcast.duel.net.GroupMsg
import com.spellcast.duel.game.GroupHost
import com.spellcast.duel.net.LinkState
import com.spellcast.duel.net.NetMsg
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Playing over the internet, with brokers that live in memory: the sealing, the rooms, drops and recovery. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class OnlineTest {
    /** A broker as small as can be. */
    private class FakeBroker {
        class Line(val listener: Wire.Listener) { var topic = ""; var open = true }
        val lines = ArrayList<Line>()
        val seen = ArrayList<ByteArray>()
        var down = false
        /** Swallows every message, though it says that it works. */
        var deaf = false

        fun open(l: Wire.Listener): Wire {
            val line = Line(l)
            val main = android.os.Handler(Looper.getMainLooper())
            if (down) main.post { l.closed("down") } else { lines.add(line); main.post { l.opened() } }
            return object : Wire {
                override fun send(bytes: ByteArray) { main.post { if (line.open) take(line, bytes) } }
                override fun close() { main.post { line.open = false; lines.remove(line) } }
            }
        }

        private fun take(line: Line, b: ByteArray) {
            var i = 1; var len = 0; var shift = 0
            while (true) { val d = b[i++].toInt(); len = len or ((d and 127) shl shift); shift += 7; if (d and 128 == 0) break }
            assertEquals("one packet at a time", b.size, i + len)
            fun text(at: Int): String { val n = (b[at].toInt() and 255 shl 8) or (b[at + 1].toInt() and 255); return b.decodeToString(at + 2, at + 2 + n) }
            when ((b[0].toInt() and 255) shr 4) {
                1 -> line.listener.bytes(byteArrayOf(0x20, 2, 0, 0))
                8 -> { line.topic = text(i + 2); line.listener.bytes(byteArrayOf(0x90.toByte(), 3, b[i], b[i + 1], 0)) }
                12 -> line.listener.bytes(byteArrayOf(0xD0.toByte(), 0))
                3 -> {
                    seen.add(b)
                    val t = text(i)
                    // In two pieces, as a network may deliver it.
                    if (!deaf) for (l in lines.toList()) if (l.topic == t) { l.listener.bytes(b.copyOf(3)); l.listener.bytes(b.copyOfRange(3, b.size)) }
                }
            }
        }

        fun cut() { for (l in lines.toList()) { l.open = false; lines.remove(l); l.listener.closed("cut") } }
    }

    private val one = FakeBroker()
    private val two = FakeBroker()
    private val links = ArrayList<OnlineDuel>()
    private val groups = ArrayList<OnlineGroup>()

    @Before fun setUp() {
        Brokers.list = listOf(Broker("one", "wss://one"), Broker("two", "wss://two"))
        Brokers.open = { b, l -> (if (b.name == "one") one else two).open(l) }
    }

    @After fun tearDown() {
        links.forEach { it.stop() }
        groups.forEach { it.stop() }
        pump(1000)
        Brokers.list = Brokers.PUBLIC
        Brokers.open = ::openWire
    }

    /** Lets [ms] of the game's clock pass. */
    private fun pump(ms: Long, until: () -> Boolean = { false }) {
        var t = 0L
        while (t < ms && !until()) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)); Thread.sleep(2); t += 50 }
    }

    /** Keys are made on another thread, in real time: waits for them too. */
    private fun waitFor(what: String, ms: Long = 60_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + 20_000
        var t = 0L
        while (!until() && t < ms && System.currentTimeMillis() < end) { pump(50); t += 50 }
        assertTrue(what, until())
    }

    private fun hello(name: String) = NetMsg.Hello(name, 1, 2, 30, DuelLink.PROTOCOL_VERSION, 3, 4, 5, "c", "", NetMsg.FAIR_ON, appVersion = 1)
    private fun duel() = OnlineDuel().also { links.add(it) }
    private val DuelLink.connected get() = state.value is LinkState.Connected

    private fun pair(): Pair<OnlineDuel, OnlineDuel> {
        val a = duel(); val b = duel()
        a.open(hello("Merlin-the-host"))
        waitFor("room ready") { a.ready.value }
        b.enter(hello("Morgana-the-guest"), a.code.value.lowercase())
        waitFor("connected") { a.connected && b.connected }
        waitFor("duel started") { a.starts.value == 1 && b.starts.value == 1 }
        return a to b
    }

    @Test fun aDuelStartsAndNothingIsReadableOnTheWay() {
        val (a, b) = pair()
        assertEquals("Morgana-the-guest", a.peer.value!!.name)
        assertEquals("Merlin-the-host", b.peer.value!!.name)
        val got = ArrayList<NetMsg>()
        b.listener = { got.add(it) }
        a.send(NetMsg.HpSync(42f, 17f))
        a.send(NetMsg.GameOver(true))
        waitFor("messages arrive") { got.size >= 2 }
        assertEquals(listOf(NetMsg.HpSync(42f, 17f), NetMsg.GameOver(true)), got)
        val all = (one.seen + two.seen).joinToString("") { it.toString(Charsets.ISO_8859_1) }
        for (secret in listOf("Merlin", "Morgana", a.code.value)) assertFalse("$secret is readable", secret in all)
        // Leaving says goodbye: the other side does not try to come back.
        b.inDuel = false
        a.stop()
        waitFor("left") { (b.state.value as? LinkState.Disconnected)?.left == true }
    }

    @Test fun aDuelComesBackAfterEverythingWasCut() {
        val (a, b) = pair()
        a.inDuel = true; b.inDuel = true
        val got = ArrayList<NetMsg>()
        b.listener = { got.add(it) }
        one.down = true; two.down = true
        one.cut(); two.cut()
        waitFor("both notice") { !a.connected && !b.connected }
        a.send(NetMsg.HpSync(1f, 2f))
        pump(6000)
        two.down = false
        waitFor("back") { a.connected && b.connected && a.resumes.value == 1 && b.resumes.value == 1 }
        assertEquals("the duel goes on, it does not start again", 1, b.starts.value)
        waitFor("what was sent meanwhile arrives") { NetMsg.HpSync(1f, 2f) in got }
    }

    @Test fun oneBrokenBrokerIsNotNoticed() {
        val (a, b) = pair()
        a.inDuel = true; b.inDuel = true
        one.cut(); one.down = true
        pump(20_000)
        assertTrue(a.connected && b.connected)
        // Worse: it says that it works but passes nothing on.
        one.down = false
        pump(8_000)
        one.deaf = true
        two.cut()
        pump(3_000)
        waitFor("still, or again, connected") { a.connected && b.connected }
        pump(15_000)
        assertTrue(a.connected && b.connected)
        assertEquals(1, b.starts.value)
    }

    @Test fun aThirdPlayerIsTurnedAwayAndAWrongCodeFindsNobody() {
        val (a, _) = pair()
        val c = duel()
        c.enter(hello("Third"), a.code.value)
        waitFor("turned away") { c.state.value is LinkState.Failed }
        val d = duel()
        d.enter(hello("Lost"), Seal.newCode())
        pump(15_000)
        assertEquals(LinkState.Discovering, d.state.value)
        assertTrue(a.connected)
    }

    @Test fun withNoBrokerItSaysSo() {
        one.down = true; two.down = true
        val a = duel()
        a.open(hello("Alone"))
        waitFor("trouble") { a.trouble.value }
        two.down = false
        waitFor("solved") { !a.trouble.value && a.ready.value }
    }

    private fun member(name: String) = GroupMember(0, name, 1, 2, 10)
    private fun join(name: String, watch: Boolean = false) = GroupMsg.Join(name, 1, 2, 10, 0, 0, 0, "", watch, GroupHost.PROTOCOL_VERSION, "", "")
    private fun group() = OnlineGroup().also { groups.add(it) }

    @Test fun aGroupRoomFillsAndEmpties() {
        val h = group()
        val s = h.host(member("Host"))
        val code = s.host!!.code
        val guests = listOf("Ann", "Ben").map { n -> group().also { it.search(join(n)); it.enter(code) } }
        val watcher = group().also { it.search(join("Watcher", watch = true)); it.enter(code) }
        val all = guests + watcher
        fun names(g: OnlineGroup) = g.session.value?.client?.members?.map { it.name }?.sorted()
        waitFor("everyone sees everyone") { all.all { names(it) == listOf("Ann", "Ben", "Host", "Watcher") } }
        assertTrue(watcher.session.value!!.client.spectating)
        // The host sends someone away.
        s.kick(s.client.members.first { it.name == "Ben" }.id)
        waitFor("Ben is out") { names(guests[0]) == listOf("Ann", "Host", "Watcher") && guests[1].session.value?.client?.hostLost == true }
        // A guest leaves.
        guests[0].stop()
        waitFor("Ann is out") { names(watcher) == listOf("Host", "Watcher") }
        h.stop()
        waitFor("the room closed") { watcher.state.value is GroupLink.State.Lost }
    }

    @Test fun sealedMessagesCannotBeChangedOrRepeated() {
        val key = Seal.random(32)
        val out = Seal.Out(key)
        val into = Seal.In(key)
        val got = ArrayList<String>()
        fun seal(s: String): ByteArray { lateinit var r: ByteArray; out.seal(byteArrayOf(3), s.encodeToByteArray()) { r = it }; return r }
        val msgs = (1..70).map { seal("m$it") }
        into.open(1, msgs[1]) { got.add(it.decodeToString()) }
        into.open(1, msgs[0]) { got.add(it.decodeToString()) }
        into.open(1, msgs[1]) { got.add("again") }
        assertEquals(listOf("m2", "m1"), got)
        val bad = msgs[2].copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }
        into.open(1, bad) { got.add("changed") }
        val head = msgs[2].copyOf().also { it[0] = 4 }
        into.open(1, head) { got.add("other head") }
        into.open(1, msgs[2]) { got.add(it.decodeToString()) }
        into.open(1, msgs[69]) { got.add(it.decodeToString()) }
        into.open(1, msgs[3]) { got.add("too old") }
        into.open(1, msgs[30]) { got.add(it.decodeToString()) }
        assertEquals(listOf("m2", "m1", "m3", "m70", "m31"), got)
        Crypto.open(Seal.random(32), ByteArray(12), byteArrayOf(), ByteArray(40)) { assertNull(it) }
    }

    /** The same answers as every other library: browsers and phones must agree on them. */
    @Test fun knownAnswers() {
        var key: ByteArray? = null
        Crypto.pbkdf2("password".encodeToByteArray(), "salt".encodeToByteArray(), 4096, 32) { key = it }
        waitFor("pbkdf2") { key != null }
        assertEquals("c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a", Seal.hex(key!!))
        var a: Crypto.Pair? = null; var b: Crypto.Pair? = null
        Crypto.newPair { a = it }; Crypto.newPair { b = it }
        waitFor("keys") { a != null && b != null }
        var ab: ByteArray? = null; var ba: ByteArray? = null
        val salt = ByteArray(32) { 7 }
        Crypto.agree(a!!, b!!.public, salt, byteArrayOf(1, 2), 64) { ab = it }
        Crypto.agree(b!!, a!!.public, salt, byteArrayOf(1, 2), 64) { ba = it }
        waitFor("agreed") { ab != null && ba != null }
        assertArrayEquals(ab, ba)
        // A point that is not on the curve is refused.
        var refused = false
        Crypto.agree(a!!, b!!.public.copyOf().also { it[64] = (it[64] + 1).toByte() }, salt, byteArrayOf(), 64) { refused = it == null }
        waitFor("refused") { refused }
    }

    @Test fun codes() {
        val seen = (1..200).map { Seal.newCode() }
        assertTrue(seen.all { c -> c.length == Seal.CODE_LENGTH && c.all { it in Seal.ALPHABET } && Seal.clean(c) == c })
        assertEquals(200, seen.toSet().size)
        assertEquals("ACDEFGH", Seal.clean(" acd-efgh jk"))
        // The keys A C D E F G H pressed while the keyboard is in Hebrew.
        assertEquals("ACDEFGH", Seal.clean("שבגקכעי"))
    }
}
