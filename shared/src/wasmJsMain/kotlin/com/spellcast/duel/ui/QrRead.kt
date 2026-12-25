@file:JsModule("jsqr")

package com.spellcast.duel.ui

/** Finds a QR code in a picture's pixels. */
@JsName("default")
internal external fun readQr(pixels: JsAny, width: Int, height: Int): JsAny?
