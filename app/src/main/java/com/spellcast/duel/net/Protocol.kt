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
    ) : NetMsg()
    /** Host -> guest: start (or restart) a duel; both run a countdown. */
    object Start : NetMsg()
    /** comboCode: 0 none, 1 generic, 2+ named combo (see Combo.code). partnerId: second spell of a dual cast or [NO_SPELL]. */
    data class Cast(val projId: Int, val spellId: Int, val partnerId: Int, val castTime: Long, val comboCode: Int) : NetMsg()
    /** Defender -> attacker: how a projectile ended. outcome = Outcome.ordinal. */
    data class Impact(val projId: Int, val outcome: Int, val damage: Float, val newProjId: Int) : NetMsg()
    /** Host -> guest: authoritative HP. */
    data class HpSync(val hostHp: Float, val guestHp: Float) : NetMsg()
    data class GameOver(val hostWon: Boolean) : NetMsg()
    data class Ping(val t0: Long) : NetMsg()
    data class Pong(val t0: Long, val t1: Long) : NetMsg()
    object Rematch : NetMsg()
    data class Pause(val paused: Boolean) : NetMsg()
    object Leave : NetMsg()
    /** Host -> guest: the arena of the coming duel (Arena.ordinal). Older versions ignore it. */
    data class ArenaPick(val arena: Int) : NetMsg()

    fun encode(): ByteArray {
        val bos = ByteArrayOutputStream(32)
        val o = DataOutputStream(bos)
        when (this) {
            is Hello -> {
                o.writeByte(T_HELLO); o.writeUTF(name); o.writeByte(robe); o.writeByte(glow); o.writeByte(level); o.writeShort(version)
                o.writeByte(hat); o.writeByte(robeStyle); o.writeByte(staff)
                o.writeUTF(colors)
                o.writeUTF(upgrades); o.writeByte(fairPlay)
            }
            is Start -> o.writeByte(T_START)
            is Cast -> { o.writeByte(T_CAST); o.writeInt(projId); o.writeByte(spellId); o.writeByte(partnerId); o.writeLong(castTime); o.writeShort(comboCode) }
            is Impact -> { o.writeByte(T_IMPACT); o.writeInt(projId); o.writeByte(outcome); o.writeFloat(damage); o.writeInt(newProjId) }
            is HpSync -> { o.writeByte(T_HP); o.writeFloat(hostHp); o.writeFloat(guestHp) }
            is GameOver -> { o.writeByte(T_OVER); o.writeBoolean(hostWon) }
            is Ping -> { o.writeByte(T_PING); o.writeLong(t0) }
            is Pong -> { o.writeByte(T_PONG); o.writeLong(t0); o.writeLong(t1) }
            is Rematch -> o.writeByte(T_REMATCH)
            is Pause -> { o.writeByte(T_PAUSE); o.writeBoolean(paused) }
            is Leave -> o.writeByte(T_LEAVE)
            is ArenaPick -> { o.writeByte(T_ARENA); o.writeByte(arena) }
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
        private const val T_HP = 5
        private const val T_OVER = 6
        private const val T_PING = 7
        private const val T_PONG = 8
        private const val T_REMATCH = 9
        private const val T_PAUSE = 10
        private const val T_LEAVE = 11
        private const val T_ARENA = 12

        fun decode(bytes: ByteArray): NetMsg? = try {
            val i = DataInputStream(ByteArrayInputStream(bytes))
            when (i.readUnsignedByte()) {
                T_HELLO -> {
                    val h = Hello(i.readUTF(), i.readUnsignedByte(), i.readUnsignedByte(), i.readUnsignedByte(), i.readUnsignedShort())
                    // Older versions send no gear.
                    val g = if (i.available() >= 3) h.copy(hat = i.readUnsignedByte(), robeStyle = i.readUnsignedByte(), staff = i.readUnsignedByte()) else h
                    val c = if (i.available() >= 2) g.copy(colors = i.readUTF()) else g
                    // Older versions send no upgrades and no fair duel choice.
                    if (i.available() >= 3) c.copy(upgrades = i.readUTF(), fairPlay = i.readUnsignedByte()) else c
                }
                T_START -> Start
                T_CAST -> Cast(i.readInt(), i.readUnsignedByte(), i.readUnsignedByte(), i.readLong(), i.readUnsignedShort())
                T_IMPACT -> Impact(i.readInt(), i.readUnsignedByte(), i.readFloat(), i.readInt())
                T_HP -> HpSync(i.readFloat(), i.readFloat())
                T_OVER -> GameOver(i.readBoolean())
                T_PING -> Ping(i.readLong())
                T_PONG -> Pong(i.readLong(), i.readLong())
                T_REMATCH -> Rematch
                T_PAUSE -> Pause(i.readBoolean())
                T_LEAVE -> Leave
                T_ARENA -> ArenaPick(i.readUnsignedByte())
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
