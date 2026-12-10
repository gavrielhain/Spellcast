package com.spellcast.duel.recognition

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A simple 2D point used by the recognizer (screen coordinates, y grows downward). */
data class Pt(val x: Float, val y: Float)

/**
 * A named, pre-processed template. [extraRotation] rotates the raw shape before normalization.
 */
class Template(val name: String, rawPoints: List<Pt>, extraRotation: Float = 0f) {
    val points: List<Pt> = DollarRecognizer.normalize(
        if (extraRotation == 0f) rawPoints else DollarRecognizer.rotateBy(DollarRecognizer.resample(rawPoints, DollarRecognizer.NUM_POINTS), extraRotation)
    )
}

data class Match(val name: String, val score: Float)

/**
 * The $1 Unistroke Recognizer (Wobbrock, Wilson & Li, 2007), implemented from scratch.
 *
 * Steps: resample to N equidistant points, scale non-uniformly to a reference square,
 * translate the centroid to the origin, then compare with each template using golden-section
 * search over a small rotation range.
 *
 * Unlike the original $1 this is rotation sensitive (no indicative-angle rotation): with 28
 * spells, shapes such as U, C and the arch are rotations of each other and must stay apart.
 * Shapes that people start at different points (circles, spirals) get several templates.
 */
object DollarRecognizer {
    const val NUM_POINTS = 64
    const val SQUARE_SIZE = 250f
    private val HALF_DIAGONAL = 0.5f * sqrt(2f * SQUARE_SIZE * SQUARE_SIZE)
    private const val ANGLE_RANGE = 22f * DEG
    private const val ANGLE_PRECISION = 2f * DEG
    private val PHI = 0.5f * (-1f + sqrt(5f))

    fun normalize(points: List<Pt>): List<Pt> {
        var pts = resample(points, NUM_POINTS)
        pts = scaleTo(pts, SQUARE_SIZE)
        pts = translateTo(pts, Pt(0f, 0f))
        return pts
    }

    /** Returns all templates ranked by score (best first). */
    fun rank(points: List<Pt>, templates: List<Template>): List<Match> {
        if (points.size < 2) return emptyList()
        val candidate = normalize(points)
        return templates.map { t ->
            val d = distanceAtBestAngle(candidate, t.points, -ANGLE_RANGE, ANGLE_RANGE, ANGLE_PRECISION)
            Match(t.name, 1f - d / HALF_DIAGONAL)
        }.sortedByDescending { it.score }
    }

    fun resample(points: List<Pt>, n: Int): List<Pt> {
        val src = ArrayList(points)
        val interval = pathLength(src) / (n - 1)
        if (interval <= 0f) return List(n) { src.first() }
        var acc = 0f
        val out = ArrayList<Pt>(n)
        out.add(src[0])
        var i = 1
        while (i < src.size) {
            val a = src[i - 1]
            val b = src[i]
            val d = dist(a, b)
            if (acc + d >= interval && d > 0f) {
                val t = (interval - acc) / d
                val q = Pt(a.x + t * (b.x - a.x), a.y + t * (b.y - a.y))
                out.add(q)
                src.add(i, q) // q becomes the next starting point
                acc = 0f
            } else {
                acc += d
            }
            i++
        }
        // Rounding may leave us one short.
        while (out.size < n) out.add(src.last())
        while (out.size > n) out.removeAt(out.size - 1)
        return out
    }

    fun indicativeAngle(points: List<Pt>): Float {
        val c = centroid(points)
        return atan2(c.y - points[0].y, c.x - points[0].x)
    }

    fun rotateBy(points: List<Pt>, radians: Float): List<Pt> {
        val c = centroid(points)
        val cs = cos(radians)
        val sn = sin(radians)
        return points.map { p ->
            Pt(
                (p.x - c.x) * cs - (p.y - c.y) * sn + c.x,
                (p.x - c.x) * sn + (p.y - c.y) * cs + c.y
            )
        }
    }

    fun scaleTo(points: List<Pt>, size: Float): List<Pt> {
        val b = bounds(points)
        val w = max(b[2] - b[0], 1e-3f)
        val h = max(b[3] - b[1], 1e-3f)
        return points.map { Pt(it.x * (size / w), it.y * (size / h)) }
    }

    fun translateTo(points: List<Pt>, to: Pt): List<Pt> {
        val c = centroid(points)
        return points.map { Pt(it.x + to.x - c.x, it.y + to.y - c.y) }
    }

    private fun distanceAtBestAngle(points: List<Pt>, t: List<Pt>, a0: Float, b0: Float, threshold: Float): Float {
        var a = a0
        var b = b0
        var x1 = PHI * a + (1f - PHI) * b
        var f1 = distanceAtAngle(points, t, x1)
        var x2 = (1f - PHI) * a + PHI * b
        var f2 = distanceAtAngle(points, t, x2)
        while (abs(b - a) > threshold) {
            if (f1 < f2) {
                b = x2; x2 = x1; f2 = f1
                x1 = PHI * a + (1f - PHI) * b
                f1 = distanceAtAngle(points, t, x1)
            } else {
                a = x1; x1 = x2; f1 = f2
                x2 = (1f - PHI) * a + PHI * b
                f2 = distanceAtAngle(points, t, x2)
            }
        }
        return min(f1, f2)
    }

    private fun distanceAtAngle(points: List<Pt>, t: List<Pt>, radians: Float): Float =
        pathDistance(rotateBy(points, radians), t)

    private fun pathDistance(a: List<Pt>, b: List<Pt>): Float {
        var d = 0f
        val n = min(a.size, b.size)
        for (i in 0 until n) d += dist(a[i], b[i])
        return d / n
    }

    fun centroid(points: List<Pt>): Pt {
        var x = 0f
        var y = 0f
        for (p in points) { x += p.x; y += p.y }
        return Pt(x / points.size, y / points.size)
    }

    /** [minX, minY, maxX, maxY] */
    fun bounds(points: List<Pt>): FloatArray {
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
        }
        return floatArrayOf(minX, minY, maxX, maxY)
    }

    fun pathLength(points: List<Pt>): Float {
        var d = 0f
        for (i in 1 until points.size) d += dist(points[i - 1], points[i])
        return d
    }

    fun dist(a: Pt, b: Pt): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        return sqrt(dx * dx + dy * dy)
    }
}

private const val DEG = (Math.PI / 180.0).toFloat()
