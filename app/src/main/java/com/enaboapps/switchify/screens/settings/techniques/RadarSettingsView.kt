package com.enaboapps.switchify.screens.settings.techniques

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.Picker
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.PreferenceValueSelector
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.rememberPreferenceState
import com.enaboapps.switchify.screens.settings.shared.BlockCountSection
import com.enaboapps.switchify.screens.settings.shared.BlockRadarSpeedStepper
import com.enaboapps.switchify.screens.settings.shared.RadarSpeedStepper
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueMode
import com.enaboapps.switchify.service.techniques.radar.RadarSettings

private val radarStartingPositions = listOf(
    RadarSettings.StartingPosition.TOP,
    RadarSettings.StartingPosition.BOTTOM,
    RadarSettings.StartingPosition.CENTER
)

@Composable
fun RadarSettingsView() {
    val context = LocalContext.current
    RadarSettings.init(context)

    val radarModes = BlockTechniqueMode.entries
    var currentMode by remember { mutableStateOf(RadarSettings.getMode()) }
    val slowDownThenSelect = rememberPreferenceState(
        RadarSettings::isSlowDownThenSelectEnabled,
        RadarSettings::setSlowDownThenSelectEnabled
    )
    val startingPosition = rememberPreferenceState(
        RadarSettings::getStartingPosition,
        RadarSettings::setStartingPosition
    )

    val startingPositionLabels = listOf(
        stringResource(R.string.radar_position_top),
        stringResource(R.string.radar_position_bottom),
        stringResource(R.string.radar_position_center)
    )
    val positionLabel = { index: Int -> startingPositionLabels.getOrElse(index) { "" } }

    Section(titleResId = R.string.section_title_radar_mode) {
        Picker(
            titleResId = R.string.picker_title_select_radar_mode,
            selectedItem = currentMode,
            items = radarModes,
            onItemSelected = { mode ->
                RadarSettings.setMode(mode)
                currentMode = mode
            },
            itemToString = { RadarSettings.getModeName(it) },
            itemDescription = { RadarSettings.getModeDescription(it) }
        )
    }

    Section(titleResId = R.string.section_title_radar_speed) {
        RadarSpeedStepper()

        AnimatedVisibility(
            visible = currentMode == BlockTechniqueMode.BLOCK,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            BlockRadarSpeedStepper()
        }
    }

    AnimatedVisibility(
        visible = currentMode == BlockTechniqueMode.BLOCK,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        BlockCountSection(
            initialBlockCount = RadarSettings.getBlockCount(),
            onBlockCountChanged = { RadarSettings.setBlockCount(it) }
        )
    }

    Section(titleResId = R.string.section_title_radar_interaction) {
        PreferenceSwitch(
            titleResId = R.string.preference_title_radar_slow_down_then_select,
            summaryResId = R.string.preference_summary_radar_slow_down_then_select,
            checked = slowDownThenSelect.value,
            onCheckedChange = slowDownThenSelect::update
        )

        PreferenceValueSelector(
            value = radarStartingPositions.indexOf(startingPosition.value).coerceAtLeast(0),
            titleResId = R.string.preference_title_radar_starting_position,
            summaryResId = R.string.preference_summary_radar_starting_position,
            values = radarStartingPositions.indices.toList().toIntArray(),
            buttonLabelFormatter = positionLabel,
            displayFormatter = positionLabel,
            onValueChanged = { index ->
                startingPosition.update(
                    radarStartingPositions.getOrElse(index) { RadarSettings.StartingPosition.TOP }
                )
            }
        )
    }
}
