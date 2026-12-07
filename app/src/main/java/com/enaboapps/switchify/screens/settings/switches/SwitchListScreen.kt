package com.enaboapps.switchify.screens.settings.switches

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.CameraPermissionHandler
import com.enaboapps.switchify.components.ScrollableView
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.SwitchAction
import com.enaboapps.switchify.components.SwitchListItem
import com.enaboapps.switchify.components.SwitchType
import com.enaboapps.switchify.components.rememberPreferenceManager
import com.enaboapps.switchify.nav.navigateIfResumed
import com.enaboapps.switchify.screens.settings.switches.models.SwitchListScreenModel
import com.enaboapps.switchify.switches.CameraSwitchFacialGesture
import com.enaboapps.switchify.switches.SWITCH_EVENT_TYPE_CAMERA
import com.enaboapps.switchify.switches.SWITCH_EVENT_TYPE_EXTERNAL
import com.enaboapps.switchify.switches.SwitchEvent
import com.enaboapps.switchify.switches.SwitchHoldPolicy
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

private data class SwitchListSpec(
    @StringRes val titleResId: Int,
    @StringRes val emptyMessageResId: Int,
    val switchEventType: String,
    val addRoute: (profileId: String) -> String,
    val editRoute: (profileId: String, code: String) -> String
)

private fun SwitchType.listSpec(): SwitchListSpec {
    return when (this) {
        SwitchType.EXTERNAL -> SwitchListSpec(
            titleResId = R.string.screen_title_external_switches,
            emptyMessageResId = R.string.switch_list_empty_external,
            switchEventType = SWITCH_EVENT_TYPE_EXTERNAL,
            addRoute = SwitchProfileRoutes::addExternalSwitch,
            editRoute = SwitchProfileRoutes::editExternalSwitch
        )

        SwitchType.CAMERA -> SwitchListSpec(
            titleResId = R.string.screen_title_camera_switches,
            emptyMessageResId = R.string.switch_list_empty_camera,
            switchEventType = SWITCH_EVENT_TYPE_CAMERA,
            addRoute = SwitchProfileRoutes::addCameraSwitch,
            editRoute = SwitchProfileRoutes::editCameraSwitch
        )
    }
}

/** Lists the switches of [switchType] in a switch profile, with a button to add another. */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SwitchListScreen(
    navController: NavController,
    switchType: SwitchType,
    profileId: String? = null
) {
    when (switchType) {
        SwitchType.EXTERNAL -> SwitchList(
            navController = navController,
            switchType = switchType,
            profileId = profileId,
            canAddSwitch = true,
            accessGate = { content -> content() }
        )

        SwitchType.CAMERA -> {
            val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
            SwitchList(
                navController = navController,
                switchType = switchType,
                profileId = profileId,
                canAddSwitch = cameraPermissionState.status.isGranted,
                accessGate = { content ->
                    CameraPermissionHandler(
                        permissionState = cameraPermissionState,
                        onPermissionGranted = content,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            )
        }
    }
}

@Composable
private fun SwitchList(
    navController: NavController,
    switchType: SwitchType,
    profileId: String?,
    canAddSwitch: Boolean,
    accessGate: @Composable (content: @Composable () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val spec = switchType.listSpec()
    val profileContext = rememberSwitchProfileContext(profileId)
    val targetProfileId = profileContext.targetProfileId
    HandleMissingSwitchProfile(profileContext, navController)
    val preferenceManager = rememberPreferenceManager()
    val switchHoldEnabled = remember(preferenceManager) { SwitchHoldPolicy.isEnabled(preferenceManager) }
    val model: SwitchListScreenModel = viewModel { SwitchListScreenModel(spec.switchEventType) }
    val switches by model.switches.collectAsStateWithLifecycle()

    LaunchedEffect(targetProfileId) {
        targetProfileId?.let { model.observe(context, it) }
    }

    BaseView(
        titleResId = spec.titleResId,
        navController = navController,
        navBarTrailingContent = {
            SwitchProfileIndicator(profileContext, navController)
        },
        padding = 0.dp,
        enableScroll = false,
        floatingActionButton = {
            if (canAddSwitch && targetProfileId != null) {
                FloatingActionButton(
                    onClick = { navController.navigateIfResumed(spec.addRoute(targetProfileId)) }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_baseline_add_24),
                        contentDescription = stringResource(R.string.button_add)
                    )
                }
            }
        }
    ) {
        targetProfileId?.let { resolvedProfileId ->
            accessGate {
                SwitchListContent(
                    switches = switches,
                    switchType = switchType,
                    emptyMessageResId = spec.emptyMessageResId,
                    switchHoldEnabled = switchHoldEnabled,
                    onSwitchClick = { switchEvent ->
                        navController.navigateIfResumed(spec.editRoute(resolvedProfileId, switchEvent.code))
                    }
                )
            }
        }
    }
}

@Composable
private fun SwitchListContent(
    switches: List<SwitchEvent>,
    switchType: SwitchType,
    @StringRes emptyMessageResId: Int,
    switchHoldEnabled: Boolean,
    onSwitchClick: (SwitchEvent) -> Unit
) {
    if (switches.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(emptyMessageResId),
                style = MaterialTheme.typography.titleMedium
            )
        }
    } else {
        ScrollableView {
            Section(titleResId = R.string.section_title_switches) {
                switches.forEach { switchEvent ->
                    SwitchEventItem(
                        switchEvent = switchEvent,
                        switchType = switchType,
                        switchHoldEnabled = switchHoldEnabled,
                        onClick = { onSwitchClick(switchEvent) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchEventItem(
    switchEvent: SwitchEvent,
    switchType: SwitchType,
    switchHoldEnabled: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val primaryTrigger = when (switchType) {
        SwitchType.EXTERNAL -> stringResource(R.string.switch_trigger_press)
        SwitchType.CAMERA -> CameraSwitchFacialGesture(switchEvent.code).getName()
    }
    val holdTrigger = stringResource(R.string.switch_trigger_hold)
    val secondaryActions = when (switchType) {
        SwitchType.EXTERNAL -> SwitchHoldPolicy.effectiveHoldActions(switchEvent, switchHoldEnabled)
            .map { holdAction ->
                SwitchAction(trigger = holdTrigger, actionName = holdAction.getDisplayName(context))
            }

        SwitchType.CAMERA -> emptyList()
    }

    SwitchListItem(
        switchName = switchEvent.name,
        switchType = switchType,
        primaryAction = SwitchAction(
            trigger = primaryTrigger,
            actionName = switchEvent.pressAction.getDisplayName(context)
        ),
        secondaryActions = secondaryActions,
        isEnabled = true,
        hasConfigurationIssues = false,
        onClick = onClick
    )
}
