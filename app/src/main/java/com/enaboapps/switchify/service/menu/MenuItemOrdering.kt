package com.enaboapps.switchify.service.menu

import com.enaboapps.switchify.service.menu.database.MenuItemConfiguration

/**
 * Applies a user's saved menu customization. Shared by the open menus and the
 * Menu Customization screen so both show the same order.
 */
internal object MenuItemOrdering {
    fun <T> withLeadingItems(leadingItems: List<T>, orderedItems: List<T>): List<T> =
        leadingItems + orderedItems

    /**
     * Items with a saved configuration in saved position order, hidden ones included,
     * followed by items with no configuration in their original order.
     */
    fun <T> inConfiguredOrder(
        items: List<T>,
        configurations: List<MenuItemConfiguration>,
        idOf: (T) -> String
    ): List<T> {
        val itemsById = items.associateBy(idOf)
        val configuredIds = configurations.map { it.itemId }.toSet()
        val configuredItems = configurations
            .sortedBy { it.position }
            .mapNotNull { itemsById[it.itemId] }
        return configuredItems + items.filterNot { idOf(it) in configuredIds }
    }

    /** [inConfiguredOrder] without the items the user has hidden. */
    fun <T> visibleInConfiguredOrder(
        items: List<T>,
        configurations: List<MenuItemConfiguration>,
        idOf: (T) -> String
    ): List<T> {
        val hiddenIds = configurations.filterNot { it.isVisible }.map { it.itemId }.toSet()
        return inConfiguredOrder(items, configurations, idOf).filterNot { idOf(it) in hiddenIds }
    }
}
