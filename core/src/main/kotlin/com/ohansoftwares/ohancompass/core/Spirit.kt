package com.ohansoftwares.ohancompass.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * A spirit level from the gravity vector, in the phone's axes (x right, y up the screen,
 * z out of the screen; Android reports "up", so a phone lying flat reads z ≈ +9.8).
 *
 * Lying down it is a bubble level: [x] and [y] are how far the right and top edges are
 * raised. Standing on an edge it is a line level: [edge] is the edge's slope from level.
 */
data class Tilt(val x: Double, val y: Double, val edge: Double, val flat: Boolean) {
    /** Within half a degree reads as level, like a good bubble vial. */
    val level get() = if (flat) abs(x) < LEVEL && abs(y) < LEVEL else abs(edge) < LEVEL

    /** Where the bubble sits, −1 to 1 on each axis, reaching the ring at [RANGE] degrees. */
    fun bubble(): Pair<Double, Double> {
        var bx = x / RANGE; var by = -y / RANGE
        val r = hypot(bx, by)
        if (r > 1) { bx /= r; by /= r }
        return bx to by
    }

    companion object {
        const val LEVEL = 0.5
        const val RANGE = 10.0
    }
}

object Spirit {
    fun of(gx: Double, gy: Double, gz: Double, zero: Tilt? = null): Tilt {
        val g = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(1e-6)
        // Lying down when the screen faces within 45° of straight up (or down).
        val flat = abs(gz) / g > 0.7071
        val x = Math.toDegrees(atan2(gx, abs(gz)))
        val y = Math.toDegrees(atan2(gy, abs(gz)))
        // Standing up: the slope of whichever edge is nearest to level.
        val a = Math.toDegrees(atan2(gx, gy))
        val edge = ((a + 45) % 90 + 90) % 90 - 45
        val t = Tilt(x, y, edge, flat)
        return if (zero == null) t else Tilt(t.x - zero.x, t.y - zero.y, wrap(t.edge - zero.edge), flat)
    }

    private fun wrap(d: Double) = ((d + 45) % 90 + 90) % 90 - 45
}
