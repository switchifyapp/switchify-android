package com.enaboapps.switchify.service.gestures.execution

import com.enaboapps.switchify.service.gestures.data.GestureType

/**
 * One finger's stroke in a dispatched gesture. A stroke with no [end] presses [start] without
 * moving; otherwise it moves in a straight line from [start] to [end].
 */
data class GestureStroke(
    val start: GesturePathPoint,
    val end: GesturePathPoint?,
    val startTimeMs: Long,
    val durationMs: Long
)

/** Plans the strokes of each gesture shape, for any number of fingers. */
internal object GestureStrokePlanner {
    /** Every finger presses together, once per press of [gestureType]. */
    fun press(gestureType: GestureType, fingerPoints: List<GesturePathPoint>): List<GestureStroke> =
        gestureType.pressStartTimesMs.flatMap { startTimeMs ->
            fingerPoints.map { point ->
                GestureStroke(point, null, startTimeMs, gestureType.strokeDurationMs)
            }
        }

    /** Every finger moves together from its start point to the matching end point. */
    fun move(
        gestureType: GestureType,
        startPoints: List<GesturePathPoint>,
        endPoints: List<GesturePathPoint>
    ): List<GestureStroke> {
        require(startPoints.size == endPoints.size) {
            "Start points and end points must have the same size: ${startPoints.size} vs ${endPoints.size}"
        }
        return startPoints.zip(endPoints) { start, end ->
            GestureStroke(start, end, 0L, gestureType.strokeDurationMs)
        }
    }

    fun pinch(gestureType: GestureType, geometry: PinchGestureGeometry): List<GestureStroke> =
        listOf(geometry.first, geometry.second).map { path ->
            GestureStroke(path.start, path.end, 0L, gestureType.strokeDurationMs)
        }
}
