package com.enaboapps.switchify.service.menu

import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.menu.database.MenuConfigurationRepository
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuUserItemsHelper
import com.enaboapps.switchify.service.utils.DeviceLockObserver

/**
 * A menu ready to open: its identity plus the items built for the current state.
 *
 * @property leadingItems Contextual items pinned ahead of the user's ordering.
 */
class Menu(
    private val accessibilityService: SwitchifyAccessibilityService,
    val id: MenuId,
    private val items: List<MenuItem>,
    private val leadingItems: List<MenuItem> = emptyList()
) {
    private val configRepository by lazy { MenuConfigurationRepository(accessibilityService) }

    internal fun contextualItemIds(): Set<String> = leadingItems.map { it.id }.toSet()

    /**
     * The menu's items with user-added items merged in and the user's saved order and
     * visibility applied, preceded by a back item when this is not the first menu.
     */
    suspend fun getMenuItems(): List<MenuItem> {
        val isAtFirstMenu = MenuManager.getInstance().menuHierarchy?.isAtFirstMenu() ?: true
        val orderedItems = MenuItemOrdering.withLeadingItems(leadingItems, customizedItems())
        return if (!isAtFirstMenu && id.showsNavigation) {
            listOf(previousMenuItem()) + orderedItems
        } else {
            orderedItems
        }
    }

    private suspend fun customizedItems(): List<MenuItem> {
        // Customizations live in credential-encrypted storage, which is unreadable until first unlock.
        if (!DeviceLockObserver.isUserUnlocked(accessibilityService)) return items
        val userAddedItems = MenuUserItemsHelper.loadUserAddedItems(id, accessibilityService)
        return MenuItemOrdering.visibleInConfiguredOrder(
            items = items + userAddedItems,
            configurations = configRepository.getMenuConfigurations(id),
            idOf = MenuItem::id
        )
    }

    private fun previousMenuItem() = MenuItem(
        id = "previous_menu_first",
        drawableId = R.drawable.ic_previous_menu,
        labelResource = R.string.menu_item_previous_menu,
        descriptionResource = R.string.menu_item_previous_menu_description,
        isLinkToMenu = true,
        isBackButton = true,
        action = { MenuManager.getInstance().menuHierarchy?.popMenu() }
    )

    /** Items loaded from storage after the menu opens, such as gesture patterns. */
    suspend fun getDynamicMenuItems(): List<MenuItem>? =
        id.loadDynamicItems?.invoke(accessibilityService)

    fun shouldShowNavMenuItems(): Boolean = id.showsNavigation

    /** The close item rendered in the menu page's bottom nav row. */
    fun buildCloseItem(): MenuItem = MenuItem(
        id = MenuConstants.ItemIds.Navigation.CLOSE_MENU,
        drawableId = R.drawable.ic_close_menu,
        labelResource = R.string.menu_item_close_menu,
        descriptionResource = R.string.menu_item_close_menu_description,
        isMenuHierarchyManipulator = true,
        action = { MenuManager.getInstance().closeMenuHierarchy() }
    )

    fun build(): MenuView = MenuView(accessibilityService, this)
}
