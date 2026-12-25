@file:JsModule("qrcode-generator")

package com.spellcast.duel.ui

/** Makes QR codes. */
@JsName("default")
internal external fun makeQr(version: Int, level: String): JsAny
