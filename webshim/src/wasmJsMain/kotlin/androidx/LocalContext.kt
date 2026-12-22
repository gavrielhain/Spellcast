package androidx.compose.ui.platform

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

private val page = android.app.Activity()
val LocalContext = staticCompositionLocalOf<Context> { page }

class Configuration(val screenWidthDp: Int, val screenHeightDp: Int)
object LocalConfiguration {
    val current: Configuration
        @Composable get() {
            val px = LocalWindowInfo.current.containerSize
            val d = LocalDensity.current.density
            return Configuration((px.width / d).toInt(), (px.height / d).toInt())
        }
}
