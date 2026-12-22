package android.widget

import android.content.Context

private fun jsToast(t: String, ms: Int): Unit = js(
    """{
    var d = document.getElementById('sc-toast');
    if (!d) { d = document.createElement('div'); d.id = 'sc-toast'; document.body.appendChild(d); }
    d.textContent = t; d.dir = 'auto'; d.className = 'on';
    clearTimeout(window.scToast); window.scToast = setTimeout(function () { d.className = ''; }, ms);
    }"""
)

class Toast private constructor(private val text: String, private val ms: Int) {
    fun show() = jsToast(text, ms)
    companion object {
        const val LENGTH_SHORT = 2000
        const val LENGTH_LONG = 3500
        fun makeText(c: Context, text: CharSequence, ms: Int) = Toast(text.toString(), ms)
    }
}
