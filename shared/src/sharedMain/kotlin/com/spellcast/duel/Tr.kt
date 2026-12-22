package com.spellcast.duel

import androidx.annotation.StringRes
import java.util.Locale

/** A text in the chosen language; [args] fill its %1\$s, %2\$s… */
fun tr(@StringRes id: Int, vararg args: Any?): String {
    val s = Lang.get(id)
    return if (args.isEmpty()) s else String.format(Locale.ROOT, s, *args)
}
