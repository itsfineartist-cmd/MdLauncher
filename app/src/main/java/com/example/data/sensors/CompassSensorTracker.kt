package com.example.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.roundToInt

data class CompassReading(
    val degrees: Float,
    val label: String,
    val hasSensor: Boolean,
)

object CompassSensorTracker {

    fun observeCompass(context: Context): Flow<CompassReading> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sensorManager == null) {
            trySend(CompassReading(0f, "--\u00B0", hasSensor = false))
            close()
            return@callbackFlow
        }

        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
            trySend(CompassReading(0f, "--\u00B0", hasSensor = false))
            close()
            return@callbackFlow
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMagnet = false
        var smoothedDeg = Float.NaN
        var lastEmittedDeg = Float.NaN
        var lastEmitTimeMs = 0L

        fun emitAzimuth(rawDegrees: Float) {
            val nowMs = android.os.SystemClock.elapsedRealtime()
            if (lastEmitTimeMs != 0L && nowMs - lastEmitTimeMs < 80L) return
            val normalized = ((rawDegrees % 360f) + 360f) % 360f
            smoothedDeg = if (smoothedDeg.isNaN()) {
                normalized
            } else {
                // Shortest-angle low-pass smoothing
                val diff = ((normalized - smoothedDeg + 540f) % 360f) - 180f
                ((smoothedDeg + 0.25f * diff) + 360f) % 360f
            }
            if (!lastEmittedDeg.isNaN()) {
                val emitDiff = kotlin.math.abs(((smoothedDeg - lastEmittedDeg + 540f) % 360f) - 180f)
                if (emitDiff < 1.8f) return
            }
            lastEmittedDeg = smoothedDeg
            lastEmitTimeMs = nowMs
            val rounded = smoothedDeg.roundToInt() % 360
            trySend(
                CompassReading(
                    degrees = smoothedDeg,
                    label = "${degreesToCompass(rounded)} ${rounded}\u00B0",
                    hasSensor = true,
                ),
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        emitAzimuth(deg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                        if (hasMagnet && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            emitAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMagnet = true
                        if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            emitAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, 100_000)
        } else {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_NORMAL)
            sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_NORMAL)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    fun degreesToCompass(degrees: Int): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val normalized = ((degrees % 360) + 360) % 360
        return dirs[((normalized + 22) / 45) % 8]
    }
}
