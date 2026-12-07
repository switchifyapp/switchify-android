package com.enaboapps.switchify.screens.settings.sections

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.NavRouteLink
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.PreferenceValueSelector
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.rememberBooleanPreference
import com.enaboapps.switchify.components.rememberIntPreference
import com.enaboapps.switchify.nav.NavigationRoute

/**
 * Displays the "Menu" settings section: a link to menu customization, the favourite-apps
 * link, the Menu Size selector, and the Menu Transparency toggle.
 *
 * @param navController NavController used to navigate to the menu customization screen.
 */
@Composable
fun MenuSection(navController: NavController) {
    val menuSizeScale = rememberIntPreference(PreferenceManager.Keys.PREFERENCE_KEY_MENU_SIZE_SCALE, 100)
    val menuTransparency =
        rememberBooleanPreference(PreferenceManager.Keys.PREFERENCE_KEY_MENU_TRANSPARENCY)

    Section(titleResId = R.string.settings_section_menu) {
        NavRouteLink(
            titleResId = R.string.favourite_apps_title,
            summaryResId = R.string.favourite_apps_summary,
            navController = navController,
            route = NavigationRoute.FavouriteApps.name
        )
        NavRouteLink(
            titleResId = R.string.screen_title_menu_customization,
            summaryResId = R.string.settings_summary_menu_customization,
            navController = navController,
            route = NavigationRoute.MenuCustomization.name
        )

        // Resolve localized labels in the composable scope so the
        // non-composable formatter lambdas below can capture them.
        val standardLabel = stringResource(R.string.menu_size_standard)
        val largeLabel = stringResource(R.string.menu_size_large)
        val extraLargeLabel = stringResource(R.string.menu_size_extra_large)
        val sizeLabel: (Int) -> String = { percent ->
            when (percent) {
                100 -> standardLabel
                125 -> largeLabel
                150 -> extraLargeLabel
                else -> "$percent%"
            }
        }

        PreferenceValueSelector(
            value = menuSizeScale.value,
            titleResId = R.string.settings_title_menu_size,
            summaryResId = R.string.settings_summary_menu_size,
            values = intArrayOf(100, 125, 150),
            buttonLabelFormatter = sizeLabel,
            displayFormatter = sizeLabel,
            onValueChanged = menuSizeScale::update
        )

        PreferenceSwitch(
            titleResId = R.string.settings_title_menu_transparency,
            summaryResId = R.string.settings_summary_menu_transparency,
            checked = menuTransparency.value,
            onCheckedChange = menuTransparency::update
        )
    }
}
