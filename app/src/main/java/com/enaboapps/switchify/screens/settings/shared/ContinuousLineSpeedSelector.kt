package com.enaboapps.switchify.screens.settings.shared

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import com.enaboapps.switchify.components.PreferenceValueSelector
import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils

/**
 * Chooses one of the continuous line speed presets shared by point scan and radar.
 */
@Composable
fun ContinuousLineSpeedSelector(
    value: Int,
    @StringRes titleResId: Int,
    @StringRes summaryResId: Int,
    onValueChanged: (Int) -> Unit
) {
    val resources = LocalResources.current
    val speedLabel: (Int) -> String = { speedLevel ->
        resources.getString(ContinuousLineSpeedUtils.getDisplayNameRes(speedLevel))
    }
    PreferenceValueSelector(
        value = value,
        titleResId = titleResId,
        summaryResId = summaryResId,
        values = ContinuousLineSpeedUtils.getPresetOptions()
            .map { it.representativeLevel }
            .toIntArray(),
        buttonLabelFormatter = speedLabel,
        displayFormatter = speedLabel,
        onValueChanged = onValueChanged
    )
}
