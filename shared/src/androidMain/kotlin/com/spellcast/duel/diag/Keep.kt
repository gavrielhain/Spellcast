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
 * later (the profile extras' log viewer, and the report any player can copy after a crash). Each
 * entry says where the player was: the screen, and in a fight the boss, the phase and the HP.
 * The newest text is kept when the file grows too big.
 */
object ErrorLog {
    private const val MAX_CHARS = 60_000
    private var file: File? = null
    private var pending: File? = null

    /** The screen on show (set on every navigation). */
    @Volatile var screen: String = ""

    /** What the fight on show is doing (boss, phase, HP), or null outside fights. */
    @Volatile var fight: (() -> String)? = null

    /** Entries written this run (tests check that a run wrote none). */
    @Volatile var written = 0
        private set

    /** Errors already written this run (a broken frame repeats; it is written once). */
    private val seen = HashSet<String>()

    fun install(context: Context) {
        if (file != null) return
        val dir = context.applicationContext.filesDir
        file = File(dir, "ux_log.txt")
        pending = File(dir, "ux_crash.txt")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching {
                val entry = note("crash in ${thread.name}", e)
                // Shown (with "send report") the next time the app opens.
                pending?.writeText(entry)
            }
            previous?.uncaughtException(thread, e)
        }
    }

    /** Where the player is, for an entry. */
    fun where(): String {
        val f = runCatching { fight?.invoke() }.getOrNull()
        return buildString {
            append("screen: ").append(screen.ifEmpty { "?" })
            if (f != null) append(" · fight: ").append(f)
        }
    }

    /** Adds an entry: when, where and the stack trace. Returns the entry's text. */
    fun note(where: String, e: Throwable?): String {
        val sw = StringWriter()
        sw.append("=== ").append(java.time.Instant.ofEpochMilli(System.currentTimeMillis()).toString())
            .append(" · ").append(where).append(" · v").append(com.spellcast.duel.BuildConfig.VERSION_NAME)
            .append(" (").append(com.spellcast.duel.BuildConfig.VERSION_CODE.toString()).append(")\n")
        sw.append(where()).append('\n')
        e?.printStackTrace(PrintWriter(sw))
        sw.append('\n')
        val text = sw.toString()
        written++
        lastEntry = text
        val f = file ?: return text
        synchronized(this) {
            val old = if (f.exists()) f.readText() else ""
            val all = old + text
            f.writeText(if (all.length > MAX_CHARS) all.takeLast(MAX_CHARS) else all)
        }
        return text
    }

    /** An error the game caught and got past: written once per kind each run. */
    fun recovered(where: String, e: Throwable) {
        val key = where + e.javaClass.name + e.stackTrace.take(3).joinToString()
        val first = synchronized(this) { seen.add(key) }
        if (first) runCatching { note("recovered · $where", e) }
    }

    /** The last entry written this run. */
    @Volatile var lastEntry: String? = null
        private set

    fun text(): String = synchronized(this) { file?.takeIf { it.exists() }?.readText().orEmpty() }
    fun clear() = synchronized(this) { file?.delete(); seen.clear(); Unit }

    /** The crash that closed the app last time, if it wasn't looked at yet. */
    fun pendingCrash(): String? = synchronized(this) { pending?.takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() } }
    fun dismissPending() = synchronized(this) { pending?.delete(); Unit }

    /** A report to paste in a message: the phone and app, then the entry. */
    fun report(entry: String): String = buildString {
        append("Spellcast ").append(com.spellcast.duel.BuildConfig.VERSION_NAME)
            .append(" (").append(com.spellcast.duel.BuildConfig.VERSION_CODE.toString()).append(")\n")
        append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
            .append(" · Android ").append(android.os.Build.VERSION.RELEASE).append(" (API ").append(android.os.Build.VERSION.SDK_INT.toString()).append(")\n\n")
        append(entry.take(12_000))
    }

    /** For tests: forget the files and what was written. */
    fun resetForTest(context: Context) {
        file = null; pending = null; screen = ""; fight = null; written = 0; lastEntry = null
        synchronized(this) { seen.clear() }
        File(context.applicationContext.filesDir, "ux_log.txt").delete()
        File(context.applicationContext.filesDir, "ux_crash.txt").delete()
    }
}
