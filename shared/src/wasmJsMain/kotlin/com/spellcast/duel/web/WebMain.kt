@file:OptIn(ExperimentalComposeUiApi::class)

package com.spellcast.duel.web

import android.content.DisplayMetrics
import android.graphics.TextDraw
import androidx.activity.compose.WebBack
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Density
import androidx.compose.ui.window.ComposeViewport
import com.spellcast.duel.diag.Gate
import com.spellcast.duel.remote.Codes
import com.spellcast.duel.Lang
import com.spellcast.duel.audio.Haptics
import com.spellcast.duel.audio.SoundEngine
import com.spellcast.duel.ui.AppGraph
import com.spellcast.duel.ui.AppRoot
import com.spellcast.duel.ui.FontFiles
import kotlinx.browser.document
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private fun jsBytes(url: String, done: (ArrayBuffer?) -> Unit): Unit = js(
    "{ fetch(url).then(function (r) { return r.ok ? r.arrayBuffer() : null; }).then(function (b) { done(b); }).catch(function () { done(null); }); }"
)
private fun jsProgress(part: Double): Unit = js("{ if (window.scProgress) window.scProgress(part); }")
private fun jsFail(why: String): Unit = js("{ if (window.scFail) window.scFail(why); }")
private fun jsHideLoading(): Unit = js("{ var l = document.getElementById('loading'); if (l) l.remove(); }")
private fun jsOnVisible(f: (Boolean) -> Unit): Unit = js(
    "{ document.addEventListener('visibilitychange', function () { f(document.visibilityState === 'visible'); }); window.addEventListener('pagehide', function () { f(false); }); }"
)
private fun jsOnBack(f: () -> Boolean): Unit = js(
    """{
    // One extra step in the browser's history: Back inside the game goes back in the game.
    history.pushState({ sc: 1 }, '');
    window.addEventListener('popstate', function () { if (f()) history.pushState({ sc: 1 }, ''); else history.back(); });
    window.addEventListener('keydown', function (e) { if (e.key === 'Escape' && !e.defaultPrevented) f(); });
    }"""
)
private fun jsOnError(f: (String) -> Unit): Unit = js(
    "{ window.addEventListener('error', function (e) { f(String(e.message || e.error)); }); window.addEventListener('unhandledrejection', function (e) { f(String(e.reason && e.reason.stack || e.reason)); }); }"
)

private suspend fun file(url: String): ByteArray = suspendCancellableCoroutine { c ->
    jsBytes(url) { b -> if (b == null) c.resumeWithException(java.io.IOException("could not load $url")) else c.resume(Int8Array(b).toByteArray()) }
}

/** The room in the address (#join=CODE), taken out of it so that a reload does not go there again. */
private fun jsLink(): String = js("{ var h = location.hash; if (h.indexOf('#join') === 0) history.replaceState(null, '', location.pathname + location.search); return h; }")

private fun jsLocal(): Boolean = js("location.hostname === 'localhost'")
private fun jsSaveTools(save: ((String) -> Unit) -> Unit, load: (String, (Boolean) -> Unit) -> Unit, open: (String, String) -> String): Unit =
    js("{ window.scTest = { openCode: function (k, c) { return open(k, c); }, exportSave: function () { return new Promise(save); }, importSave: function (t) { return new Promise(function (r) { load(t, r); }); } }; }")

/** Windows lower than this (in dp) show the game smaller. */
private const val LOW_WINDOW = 620f

private class PageError(m: String) : Throwable(m)

/** Loads the fonts, reads the save and opens the game in the page. */
fun startGame() {
    MainScope().launch {
        try {
            FontFiles.rubik = file("fonts/rubik.ttf"); jsProgress(0.6)
            FontFiles.suez = file("fonts/suez_one.ttf"); jsProgress(0.7)
            FontFiles.symbols = file("fonts/symbols.ttf")
            FontFiles.emoji = file("fonts/emoji.ttf"); jsProgress(0.9)
            TextDraw.setFonts(FontFiles.rubik, FontFiles.symbols, FontFiles.emoji)
            open()
        } catch (e: Throwable) {
            println(e.stackTraceToString())
            jsFail(e.message ?: "")
        }
    }
}

private suspend fun open() {
    val page = android.app.Activity()
    Lang.init(page)
    com.spellcast.duel.diag.ErrorLog.install(page)
    jsOnError { com.spellcast.duel.diag.ErrorLog.recovered("page", PageError(it)) }
    AppGraph.init(page)
    Haptics.init(page)
    SoundEngine.init()
    SoundEngine.setTheme(com.spellcast.duel.audio.Music.MENU)
    AppGraph.repo.migrate()
    val p = AppGraph.repo.profile.first()
    SoundEngine.setVolumes(p.musicVolume, p.sfxVolume, p.voiceVolume, p.uiVolume)
    Haptics.enabled = p.haptics
    SoundEngine.setAmbient(true)
    jsOnVisible { on ->
        if (on) SoundEngine.resume() else { SoundEngine.setPen(false); SoundEngine.pause() }
        SoundEngine.setAmbient(on)
    }
    com.spellcast.duel.net.online.RoomLink.opened(jsLink())
    jsOnBack { WebBack.press() }
    // On a developer's own machine only: lets web/test/check.js move saves in and out.
    if (jsLocal()) jsSaveTools(
        { done -> MainScope().launch { done(AppGraph.repo.exportSave()) } },
        { text, done -> MainScope().launch { done(AppGraph.repo.importSave(text)) } },
        { key, code -> Codes.open(code, Gate.hex(key))?.let { Gate.toHex(it.id) + " " + it.pack.coins + " " + it.pack.message } ?: "" },
    )
    ComposeViewport(document.getElementById("game")!!) {
        val fonts = LocalFontFamilyResolver.current
        var ready by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            // Letters a font lacks (arrows, stars, emoji) are looked for in these.
            fonts.preload(FontFamily(Font("symbols", FontFiles.symbols)))
            fonts.preload(FontFamily(Font("emoji", FontFiles.emoji)))
            fonts.preload(FontFiles.body)
            fonts.preload(FontFiles.display)
            jsHideLoading()
            ready = true
        }
        if (ready) BoxWithConstraints(Modifier.fillMaxSize()) {
            // The game is made for a tall screen: in a low window (a phone on its side) it is drawn smaller, whole.
            val own = LocalDensity.current
            val fit = (maxHeight.value / LOW_WINDOW).coerceIn(0.5f, 1f)
            val density = remember(own, fit) { Density(own.density * fit, own.fontScale) }
            DisplayMetrics.density = density.density
            CompositionLocalProvider(LocalDensity provides density) { AppRoot() }
        }
    }
}
