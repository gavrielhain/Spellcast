package com.spellcast.duel.remote

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** How the shared config is fetched on a phone. */
internal object RemoteHttp {
    suspend fun refresh(): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Remote.fetch() }
    /** Fetches in the background and hands the text to [Remote]. */
    fun load(scope: CoroutineScope) { scope.launch { Remote.fetch() } }

    fun get(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 15_000
            setRequestProperty("User-Agent", "Spellcast")
            useCaches = false
        }
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText().take(512 * 1024) }
        } finally { c.disconnect() }
    }
}
