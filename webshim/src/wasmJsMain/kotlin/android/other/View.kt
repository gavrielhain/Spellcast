package android.view

/** A touch, a pen or the mouse, in the form the game's casting code reads. */
class MotionEvent(
    val actionMasked: Int, val actionIndex: Int, val eventTime: Long,
    private val ids: IntArray, private val xs: FloatArray, private val ys: FloatArray,
) {
    val action: Int get() = actionMasked
    val pointerCount: Int get() = ids.size
    val historySize: Int get() = 0
    fun getHistoricalX(p: Int, h: Int) = xs[p]
    fun getHistoricalY(p: Int, h: Int) = ys[p]
    fun getHistoricalEventTime(h: Int) = eventTime
    fun getPointerId(i: Int) = ids[i]
    fun findPointerIndex(id: Int) = ids.indexOf(id)
    fun getX(i: Int) = xs[i]
    fun getY(i: Int) = ys[i]
    val x: Float get() = xs[0]
    val y: Float get() = ys[0]

    companion object {
        const val ACTION_DOWN = 0; const val ACTION_UP = 1; const val ACTION_MOVE = 2; const val ACTION_CANCEL = 3
        const val ACTION_POINTER_DOWN = 5; const val ACTION_POINTER_UP = 6
    }
}
