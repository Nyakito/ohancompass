package com.ohansoftwares.ohancompass.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpiritTest {
    private val g = 9.81
    private fun near(e: Double, a: Double) = assertTrue(abs(e - a) < 0.01, "expected $e, got $a")
    private fun rad(d: Double) = Math.toRadians(d)

    @Test fun flatIsLevel() {
        val t = Spirit.of(0.0, 0.0, g)
        assertTrue(t.flat); assertTrue(t.level)
        near(0.0, t.bubble().first); near(0.0, t.bubble().second)
    }

    @Test fun raisingTheRightEdge() {
        // Right edge up by 3°: the phone's x axis now has some "up" in it.
        val t = Spirit.of(g * sin(rad(3.0)), 0.0, g * cos(rad(3.0)))
        near(3.0, t.x); near(0.0, t.y)
        assertFalse(t.level)
        // The bubble runs to the raised side.
        assertTrue(t.bubble().first > 0)
    }

    @Test fun raisingTheTopEdge() {
        val t = Spirit.of(0.0, g * sin(rad(2.0)), g * cos(rad(2.0)))
        near(2.0, t.y)
        assertTrue(t.bubble().second < 0) // towards the top of the screen
    }

    @Test fun bubbleStaysInTheRing() {
        val (bx, by) = Spirit.of(-g * sin(rad(30.0)), -g * sin(rad(30.0)), g * cos(rad(30.0))).bubble()
        assertTrue(bx * bx + by * by <= 1.0001)
    }

    @Test fun lineLevelStandingUp() {
        // Standing in portrait, tipped 1.5° anticlockwise.
        val t = Spirit.of(g * sin(rad(1.5)), g * cos(rad(1.5)), 0.0)
        assertFalse(t.flat)
        near(1.5, t.edge)
        // Landscape on its side works too.
        near(0.0, Spirit.of(g, 0.0, 0.0).edge)
        near(-2.0, Spirit.of(g * cos(rad(2.0)), g * sin(rad(2.0)), 0.0).edge)
    }

    @Test fun zeroSubtractsAnUnevenSurface() {
        val bench = Spirit.of(g * sin(rad(1.0)), 0.0, g * cos(rad(1.0)))
        val t = Spirit.of(g * sin(rad(1.0)), 0.0, g * cos(rad(1.0)), zero = bench)
        assertTrue(t.level)
    }
}
