package android.graphics

import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin
import org.jetbrains.skia.BlendMode as SkBlendMode
import org.jetbrains.skia.Paint as SkPaint

/** android.graphics.Paint on a Skia paint (Android's own is one too, so the look is the same). */
open class Paint(flags: Int = 0) {
    constructor(other: Paint) : this() { set(other) }

    enum class Style(internal val sk: PaintMode) { FILL(PaintMode.FILL), STROKE(PaintMode.STROKE), FILL_AND_STROKE(PaintMode.STROKE_AND_FILL) }
    enum class Cap(internal val sk: PaintStrokeCap) { BUTT(PaintStrokeCap.BUTT), ROUND(PaintStrokeCap.ROUND), SQUARE(PaintStrokeCap.SQUARE) }
    enum class Join(internal val sk: PaintStrokeJoin) { MITER(PaintStrokeJoin.MITER), ROUND(PaintStrokeJoin.ROUND), BEVEL(PaintStrokeJoin.BEVEL) }
    enum class Align { LEFT, CENTER, RIGHT }

    /** The Skia paint, for shapes. Text goes through [TextDraw]. */
    val sk: SkPaint = SkPaint().also { it.isAntiAlias = flags and ANTI_ALIAS_FLAG != 0; it.isDither = flags and DITHER_FLAG != 0 }

    // Values are kept here as well: reading them back from Skia would cross into its module.
    private var argb = 0xFF000000.toInt()
    var color: Int
        get() = argb
        set(v) { if (v != argb) { argb = v; sk.color = v } }
    var alpha: Int
        get() = argb ushr 24
        set(v) { color = (argb and 0xFFFFFF) or (v.coerceIn(0, 255) shl 24) }

    var isAntiAlias: Boolean = flags and ANTI_ALIAS_FLAG != 0
        set(v) { if (v != field) { field = v; sk.isAntiAlias = v } }
    var isFilterBitmap: Boolean = flags and FILTER_BITMAP_FLAG != 0
    var isDither: Boolean = flags and DITHER_FLAG != 0
        set(v) { field = v; sk.isDither = v }

    var style: Style = Style.FILL
        set(v) { if (v != field) { field = v; sk.mode = v.sk } }
    var strokeWidth: Float = 0f
        set(v) { if (v != field) { field = v; sk.strokeWidth = if (v >= 0f) v else 0f } }
    var strokeCap: Cap = Cap.BUTT
        set(v) { if (v != field) { field = v; sk.strokeCap = v.sk } }
    var strokeJoin: Join = Join.MITER
        set(v) { if (v != field) { field = v; sk.strokeJoin = v.sk } }

    var shader: Shader? = null
        set(v) { if (v !== field || (v != null && v.version != shaderVersion)) { field = v; shaderVersion = v?.version ?: 0; sk.shader = v?.sk } }
    private var shaderVersion = 0

    var colorFilter: ColorFilter? = null
        set(v) { if (v !== field) { field = v; sk.colorFilter = v?.sk } }
    var blendMode: BlendMode? = null
        set(v) { field = v; sk.blendMode = v?.sk ?: SkBlendMode.SRC_OVER }
    var xfermode: Xfermode? = null
        set(v) { field = v; sk.blendMode = (v as? PorterDuffXfermode)?.mode?.sk ?: SkBlendMode.SRC_OVER }

    var textSize: Float = 12f
    var textAlign: Align = Align.LEFT
    var typeface: Typeface? = null
    var isFakeBoldText: Boolean = false
    internal var shadowRadius = 0f
    internal var shadowDx = 0f
    internal var shadowDy = 0f
    internal var shadowColor = 0

    fun setShadowLayer(radius: Float, dx: Float, dy: Float, color: Int) {
        shadowRadius = radius; shadowDx = dx; shadowDy = dy; shadowColor = color
        val s = sigma(radius)
        sk.imageFilter = if (radius > 0f) ImageFilter.makeDropShadow(dx, dy, s, s, color) else null
    }
    fun clearShadowLayer() { if (shadowRadius != 0f) { shadowRadius = 0f; sk.imageFilter = null } }

    fun measureText(text: String): Float = TextDraw.measure(text, this)
    fun descent(): Float = textSize * 0.25f
    fun ascent(): Float = -textSize * 0.93f

    /** The shader may have been moved ([Shader.setLocalMatrix]) after it was set. */
    internal fun ready(): SkPaint {
        val s = shader
        if (s != null && s.version != shaderVersion) { shaderVersion = s.version; sk.shader = s.sk }
        return sk
    }

    fun set(o: Paint) {
        color = o.color; isAntiAlias = o.isAntiAlias; isFilterBitmap = o.isFilterBitmap; isDither = o.isDither
        style = o.style; strokeWidth = o.strokeWidth; strokeCap = o.strokeCap; strokeJoin = o.strokeJoin
        shader = o.shader; colorFilter = o.colorFilter
        if (o.xfermode != null) xfermode = o.xfermode else blendMode = o.blendMode
        textSize = o.textSize; textAlign = o.textAlign; typeface = o.typeface; isFakeBoldText = o.isFakeBoldText
        if (o.shadowRadius > 0f) setShadowLayer(o.shadowRadius, o.shadowDx, o.shadowDy, o.shadowColor) else clearShadowLayer()
    }

    fun reset() = set(Paint())

    companion object {
        const val ANTI_ALIAS_FLAG = 1
        const val FILTER_BITMAP_FLAG = 2
        const val DITHER_FLAG = 4

        internal fun sigma(radius: Float) = if (radius > 0f) 0.57735f * radius + 0.5f else 0f
    }
}

enum class BlendMode(internal val sk: SkBlendMode) {
    CLEAR(SkBlendMode.CLEAR), SRC(SkBlendMode.SRC), SRC_OVER(SkBlendMode.SRC_OVER), PLUS(SkBlendMode.PLUS), SCREEN(SkBlendMode.SCREEN),
    MULTIPLY(SkBlendMode.MULTIPLY), DST_IN(SkBlendMode.DST_IN), DST_OUT(SkBlendMode.DST_OUT), SRC_IN(SkBlendMode.SRC_IN), SRC_ATOP(SkBlendMode.SRC_ATOP),
}

open class Xfermode
class PorterDuffXfermode(internal val mode: PorterDuff.Mode) : Xfermode()

object PorterDuff {
    enum class Mode(internal val sk: SkBlendMode) {
        CLEAR(SkBlendMode.CLEAR), SRC(SkBlendMode.SRC), SRC_OVER(SkBlendMode.SRC_OVER), SRC_IN(SkBlendMode.SRC_IN), SRC_ATOP(SkBlendMode.SRC_ATOP),
        DST_IN(SkBlendMode.DST_IN), DST_OUT(SkBlendMode.DST_OUT), DST_OVER(SkBlendMode.DST_OVER), ADD(SkBlendMode.PLUS), SCREEN(SkBlendMode.SCREEN),
        MULTIPLY(SkBlendMode.MODULATE), XOR(SkBlendMode.XOR),
    }
}

open class ColorFilter internal constructor(internal val sk: org.jetbrains.skia.ColorFilter)
class PorterDuffColorFilter(color: Int, mode: PorterDuff.Mode) : ColorFilter(org.jetbrains.skia.ColorFilter.makeBlend(color, mode.sk))
class LightingColorFilter(mul: Int, add: Int) : ColorFilter(org.jetbrains.skia.ColorFilter.makeLighting(mul, add))
class ColorMatrixColorFilter(m: FloatArray) : ColorFilter(org.jetbrains.skia.ColorFilter.makeMatrix(org.jetbrains.skia.ColorMatrix(*skRows(m)))) {
    constructor(m: ColorMatrix) : this(m.array)
}

/** Android's offsets (the fifth column) are 0..255, Skia's 0..1. */
private fun skRows(m: FloatArray) = FloatArray(20) { if (it % 5 == 4) m[it] / 255f else m[it] }

class ColorMatrix(src: FloatArray? = null) {
    val array: FloatArray = src?.copyOf() ?: IDENTITY.copyOf()

    fun reset() { IDENTITY.copyInto(array) }
    fun set(src: FloatArray) { src.copyInto(array) }
    fun set(src: ColorMatrix) { src.array.copyInto(array) }
    fun setScale(r: Float, g: Float, b: Float, a: Float) { array.fill(0f); array[0] = r; array[6] = g; array[12] = b; array[18] = a }

    fun setSaturation(sat: Float) {
        reset()
        val inv = 1f - sat
        val r = 0.213f * inv; val g = 0.715f * inv; val b = 0.072f * inv
        array[0] = r + sat; array[1] = g; array[2] = b
        array[5] = r; array[6] = g + sat; array[7] = b
        array[10] = r; array[11] = g; array[12] = b + sat
    }

    fun setRotate(axis: Int, degrees: Float) {
        reset()
        val a = degrees * kotlin.math.PI.toFloat() / 180f
        val c = kotlin.math.cos(a); val s = kotlin.math.sin(a)
        when (axis) {
            0 -> { array[6] = c; array[12] = c; array[7] = s; array[11] = -s }
            1 -> { array[0] = c; array[12] = c; array[2] = -s; array[10] = s }
            else -> { array[0] = c; array[6] = c; array[1] = s; array[5] = -s }
        }
    }

    fun setConcat(a: ColorMatrix, b: ColorMatrix) {
        val x = a.array; val y = b.array
        val out = FloatArray(20)
        var i = 0
        for (row in 0 until 20 step 5) {
            for (col in 0 until 4) out[i++] = x[row] * y[col] + x[row + 1] * y[col + 5] + x[row + 2] * y[col + 10] + x[row + 3] * y[col + 15]
            out[i++] = x[row] * y[4] + x[row + 1] * y[9] + x[row + 2] * y[14] + x[row + 3] * y[19] + x[row + 4]
        }
        out.copyInto(array)
    }

    fun postConcat(m: ColorMatrix) = setConcat(m, ColorMatrix(array))
    fun preConcat(m: ColorMatrix) = setConcat(ColorMatrix(array), m)

    private companion object {
        val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    }
}

open class Shader internal constructor(private val make: (org.jetbrains.skia.Matrix33) -> org.jetbrains.skia.Shader) {
    enum class TileMode(internal val sk: FilterTileMode) { CLAMP(FilterTileMode.CLAMP), REPEAT(FilterTileMode.REPEAT), MIRROR(FilterTileMode.MIRROR) }

    internal var sk: org.jetbrains.skia.Shader = make(org.jetbrains.skia.Matrix33.IDENTITY)
        private set
    internal var version = 1
        private set

    fun setLocalMatrix(m: Matrix?) {
        sk = make(m?.sk() ?: org.jetbrains.skia.Matrix33.IDENTITY)
        version++
    }
}

private fun style(tile: Shader.TileMode, m: org.jetbrains.skia.Matrix33) = org.jetbrains.skia.GradientStyle(tile.sk, true, m)

class LinearGradient(x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray, positions: FloatArray?, tile: TileMode) :
    Shader({ m -> org.jetbrains.skia.Shader.makeLinearGradient(x0, y0, x1, y1, colors, positions, style(tile, m)) }) {
    constructor(x0: Float, y0: Float, x1: Float, y1: Float, color0: Int, color1: Int, tile: TileMode) :
        this(x0, y0, x1, y1, intArrayOf(color0, color1), null, tile)
}

class RadialGradient(cx: Float, cy: Float, radius: Float, colors: IntArray, stops: FloatArray?, tile: TileMode) :
    Shader({ m -> org.jetbrains.skia.Shader.makeRadialGradient(cx, cy, radius, colors, stops, style(tile, m)) }) {
    constructor(cx: Float, cy: Float, radius: Float, center: Int, edge: Int, tile: TileMode) :
        this(cx, cy, radius, intArrayOf(center, edge), null, tile)
}

class BitmapShader(bitmap: Bitmap, tileX: TileMode, tileY: TileMode) :
    Shader({ m -> bitmap.image().makeShader(tileX.sk, tileY.sk, org.jetbrains.skia.SamplingMode.LINEAR, m) })

object Color {
    const val BLACK = 0xFF000000.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val TRANSPARENT = 0

    fun alpha(c: Int) = c ushr 24
    fun red(c: Int) = (c shr 16) and 0xFF
    fun green(c: Int) = (c shr 8) and 0xFF
    fun blue(c: Int) = c and 0xFF
    fun rgb(r: Int, g: Int, b: Int) = argb(255, r, g, b)
    fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b

    fun colorToHSV(color: Int, hsv: FloatArray) {
        val r = red(color) / 255f; val g = green(color) / 255f; val b = blue(color) / 255f
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
        var h = when { d == 0f -> 0f; mx == r -> (g - b) / d; mx == g -> 2f + (b - r) / d; else -> 4f + (r - g) / d } * 60f
        if (h < 0f) h += 360f
        hsv[0] = h; hsv[1] = if (mx == 0f) 0f else d / mx; hsv[2] = mx
    }

    fun HSVToColor(hsv: FloatArray): Int = HSVToColor(255, hsv)
    fun HSVToColor(alpha: Int, hsv: FloatArray): Int {
        val h = ((hsv[0] % 360f) + 360f) % 360f / 60f
        val s = hsv[1].coerceIn(0f, 1f); val v = hsv[2].coerceIn(0f, 1f)
        val i = h.toInt(); val f = h - i
        val p = v * (1f - s); val q = v * (1f - s * f); val t = v * (1f - s * (1f - f))
        val (r, g, b) = when (i) { 0 -> Triple(v, t, p); 1 -> Triple(q, v, p); 2 -> Triple(p, v, t); 3 -> Triple(p, q, v); 4 -> Triple(t, p, v); else -> Triple(v, p, q) }
        return argb(alpha, (r * 255f + 0.5f).toInt(), (g * 255f + 0.5f).toInt(), (b * 255f + 0.5f).toInt())
    }

    fun parseColor(s: String): Int {
        val v = s.removePrefix("#").toLong(16)
        return when (s.length) { 7 -> (v or 0xFF000000).toInt(); 9 -> v.toInt(); else -> throw IllegalArgumentException("Unknown color") }
    }
}
