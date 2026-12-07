package com.enaboapps.switchify.service.gestures.visuals

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import android.widget.RelativeLayout

/**
 * On-screen feedback for a single-finger tap-and-hold gesture.
 *
 * Renders three layers around the gesture point:
 *   1. A solid inner dot.
 *   2. A thin outline ring that fills clockwise (0° → 360°) over the hold
 *      duration. When the ring completes, the gesture has just fired.
 *   3. The duration value as text inside the dot ("0.5s", "1s", "2s"…), so the
 *      on-screen visual matches the menu item the user selected.
 *
 * Together these convey *kind* (it's a hold, not a tap), *progress* (how
 * close to firing), and *duration* (which hold variant) at a glance.
 */
class TapAndHoldRingVisual(private val context: Context) {
    private val overlay = GestureOverlayAnimation()

    /**
     * Show the visual centred on ([x], [y]) and animate the ring fill over
     * [durationMs]. Cancels any in-flight visual from this instance first.
     */
    fun show(x: Int, y: Int, durationMs: Long) {
        val tokens = GestureVisualTokens(context)
        val ringView = RingView(context, durationLabel(durationMs)).apply {
            layoutParams = RelativeLayout.LayoutParams(
                tokens.progressContainer,
                tokens.progressContainer
            )
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val wrapper = RelativeLayout(context).apply {
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(ringView)
        }
        overlay.play(
            wrapper = wrapper,
            x = x - tokens.progressContainer / 2,
            y = y - tokens.progressContainer / 2,
            width = tokens.progressContainer,
            height = tokens.progressContainer,
            staticDwellMs = durationMs
        ) {
            ValueAnimator.ofFloat(0f, 360f).apply {
                duration = durationMs
                addUpdateListener { animation ->
                    ringView.sweepAngle = animation.animatedValue as Float
                    ringView.invalidate()
                }
            }
        }
    }

    /** Cancel any in-flight ring animation and remove the view. */
    fun cancel() = overlay.cancel()

    /**
     * Format a millisecond hold duration as the human-readable label that
     * appears inside the dot. Whole seconds drop the decimal ("1s"), sub-second
     * holds use one decimal place ("0.5s").
     */
    private fun durationLabel(ms: Long): String =
        if (ms % 1000L == 0L) "${ms / 1000}s" else "${ms / 1000.0}s"

    /**
     * Custom view drawing: shadow ring + dot + progress arc + duration text.
     * [sweepAngle] is updated by the animator and `invalidate()` triggers the
     * redraw.
     *
     * Colours follow Direction B — filled primary: the inner dot is the
     * brand primary colour, the duration label is the on-primary contrast
     * colour, and the ring track / progress arc are tints of the same
     * primary so the whole visual reads as a single brand-coloured object.
     */
    private class RingView(
        context: Context,
        private val label: String
    ) : View(context) {
        private val tokens = GestureVisualTokens(context)
        var sweepAngle: Float = 0f

        private val shadowRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = tokens.progressStroke + tokens.dp(2f)
            color = Color.argb(60, 0, 0, 0)
        }

        private val ringTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = tokens.progressStroke
            // Faint primary track so the user sees the ring outline before
            // the progress arc reaches that point.
            color = tokens.primaryWithAlpha(80)
        }

        private val ringProgressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = tokens.progressStroke
            color = tokens.primary
            strokeCap = Paint.Cap.ROUND
        }

        private val dotShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 0, 0, 0)
        }

        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.primary
        }

        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.onPrimary
            textAlign = Paint.Align.CENTER
            textSize = tokens.labelText
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        private val arcRect = RectF()

        override fun onDraw(canvas: Canvas) {
            val cx = (width / 2f)
            val cy = (height / 2f)

            // Ring geometry: stroke is centred on the path, so inset by half
            // the stroke width to keep it inside the view bounds.
            val ringRadius = (width - tokens.progressStroke) / 2f
            arcRect.set(cx - ringRadius, cy - ringRadius, cx + ringRadius, cy + ringRadius)

            canvas.drawArc(arcRect, 0f, 360f, false, shadowRingPaint)
            canvas.drawArc(arcRect, 0f, 360f, false, ringTrackPaint)
            // Progress arc starts at 12 o'clock (-90°) and sweeps clockwise.
            canvas.drawArc(arcRect, -90f, sweepAngle, false, ringProgressPaint)

            val dotRadius = tokens.targetCore / 2f
            canvas.drawCircle(
                cx + tokens.shadowOffset,
                cy + tokens.shadowOffset,
                dotRadius,
                dotShadowPaint
            )
            canvas.drawCircle(cx, cy, dotRadius, dotPaint)
            canvas.drawText(label, cx, labelPaint.centredTextBaseline(cy), labelPaint)
        }
    }
}
