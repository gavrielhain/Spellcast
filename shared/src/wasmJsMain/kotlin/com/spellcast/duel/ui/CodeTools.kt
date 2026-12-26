package com.spellcast.duel.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.spellcast.duel.R
import com.spellcast.duel.tr

/** The squares as "0110…", or "" when the text doesn't fit. */
private fun jsSquares(qr: JsAny, text: String): String = js(
    """{
    try { qr.addData(text, 'Byte'); qr.make(); } catch (e) { return ''; }
    var n = qr.getModuleCount(), s = '';
    for (var y = 0; y < n; y++) for (var x = 0; x < n; x++) s += qr.isDark(y, x) ? '1' : '0';
    return s;
    }"""
)
private fun jsPaste(done: (String?) -> Unit): Unit = js(
    "{ if (navigator.clipboard && navigator.clipboard.readText) navigator.clipboard.readText().then(done).catch(function () { done(null); }); else done(null); }"
)
private fun jsShareText(text: String): Boolean = js(
    "{ if (!navigator.share) return false; navigator.share({ text: text }).catch(function () {}); return true; }"
)
private fun jsWhatsApp(text: String): Boolean = js("{ return !!window.open('https://wa.me/?text=' + encodeURIComponent(text), '_blank'); }")

/** Draws the code on a white card and shares the picture; where that isn't possible it is downloaded. */
private fun jsShareQr(size: Int, squares: String, caption: String): Unit = js(
    """{
    var margin = 4, dot = Math.max(4, Math.floor(1200 / (size + 2 * margin))), w = dot * (size + 2 * margin);
    var c = document.createElement('canvas'); c.width = w; c.height = w + 110;
    var g = c.getContext('2d');
    g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height); g.fillStyle = '#000';
    for (var i = 0; i < squares.length; i++) if (squares[i] === '1') g.fillRect((margin + i % size) * dot, (margin + Math.floor(i / size)) * dot, dot, dot);
    g.fillStyle = '#5B2AA8'; g.font = 'bold 72px sans-serif'; g.textAlign = 'center'; g.fillText('Spellcast 🎁', w / 2, w + 50);
    c.toBlob(function (b) {
        var f = new File([b], 'spellcast-gift.png', { type: 'image/png' });
        if (navigator.canShare && navigator.canShare({ files: [f] })) { navigator.share({ files: [f], text: caption }).catch(function () {}); return; }
        var a = document.createElement('a'); a.href = URL.createObjectURL(b); a.download = f.name;
        document.body.appendChild(a); a.click(); a.remove();
        setTimeout(function () { URL.revokeObjectURL(a.href); }, 10000);
    }, 'image/png');
    }"""
)
private fun jsText(found: JsAny?): String? = js("(found && found.data) ? found.data : null")

/** Lets the visitor choose a picture and hands over its pixels, larger if the first look finds nothing. */
private fun jsPicture(read: (JsAny, Int, Int) -> String?, done: (String?) -> Unit): Unit = js(
    """{
    var i = document.createElement('input');
    i.type = 'file'; i.accept = 'image/*'; i.style.display = 'none'; i.id = 'sc-picture';
    i.onchange = function () {
        var f = i.files[0]; i.remove();
        if (!f) return;
        var url = URL.createObjectURL(f), img = new Image();
        img.onerror = function () { URL.revokeObjectURL(url); done(null); };
        img.onload = function () {
            var text = null, sizes = [1000, 2000];
            for (var k = 0; k < sizes.length && !text; k++) {
                var s = Math.min(1, sizes[k] / Math.max(img.width, img.height));
                var c = document.createElement('canvas'); c.width = Math.max(1, Math.round(img.width * s)); c.height = Math.max(1, Math.round(img.height * s));
                var g = c.getContext('2d'); g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height); g.drawImage(img, 0, 0, c.width, c.height);
                text = read(g.getImageData(0, 0, c.width, c.height).data, c.width, c.height);
            }
            URL.revokeObjectURL(url); done(text);
        };
        img.src = url;
    };
    document.body.appendChild(i); i.click();
    }"""
)

/** A page over the game with the camera's picture; the words come from the game. Returns what closes it. */
private fun jsCamera(point: String, why: String, none: String, picture: String, close: String, rtl: Boolean, read: (JsAny, Int, Int) -> String?, onText: (String) -> Unit, onPicture: () -> Unit, onClose: () -> Unit): JsAny = js(
    """{
    var box = document.createElement('div'); box.id = 'sc-camera'; box.dir = rtl ? 'rtl' : 'ltr';
    box.style.cssText = 'position:fixed;inset:0;z-index:20;background:#000;display:flex;flex-direction:column;align-items:center;justify-content:space-between;font-family:system-ui,sans-serif;color:#F2EAFF';
    var v = document.createElement('video'); v.playsInline = true; v.muted = true;
    v.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;object-fit:cover';
    var frame = document.createElement('div'); frame.style.cssText = 'position:absolute;left:50%;top:50%;width:270px;height:270px;transform:translate(-50%,-50%);border:3px solid #FFD54A;border-radius:26px';
    var top = document.createElement('div'); top.style.cssText = 'position:relative;margin:24px 16px;padding:10px 16px;border-radius:14px;background:#000A;text-align:center;font-size:18px';
    var small = document.createElement('div'); small.textContent = why; small.style.cssText = 'font-size:12px;color:#A99BC4;margin-top:4px';
    var head = document.createElement('div'); head.textContent = point; top.append(head, small);
    var row = document.createElement('div'); row.style.cssText = 'position:relative;display:flex;gap:10px;margin:24px 16px';
    function button(text, color, f) { var b = document.createElement('button'); b.textContent = text; b.style.cssText = 'padding:14px 20px;border-radius:16px;font-size:17px;font-weight:bold;color:#fff;background:#160B2AE6;border:2px solid ' + color; b.onclick = f; row.append(b); return b; }
    var stream = null, over = false, timer = 0;
    function end() { over = true; clearTimeout(timer); if (stream) stream.getTracks().forEach(function (t) { t.stop(); }); box.remove(); }
    button(picture, '#7FF3FF', function () { end(); onPicture(); });
    button(close, '#B46CFF', function () { end(); onClose(); });
    box.append(v, frame, top, row); document.body.append(box);
    function fail() { head.textContent = none; frame.remove(); }
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) fail();
    else navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment', width: { ideal: 1280 }, height: { ideal: 960 } } }).then(function (s) {
        stream = s; if (over) { end(); return; }
        v.srcObject = s; v.play().catch(function () {});
        var c = document.createElement('canvas'), g = c.getContext('2d', { willReadFrequently: true });
        function look() {
            if (over) return;
            if (v.videoWidth) {
                c.width = v.videoWidth; c.height = v.videoHeight; g.drawImage(v, 0, 0);
                var text = read(g.getImageData(0, 0, c.width, c.height).data, c.width, c.height);
                if (text) { end(); onText(text); return; }
            }
            timer = setTimeout(look, 120);
        }
        look();
    }).catch(fail);
    return { end: end };
    }"""
)
private fun jsEnd(camera: JsAny): Unit = js("{ camera.end(); }")

private fun read(pixels: JsAny, w: Int, h: Int): String? = jsText(readQr(pixels, w, h))

/** Moving gift codes around in a browser: QR codes, the clipboard and the browser's share menu. */
internal object CodeTools {
    fun qr(text: String): QrGrid? {
        val s = jsSquares(makeQr(0, "L"), text)
        if (s.isEmpty()) return null
        val n = kotlin.math.sqrt(s.length.toDouble()).toInt()
        return QrGrid(n, BooleanArray(s.length) { s[it] == '1' })
    }
    fun paste(context: Context, done: (String?) -> Unit) = jsPaste { done(it) }
    fun whatsApp(context: Context, text: String): Boolean = jsWhatsApp(text)
    fun shareText(context: Context, text: String): Boolean = jsShareText(text)
    fun shareQr(context: Context, grid: QrGrid, caption: String): Boolean {
        jsShareQr(grid.size, buildString { for (b in grid.on) append(if (b) '1' else '0') }, caption)
        return true
    }
}

/** The browser's file chooser for a picture with a QR in it (null = there is none). */
@Composable
internal fun rememberQrPicture(onText: (String?) -> Unit): () -> Unit {
    val got = rememberUpdatedState(onText)
    return remember { { jsPicture(::read) { got.value(it) } } }
}

/** The camera over the whole page, until it sees a QR code. */
@Composable
internal fun QrCamera(onPicture: () -> Unit, onClose: () -> Unit, onText: (String) -> Unit) {
    val text = rememberUpdatedState(onText); val picture = rememberUpdatedState(onPicture); val close = rememberUpdatedState(onClose)
    DisposableEffect(Unit) {
        val c = jsCamera(
            tr(R.string.gift_point_qr), tr(R.string.gift_camera_why), tr(R.string.gift_camera_none), tr(R.string.gift_from_picture), tr(R.string.gift_close), com.spellcast.duel.Lang.isHebrew,
            ::read, { text.value(it) }, { picture.value() }, { close.value() },
        )
        onDispose { jsEnd(c) }
    }
}
