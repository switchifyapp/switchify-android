package com.enaboapps.switchify.service.menu.structure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuIdTest {

    @Test
    fun storedIdsKeepTheValuesExistingCustomizationsUse() {
        assertEquals(PERSISTED_IDS, MenuId.entries.associateWith { it.storedId })
    }

    @Test
    fun everyStoredIdRoundTrips() {
        MenuId.entries.forEach { assertEquals(it, MenuId.fromStoredId(it.storedId)) }
    }

    @Test
    fun unknownOrMissingStoredIdsResolveToNoMenu() {
        assertNull(MenuId.fromStoredId("retired_menu"))
        assertNull(MenuId.fromStoredId(null))
    }

    @Test
    fun customizableMenusKeepTheirScreenOrder() {
        assertEquals(
            listOf(
                MenuId.MAIN, MenuId.DEVICE, MenuId.VOLUME_CONTROL, MenuId.GESTURES,
                MenuId.TAP_GESTURES, MenuId.TAP_AND_HOLD, MenuId.SWIPE_GESTURES,
                MenuId.PINCH_GESTURES, MenuId.SCROLL, MenuId.MEDIA_CONTROL, MenuId.EDIT
            ),
            MenuId.customizable
        )
    }

    @Test
    fun everyCustomizableMenuHasItemsToCustomize() {
        MenuId.customizable.forEach {
            assertTrue("${it.storedId} has no item definitions", it.itemDefinitions().isNotEmpty())
        }
    }

    @Test
    fun everyMenuWithItemDefinitionsCanResolveItsItemsWhenAddedElsewhere() {
        MenuId.entries.filter { it.itemDefinitions().isNotEmpty() }.forEach {
            assertNotNull("${it.storedId} items would do nothing when added to another menu", it.buildItems)
        }
    }

    private companion object {
        val PERSISTED_IDS = mapOf(
            MenuId.MAIN to "main_menu",
            MenuId.DEVICE to "device_menu",
            MenuId.VOLUME_CONTROL to "volume_control_menu",
            MenuId.GESTURES to "gestures_menu",
            MenuId.TAP_GESTURES to "tap_gestures_menu",
            MenuId.TAP_AND_HOLD to "tap_and_hold_menu",
            MenuId.SWIPE_GESTURES to "swipe_gestures_menu",
            MenuId.PINCH_GESTURES to "pinch_gestures_menu",
            MenuId.SCROLL to "scroll_menu",
            MenuId.MEDIA_CONTROL to "media_control_menu",
            MenuId.EDIT to "edit_menu",
            MenuId.SETTINGS to "settings_menu",
            MenuId.AI to "ai_menu",
            MenuId.FAVOURITE_APPS to "favourite_apps_menu",
            MenuId.SWITCH_PROFILES to "switch_profiles_menu",
            MenuId.SWITCH_PROFILE_CONFIRMATION to "switch_profile_confirmation_menu",
            MenuId.GESTURE_PATTERNS to "gesture_patterns_menu",
            MenuId.FINGER_MODE to "finger_mode_menu",
            MenuId.CUSTOM_GESTURE_CONFIRMATION to "custom_gesture_confirmation_menu",
            MenuId.ACCESSIBILITY_ACTIONS to "accessibility_actions_menu"
        )
    }
}
