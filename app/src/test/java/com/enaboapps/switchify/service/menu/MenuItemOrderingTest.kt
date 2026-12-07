package com.enaboapps.switchify.service.menu

import com.enaboapps.switchify.service.menu.database.MenuItemConfiguration
import org.junit.Assert.assertEquals
import org.junit.Test

class MenuItemOrderingTest {
    private fun config(itemId: String, position: Int, isVisible: Boolean = true) =
        MenuItemConfiguration("main_menu", itemId, position, isVisible)

    private val items = listOf("home", "back", "tap", "new")
    private val configurations = listOf(
        config("tap", 0),
        config("back", 1, isVisible = false),
        config("home", 2),
        config("removed", 3)
    )

    @Test
    fun contextualItemsStayAheadOfConfiguredItems() {
        assertEquals(
            listOf("actions", "home", "back"),
            MenuItemOrdering.withLeadingItems(
                leadingItems = listOf("actions"),
                orderedItems = listOf("home", "back")
            )
        )
    }

    @Test
    fun noContextualItemsLeaveConfiguredOrderUntouched() {
        assertEquals(
            listOf("home", "back"),
            MenuItemOrdering.withLeadingItems(
                leadingItems = emptyList(),
                orderedItems = listOf("home", "back")
            )
        )
    }

    @Test
    fun configuredItemsFollowSavedPositionsThenUnconfiguredItemsKeepTheirOrder() {
        assertEquals(
            listOf("tap", "back", "home", "new"),
            MenuItemOrdering.inConfiguredOrder(items, configurations) { it }
        )
    }

    @Test
    fun openMenusDropHiddenItems() {
        assertEquals(
            listOf("tap", "home", "new"),
            MenuItemOrdering.visibleInConfiguredOrder(items, configurations) { it }
        )
    }

    @Test
    fun noSavedConfigurationKeepsTheDefaultOrder() {
        assertEquals(items, MenuItemOrdering.visibleInConfiguredOrder(items, emptyList()) { it })
    }
}
