package com.ohansoftwares.ohancompass

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** A position, with height above sea level and how sure the phone is, when it knows. */
data class Fix(val lat: Double, val lon: Double, val altitude: Double?, val accuracy: Float?, val at: Long)

/**
 * Where the phone is, from GPS (which needs no internet) or the network if allowed.
 * Only runs while the app is on screen, and only after you allow location.
 */
class Where(private val context: Context, private val demo: Boolean) : LocationListener {
    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    var fix by mutableStateOf<Fix?>(null)
        private set
    var allowed by mutableStateOf(demo || granted(Manifest.permission.ACCESS_COARSE_LOCATION))
        private set
    /** The demo place's own clock, so its sunrise reads right; real places use the phone's. */
    val zone: java.util.TimeZone? = if (demo) java.util.TimeZone.getTimeZone("Europe/Lisbon") else null

    /** Allowed, but nothing yet. */
    val searching get() = allowed && fix == null

    private fun granted(p: String) = context.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    private val precise get() = granted(Manifest.permission.ACCESS_FINE_LOCATION)

    /** Magnetic declination here: how far true north is east of magnetic north, in degrees. */
    val declination: Float?
        get() = fix?.let { GeomagneticField(it.lat.toFloat(), it.lon.toFloat(), (it.altitude ?: 0.0).toFloat(), System.currentTimeMillis()).declination }

    fun start() {
        if (demo) { fix = Fix(38.72230, -9.13930, 45.0, 4f, System.currentTimeMillis()); return }
        allowed = granted(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!allowed) return
        try {
            // Start from the last known place so the screen fills at once; GPS sharpens it.
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER)
                .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .filter { System.currentTimeMillis() - it.time < 6 * 3_600_000L }
                .maxByOrNull { it.time }?.let(::take)
            if (precise && lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 0f, this, Looper.getMainLooper())
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 10_000L, 0f, this, Looper.getMainLooper())
        } catch (e: SecurityException) {
            allowed = false
        }
    }

    fun stop() { if (!demo) lm.removeUpdates(this) }

    override fun onLocationChanged(l: Location) {
        val old = fix
        // Keep a sharper fix unless the new one is much newer.
        if (old != null && l.hasAccuracy() && old.accuracy != null && l.accuracy > old.accuracy * 2 && l.time - old.at < 60_000) return
        take(l)
    }

    private fun take(l: Location) {
        val alt = when {
            Build.VERSION.SDK_INT >= 34 && l.hasMslAltitude() -> l.mslAltitudeMeters
            l.hasAltitude() -> l.altitude
            else -> null
        }
        fix = Fix(l.latitude, l.longitude, alt, if (l.hasAccuracy()) l.accuracy else null, l.time)
    }

    @Deprecated("Needed below API 30") override fun onStatusChanged(p: String?, s: Int, b: android.os.Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
}
