package com.enaboapps.switchify.service.gestures.visuals

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.RelativeLayout

class TapRippleVisual(private val context: Context) {
    private val overlay = GestureOverlayAnimation()

    fun show(x: Int, y: Int, durationMs: Long = DEFAULT_DURATION_MS) {
        val tokens = GestureVisualTokens(context)
        val visual = TapLandingView(context).apply {
            layoutParams = RelativeLayout.LayoutParams(tokens.tapHalo, tokens.tapHalo)
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        overlay.play(
            wrapper = RelativeLayout(context).apply { addView(visual) },
            x = x - tokens.tapHalo / 2,
            y = y - tokens.tapHalo / 2,
            width = tokens.tapHalo,
            height = tokens.tapHalo,
            staticDwellMs = durationMs,
            onStatic = { visual.progress = STATIC_PROGRESS }
        ) {
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = durationMs
                interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
                addUpdateListener { visual.progress = it.animatedValue as Float }
            }
        }
    }

    fun cancel() = overlay.cancel()

    private class TapLandingView(context: Context) : View(context) {
        private val tokens = GestureVisualTokens(context)
        var progress = 0f
            set(value) {
                field = value
                invalidate()
            }
        private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = tokens.dp(3f).toFloat()
        }
        private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 0, 0, 0)
        }
        private val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.primary }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val phase = (progress / 0.72f).coerceAtMost(1f)
            val coreScale = (progress / 0.22f).coerceAtMost(1f)
            val fade = if (progress < 0.72f) 1f else 1f - (progress - 0.72f) / 0.28f
            halo.color = withAlpha(tokens.primary, (180 * fade).toInt())
            val maxHaloRadius = (width - halo.strokeWidth) / 2f
            val haloRadius = tokens.tapCore / 2f +
                (maxHaloRadius - tokens.tapCore / 2f) * phase
            canvas.drawCircle(cx, cy, haloRadius, halo)
            val coreRadius = tokens.tapCore / 2f * coreScale
            shadow.alpha = (65 * fade).toInt()
            core.alpha = (255 * fade).toInt()
            canvas.drawCircle(
                cx + tokens.shadowOffset,
                cy + tokens.shadowOffset,
                coreRadius,
                shadow
            )
            canvas.drawCircle(cx, cy, coreRadius, core)
        }

        private fun withAlpha(color: Int, alpha: Int): Int {
            return (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
        }
    }

    private companion object {
        const val DEFAULT_DURATION_MS = 300L
        const val STATIC_PROGRESS = 0.5f
    }
}
