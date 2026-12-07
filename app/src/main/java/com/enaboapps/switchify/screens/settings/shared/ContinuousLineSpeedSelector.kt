package com.enaboapps.switchify.screens.settings.shared

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import com.enaboapps.switchify.components.PreferenceValueSelector
import com.enaboapps.switchify.components.rememberPreferenceState
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueSettings
import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils

/**
 * Chooses one of the continuous line speed presets shared by point scan and radar.
 */
@Composable
fun ContinuousLineSpeedSelector(
    settings: BlockTechniqueSettings,
    @StringRes titleResId: Int,
    @StringRes summaryResId: Int
) {
    val resources = LocalResources.current
    val speedLevel = rememberPreferenceState(settings::getSpeedLevel, settings::setSpeedLevel)
    val speedLabel: (Int) -> String = { level ->
        resources.getString(ContinuousLineSpeedUtils.getDisplayNameRes(level))
    }
    PreferenceValueSelector(
        value = speedLevel.value,
        titleResId = titleResId,
        summaryResId = summaryResId,
        values = ContinuousLineSpeedUtils.getPresetOptions()
            .map { it.representativeLevel }
            .toIntArray(),
        buttonLabelFormatter = speedLabel,
        displayFormatter = speedLabel,
        onValueChanged = speedLevel::update
    )
}
