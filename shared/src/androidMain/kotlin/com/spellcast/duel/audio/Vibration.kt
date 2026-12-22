package com.spellcast.duel.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** The phone's vibration motor. */
internal object Vibration {
    private var vibrator: Vibrator? = null

    fun init(context: Context) {
        vibrator = try {
            if (Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun play(timings: LongArray, amps: IntArray) {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            val effect = if (v.hasAmplitudeControl()) VibrationEffect.createWaveform(timings, amps, -1)
            else VibrationEffect.createWaveform(timings, -1)
            v.vibrate(effect)
        } catch (_: Throwable) {
        }
    }
}
