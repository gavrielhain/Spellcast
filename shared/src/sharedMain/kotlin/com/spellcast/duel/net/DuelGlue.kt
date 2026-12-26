package com.spellcast.duel.net

import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.DuelNet
import com.spellcast.duel.game.Outcome
import com.spellcast.duel.game.Spell

/** Ties a duel's engine to the link: what the engine reports goes out, what arrives goes in. */
class DuelGlue(private val link: DuelLink) : DuelNet {
    lateinit var engine: DuelEngine

    override val isHost: Boolean get() = link.isHost
    override fun sendCast(projId: Int, spell: Spell, partner: Spell?, comboCode: Int) =
        link.send(NetMsg.Cast(projId, spell.id, partner?.id ?: NetMsg.NO_SPELL, link.now(), comboCode))
    override fun sendImpact(projId: Int, outcome: Outcome, damage: Float, newProjId: Int) =
        link.send(NetMsg.Impact(projId, outcome.ordinal, damage, newProjId))
    override fun sendHp(hostHp: Float, guestHp: Float) = link.send(NetMsg.HpSync(hostHp, guestHp))
    override fun sendGameOver(hostWon: Boolean) = link.send(NetMsg.GameOver(hostWon))
    override fun sendSnapshot(over: Boolean, hostWon: Boolean, hostHp: Float, guestHp: Float, hostMana: Float, guestMana: Float) =
        link.sendSnapshot(over, hostWon, hostHp, guestHp, hostMana, guestMana)

    /** Handles the messages of the fight itself; false for anything else (rematch, pause...). */
    fun receive(msg: NetMsg): Boolean {
        when (msg) {
            is NetMsg.Cast -> Spell.byId(msg.spellId)?.let { engine.remoteCast(msg.projId, it, Spell.byId(msg.partnerId), msg.comboCode, link.elapsedSince(msg.castTime)) }
            is NetMsg.Impact -> engine.remoteImpact(msg.projId, Outcome.entries[msg.outcome.coerceIn(0, Outcome.entries.size - 1)], msg.damage, msg.newProjId, link.oneWaySeconds)
            is NetMsg.HpSync -> engine.remoteHp(msg.hostHp, msg.guestHp)
            is NetMsg.GameOver -> engine.remoteGameOver(iWon = !msg.hostWon)
            is NetMsg.Snapshot -> engine.remoteSnapshot(msg.phase == NetMsg.SNAP_OVER, msg.hostWon, msg.hostHp, msg.guestHp, msg.hostMana)
            is NetMsg.SnapshotReq -> engine.sendSnapshot()
            else -> return false
        }
        return true
    }
}
