package android.graphics

import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.PathDirection
import org.jetbrains.skia.PathOp
import kotlin.math.cos
import kotlin.math.sin
import org.jetbrains.skia.Path as SkPath
import org.jetbrains.skia.Rect as SkRect

class RectF(var left: Float = 0f, var top: Float = 0f, var right: Float = 0f, var bottom: Float = 0f) {
    constructor(r: RectF) : this(r.left, r.top, r.right, r.bottom)

    fun set(l: Float, t: Float, r: Float, b: Float) { left = l; top = t; right = r; bottom = b }
    fun set(o: RectF) = set(o.left, o.top, o.right, o.bottom)
    fun setEmpty() = set(0f, 0f, 0f, 0f)
    fun width() = right - left
    fun height() = bottom - top
    fun centerX() = (left + right) * 0.5f
    fun centerY() = (top + bottom) * 0.5f
    fun isEmpty() = left >= right || top >= bottom
    val isEmpty: Boolean get() = isEmpty()
    fun offset(dx: Float, dy: Float) { left += dx; right += dx; top += dy; bottom += dy }
    fun inset(dx: Float, dy: Float) { left += dx; right -= dx; top += dy; bottom -= dy }
    fun contains(x: Float, y: Float) = left < right && top < bottom && x >= left && x < right && y >= top && y < bottom
    internal fun sk() = SkRect(left, top, right, bottom)
}

class Rect(var left: Int = 0, var top: Int = 0, var right: Int = 0, var bottom: Int = 0) {
    fun set(l: Int, t: Int, r: Int, b: Int) { left = l; top = t; right = r; bottom = b }
    fun width() = right - left
    fun height() = bottom - top
    internal fun sk() = SkRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
}

/** A 2D transform, row major as on Android. */
class Matrix {
    private var m = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

    internal fun sk() = Matrix33(*m)
    fun reset() { m = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f) }
    fun set(o: Matrix) { m = o.m.copyOf() }
    fun setScale(sx: Float, sy: Float) { m = scale(sx, sy) }
    fun setTranslate(dx: Float, dy: Float) { m = translate(dx, dy) }
    fun setRotate(deg: Float) { m = rotate(deg) }
    fun setRotate(deg: Float, px: Float, py: Float) { m = mul(translate(px, py), mul(rotate(deg), translate(-px, -py))) }
    fun postScale(sx: Float, sy: Float): Boolean { m = mul(scale(sx, sy), m); return true }
    fun postTranslate(dx: Float, dy: Float): Boolean { m = mul(translate(dx, dy), m); return true }
    fun postRotate(deg: Float): Boolean { m = mul(rotate(deg), m); return true }
    fun postRotate(deg: Float, px: Float, py: Float): Boolean { m = mul(mul(translate(px, py), mul(rotate(deg), translate(-px, -py))), m); return true }
    fun preScale(sx: Float, sy: Float): Boolean { m = mul(m, scale(sx, sy)); return true }
    fun preTranslate(dx: Float, dy: Float): Boolean { m = mul(m, translate(dx, dy)); return true }
    fun preRotate(deg: Float): Boolean { m = mul(m, rotate(deg)); return true }
    fun mapPoints(p: FloatArray) {
        for (i in 0 until p.size - 1 step 2) {
            val x = p[i]; val y = p[i + 1]
            p[i] = m[0] * x + m[1] * y + m[2]; p[i + 1] = m[3] * x + m[4] * y + m[5]
        }
    }

    private companion object {
        fun scale(sx: Float, sy: Float) = floatArrayOf(sx, 0f, 0f, 0f, sy, 0f, 0f, 0f, 1f)
        fun translate(dx: Float, dy: Float) = floatArrayOf(1f, 0f, dx, 0f, 1f, dy, 0f, 0f, 1f)
        fun rotate(deg: Float): FloatArray {
            val a = deg * kotlin.math.PI.toFloat() / 180f
            return floatArrayOf(cos(a), -sin(a), 0f, sin(a), cos(a), 0f, 0f, 0f, 1f)
        }
        fun mul(a: FloatArray, b: FloatArray) = FloatArray(9) { i ->
            val r = i / 3 * 3; val c = i % 3
            a[r] * b[c] + a[r + 1] * b[c + 3] + a[r + 2] * b[c + 6]
        }
    }
}

class Path() {
    constructor(o: Path) : this() { set(o) }

    enum class Direction(internal val sk: PathDirection) { CW(PathDirection.CLOCKWISE), CCW(PathDirection.COUNTER_CLOCKWISE) }
    enum class Op(internal val sk: PathOp) { DIFFERENCE(PathOp.DIFFERENCE), INTERSECT(PathOp.INTERSECT), UNION(PathOp.UNION), XOR(PathOp.XOR) }
    enum class FillType { WINDING, EVEN_ODD }

    internal var sk = SkPath()

    var fillType: FillType = FillType.WINDING
        set(v) { field = v; sk.fillMode = if (v == FillType.WINDING) org.jetbrains.skia.PathFillMode.WINDING else org.jetbrains.skia.PathFillMode.EVEN_ODD }

    val isEmpty: Boolean get() = sk.isEmpty
    fun set(o: Path) { sk.rewind(); sk.addPath(o.sk) }
    fun reset() { sk.reset() }
    fun rewind() { sk.rewind() }
    fun moveTo(x: Float, y: Float) { sk.moveTo(x, y) }
    fun lineTo(x: Float, y: Float) { sk.lineTo(x, y) }
    fun rMoveTo(x: Float, y: Float) { sk.rMoveTo(x, y) }
    fun rLineTo(x: Float, y: Float) { sk.rLineTo(x, y) }
    fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float) { sk.quadTo(x1, y1, x2, y2) }
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) { sk.cubicTo(x1, y1, x2, y2, x3, y3) }
    fun arcTo(r: RectF, start: Float, sweep: Float) = arcTo(r, start, sweep, false)
    fun arcTo(r: RectF, start: Float, sweep: Float, forceMove: Boolean) { sk.arcTo(r.sk(), start, sweep, forceMove) }
    fun close() { sk.closePath() }
    fun addCircle(x: Float, y: Float, r: Float, dir: Direction) { sk.addCircle(x, y, r, dir.sk) }
    fun addOval(r: RectF, dir: Direction) { sk.addOval(r.sk(), dir.sk) }
    fun addOval(l: Float, t: Float, r: Float, b: Float, dir: Direction) { sk.addOval(SkRect(l, t, r, b), dir.sk) }
    fun addRect(l: Float, t: Float, r: Float, b: Float, dir: Direction) { sk.addRect(SkRect(l, t, r, b), dir.sk) }
    fun addRect(r: RectF, dir: Direction) { sk.addRect(r.sk(), dir.sk) }
    fun addArc(r: RectF, start: Float, sweep: Float) { sk.addArc(r.sk(), start, sweep) }
    fun addRoundRect(r: RectF, rx: Float, ry: Float, dir: Direction) { sk.addRRect(org.jetbrains.skia.RRect.makeLTRB(r.left, r.top, r.right, r.bottom, rx, ry), dir.sk) }
    fun addRoundRect(l: Float, t: Float, r: Float, b: Float, rx: Float, ry: Float, dir: Direction) { sk.addRRect(org.jetbrains.skia.RRect.makeLTRB(l, t, r, b, rx, ry), dir.sk) }
    fun addPath(o: Path) { sk.addPath(o.sk) }
    fun offset(dx: Float, dy: Float) { sk.offset(dx, dy) }
    fun transform(m: Matrix) { sk.transform(m.sk()) }
    fun op(o: Path, op: Op): Boolean { sk = SkPath.makeCombining(sk, o.sk, op.sk) ?: return false; return true }
    fun computeBounds(out: RectF, exact: Boolean) { val b = sk.bounds; out.set(b.left, b.top, b.right, b.bottom) }
}
