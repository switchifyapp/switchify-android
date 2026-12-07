package com.enaboapps.switchify.service.menu.menus.ai

import com.enaboapps.switchify.backend.iap.IAPHandler
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.llm.ReplyDrafterManager
import com.enaboapps.switchify.service.llm.ScreenHighlightsManager
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuItemRegistry

class AiMenuStructure(private val accessibilityService: SwitchifyAccessibilityService) {

    /**
     * The on-device AI features (Reply Drafter and Screen Highlights). Each item
     * keeps its own Pro gate; the submenu link itself opens freely so users can
     * discover the features.
     */
    fun buildItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.AI, MenuConstants.ItemIds.Ai.REPLY_DRAFTER)?.let { def ->
            MenuItem(
                definition = def,
                action = {
                    IAPHandler.runIfProPurchased(accessibilityService) {
                        ReplyDrafterManager.startDrafting(accessibilityService)
                    }
                }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.AI, MenuConstants.ItemIds.Ai.SCREEN_HIGHLIGHTS)?.let { def ->
            MenuItem(
                definition = def,
                action = {
                    IAPHandler.runIfProPurchased(accessibilityService) {
                        ScreenHighlightsManager.startExtracting(accessibilityService)
                    }
                }
            )
        }
    )
}
