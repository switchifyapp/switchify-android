package com.enaboapps.switchify.service.gestures.data

import org.junit.Assert.assertEquals
import org.junit.Test

class GestureTypeTest {
    @Test
    fun everyGestureKeepsTheStrokeDurationItIsDispatchedWith() {
        val expected = mapOf(
            GestureType.TAP to 100L,
            GestureType.DOUBLE_TAP to 100L,
            GestureType.TAP_AND_HOLD_0_5S to 500L,
            GestureType.TAP_AND_HOLD_1S to 1000L,
            GestureType.TAP_AND_HOLD_2S to 2000L,
            GestureType.TAP_AND_HOLD_3S to 3000L,
            GestureType.TAP_AND_HOLD_5S to 5000L,
            GestureType.TAP_AND_HOLD_10S to 10000L,
            GestureType.SWIPE_UP to 80L,
            GestureType.SWIPE_DOWN to 80L,
            GestureType.SWIPE_LEFT to 80L,
            GestureType.SWIPE_RIGHT to 80L,
            GestureType.CUSTOM_SWIPE to 80L,
            GestureType.DRAG to 1500L,
            GestureType.HOLD_AND_DRAG to 1500L,
            GestureType.SCROLL_UP to 800L,
            GestureType.SCROLL_DOWN to 800L,
            GestureType.SCROLL_LEFT to 800L,
            GestureType.SCROLL_RIGHT to 800L,
            GestureType.PINCH_IN to 500L,
            GestureType.PINCH_OUT to 500L
        )

        assertEquals(GestureType.entries.toSet(), expected.keys)
        expected.forEach { (gestureType, durationMs) ->
            assertEquals(gestureType.name, durationMs, gestureType.strokeDurationMs)
        }
    }

    @Test
    fun doubleTapPressesAgainAfterTheFirstPressAndInterval() {
        assertEquals(listOf(0L, 350L), GestureType.DOUBLE_TAP.pressStartTimesMs)
    }

    @Test
    fun everyOtherGesturePressesOnce() {
        GestureType.entries.filter { it != GestureType.DOUBLE_TAP }.forEach { gestureType ->
            assertEquals(gestureType.name, listOf(0L), gestureType.pressStartTimesMs)
        }
    }
}
