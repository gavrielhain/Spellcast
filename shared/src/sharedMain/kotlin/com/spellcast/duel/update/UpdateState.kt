package com.spellcast.duel.update

import java.io.File

sealed interface UpdateState {
    /** Nothing to show. */
    data object Idle : UpdateState
    /** A check started from Settings is running. */
    data object Checking : UpdateState
    /** The check from Settings found nothing newer. */
    data object UpToDate : UpdateState
    /** The check from Settings could not reach GitHub (the automatic check stays silent). */
    data object Offline : UpdateState
    /** "גרסה חדשה זמינה!" */
    data class Available(val info: ReleaseInfo) : UpdateState
    data class Downloading(val info: ReleaseInfo, val bytes: Long, val total: Long) : UpdateState {
        val fraction: Float get() = if (total > 0) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
    }
    /** Downloaded and checked, but Android does not yet let Spellcast install apps. */
    data class NeedsPermission(val info: ReleaseInfo, val file: File) : UpdateState
    /** Downloaded and checked: the system installer can take it. */
    data class ReadyToInstall(val info: ReleaseInfo, val file: File) : UpdateState
    data class Failed(val info: ReleaseInfo, val message: String) : UpdateState
}

/** True for the states that show the update dialog (on menu screens only). */
val UpdateState.showsDialog: Boolean
    get() = this is UpdateState.Available || this is UpdateState.Downloading ||
        this is UpdateState.NeedsPermission || this is UpdateState.ReadyToInstall || this is UpdateState.Failed
