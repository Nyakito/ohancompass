package com.ohansoftwares.ohancompass.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt

/** Angles in degrees, always on the compass circle. */
object Angles {
    /** Any angle into 0 ≤ a < 360. */
    fun norm(a: Float): Float { val r = a % 360f; return if (r < 0) r + 360f else r }

    /** The shortest turn from [from] to [to], −180 < d ≤ 180. Positive is clockwise. */
    fun diff(from: Float, to: Float): Float { val d = norm(to - from); return if (d > 180f) d - 360f else d }

    /** Rounded whole degrees, with 360 shown as 0. */
    fun whole(a: Float): Int = norm(a).roundToInt() % 360

    /** Three digits, like a compass: 7° is "007". */
    fun three(a: Float): String = whole(a).toString().padStart(3, '0')

    private val POINTS = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    private val WORDS = listOf("North", "Northeast", "East", "Southeast", "South", "Southwest", "West", "Northwest")

    /** The nearest of the eight compass points. */
    fun point(a: Float): String = POINTS[((norm(a) + 22.5f) / 45f).toInt() % 8]
    fun pointWord(a: Float): String = WORDS[((norm(a) + 22.5f) / 45f).toInt() % 8]
}

/**
 * Smooths a jittery heading without lag when you turn: small wobbles are damped hard,
 * big turns are followed quickly. Works across north (359° → 1° is a 2° step).
 */
class HeadingFilter(private val calm: Float = 0.12f, private val quick: Float = 0.55f) {
    var value: Float? = null
        private set

    fun update(raw: Float): Float {
        val v = value ?: return Angles.norm(raw).also { value = it }
        val d = Angles.diff(v, raw)
        // Blend between calm and quick by how far it moved: 0° → calm, 20°+ → quick.
        val k = calm + (quick - calm) * (1f - exp(-abs(d) / 8f))
        return Angles.norm(v + d * k).also { value = it }
    }

    fun reset() { value = null }
}

/** Says when the heading passes north, east, south or west, for a haptic tick. */
class CardinalTicker {
    private var last: Float? = null

    /** The cardinal crossed between the last heading and this one, or null. */
    fun update(h: Float): Int? {
        val prev = last
        last = h
        if (prev == null) return null
        val d = Angles.diff(prev, h)
        if (abs(d) < 0.01f || abs(d) > 90f) return null
        val a = prev; val b = prev + d
        val lo = minOf(a, b); val hi = maxOf(a, b)
        // A multiple of 90 strictly inside (lo, hi].
        val k = floor(hi / 90f) * 90f
        return if (k > lo) Angles.whole(k) else null
    }
}

/** A bearing you locked, and how far off it you are. */
data class Lock(val bearing: Float) {
    /** Turn needed to face the bearing: positive means turn right. */
    fun offset(heading: Float): Float = Angles.diff(heading, bearing)

    /** Words for the screen: "On bearing", "12° right", "40° left". */
    fun advice(heading: Float): String {
        val o = offset(heading)
        val n = abs(o).roundToInt()
        return when {
            n <= 2 -> "On bearing"
            o > 0 -> "$n° right"
            else -> "$n° left"
        }
    }
}

/** How much to trust the magnetometer. */
enum class Trust { HIGH, MEDIUM, LOW, UNRELIABLE }

object Field {
    /** Earth's field is roughly 25 to 65 µT everywhere; well outside that, metal or a magnet is near. */
    const val MIN = 22f
    const val MAX = 70f

    fun disturbed(microtesla: Float) = microtesla < MIN || microtesla > MAX

    /** Ask for a figure-of-eight when the sensor is unsure or the field is off. */
    fun needsCalibration(trust: Trust, microtesla: Float?) =
        trust == Trust.LOW || trust == Trust.UNRELIABLE || (microtesla != null && disturbed(microtesla))

    fun describe(trust: Trust) = when (trust) {
        Trust.HIGH -> "High"
        Trust.MEDIUM -> "Medium"
        Trust.LOW -> "Low"
        Trust.UNRELIABLE -> "Poor"
    }
}
