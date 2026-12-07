package com.enaboapps.switchify.screens.settings.menu.models

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.MenuItemOrdering
import com.enaboapps.switchify.service.menu.database.MenuConfigurationRepository
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuItemDefinition
import com.enaboapps.switchify.service.menu.structure.MenuUserItemsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Data class representing an item in the palette dialog.
 */
data class PaletteItem(
    val sourceMenu: MenuId,
    val itemId: String,
    val definition: MenuItemDefinition,
    val isAlreadyAdded: Boolean
)

class MenuCustomizationScreenModel(
    application: Application,
    initialMenuId: MenuId
) : ViewModel() {

    private val repository = MenuConfigurationRepository(application)

    private val _selectedMenuId = MutableStateFlow(initialMenuId)
    val selectedMenuId: StateFlow<MenuId> = _selectedMenuId.asStateFlow()

    private val _menuItems = MutableStateFlow<List<MenuItem>>(emptyList())
    val menuItems: StateFlow<List<MenuItem>> = _menuItems.asStateFlow()

    private val _visibilityMap = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val visibilityMap: StateFlow<Map<String, Boolean>> = _visibilityMap.asStateFlow()

    private val _paletteDialogVisible = MutableStateFlow(false)
    val paletteDialogVisible: StateFlow<Boolean> = _paletteDialogVisible.asStateFlow()

    private val _availablePaletteItems = MutableStateFlow<List<PaletteItem>>(emptyList())
    val availablePaletteItems: StateFlow<List<PaletteItem>> = _availablePaletteItems.asStateFlow()

    private val _userAddedItemIds = MutableStateFlow<Set<String>>(emptySet())
    val userAddedItemIds: StateFlow<Set<String>> = _userAddedItemIds.asStateFlow()

    private val _paletteFilter = MutableStateFlow<MenuId?>(null)
    val paletteFilter: StateFlow<MenuId?> = _paletteFilter.asStateFlow()

    private val _selectedItemId = MutableStateFlow<String?>(null)
    val selectedItemId: StateFlow<String?> = _selectedItemId.asStateFlow()


    // Item IDs that are submenu links (not leaf action items)
    private val submenuLinkItemIds = setOf(
        // Main menu submenu links
        MenuConstants.ItemIds.Main.GESTURES,
        MenuConstants.ItemIds.Main.SCROLL,
        MenuConstants.ItemIds.Main.FAVOURITE_APPS,
        MenuConstants.ItemIds.Main.SWITCH_PROFILE,
        MenuConstants.ItemIds.Main.GESTURE_PATTERNS,
        MenuConstants.ItemIds.Main.DEVICE,
        MenuConstants.ItemIds.Main.MEDIA_CONTROL,
        MenuConstants.ItemIds.Main.EDIT,
        // Gestures menu submenu links
        MenuConstants.ItemIds.Gestures.TAP_GESTURES,
        MenuConstants.ItemIds.Gestures.SWIPE_GESTURES,
        MenuConstants.ItemIds.Gestures.PINCH_GESTURES,
        MenuConstants.ItemIds.Gestures.FINGER_MODE,
        // Tap gestures menu submenu link
        MenuConstants.ItemIds.TapGestures.TAP_AND_HOLD,
        // Device and Media volume control links
        MenuConstants.ItemIds.Device.VOLUME_CONTROL,
        MenuConstants.ItemIds.Media.VOLUME_CONTROL
    )

    /**
     * Loads the selected menu's items, including ones the user added from other menus,
     * in the user's saved order with their visibility.
     */
    fun loadMenuItems() {
        viewModelScope.launch {
            val menuId = _selectedMenuId.value
            val configurations = repository.getMenuConfigurations(menuId)
            val defaultDefinitions = menuId.itemDefinitions().filterNot { it.isMenuHierarchyManipulator }
            val userAddedDefinitions = MenuUserItemsHelper
                .userAddedItems(configurations.filter { it.sourceMenuId != null })
                .map { it.definition }
            val items = (defaultDefinitions + userAddedDefinitions).map { definition ->
                MenuItem(definition = definition, action = {})
            }

            if (_selectedMenuId.value != menuId) return@launch

            _userAddedItemIds.value = configurations
                .filter { it.sourceMenuId != null }
                .map { it.itemId }
                .toSet()
            _menuItems.value = MenuItemOrdering.inConfiguredOrder(items, configurations, MenuItem::id)
            _visibilityMap.value = items.associate { it.id to true } +
                configurations.associate { it.itemId to it.isVisible }
        }
    }

    /**
     * Check whether a menu item identified by `itemId` is visible.
     *
     * @param itemId The identifier of the menu item.
     * @return `true` if the item is visible, `false` otherwise.
     */
    fun isItemVisible(itemId: String): Boolean {
        return _visibilityMap.value[itemId] ?: true
    }

    /**
     * Toggles the visibility state for the menu item identified by itemId and saves immediately.
     *
     * @param itemId The identifier of the menu item whose visibility will be toggled.
     */
    fun toggleItemVisibility(itemId: String) {
        val currentVisibility = _visibilityMap.value[itemId] ?: true
        _visibilityMap.value = _visibilityMap.value.toMutableMap().apply {
            put(itemId, !currentVisibility)
        }
        saveCurrentState()
    }

    /**
     * Moves a menu item within the current item list from one index to another and saves immediately.
     *
     * If either index is out of range, the operation is a no-op.
     *
     * @param fromIndex Index of the item to move.
     * @param toIndex Destination index where the item should be placed.
     */
    fun moveItem(fromIndex: Int, toIndex: Int) {
        val currentItems = _menuItems.value.toMutableList()
        if (fromIndex in currentItems.indices && toIndex in currentItems.indices) {
            val item = currentItems.removeAt(fromIndex)
            currentItems.add(toIndex, item)
            _menuItems.value = currentItems
            saveCurrentState()
        }
    }

    /**
     * Pick the item up for the two-step "select then insert" reorder flow.
     * Tapping the same id again clears the selection.
     */
    fun selectForMove(itemId: String) {
        _selectedItemId.value = if (_selectedItemId.value == itemId) null else itemId
    }

    /**
     * Insert the currently selected item immediately before [targetItemId] and
     * clear the selection. Adjusts the destination index by one when moving
     * downward, since [moveItem] does not compensate for the removal.
     * No-op if nothing is selected, the target is unknown, or it equals the
     * selection.
     */
    fun insertSelectedBefore(targetItemId: String) {
        val selectedId = _selectedItemId.value ?: return
        if (selectedId == targetItemId) return
        val items = _menuItems.value
        val fromIndex = items.indexOfFirst { it.id == selectedId }
        val targetIndex = items.indexOfFirst { it.id == targetItemId }
        if (fromIndex < 0 || targetIndex < 0) return
        val toIndex = if (fromIndex < targetIndex) targetIndex - 1 else targetIndex
        moveItem(fromIndex, toIndex)
        _selectedItemId.value = null
    }

    /**
     * Insert the currently selected item at the end of the list and clear the
     * selection. No-op if nothing is selected.
     */
    fun insertSelectedAtEnd() {
        val selectedId = _selectedItemId.value ?: return
        val items = _menuItems.value
        val fromIndex = items.indexOfFirst { it.id == selectedId }
        if (fromIndex < 0) return
        moveItem(fromIndex, items.size - 1)
        _selectedItemId.value = null
    }

    /**
     * Cancel the active selection without moving anything.
     */
    fun cancelSelection() {
        _selectedItemId.value = null
    }

    /**
     * Saves the current menu item order and visibility to the repository.
     */
    private fun saveCurrentState() {
        val menuId = _selectedMenuId.value
        val itemsSnapshot = _menuItems.value.toList()
        val visibilitySnapshot = _visibilityMap.value.toMap()

        viewModelScope.launch {
            repository.saveMenuItemOrder(
                menuId = menuId,
                items = itemsSnapshot,
                visibilityMap = visibilitySnapshot
            )
        }
    }

    /**
     * Opens the palette dialog and loads available items.
     * Resets filter to "All" when opening.
     */
    fun openPalette() {
        viewModelScope.launch {
            _paletteFilter.value = null // Reset to "All"
            loadAvailablePaletteItems()
            _paletteDialogVisible.value = true
        }
    }

    /**
     * Closes the palette dialog.
     */
    fun closePalette() {
        _paletteDialogVisible.value = false
    }

    /**
     * Sets the filter for palette items.
     * @param menuId The menu ID to filter by, or null for "All"
     */
    fun setPaletteFilter(menuId: MenuId?) {
        _paletteFilter.value = menuId
    }

    /**
     * Loads all available menu items from other menus, filtering out submenu links
     * and marking items that are already in the current menu.
     * Dynamically excludes items from the currently selected menu.
     */
    private suspend fun loadAvailablePaletteItems() {
        val currentMenuItems = _menuItems.value.map { it.id }.toSet()
        val currentMenuId = _selectedMenuId.value
        val paletteItems = mutableListOf<PaletteItem>()

        // Get all available menus and filter out the current menu
        val sourceMenus = MenuId.customizable.filter { it != currentMenuId }

        for (sourceMenu in sourceMenus) {
            val definitions = sourceMenu.itemDefinitions()

            for (definition in definitions) {
                // Skip submenu links
                if (submenuLinkItemIds.contains(definition.id)) continue

                paletteItems.add(
                    PaletteItem(
                        sourceMenu = sourceMenu,
                        itemId = definition.id,
                        definition = definition,
                        isAlreadyAdded = currentMenuItems.contains(definition.id)
                    )
                )
            }
        }

        _availablePaletteItems.value = paletteItems
    }

    /**
     * Adds an item from another menu to the currently selected menu.
     */
    fun addItemToMenu(sourceMenuId: MenuId, itemId: String) {
        viewModelScope.launch {
            try {
                repository.addUserItemToMenu(
                    sourceMenuId = sourceMenuId,
                    itemId = itemId,
                    targetMenuId = _selectedMenuId.value
                )

                // Clear cache so service picks up changes
                MenuUserItemsHelper.clearCache(_selectedMenuId.value)

                // Reload menu items to show the newly added item
                loadMenuItems()

                // Reload palette items to update "already added" status
                loadAvailablePaletteItems()
            } catch (e: Exception) {
                // Silently handle error - could add proper error handling here
            }
        }
    }

    /**
     * Removes a user-added item from the currently selected menu.
     */
    fun removeUserItem(itemId: String) {
        viewModelScope.launch {
            repository.removeUserItem(_selectedMenuId.value, itemId)

            // Clear cache so service picks up changes
            MenuUserItemsHelper.clearCache(_selectedMenuId.value)

            // Reload menu items
            loadMenuItems()

            // Reload palette items to update availability
            if (_paletteDialogVisible.value) {
                loadAvailablePaletteItems()
            }
        }
    }
}
