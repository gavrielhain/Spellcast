package com.spellcast.duel

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes

private fun jsReload(): Unit = js("location.reload()")
private fun jsPageLang(tag: String): Unit = js("{ document.documentElement.lang = tag; }")

/**
 * The game's language in the browser. The texts are the app's own strings.xml files, turned into
 * two lists when the page is built. As on the phone, changing the language starts the game again.
 */
object Lang {
    enum class Code(val tag: String, val label: String) { HE("he", "עברית"), EN("en", "English") }

    var current: Code = Code.HE
        private set
    private var texts: List<String> = emptyList()

    val isHebrew: Boolean get() = current == Code.HE

    private const val PREFS = "spellcast_lang"
    private const val KEY = "lang"

    fun saved(context: Context): Code {
        val tag = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return Code.entries.firstOrNull { it.tag == tag } ?: Code.HE
    }

    /** Called first thing, before any text is built. */
    fun init(context: Context) {
        setForTest(context, saved(context))
        jsPageLang(current.tag)
    }

    fun setForTest(context: Context?, code: Code) {
        current = code
        texts = (if (code == Code.HE) TEXTS_HE else TEXTS_EN).split('\u0001')
    }

    fun change(activity: Activity, code: Code) {
        if (code == current) return
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code.tag).commit()
        jsReload()
    }

    fun get(@StringRes id: Int): String = texts.getOrElse(id) { "?" }
}
