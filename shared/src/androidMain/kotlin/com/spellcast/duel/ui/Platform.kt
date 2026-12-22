package com.spellcast.duel.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What this version of the game runs on: here, an Android phone. */
internal object Platform {
    const val WEB = false
    const val canFullscreen = false
    const val canVibrate = true
    fun toggleFullscreen() = Unit
}

/** Android's own file picker (no permission needed). A save is a few KB; anything huge is not one. */
@Composable
internal fun rememberSaveFiles(onSaved: (Boolean) -> Unit, onOpened: (String) -> Unit): SaveFiles {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var waiting by remember { mutableStateOf("") }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(waiting.toByteArray()) } }.isSuccess
            }
            onSaved(ok)
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { s ->
                        val b = s.readNBytesCompat(MAX_SAVE_BYTES)
                        b.toString(Charsets.UTF_8)
                    }
                }.getOrDefault("")
            }
            onOpened(text)
        }
    }
    return remember(create, open) {
        SaveFiles(
            save = { name, text -> waiting = text; runCatching { create.launch(name) }.onFailure { onSaved(false) } },
            // Files that came through a chat app may have lost their type.
            open = { runCatching { open.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }.onFailure { onOpened("") } },
        )
    }
}

private const val MAX_SAVE_BYTES = 4 * 1024 * 1024

private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    while (out.size() < max) {
        val n = read(buf)
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
