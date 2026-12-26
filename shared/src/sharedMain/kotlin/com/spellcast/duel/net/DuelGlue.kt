package com.spellcast.duel.net

import com.spellcast.duel.game.DuelEngine
import com.spellcast.duel.game.DuelNet
import com.spellcast.duel.game.Outcome
import com.spellcast.duel.game.Phase
import com.spellcast.duel.game.Side
import com.spellcast.duel.game.Spell
import kotlin.math.abs

/** Ties a duel's engine to the link: what the engine reports goes out, what arrives goes in. */
class DuelGlue(private val link: DuelLink) : DuelNet {
    lateinit var engine: DuelEngine

    override val isHost: Boolean get() = link.isHost

    private var begun = -1
    private var playing = 0
    /**
     * The round the engine is in. The link knows of the next one a moment before the engine
     * begins it, and what the old round still says or does must not count in the new one.
     */
    private val round: Int get() {
        if (begun != engine.restarts) { begun = engine.restarts; playing = link.round }
        return playing
    }
    override fun sendCast(projId: Int, spell: Spell, partner: Spell?, comboCode: Int) =
        link.send(NetMsg.Cast(projId, spell.id, partner?.id ?: NetMsg.NO_SPELL, link.stamp(), comboCode, round))
    override fun sendImpact(projId: Int, outcome: Outcome, damage: Float, newProjId: Int) =
        link.send(NetMsg.Impact(projId, outcome.ordinal, damage, newProjId, link.stamp(), round))
    override fun sendGameOver(hostWon: Boolean) = link.send(NetMsg.GameOver(hostWon, round))

    // This phone's own wizard goes out about 12 times a second, and only what changed.
    private var next = 0f
    private var nextFull = 0f
    private var hp = -1f
    private var mana = -1f
    private var impacts = -1
    private var hpFor = 0f
    private var manaFor = 0f

    override fun frame(dt: Float) {
        next -= dt; nextFull -= dt; hpFor -= dt; manaFor -= dt
        if (next > 0f || round != link.round) return
        next = STATE_SECONDS
        val me = engine.me
        val full = nextFull <= 0f
        // A lost update is made up for by the next few.
        if (abs(me.hp - hp) > 0.02f || engine.impactsSent != impacts) hpFor = REPEAT_SECONDS
        // The mana bar fills at a pace both phones know: only a jump is news.
        if (abs(me.mana - mana) > 6f) manaFor = REPEAT_SECONDS
        val phase = engine.phase.value
        val over = if (!isHost || (phase != Phase.KO && phase != Phase.OVER)) 0 else if (engine.winner.value == Side.ME) NetMsg.HOST_WON else NetMsg.GUEST_WON
        if (full) nextFull = FULL_SECONDS else if (hpFor <= 0f && manaFor <= 0f) return
        hp = me.hp; impacts = engine.impactsSent
        val withMana = full || manaFor > 0f
        if (withMana) mana = me.mana
        link.sendState(if (full || hpFor > 0f) hp else null, impacts and 0xFFFF, if (withMana) mana else null, over)
    }

    /** Handles the messages of the fight itself; false for anything else (rematch, pause...). */
    fun receive(msg: NetMsg): Boolean {
        when (msg) {
            // What was still on its way from the round before is not part of this one.
            is NetMsg.Cast -> if (msg.round == round) Spell.byId(msg.spellId)?.let {
                val ago = link.elapsedSince(msg.castTime)
                NetStats.shown((ago * 1000f).toInt())
                engine.remoteCast(msg.projId, it, Spell.byId(msg.partnerId), msg.comboCode, ago)
            }
            is NetMsg.Impact -> if (msg.round == round) engine.remoteImpact(msg.projId, Outcome.entries[msg.outcome.coerceIn(0, Outcome.entries.size - 1)], msg.damage, msg.newProjId, link.elapsedSince(msg.at))
            is NetMsg.GameOver -> if (msg.round < 0 || msg.round == round) engine.remoteGameOver(iWon = !msg.hostWon)
            is NetMsg.State -> if (msg.round == round) {
                engine.remoteState(msg.hp, msg.impacts, msg.mana)
                if (msg.over != 0) engine.remoteGameOver(iWon = msg.over == NetMsg.GUEST_WON)
            }
            is NetMsg.StateReq -> nextFull = 0f
            else -> return false
        }
        return true
    }

    private companion object {
        const val STATE_SECONDS = 0.08f
        const val REPEAT_SECONDS = 0.4f
        const val FULL_SECONDS = 1f
    }
}
