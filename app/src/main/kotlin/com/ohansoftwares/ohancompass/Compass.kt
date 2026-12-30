package com.ohansoftwares.ohancompass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ohansoftwares.ohancompass.core.CardinalTicker
import com.ohansoftwares.ohancompass.core.HeadingFilter
import com.ohansoftwares.ohancompass.core.Trust
import kotlin.math.acos
import kotlin.math.sqrt

/**
 * The phone's heading from the rotation-vector sensor (gyro + accelerometer + magnetometer,
 * fused by Android), plus the raw magnetic field to show when metal is fooling it.
 * Works flat or upright: when the phone stands up, the heading is where its back points.
 */
class Compass(context: Context, private val onCardinal: (Int) -> Unit) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val available = rotation != null

    /** Smoothed heading, degrees from magnetic north. */
    var heading by mutableFloatStateOf(0f)
        private set
    /** Tilt from flat, degrees: 0 lying on a table, 90 standing up. */
    var tilt by mutableFloatStateOf(0f)
        private set
    var field by mutableStateOf<Float?>(null)
        private set
    var trust by mutableStateOf(Trust.MEDIUM)
        private set
    var ready by mutableStateOf(false)
        private set

    private val filter = HeadingFilter()
    private val ticker = CardinalTicker()
    private val r = FloatArray(9)
    private val upright = FloatArray(9)
    private val o = FloatArray(3)

    fun start() {
        rotation?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        magnet?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        sm.unregisterListener(this)
        filter.reset()
    }

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(r, e.values)
                // r[8] is the cosine of the angle between the screen's normal and straight up.
                val t = Math.toDegrees(acos(r[8].coerceIn(-1f, 1f).toDouble())).toFloat()
                tilt = t
                val m = if (t > 55f) { SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_X, SensorManager.AXIS_Z, upright); upright } else r
                SensorManager.getOrientation(m, o)
                val h = filter.update(Math.toDegrees(o[0].toDouble()).toFloat())
                heading = h
                ready = true
                ticker.update(h)?.let(onCardinal)
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val (x, y, z) = Triple(e.values[0], e.values[1], e.values[2])
                field = sqrt(x * x + y * y + z * z)
                trust = toTrust(e.accuracy)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) trust = toTrust(accuracy)
    }

    private fun toTrust(a: Int) = when (a) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> Trust.HIGH
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> Trust.MEDIUM
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> Trust.LOW
        else -> Trust.UNRELIABLE
    }
}
