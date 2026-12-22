package com.spellcast.duel.update

import android.content.Context
import com.spellcast.duel.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

private fun jsVersion(done: (String?) -> Unit): Unit = js(
    "{ fetch('version.json', { cache: 'no-store' }).then(function (r) { return r.ok ? r.text() : null; }).then(function (t) { done(t); }).catch(function () { done(null); }); }"
)
private fun jsReloadFresh(): Unit = js("{ if (window.scUpdate) window.scUpdate(); else location.reload(); }")

/**
 * New versions of the website: the page asks its own site for the newest build number, and
 * "update now" loads the page again with it. Same states and dialog as the app's updater.
 */
class Updater(context: Context) {
    val installedCode: Int = BuildConfig.VERSION_CODE
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state
    private var last = 0L

    fun onResume() {
        val t = System.currentTimeMillis()
        if (t - last in 0 until INTERVAL_MS) return
        last = t
        check(manual = false)
    }

    fun checkNow() { _state.value = UpdateState.Checking; check(manual = true) }

    private fun check(manual: Boolean) = jsVersion { text ->
        val info = runCatching {
            val o = JSONObject(text!!)
            ReleaseInfo(o.getInt("versionCode"), o.getString("versionName"), o.optString("notes"), "", 0L)
        }.getOrNull()
        _state.value = when {
            info != null && info.versionCode > installedCode -> UpdateState.Available(info)
            manual -> if (info == null) UpdateState.Offline else UpdateState.UpToDate
            else -> _state.value
        }
    }

    fun startDownload() = jsReloadFresh()
    fun cancelDownload() = later()
    fun later() { _state.value = UpdateState.Idle }
    fun install(context: Context) = jsReloadFresh()
    fun openInstallSettings(context: Context) = Unit
    fun clearStatus() { if (_state.value is UpdateState.UpToDate || _state.value is UpdateState.Offline) later() }

    private companion object { const val INTERVAL_MS = 60 * 60_000L }
}
