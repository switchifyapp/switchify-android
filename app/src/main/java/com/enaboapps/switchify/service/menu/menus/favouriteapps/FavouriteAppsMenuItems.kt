package com.enaboapps.switchify.service.menu.menus.favouriteapps

import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.utils.FavouriteAppsManager

/** One item per favourite app, or a placeholder when the user has none. */
fun favouriteAppItems(accessibilityService: SwitchifyAccessibilityService): List<MenuItem> {
    val favouriteAppsManager = FavouriteAppsManager(accessibilityService)
    val apps = favouriteAppsManager.getFavouriteApps()
    if (apps.isEmpty()) {
        return listOf(
            MenuItem(
                id = "no_favourite_apps",
                labelResource = R.string.no_favourite_apps,
                descriptionResource = R.string.menu_item_no_favourite_apps_description,
                action = {}
            )
        )
    }
    return apps.map(favouriteAppsManager::createMenuItem)
}
