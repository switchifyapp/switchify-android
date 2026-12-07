package com.enaboapps.switchify.service.menu.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Data Access Object for menu item configurations.
 * Provides methods to read and write menu customization data.
 */
@Dao
interface MenuItemConfigurationDao {

    /**
     * Get all menu item configurations for a specific menu.
     * Results are ordered by position ascending.
     *
     * @param menuId The ID of the menu
     * @return List of configurations for the menu, ordered by position
     */
    @Query("SELECT * FROM menu_item_configurations WHERE menu_id = :menuId ORDER BY position ASC")
    suspend fun getConfigurationsForMenu(menuId: String): List<MenuItemConfiguration>

    /**
     * Get configuration for a specific menu item.
     *
     * @param menuId The ID of the menu
     * @param itemId The ID of the menu item
     * @return The configuration if it exists, null otherwise
     */
    @Query("SELECT * FROM menu_item_configurations WHERE menu_id = :menuId AND item_id = :itemId LIMIT 1")
    suspend fun getConfiguration(menuId: String, itemId: String): MenuItemConfiguration?

    /**
     * Inserts a menu item configuration.
     *
     * If a configuration with the same `menuId` and `itemId` already exists, it is replaced.
     *
     * @param configuration The configuration to insert.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfigurationRaw(configuration: MenuItemConfiguration)

    suspend fun insertConfiguration(configuration: MenuItemConfiguration) {
        if (configuration.itemId !in retiredItemIds) insertConfigurationRaw(configuration)
    }

    /**
     * Inserts multiple menu item configurations into the database, replacing any existing entries with the same primary keys.
     *
     * @param configurations the configurations to insert; entries with matching primary keys will be replaced
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfigurationsRaw(configurations: List<MenuItemConfiguration>)

    suspend fun insertConfigurations(configurations: List<MenuItemConfiguration>) {
        insertConfigurationsRaw(configurations.filterNot { it.itemId in retiredItemIds })
    }

    /**
     * Deletes all menu item configurations for the specified menu.
     *
     * @param menuId The ID of the menu.
     */
    @Query("DELETE FROM menu_item_configurations WHERE menu_id = :menuId")
    suspend fun deleteConfigurationsForMenu(menuId: String)

    /**
     * Delete a specific menu item configuration.
     *
     * @param menuId The ID of the menu
     * @param itemId The ID of the menu item
     */
    @Query("DELETE FROM menu_item_configurations WHERE menu_id = :menuId AND item_id = :itemId")
    suspend fun deleteConfiguration(menuId: String, itemId: String)

    companion object {
        val retiredItemIds = setOf("control_pc", "pc_switch_forwarding")
    }
}
