package com.enaboapps.switchify.service.gestures.execution

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PointF
import com.enaboapps.switchify.service.gestures.data.GestureType

/**
 * Turns the strokes planned by [GestureStrokePlanner] into Android gesture descriptions.
 *
 * Every gesture shape works for any number of fingers: the caller passes one point per finger
 * (from [com.enaboapps.switchify.service.gestures.placement.FingerPlacement.fingerPoints]) and
 * all fingers press or move together. Stroke durations come from [GestureType.strokeDurationMs].
 */
object GesturePathBuilder {
    data class ContinuedGesture(
        val initial: GestureDescription,
        val continuation: GestureDescription,
        val continuationPoint: PointF
    )

    /** A tap, double tap or tap and hold with every finger pressing together. */
    fun createPressPath(gestureType: GestureType, fingerPoints: List<PointF>): GestureDescription =
        build(GestureStrokePlanner.press(gestureType, fingerPoints.map { it.toPathPoint() }))

    /** A swipe, scroll or drag with every finger moving together. */
    fun createMovePath(
        gestureType: GestureType,
        startPoints: List<PointF>,
        endPoints: List<PointF>
    ): GestureDescription =
        build(
            GestureStrokePlanner.move(
                gestureType,
                startPoints.map { it.toPathPoint() },
                endPoints.map { it.toPathPoint() }
            )
        )

    fun createPinchPath(gestureType: GestureType, geometry: PinchGestureGeometry): GestureDescription =
        build(GestureStrokePlanner.pinch(gestureType, geometry))

    fun createHoldAndDragPath(
        startPoint: PointF,
        endPoint: PointF,
        holdDuration: Long,
        dragDuration: Long = GestureType.HOLD_AND_DRAG.strokeDurationMs
    ): ContinuedGesture {
        val continuationPoint = holdContinuationPoint(startPoint, endPoint)
        val holdPath = Path().apply {
            moveTo(startPoint.x, startPoint.y)
            lineTo(continuationPoint.x, continuationPoint.y)
        }
        val holdStroke = GestureDescription.StrokeDescription(
            holdPath,
            0,
            holdDuration,
            true
        )
        val dragPath = Path().apply {
            moveTo(continuationPoint.x, continuationPoint.y)
            lineTo(endPoint.x, endPoint.y)
        }
        val dragStroke = holdStroke.continueStroke(
            dragPath,
            0,
            dragDuration,
            false
        )
        return ContinuedGesture(
            initial = GestureDescription.Builder().addStroke(holdStroke).build(),
            continuation = GestureDescription.Builder().addStroke(dragStroke).build(),
            continuationPoint = continuationPoint
        )
    }

    private fun holdContinuationPoint(startPoint: PointF, endPoint: PointF): PointF {
        val deltaX = endPoint.x - startPoint.x
        val deltaY = endPoint.y - startPoint.y
        val distance = kotlin.math.hypot(deltaX, deltaY)
        if (distance == 0f) return PointF(startPoint.x + 1f, startPoint.y)
        return PointF(
            startPoint.x + deltaX / distance,
            startPoint.y + deltaY / distance
        )
    }

    private fun build(strokes: List<GestureStroke>): GestureDescription {
        val builder = GestureDescription.Builder()
        strokes.forEach { stroke ->
            val path = Path().apply {
                moveTo(stroke.start.x, stroke.start.y)
                stroke.end?.let { end -> lineTo(end.x, end.y) }
            }
            builder.addStroke(
                GestureDescription.StrokeDescription(path, stroke.startTimeMs, stroke.durationMs)
            )
        }
        return builder.build()
    }

    private fun PointF.toPathPoint() = GesturePathPoint(x, y)
}
