package com.enaboapps.switchify.service.menu.menus.edit

import android.view.accessibility.AccessibilityNodeInfo
import com.enaboapps.switchify.service.gestures.GesturePoint
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuItemRegistry
import com.enaboapps.switchify.service.techniques.nodes.Node
import com.enaboapps.switchify.service.techniques.nodes.NodeExaminer

class EditMenuStructure {
    /**
     * Cut, copy and paste, each included only when a node at the current gesture
     * point supports it. The nodes are looked up on every build, so call this when
     * the menu opens or an item is selected, never ahead of time.
     */
    fun buildItems(): List<MenuItem> {
        val currentPoint = GesturePoint.getPoint()
        return EditAction.entries.mapNotNull { editAction ->
            val node = NodeExaminer.findNodeForAction(currentPoint, editAction.nodeActionType)
                ?: return@mapNotNull null
            MenuItemRegistry.getDefinition(MenuId.EDIT, editAction.itemId)?.let { def ->
                MenuItem(
                    definition = def,
                    action = { node.performAction(editAction.accessibilityAction) }
                )
            }
        }
    }

    private enum class EditAction(
        val itemId: String,
        val nodeActionType: Node.ActionType,
        val accessibilityAction: Int
    ) {
        CUT(MenuConstants.ItemIds.Edit.CUT, Node.ActionType.CUT, AccessibilityNodeInfo.ACTION_CUT),
        COPY(MenuConstants.ItemIds.Edit.COPY, Node.ActionType.COPY, AccessibilityNodeInfo.ACTION_COPY),
        PASTE(MenuConstants.ItemIds.Edit.PASTE, Node.ActionType.PASTE, AccessibilityNodeInfo.ACTION_PASTE)
    }
}
