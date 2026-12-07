package com.enaboapps.switchify.service.menu.menus.scroll

import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.gestures.GestureManager
import com.enaboapps.switchify.service.gestures.data.GestureType
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.menus.gestures.GestureMenuStructure
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuItemRegistry

class ScrollMenuStructure(accessibilityService: SwitchifyAccessibilityService) {
    private val gestureMenuStructure = GestureMenuStructure(accessibilityService)

    fun buildItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.SCROLL, MenuConstants.ItemIds.Scroll.SCROLL_UP)?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SCROLL_UP) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.SCROLL, MenuConstants.ItemIds.Scroll.SCROLL_DOWN)?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SCROLL_DOWN) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.SCROLL, MenuConstants.ItemIds.Scroll.SCROLL_LEFT)?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SCROLL_LEFT) }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.SCROLL, MenuConstants.ItemIds.Scroll.SCROLL_RIGHT)?.let { def ->
            MenuItem(
                definition = def,
                action = { GestureManager.instance.performSwipeOrScroll(GestureType.SCROLL_RIGHT) }
            )
        },
        gestureMenuStructure.toggleGestureLockMenuItem
    )
} 