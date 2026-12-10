package com.spellcast.duel.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.spellcast.duel.game.Combo
import com.spellcast.duel.game.Spell

/** A distinct vibration pattern for every spell and for hits. */
object Haptics {
    private var vibrator: Vibrator? = null
    @Volatile var enabled = true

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

    fun cast(spell: Spell) = when (spell) {
        Spell.FIREBALL -> wave(longArrayOf(0, 30, 40, 60), intArrayOf(0, 160, 0, 255))
        Spell.LIGHTNING -> wave(longArrayOf(0, 15, 20, 15, 20, 15, 20, 40), intArrayOf(0, 255, 0, 200, 0, 255, 0, 180))
        Spell.SHIELD -> wave(longArrayOf(0, 90), intArrayOf(0, 90))
        Spell.ICE -> wave(longArrayOf(0, 18, 30, 18), intArrayOf(0, 140, 0, 220))
        Spell.VORTEX -> wave(longArrayOf(0, 40, 40, 40, 40, 60), intArrayOf(0, 50, 100, 150, 210, 255))
        Spell.HEAL -> wave(longArrayOf(0, 40, 90, 60), intArrayOf(0, 70, 0, 110))
        Spell.METEOR -> wave(longArrayOf(0, 120, 60, 320), intArrayOf(0, 200, 0, 255))
    }

    /** Named combos get longer, stronger patterns than single spells. */
    fun combo(c: Combo) = when (c) {
        Combo.STEAM -> wave(longArrayOf(0, 200, 60, 160, 60, 120), intArrayOf(0, 90, 0, 150, 0, 220))
        Combo.SHATTER -> wave(longArrayOf(0, 25, 20, 25, 20, 25, 30, 180), intArrayOf(0, 255, 0, 255, 0, 255, 0, 255))
        Combo.FIRESTORM -> wave(longArrayOf(0, 60, 30, 60, 30, 60, 30, 260), intArrayOf(0, 200, 0, 230, 0, 255, 0, 255))
        Combo.MIRROR -> wave(longArrayOf(0, 40, 40, 40, 40, 40, 40, 200), intArrayOf(0, 120, 0, 180, 0, 230, 0, 255))
        Combo.SANCTUARY -> wave(longArrayOf(0, 150, 80, 150, 80, 250), intArrayOf(0, 80, 0, 140, 0, 200))
    }

    /** Two quick pulses (one per hand) and a heavy merge. */
    fun dual() = wave(longArrayOf(0, 30, 50, 30, 60, 220), intArrayOf(0, 200, 0, 200, 0, 255))

    fun hitTaken(heavy: Boolean) =
        if (heavy) wave(longArrayOf(0, 80, 40, 220), intArrayOf(0, 255, 0, 255))
        else wave(longArrayOf(0, 55, 35, 90), intArrayOf(0, 255, 0, 160))

    fun hitDealt() = wave(longArrayOf(0, 25), intArrayOf(0, 120))
    fun block() = wave(longArrayOf(0, 20, 20, 30), intArrayOf(0, 220, 0, 120))
    fun fizzle() = wave(longArrayOf(0, 12), intArrayOf(0, 60))
    fun knockout() = wave(longArrayOf(0, 150, 80, 500), intArrayOf(0, 255, 0, 200))
    fun tick() = wave(longArrayOf(0, 10), intArrayOf(0, 80))
    fun penDown() = wave(longArrayOf(0, 8), intArrayOf(0, 90))

    private fun wave(timings: LongArray, amps: IntArray) {
        if (!enabled) return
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
