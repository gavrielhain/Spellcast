package com.spellcast.duel.ui

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.WriterException
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.spellcast.duel.R
import com.spellcast.duel.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors

/** Moving gift codes around on a phone: QR codes, the clipboard and Android's share sheet. */
internal object CodeTools {
    /** [text] as a QR code, or null when it is too long for one. */
    fun qr(text: String): QrGrid? = try {
        val m = Encoder.encode(text, ErrorCorrectionLevel.L, mapOf(EncodeHintType.CHARACTER_SET to "ISO-8859-1")).matrix
        QrGrid(m.width, BooleanArray(m.width * m.height) { m.get(it % m.width, it / m.width).toInt() == 1 })
    } catch (e: WriterException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    fun paste(context: Context, done: (String?) -> Unit) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        done(cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString())
    }

    /** Opens WhatsApp with [text] ready to send; without WhatsApp its page opens in the browser. */
    fun whatsApp(context: Context, text: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/?text=" + android.net.Uri.encode(text))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: android.content.ActivityNotFoundException) {
        false
    }

    fun shareText(context: Context, text: String): Boolean =
        share(context, Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text))

    /** Sends the QR as a picture with [caption] beside it. Slow (writes a file): off the main thread. */
    fun shareQr(context: Context, grid: QrGrid, caption: String): Boolean = try {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "spellcast-gift.png")
        file.outputStream().use { picture(grid).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, caption)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri(null, uri)
        share(context, send)
    } catch (e: java.io.IOException) {
        false
    }

    private fun share(context: Context, send: Intent): Boolean = try {
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: android.content.ActivityNotFoundException) {
        false
    }

    /** The QR on a white card: whole pixels for every square, so it stays sharp. */
    internal fun picture(grid: QrGrid): Bitmap {
        val margin = 4
        val dot = (1200 / (grid.size + 2 * margin)).coerceAtLeast(4)
        val w = dot * (grid.size + 2 * margin)
        val b = Bitmap.createBitmap(w, w + 110, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(AndroidColor.WHITE)
        val p = Paint().apply { color = AndroidColor.BLACK }
        for (i in grid.on.indices) if (grid.on[i]) {
            val x = (margin + i % grid.size) * dot.toFloat(); val y = (margin + i / grid.size) * dot.toFloat()
            c.drawRect(x, y, x + dot, y + dot, p)
        }
        p.apply { isAntiAlias = true; color = 0xFF5B2AA8.toInt(); textSize = 72f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
        c.drawText("Spellcast 🎁", w / 2f, w + 50f, p)
        return b
    }

    private val hints = mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.CHARACTER_SET to "ISO-8859-1")

    /** The text of a QR code somewhere in the picture. */
    internal fun read(s: LuminanceSource): String? {
        for (binary in listOf(HybridBinarizer(s), GlobalHistogramBinarizer(s))) {
            try { return QRCodeReader().decode(BinaryBitmap(binary), hints).text } catch (_: ReaderException) { }
        }
        return null
    }

    internal fun read(b: Bitmap): String? {
        // See-through parts count as white.
        val flat = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888).also { Canvas(it).apply { drawColor(AndroidColor.WHITE); drawBitmap(b, 0f, 0f, null) } }
        val px = IntArray(flat.width * flat.height)
        flat.getPixels(px, 0, flat.width, 0, 0, flat.width, flat.height)
        return read(RGBLuminanceSource(flat.width, flat.height, px))
    }

    internal fun readPicture(context: Context, uri: Uri): String? {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, size) }
        if (size.outWidth <= 0) return null
        // Big photos: a smaller copy is faster; a dense code may need the bigger one.
        for (most in listOf(1600, 3200)) {
            var part = 1
            while (maxOf(size.outWidth, size.outHeight) / part > most) part *= 2
            val b = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = part }) } ?: return null
            read(b)?.let { return it }
            if (part == 1) return null
        }
        return null
    }

    /** One frame of the camera (its brightness only). */
    internal fun readFrame(f: ImageProxy): String? {
        val y = f.planes[0]
        val row = y.rowStride
        val data = ByteArray(y.buffer.remaining()).also { y.buffer.get(it) }
        // The last row may be shorter than the others.
        val rows = minOf(f.height, (data.size + row - f.width) / row)
        return read(PlanarYUVLuminanceSource(data, row, rows, 0, 0, f.width, rows, false))
    }
}

/** Opens Android's file picker for a picture and reads the QR in it (null = there is none). */
@Composable
internal fun rememberQrPicture(onText: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val got = rememberUpdatedState(onText)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.Default) {
                try { CodeTools.readPicture(context, uri) } catch (e: java.io.IOException) { null } catch (e: SecurityException) { null } catch (e: OutOfMemoryError) { null }
            }
            got.value(text)
        }
    }
    return remember(pick) { { runCatching { pick.launch("image/*") }.onFailure { got.value(null) } } }
}

/** The camera on the whole screen, until it sees a QR code. It asks for the permission first. */
@Composable
internal fun QrCamera(onPicture: () -> Unit, onClose: () -> Unit, onText: (String) -> Unit) {
    val context = LocalContext.current
    var checks by remember { mutableIntStateOf(0) }
    var denied by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { checks++ }
    val granted = remember(checks) { hasPermission(context, Manifest.permission.CAMERA) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> checks++; denied = !ok }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BackHandler { onClose() }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (granted && !failed) {
                LiveQr({ failed = true }, onText)
                // Where to hold the code.
                Box(Modifier.align(Alignment.Center).size(270.dp).border(3.dp, Palette.gold, RoundedCornerShape(26.dp)))
            }
            Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.fillMaxWidth().padding(top = 24.dp).background(Color(0x99000000), RoundedCornerShape(14.dp)).padding(10.dp)) {
                    Text(
                        tr(if (failed || (denied && !granted)) R.string.gift_camera_none else R.string.gift_point_qr),
                        color = Palette.text, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    Text(tr(R.string.gift_camera_why), color = Palette.dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (denied && !granted) MagicButton(tr(R.string.permissions_open_settings), color = Palette.gold, height = 50.dp) { openAppSettings(context) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MagicButton(tr(R.string.gift_from_picture), Modifier.weight(1f), color = Palette.cyan, height = 50.dp) { onPicture() }
                        MagicButton(tr(R.string.gift_close), Modifier.weight(1f), color = Palette.violet, height = 50.dp) { onClose() }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveQr(onFail: () -> Unit, onText: (String) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val got = rememberUpdatedState(onText)
    val fail = rememberUpdatedState(onFail)
    val view = remember { PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; scaleType = PreviewView.ScaleType.FILL_CENTER } }
    AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
    DisposableEffect(Unit) {
        val main = ContextCompat.getMainExecutor(context)
        val work = Executors.newSingleThreadExecutor()
        var over = false // main thread only
        var uses: Pair<ProcessCameraProvider, Array<androidx.camera.core.UseCase>>? = null
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (over) return@addListener
            try {
                val cameras = future.get()
                val preview = Preview.Builder().build().apply { surfaceProvider = view.surfaceProvider }
                // A long code has small squares: more pixels than the default.
                val sharp = ResolutionSelector.Builder().setResolutionStrategy(ResolutionStrategy(Size(1600, 1200), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)).build()
                val frames = ImageAnalysis.Builder().setResolutionSelector(sharp).setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                frames.setAnalyzer(work) { f ->
                    val text = f.use { runCatching { CodeTools.readFrame(it) }.getOrNull() }
                    if (text != null) main.execute { if (!over) { over = true; got.value(text) } }
                }
                val back = if (cameras.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                cameras.bindToLifecycle(owner, back, preview, frames)
                uses = cameras to arrayOf(preview, frames)
            } catch (e: Exception) {
                fail.value()
            }
        }, main)
        onDispose {
            over = true
            uses?.let { (c, u) -> c.unbind(*u) }
            work.shutdown()
        }
    }
}
