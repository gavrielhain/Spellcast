package com.spellcast.duel.diag

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/** Copies of the save kept on this phone (the profile extras): newest first, at most [MAX]. */
object SaveKeep {
    const val MAX = 8
    private fun dir(context: Context) = File(context.applicationContext.filesDir, "ux_keep").apply { mkdirs() }

    data class Copy(val file: File, val time: Long, val bytes: Long)

    fun list(context: Context): List<Copy> =
        dir(context).listFiles { f -> f.name.endsWith(".json") }.orEmpty()
            .mapNotNull { f -> f.name.removeSuffix(".json").toLongOrNull()?.let { Copy(f, it, f.length()) } }
            .sortedByDescending { it.time }

    fun add(context: Context, json: String, time: Long = System.currentTimeMillis()): Copy {
        var t = time
        while (File(dir(context), "$t.json").exists()) t++
        val f = File(dir(context), "$t.json")
        f.writeText(json)
        list(context).drop(MAX).forEach { it.file.delete() }
        return Copy(f, t, f.length())
    }

    fun read(copy: Copy): String? = runCatching { copy.file.readText() }.getOrNull()
    fun delete(copy: Copy) { copy.file.delete() }
}

/**
 * Crashes and caught errors, written to a small file on this phone so they can be read and copied
 * later (the profile extras' log viewer). The newest text is kept when the file grows too big.
 */
object ErrorLog {
    private const val MAX_CHARS = 60_000
    private var file: File? = null

    fun install(context: Context) {
        if (file != null) return
        file = File(context.applicationContext.filesDir, "ux_log.txt")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching { note("crash in ${thread.name}", e) }
            previous?.uncaughtException(thread, e)
        }
    }

    /** Adds an entry: when, where and the stack trace. */
    fun note(where: String, e: Throwable?) {
        val f = file ?: return
        val sw = StringWriter()
        sw.append("=== ").append(java.time.Instant.ofEpochMilli(System.currentTimeMillis()).toString())
            .append(" · ").append(where).append(" · v").append(com.spellcast.duel.BuildConfig.VERSION_NAME).append('\n')
        e?.printStackTrace(PrintWriter(sw))
        sw.append('\n')
        synchronized(this) {
            val old = if (f.exists()) f.readText() else ""
            val all = old + sw.toString()
            f.writeText(if (all.length > MAX_CHARS) all.takeLast(MAX_CHARS) else all)
        }
    }

    fun text(): String = synchronized(this) { file?.takeIf { it.exists() }?.readText().orEmpty() }
    fun clear() = synchronized(this) { file?.delete(); Unit }
}
