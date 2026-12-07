package com.enaboapps.switchify.service.menu.menus.actions

import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.gestures.GesturePoint
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.MenuManager
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.techniques.nodes.NodeActionTarget
import com.enaboapps.switchify.service.techniques.nodes.NodeExaminer

/** A link to the actions of the element at the gesture point, when it has any. */
fun accessibilityActionsLinkItems(accessibilityService: SwitchifyAccessibilityService): List<MenuItem> {
    val target = NodeExaminer.findActionTarget(GesturePoint.getPoint(), accessibilityService)
        ?: return emptyList()
    return listOf(
        MenuItem(
            id = MenuConstants.ItemIds.Main.ACCESSIBILITY_ACTIONS,
            labelResource = R.string.menu_title_accessibility_actions,
            descriptionResource = R.string.menu_item_accessibility_actions_description,
            isLinkToMenu = true,
            action = {
                MenuManager.getInstance().openAccessibilityActionsMenu(target.locator)
            }
        )
    )
}

internal fun accessibilityActionItems(target: NodeActionTarget): List<MenuItem> =
    target.actions.map { action ->
        MenuItem(
            id = "accessibility_action_${action.id}",
            userProvidedText = action.label,
            descriptionResource = R.string.menu_item_accessibility_action_description,
            closeOnSelect = false,
            action = {
                MenuManager.getInstance().selectAccessibilityAction(target, action.id)
            }
        )
    }
