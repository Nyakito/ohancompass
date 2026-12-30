package com.ohansoftwares.ohancompass.core

import java.time.Instant
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SkyTest {
    // Reference values from the widely used SunCalc library's own tests: 5 March 2013, 50.5° N 30.5° E.
    private val at = Instant.parse("2013-03-05T00:00:00Z").toEpochMilli()
    private val lat = 50.5
    private val lon = 30.5

    private fun near(expected: Double, actual: Double, within: Double) =
        assertTrue(abs(expected - actual) <= within, "expected $expected, got $actual")

    @Test fun sunPosition() {
        val p = Sky.sun(at, lat, lon)
        near(Math.toDegrees(-2.5003175907168385) + 180, p.azimuth, 0.01)
        near(Math.toDegrees(-0.7000406838781611), p.altitude, 0.01)
    }

    @Test fun sunriseAndSunset() {
        val t = Sky.sunTimes(at, lat, lon)
        near(Instant.parse("2013-03-05T04:34:56Z").toEpochMilli().toDouble(), t.rise!!.toDouble(), 60_000.0)
        near(Instant.parse("2013-03-05T15:46:57Z").toEpochMilli().toDouble(), t.set!!.toDouble(), 60_000.0)
        near(Instant.parse("2013-03-05T10:10:57Z").toEpochMilli().toDouble(), t.noon.toDouble(), 60_000.0)
    }

    @Test fun polarDayAndNight() {
        val june = Instant.parse("2025-06-21T12:00:00Z").toEpochMilli()
        assertTrue(Sky.sunTimes(june, 78.2, 15.6).alwaysUp) // Svalbard in summer
        assertTrue(Sky.sunTimes(june, -78.2, 15.6).alwaysDown)
        assertEquals("24 h", Sky.length(Sky.sunTimes(june, 78.2, 15.6)))
    }

    @Test fun moon() {
        val m = Sky.moon(at, lat, lon)
        near(Math.toDegrees(-0.9783999522438226) + 180, m.at.azimuth, 0.05)
        near(Math.toDegrees(0.014551482243892251), m.at.altitude, 0.05)
        near(0.4848068202456373, m.lit, 0.001)
        near(0.7548368838538762, m.phase, 0.001)
        assertEquals("Waning crescent", Sky.phaseName(0.8))
        assertEquals("Last quarter", Sky.phaseName(m.phase))
    }

    @Test fun equatorDayIsAboutTwelveHours() {
        val t = Sky.sunTimes(Instant.parse("2025-03-20T12:00:00Z").toEpochMilli(), -1.29, 36.82) // Nairobi
        val min = (t.set!! - t.rise!!) / 60_000
        assertTrue(min in 720..735, "$min minutes")
    }
}

class CoordsTest {
    @Test fun formats() {
        assertEquals("1.28333° S, 36.81667° E", Coords.decimal(-1.283333, 36.816667))
        assertEquals("1° 17′ 0.0″ S, 36° 49′ 0.0″ E", Coords.dms(-1.283333, 36.816667))
        assertEquals("38° 43′ 20.3″ N, 9° 8′ 21.5″ W", Coords.dms(38.72230, -9.13930))
        assertEquals("-1.283333, 36.816667", Coords.plain(-1.283333, 36.816667))
    }

    @Test fun metres() {
        assertEquals("7 m", Coords.metres(7.3f))
        assertEquals("35 m", Coords.metres(33.9f))
        assertEquals("1.5 km", Coords.metres(1500f))
    }
}
