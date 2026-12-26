package com.spellcast.duel.net.online

import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Links to rooms, the recent friends, and calling one of them to a room. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class InvitesTest {
    private val lines = ArrayList<InviteLine>()

    @After fun tearDown() { lines.forEach { it.silence() }; run(1000); SimNet.uninstall(); RoomLink.pending.value = null }

    private fun run(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    private fun waitFor(what: String, until: () -> Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (!until() && System.currentTimeMillis() < end) { run(20); Thread.sleep(2) }
        assertTrue(what, until())
    }

    @Test fun aCodeIsFoundInWhateverWasCopied() {
        repeat(30) {
            val code = Seal.newCode(group = it % 2 == 0)
            for (t in listOf(code, " $code\n", code.lowercase(), code.take(3) + "-" + code.drop(3), RoomLink.of(code), "https://x.y/Spellcast/#join=$code", "spellcast://join/$code",
                "בואו לקרב קוסמים ב־Spellcast! ⚔\nקוד החדר: $code\nכניסה ישירה: ${RoomLink.of(code)}", "קוד החדר: $code, מחכים")) assertEquals(t, code, RoomLink.find(t))
        }
        for (t in listOf(null, "", "שלום מה שלומך היום", "https://example.com/", "ABC", "Spellcast", "0000000")) assertNull(t, RoomLink.find(t))
        RoomLink.opened("spellcast://join/ACDEFGH"); assertEquals("ACDEFGH", RoomLink.pending.value)
        RoomLink.pending.value = null
        RoomLink.opened("https://gavrielhain.github.io/Spellcast/join/"); assertNull(RoomLink.pending.value)
    }

    @Test fun friendsAreKeptWhole() {
        val a = Friend(Friend.newCard(), "גבריאל המכשף", 5); val b = Friend(Friend.newCard(), "Bob, the 2nd", 9)
        assertEquals(listOf(a, b), Friend.decode(Friend.encode(listOf(a, b))))
        assertEquals(emptyList<Friend>(), Friend.decode("junk\n\nx y z"))
        assertEquals(a.card, Friend.cardIn("a3;t2;v1;c4;x1" + Friend.wire(a.card)))
        assertNull(Friend.cardIn("a3;t2;f12"))
        // Cosmetics are read as before next to it.
        assertEquals(com.spellcast.duel.game.Gear.DEFAULT.withExtras("a1;t2"), com.spellcast.duel.game.Gear.DEFAULT.withExtras("a1;t2" + Friend.wire(a.card)))
    }

    @Test fun aFriendIsCalledAndAnswers() {
        val net = SimNet(); net.broker("one", SimNet.Leg(40)); net.broker("two", SimNet.Leg(90)); net.install()
        val me = Friend(Friend.newCard(), "Me", 0); val pal = Friend(Friend.newCard(), "Pal", 0); val other = Friend(Friend.newCard(), "Other", 0)
        val mine = InviteLine().also { lines.add(it); it.listen(me.card, me.name, listOf(pal, other)) }
        val his = InviteLine().also { lines.add(it); it.listen(pal.card, pal.name, listOf(me)) }
        // Knows my friend's address, but is no friend there.
        val stranger = InviteLine().also { lines.add(it); it.listen(other.card, other.name, listOf(pal)) }
        run(1000); Thread.sleep(300); run(1000)
        stranger.call(pal, "ACDEFGH"); run(9000)
        assertNull("only friends are heard", his.incoming.value)
        mine.call(pal, "HJKMNPQ")
        waitFor("the call arrives") { his.incoming.value != null }
        assertEquals("HJKMNPQ", his.incoming.value!!.code)
        assertEquals("Me", his.incoming.value!!.from.name)
        waitFor("and the caller knows") { mine.calls.value[pal.card] == InviteLine.Answer.SEEN }
        run(20_000)
        assertNotNull("it stays while the caller waits", his.incoming.value)
        his.answer(his.incoming.value!!, coming = true)
        waitFor("on the way") { mine.calls.value[pal.card] == InviteLine.Answer.COMING }
        run(10_000)
        assertNull("answered once", his.incoming.value)
        mine.call(pal, "RTUVWXY"); waitFor("another") { his.incoming.value?.code == "RTUVWXY" }
        mine.hangUp()
        run(20_000)
        assertNull("the caller gave up", his.incoming.value)
    }
}
