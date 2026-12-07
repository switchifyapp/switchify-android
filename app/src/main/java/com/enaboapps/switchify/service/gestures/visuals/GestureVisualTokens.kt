package com.enaboapps.switchify.service.gestures.visuals

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Paint
import android.util.TypedValue
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import androidx.core.content.ContextCompat
import com.enaboapps.switchify.R
import kotlin.math.roundToInt

internal class GestureVisualTokens(context: Context) {
    private val displayMetrics = context.resources.displayMetrics
    val primary = ContextCompat.getColor(context, R.color.gesture_visual_primary)
    val onPrimary = ContextCompat.getColor(context, R.color.gesture_visual_on_primary)
    val targetCore = dp(24f)
    val targetHalo = dp(36f)
    val touchPoint = dp(28f)
    val pathStroke = dp(6f).toFloat()
    val pathUnderlay = dp(9f).toFloat()
    val pathHead = dp(24f)
    val tapCore = dp(24f)
    val tapHalo = dp(44f)
    val progressContainer = dp(64f)
    val progressStroke = dp(4f).toFloat()
    val labelText = sp(12f)
    val shadowOffset = dp(2f).toFloat()

    fun primaryWithAlpha(alpha: Int): Int =
        (primary and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, displayMetrics)
            .roundToInt()

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, displayMetrics)
}

internal enum class GestureVisualMotionMode {
    ANIMATED,
    STATIC
}

internal object GestureVisualMotionModeResolver {
    fun resolve(animatorsEnabled: Boolean): GestureVisualMotionMode {
        return if (animatorsEnabled) {
            GestureVisualMotionMode.ANIMATED
        } else {
            GestureVisualMotionMode.STATIC
        }
    }
}

internal object GestureVisualMotionPolicy {
    fun animationsEnabled(): Boolean {
        return GestureVisualMotionModeResolver.resolve(ValueAnimator.areAnimatorsEnabled()) ==
            GestureVisualMotionMode.ANIMATED
    }
}

/** Fast start, gentle stop: the easing every gesture visual moves with. */
internal fun gestureVisualInterpolator(): Interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)

/** The baseline that centres this paint's text vertically on [centreY]. */
internal fun Paint.centredTextBaseline(centreY: Float): Float {
    val metrics = fontMetrics
    return centreY - (metrics.ascent + metrics.descent) / 2f
}
