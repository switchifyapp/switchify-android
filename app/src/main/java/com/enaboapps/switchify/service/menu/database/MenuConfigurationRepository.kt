package com.enaboapps.switchify.service.menu.database

import android.content.Context
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.structure.MenuId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads and writes users' menu customizations. Menus are stored under
 * [MenuId.storedId], so existing customizations keep loading.
 */
class MenuConfigurationRepository(context: Context) {

    private val database = MenuDatabase.getInstance(context)
    private val dao = database.menuItemConfigurationDao()

    /**
     * Persist the order and visibility of menu items for the specified menu.
     *
     * @param items The menu items in the desired order; their list index defines stored positions.
     * @param visibilityMap Map from item IDs to visibility; items absent from the map are stored as visible.
     */
    suspend fun saveMenuItemOrder(
        menuId: MenuId,
        items: List<MenuItem>,
        visibilityMap: Map<String, Boolean>
    ) = withContext(Dispatchers.IO) {
        // Keep sourceMenuId so user-added items stay user-added.
        val existingConfigs = dao.getConfigurationsForMenu(menuId.storedId).associateBy { it.itemId }

        val configurations = items.mapIndexed { index, item ->
            MenuItemConfiguration(
                menuId = menuId.storedId,
                itemId = item.id,
                position = index,
                isVisible = visibilityMap[item.id] ?: true,
                sourceMenuId = existingConfigs[item.id]?.sourceMenuId
            )
        }
        dao.insertConfigurations(configurations)
    }

    /**
     * Retrieves all item configurations for the specified menu, ordered by position.
     */
    suspend fun getMenuConfigurations(menuId: MenuId): List<MenuItemConfiguration> =
        withContext(Dispatchers.IO) {
            dao.getConfigurationsForMenu(menuId.storedId)
        }

    /**
     * Adds an item from [sourceMenuId] to the end of [targetMenuId].
     */
    suspend fun addUserItemToMenu(
        sourceMenuId: MenuId,
        itemId: String,
        targetMenuId: MenuId
    ) = withContext(Dispatchers.IO) {
        val configurations = dao.getConfigurationsForMenu(targetMenuId.storedId)

        // Save the default items' positions first, so the new item lands after them.
        if (configurations.isEmpty()) {
            val defaultConfigs = targetMenuId.itemDefinitions().mapIndexed { index, definition ->
                MenuItemConfiguration(
                    menuId = targetMenuId.storedId,
                    itemId = definition.id,
                    position = index,
                    isVisible = true,
                    sourceMenuId = null
                )
            }
            dao.insertConfigurations(defaultConfigs)
        }

        val position = (dao.getConfigurationsForMenu(targetMenuId.storedId).maxOfOrNull { it.position } ?: -1) + 1

        dao.insertConfiguration(
            MenuItemConfiguration(
                menuId = targetMenuId.storedId,
                itemId = itemId,
                position = position,
                isVisible = true,
                sourceMenuId = sourceMenuId.storedId
            )
        )
    }

    /**
     * Removes a user-added item from the menu. Items that came with the menu are left alone.
     */
    suspend fun removeUserItem(menuId: MenuId, itemId: String) = withContext(Dispatchers.IO) {
        val config = dao.getConfiguration(menuId.storedId, itemId)
        if (config?.sourceMenuId != null) {
            dao.deleteConfiguration(menuId.storedId, itemId)
        }
    }

    /**
     * Retrieves the configurations of items the user added to [menuId] from other menus.
     */
    suspend fun getUserAddedItems(menuId: MenuId): List<MenuItemConfiguration> =
        withContext(Dispatchers.IO) {
            dao.getConfigurationsForMenu(menuId.storedId).filter { it.sourceMenuId != null }
        }
}
