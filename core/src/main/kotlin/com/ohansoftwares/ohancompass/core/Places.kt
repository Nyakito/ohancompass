package com.ohansoftwares.ohancompass.core

import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** A place to point to: one you saved, or the Kaaba for the Qibla. */
data class Target(val name: String, val lat: Double, val lon: Double, val qibla: Boolean = false) {
    fun encode() = "${name.replace('\t', ' ').replace('\n', ' ')}\t$lat\t$lon"

    companion object {
        /** The Kaaba in Mecca: 21°25′21″ N, 39°49′34″ E. */
        val QIBLA = Target("Qibla", 21.422487, 39.826206, qibla = true)

        fun decode(s: String): Target? {
            val p = s.split('\t')
            if (p.size != 3) return null
            val lat = p[1].toDoubleOrNull() ?: return null
            val lon = p[2].toDoubleOrNull() ?: return null
            return Target(p[0], lat, lon)
        }

        fun encodeAll(list: List<Target>) = list.filter { !it.qibla }.joinToString("\n") { it.encode() }
        fun decodeAll(s: String?) = s.orEmpty().split('\n').filter { it.isNotBlank() }.mapNotNull(::decode)
    }
}

/** Distances and directions over the Earth, as a sphere: good to a fraction of a percent. */
object Earth {
    private const val R = 6_371_008.8

    /** Metres between two points (haversine). */
    fun distance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = Math.toRadians(lat1); val p2 = Math.toRadians(lat2)
        val dp = p2 - p1; val dl = Math.toRadians(lon2 - lon1)
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 2 * R * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** The direction to set off in, in degrees from true north (great-circle initial bearing). */
    fun bearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val p1 = Math.toRadians(lat1); val p2 = Math.toRadians(lat2)
        val dl = Math.toRadians(lon2 - lon1)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return Angles.norm(Math.toDegrees(atan2(y, x)).toFloat())
    }

    /** "850 m", "12.4 km", "4,210 km". */
    fun words(m: Double): String = when {
        m < 1000 -> "${(Math.round(m / 10) * 10)} m"
        m < 100_000 -> "%.1f km".format(Locale.ROOT, m / 1000)
        else -> "%,d km".format(Locale.ROOT, Math.round(m / 1000))
    }

    /** Reads "38.72, -9.14", "38.72 -9.14" or "38.72° N, 9.14° W"; null when it isn't a place. */
    fun parse(text: String): Pair<Double, Double>? {
        val t = text.trim().uppercase(Locale.ROOT).replace("°", " ")
        val m = Regex("""^\s*([-+]?\d+(?:\.\d+)?)\s*([NS])?\s*[, ]\s*([-+]?\d+(?:\.\d+)?)\s*([EW])?\s*$""").find(t) ?: return null
        var lat = m.groupValues[1].toDouble(); var lon = m.groupValues[3].toDouble()
        if (m.groupValues[2] == "S") lat = -lat
        if (m.groupValues[4] == "W") lon = -lon
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return lat to lon
    }
}

/** The clinometer: how steep the phone's long edge is, and what that says about slopes and heights. */
object Clino {
    /** Degrees the top edge points above level (below is negative), from the gravity vector. */
    fun pitch(gx: Double, gy: Double, gz: Double): Double {
        val g = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(1e-6)
        return Math.toDegrees(asin((gy / g).coerceIn(-1.0, 1.0)))
    }

    /** A slope as a road sign gives it: 100% is 45°. */
    fun grade(deg: Double) = tan(Math.toRadians(deg)) * 100

    /** "1 in 12", for ramps; null when it's flat or a wall. */
    fun oneIn(deg: Double): Int? {
        val a = kotlin.math.abs(deg)
        if (a < 0.3 || a > 60) return null
        return Math.round(1 / tan(Math.toRadians(a))).toInt()
    }

    /** How tall something is when its top is [deg] above level, seen from [distance] metres, eyes at [eye]. */
    fun height(distance: Double, deg: Double, eye: Double = 1.6) = eye + distance * tan(Math.toRadians(deg))

    /** The angle back from a grade, for tests and the 1-in-n line. */
    fun angle(grade: Double) = Math.toDegrees(atan(grade / 100))
}
