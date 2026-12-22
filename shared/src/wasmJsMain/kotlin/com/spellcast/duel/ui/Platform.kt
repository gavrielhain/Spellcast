package com.spellcast.duel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

private fun jsCanFull(): Boolean = js("!!window.scCanFull")
private fun jsFull(): Unit = js("{ if (window.scFull) window.scFull(); }")
private fun jsCanVibrate(): Boolean = js("!!navigator.vibrate && matchMedia('(pointer: coarse)').matches")
private fun jsDownload(name: String, text: String): Unit = js(
    """{
    var a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([text], { type: 'application/json' }));
    a.download = name;
    document.body.appendChild(a); a.click(); a.remove();
    setTimeout(function () { URL.revokeObjectURL(a.href); }, 10000);
    }"""
)
private fun jsPick(done: (String) -> Unit): Unit = js(
    """{
    var i = document.createElement('input');
    i.type = 'file'; i.accept = '.json,application/json,text/plain'; i.style.display = 'none'; i.id = 'sc-file';
    i.onchange = function () {
        var f = i.files[0]; i.remove();
        if (!f) return;
        if (f.size > 4194304) { done(''); return; }
        f.text().then(done).catch(function () { done(''); });
    };
    document.body.appendChild(i); i.click();
    }"""
)

/** What this version of the game runs on: here, a web browser. */
internal object Platform {
    const val WEB = true
    val canFullscreen: Boolean get() = jsCanFull()
    val canVibrate: Boolean by lazy { jsCanVibrate() }
    fun toggleFullscreen() = jsFull()
}

/** The browser's download and its file chooser. */
@Composable
internal fun rememberSaveFiles(onSaved: (Boolean) -> Unit, onOpened: (String) -> Unit): SaveFiles {
    val saved = rememberUpdatedState(onSaved)
    val opened = rememberUpdatedState(onOpened)
    return remember { SaveFiles(save = { name, text -> jsDownload(name, text); saved.value(true) }, open = { jsPick { opened.value(it) } }) }
}
