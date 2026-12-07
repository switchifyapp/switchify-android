package com.enaboapps.switchify.service.gestures.execution

import com.enaboapps.switchify.service.gestures.data.GestureType
import org.junit.Assert.assertEquals
import org.junit.Test

class HoldAndDragTimingTest {
    @Test
    fun holdDurationUsesOneSecondMinimum() {
        assertEquals(1000L, HoldAndDragTiming.holdDuration(500L))
    }

    @Test
    fun totalDurationIncludesDragMovement() {
        assertEquals(
            1000L + GestureType.HOLD_AND_DRAG.strokeDurationMs,
            HoldAndDragTiming.totalDuration(500L)
        )
    }

    @Test
    fun longerSystemTimeoutKeepsRecognitionBuffer() {
        assertEquals(1600L, HoldAndDragTiming.holdDuration(1500L))
    }
}
