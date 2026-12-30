package com.ohansoftwares.ohancompass.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlacesTest {
    private fun near(expected: Double, actual: Double, tol: Double) = assertTrue(abs(expected - actual) <= tol, "expected $expected ± $tol, got $actual")

    @Test
    fun distancesAndBearings() {
        // London to Paris: about 344 km, setting off a little east of south-east.
        near(343_900.0, Earth.distance(51.5074, -0.1278, 48.8566, 2.3522), 1_500.0)
        near(148.1, Earth.bearing(51.5074, -0.1278, 48.8566, 2.3522).toDouble(), 0.6)
        assertEquals(0f, Earth.bearing(0.0, 0.0, 10.0, 0.0))
        assertEquals(90f, Earth.bearing(0.0, 0.0, 0.0, 10.0))
        near(0.0, Earth.distance(1.0, 2.0, 1.0, 2.0), 1e-6)
    }

    @Test
    fun qiblaFromKnownCities() {
        val q = Target.QIBLA
        // Published Qibla bearings: London about 119°, Nairobi about 8°, New York about 58°.
        near(119.0, Earth.bearing(51.5074, -0.1278, q.lat, q.lon).toDouble(), 1.0)
        near(8.0, Earth.bearing(-1.2864, 36.8172, q.lat, q.lon).toDouble(), 1.5)
        near(58.5, Earth.bearing(40.7128, -74.0060, q.lat, q.lon).toDouble(), 1.0)
    }

    @Test
    fun words() {
        assertEquals("850 m", Earth.words(847.0))
        assertEquals("12.4 km", Earth.words(12_381.0))
        assertEquals("4,210 km", Earth.words(4_210_400.0))
    }

    @Test
    fun parsesTypedPlaces() {
        assertEquals(38.72 to -9.14, Earth.parse("38.72, -9.14"))
        assertEquals(38.72 to -9.14, Earth.parse("38.72 -9.14"))
        assertEquals(38.72 to -9.14, Earth.parse("38.72° N, 9.14° W"))
        assertEquals(-1.29 to 36.82, Earth.parse("1.29 S 36.82 E"))
        assertNull(Earth.parse("Lisbon"))
        assertNull(Earth.parse("95, 10"))
    }

    @Test
    fun savedPlacesRoundTrip() {
        val list = listOf(Target("Home\tbase", 1.5, -2.25), Target.QIBLA, Target("Car", -3.0, 4.0))
        val back = Target.decodeAll(Target.encodeAll(list))
        assertEquals(listOf(Target("Home base", 1.5, -2.25), Target("Car", -3.0, 4.0)), back)
    }

    @Test
    fun clinometer() {
        near(0.0, Clino.pitch(0.0, 0.0, 9.81), 1e-9)
        near(30.0, Clino.pitch(0.0, 9.81 * 0.5, 9.81 * 0.866), 0.05)
        near(-90.0, Clino.pitch(0.0, -9.81, 0.0), 1e-9)
        near(100.0, Clino.grade(45.0), 1e-9)
        assertEquals(12, Clino.oneIn(4.76))
        assertNull(Clino.oneIn(0.1))
        // A tree whose top is 40° up from 10 m away, eyes at 1.6 m: about 10 m tall.
        near(9.99, Clino.height(10.0, 40.0), 0.02)
        near(45.0, Clino.angle(100.0), 1e-9)
    }
}
