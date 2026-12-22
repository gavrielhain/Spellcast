package androidx.activity.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/** The newest enabled handler gets the browser's Back (and Escape); see the web page's code. */
object WebBack {
    private val handlers = ArrayList<() -> Unit>()
    internal fun add(h: () -> Unit) { handlers.add(h) }
    internal fun remove(h: () -> Unit) { handlers.remove(h) }
    /** False when nothing in the game wants it (the player may leave the page). */
    fun press(): Boolean { val h = handlers.lastOrNull() ?: return false; h(); return true }
}

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val now by rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        val h = { now() }
        if (enabled) WebBack.add(h)
        onDispose { WebBack.remove(h) }
    }
}

class BackDispatcher { fun onBackPressed() { WebBack.press() } }
class BackOwner { val onBackPressedDispatcher = BackDispatcher() }
val LocalOnBackPressedDispatcherOwner = androidx.compose.runtime.staticCompositionLocalOf<BackOwner?> { BackOwner() }
