package com.enaboapps.switchify.service.gestures.visuals

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import android.widget.RelativeLayout
import com.enaboapps.switchify.service.gestures.execution.GestureTouchPath
import com.enaboapps.switchify.service.gestures.execution.GesturePathMath
import com.enaboapps.switchify.service.gestures.execution.PinchGestureGeometry
import com.enaboapps.switchify.service.utils.ScreenUtils

class PinchVisual(private val context: Context) {
    private val overlay = GestureOverlayAnimation()

    fun start(geometry: PinchGestureGeometry, time: Long) {
        val visual = PinchOverlayView(context, geometry).apply {
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val wrapper = RelativeLayout(context).apply {
            addView(
                visual,
                RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
        overlay.play(
            wrapper = wrapper,
            x = 0,
            y = 0,
            width = ScreenUtils.getWidth(context),
            height = ScreenUtils.getHeight(context),
            staticDwellMs = STATIC_DWELL_MS,
            onStatic = { visual.progress = 1f }
        ) {
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = time
                interpolator = gestureVisualInterpolator()
                addUpdateListener { visual.progress = it.animatedValue as Float }
            }
        }
    }

    fun stop() = overlay.cancel()

    private class PinchOverlayView(
        context: Context,
        private val geometry: PinchGestureGeometry
    ) : View(context) {
        private val tokens = GestureVisualTokens(context)
        var progress: Float = 0f
            set(value) {
                field = value
                invalidate()
            }
        private val underlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 0, 0, 0)
            strokeWidth = tokens.pathUnderlay
            strokeCap = Paint.Cap.ROUND
        }
        private val connector = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.primaryWithAlpha(110)
            strokeWidth = tokens.pathStroke
            strokeCap = Paint.Cap.ROUND
        }
        private val point = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.primary }
        private val pointShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 0, 0, 0)
        }
        private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.onPrimary
            textAlign = Paint.Align.CENTER
            textSize = tokens.labelText
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        override fun onDraw(canvas: Canvas) {
            val first = interpolate(geometry.first)
            val second = interpolate(geometry.second)
            canvas.drawLine(
                geometry.first.start.x,
                geometry.first.start.y,
                geometry.first.end.x,
                geometry.first.end.y,
                underlay
            )
            canvas.drawLine(
                geometry.second.start.x,
                geometry.second.start.y,
                geometry.second.end.x,
                geometry.second.end.y,
                underlay
            )
            canvas.drawLine(first.first, first.second, second.first, second.second, connector)
            drawPoint(canvas, first.first, first.second, 1)
            drawPoint(canvas, second.first, second.second, 2)
        }

        private fun interpolate(path: GestureTouchPath): Pair<Float, Float> {
            val point = GesturePathMath.interpolate(path.start, path.end, progress)
            return Pair(point.x, point.y)
        }

        private fun drawPoint(canvas: Canvas, x: Float, y: Float, number: Int) {
            val radius = tokens.touchPoint / 2f
            canvas.drawCircle(
                x + tokens.shadowOffset,
                y + tokens.shadowOffset,
                radius,
                pointShadow
            )
            canvas.drawCircle(x, y, radius, point)
            canvas.drawText(number.toString(), x, label.centredTextBaseline(y), label)
        }
    }

    private companion object {
        const val STATIC_DWELL_MS = 280L
    }
}
