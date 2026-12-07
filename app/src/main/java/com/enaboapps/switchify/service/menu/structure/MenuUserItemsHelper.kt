package com.enaboapps.switchify.service.menu.structure

import android.util.Log
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.database.MenuConfigurationRepository
import com.enaboapps.switchify.service.menu.database.MenuItemConfiguration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

/** An item the user added to one menu from another, [sourceMenu]. */
data class UserAddedMenuItem(
    val sourceMenu: MenuId,
    val definition: MenuItemDefinition
)

/**
 * Loads the items users have added to a menu from other menus.
 * Only definitions are cached; each item's action is resolved when it is selected.
 */
object MenuUserItemsHelper {
    private const val TAG = "MenuUserItemsHelper"
    private const val LOAD_TIMEOUT_MS = 2000L

    private val cache = ConcurrentHashMap<MenuId, List<UserAddedMenuItem>>()

    /**
     * Clears the cache for one menu, or for every menu when [menuId] is null.
     * Call it whenever the user adds or removes items.
     */
    fun clearCache(menuId: MenuId? = null) {
        if (menuId != null) cache.remove(menuId) else cache.clear()
    }

    /**
     * Matches stored user-added configurations to their item definitions, skipping
     * any whose source menu or item no longer exists.
     */
    fun userAddedItems(configurations: List<MenuItemConfiguration>): List<UserAddedMenuItem> =
        configurations.mapNotNull { config ->
            val sourceMenu = MenuId.fromStoredId(config.sourceMenuId) ?: return@mapNotNull null
            MenuItemRegistry.getDefinition(sourceMenu, config.itemId)
                ?.let { UserAddedMenuItem(sourceMenu, it) }
        }

    suspend fun loadUserAddedItems(
        menuId: MenuId,
        accessibilityService: SwitchifyAccessibilityService
    ): List<MenuItem> = loadDefinitions(menuId, accessibilityService).map { userAddedItem ->
        MenuItem(
            definition = userAddedItem.definition,
            action = {
                MenuActionResolver.resolve(
                    userAddedItem.sourceMenu,
                    userAddedItem.definition.id,
                    accessibilityService
                )?.select()
            }
        )
    }

    private suspend fun loadDefinitions(
        menuId: MenuId,
        accessibilityService: SwitchifyAccessibilityService
    ): List<UserAddedMenuItem> {
        cache[menuId]?.let { return it }
        return try {
            val configurations = withTimeout(LOAD_TIMEOUT_MS) {
                MenuConfigurationRepository(accessibilityService).getUserAddedItems(menuId)
            }
            userAddedItems(configurations).also { cache[menuId] = it }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timeout loading user-added items for menu: ${menuId.storedId}", e)
            emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load user-added items for menu: ${menuId.storedId}", e)
            emptyList()
        }
    }
}
