package com.enaboapps.switchify.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeStepTest {
    @Test
    fun stepsByTheStepSizeWithinTheRange() {
        assertEquals(900L, TimeStep.decreased(1000L, min = 100L, step = 100L))
        assertEquals(1100L, TimeStep.increased(1000L, max = 5000L, step = 100L))
    }

    @Test
    fun clampsAStepThatWouldPassTheLimit() {
        assertEquals(100L, TimeStep.decreased(150L, min = 100L, step = 100L))
        assertEquals(5000L, TimeStep.increased(4950L, max = 5000L, step = 100L))
    }

    @Test
    fun doesNothingAtTheLimit() {
        assertNull(TimeStep.decreased(100L, min = 100L, step = 100L))
        assertNull(TimeStep.increased(5000L, max = 5000L, step = 100L))
    }
}
