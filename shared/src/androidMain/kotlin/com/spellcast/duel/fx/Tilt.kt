package com.spellcast.duel.fx

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * How the phone is tilted away from the way it is usually held, -1..1 each way: the scenery shifts a
 * little with it. The sensor runs only while something shows scenery ([hold]) and the setting is on.
 */
object Tilt : SensorEventListener {
    @Volatile var x = 0f; private set
    @Volatile var y = 0f; private set
    private var manager: SensorManager? = null
    private var holders = 0
    private var running = false
    private var awake = true
    private var restX = 0f
    private var restY = 0f
    private var fresh = true

    var enabled = true
        set(v) { field = v; refresh() }

    fun init(context: Context) { if (manager == null) { manager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager; refresh() } }
    fun hold() { holders++; refresh() }
    fun drop() { holders = (holders - 1).coerceAtLeast(0); refresh() }
    /** False while the app is in the background. */
    fun awake(on: Boolean) { awake = on; refresh() }
    /** Browsers ask the player first; phones do not need to. */
    fun ask() = Unit

    private fun refresh() {
        val m = manager ?: return
        val want = enabled && awake && holders > 0
        if (want == running) return
        running = want
        if (want) {
            val s = m.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            fresh = true
            if (s == null || !runCatching { m.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME) }.getOrDefault(false)) running = false
        } else { m.unregisterListener(this); x = 0f; y = 0f }
    }

    override fun onSensorChanged(e: SensorEvent) {
        val ax = e.values[0] / 9.81f
        val ay = e.values[1] / 9.81f
        if (fresh) { fresh = false; restX = ax; restY = ay }
        // The resting pose follows slowly, so any way of holding the phone becomes the middle.
        restX += (ax - restX) * 0.004f; restY += (ay - restY) * 0.004f
        x += (((ax - restX) * -2.4f).coerceIn(-1f, 1f) - x) * 0.1f
        y += (((ay - restY) * 2.4f).coerceIn(-1f, 1f) - y) * 0.1f
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
}
