package com.spellcast.duel.input

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.hypot

enum class HandStatus { IDLE, STARTING, RUNNING, NO_MODEL, FAILED }

/**
 * One hand observation. Coordinates are normalized (0..1) in the upright, mirrored camera
 * image (the same orientation the user sees in the front camera preview).
 */
class HandFrame(
    val present: Boolean,
    val tipX: Float,
    val tipY: Float,
    /** Thumb-to-index distance divided by palm length. Small = pinching. */
    val pinch: Float,
    val imageW: Int,
    val imageH: Int,
    val timeMs: Long,
)

/**
 * Front camera (CameraX) + MediaPipe Hand Landmarker in LIVE_STREAM mode.
 * Results land in [latest]; the game loop polls it every frame on the main thread.
 */
class HandTracker(private val context: Context) {
    private val _status = MutableStateFlow(HandStatus.IDLE)
    val status: StateFlow<HandStatus> = _status

    val latest = AtomicReference<HandFrame?>(null)
    var usingGpu = false
        private set

    private var landmarker: HandLandmarker? = null
    private var executor: ExecutorService? = null
    private var provider: ProcessCameraProvider? = null
    @Volatile private var lastTs = 0L
    @Volatile private var stopped = false
    @Volatile private var frameW = 480
    @Volatile private var frameH = 640

    fun start(owner: LifecycleOwner, previewView: PreviewView) {
        if (executor != null) return
        stopped = false
        if (!modelAvailable(context)) {
            _status.value = HandStatus.NO_MODEL
            return
        }
        _status.value = HandStatus.STARTING
        val exec = Executors.newSingleThreadExecutor()
        executor = exec
        exec.execute {
            val lm = createLandmarker()
            if (lm == null) {
                _status.value = HandStatus.FAILED
                return@execute
            }
            if (stopped) { lm.close(); return@execute }
            landmarker = lm
            ContextCompat.getMainExecutor(context).execute { bindCamera(owner, previewView, exec) }
        }
    }

    private fun createLandmarker(): HandLandmarker? {
        val prefs = context.getSharedPreferences("hand_tracker", Context.MODE_PRIVATE)
        // If a previous GPU initialization crashed the process, never try the GPU again.
        val gpuCrashed = prefs.getBoolean("gpu_init_pending", false)
        if (!gpuCrashed) {
            prefs.edit().putBoolean("gpu_init_pending", true).commit()
            val gpu = build(Delegate.GPU)
            prefs.edit().putBoolean("gpu_init_pending", false).commit()
            if (gpu != null) { usingGpu = true; return gpu }
        }
        usingGpu = false
        return build(Delegate.CPU)
    }

    private fun build(delegate: Delegate): HandLandmarker? = try {
        val base = BaseOptions.builder()
            .setModelAssetPath(MODEL)
            .setDelegate(delegate)
            .build()
        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(1)
            .setMinHandDetectionConfidence(0.5f)
            .setMinHandPresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { result: HandLandmarkerResult, _: MPImage -> onResult(result) }
            .setErrorListener { _ -> }
            .build()
        HandLandmarker.createFromOptions(context, options)
    } catch (_: Throwable) {
        null
    }

    private fun bindCamera(owner: LifecycleOwner, previewView: PreviewView, exec: ExecutorService) {
        if (stopped) return
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (stopped) return@addListener
            try {
                val cp = future.get()
                provider = cp
                val selector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(
                        ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                    )
                    .build()
                val preview = Preview.Builder().setResolutionSelector(selector).build()
                preview.setSurfaceProvider(previewView.surfaceProvider)
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(selector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                analysis.setAnalyzer(exec) { proxy -> analyze(proxy) }
                cp.unbindAll()
                cp.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                _status.value = HandStatus.RUNNING
            } catch (_: Throwable) {
                _status.value = HandStatus.FAILED
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun analyze(proxy: ImageProxy) {
        try {
            val lm = landmarker
            if (lm == null || stopped) return
            val raw = proxy.toBitmap()
            val rotation = proxy.imageInfo.rotationDegrees
            // Rotate upright and mirror, so the image matches the front camera preview.
            val m = Matrix()
            m.postRotate(rotation.toFloat())
            m.postScale(-1f, 1f)
            val upright = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            frameW = upright.width
            frameH = upright.height
            var ts = SystemClock.uptimeMillis()
            if (ts <= lastTs) ts = lastTs + 1
            lastTs = ts
            lm.detectAsync(BitmapImageBuilder(upright).build(), ts)
        } catch (_: Throwable) {
        } finally {
            proxy.close()
        }
    }

    private fun onResult(result: HandLandmarkerResult) {
        val hands = result.landmarks()
        if (hands.isEmpty() || hands[0].size < 21) {
            latest.set(HandFrame(false, 0f, 0f, 1f, frameW, frameH, result.timestampMs()))
            return
        }
        val lm = hands[0]
        val tip = lm[8]
        val thumb = lm[4]
        val wrist = lm[0]
        val mcp = lm[9]
        // Use pixel space so the ratio is independent of the image aspect ratio.
        val palm = hypot((wrist.x() - mcp.x()) * frameW, (wrist.y() - mcp.y()) * frameH).coerceAtLeast(1f)
        val pinch = hypot((thumb.x() - tip.x()) * frameW, (thumb.y() - tip.y()) * frameH) / palm
        latest.set(HandFrame(true, tip.x(), tip.y(), pinch, frameW, frameH, result.timestampMs()))
    }

    fun stop() {
        stopped = true
        try { provider?.unbindAll() } catch (_: Throwable) {}
        provider = null
        val exec = executor
        executor = null
        val lm = landmarker
        landmarker = null
        if (exec != null) {
            // Close the landmarker on its own thread so no detectAsync call can race with it.
            exec.execute { try { lm?.close() } catch (_: Throwable) {} }
            exec.shutdown()
        } else {
            try { lm?.close() } catch (_: Throwable) {}
        }
        latest.set(null)
        _status.value = HandStatus.IDLE
    }

    companion object {
        const val MODEL = "hand_landmarker.task"

        fun modelAvailable(context: Context): Boolean = try {
            context.assets.open(MODEL).use { it.read() >= 0 }
        } catch (_: Throwable) {
            false
        }
    }
}

/**
 * Turns hand frames into pen strokes: maps camera coordinates to the screen (FILL_CENTER crop),
 * smooths the fingertip with One Euro filters and detects pinches with hysteresis.
 */
class HandPen(private val input: CastInput) {
    private val fx = OneEuroFilter()
    private val fy = OneEuroFilter()
    private var pinched = false
    private var releaseFrames = 0
    private var lastTime = -1L
    var lastSeenMs = 0L
        private set

    /** True when a hand was seen in the last 0.6 s. */
    val handRecentlyVisible: Boolean
        get() = SystemClock.uptimeMillis() - lastSeenMs < 600

    fun update(frame: HandFrame?, viewW: Int, viewH: Int) {
        if (frame == null || frame.timeMs == lastTime) return
        lastTime = frame.timeMs
        if (!frame.present) {
            input.handVisible = false
            if (pinched) { pinched = false; input.end() }
            fx.reset(); fy.reset()
            return
        }
        lastSeenMs = SystemClock.uptimeMillis()
        // FILL_CENTER: scale the image to cover the view, crop the overflow equally.
        val scale = maxOf(viewW.toFloat() / frame.imageW, viewH.toFloat() / frame.imageH)
        val offX = (frame.imageW * scale - viewW) / 2f
        val offY = (frame.imageH * scale - viewH) / 2f
        val sx = frame.tipX * frame.imageW * scale - offX
        val sy = frame.tipY * frame.imageH * scale - offY
        val t = frame.timeMs / 1000.0
        val x = fx.filter(sx, t)
        val y = fy.filter(sy, t)
        input.handVisible = true
        input.handX = x
        input.handY = y

        if (!pinched) {
            if (frame.pinch < PINCH_DOWN) {
                pinched = true
                releaseFrames = 0
                input.handPinching = true
                input.begin(x, y, InputSource.AIR)
            }
        } else {
            if (frame.pinch > PINCH_UP) {
                releaseFrames++
                if (releaseFrames >= 2) {
                    pinched = false
                    input.handPinching = false
                    input.end()
                    return
                }
            } else {
                releaseFrames = 0
            }
            input.move(x, y)
        }
    }

    fun reset() {
        if (pinched) input.cancel()
        pinched = false
        input.handPinching = false
        input.handVisible = false
        fx.reset(); fy.reset()
    }

    companion object {
        const val PINCH_DOWN = 0.28f
        const val PINCH_UP = 0.42f
    }
}
