package com.spellcast.duel.remote

import kotlinx.coroutines.CoroutineScope

private fun jsFetch(url: String, done: (String?) -> Unit): Unit = js(
    "{ fetch(url, { cache: 'no-cache' }).then(function (r) { return r.ok ? r.text() : null; }).then(function (t) { done(t); }).catch(function () { done(null); }); }"
)

/** How the shared config is fetched in a browser. */
internal object RemoteHttp {
    fun load(scope: CoroutineScope) = jsFetch(Remote.URL) { Remote.accept(it?.take(512 * 1024)) }
    suspend fun refresh(): Boolean = kotlinx.coroutines.suspendCancellableCoroutine { c -> jsFetch(Remote.URL) { c.resumeWith(Result.success(Remote.accept(it?.take(512 * 1024)))) } }
    fun get(url: String): String = throw java.io.IOException("the browser only loads in the background")
}
