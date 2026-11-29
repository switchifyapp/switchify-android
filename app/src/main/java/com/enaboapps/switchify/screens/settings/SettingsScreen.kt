package com.enaboapps.switchify.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.auth.repository.AuthRepository
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.AnimatedTabContent
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.NavBarSearch
import com.enaboapps.switchify.components.NavRouteLink
import com.enaboapps.switchify.components.PillTab
import com.enaboapps.switchify.components.PillTabRow
import com.enaboapps.switchify.components.ScrollableView
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.nav.NavigationRoute
import com.enaboapps.switchify.nav.navigateIfResumed
import com.enaboapps.switchify.screens.settings.search.SettingsSearchHighlight
import com.enaboapps.switchify.screens.settings.search.SettingsSearchResults
import com.enaboapps.switchify.screens.settings.models.MenuSettingsModel
import com.enaboapps.switchify.screens.settings.models.SelectionSettingsModel
import com.enaboapps.switchify.screens.settings.models.AboutSettingsModel
import com.enaboapps.switchify.screens.settings.sections.AboutSection
import com.enaboapps.switchify.screens.settings.sections.BehaviourSection
import com.enaboapps.switchify.screens.settings.sections.GesturesSettingsSection
import com.enaboapps.switchify.screens.settings.sections.InputSection
import com.enaboapps.switchify.screens.settings.sections.MenuSection
import com.enaboapps.switchify.screens.settings.sections.SelectionSection
import com.enaboapps.switchify.screens.settings.shared.ScanModeSelectionSection
import com.enaboapps.switchify.screens.settings.techniques.AccessTechniqueSelector

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val aboutSettingsModel: AboutSettingsModel =
        viewModel { AboutSettingsModel(context) }
    val selectionSettingsModel: SelectionSettingsModel =
        viewModel { SelectionSettingsModel(context) }
    val menuSettingsModel: MenuSettingsModel = viewModel { MenuSettingsModel(context) }
    val preferenceManager = remember { PreferenceManager(context) }

    // Load the saved tab index, default to 0 if not found
    var selectedTabIndex by remember {
        val savedIndex =
            preferenceManager.getIntegerValue(PreferenceManager.PREFERENCE_KEY_SETTINGS_TAB, 0)
        // Ensure the saved index is within valid range (0-3)
        mutableIntStateOf(
            SettingsSearchHighlight.initialTab(NavigationRoute.Settings.name, savedIndex.coerceIn(0, 3))
        )
    }

    // Save tab selection when it changes
    LaunchedEffect(selectedTabIndex) {
        preferenceManager.setIntegerValue(
            PreferenceManager.PREFERENCE_KEY_SETTINGS_TAB,
            selectedTabIndex
        )
    }

    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BaseView(
        titleResId = R.string.screen_title_settings,
        navController = navController,
        padding = 0.dp,
        enableScroll = false,
        navBarSearch = NavBarSearch(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            expanded = searchExpanded,
            onExpandedChange = { searchExpanded = it },
            label = stringResource(R.string.settings_search_title),
            closeLabel = stringResource(R.string.settings_search_close)
        )
    ) {
        AnimatedContent(
            targetState = searchExpanded,
            transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(160))) },
            label = "settingsSearch"
        ) { showingSearch ->
            if (showingSearch) {
                SettingsSearchResults(
                    query = searchQuery,
                    onOpen = { entry ->
                        SettingsSearchHighlight.request(entry)
                        searchQuery = ""
                        searchExpanded = false
                        if (entry.route == NavigationRoute.Settings.name) {
                            entry.tab?.let { selectedTabIndex = it }
                        } else {
                            navController.navigateIfResumed(entry.route)
                        }
                    }
                )
            } else {
                Column {
                    PillTabRow(
                        tabs = listOf(
                            PillTab(stringResource(R.string.settings_tab_general)),
                            PillTab(stringResource(R.string.settings_tab_scanning)),
                            PillTab(stringResource(R.string.settings_tab_selection)),
                            PillTab(stringResource(R.string.settings_tab_about))
                        ),
                        selectedIndex = selectedTabIndex,
                        onTabSelected = { selectedTabIndex = it },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        wrapTabsOnOverflow = true
                    )

                    AnimatedTabContent(targetState = selectedTabIndex) { tabIndex ->
                        when (tabIndex) {
                            0 -> GeneralSettingsTab(menuSettingsModel, navController)
                            1 -> ScanningSettingsTab(navController)
                            2 -> SelectionSettingsTab(selectionSettingsModel)
                            3 -> AboutSection(aboutSettingsModel, navController)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders the General settings tab including the account action and related setting sections.
 *
 * The account link displays an "Account" entry and navigates to the Account route when a user is signed in;
 * otherwise it displays a "Sign in" entry and navigates to the Authentication route.
 *
 * @param menuSettingsModel Provides state and actions for the menu settings section.
 * @param navController NavController used to navigate from links within this tab.
 */
@Composable
fun GeneralSettingsTab(menuSettingsModel: MenuSettingsModel, navController: NavController) {
    val authRepository = AuthRepository.instance
    val isSignedIn = authRepository.isUserSignedIn()

    ScrollableView {
        InputSection(navController)
        Section(titleResId = R.string.settings_section_account) {
            NavRouteLink(
                titleResId = if (isSignedIn) R.string.settings_title_account else R.string.settings_title_sign_in,
                summaryResId = if (isSignedIn) R.string.settings_summary_account else R.string.settings_summary_sign_in,
                navController = navController,
                route = if (isSignedIn) NavigationRoute.Account.name else NavigationRoute.Authentication.name
            )
        }
        Section(titleResId = R.string.settings_section_usage) {
            NavRouteLink(
                titleResId = R.string.settings_title_stats,
                summaryResId = R.string.settings_summary_stats,
                navController = navController,
                route = NavigationRoute.Stats.name
            )
        }
        Section(titleResId = R.string.settings_section_ai_model) {
            NavRouteLink(
                titleResId = R.string.settings_title_ai_model,
                summaryResId = R.string.settings_summary_ai_model,
                navController = navController,
                route = NavigationRoute.AiModel.name
            )
        }
        BehaviourSection(navController)
        GesturesSettingsSection(navController)
        MenuSection(menuSettingsModel, navController)
    }
}

@Composable
fun ScanningSettingsTab(navController: NavController) {
    ScrollableView {
        Section(titleResId = R.string.settings_section_access_techniques) {
            AccessTechniqueSelector()
            NavRouteLink(
                titleResId = R.string.app_scan_techniques_title,
                summaryResId = R.string.app_scan_techniques_summary,
                navController = navController,
                route = NavigationRoute.AppScanTechniques.name
            )
            Spacer(modifier = Modifier.padding(vertical = 8.dp))
            NavRouteLink(
                titleResId = R.string.settings_title_access_technique,
                summaryResId = R.string.settings_summary_access_technique,
                navController = navController,
                route = NavigationRoute.AccessTechniqueSettings.name
            )
        }

        ScanModeSelectionSection(navController)

        Section(titleResId = R.string.settings_section_scan_appearance) {
            NavRouteLink(
                titleResId = R.string.settings_title_scan_color,
                summaryResId = R.string.settings_summary_scan_color,
                navController = navController,
                route = NavigationRoute.ScanColor.name
            )
        }
    }
}

@Composable
fun SelectionSettingsTab(selectionSettingsModel: SelectionSettingsModel) {
    ScrollableView {
        SelectionSection(selectionSettingsModel)
    }
}





