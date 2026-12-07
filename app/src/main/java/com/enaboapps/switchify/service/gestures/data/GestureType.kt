package com.enaboapps.switchify.service.gestures.data

private const val TAP_PRESS_MS = 100L
private const val SWIPE_STROKE_MS = 80L
private const val SCROLL_STROKE_MS = 800L
private const val DRAG_STROKE_MS = 1500L
private const val PINCH_STROKE_MS = 500L

/**
 * Comprehensive enumeration of all supported gesture types in the Switchify accessibility system.
 *
 * This enum serves as the central registry for gesture types, providing type safety and
 * consistency across the entire gesture execution pipeline. Each gesture type defines
 * a specific interaction pattern with its own execution behavior, timing characteristics,
 * and visual feedback requirements.
 *
 * Design Principles:
 * - Single source of truth for all gesture type definitions
 * - Type-safe gesture classification throughout the system
 * - Clear semantic separation between gesture categories
 * - Extensible design for future gesture types
 *
 * Gesture Categories:
 *
 * 1. Point Gestures (no movement):
 *    - TAP: Single touch at a point
 *    - DOUBLE_TAP: Two rapid taps at the same location
 *    - TAP_AND_HOLD: Extended touch for context menus
 *
 * 2. Linear Movement Gestures:
 *    - SWIPE_*: Quick directional movements for navigation
 *    - SCROLL_*: Content scrolling with appropriate distances
 *    - CUSTOM_SWIPE: User-defined direction and distance
 *
 * 3. Two-Phase Interactive Gestures:
 *    - DRAG: Direct movement with visual preview
 *    - HOLD_AND_DRAG: Hold-then-drag with enhanced feedback
 *
 * 4. Multi-Touch Gestures:
 *    - PINCH_IN/PINCH_OUT: Pinch-to-zoom functionality
 *
 * System Integration:
 * - GesturePathBuilder uses these types for path creation strategy selection
 * - GestureStateManager tracks active gesture type for state coordination
 * - GestureDispatcher uses type for error reporting and event broadcasting
 * - GestureType owns every gesture's stroke duration ([strokeDurationMs])
 * - Pattern recording systems use type for gesture classification and learning
 *
 * [strokeDurationMs] is the duration of each stroke dispatched for the gesture: each press
 * of a tap or double tap, the whole of a hold, the movement of a swipe, scroll or pinch, and
 * the drag that follows the hold of a hold-and-drag.
 */
enum class GestureType(val strokeDurationMs: Long) {
    TAP(TAP_PRESS_MS),
    DOUBLE_TAP(TAP_PRESS_MS),
    TAP_AND_HOLD_0_5S(500L),
    TAP_AND_HOLD_1S(1000L),
    TAP_AND_HOLD_2S(2000L),
    TAP_AND_HOLD_3S(3000L),
    TAP_AND_HOLD_5S(5000L),
    TAP_AND_HOLD_10S(10000L),

    SWIPE_UP(SWIPE_STROKE_MS),
    SWIPE_DOWN(SWIPE_STROKE_MS),
    SWIPE_LEFT(SWIPE_STROKE_MS),
    SWIPE_RIGHT(SWIPE_STROKE_MS),
    CUSTOM_SWIPE(SWIPE_STROKE_MS),

    DRAG(DRAG_STROKE_MS),
    HOLD_AND_DRAG(DRAG_STROKE_MS),

    SCROLL_UP(SCROLL_STROKE_MS),
    SCROLL_DOWN(SCROLL_STROKE_MS),
    SCROLL_LEFT(SCROLL_STROKE_MS),
    SCROLL_RIGHT(SCROLL_STROKE_MS),

    PINCH_IN(PINCH_STROKE_MS),
    PINCH_OUT(PINCH_STROKE_MS);

    /** When each press starts, relative to the first. Only a double tap presses twice. */
    val pressStartTimesMs: List<Long>
        get() = if (this == DOUBLE_TAP) {
            listOf(0L, strokeDurationMs + DOUBLE_TAP_INTERVAL_MS)
        } else {
            listOf(0L)
        }

    /**
     * Checks if this gesture type is a scroll gesture.
     *
     * Scroll gestures are content navigation gestures that should always use
     * single-finger input for optimal accessibility and user experience.
     *
     * @return true if this is a scroll gesture, false otherwise
     */
    fun isScrollGesture(): Boolean {
        return when (this) {
            SCROLL_UP, SCROLL_DOWN, SCROLL_LEFT, SCROLL_RIGHT -> true
            else -> false
        }
    }

    companion object {
        /** Gap between the end of a double tap's first press and the start of its second. */
        const val DOUBLE_TAP_INTERVAL_MS = 250L

        /** Returns the gesture type stored as [name], or null when this version does not know it. */
        fun fromName(name: String): GestureType? = entries.firstOrNull { it.name == name }
    }
}
