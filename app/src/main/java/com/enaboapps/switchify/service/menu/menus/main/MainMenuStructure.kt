package com.enaboapps.switchify.service.menu.menus.main

import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.actions.AudioActionManager
import com.enaboapps.switchify.service.actions.GlobalActionManager
import com.enaboapps.switchify.service.actions.MediaPlaybackState
import com.enaboapps.switchify.service.core.ServiceCore
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.gestures.GesturePoint
import com.enaboapps.switchify.service.keyboard.KeyboardManager
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.MenuManager
import com.enaboapps.switchify.service.menu.menus.gestures.GestureMenuStructure
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuItemRegistry
import com.enaboapps.switchify.service.techniques.nodes.NodeExaminer
import com.enaboapps.switchify.service.utils.DeviceLockObserver

class MainMenuStructure(accessibilityService: SwitchifyAccessibilityService) {
    private val gestureMenuStructure = GestureMenuStructure(accessibilityService)
    private val deviceLockObserver = DeviceLockObserver(accessibilityService)

    /**
     * Builds the main menu items from current runtime state: keyboard visibility,
     * device lock state, playback state and whether edit actions are available.
     */
    fun buildItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getMainMenuDefinition(MenuConstants.ItemIds.Main.SYS_BACK)?.let { def ->
            MenuItem(
                definition = def,
                action = { GlobalActionManager.goBack() }
            )
        },
        MenuItemRegistry.getMainMenuDefinition(MenuConstants.ItemIds.Main.SYS_HOME)?.let { def ->
            MenuItem(
                definition = def,
                action = { GlobalActionManager.goHome() }
            )
        },
        if (KeyboardManager.shouldShowScanKeyboardMenuItem()) {
            MenuItemRegistry.getMainMenuDefinition(MenuConstants.ItemIds.Main.SCAN_KEYBOARD)?.let { def ->
                MenuItem(
                    definition = def,
                    action = {
                        KeyboardManager.returnToKeyboard()
                        MenuManager.getInstance().closeMenuHierarchy()
                    }
                )
            }
        } else null,
        gestureMenuStructure.tapMenuItem,
        submenuLink(MenuConstants.ItemIds.Main.GESTURES, MenuId.GESTURES),
        submenuLink(MenuConstants.ItemIds.Main.SCROLL, MenuId.SCROLL),
        if (deviceLockObserver.isUserUnlocked()) {
            submenuLink(MenuConstants.ItemIds.Main.FAVOURITE_APPS, MenuId.FAVOURITE_APPS)
        } else null,
        if (deviceLockObserver.isUserUnlocked()) {
            submenuLink(MenuConstants.ItemIds.Main.GESTURE_PATTERNS, MenuId.GESTURE_PATTERNS)
        } else null,
        submenuLink(MenuConstants.ItemIds.Main.DEVICE, MenuId.DEVICE),
        submenuLink(MenuConstants.ItemIds.Main.SWITCH_PROFILE, MenuId.SWITCH_PROFILES),
        submenuLink(MenuConstants.ItemIds.Main.SETTINGS, MenuId.SETTINGS),
        submenuLink(MenuConstants.ItemIds.Main.MEDIA_CONTROL, MenuId.MEDIA_CONTROL),
        mediaPlayPauseItem(),
        if (NodeExaminer.canPerformEditActions(GesturePoint.getPoint())) {
            submenuLink(MenuConstants.ItemIds.Main.EDIT, MenuId.EDIT)
        } else null,
        submenuLink(MenuConstants.ItemIds.Main.AI, MenuId.AI),
        MenuItemRegistry.getMainMenuDefinition(MenuConstants.ItemIds.Main.PAUSE)?.let { def ->
            MenuItem(
                definition = def,
                action = { ServiceCore.getPauseManager().startPause() }
            )
        }
    )

    private fun submenuLink(itemId: String, menuId: MenuId): MenuItem? =
        MenuItemRegistry.getMainMenuDefinition(itemId)?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(menuId) }
            )
        }

    /**
     * Contextual media control: pause while audio is playing, play for a
     * while after it stops, absent otherwise.
     */
    private fun mediaPlayPauseItem(): MenuItem? {
        val state = AudioActionManager.playbackState()
        if (state == MediaPlaybackState.NONE) return null
        val definition = MenuItemRegistry.getMainMenuDefinition(MenuConstants.ItemIds.Main.MEDIA_PLAY_PAUSE)
            ?: return null
        val active = state == MediaPlaybackState.ACTIVE
        return MenuItem(
            id = definition.id,
            labelResource = if (active) R.string.menu_item_media_pause else R.string.menu_item_media_play,
            descriptionResource = if (active) R.string.menu_item_media_pause_description else R.string.menu_item_media_play_description,
            drawableId = if (active) R.drawable.ic_pause else R.drawable.ic_play,
            action = { AudioActionManager.togglePlayback() }
        )
    }
}
