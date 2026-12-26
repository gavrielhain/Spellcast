package com.spellcast.duel.net.online

import android.os.Handler
import android.os.Looper
import com.spellcast.duel.net.NetLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Room codes as links: what goes to a friend, and what comes back from a tap or from the clipboard. */
object RoomLink {
    const val SITE = "https://gavrielhain.github.io/Spellcast/"

    /** A small page that opens the app, or the game in the browser (see join/index.html). */
    fun of(code: String) = SITE + "join/#" + code

    /** A room to go into as soon as the game is on a menu. */
    val pending = MutableStateFlow<String?>(null)

    /** The game was opened by [link]. */
    fun opened(link: String?) { IN_LINK.find(link ?: return)?.let { m -> whole(m.groupValues[1])?.let { pending.value = it } } }

    /** The code in [text]: a link, a whole message with one in it, or just the code (typed in any way). */
    fun find(text: String?): String? {
        if (text == null) return null
        IN_LINK.find(text)?.let { m -> whole(m.groupValues[1])?.let { return it } }
        WORD.findAll(text).forEach { m -> if (m.value.none { it.isLowerCase() }) whole(m.value)?.let { return it } }
        return if (text.trim().length <= Seal.CODE_LENGTH + 3) whole(text) else null
    }

    private fun whole(s: String) = Seal.clean(s).takeIf { it.length == Seal.CODE_LENGTH }
    private val IN_LINK = Regex("join[/#=]+([A-Za-z0-9]{7})(?![A-Za-z0-9])")
    private val WORD = Regex("(?<![A-Za-z0-9])[A-Za-z0-9]{7}(?![A-Za-z0-9])")
}

/**
 * Someone played with online. [card] is that player's own secret address, handed over inside the
 * encrypted battle: whoever has it can call the player to another one, nobody else can.
 */
data class Friend(val card: String, val name: String, val at: Long) {
    companion object {
        const val MOST = 12
        fun encode(list: List<Friend>) = list.joinToString("\n") { "${it.card} ${it.at} ${it.name.replace('\n', ' ')}" }
        fun decode(s: String?): List<Friend> = s.orEmpty().lines().mapNotNull { l ->
            val p = l.split(' ', limit = 3)
            if (p.size < 3 || !isCard(p[0])) null else Friend(p[0], p[2], p[1].toLongOrNull() ?: 0L)
        }

        fun newCard() = Seal.hex(Seal.random(16))
        fun isCard(s: String) = s.length == 32 && s.all { it in '0'..'9' || it in 'a'..'f' }
        /** The card's part of a greeting's extras (skipped by whoever does not know it). */
        fun wire(card: String) = if (isCard(card)) ";f$card" else ""
        fun cardIn(extras: String?): String? = extras?.split(';')?.firstOrNull { it.startsWith("f") && isCard(it.drop(1)) }?.drop(1)
    }
}

/**
 * Calling a recent friend to a room. While the game is on a menu it listens at its own address; a
 * call goes to the friend's, sealed with a key made from the friend's card.
 */
object Invites : InviteLine()

open class InviteLine internal constructor() {
    class Invite(val from: Friend, val code: String)
    enum class Answer { CALLING, SEEN, COMING, NOT_NOW }

    private val _incoming = MutableStateFlow<Invite?>(null)
    /** A friend is calling right now. */
    val incoming: StateFlow<Invite?> = _incoming
    private val _calls = MutableStateFlow<Map<String, Answer>>(emptyMap())
    /** Whom we are calling (by card), and what came back. */
    val calls: StateFlow<Map<String, Answer>> = _calls

    private val main = Handler(Looper.getMainLooper())
    private var card = ""
    private var name = ""
    private var friends: List<Friend> = emptyList()
    private var mine: Seal.Room? = null
    private var net: BrokerNet? = null
    private var life = 0
    private val rooms = HashMap<String, Seal.Room>()
    private var code = ""
    private var heardAt = 0L
    /** Calls already answered here (by room). */
    private val answered = HashSet<String>()

    private fun now() = android.os.SystemClock.elapsedRealtime()

    /** Listens for calls from [friends]; the same again changes nothing. */
    fun listen(card: String, name: String, friends: List<Friend>) {
        this.name = name
        this.friends = friends
        if (this.card == card && life % 2 == 1) return
        silence()
        if (!Friend.isCard(card) || friends.isEmpty()) return
        this.card = card
        val mineNow = ++life
        room(card) { r ->
            if (life != mineNow) return@room
            mine = r
            net = BrokerNet(r.inbox, onMessage = { _, d -> if (life == mineNow) read(r, d) }, onChange = { if (life == mineNow) callAll() }).also { it.start() }
        }
        main.postDelayed(tick, TICK_MS)
    }

    /** Stops listening (a battle runs, or the game is not on the screen). */
    fun silence() {
        if (life % 2 == 0) return
        life++
        main.removeCallbacks(tick)
        net?.close()
        net = null
        mine = null
        card = ""
        _incoming.value = null
    }

    /** Calls [friend] to the room [code], again and again until an answer comes or [hangUp]. */
    fun call(friend: Friend, code: String) {
        if (this.code != code) { _calls.value = emptyMap(); this.code = code }
        _calls.value = _calls.value + (friend.card to Answer.CALLING)
        send(friend.card, CALL, code)
    }

    fun hangUp() { _calls.value = emptyMap(); code = "" }

    fun answer(invite: Invite, coming: Boolean) {
        answered.add(invite.code)
        _incoming.value = null
        send(invite.from.card, if (coming) COMING else NOT_NOW, invite.code)
    }

    private val tick = object : Runnable {
        override fun run() {
            callAll()
            // The caller gave up, or is gone.
            if (_incoming.value != null && now() - heardAt > QUIET_MS) _incoming.value = null
            main.postDelayed(this, TICK_MS)
        }
    }

    private fun callAll() { for ((c, a) in _calls.value) if (a == Answer.CALLING || a == Answer.SEEN) send(c, CALL, code) }

    private fun room(card: String, done: (Seal.Room) -> Unit) {
        rooms[card]?.let { done(it); return }
        Seal.room("card $card") { rooms[card] = it; done(it) }
    }

    /** What, when (so an old call cannot be played again), who, which room, and the name. */
    private fun send(to: String, what: Int, code: String) {
        val n = net ?: return
        if (!n.ready) return
        val t = System.currentTimeMillis()
        val plain = byteArrayOf(what.toByte()) + ByteArray(8) { (t shr (56 - 8 * it)).toByte() } + (card + code.padEnd(Seal.CODE_LENGTH) + name).encodeToByteArray()
        room(to) { r -> Seal.sealHello(r, KIND, ByteArray(0), plain) { net?.publish(r.inbox, it, -1) } }
    }

    private fun read(r: Seal.Room, data: ByteArray) {
        if (data.isEmpty() || data[0].toInt() != KIND) return
        Seal.openHello(r, data, ByteArray(0)) { p ->
            if (p == null || mine !== r || p.size < 9 + 32 + Seal.CODE_LENGTH) return@openHello
            var t = 0L
            for (i in 1..8) t = (t shl 8) or (p[i].toLong() and 0xFF)
            if (kotlin.math.abs(System.currentTimeMillis() - t) > FRESH_MS) return@openHello
            val text = p.decodeToString(9, p.size)
            val from = friends.firstOrNull { it.card == text.take(32) } ?: return@openHello
            heard(p[0].toInt(), from, text.substring(32, 32 + Seal.CODE_LENGTH), text.drop(32 + Seal.CODE_LENGTH).take(24))
        }
    }

    private fun heard(what: Int, from: Friend, code: String, name: String) {
        if (what == CALL) {
            if (Seal.clean(code) != code || code in answered) return
            heardAt = now()
            if (_incoming.value?.code != code) {
                NetLog.log("online", "invited")
                _incoming.value = Invite(from.copy(name = name.ifBlank { from.name }), code)
                send(from.card, SEEN, code)
            }
            return
        }
        if (code != this.code || from.card !in _calls.value) return
        val a = when (what) { SEEN -> Answer.SEEN; COMING -> Answer.COMING; NOT_NOW -> Answer.NOT_NOW; else -> return }
        if (_calls.value[from.card] != Answer.COMING) _calls.value = _calls.value + (from.card to a)
    }

    private companion object {
        private const val KIND = 9
        private const val CALL = 0
        private const val SEEN = 1
        private const val COMING = 2
        private const val NOT_NOW = 3
        private const val TICK_MS = 4000L
        private const val QUIET_MS = 14_000L
        private const val FRESH_MS = 10 * 60_000L
    }
}
