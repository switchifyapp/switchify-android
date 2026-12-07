package com.enaboapps.switchify.screens.settings

import android.Manifest
import android.app.Application
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.AnimatedTabContent
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.CameraPermissionHandler
import com.enaboapps.switchify.components.Panel
import com.enaboapps.switchify.components.PillTab
import com.enaboapps.switchify.components.PillTabRow
import com.enaboapps.switchify.components.PreferenceTimeStepper
import com.enaboapps.switchify.components.ScrollableView
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.nav.NavigationRoute
import com.enaboapps.switchify.screens.settings.models.CameraSettingsScreenModel
import com.enaboapps.switchify.screens.settings.search.SettingsSearchHighlight
import com.enaboapps.switchify.service.face.FacialGestureRegistry
import com.enaboapps.switchify.switches.CameraSwitchFacialGesture
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val viewModel: CameraSettingsScreenModel =
        viewModel { CameraSettingsScreenModel(context.applicationContext as Application) }

    BaseView(
        titleResId = R.string.screen_title_camera_settings,
        navController = navController,
        enableScroll = false
    ) {
        CameraPermissionHandler(
            permissionState = cameraPermissionState,
            onPermissionGranted = {
                CameraSettingsContent(
                    viewModel = viewModel,
                    lifecycleOwner = lifecycleOwner
                )
            },
            onNavigateBack = { navController.popBackStack() }
        )
    }
}

@Composable
private fun CameraSettingsContent(
    viewModel: CameraSettingsScreenModel,
    lifecycleOwner: LifecycleOwner
) {
    val detectedExpressions by viewModel.detectedExpressions.collectAsState()
    val isFaceDetected by viewModel.isFaceDetected.collectAsState()

    // Collect threshold state flows
    val smileTime by viewModel.smileTime.collectAsState()
    val leftWinkTime by viewModel.leftWinkTime.collectAsState()
    val rightWinkTime by viewModel.rightWinkTime.collectAsState()
    val blinkTime by viewModel.blinkTime.collectAsState()
    val puckerTime by viewModel.puckerTime.collectAsState()

    var previewView by remember { androidx.compose.runtime.mutableStateOf<PreviewView?>(null) }

    var selectedTabIndex by remember {
        mutableIntStateOf(SettingsSearchHighlight.initialTab(NavigationRoute.CameraSettings.name, 0))
    }
    val tabTitles = listOf(
        stringResource(R.string.tab_test_gestures),
        stringResource(R.string.tab_timing_settings)
    )

    LaunchedEffect(lifecycleOwner, previewView) {
        previewView?.let {
            viewModel.startCamera(lifecycleOwner, it)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.cleanup()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column {
            PillTabRow(
                tabs = tabTitles.map { PillTab(it) },
                selectedIndex = selectedTabIndex,
                onTabSelected = { selectedTabIndex = it },
                modifier = Modifier.padding(vertical = 8.dp)
            )

            AnimatedTabContent(targetState = selectedTabIndex) { tabIndex ->
                when (tabIndex) {
                    0 -> TestGesturesTab(
                        detectedExpressions = detectedExpressions,
                        isFaceDetected = isFaceDetected,
                        onAdjustTiming = { selectedTabIndex = 1 }
                    )

                    1 -> TimingSettingsTab(
                        viewModel = viewModel,
                        smileTime = smileTime,
                        leftWinkTime = leftWinkTime,
                        rightWinkTime = rightWinkTime,
                        blinkTime = blinkTime,
                        puckerTime = puckerTime
                    )
                }
            }
        }

        // Small persistent camera preview in bottom right
        Panel(
            modifier = Modifier
                .size(120.dp)
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            CameraPreview(
                onPreviewViewCreated = { previewView = it },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun CameraPreview(
    onPreviewViewCreated: (PreviewView) -> Unit,
    modifier: Modifier = Modifier
) {
    Panel(modifier = modifier) {
        AndroidView(
            factory = { context ->
                PreviewView(context).also { onPreviewViewCreated(it) }
            },
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
        )
    }
}

@Composable
private fun ExpressionFeedback(
    isFaceDetected: Boolean
) {
    if (!isFaceDetected) {
        Panel(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.errorContainer
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.no_face_detected),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
}


@Composable
private fun TestGesturesTab(
    detectedExpressions: Set<String>,
    isFaceDetected: Boolean,
    onAdjustTiming: () -> Unit
) {
    ScrollableView {
        Section(titleResId = R.string.section_title_expression_testing) {
            ExpressionFeedback(
                isFaceDetected = isFaceDetected
            )

            GestureQuickCheckGrid(detectedExpressions = detectedExpressions)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onAdjustTiming) {
                    Text(text = stringResource(R.string.tab_timing_settings))
                }
            }
        }
    }
}

@Composable
private fun GestureQuickCheckGrid(
    detectedExpressions: Set<String>
) {
    val gestures = FacialGestureRegistry.switchAssignableIds()

    val rows = gestures.chunked(3)

    Column(modifier = Modifier.padding(12.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { id ->
                    val active = detectedExpressions.contains(id)
                    val name = CameraSwitchFacialGesture(id).getName()
                    val tileColor by animateColorAsState(
                        targetValue = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "gestureTileColor"
                    )

                    val contentColor = if (active) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val detectionState = stringResource(
                        if (active) R.string.state_detected else R.string.state_not_detected
                    )

                    Panel(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .semantics(mergeDescendants = true) {
                                stateDescription = detectionState
                                liveRegion = LiveRegionMode.Polite
                            },
                        shape = MaterialTheme.shapes.medium,
                        containerColor = tileColor
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor,
                                textAlign = TextAlign.Center
                            )
                            if (active) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .size(20.dp)
                                )
                            }
                        }
                    }
                }

                repeat(3 - rowItems.size) {
                    Box(modifier = Modifier.weight(1f)) {}
                }
            }
        }

        Text(
            text = stringResource(R.string.camera_switch_requirements),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun TimingSettingsTab(
    viewModel: CameraSettingsScreenModel,
    smileTime: Long,
    leftWinkTime: Long,
    rightWinkTime: Long,
    blinkTime: Long,
    puckerTime: Long
) {
    ScrollableView {
        Section(titleResId = R.string.section_title_camera_switch_timing) {
            PreferenceTimeStepper(
                value = smileTime,
                titleResId = R.string.preference_title_smile_time,
                summaryResId = R.string.preference_summary_smile_time,
                min = 100,
                max = 5000,
                step = 100,
                onValueChanged = { viewModel.setSmileTime(it) }
            )

            PreferenceTimeStepper(
                value = leftWinkTime,
                titleResId = R.string.preference_title_left_wink_time,
                summaryResId = R.string.preference_summary_left_wink_time,
                min = 100,
                max = 3000,
                step = 50,
                onValueChanged = { viewModel.setLeftWinkTime(it) }
            )

            PreferenceTimeStepper(
                value = rightWinkTime,
                titleResId = R.string.preference_title_right_wink_time,
                summaryResId = R.string.preference_summary_right_wink_time,
                min = 100,
                max = 3000,
                step = 50,
                onValueChanged = { viewModel.setRightWinkTime(it) }
            )

            PreferenceTimeStepper(
                value = blinkTime,
                titleResId = R.string.preference_title_blink_time,
                summaryResId = R.string.preference_summary_blink_time,
                min = 100,
                max = 2000,
                step = 50,
                onValueChanged = { viewModel.setBlinkTime(it) }
            )

            PreferenceTimeStepper(
                value = puckerTime,
                titleResId = R.string.preference_title_pucker_time,
                summaryResId = R.string.preference_summary_pucker_time,
                min = 100,
                max = 3000,
                step = 100,
                onValueChanged = { viewModel.setPuckerTime(it) }
            )

        }
    }
}

 
