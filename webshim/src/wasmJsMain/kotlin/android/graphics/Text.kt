package android.graphics

import org.jetbrains.skia.Canvas as SkCanvas
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.FontVariation
import org.jetbrains.skia.Paint as SkPaint
import org.jetbrains.skia.paragraph.Direction
import org.jetbrains.skia.paragraph.FontCollection
import org.jetbrains.skia.paragraph.Paragraph
import org.jetbrains.skia.paragraph.ParagraphBuilder
import org.jetbrains.skia.paragraph.ParagraphStyle
import org.jetbrains.skia.paragraph.Shadow
import org.jetbrains.skia.paragraph.TextStyle
import org.jetbrains.skia.paragraph.TypefaceFontProvider
import org.jetbrains.skia.Typeface as SkTypeface

class Typeface internal constructor(internal val bold: Boolean) {
    companion object {
        const val NORMAL = 0
        const val BOLD = 1
        const val ITALIC = 2
        const val BOLD_ITALIC = 3
        val DEFAULT = Typeface(false)
        val DEFAULT_BOLD = Typeface(true)
        val SANS_SERIF = DEFAULT
        val MONOSPACE = DEFAULT
        fun create(family: Typeface?, style: Int) = if (style and BOLD != 0) DEFAULT_BOLD else DEFAULT
        fun create(family: String?, style: Int) = if (style and BOLD != 0) DEFAULT_BOLD else DEFAULT
        fun defaultFromStyle(style: Int) = create(null as String?, style)
    }
}

/**
 * Text on the game's canvas. The browser gives Skia no fonts, so the page hands over its own
 * (letters and Hebrew, then emoji). Skia's paragraph lays the text out: right-to-left runs,
 * numbers inside Hebrew and emoji all come out as on the phone. Layouts are kept, since most
 * labels are drawn every frame.
 */
object TextDraw {
    private const val TEXT = "Game"
    private const val SYMBOLS = "GameSymbols"
    private const val EMOJI = "GameEmoji"
    private const val KEEP = 400

    private val provider = TypefaceFontProvider()
    private val fonts = FontCollection().also { it.setAssetFontManager(provider) }
    private var families = arrayOf(TEXT, SYMBOLS, EMOJI)

    /** [text]: a variable font with a weight axis; [symbols]: arrows, stars and marks; [emoji]: color emoji. */
    fun setFonts(text: ByteArray, symbols: ByteArray, emoji: ByteArray) {
        val base = FontMgr.default.makeFromData(Data.makeFromBytes(text))!!
        for (w in intArrayOf(400, 700)) provider.registerTypeface(base.makeClone(FontVariation("wght", w.toFloat())), TEXT)
        FontMgr.default.makeFromData(Data.makeFromBytes(symbols))?.let { provider.registerTypeface(it, SYMBOLS) }
        FontMgr.default.makeFromData(Data.makeFromBytes(emoji))?.let { provider.registerTypeface(it, EMOJI) }
        cache.clear()
    }

    private class Line(val p: Paragraph, val width: Float, val baseline: Float, var color: Int, var used: Int)
    private data class Key(val text: String, val size: Float, val bold: Boolean, val shadow: Float, val shadowColor: Int, val stroke: Float)
    private val cache = HashMap<Key, Line>()
    private var clock = 0

    private fun line(text: String, paint: Paint): Line {
        val bold = paint.typeface?.bold == true || paint.isFakeBoldText
        val stroke = if (paint.style == Paint.Style.FILL) -1f else paint.strokeWidth
        // Sizes and colors that change every frame would fill the store: sizes are rounded a little.
        val size = kotlin.math.round(paint.textSize.coerceIn(1f, 600f) * 4f) / 4f
        val shade = if (paint.shadowRadius > 0f) kotlin.math.round(paint.shadowRadius) else 0f
        val shadeColor = if (shade > 0f) (paint.shadowColor and 0xFFFFFF) or ((paint.shadowColor ushr 24) / 16 * 17 shl 24) else 0
        val key = Key(text, size, bold, shade, shadeColor, stroke)
        cache[key]?.let { l ->
            l.used = ++clock
            if (l.color == paint.color && paint.shader == null) return l
        }
        val st = TextStyle()
            .setFontFamilies(families).setFontSize(size)
            .setFontStyle(if (bold) FontStyle.BOLD else FontStyle.NORMAL)
            .setForeground(SkPaint().also {
                it.color = paint.color; it.isAntiAlias = true
                it.shader = paint.shader?.sk
                if (stroke >= 0f) { it.mode = paint.style.sk; it.strokeWidth = stroke; it.strokeJoin = paint.strokeJoin.sk }
            })
        if (shade > 0f) st.addShadow(Shadow(shadeColor, paint.shadowDx, paint.shadowDy, Paint.sigma(shade).toDouble()))
        val ps = ParagraphStyle().also { it.direction = if (firstStrongRtl(text)) Direction.RTL else Direction.LTR; it.maxLinesCount = 1 }
        val p = ParagraphBuilder(ps, fonts).pushStyle(st).addText(text).build()
        p.layout(Float.POSITIVE_INFINITY)
        val w = p.maxIntrinsicWidth
        // An endless line would place right-to-left text at infinity: lay it out at its own width.
        p.layout(kotlin.math.ceil(w) + 1f)
        val l = Line(p, w, p.alphabeticBaseline, paint.color, ++clock)
        if (cache.size > KEEP) {
            val old = clock - KEEP / 2
            cache.entries.removeAll { it.value.used < old }
        }
        cache[key] = l
        return l
    }

    fun measure(text: String, paint: Paint): Float = if (text.isEmpty()) 0f else line(text, paint).width

    fun draw(c: SkCanvas, text: String, x: Float, y: Float, paint: Paint) {
        if (text.isEmpty() || paint.alpha == 0) return
        val l = line(text, paint)
        val box = kotlin.math.ceil(l.width) + 1f
        val left = when (paint.textAlign) {
            Paint.Align.LEFT -> x
            Paint.Align.CENTER -> x - l.width / 2f
            Paint.Align.RIGHT -> x - l.width
        }
        // Right-to-left lines are laid out from the right edge of their box.
        val shift = if (firstStrongRtl(text)) l.width - box else 0f
        l.p.paint(c, left + shift, y - l.baseline)
    }

    /** As Android decides a line's direction: by its first letter. */
    private fun firstStrongRtl(s: String): Boolean {
        for (ch in s) {
            if (ch in '\u0590'..'\u08FF' || ch == '\u200F' || ch == '\u2067') return true
            if (ch.isLetter() || ch == '\u200E' || ch == '\u2066') return false
        }
        return false
    }
}
