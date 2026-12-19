package com.example.game.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.atan2

class GyroscopeController(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? =
        if (rotationSensor == null) sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null

    val isSensorAvailable: Boolean = (rotationSensor != null || accelSensor != null)

    @Volatile var sensitivity: Float = 1.25f
    @Volatile var calibrationOffset: Float = 0f
    @Volatile var rawTiltRadians: Float = 0f
        private set
    @Volatile var normalizedInput: Float = 0f
        private set

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var isRegistered = false

    fun startListening() {
        if (!isSensorAvailable || isRegistered) return
        val sensor = rotationSensor ?: accelSensor ?: return
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        isRegistered = true
    }

    fun stopListening() {
        if (!isRegistered) return
        sensorManager?.unregisterListener(this)
        isRegistered = false
        normalizedInput = 0f
    }

    fun calibrateToCurrentPose(): Float {
        calibrationOffset = rawTiltRadians
        normalizedInput = 0f
        return calibrationOffset
    }

    override fun onSensorChanged(event: SensorEvent) {
        val tilt = when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                // In ROTATION_90 (standard landscape), tilting left drops +Y_dev down,
                // which yields positive pitch in getOrientation(). Negate so left tilt < 0.
                val displayRotation = currentDisplayRotation()
                val rawPitch = orientationAngles[1]
                if (displayRotation == Surface.ROTATION_270) rawPitch else -rawPitch
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val displayRotation = currentDisplayRotation()
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                // ay < 0 when left edge drops down in ROTATION_90, so pitch < 0 on left tilt.
                val pitch = atan2(ay.toDouble(), kotlin.math.sqrt((ax * ax + az * az).toDouble())).toFloat()
                if (displayRotation == Surface.ROTATION_270) -pitch else pitch
            }
            else -> 0f
        }

        rawTiltRadians = tilt
        val relative = tilt - calibrationOffset
        val deadzone = 0.045f
        val effective = when {
            abs(relative) <= deadzone -> 0f
            relative > 0f -> relative - deadzone
            else -> relative + deadzone
        }
        val maxAngle = 0.42f
        normalizedInput = ((effective / maxAngle) * sensitivity).coerceIn(-1f, 1f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    @Suppress("DEPRECATION")
    private fun currentDisplayRotation(): Int {
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            wm?.defaultDisplay?.rotation ?: Surface.ROTATION_90
        } catch (_: Throwable) {
            Surface.ROTATION_90
        }
    }
}
