package com.spellcast.duel.net

import android.content.Context

/** The ways this platform has to play with devices close by (the internet works everywhere). */
internal object Links {
    /** Whether there is a way to play without the internet. */
    const val HAS_LOCAL = true
    private var duel: NearbyDuel? = null
    private var group: NearbyGroup? = null

    fun localDuel(context: Context): DuelLink = duel ?: NearbyDuel(context.applicationContext).also { duel = it }
    fun localGroup(context: Context): GroupLink = group ?: NearbyGroup(context.applicationContext).also { group = it }
}
