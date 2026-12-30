package com.ohansoftwares.ohancompass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ohansoftwares.ohancompass.core.Clino
import com.ohansoftwares.ohancompass.core.Spirit
import com.ohansoftwares.ohancompass.core.Tilt

/** The spirit level's sensor: gravity, smoothed so the bubble glides instead of jittering. */
class Gravity(context: Context, private val onLevel: () -> Unit) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val prefs = context.getSharedPreferences("compass", Context.MODE_PRIVATE)

    var tilt by mutableStateOf<Tilt?>(null)
        private set
    /** For the clinometer: degrees the phone's top edge points above level. */
    var pitch by mutableStateOf<Double?>(null)
        private set

    /** The surface you set as level, so a sloping bench reads 0. */
    var zero by mutableStateOf(loadZero())
        private set

    private val g = DoubleArray(3)
    private var primed = false
    private var wasLevel = false
    private var raw: Tilt? = null

    fun start() { sensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) } }
    fun stop() { sm.unregisterListener(this); primed = false }

    override fun onSensorChanged(e: SensorEvent) {
        val k = if (primed) 0.18 else 1.0
        for (i in 0..2) g[i] += (e.values[i] - g[i]) * k
        primed = true
        raw = Spirit.of(g[0], g[1], g[2])
        pitch = Clino.pitch(g[0], g[1], g[2])
        val t = Spirit.of(g[0], g[1], g[2], zero?.takeIf { it.flat == raw!!.flat })
        tilt = t
        if (t.level && !wasLevel) onLevel()
        wasLevel = t.level
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}

    /** Makes the current position read as level, or clears that. */
    fun setZero(on: Boolean) {
        zero = if (on) raw else null
        prefs.edit().apply {
            val z = zero
            if (z == null) remove("zero") else putString("zero", "${z.x},${z.y},${z.edge},${z.flat}")
        }.apply()
    }

    private fun loadZero(): Tilt? = prefs.getString("zero", null)?.split(',')?.takeIf { it.size == 4 }?.let {
        runCatching { Tilt(it[0].toDouble(), it[1].toDouble(), it[2].toDouble(), it[3].toBoolean()) }.getOrNull()
    }
}
