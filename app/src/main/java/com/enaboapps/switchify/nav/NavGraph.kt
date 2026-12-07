package com.enaboapps.switchify.nav

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.enaboapps.switchify.screens.DebugScreen
import com.enaboapps.switchify.screens.EnableAccessibilityServiceScreen
import com.enaboapps.switchify.screens.HomeScreen
import com.enaboapps.switchify.screens.UserFeedbackScreen
import com.enaboapps.switchify.screens.account.AccountScreen
import com.enaboapps.switchify.screens.account.AuthScreen
import com.enaboapps.switchify.screens.onboarding.OnboardingScreen
import com.enaboapps.switchify.screens.paywall.AppPaywallScreen
import com.enaboapps.switchify.screens.pc.ObservePcControlActivity
import com.enaboapps.switchify.screens.pc.PcControlScreen
import com.enaboapps.switchify.screens.pc.PcDiagnosticsScreen
import com.enaboapps.switchify.screens.pc.pcControlViewModel
import com.enaboapps.switchify.screens.tips.TipScreen

import com.enaboapps.switchify.screens.settings.CameraSettingsScreen
import com.enaboapps.switchify.screens.settings.SettingsScreen
import com.enaboapps.switchify.screens.settings.aimodel.AiModelScreen
import com.enaboapps.switchify.screens.settings.aimodel.GemmaTermsScreen
import com.enaboapps.switchify.screens.settings.gestures.AdvancedGestureSettingsScreen
import com.enaboapps.switchify.screens.settings.gestures.ScrollingSettingsScreen
import com.enaboapps.switchify.screens.settings.patterns.GesturePatternsScreen
import com.enaboapps.switchify.screens.settings.scanning.AutoScanSettingsScreen
import com.enaboapps.switchify.screens.settings.scanning.ManualScanSettingsScreen
import com.enaboapps.switchify.screens.settings.scanning.ScanColorSelectionScreen
import com.enaboapps.switchify.screens.settings.scanning.ScanSpeedsScreen
import com.enaboapps.switchify.screens.settings.search.SettingsSearchHighlight
import com.enaboapps.switchify.screens.settings.switches.AddEditCameraSwitchScreen
import com.enaboapps.switchify.screens.settings.switches.AddEditExternalSwitchScreen
import com.enaboapps.switchify.screens.settings.switches.SwitchListScreen
import com.enaboapps.switchify.components.SwitchType
import com.enaboapps.switchify.screens.settings.switches.SwitchHoldScreen
import com.enaboapps.switchify.screens.settings.switches.SwitchStabilityScreen
import com.enaboapps.switchify.screens.settings.switches.SwitchesScreen
import com.enaboapps.switchify.screens.settings.switches.SwitchProfileDetailScreen
import com.enaboapps.switchify.screens.settings.switches.SwitchProfilesScreen
import com.enaboapps.switchify.screens.settings.techniques.AccessTechniqueSettingsScreen
import com.enaboapps.switchify.screens.settings.pause.PauseSettingsScreen
import com.enaboapps.switchify.screens.settings.favouriteapps.FavouriteAppsScreen
import com.enaboapps.switchify.screens.settings.menu.MenuCustomizationPickerScreen
import com.enaboapps.switchify.screens.settings.menu.MenuCustomizationScreen
import com.enaboapps.switchify.screens.settings.switches.actions.SwitchActionSelectionScreen
import com.enaboapps.switchify.screens.settings.switches.LongPressActionsScreen
import com.enaboapps.switchify.screens.stats.StatsScreen
import com.enaboapps.switchify.service.menu.structure.MenuId

/**
 * Declares the app's navigation graph and registers each route to its corresponding screen composable.
 *
 * The graph's start destination is Home. The EditExternalSwitch and EditCameraSwitch routes accept a
 * "code" path argument and forward it to their respective screens when present.
 *
 * @param navController Controller used to host and navigate between destinations in this graph.
 */
@Composable
fun NavGraph(navController: NavHostController) {
    val fadeSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val slideSpec = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect { entry ->
            SettingsSearchHighlight.clearUnless(entry.destination.route)
        }
    }

    NavHost(
        navController,
        startDestination = NavigationRoute.Home.name,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        enterTransition = {
            fadeIn(fadeSpec) + slideInHorizontally(slideSpec) { it / 12 }
        },
        exitTransition = {
            fadeOut(fadeSpec) + slideOutHorizontally(slideSpec) { -it / 12 }
        },
        popEnterTransition = {
            fadeIn(fadeSpec) + slideInHorizontally(slideSpec) { -it / 12 }
        },
        popExitTransition = {
            fadeOut(fadeSpec) + slideOutHorizontally(slideSpec) { it / 12 }
        }
    ) {
        composable(NavigationRoute.Home.name) {
            HomeScreen(navController)
        }
        composable(NavigationRoute.Onboarding.name) {
            OnboardingScreen(navController)
        }
        composable(
            route = NavigationRoute.Paywall.name
        ) {
            AppPaywallScreen(navController)
        }
        composable(NavigationRoute.Authentication.name) {
            AuthScreen(navController)
        }
        composable(NavigationRoute.Account.name) {
            AccountScreen(navController)
        }
        composable(NavigationRoute.Settings.name) {
            SettingsScreen(navController)
        }
        composable(NavigationRoute.SwitchHold.name) {
            SwitchHoldScreen(navController)
        }
        composable(NavigationRoute.SwitchStability.name) {
            SwitchStabilityScreen(navController)
        }
        composable(NavigationRoute.ScanSpeeds.name) {
            ScanSpeedsScreen(navController)
        }
        composable(NavigationRoute.ManualScanSettings.name) {
            ManualScanSettingsScreen(navController)
        }
        composable(NavigationRoute.ScanColor.name) {
            ScanColorSelectionScreen(navController)
        }
        composable(NavigationRoute.AdvancedGestureSettings.name) {
            AdvancedGestureSettingsScreen(navController)
        }
        composable(NavigationRoute.ScrollingSettings.name) {
            ScrollingSettingsScreen(navController)
        }
        composable(NavigationRoute.Switches.name) {
            SwitchesScreen(navController)
        }
        composable(NavigationRoute.SwitchProfiles.name) {
            SwitchProfilesScreen(navController)
        }
        composable("${NavigationRoute.SwitchProfileDetail.name}/{profileId}") {
            it.arguments?.getString("profileId")?.let { profileId ->
                SwitchProfileDetailScreen(navController, profileId)
            }
        }
        composable(NavigationRoute.ExternalSwitches.name) {
            SwitchListScreen(navController, SwitchType.EXTERNAL)
        }
        composable("${NavigationRoute.ExternalSwitches.name}/{profileId}") {
            it.arguments?.getString("profileId")?.let { profileId ->
                SwitchListScreen(navController, SwitchType.EXTERNAL, profileId)
            }
        }
        composable(NavigationRoute.CameraSwitches.name) {
            SwitchListScreen(navController, SwitchType.CAMERA)
        }
        composable("${NavigationRoute.CameraSwitches.name}/{profileId}") {
            it.arguments?.getString("profileId")?.let { profileId ->
                SwitchListScreen(navController, SwitchType.CAMERA, profileId)
            }
        }
        composable(NavigationRoute.AddNewExternalSwitch.name) {
            AddEditExternalSwitchScreen(navController, it)
        }
        composable("${NavigationRoute.AddNewExternalSwitch.name}/{profileId}") {
            it.arguments?.getString("profileId")?.let { profileId ->
                AddEditExternalSwitchScreen(navController, it, profileId = profileId)
            }
        }
        composable("${NavigationRoute.EditExternalSwitch.name}/{code}") {
            it.arguments?.getString("code")?.let { code ->
                AddEditExternalSwitchScreen(navController, it, code)
            }
        }
        composable("${NavigationRoute.EditExternalSwitch.name}/{profileId}/{code}") {
            val profileId = it.arguments?.getString("profileId")
            val code = it.arguments?.getString("code")
            if (profileId != null && code != null) {
                AddEditExternalSwitchScreen(navController, it, code, profileId)
            }
        }
        composable(NavigationRoute.EnableAccessibilityService.name) {
            EnableAccessibilityServiceScreen(navController)
        }
        composable(NavigationRoute.AutoScanSettings.name) {
            AutoScanSettingsScreen(navController)
        }
        composable(NavigationRoute.AppScanTechniques.name) {
            com.enaboapps.switchify.screens.settings.scanning.AppScanTechniquesScreen(navController)
        }
        composable(NavigationRoute.AccessTechniqueSettings.name) {
            AccessTechniqueSettingsScreen(navController)
        }
        composable(NavigationRoute.AddNewCameraSwitch.name) {
            AddEditCameraSwitchScreen(navController, it)
        }
        composable("${NavigationRoute.AddNewCameraSwitch.name}/{profileId}") {
            it.arguments?.getString("profileId")?.let { profileId ->
                AddEditCameraSwitchScreen(navController, it, profileId = profileId)
            }
        }
        composable("${NavigationRoute.EditCameraSwitch.name}/{code}") {
            it.arguments?.getString("code")?.let { code ->
                AddEditCameraSwitchScreen(navController, it, code)
            }
        }
        composable("${NavigationRoute.EditCameraSwitch.name}/{profileId}/{code}") {
            val profileId = it.arguments?.getString("profileId")
            val code = it.arguments?.getString("code")
            if (profileId != null && code != null) {
                AddEditCameraSwitchScreen(navController, it, code, profileId)
            }
        }
        composable(NavigationRoute.Debug.name) {
            DebugScreen(navController)
        }
        composable(NavigationRoute.GesturePatterns.name) {
            GesturePatternsScreen(navController)
        }

        composable(NavigationRoute.UserFeedback.name) {
            UserFeedbackScreen(navController)
        }
        composable(NavigationRoute.Stats.name) {
            StatsScreen(navController)
        }
        composable(NavigationRoute.CameraSettings.name) {
            CameraSettingsScreen(navController)
        }
        composable(NavigationRoute.PauseSettings.name) {
            PauseSettingsScreen(navController)
        }
        composable(NavigationRoute.MenuCustomization.name) {
            MenuCustomizationPickerScreen(navController)
        }
        composable("${NavigationRoute.MenuCustomizationEdit.name}/{menuId}") {
            MenuId.fromStoredId(it.arguments?.getString("menuId"))
                ?.takeIf { menuId -> menuId in MenuId.customizable }
                ?.let { menuId -> MenuCustomizationScreen(navController, menuId) }
        }
        composable(NavigationRoute.FavouriteApps.name) {
            FavouriteAppsScreen(navController)
        }
        composable(NavigationRoute.AiModel.name) {
            AiModelScreen(navController)
        }
        composable(NavigationRoute.GemmaTerms.name) {
            GemmaTermsScreen(navController)
        }
        composable("${NavigationRoute.Tip.name}/{tipKey}") {
            it.arguments?.getString("tipKey")?.let { tipKey ->
                TipScreen(navController, tipKey)
            }
        }
        composable(NavigationRoute.PcControl.name) {
            PcControlScreen(navController)
        }
        composable(NavigationRoute.PcDiagnostics.name) { entry ->
            val pcControlEntry = remember(entry) {
                runCatching { navController.getBackStackEntry(NavigationRoute.PcControl.name) }.getOrNull()
            }
            if (pcControlEntry != null) ObservePcControlActivity(pcControlViewModel(pcControlEntry))
            PcDiagnosticsScreen(navController)
        }
        composable("${NavigationRoute.SwitchActionSelection.name}/{currentActionId}") {
            it.arguments?.getString("currentActionId")?.toIntOrNull()?.let { actionId ->
                SwitchActionSelectionScreen(navController, actionId, null)
            }
        }
        composable("${NavigationRoute.SwitchActionSelection.name}/{profileId}/{currentActionId}") {
            val profileId = it.arguments?.getString("profileId")
            val actionId = it.arguments?.getString("currentActionId")?.toIntOrNull()
            if (profileId != null && actionId != null) {
                SwitchActionSelectionScreen(navController, actionId, profileId)
            }
        }
        composable("${NavigationRoute.LongPressActions.name}/{code}") {
            it.arguments?.getString("code")?.let { code ->
                LongPressActionsScreen(navController, it, code)
            }
        }
        composable("${NavigationRoute.LongPressActions.name}/{profileId}/{code}") {
            val profileId = it.arguments?.getString("profileId")
            val code = it.arguments?.getString("code")
            if (profileId != null && code != null) {
                LongPressActionsScreen(navController, it, code, profileId)
            }
        }
    }
}
