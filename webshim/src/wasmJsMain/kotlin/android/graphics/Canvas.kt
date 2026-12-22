package android.graphics

import org.jetbrains.skia.BlendMode as SkBlendMode
import org.jetbrains.skia.Canvas as SkCanvas
import org.jetbrains.skia.ClipMode
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect as SkRect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Bitmap as SkBitmap
import org.jetbrains.skia.Paint as SkPaint

/** android.graphics.Canvas on a Skia canvas: a bitmap's own, or the one Compose is drawing on. */
class Canvas private constructor(val sk: SkCanvas, private val target: Bitmap?) {
    constructor(sk: SkCanvas) : this(sk, null)
    constructor(bitmap: Bitmap) : this(SkCanvas(bitmap.sk), bitmap)

    val width: Int get() = target?.width ?: 0
    val height: Int get() = target?.height ?: 0
    val isHardwareAccelerated: Boolean get() = target == null

    /** A bitmap that was drawn into needs a new image the next time it is shown. */
    private fun p(paint: Paint): SkPaint { target?.touch(); return paint.ready() }

    fun drawCircle(x: Float, y: Float, r: Float, paint: Paint) { if (r > 0f) sk.drawCircle(x, y, r, p(paint)) }
    fun drawLine(x0: Float, y0: Float, x1: Float, y1: Float, paint: Paint) { sk.drawLine(x0, y0, x1, y1, p(paint)) }
    fun drawPoint(x: Float, y: Float, paint: Paint) { sk.drawPoint(x, y, p(paint)) }
    fun drawPath(path: Path, paint: Paint) { sk.drawPath(path.sk, p(paint)) }
    fun drawRect(l: Float, t: Float, r: Float, b: Float, paint: Paint) { sk.drawRect(rect(l, t, r, b), p(paint)) }
    fun drawRect(r: RectF, paint: Paint) = drawRect(r.left, r.top, r.right, r.bottom, paint)
    fun drawOval(l: Float, t: Float, r: Float, b: Float, paint: Paint) { sk.drawOval(rect(l, t, r, b), p(paint)) }
    fun drawOval(r: RectF, paint: Paint) = drawOval(r.left, r.top, r.right, r.bottom, paint)
    fun drawRoundRect(l: Float, t: Float, r: Float, b: Float, rx: Float, ry: Float, paint: Paint) {
        if (r <= l || b <= t) return
        sk.drawRRect(RRect.makeLTRB(l, t, r, b, rx.coerceAtLeast(0f), ry.coerceAtLeast(0f)), p(paint))
    }
    fun drawRoundRect(r: RectF, rx: Float, ry: Float, paint: Paint) = drawRoundRect(r.left, r.top, r.right, r.bottom, rx, ry, paint)
    fun drawArc(l: Float, t: Float, r: Float, b: Float, start: Float, sweep: Float, useCenter: Boolean, paint: Paint) {
        if (r > l && b > t) sk.drawArc(l, t, r, b, start, sweep, useCenter, p(paint))
    }
    fun drawArc(r: RectF, start: Float, sweep: Float, useCenter: Boolean, paint: Paint) = drawArc(r.left, r.top, r.right, r.bottom, start, sweep, useCenter, paint)
    fun drawLines(pts: FloatArray, paint: Paint) = drawLines(pts, 0, pts.size, paint)
    fun drawLines(pts: FloatArray, offset: Int, count: Int, paint: Paint) {
        val q = p(paint)
        var i = offset
        while (i + 3 < offset + count) { sk.drawLine(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], q); i += 4 }
    }
    fun drawPaint(paint: Paint) { sk.drawPaint(p(paint)) }
    fun drawColor(color: Int) { target?.touch(); sk.drawPaint(SkPaint().also { it.color = color }) }
    fun drawColor(color: Int, mode: PorterDuff.Mode) { target?.touch(); sk.drawPaint(SkPaint().also { it.color = color; it.blendMode = mode.sk }) }

    fun drawText(text: String, x: Float, y: Float, paint: Paint) { target?.touch(); TextDraw.draw(sk, text, x, y, paint) }

    fun drawBitmap(b: Bitmap, left: Float, top: Float, paint: Paint?) {
        target?.touch()
        sk.drawImageRect(b.image(), b.bounds, SkRect(left, top, left + b.width, top + b.height), sampling(paint), paint?.ready(), true)
    }
    fun drawBitmap(b: Bitmap, src: Rect?, dst: RectF, paint: Paint?) {
        if (dst.right <= dst.left || dst.bottom <= dst.top) return
        target?.touch()
        sk.drawImageRect(b.image(), src?.sk() ?: b.bounds, dst.sk(), sampling(paint), paint?.ready(), true)
    }
    fun drawBitmap(b: Bitmap, src: Rect?, dst: Rect, paint: Paint?) {
        target?.touch()
        sk.drawImageRect(b.image(), src?.sk() ?: b.bounds, dst.sk(), sampling(paint), paint?.ready(), true)
    }
    fun drawBitmap(b: Bitmap, m: Matrix, paint: Paint?) { save(); concat(m); drawBitmap(b, 0f, 0f, paint); restore() }

    /** The bitmap bent over a grid of points (as Android does it: two triangles per cell). */
    fun drawBitmapMesh(b: Bitmap, mw: Int, mh: Int, verts: FloatArray, vertOffset: Int, colors: IntArray?, colorOffset: Int, paint: Paint?) {
        target?.touch()
        val n = mw * mh * 6
        val pos = FloatArray(n * 2); val tex = FloatArray(n * 2)
        var k = 0
        fun put(ix: Int, iy: Int) {
            val v = vertOffset + (iy * (mw + 1) + ix) * 2
            pos[k] = verts[v]; pos[k + 1] = verts[v + 1]
            tex[k] = ix * b.width / mw.toFloat(); tex[k + 1] = iy * b.height / mh.toFloat()
            k += 2
        }
        for (iy in 0 until mh) for (ix in 0 until mw) {
            put(ix, iy); put(ix + 1, iy); put(ix, iy + 1)
            put(ix + 1, iy); put(ix + 1, iy + 1); put(ix, iy + 1)
        }
        val q = SkPaint().also { it.shader = b.image().makeShader(org.jetbrains.skia.FilterTileMode.CLAMP, org.jetbrains.skia.FilterTileMode.CLAMP, SamplingMode.LINEAR, null); it.alpha = paint?.alpha ?: 255 }
        sk.drawVertices(org.jetbrains.skia.VertexMode.TRIANGLES, pos, null, tex, null, SkBlendMode.MODULATE, q)
    }

    private val counts = 1
    fun save(): Int = sk.save()
    fun restore() { sk.restore() }
    fun restoreToCount(n: Int) { sk.restoreToCount(n) }
    val saveCount: Int get() = sk.saveCount
    fun saveLayer(bounds: RectF?, paint: Paint?): Int = sk.saveLayer(bounds?.sk(), paint?.ready())
    fun saveLayer(l: Float, t: Float, r: Float, b: Float, paint: Paint?): Int = sk.saveLayer(SkRect(l, t, maxOf(l, r), maxOf(t, b)), paint?.ready())
    fun saveLayerAlpha(l: Float, t: Float, r: Float, b: Float, alpha: Int): Int =
        sk.saveLayer(SkRect(l, t, maxOf(l, r), maxOf(t, b)), SkPaint().also { it.alpha = alpha.coerceIn(0, 255) })
    fun saveLayerAlpha(r: RectF, alpha: Int): Int = saveLayerAlpha(r.left, r.top, r.right, r.bottom, alpha)

    fun translate(dx: Float, dy: Float) { sk.translate(dx, dy) }
    fun scale(sx: Float, sy: Float) { sk.scale(sx, sy) }
    fun scale(sx: Float, sy: Float, px: Float, py: Float) { sk.translate(px, py); sk.scale(sx, sy); sk.translate(-px, -py) }
    fun rotate(deg: Float) { sk.rotate(deg) }
    fun rotate(deg: Float, px: Float, py: Float) { sk.rotate(deg, px, py) }
    fun skew(sx: Float, sy: Float) { sk.skew(sx, sy) }
    fun concat(m: Matrix) { sk.concat(m.sk()) }
    fun clipPath(path: Path): Boolean { sk.clipPath(path.sk, ClipMode.INTERSECT, true); return true }
    fun clipRect(l: Float, t: Float, r: Float, b: Float): Boolean { sk.clipRect(SkRect(l, t, maxOf(l, r), maxOf(t, b)), ClipMode.INTERSECT, false); return true }
    fun clipRect(r: RectF): Boolean = clipRect(r.left, r.top, r.right, r.bottom)

    private companion object {
        val LINEAR: SamplingMode = FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE)
        fun sampling(p: Paint?): SamplingMode = if (p == null || p.isFilterBitmap) LINEAR else SamplingMode.DEFAULT
        /** Android accepts a rectangle with its sides swapped; Skia's wrapper does not. */
        fun rect(l: Float, t: Float, r: Float, b: Float) = SkRect(minOf(l, r), minOf(t, b), maxOf(l, r), maxOf(t, b))
    }
}

/** android.graphics.Bitmap: pixels in memory; shown through an image that is remade after drawing into it. */
class Bitmap internal constructor(internal val sk: SkBitmap, val config: Config) {
    enum class Config(internal val type: ColorType) { ARGB_8888(ColorType.N32), ALPHA_8(ColorType.ALPHA_8), RGB_565(ColorType.N32) }

    val width: Int = sk.width
    val height: Int = sk.height
    internal val bounds = SkRect(0f, 0f, width.toFloat(), height.toFloat())
    private var img: Image? = null
    var isRecycled = false
        private set

    internal fun touch() { if (img != null) img = null }
    internal fun image(): Image = img ?: Image.makeFromBitmap(sk).also { img = it }

    fun recycle() { isRecycled = true; img = null }
    fun eraseColor(c: Int) { touch(); sk.erase(c) }

    fun getPixels(out: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) {
        val bytes = sk.readPixels(ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL), w * 4, x, y) ?: return
        for (row in 0 until h) for (col in 0 until w) {
            val i = (row * w + col) * 4
            out[offset + row * stride + col] = (bytes[i].toInt() and 0xFF) or ((bytes[i + 1].toInt() and 0xFF) shl 8) or
                ((bytes[i + 2].toInt() and 0xFF) shl 16) or ((bytes[i + 3].toInt() and 0xFF) shl 24)
        }
    }
    fun getPixel(x: Int, y: Int): Int = sk.getColor(x, y)

    fun setPixels(src: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) {
        // Raw pixels are kept premultiplied, in the bitmap's own byte order.
        val bytes = ByteArray(w * h * 4)
        for (row in 0 until h) for (col in 0 until w) {
            val c = src[offset + row * stride + col]
            val a = c ushr 24
            val i = (row * w + col) * 4
            bytes[i] = (((c and 0xFF) * a + 127) / 255).toByte()
            bytes[i + 1] = ((((c shr 8) and 0xFF) * a + 127) / 255).toByte()
            bytes[i + 2] = ((((c shr 16) and 0xFF) * a + 127) / 255).toByte()
            bytes[i + 3] = a.toByte()
        }
        val part = Image.makeRaster(ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.PREMUL), bytes, w * 4)
        touch()
        SkCanvas(sk).drawImageRect(part, SkRect(0f, 0f, w.toFloat(), h.toFloat()), SkRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()),
            SamplingMode.DEFAULT, SkPaint().also { it.blendMode = SkBlendMode.SRC }, true)
    }

    fun copy(config: Config, mutable: Boolean): Bitmap = createBitmap(width, height, config).also { Canvas(it).drawBitmap(this, 0f, 0f, null) }

    /** Only how solid each pixel is; drawn in the paint's color, as on Android. */
    fun extractAlpha(): Bitmap = copy(Config.ALPHA_8, true)

    companion object {
        fun createBitmap(w: Int, h: Int, config: Config): Bitmap {
            require(w > 0 && h > 0) { "width and height must be > 0" }
            val b = SkBitmap()
            b.allocPixels(ImageInfo(w, h, config.type, ColorAlphaType.PREMUL))
            b.erase(0)
            return Bitmap(b, config)
        }
        fun createBitmap(colors: IntArray, w: Int, h: Int, config: Config): Bitmap = createBitmap(w, h, config).also { it.setPixels(colors, 0, w, 0, 0, w, h) }
        fun createScaledBitmap(src: Bitmap, w: Int, h: Int, filter: Boolean): Bitmap =
            createBitmap(w, h, src.config).also { Canvas(it).drawBitmap(src, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(if (filter) Paint.FILTER_BITMAP_FLAG else 0)) }
    }
}
