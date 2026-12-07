package com.enaboapps.switchify.service.menu.structure

import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger

/**
 * Finds the live item behind a user-added menu item by building its source menu.
 * Call it when the item is selected, on the main thread, so actions that hold
 * accessibility nodes (such as cut, copy and paste) act on the current screen.
 */
object MenuActionResolver {

    fun resolve(
        sourceMenu: MenuId,
        itemId: String,
        accessibilityService: SwitchifyAccessibilityService
    ): MenuItem? {
        val buildItems = sourceMenu.buildItems
        if (buildItems == null) {
            logFailure("unsupported_source_menu", sourceMenu, itemId)
            return null
        }
        return try {
            buildItems(accessibilityService).find { it.id == itemId }
        } catch (e: Exception) {
            logFailure("exception", sourceMenu, itemId, e)
            null
        }
    }

    private fun logFailure(reason: String, sourceMenu: MenuId, itemId: String, throwable: Throwable? = null) {
        Logger.log(
            LogEvent.MenuActionResolveFailed,
            data = mapOf(
                "result" to "failure",
                "reason" to reason,
                "item_id" to itemId,
                "source_menu_id" to sourceMenu.storedId
            ),
            throwable = throwable
        )
    }
}
