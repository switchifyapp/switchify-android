package com.enaboapps.switchify.service.gestures.visuals

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.widget.RelativeLayout
import com.enaboapps.switchify.service.window.SwitchifyAccessibilityWindow

internal class GestureOverlayAnimation {
    private var container: RelativeLayout? = null
    private var animator: ValueAnimator? = null
    private var pendingRemoval: Runnable? = null

    fun play(
        wrapper: RelativeLayout,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        staticDwellMs: Long,
        onStatic: () -> Unit = {},
        createAnimation: () -> ValueAnimator
    ) {
        cancel()
        container = wrapper
        SwitchifyAccessibilityWindow.instance.addView(wrapper, x, y, width, height)
        if (!GestureVisualMotionPolicy.animationsEnabled()) {
            onStatic()
            val removal = Runnable { remove(wrapper, null) }
            pendingRemoval = removal
            wrapper.postDelayed(removal, staticDwellMs)
            return
        }
        val animation = createAnimation().apply {
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    remove(wrapper, animation as ValueAnimator)
                }
            })
        }
        animator = animation
        animation.start()
    }

    fun cancel() {
        val activeContainer = container
        pendingRemoval?.let { activeContainer?.removeCallbacks(it) }
        pendingRemoval = null
        val activeAnimator = animator
        activeAnimator?.removeAllListeners()
        activeAnimator?.cancel()
        if (activeContainer != null) remove(activeContainer, activeAnimator)
    }

    private fun remove(ownedContainer: RelativeLayout, ownedAnimator: ValueAnimator?) {
        SwitchifyAccessibilityWindow.instance.removeView(ownedContainer)
        if (container === ownedContainer) container = null
        if (animator === ownedAnimator) animator = null
        pendingRemoval = null
    }
}
