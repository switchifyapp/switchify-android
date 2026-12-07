package com.enaboapps.switchify.service.menu.structure

/**
 * Menu item identifiers. Menus themselves are identified by [MenuId].
 */
object MenuConstants {
    /**
     * Menu item identifiers organized by menu
     */
    object ItemIds {
        /**
         * Menu-wide navigation / manipulator items (close, prev/next page, etc.)
         * rendered outside the per-menu content (in the menu page's nav row).
         */
        object Navigation {
            const val CLOSE_MENU = "close_menu"
            const val PREV_PAGE = "prevPage"
            const val NEXT_PAGE = "nextPage"
        }

        /**
         * Main menu items
         */
        object Main {
            const val SYS_BACK = "sys_back"
            const val SYS_HOME = "sys_home"
            const val SCAN_KEYBOARD = "scan_keyboard"
            const val TAP = "tap"
            const val GESTURES = "gestures"
            const val SCROLL = "scroll"
            const val FAVOURITE_APPS = "favourite_apps"
            const val SWITCH_PROFILE = "switch_profile"
            const val GESTURE_PATTERNS = "gesture_patterns"
            const val DEVICE = "device"
            const val SETTINGS = "settings"
            const val MEDIA_CONTROL = "media_control"
            const val EDIT = "edit"
            const val AI = "ai"
            const val PAUSE = "pause"
            const val MEDIA_PLAY_PAUSE = "media_play_pause"
            const val ACCESSIBILITY_ACTIONS = "accessibility_actions"
        }

        /**
         * AI submenu items
         */
        object Ai {
            const val REPLY_DRAFTER = "reply_drafter"
            const val SCREEN_HIGHLIGHTS = "screen_highlights"
        }

        /**
         * Settings menu items
         */
        object Settings {
            const val SWITCH_TO_ITEM_SCAN = "switch_to_item_scan"
            const val SWITCH_TO_RADAR = "switch_to_radar"
            const val SWITCH_TO_POINT_SCAN = "switch_to_point_scan"
            const val TOGGLE_GROUP_SCAN = "toggle_group_scan"
            const val TOGGLE_GESTURE_LOCK_REARM = "toggle_gesture_lock_rearm"
            const val TOGGLE_GESTURE_REPEAT = "toggle_gesture_repeat"
        }

        /**
         * Edit menu items
         */
        object Edit {
            const val CUT = "cut"
            const val COPY = "copy"
            const val PASTE = "paste"
        }

        /**
         * Media control menu items
         */
        object Media {
            const val PLAY_PAUSE = "play_pause"
            const val PREVIOUS_TRACK = "previous_track"
            const val NEXT_TRACK = "next_track"
            const val VOLUME_CONTROL = "volume_control"
        }

        /**
         * Scroll menu items
         */
        object Scroll {
            const val SCROLL_UP = "scroll_up"
            const val SCROLL_DOWN = "scroll_down"
            const val SCROLL_LEFT = "scroll_left"
            const val SCROLL_RIGHT = "scroll_right"
        }

        /**
         * Device menu items
         */
        object Device {
            const val RECENT_APPS = "recent_apps"
            const val NOTIFICATIONS = "notifications"
            const val OPEN_ASSISTANT = "open_assistant"
            const val QUICK_SETTINGS = "quick_settings"
            const val LOCK_SCREEN = "lock_screen"
            const val POWER_DIALOG = "power_dialog"
            const val TAKE_SCREENSHOT = "take_screenshot"
            const val VOLUME_CONTROL = "volume_control"
        }

        /**
         * Volume control menu items
         */
        object Volume {
            const val VOLUME_UP = "volume_up"
            const val VOLUME_DOWN = "volume_down"
            const val FULL_VOLUME = "full_volume"
            const val MUTE = "mute"
            const val HALF_VOLUME = "half_volume"
        }

        /**
         * Gesture menu items
         */
        object Gestures {
            const val TAP_GESTURES = "tap_gestures"
            const val SWIPE_GESTURES = "swipe_gestures"
            const val DRAG = "drag"
            const val HOLD_AND_DRAG = "hold_and_drag"
            const val PINCH_GESTURES = "pinch_gestures"
            const val FINGER_MODE = "finger_mode"
            const val TOGGLE_GESTURE_LOCK = "toggle_gesture_lock"
        }

        /**
         * Tap gestures menu items
         */
        object TapGestures {
            const val TAP = "tap"
            const val DOUBLE_TAP = "double_tap"
            const val TAP_AND_HOLD = "tap_and_hold"
            const val TOGGLE_GESTURE_LOCK = "toggle_gesture_lock"
        }

        /**
         * Tap and hold submenu items
         */
        object TapAndHold {
            const val TAP_AND_HOLD_0_5S = "tap_and_hold_0_5s"
            const val TAP_AND_HOLD_1S = "tap_and_hold_1s"
            const val TAP_AND_HOLD_2S = "tap_and_hold_2s"
            const val TAP_AND_HOLD_3S = "tap_and_hold_3s"
            const val TAP_AND_HOLD_5S = "tap_and_hold_5s"
            const val TAP_AND_HOLD_10S = "tap_and_hold_10s"
        }

        /**
         * Swipe gestures menu items
         */
        object SwipeGestures {
            const val SWIPE_UP = "swipe_up"
            const val SWIPE_DOWN = "swipe_down"
            const val SWIPE_LEFT = "swipe_left"
            const val SWIPE_RIGHT = "swipe_right"
            const val CUSTOM_SWIPE = "custom_swipe"
            const val TOGGLE_GESTURE_LOCK = "toggle_gesture_lock"
        }

        /**
         * Pinch gestures menu items
         */
        object PinchGestures {
            const val PINCH_IN = "pinch_in"
            const val PINCH_OUT = "pinch_out"
            const val TOGGLE_GESTURE_LOCK = "toggle_gesture_lock"
        }
    }
}
