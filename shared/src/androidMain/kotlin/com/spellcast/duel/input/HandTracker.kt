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

    /** How many hands the landmarker tracks: 2, or 1 after a performance fallback. */
    @Volatile var maxHands = 2
        private set
    private val _downgraded = MutableStateFlow(false)
    /** True once two-hand tracking was turned off because the device was too slow. */
    val downgraded: StateFlow<Boolean> = _downgraded
    /** Game frame rate reported by the scene, used for the performance fallback. */
    @Volatile var renderFps = 60f
    /** Detection results per second (debug display). */
    @Volatile var detectionFps = 0f
        private set
    private var windowStart = 0L
    private var windowCount = 0
    private var slowWindows = 0
    private var firstResultAt = 0L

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
            val gpu = build(Delegate.GPU, maxHands)
            prefs.edit().putBoolean("gpu_init_pending", false).commit()
            if (gpu != null) { usingGpu = true; return gpu }
        }
        usingGpu = false
        return build(Delegate.CPU, maxHands)
    }

    private fun build(delegate: Delegate, hands: Int): HandLandmarker? = try {
        val base = BaseOptions.builder()
            .setModelAssetPath(MODEL)
            .setDelegate(delegate)
            .build()
        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(hands)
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
        val all = result.landmarks()
        val labels = result.handedness()
        val out = ArrayList<HandObs>(2)
        for ((i, lm) in all.withIndex()) {
            if (lm.size < 21) continue
            val tip = lm[8]
            val thumb = lm[4]
            val wrist = lm[0]
            val mcp = lm[9]
            // Use pixel space so the ratio is independent of the image aspect ratio.
            val palm = hypot((wrist.x() - mcp.x()) * frameW, (wrist.y() - mcp.y()) * frameH).coerceAtLeast(1f)
            val pinch = hypot((thumb.x() - tip.x()) * frameW, (thumb.y() - tip.y()) * frameH) / palm
            val label = labels.getOrNull(i)?.firstOrNull()?.categoryName() ?: ""
            out.add(HandObs(tip.x(), tip.y(), pinch, isUserLeft(label, wrist.x())))
        }
        // Two hands with the same label: trust their positions instead (mirrored view: the
        // user's left hand is on the left side of the image).
        if (out.size == 2 && out[0].left == out[1].left) {
            val firstIsLeft = out[0].tipX < out[1].tipX
            out[0] = HandObs(out[0].tipX, out[0].tipY, out[0].pinch, firstIsLeft)
            out[1] = HandObs(out[1].tipX, out[1].tipY, out[1].pinch, !firstIsLeft)
        }
        latest.set(HandFrame(out, frameW, frameH, result.timestampMs()))
        trackPerformance()
    }

    /**
     * MediaPipe labels handedness assuming a mirrored (selfie) image. We mirror the front camera
     * frames ourselves before detection, so its label already names the user's real hand. If a
     * label is missing, fall back to the side of the image the wrist is on.
     */
    private fun isUserLeft(label: String, wristX: Float): Boolean = when {
        label.equals("Left", ignoreCase = true) -> LABELS_MATCH_USER
        label.equals("Right", ignoreCase = true) -> !LABELS_MATCH_USER
        else -> wristX < 0.5f
    }

    /**
     * Two-hand tracking costs about twice the inference time. If detection or the game frame
     * rate stays too low for a few seconds, rebuild the landmarker for one hand.
     */
    private fun trackPerformance() {
        val now = SystemClock.uptimeMillis()
        if (firstResultAt == 0L) { firstResultAt = now; windowStart = now }
        windowCount++
        val span = now - windowStart
        if (span < 1000) return
        detectionFps = windowCount * 1000f / span
        windowStart = now
        windowCount = 0
        if (maxHands < 2 || now - firstResultAt < 4000) return
        val slow = detectionFps < MIN_DETECTION_FPS || renderFps < MIN_RENDER_FPS
        slowWindows = if (slow) slowWindows + 1 else 0
        if (slowWindows >= 3) downgradeToOneHand()
    }

    private fun downgradeToOneHand() {
        val exec = executor ?: return
        maxHands = 1
        _downgraded.value = true
        exec.execute {
            if (stopped) return@execute
            val one = build(if (usingGpu) Delegate.GPU else Delegate.CPU, 1) ?: return@execute
            val old = landmarker
            landmarker = one
            try { old?.close() } catch (_: Throwable) {}
        }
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
        /** See [isUserLeft]: true because frames are mirrored before detection. */
        const val LABELS_MATCH_USER = true
        const val MIN_DETECTION_FPS = 12f
        const val MIN_RENDER_FPS = 28f

        fun modelAvailable(context: Context): Boolean = try {
            context.assets.open(MODEL).use { it.read() >= 0 }
        } catch (_: Throwable) {
            false
        }
    }
}
