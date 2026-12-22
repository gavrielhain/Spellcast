package androidx.compose.ui.platform

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf

private val page = android.app.Activity()
val LocalContext = staticCompositionLocalOf<Context> { page }
