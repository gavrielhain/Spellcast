package com.spellcast.duel.net

import android.content.Context

/** The browser has no Nearby: friends meet over the internet. */
internal object Links {
    const val HAS_LOCAL = false
    fun localDuel(context: Context): DuelLink = error("no local play in the browser")
    fun localGroup(context: Context): GroupLink = error("no local play in the browser")
}
