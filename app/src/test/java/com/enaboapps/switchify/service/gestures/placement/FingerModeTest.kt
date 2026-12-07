package com.enaboapps.switchify.service.gestures.placement

import org.junit.Assert.assertEquals
import org.junit.Test

class FingerModeTest {
    @Test
    fun eachModeUsesItsNumberOfFingers() {
        assertEquals(
            listOf(1, 2, 3, 4, 5),
            FingerMode.entries.map { it.fingerCount }
        )
    }

    @Test
    fun fromCountReturnsTheModeForThatManyFingers() {
        FingerMode.entries.forEach { mode ->
            assertEquals(mode, FingerMode.fromCount(mode.fingerCount))
        }
    }

    @Test
    fun fromCountClampsCountsOutsideTheSupportedRange() {
        assertEquals(FingerMode.ONE, FingerMode.fromCount(0))
        assertEquals(FingerMode.ONE, FingerMode.fromCount(-3))
        assertEquals(FingerMode.FIVE, FingerMode.fromCount(6))
    }
}
