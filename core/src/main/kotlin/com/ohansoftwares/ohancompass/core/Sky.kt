package com.ohansoftwares.ohancompass.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/** Where something is in the sky: compass bearing from true north, and height above the horizon, in degrees. */
data class SkyPoint(val azimuth: Double, val altitude: Double) {
    val up get() = altitude > -0.833
}

/** The day's sunrise and sunset in epoch milliseconds; null on a day the sun never rises or never sets. */
data class SunTimes(val rise: Long?, val set: Long?, val noon: Long, val alwaysUp: Boolean = false, val alwaysDown: Boolean = false)

data class MoonPoint(val at: SkyPoint, /** 0 new to 1 full. */ val lit: Double, /** 0 new, 0.25 first quarter, 0.5 full, 0.75 last quarter. */ val phase: Double)

/**
 * The sun and moon from date and place alone, offline. These are the low-precision formulas
 * from Jean Meeus's "Astronomical Algorithms" as used by many sky apps: good to about a minute
 * for sunrise and a fraction of a degree for direction, which is plenty for a compass dial.
 */
object Sky {
    private const val RAD = PI / 180
    private const val DAY_MS = 86_400_000.0
    private const val J1970 = 2440588.0
    private const val J2000 = 2451545.0
    private const val OBLIQUITY = RAD * 23.4397

    private fun days(ms: Long) = ms / DAY_MS - 0.5 + J1970 - J2000
    private fun fromJulian(j: Double) = ((j + 0.5 - J1970) * DAY_MS).roundToLong()

    private fun rightAscension(l: Double, b: Double) = atan2(sin(l) * cos(OBLIQUITY) - tan(b) * sin(OBLIQUITY), cos(l))
    private fun declination(l: Double, b: Double) = asin(sin(b) * cos(OBLIQUITY) + cos(b) * sin(OBLIQUITY) * sin(l))
    private fun azimuth(h: Double, phi: Double, dec: Double) = atan2(sin(h), cos(h) * sin(phi) - tan(dec) * cos(phi))
    private fun altitude(h: Double, phi: Double, dec: Double) = asin(sin(phi) * sin(dec) + cos(phi) * cos(dec) * cos(h))
    private fun sidereal(d: Double, lw: Double) = RAD * (280.16 + 360.9856235 * d) - lw

    private fun meanAnomaly(d: Double) = RAD * (357.5291 + 0.98560028 * d)
    private fun eclipticLongitude(m: Double): Double {
        val c = RAD * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
        return m + c + RAD * 102.9372 + PI
    }

    private class Eq(val ra: Double, val dec: Double, val dist: Double = 0.0)

    private fun sunEq(d: Double): Eq {
        val l = eclipticLongitude(meanAnomaly(d))
        return Eq(rightAscension(l, 0.0), declination(l, 0.0))
    }

    /** Azimuth measured from south (as the formulas give it) turned into a bearing from north. */
    private fun bearing(az: Double) = ((az / RAD + 180) % 360 + 360) % 360

    fun sun(ms: Long, lat: Double, lon: Double): SkyPoint {
        val lw = RAD * -lon; val phi = RAD * lat; val d = days(ms)
        val c = sunEq(d)
        val h = sidereal(d, lw) - c.ra
        return SkyPoint(bearing(azimuth(h, phi, c.dec)), altitude(h, phi, c.dec) / RAD)
    }

    /** Sunrise, noon and sunset for the solar day around [ms]. */
    fun sunTimes(ms: Long, lat: Double, lon: Double): SunTimes {
        val lw = RAD * -lon; val phi = RAD * lat
        val d = days(ms)
        val j0 = 0.0009
        val n = Math.round(d - j0 - lw / (2 * PI)).toDouble()
        val ds = j0 + lw / (2 * PI) + n
        val m = meanAnomaly(ds)
        val l = eclipticLongitude(m)
        val dec = declination(l, 0.0)
        fun transit(at: Double) = J2000 + at + 0.0053 * sin(m) - 0.0069 * sin(2 * l)
        val noon = transit(ds)
        val h0 = RAD * -0.833
        val cosH = (sin(h0) - sin(phi) * sin(dec)) / (cos(phi) * cos(dec))
        if (cosH < -1) return SunTimes(null, null, fromJulian(noon), alwaysUp = true)
        if (cosH > 1) return SunTimes(null, null, fromJulian(noon), alwaysDown = true)
        val set = transit(j0 + (acos(cosH) + lw) / (2 * PI) + n)
        val rise = noon - (set - noon)
        return SunTimes(fromJulian(rise), fromJulian(set), fromJulian(noon))
    }

    private fun moonEq(d: Double): Eq {
        val l0 = RAD * (218.316 + 13.176396 * d)
        val m = RAD * (134.963 + 13.064993 * d)
        val f = RAD * (93.272 + 13.229350 * d)
        val l = l0 + RAD * 6.289 * sin(m)
        val b = RAD * 5.128 * sin(f)
        return Eq(rightAscension(l, b), declination(l, b), 385001 - 20905 * cos(m))
    }

    fun moon(ms: Long, lat: Double, lon: Double): MoonPoint {
        val lw = RAD * -lon; val phi = RAD * lat; val d = days(ms)
        val c = moonEq(d)
        val h = sidereal(d, lw) - c.ra
        var alt = altitude(h, phi, c.dec)
        // Air bends light near the horizon, lifting what we see.
        if (alt >= 0) alt += 0.0002967 / tan(alt + 0.00312536 / (alt + 0.08901179))
        val s = sunEq(d)
        val sunDist = 149598000.0
        val elong = acos(sin(s.dec) * sin(c.dec) + cos(s.dec) * cos(c.dec) * cos(s.ra - c.ra))
        val inc = atan2(sunDist * sin(elong), c.dist - sunDist * cos(elong))
        val angle = atan2(cos(s.dec) * sin(s.ra - c.ra), sin(s.dec) * cos(c.dec) - cos(s.dec) * sin(c.dec) * cos(s.ra - c.ra))
        val sgn = if (angle < 0) -1.0 else 1.0
        return MoonPoint(SkyPoint(bearing(azimuth(h, phi, c.dec)), alt / RAD), (1 + cos(inc)) / 2, 0.5 + 0.5 * inc * sgn / PI)
    }

    /** "Waxing crescent" and so on, from [MoonPoint.phase]. */
    fun phaseName(p: Double): String {
        val k = ((p % 1 + 1) % 1)
        return when {
            k < 0.03 || k > 0.97 -> "New moon"
            k < 0.22 -> "Waxing crescent"
            k < 0.28 -> "First quarter"
            k < 0.47 -> "Waxing gibbous"
            k < 0.53 -> "Full moon"
            k < 0.72 -> "Waning gibbous"
            k < 0.78 -> "Last quarter"
            else -> "Waning crescent"
        }
    }

    /** Hours and minutes of daylight, like "11 h 12 min". */
    fun length(t: SunTimes): String {
        if (t.alwaysUp) return "24 h"
        if (t.alwaysDown || t.rise == null || t.set == null) return "0 h"
        val min = ((t.set - t.rise) / 60_000.0).let { Math.round(it) }
        return "${min / 60} h ${min % 60} min"
    }
}

/** Latitude and longitude in words people read and paste. */
object Coords {
    fun decimal(lat: Double, lon: Double): String =
        "%.5f° %s, %.5f° %s".format(java.util.Locale.ROOT, abs(lat), if (lat < 0) "S" else "N", abs(lon), if (lon < 0) "W" else "E")

    fun dms(lat: Double, lon: Double): String = "${dmsOne(lat, "N", "S")}, ${dmsOne(lon, "E", "W")}"

    private fun dmsOne(v: Double, pos: String, neg: String): String {
        var tenths = Math.round(abs(v) * 36000) // tenths of a second
        val d = tenths / 36000; tenths -= d * 36000
        val m = tenths / 600; tenths -= m * 600
        return "$d° $m′ ${tenths / 10}.${tenths % 10}″ ${if (v < 0) neg else pos}"
    }

    /** What goes on the clipboard: plain signed decimals any map understands. */
    fun plain(lat: Double, lon: Double) = "%.6f, %.6f".format(java.util.Locale.ROOT, lat, lon)

    /** A rounded figure for accuracy, so the screen doesn't flicker between 7 m and 8 m. */
    fun metres(m: Float): String = when {
        m < 10 -> "${Math.round(m)} m"
        m < 100 -> "${(Math.round(m / 5) * 5)} m"
        m < 1000 -> "${(Math.round(m / 10) * 10)} m"
        else -> "%.1f km".format(java.util.Locale.ROOT, m / 1000)
    }
}
