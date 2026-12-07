package com.enaboapps.switchify.service.gestures.execution

import com.enaboapps.switchify.service.gestures.data.GestureType
import org.junit.Assert.assertEquals
import org.junit.Test

class GestureStrokePlannerTest {
    private val holdDurations = mapOf(
        GestureType.TAP_AND_HOLD_0_5S to 500L,
        GestureType.TAP_AND_HOLD_1S to 1000L,
        GestureType.TAP_AND_HOLD_2S to 2000L,
        GestureType.TAP_AND_HOLD_3S to 3000L,
        GestureType.TAP_AND_HOLD_5S to 5000L,
        GestureType.TAP_AND_HOLD_10S to 10000L
    )
    private val moveDurations = mapOf(
        GestureType.SWIPE_UP to 80L,
        GestureType.SWIPE_DOWN to 80L,
        GestureType.SWIPE_LEFT to 80L,
        GestureType.SWIPE_RIGHT to 80L,
        GestureType.CUSTOM_SWIPE to 80L,
        GestureType.DRAG to 1500L,
        GestureType.SCROLL_UP to 800L,
        GestureType.SCROLL_DOWN to 800L,
        GestureType.SCROLL_LEFT to 800L,
        GestureType.SCROLL_RIGHT to 800L
    )
    private val fingerCounts = 1..5

    private fun fingerPoints(count: Int) =
        (0 until count).map { GesturePathPoint(100f + it * 60f, 400f + it * 5f) }

    private fun press(point: GesturePathPoint, startTimeMs: Long, durationMs: Long) =
        GestureStroke(point, null, startTimeMs, durationMs)

    @Test
    fun tapPressesEveryFingerOnceForOneHundredMilliseconds() {
        fingerCounts.forEach { count ->
            val points = fingerPoints(count)

            assertEquals(
                points.map { press(it, 0L, 100L) },
                GestureStrokePlanner.press(GestureType.TAP, points)
            )
        }
    }

    @Test
    fun doubleTapPressesEveryFingerThenPressesEveryFingerAgain() {
        fingerCounts.forEach { count ->
            val points = fingerPoints(count)

            assertEquals(
                points.map { press(it, 0L, 100L) } + points.map { press(it, 350L, 100L) },
                GestureStrokePlanner.press(GestureType.DOUBLE_TAP, points)
            )
        }
    }

    @Test
    fun tapAndHoldPressesEveryFingerForTheHoldDuration() {
        holdDurations.forEach { (holdType, durationMs) ->
            fingerCounts.forEach { count ->
                val points = fingerPoints(count)

                assertEquals(
                    points.map { press(it, 0L, durationMs) },
                    GestureStrokePlanner.press(holdType, points)
                )
            }
        }
    }

    @Test
    fun moveSendsEveryFingerFromItsStartToItsEndTogether() {
        moveDurations.forEach { (moveType, durationMs) ->
            fingerCounts.forEach { count ->
                val starts = fingerPoints(count)
                val ends = starts.map { GesturePathPoint(it.x + 30f, it.y - 300f) }

                assertEquals(
                    starts.zip(ends) { start, end -> GestureStroke(start, end, 0L, durationMs) },
                    GestureStrokePlanner.move(moveType, starts, ends)
                )
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun moveRejectsMismatchedFingerLists() {
        GestureStrokePlanner.move(GestureType.SWIPE_UP, fingerPoints(2), fingerPoints(3))
    }

    @Test
    fun pinchMovesBothFingersAlongTheGeometryForFiveHundredMilliseconds() {
        listOf(GestureType.PINCH_IN to false, GestureType.PINCH_OUT to true)
            .forEach { (pinchType, expands) ->
                val geometry = PinchGestureGeometry.calculate(300f, 500f, expands)

                assertEquals(
                    listOf(
                        GestureStroke(geometry.first.start, geometry.first.end, 0L, 500L),
                        GestureStroke(geometry.second.start, geometry.second.end, 0L, 500L)
                    ),
                    GestureStrokePlanner.pinch(pinchType, geometry)
                )
            }
    }
}
