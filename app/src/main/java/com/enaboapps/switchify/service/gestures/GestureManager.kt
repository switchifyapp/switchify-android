package com.enaboapps.switchify.service.gestures

import android.graphics.PointF
import android.util.Log
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.gestures.data.GestureData
import com.enaboapps.switchify.service.gestures.data.GestureType
import com.enaboapps.switchify.service.gestures.execution.GestureDispatcher
import com.enaboapps.switchify.service.gestures.execution.GestureExecutionPolicy
import com.enaboapps.switchify.service.gestures.execution.GesturePathBuilder
import com.enaboapps.switchify.service.gestures.patterns.GesturePatternManager
import com.enaboapps.switchify.service.gestures.placement.FingerMode
import com.enaboapps.switchify.service.gestures.placement.FingerModePreferences
import com.enaboapps.switchify.service.gestures.placement.FingerPlacement
import com.enaboapps.switchify.service.gestures.placement.FingerPlacementAlgorithm
import com.enaboapps.switchify.service.gestures.visuals.GestureVisualManager
import com.enaboapps.switchify.service.gestures.visuals.GestureVisualManagerRole
import com.enaboapps.switchify.service.gestures.visuals.GestureTargetIndicatorController
import com.enaboapps.switchify.service.techniques.nodes.NodeExaminer
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger

/**
 * Central facade for the entire gesture system, orchestrating all gesture operations.
 *
 * Architecture:
 * - Acts as the primary entry point for all gesture requests from the UI layer
 * - Delegates to specialized components for different aspects of gesture handling
 * - Integrates unified execution pipeline with visual feedback and state management
 *
 * Key Components:
 * - GestureDispatcher: Unified gesture dispatch with error handling and callbacks
 * - LinearGesturePerformer: Two-phase linear gesture handling (start/end)
 * - GestureVisualManager: Visual feedback coordination for gesture actions
 * - GesturePathBuilder: Standardized gesture path creation using factory pattern
 * - GestureStateManager: Centralized state tracking across all gesture operations
 *
 * Design Patterns:
 * - Singleton: Single instance manages all gesture operations
 * - Facade: Simplifies complex gesture subsystem interactions
 * - Strategy: Different gesture types handled by specialized performers
 * - Factory: GesturePathBuilder creates appropriate gesture descriptions
 *
 * Thread Safety:
 * - All gesture operations are coordinated through thread-safe GestureStateManager
 * - Visual feedback and timing operations use coroutines with proper synchronization
 * - Android accessibility service callbacks are handled on main thread
 */
class GestureManager private constructor() {
    companion object {
        val instance: GestureManager by lazy { GestureManager() }
    }

    /** Everything [setup] builds for one service session; [release] drops it. */
    private class GestureSession(
        val accessibilityService: SwitchifyAccessibilityService,
        val preferenceManager: PreferenceManager,
        val linearGesturePerformer: LinearGesturePerformer,
        val gestureVisualManager: GestureVisualManager,
        val gestureDispatcher: GestureDispatcher
    ) {
        fun release() {
            linearGesturePerformer.release()
            gestureVisualManager.release()
        }
    }

    private var session: GestureSession? = null
    private val accessibilityService get() = session?.accessibilityService
    private val preferenceManager get() = session?.preferenceManager
    private val linearGesturePerformer get() = session?.linearGesturePerformer
    private val fingerPlacementAlgorithm: FingerPlacementAlgorithm = FingerPlacementAlgorithm()

    /**
     * Initializes the complete gesture system architecture with all required components.
     *
     * This method establishes the unified execution pipeline that consolidates:
     * - Gesture dispatch operations through GestureDispatcher
     * - Visual feedback coordination via GestureVisualManager
     * - Linear gesture handling through LinearGesturePerformer
     * - Pattern recording and gesture lock through GestureLockManager
     * - Auto-scroll functionality for repetitive gestures
     *
     * Initialization Order:
     * 1. Core service dependencies (accessibility service, preferences)
     * 2. Unified execution pipeline components (dispatcher)
     * 3. Specialized gesture performers (linear, visual, auto-scroll)
     * 4. Pattern recording and gesture lock systems
     *
     * @param accessibilityService The SwitchifyAccessibilityService providing Android accessibility APIs
     */
    fun setup(
        accessibilityService: SwitchifyAccessibilityService,
        gestureTargetIndicator: GestureTargetIndicatorController
    ) {
        // Release first: visual managers register their state listener by role, so
        // releasing the old session after building the new one would unregister it.
        release()
        AutoScrollManager.getInstance().init(accessibilityService)
        GesturePatternManager.init(accessibilityService)

        session = GestureSession(
            accessibilityService = accessibilityService,
            preferenceManager = PreferenceManager(accessibilityService),
            linearGesturePerformer = LinearGesturePerformer(
                accessibilityService,
                GestureLockManager.instance,
                gestureTargetIndicator
            ),
            gestureVisualManager = GestureVisualManager(
                accessibilityService,
                GestureVisualManagerRole.GESTURE_MANAGER
            ),
            gestureDispatcher = GestureDispatcher(accessibilityService)
        )
        GestureLockManager.instance.init(accessibilityService)
        GestureRepeatManager.instance.init(accessibilityService)
    }

    /**
     * Releases the performers, visuals and service reference built by [setup].
     * Gestures are ignored until the next [setup].
     */
    fun release() {
        session?.release()
        session = null
    }

    /**
     * Intelligent point selection that optionally snaps to nearby accessible nodes.
     *
     * This method implements assisted selection, a key accessibility feature that:
     * - Analyzes the current gesture point from GesturePoint.getPoint()
     * - When enabled, uses NodeExaminer to find the closest accessible UI element
     * - Snaps the gesture target to the center of the closest node for better accuracy
     * - Falls back to raw point coordinates when assisted selection is disabled
     *
     * Benefits:
     * - Improves gesture accuracy for users with motor impairments
     * - Reduces need for precise targeting on small UI elements
     * - Maintains compatibility with existing gesture workflows
     *
     * @return PointF representing the optimized gesture target coordinates
     */
    private fun getAssistedCurrentPoint(): PointF {
        return if (preferenceManager?.getBooleanValue(PreferenceManager.PREFERENCE_KEY_ASSISTED_SELECTION) == true) {
            NodeExaminer.getClosestNodeToPoint(GesturePoint.getPoint())
        } else {
            GesturePoint.getPoint()
        }
    }

    /**
     * Gets the current finger mode preference from user settings.
     *
     * @return Current FingerMode setting, defaults to ONE if not set
     */
    private fun getCurrentFingerMode(): FingerMode {
        return preferenceManager?.let { pm ->
            FingerModePreferences.getCurrentFingerMode(pm)
        } ?: FingerMode.getDefault()
    }

    /**
     * Taps once at ([x], [y]), or at the current point when no coordinates are given.
     *
     * @param overrideFingerMode Finger mode to use instead of the preference, for pattern playback
     */
    fun performTap(x: Int? = null, y: Int? = null, overrideFingerMode: FingerMode? = null) {
        performPressGesture(PressGesture.TAP, GestureType.TAP, x, y, overrideFingerMode)
    }

    /**
     * Taps twice at ([x], [y]), or at the current point when no coordinates are given.
     *
     * @param overrideFingerMode Finger mode to use instead of the preference, for pattern playback
     */
    fun performDoubleTap(x: Int? = null, y: Int? = null, overrideFingerMode: FingerMode? = null) {
        performPressGesture(PressGesture.DOUBLE_TAP, GestureType.DOUBLE_TAP, x, y, overrideFingerMode)
    }

    /**
     * Presses and holds at ([x], [y]), or at the current point when no coordinates are given,
     * for the duration of [holdType].
     *
     * @param holdType One of the TAP_AND_HOLD_* gesture types
     * @param overrideFingerMode Finger mode to use instead of the preference, for pattern playback
     */
    fun performTapAndHold(
        holdType: GestureType,
        x: Int? = null,
        y: Int? = null,
        overrideFingerMode: FingerMode? = null
    ) {
        performPressGesture(PressGesture.TAP_AND_HOLD, holdType, x, y, overrideFingerMode)
    }

    private enum class PressGesture(val failureReason: String, val logLabel: String) {
        TAP("perform_tap_exception", "tap"),
        DOUBLE_TAP("perform_double_tap_exception", "double tap"),
        TAP_AND_HOLD("perform_tap_and_hold_exception", "tap and hold")
    }

    /**
     * Places the fingers for the user's finger mode (or [overrideFingerMode]), shows the
     * feedback for [pressGesture] and dispatches every finger pressing together.
     */
    private fun performPressGesture(
        pressGesture: PressGesture,
        gestureType: GestureType,
        x: Int?,
        y: Int?,
        overrideFingerMode: FingerMode?
    ) {
        try {
            val activeSession = session ?: return
            val targetPoint = if (x != null && y != null) {
                PointF(x.toFloat(), y.toFloat())
            } else {
                getAssistedCurrentPoint()
            }

            val effectiveFingerMode = overrideFingerMode ?: getCurrentFingerMode()
            val fingerPlacement = fingerPlacementAlgorithm.calculateFingerPlacement(
                gestureType = gestureType,
                targetPoint = targetPoint,
                userFingerMode = effectiveFingerMode,
                screenBounds = FingerPlacementAlgorithm.screenBounds(activeSession.accessibilityService)
            )

            Log.d(
                "GestureManager",
                "${pressGesture.logLabel} placement: ${fingerPlacement.getDescription()}"
            )
            showPressFeedback(activeSession.gestureVisualManager, pressGesture, gestureType, fingerPlacement)

            val gestureDescription = GesturePathBuilder.createPressPath(
                gestureType,
                fingerPlacement.fingerPoints
            )
            val gestureData = GestureData(
                gestureType = gestureType,
                startPoint = fingerPlacement.primaryPoint,
                endPoint = null,
                fingerCount = fingerPlacement.fingerCount,
                fingerMode = effectiveFingerMode
            )
            activeSession.gestureDispatcher.dispatch(gestureDescription, gestureType, gestureData)
        } catch (e: Exception) {
            Logger.log(
                LogEvent.GestureDispatchFailed,
                data = mapOf(
                    "result" to "failure",
                    "reason" to pressGesture.failureReason,
                    "gesture_type" to gestureType.name.lowercase()
                ),
                throwable = e
            )
            Log.e("GestureManager", "Error performing ${pressGesture.logLabel}", e)
        }
    }

    private fun showPressFeedback(
        visualManager: GestureVisualManager,
        pressGesture: PressGesture,
        gestureType: GestureType,
        fingerPlacement: FingerPlacement
    ) {
        if (fingerPlacement.fingerCount > 1) {
            visualManager.showMultiFingerVisual(fingerPlacement, gestureType.strokeDurationMs)
            return
        }
        val x = fingerPlacement.primaryPoint.x.toInt()
        val y = fingerPlacement.primaryPoint.y.toInt()
        when (pressGesture) {
            PressGesture.TAP -> visualManager.showTapRipple(x, y)
            PressGesture.DOUBLE_TAP -> visualManager.showDoubleTapRipple(x, y)
            PressGesture.TAP_AND_HOLD ->
                visualManager.showTapAndHoldRing(x, y, gestureType.strokeDurationMs)
        }
    }

    /**
     * Performs the gesture lock action if the gesture lock is enabled.
     *
     * @return True if a locked gesture action was performed, false otherwise.
     */
    fun performGestureLockAction(): Boolean {
        if (GestureRepeatManager.instance.isRepeatSessionActive()) return false
        if (isGestureLockEnabled()) {
            GestureLockManager.instance.getLockedGestureData()?.let { gestureData ->
                gestureData.executeGesture()
                return true
            }
        }
        return false
    }

    /**
     * Toggles the gesture lock on or off.
     */
    fun toggleGestureLock() {
        GestureLockManager.instance.toggleGestureLock()
    }

    /**
     * Checks if the gesture lock is currently enabled.
     *
     * @return True if the gesture lock is enabled, false otherwise.
     */
    fun isGestureLockEnabled(): Boolean {
        return GestureLockManager.instance.isGestureLockEngaged() == true
    }

    /**
     * Executes arbitrary custom gestures using the two-phase linear gesture system.
     *
     * This method provides a direct interface to the LinearGesturePerformer for:
     * - Custom gesture implementations not covered by standard gesture methods
     * - Programmatic gesture execution from stored gesture data
     * - Pattern replay functionality from GesturePatternRecorder
     * - Gesture lock execution from GestureLockManager
     *
     * Flow:
     * 1. Initiates gesture using LinearGesturePerformer.startGesture()
     * 2. Immediately completes with LinearGesturePerformer.endGesture()
     * 3. Linear performer handles state management, visual feedback, and dispatch
     *
     * @param gestureData Complete gesture specification including type, start/end points
     * @return True indicating gesture was submitted (not necessarily completed)
     */
    fun performCustomGestureAction(gestureData: GestureData): Boolean {
        // Always use stored finger count for pattern playback accuracy
        val fingerCount = GestureExecutionPolicy.fingerCount(
            gestureData.gestureType,
            gestureData.fingerCount
        )
        linearGesturePerformer?.startGesture(
            gestureData.gestureType,
            fingerCount,
            false,
            gestureData.startPoint
        )
        linearGesturePerformer?.endGesture(gestureData.endPoint)
        return true
    }

    /**
     * Performs a swipe or scroll action with intelligent finger mode selection.
     *
     * Scroll Gesture Override:
     * - All scroll gestures (SCROLL_UP, SCROLL_DOWN, SCROLL_LEFT, SCROLL_RIGHT) are forced
     *   to use single-finger input regardless of user preference or override settings
     * - This ensures optimal scrolling experience and consistency across all scroll operations
     *
     * Swipe Gesture Behavior:
     * - Swipe gestures continue to respect user preference or explicit overrides
     * - Maintains existing flexibility for navigation and interaction gestures
     *
     * @param type The GestureType of the swipe or scroll
     * @param startPoint The starting point of the gesture
     * @param overrideFingerMode Optional finger mode override for pattern playback (ignored for scroll gestures)
     */
    fun performSwipeOrScroll(
        type: GestureType,
        startPoint: PointF? = null,
        overrideFingerMode: FingerMode? = null
    ) {
        val point = startPoint ?: GesturePoint.getPoint()
        if (AutoScrollManager.getInstance()
                .startAutoScroll(
                    GestureData(
                        gestureType = type,
                        startPoint = point,
                        endPoint = null,
                        fingerCount = 1, // AutoScroll uses single-finger by default
                        fingerMode = FingerMode.ONE
                    )
                )
        ) return

        // Enforce single-finger for all scroll gestures
        if (type.isScrollGesture()) {
            // Force single-finger for scroll gestures regardless of user preference or override
            linearGesturePerformer?.startGesture(
                type,
                explicitFingerCount = 1,
                showMessage = false,
                startingPoint = point
            )
        } else if (overrideFingerMode != null) {
            // Use explicit finger mode override for swipe pattern playback
            linearGesturePerformer?.startGesture(type, overrideFingerMode.fingerCount, false, point)
        } else {
            // Use current user preference for normal swipe execution
            linearGesturePerformer?.startGesture(type, startingPoint = point)
        }
        linearGesturePerformer?.endGesture()
    }

    /**
     * Initiates a drag gesture using the two-phase linear gesture system.
     *
     * Drag gestures allow users to move UI elements by:
     * 1. Starting the gesture at the current position
     * 2. Waiting for user confirmation or automatic completion
     * 3. Executing the drag to the final position via endLinearGesture()
     *
     * State Management: Updates GestureStateManager to track active gesture
     */
    fun startDragGesture() {
        linearGesturePerformer?.startGesture(GestureType.DRAG)
    }

    fun startHoldAndDragGesture() {
        linearGesturePerformer?.startGesture(
            GestureType.HOLD_AND_DRAG,
            explicitFingerCount = 1
        )
    }

    /**
     * Initiates a custom swipe gesture for user-defined directions and distances.
     *
     * Custom swipes enable flexible gesture input where:
     * - Start point is determined by current point position
     * - End point is determined by user input or automatic calculation
     * - Direction and distance are not constrained to predefined patterns
     *
     * State Management: Updates GestureStateManager to track active gesture
     */
    fun startCustomSwipe() {
        linearGesturePerformer?.startGesture(GestureType.CUSTOM_SWIPE)
    }

    /**
     * Completes any active linear gesture using the two-phase system.
     *
     * This method:
     * 1. Retrieves current gesture state from GestureStateManager
     * 2. Determines end point (provided or current point position)
     * 3. Executes the complete gesture through LinearGesturePerformer
     * 4. Integrates with unified dispatch pipeline for consistent handling
     *
     * Critical for: drag, hold-and-drag, custom swipe completion
     */
    fun endLinearGesture() {
        Log.d("GestureManager", "endLinearGesture called")
        linearGesturePerformer?.endGesture()
    }

    /**
     * Cancels active linear gesture and resets all related state.
     *
     * Cancellation Process:
     * 1. Stops any in-progress visual feedback
     * 2. Clears gesture state in GestureStateManager
     * 3. Prevents gesture from being executed or recorded
     * 4. Returns system to ready state for next gesture
     *
     * Used when: user changes mind, system error, or conflicting input
     */
    fun cancelLinearGesture() {
        linearGesturePerformer?.cancelGesture()
    }

    /**
     * Checks if a linear gesture is currently being performed.
     *
     * @return True if a linear gesture is being performed, false otherwise.
     */
    fun isPerformingLinearGesture(): Boolean {
        return GestureStateManager.isGestureInProgress()
    }

    /**
     * Performs a pinch action.
     *
     * Note: Pinch gestures are intentionally excluded from the multi-finger system
     * to avoid conflicts with existing pinch-to-zoom mechanics. Pinch gestures
     * maintain their existing two-finger pinch implementation.
     *
     * @param type The type of pinch action to perform.
     * @param startPoint The starting point of the gesture.
     */
    fun performPinch(type: GestureType, startPoint: PointF? = null) {
        val point = startPoint ?: GesturePoint.getPoint()
        GestureCaptureRouter.onGesturePerformed(
            GestureData(
                gestureType = type,
                startPoint = point,
                endPoint = null,
                fingerCount = 2, // Pinch is always 2-finger pinch gesture
                fingerMode = FingerMode.TWO
            )
        )
        accessibilityService?.let {
            PinchGesturePerformer.performPinchAction(type, it, point)
        }
    }

    // Multi-finger gesture system management methods

    /**
     * Sets the finger mode preference for multi-finger gesture execution.
     *
     * This method allows dynamic switching between finger modes without requiring
     * app restart. The setting is immediately applied to all subsequent gesture calls.
     *
     * @param fingerMode The desired finger mode (ONE, TWO, THREE, FOUR, FIVE)
     */
    fun setFingerMode(fingerMode: FingerMode) {
        preferenceManager?.let { pm ->
            val success = FingerModePreferences.setFingerMode(pm, fingerMode)
            if (success) {
                accessibilityService?.let { context ->
                    Log.d(
                        "GestureManager",
                        "Finger mode set to: ${fingerMode.getDisplayName(context)}"
                    )
                }
            } else {
                Log.e("GestureManager", "Failed to set finger mode to: $fingerMode")
            }
        } ?: Log.e("GestureManager", "Cannot set finger mode: PreferenceManager is null")
    }

    /**
     * Gets the current finger mode setting.
     *
     * @return Current finger mode preference
     */
    fun getFingerMode(): FingerMode {
        return getCurrentFingerMode()
    }

    /**
     * Gets available finger modes for UI selection.
     *
     * @return List of all available finger modes
     */
    fun getAvailableFingerModes(): List<FingerMode> {
        return FingerModePreferences.getAllModes()
    }
}
