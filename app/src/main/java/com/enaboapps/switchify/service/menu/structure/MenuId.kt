package com.enaboapps.switchify.service.menu.structure

import androidx.annotation.StringRes
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.menus.actions.accessibilityActionsLinkItems
import com.enaboapps.switchify.service.menu.menus.ai.AiMenuStructure
import com.enaboapps.switchify.service.menu.menus.edit.EditMenuStructure
import com.enaboapps.switchify.service.menu.menus.favouriteapps.favouriteAppItems
import com.enaboapps.switchify.service.menu.menus.gestures.GestureMenuStructure
import com.enaboapps.switchify.service.menu.menus.gestures.loadGesturePatternItems
import com.enaboapps.switchify.service.menu.menus.main.MainMenuStructure
import com.enaboapps.switchify.service.menu.menus.media.MediaMenuStructure
import com.enaboapps.switchify.service.menu.menus.scroll.ScrollMenuStructure
import com.enaboapps.switchify.service.menu.menus.settings.SettingsMenuStructure
import com.enaboapps.switchify.service.menu.menus.switchprofiles.loadSwitchProfileItems
import com.enaboapps.switchify.service.menu.menus.system.SystemMenuStructure

/**
 * Every switch-user menu, and everything that is known about it before it is opened.
 *
 * @property storedId Persisted in the menu customization database, stats and logs.
 *   Existing users' customizations are keyed by it, so it must never change.
 * @property titleResource Title shown above the open menu and in stats, or null for no title.
 * @property customizationLabelResource Name shown on the Menu Customization screen,
 *   or null when the user cannot customize the menu.
 * @property showsNavigation Whether the back and close items are shown.
 * @property itemDefinitions Metadata for the items users can reorder, hide, or add elsewhere.
 * @property buildItems Builds the menu's static items from current state, or null when
 *   the menu needs arguments and is opened by a dedicated [com.enaboapps.switchify.service.menu.MenuManager] function.
 * @property buildLeadingItems Contextual items pinned ahead of the user's ordering.
 * @property loadDynamicItems Loads items from storage after the menu opens.
 */
enum class MenuId(
    val storedId: String,
    @StringRes val titleResource: Int?,
    @StringRes val customizationLabelResource: Int? = null,
    val showsNavigation: Boolean = true,
    val itemDefinitions: () -> List<MenuItemDefinition> = { emptyList() },
    val buildItems: ((SwitchifyAccessibilityService) -> List<MenuItem>)?,
    val buildLeadingItems: (SwitchifyAccessibilityService) -> List<MenuItem> = { emptyList() },
    val loadDynamicItems: (suspend (SwitchifyAccessibilityService) -> List<MenuItem>)? = null
) {
    MAIN(
        storedId = "main_menu",
        titleResource = R.string.menu_title_main,
        customizationLabelResource = R.string.menu_title_main,
        itemDefinitions = MenuItemRegistry::getMainMenuDefinitions,
        buildItems = { MainMenuStructure(it).buildItems() },
        buildLeadingItems = ::accessibilityActionsLinkItems
    ),
    DEVICE(
        storedId = "device_menu",
        titleResource = R.string.menu_title_device,
        customizationLabelResource = R.string.menu_title_device,
        itemDefinitions = MenuItemRegistry::getDeviceMenuDefinitions,
        buildItems = { SystemMenuStructure(it).buildDeviceItems() }
    ),
    VOLUME_CONTROL(
        storedId = "volume_control_menu",
        titleResource = R.string.menu_title_volume_control,
        customizationLabelResource = R.string.action_volume_control,
        itemDefinitions = MenuItemRegistry::getVolumeControlMenuDefinitions,
        buildItems = { SystemMenuStructure(it).buildVolumeControlItems() }
    ),
    GESTURES(
        storedId = "gestures_menu",
        titleResource = R.string.menu_title_gestures,
        customizationLabelResource = R.string.menu_title_gestures,
        itemDefinitions = MenuItemRegistry::getGesturesMenuDefinitions,
        buildItems = { GestureMenuStructure(it).buildGesturesItems() }
    ),
    TAP_GESTURES(
        storedId = "tap_gestures_menu",
        titleResource = R.string.menu_title_tap,
        customizationLabelResource = R.string.menu_title_tap,
        itemDefinitions = MenuItemRegistry::getTapGesturesMenuDefinitions,
        buildItems = { GestureMenuStructure(it).buildTapGesturesItems() }
    ),
    TAP_AND_HOLD(
        storedId = "tap_and_hold_menu",
        titleResource = R.string.menu_title_tap_and_hold,
        customizationLabelResource = R.string.menu_title_tap_and_hold,
        itemDefinitions = MenuItemRegistry::getTapAndHoldGesturesMenuDefinitions,
        buildItems = { GestureMenuStructure(it).buildTapAndHoldGesturesItems() }
    ),
    SWIPE_GESTURES(
        storedId = "swipe_gestures_menu",
        titleResource = R.string.menu_title_swipe,
        customizationLabelResource = R.string.menu_title_swipe,
        itemDefinitions = MenuItemRegistry::getSwipeGesturesMenuDefinitions,
        buildItems = { GestureMenuStructure(it).buildSwipeGesturesItems() }
    ),
    PINCH_GESTURES(
        storedId = "pinch_gestures_menu",
        titleResource = R.string.menu_title_pinch,
        customizationLabelResource = R.string.menu_title_pinch,
        itemDefinitions = MenuItemRegistry::getPinchGesturesMenuDefinitions,
        buildItems = { GestureMenuStructure(it).buildPinchGesturesItems() }
    ),
    SCROLL(
        storedId = "scroll_menu",
        titleResource = R.string.menu_title_scroll,
        customizationLabelResource = R.string.menu_title_scroll,
        itemDefinitions = MenuItemRegistry::getScrollMenuDefinitions,
        buildItems = { ScrollMenuStructure(it).buildItems() }
    ),
    MEDIA_CONTROL(
        storedId = "media_control_menu",
        titleResource = R.string.menu_title_media_control,
        customizationLabelResource = R.string.menu_title_media,
        itemDefinitions = MenuItemRegistry::getMediaControlMenuDefinitions,
        buildItems = { MediaMenuStructure().buildItems() }
    ),
    EDIT(
        storedId = "edit_menu",
        titleResource = R.string.menu_title_edit,
        customizationLabelResource = R.string.menu_title_edit,
        itemDefinitions = MenuItemRegistry::getEditMenuDefinitions,
        buildItems = { EditMenuStructure().buildItems() }
    ),
    SETTINGS(
        storedId = "settings_menu",
        titleResource = R.string.menu_title_settings,
        itemDefinitions = MenuItemRegistry::getSettingsMenuDefinitions,
        buildItems = { SettingsMenuStructure(it).buildItems() }
    ),
    AI(
        storedId = "ai_menu",
        titleResource = R.string.menu_title_ai,
        itemDefinitions = MenuItemRegistry::getAiMenuDefinitions,
        buildItems = { AiMenuStructure(it).buildItems() }
    ),
    FAVOURITE_APPS(
        storedId = "favourite_apps_menu",
        titleResource = R.string.menu_title_favourite_apps,
        buildItems = { emptyList() },
        loadDynamicItems = { favouriteAppItems(it) }
    ),
    SWITCH_PROFILES(
        storedId = "switch_profiles_menu",
        titleResource = R.string.screen_title_switch_profiles,
        buildItems = { emptyList() },
        loadDynamicItems = ::loadSwitchProfileItems
    ),
    SWITCH_PROFILE_CONFIRMATION(
        storedId = "switch_profile_confirmation_menu",
        titleResource = R.string.switch_profile_confirmation_title,
        showsNavigation = false,
        buildItems = null
    ),
    GESTURE_PATTERNS(
        storedId = "gesture_patterns_menu",
        titleResource = R.string.gesture_patterns_title,
        buildItems = { GestureMenuStructure(it).buildGesturePatternsItems() },
        loadDynamicItems = ::loadGesturePatternItems
    ),
    FINGER_MODE(
        storedId = "finger_mode_menu",
        titleResource = R.string.menu_item_finger_mode,
        buildItems = { GestureMenuStructure(it).buildFingerModeItems() }
    ),
    CUSTOM_GESTURE_CONFIRMATION(
        storedId = "custom_gesture_confirmation_menu",
        titleResource = null,
        showsNavigation = false,
        buildItems = { GestureMenuStructure(it).buildCustomGestureConfirmationItems() }
    ),
    ACCESSIBILITY_ACTIONS(
        storedId = "accessibility_actions_menu",
        titleResource = R.string.menu_title_accessibility_actions,
        buildItems = null
    );

    /** The menu's name on the Menu Customization screen. Only valid for [customizable] menus. */
    @get:StringRes
    val customizationLabel: Int
        get() = checkNotNull(customizationLabelResource) { "$storedId is not customizable" }

    companion object {
        /** Menus offered on the Menu Customization screen, in the order shown there. */
        val customizable: List<MenuId> = entries.filter { it.customizationLabelResource != null }

        fun fromStoredId(storedId: String?): MenuId? = entries.firstOrNull { it.storedId == storedId }
    }
}
