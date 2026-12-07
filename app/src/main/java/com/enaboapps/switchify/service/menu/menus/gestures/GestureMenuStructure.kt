package com.enaboapps.switchify.service.menu.menus.gestures

import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.gestures.GestureManager
import com.enaboapps.switchify.service.gestures.GesturePatternRecorder
import com.enaboapps.switchify.service.gestures.data.GestureData
import com.enaboapps.switchify.service.gestures.patterns.store.GesturePatternStore
import com.enaboapps.switchify.service.gestures.data.GestureType
import com.enaboapps.switchify.service.gestures.placement.FingerMode
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.MenuManager
import com.enaboapps.switchify.service.menu.structure.MenuItemRegistry
import com.enaboapps.switchify.service.window.MessageSeverity
import com.enaboapps.switchify.service.window.ServiceMessageHUD
import com.enaboapps.switchify.service.utils.DeviceLockObserver
import com.enaboapps.switchify.service.menu.structure.MenuId

class GestureMenuStructure(private val accessibilityService: SwitchifyAccessibilityService) {
    val tapMenuItem: MenuItem? = MenuItemRegistry.getDefinition(MenuId.TAP_GESTURES, "tap")?.let { def ->
        MenuItem(
            definition = def,
            action = { GestureManager.instance.performTap() }
        )
    }

    val toggleGestureLockMenuItem: MenuItem? = MenuItemRegistry.getDefinition(MenuId.TAP_GESTURES, "toggle_gesture_lock")?.let { def ->
        MenuItem(
            definition = def,
            closeOnSelect = false,
            action = { GestureManager.instance.toggleGestureLock() }
        )
    }

    fun buildTapGesturesItems(): List<MenuItem> = listOfNotNull(
        tapMenuItem,
        MenuItemRegistry.getDefinition(MenuId.TAP_GESTURES, "double_tap")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performDoubleTap() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.TAP_GESTURES, "tap_and_hold")?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(MenuId.TAP_AND_HOLD) }
            )
        },
        toggleGestureLockMenuItem
    )

    fun buildTapAndHoldGesturesItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.TAP_AND_HOLD, "tap_and_hold_0_5s")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performTapAndHold(duration = GestureData.TAP_AND_HOLD_0_5S_DURATION, gestureType = GestureType.TAP_AND_HOLD_0_5S) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.TAP_AND_HOLD, "tap_and_hold_1s")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performTapAndHold(duration = GestureData.TAP_AND_HOLD_1S_DURATION, gestureType = GestureType.TAP_AND_HOLD_1S) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.TAP_AND_HOLD, "tap_and_hold_2s")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performTapAndHold(duration = GestureData.TAP_AND_HOLD_2S_DURATION, gestureType = GestureType.TAP_AND_HOLD_2S) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.TAP_AND_HOLD, "tap_and_hold_3s")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performTapAndHold(duration = GestureData.TAP_AND_HOLD_3S_DURATION, gestureType = GestureType.TAP_AND_HOLD_3S) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.TAP_AND_HOLD, "tap_and_hold_5s")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performTapAndHold(duration = GestureData.TAP_AND_HOLD_5S_DURATION, gestureType = GestureType.TAP_AND_HOLD_5S) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.TAP_AND_HOLD, "tap_and_hold_10s")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performTapAndHold(duration = GestureData.TAP_AND_HOLD_10S_DURATION, gestureType = GestureType.TAP_AND_HOLD_10S) }
            )
        }
    )

    fun buildGesturesItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.GESTURES, "tap_gestures")?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(MenuId.TAP_GESTURES) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.GESTURES, "swipe_gestures")?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(MenuId.SWIPE_GESTURES) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.GESTURES, "drag")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.startDragGesture() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.GESTURES, "hold_and_drag")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.startHoldAndDragGesture() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.GESTURES, "pinch_gestures")?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(MenuId.PINCH_GESTURES) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.GESTURES, "finger_mode")?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(MenuId.FINGER_MODE) }
            )
        },
        toggleGestureLockMenuItem
    )

    /**
     * Start, save or cancel recording, depending on [GesturePatternRecorder] state.
     */
    fun buildGesturePatternsItems(): List<MenuItem> = listOfNotNull(
        if (GesturePatternRecorder.isRecording() && GesturePatternRecorder.getRecordedGestureCount() > 0) {
            MenuItem(
                id = "save_recording",
                labelResource = R.string.save_recording,
                descriptionResource = R.string.menu_item_save_recording_description,
                drawableId = R.drawable.ic_save_recording,
                action = { GesturePatternRecorder.saveRecording(accessibilityService, accessibilityService.getServiceScope()) }
            )
        } else if (!GesturePatternRecorder.isRecording()) {
            MenuItem(
                id = "start_recording",
                labelResource = R.string.start_recording,
                descriptionResource = R.string.menu_item_start_recording_description,
                drawableId = R.drawable.ic_start_recording,
                action = { GesturePatternRecorder.startRecording(accessibilityService) }
            )
        } else null,
        if (GesturePatternRecorder.isRecording()) {
            MenuItem(
                id = "cancel_recording",
                labelResource = R.string.cancel_recording,
                descriptionResource = R.string.menu_item_cancel_recording_description,
                drawableId = R.drawable.ic_cancel_recording,
                action = { GesturePatternRecorder.cancelRecording() }
            )
        } else null
    )

    fun buildSwipeGesturesItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.SWIPE_GESTURES, "swipe_up")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SWIPE_UP) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.SWIPE_GESTURES, "swipe_down")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SWIPE_DOWN) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.SWIPE_GESTURES, "swipe_left")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SWIPE_LEFT) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.SWIPE_GESTURES, "swipe_right")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SWIPE_RIGHT) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.SWIPE_GESTURES, "custom_swipe")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.startCustomSwipe() }
            )
        },
        toggleGestureLockMenuItem
    )

    fun buildPinchGesturesItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.PINCH_GESTURES, "pinch_in")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performPinch(GestureType.PINCH_IN) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.PINCH_GESTURES, "pinch_out")?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performPinch(GestureType.PINCH_OUT) }
            )
        },
        toggleGestureLockMenuItem
    )

    fun buildCustomGestureConfirmationItems(): List<MenuItem> = listOf(
        MenuItem(
            id = "confirm",
            labelResource = R.string.menu_item_confirm,
            descriptionResource = R.string.menu_item_confirm_description,
            drawableId = R.drawable.ic_confirm,
            action = { GestureManager.instance.endLinearGesture() }
        ),
        MenuItem(
            id = "reselect",
            labelResource = R.string.menu_item_reselect,
            descriptionResource = R.string.menu_item_reselect_description,
            drawableId = R.drawable.ic_reselect,
            action = {
                // Do nothing for reselect action
            }
        ),
        MenuItem(
            id = "cancel",
            labelResource = R.string.menu_item_cancel,
            descriptionResource = R.string.menu_item_cancel_description,
            drawableId = R.drawable.ic_cancel,
            action = { GestureManager.instance.cancelLinearGesture() }
        )
    )

    /**
     * Finger mode selection.
     *
     * This menu allows users to select between different finger modes for the
     * multi-finger gesture system. The selected mode affects how many fingers
     * are used for gesture execution across all gesture types (except zoom).
     */
    fun buildFingerModeItems(): List<MenuItem> = listOf(
        MenuItem(
            id = "one_finger_mode",
            labelResource = R.string.menu_item_one_finger,
            descriptionResource = R.string.finger_mode_description_one,
            drawableId = R.drawable.ic_one_finger,
            closeOnSelect = false, // Keep menu open to show feedback
            action = {
                GestureManager.instance.setFingerMode(FingerMode.ONE)
                ServiceMessageHUD.instance.showMessage(
                    R.string.finger_mode_changed,
                    arrayOf(FingerMode.ONE.getDisplayName(accessibilityService)),
                    ServiceMessageHUD.MessageType.DISAPPEARING,
                    severity = MessageSeverity.Success
                )
            }
        ),
        MenuItem(
            id = "two_finger_mode",
            labelResource = R.string.menu_item_two_fingers,
            descriptionResource = R.string.finger_mode_description_two,
            drawableId = R.drawable.ic_two_finger,
            closeOnSelect = false, // Keep menu open to show feedback
            action = {
                GestureManager.instance.setFingerMode(FingerMode.TWO)
                ServiceMessageHUD.instance.showMessage(
                    R.string.finger_mode_changed,
                    arrayOf(FingerMode.TWO.getDisplayName(accessibilityService)),
                    ServiceMessageHUD.MessageType.DISAPPEARING,
                    severity = MessageSeverity.Success
                )
            }
        ),
        MenuItem(
            id = "three_finger_mode",
            labelResource = R.string.menu_item_three_fingers,
            descriptionResource = R.string.finger_mode_description_three,
            drawableId = R.drawable.ic_three_finger,
            closeOnSelect = false, // Keep menu open to show feedback
            action = {
                GestureManager.instance.setFingerMode(FingerMode.THREE)
                ServiceMessageHUD.instance.showMessage(
                    R.string.finger_mode_changed,
                    arrayOf(FingerMode.THREE.getDisplayName(accessibilityService)),
                    ServiceMessageHUD.MessageType.DISAPPEARING,
                    severity = MessageSeverity.Success
                )
            }
        ),
        MenuItem(
            id = "four_finger_mode",
            labelResource = R.string.menu_item_four_fingers,
            descriptionResource = R.string.finger_mode_description_four,
            drawableId = R.drawable.ic_four_finger,
            closeOnSelect = false, // Keep menu open to show feedback
            action = {
                GestureManager.instance.setFingerMode(FingerMode.FOUR)
                ServiceMessageHUD.instance.showMessage(
                    R.string.finger_mode_changed,
                    arrayOf(FingerMode.FOUR.getDisplayName(accessibilityService)),
                    ServiceMessageHUD.MessageType.DISAPPEARING,
                    severity = MessageSeverity.Success
                )
            }
        ),
        MenuItem(
            id = "five_finger_mode",
            labelResource = R.string.menu_item_five_fingers,
            descriptionResource = R.string.finger_mode_description_five,
            drawableId = R.drawable.ic_five_finger,
            closeOnSelect = false, // Keep menu open to show feedback
            action = {
                GestureManager.instance.setFingerMode(FingerMode.FIVE)
                ServiceMessageHUD.instance.showMessage(
                    R.string.finger_mode_changed,
                    arrayOf(FingerMode.FIVE.getDisplayName(accessibilityService)),
                    ServiceMessageHUD.MessageType.DISAPPEARING,
                    severity = MessageSeverity.Success
                )
            }
        )
    )
} 

/** The user's saved gesture patterns, each run from its own menu item. */
suspend fun loadGesturePatternItems(accessibilityService: SwitchifyAccessibilityService): List<MenuItem> {
    if (!DeviceLockObserver.isUserUnlocked(accessibilityService)) return emptyList()
    return GesturePatternStore(accessibilityService).getPatterns().map { pattern ->
        MenuItem(
            id = pattern.id,
            userProvidedText = pattern.name,
            descriptionResource = R.string.menu_item_run_gesture_pattern_description,
            action = { pattern.execute() }
        )
    }
}
