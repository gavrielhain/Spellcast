package com.spellcast.duel.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.spellcast.duel.data.InputMode
import com.spellcast.duel.game.CastingSetup
import com.spellcast.duel.input.HandStatus
import com.spellcast.duel.input.HandTracker

fun hasPermission(context: Context, p: String) =
    ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

/** A runtime permission with its Hebrew explanation. */
data class PermissionInfo(val permission: String?, val title: String, val reason: String)

/** Every permission Nearby Connections needs on this Android version (null = granted at install). */
fun nearbyPermissions(): List<PermissionInfo> {
    val list = ArrayList<PermissionInfo>()
    if (Build.VERSION.SDK_INT >= 31) {
        list += PermissionInfo(Manifest.permission.BLUETOOTH_SCAN, "בלוטות' – חיפוש", "כדי למצוא קוסמים שנמצאים לידך.")
        list += PermissionInfo(Manifest.permission.BLUETOOTH_ADVERTISE, "בלוטות' – פרסום", "כדי שקוסמים אחרים יוכלו למצוא את הזירה שפתחת.")
        list += PermissionInfo(Manifest.permission.BLUETOOTH_CONNECT, "בלוטות' – חיבור", "כדי להתחבר לטלפון של היריב שלך.")
    }
    if (Build.VERSION.SDK_INT >= 33) {
        list += PermissionInfo(Manifest.permission.NEARBY_WIFI_DEVICES, "מכשירי Wi‑Fi בקרבת מקום", "כדי ליצור חיבור Wi‑Fi ישיר ומהיר בין שני הטלפונים – בלי אינטרנט.")
    } else {
        list += PermissionInfo(Manifest.permission.ACCESS_FINE_LOCATION, "מיקום", "בגרסה הזו של אנדרואיד, חיפוש מכשירים קרובים דורש הרשאת מיקום. המשחק לא משתמש במיקום שלך ולא שומר אותו.")
    }
    list += PermissionInfo(null, "מצב Wi‑Fi (אוטומטי)", "כדי לבדוק ולהפעיל את ה־Wi‑Fi לחיבור הישיר. ההרשאה ניתנת אוטומטית בהתקנה.")
    return list
}

fun missingNearby(context: Context): List<String> =
    nearbyPermissions().mapNotNull { it.permission }.filter { !hasPermission(context, it) }

/**
 * Gate for Nearby permissions: explains every permission in Hebrew before asking, and shows a
 * friendly screen with a link to app settings when they were denied.
 */
@Composable
fun NearbyPermissionGate(onBack: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var recheck by remember { mutableIntStateOf(0) }
    var denied by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { recheck++ }
    val missing = remember(recheck) { missingNearby(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        denied = result.values.any { !it }
        recheck++
    }
    if (missing.isEmpty()) {
        content()
        return
    }
    FullScreenBox {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader(if (denied) "צריך את ההרשאות" else "לפני שמתחילים", onBack)
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (denied) "בלי ההרשאות האלה הטלפונים לא יכולים למצוא זה את זה. אפשר לאשר אותן בהגדרות האפליקציה."
                    else "כדי להילחם בחבר בלי אינטרנט, שני הטלפונים מתחברים ישירות דרך בלוטות' ו־Wi‑Fi. אנדרואיד יבקש ממך לאשר:",
                    color = Palette.text, fontSize = 16.sp,
                )
                for (p in nearbyPermissions()) {
                    val ok = p.permission == null || hasPermission(context, p.permission)
                    Panel(Modifier.fillMaxWidth(), border = if (ok) Palette.green else Palette.violet) {
                        Text((if (ok) "✓ " else "• ") + p.title, color = if (ok) Palette.green else Palette.cyan, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(p.reason, color = Palette.dim, fontSize = 14.sp)
                    }
                }
                VerticalSpace(8.dp)
                if (denied) {
                    MagicButton("פתח את הגדרות האפליקציה", color = Palette.gold) { openAppSettings(context) }
                    MagicButton("נסה שוב", color = Palette.violet) { launcher.launch(missing.toTypedArray()) }
                } else {
                    MagicButton("אשר הרשאות", color = Palette.cyan) { launcher.launch(missing.toTypedArray()) }
                }
                VerticalSpace(24.dp)
            }
        }
    }
}

/** Session memory so we don't nag about the camera every duel. */
object CameraChoice {
    var declinedThisSession = false
}

/**
 * Hosts the front camera preview (darkened by the scene) and the hand tracker, handling the
 * camera permission with Hebrew explanations. Sets [CastingSetup.airActive] when tracking runs.
 */
@Composable
fun CastingCamera(casting: CastingSetup) {
    val context = LocalContext.current
    val tracker = casting.hand
    val wantAir = casting.mode != InputMode.TOUCH && tracker != null && HandTracker.modelAvailable(context)
    var recheck by remember { mutableIntStateOf(0) }
    var showExplain by remember { mutableStateOf(false) }
    var showDenied by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { recheck++ }
    val granted = remember(recheck) { hasPermission(context, Manifest.permission.CAMERA) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        recheck++
        if (!ok) showDenied = true
    }
    LaunchedEffect(wantAir, granted) {
        if (wantAir && !granted && !CameraChoice.declinedThisSession) showExplain = true
        if (granted) { showExplain = false; showDenied = false }
    }

    if (wantAir && granted && tracker != null) {
        val owner = LocalLifecycleOwner.current
        val previewView = remember {
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        DisposableEffect(tracker) {
            tracker.start(owner, previewView)
            onDispose {
                tracker.stop()
                casting.airActive = false
            }
        }
        val status by tracker.status.collectAsState()
        LaunchedEffect(status) { casting.airActive = status == HandStatus.RUNNING }
    } else {
        casting.airActive = false
    }

    if (showExplain) {
        PermissionDialog(
            title = "הטלת לחשים באוויר",
            body = "Spellcast משתמש במצלמה הקדמית כדי לזהות את כף היד שלך ולצייר סמלים קסומים באוויר.\n\nהתמונה מעובדת רק בתוך הטלפון – היא לא נשמרת ולא נשלחת לשום מקום.",
            primary = "אפשר מצלמה",
            onPrimary = { showExplain = false; launcher.launch(Manifest.permission.CAMERA) },
            secondary = "שחק עם מגע",
            onSecondary = { showExplain = false; CameraChoice.declinedThisSession = true },
        )
    }
    if (showDenied) {
        PermissionDialog(
            title = "המצלמה חסומה",
            body = "בלי הרשאת מצלמה אי אפשר להטיל לחשים באוויר – אבל אפשר לצייר על המסך באצבע.\n\nכדי להפעיל את ההטלה באוויר: הגדרות ← הרשאות ← מצלמה ← אפשר.",
            primary = "פתח הגדרות",
            onPrimary = { showDenied = false; openAppSettings(context) },
            secondary = "המשך עם מגע",
            onSecondary = { showDenied = false; CameraChoice.declinedThisSession = true },
        )
    }
}

@Composable
fun PermissionDialog(title: String, body: String, primary: String, onPrimary: () -> Unit, secondary: String, onSecondary: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xCC05020C)), contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth(), border = Palette.cyan) {
            Text(title, style = glowStyle(Palette.cyan, 24), modifier = Modifier.fillMaxWidth())
            VerticalSpace(12.dp)
            Text(body, color = Palette.text, fontSize = 16.sp)
            VerticalSpace(20.dp)
            MagicButton(primary, color = Palette.cyan, height = 56.dp, onClick = onPrimary)
            VerticalSpace(10.dp)
            MagicButton(secondary, color = Palette.violet, height = 50.dp, onClick = onSecondary)
        }
    }
}
