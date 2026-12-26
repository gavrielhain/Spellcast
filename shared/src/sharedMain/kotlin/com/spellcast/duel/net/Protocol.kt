package com.spellcast.duel.net

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/** Compact binary messages: one type byte followed by a few fields. */
sealed class NetMsg {
    /** The gear ids trail the old fields, so older versions read the message and ignore them. */
    data class Hello(
        val name: String, val robe: Int, val glow: Int, val level: Int, val version: Int,
        val hat: Int = 0, val robeStyle: Int = 0, val staff: Int = 0,
        /** The sender's spell colors ([com.spellcast.duel.game.SpellPalette.encode]). */
        val colors: String = "",
        /** The sender's spell upgrades ([com.spellcast.duel.game.UpgradeSet.encode]). */
        val upgrades: String = "",
        /** The sender's "fair duel" choice: [FAIR_UNKNOWN] (an older version), [FAIR_ON] or [FAIR_OFF]. The host's counts. */
        val fairPlay: Int = FAIR_UNKNOWN,
        /** The sender's app build number (versionCode); 0 = an older version that did not send it. */
        val appVersion: Int = 0,
        /**
         * Extra key=value fields separated by ';' (cosmetics such as "a3;t2;v1;c4"), empty from an
         * older version. New fields go here so the binary layout never has to change again.
         */
        val extras: String = "",
    ) : NetMsg()
    /** Host -> guest: start (or restart) a duel; both run a countdown that began at [at] on the host's clock (0 = not told). */
    data class Start(val at: Int = 0) : NetMsg()
    /** comboCode: 0 none, 1 generic, 2+ named combo (see Combo.code). partnerId: second spell of a dual cast or [NO_SPELL]. */
    data class Cast(val projId: Int, val spellId: Int, val partnerId: Int, val castTime: Int, val comboCode: Int, val round: Int = 0) : NetMsg()
    /** Defender -> attacker: how a projectile ended, and when ([at], the defender's clock). outcome = Outcome.ordinal. */
    data class Impact(val projId: Int, val outcome: Int, val damage: Float, val newProjId: Int, val at: Int = 0, val round: Int = 0) : NetMsg()
    /** [round]: which round ended; -1 from a build that did not say. */
    data class GameOver(val hostWon: Boolean, val round: Int = -1) : NetMsg()
    data class Ping(val t0: Long) : NetMsg()
    data class Pong(val t0: Long, val t1: Long) : NetMsg()
    object Rematch : NetMsg()
    data class Pause(val paused: Boolean) : NetMsg()
    object Leave : NetMsg()
    /** Host -> guest: the arena of the coming duel (Arena.ordinal). Older versions ignore it. */
    data class ArenaPick(val arena: Int) : NetMsg()
    /**
     * Either way, about 12 times a second while something changes: the sender's own wizard, only the
     * fields that changed (null = as before). It may be lost: a change is repeated a few times, and
     * once a second everything is sent. [round] counts duel starts, so nothing from the previous round
     * counts. [hp] always comes with [impacts], see [com.spellcast.duel.game.DuelEngine.remoteState].
     * [over]: from the host, once it is over: [HOST_WON] or [GUEST_WON].
     */
    data class State(val round: Int, val seq: Int, val hp: Float? = null, val impacts: Int = 0, val mana: Float? = null, val over: Int = 0) : NetMsg()
    /** Send a full [State] now (after a reconnect). */
    object StateReq : NetMsg()
    /** Either way: a test-tool moment ([com.spellcast.duel.game.LiveOps]). Older versions ignore it. */
    data class Live(val kind: Int, val value: Int) : NetMsg()

    fun encode(): ByteArray {
        val bos = ByteArrayOutputStream(32)
        val o = DataOutputStream(bos)
        when (this) {
            is Hello -> {
                o.writeByte(T_HELLO); o.writeUTF(name); o.writeByte(robe); o.writeByte(glow); o.writeByte(level); o.writeShort(version)
                o.writeByte(hat); o.writeByte(robeStyle); o.writeByte(staff)
                o.writeUTF(colors)
                o.writeUTF(upgrades); o.writeByte(fairPlay)
                o.writeInt(appVersion)
                o.writeUTF(extras)
            }
            is Start -> { o.writeByte(T_START); o.writeInt(at) }
            is Cast -> { o.writeByte(T_CAST); o.writeInt(projId); o.writeByte(spellId); o.writeByte(partnerId); o.writeInt(castTime); o.writeShort(comboCode); o.writeByte(round) }
            is Impact -> { o.writeByte(T_IMPACT); o.writeInt(projId); o.writeByte(outcome); o.writeFloat(damage); o.writeInt(newProjId); o.writeInt(at); o.writeByte(round) }
            is GameOver -> { o.writeByte(T_OVER); o.writeBoolean(hostWon); if (round >= 0) o.writeByte(round) }
            is Ping -> { o.writeByte(T_PING); o.writeLong(t0) }
            is Pong -> { o.writeByte(T_PONG); o.writeLong(t0); o.writeLong(t1) }
            is Rematch -> o.writeByte(T_REMATCH)
            is Pause -> { o.writeByte(T_PAUSE); o.writeBoolean(paused) }
            is Leave -> o.writeByte(T_LEAVE)
            is ArenaPick -> { o.writeByte(T_ARENA); o.writeByte(arena) }
            is State -> {
                o.writeByte(T_STATE); o.writeByte(round); o.writeShort(seq)
                o.writeByte((if (hp != null) 1 else 0) or (if (mana != null) 2 else 0) or (over shl 2))
                // A twentieth of a point is as fine as anyone can see.
                if (hp != null) { o.writeShort(Math.round(hp * 20f).coerceIn(0, 65535)); o.writeShort(impacts) }
                if (mana != null) o.writeByte(Math.round(mana).coerceIn(0, 255))
            }
            is StateReq -> o.writeByte(T_STATE_REQ)
            is Live -> { o.writeByte(T_LIVE); o.writeByte(kind); o.writeShort(value) }
        }
        o.flush()
        return bos.toByteArray()
    }

    companion object {
        const val NO_SPELL = 255
        const val FAIR_UNKNOWN = 0
        const val FAIR_ON = 1
        const val FAIR_OFF = 2

        /**
         * Whether spell upgrades count in a duel: only when the host turned "fair duel" off and the
         * guest's version knows about upgrades (an older phone would not apply them).
         */
        fun upgradesCount(host: Hello?, guest: Hello?): Boolean =
            host?.fairPlay == FAIR_OFF && guest != null && guest.fairPlay != FAIR_UNKNOWN
        private const val T_HELLO = 1
        private const val T_START = 2
        private const val T_CAST = 3
        private const val T_IMPACT = 4
        // 5, 13 and 14 were used until protocol 7.
        private const val T_OVER = 6
        private const val T_PING = 7
        private const val T_PONG = 8
        private const val T_REMATCH = 9
        private const val T_PAUSE = 10
        private const val T_LEAVE = 11
        private const val T_ARENA = 12
        private const val T_LIVE = 15
        private const val T_STATE = 16
        private const val T_STATE_REQ = 17
        const val HOST_WON = 1
        const val GUEST_WON = 2

        fun decode(bytes: ByteArray): NetMsg? = try {
            val i = DataInputStream(ByteArrayInputStream(bytes))
            when (i.readUnsignedByte()) {
                T_HELLO -> {
                    val h = Hello(i.readUTF(), i.readUnsignedByte(), i.readUnsignedByte(), i.readUnsignedByte(), i.readUnsignedShort())
                    // Older versions send no gear.
                    val g = if (i.available() >= 3) h.copy(hat = i.readUnsignedByte(), robeStyle = i.readUnsignedByte(), staff = i.readUnsignedByte()) else h
                    val c = if (i.available() >= 2) g.copy(colors = i.readUTF()) else g
                    // Older versions send no upgrades and no fair duel choice.
                    val u = if (i.available() >= 3) c.copy(upgrades = i.readUTF(), fairPlay = i.readUnsignedByte()) else c
                    val v = if (i.available() >= 4) u.copy(appVersion = i.readInt()) else u
                    if (i.available() >= 2) v.copy(extras = i.readUTF()) else v
                }
                T_START -> Start(if (i.available() >= 4) i.readInt() else 0)
                T_CAST -> Cast(i.readInt(), i.readUnsignedByte(), i.readUnsignedByte(), i.readInt(), i.readUnsignedShort(), i.readUnsignedByte())
                T_IMPACT -> Impact(i.readInt(), i.readUnsignedByte(), i.readFloat(), i.readInt(), i.readInt(), i.readUnsignedByte())
                T_OVER -> GameOver(i.readBoolean(), if (i.available() >= 1) i.readUnsignedByte() else -1)
                T_PING -> Ping(i.readLong())
                T_PONG -> Pong(i.readLong(), i.readLong())
                T_REMATCH -> Rematch
                T_PAUSE -> Pause(i.readBoolean())
                T_LEAVE -> Leave
                T_ARENA -> ArenaPick(i.readUnsignedByte())
                T_STATE -> {
                    val round = i.readUnsignedByte(); val seq = i.readUnsignedShort(); val has = i.readUnsignedByte()
                    val hp = if (has and 1 != 0) i.readUnsignedShort() / 20f else null
                    val impacts = if (hp != null) i.readUnsignedShort() else 0
                    State(round, seq, hp, impacts, if (has and 2 != 0) i.readUnsignedByte().toFloat() else null, has shr 2)
                }
                T_STATE_REQ -> StateReq
                T_LIVE -> Live(i.readUnsignedByte(), i.readUnsignedShort())
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
