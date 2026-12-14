package com.rodrigomm.apptiempo.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

// Umbral en "g" (1 g = gravedad terrestre, 9,81 m/s²). Quieto, el acelerómetro mide ~1 g.
private const val SHAKE_THRESHOLD_G = 2.7f

// Tiempo mínimo entre dos sacudidas que se aceptan.
private const val MIN_TIME_BETWEEN_SHAKES_MS = 1500L

class ShakeDetector(
    context: Context,
    private val onShake: () -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var registered = false
    private var lastShakeTime = 0L

    // Si es false, el móvil no tiene acelerómetro y la app sigue sin esta función.
    val isAvailable: Boolean = accelerometer != null

    fun start() {
        val sensor = accelerometer ?: return
        if (registered) return
        registered = sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        if (!registered) return
        sensorManager.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        // values = aceleración en m/s² en los ejes x, y, z (incluye la gravedad).
        val gX = event.values[0] / SensorManager.GRAVITY_EARTH
        val gY = event.values[1] / SensorManager.GRAVITY_EARTH
        val gZ = event.values[2] / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce < SHAKE_THRESHOLD_G) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastShakeTime < MIN_TIME_BETWEEN_SHAKES_MS) return

        lastShakeTime = now
        onShake()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}