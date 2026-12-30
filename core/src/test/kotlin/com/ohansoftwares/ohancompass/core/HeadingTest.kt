package com.ohansoftwares.ohancompass.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HeadingTest {
    @Test fun normAndDiff() {
        assertEquals(350f, Angles.norm(-10f))
        assertEquals(10f, Angles.norm(370f))
        assertEquals(2f, Angles.diff(359f, 1f))
        assertEquals(-2f, Angles.diff(1f, 359f))
        assertEquals(180f, Angles.diff(0f, 180f))
    }

    @Test fun threeDigitsAndPoints() {
        assertEquals("007", Angles.three(7.2f))
        assertEquals("000", Angles.three(359.7f))
        assertEquals("N", Angles.point(359f))
        assertEquals("NE", Angles.point(40f))
        assertEquals("SW", Angles.point(225f))
        assertEquals("Northwest", Angles.pointWord(315f))
    }

    @Test fun filterCrossesNorthTheShortWay() {
        val f = HeadingFilter()
        f.update(358f)
        repeat(60) { f.update(4f) }
        assertTrue(Angles.diff(f.value!!, 4f).let { kotlin.math.abs(it) < 0.1f }, "settles at 4°, got ${f.value}")
    }

    @Test fun filterDampsJitterButFollowsTurns() {
        val f = HeadingFilter()
        f.update(100f)
        val wobble = f.update(102f) - 100f
        val g = HeadingFilter(); g.update(100f)
        val turn = g.update(160f) - 100f
        assertTrue(wobble < 0.5f, "small wobble barely moves it: $wobble")
        assertTrue(turn > 25f, "a big turn is followed quickly: $turn")
    }

    @Test fun cardinalTicks() {
        val t = CardinalTicker()
        assertNull(t.update(85f))
        assertEquals(90, t.update(92f))
        assertNull(t.update(95f))
        val north = CardinalTicker(); north.update(358f)
        assertEquals(0, north.update(2f))
        val back = CardinalTicker(); back.update(181f)
        assertEquals(180, back.update(179f))
    }

    @Test fun lockAdvice() {
        val l = Lock(90f)
        assertEquals("On bearing", l.advice(89f))
        assertEquals("30° right", l.advice(60f))
        assertEquals("20° left", l.advice(110f))
        assertEquals(-170f, Lock(10f).offset(180f))
    }

    @Test fun fieldChecks() {
        assertTrue(Field.disturbed(120f))
        assertTrue(!Field.disturbed(48f))
        assertTrue(Field.needsCalibration(Trust.LOW, 48f))
        assertTrue(!Field.needsCalibration(Trust.HIGH, 48f))
    }
}
