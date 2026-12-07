package com.enaboapps.switchify.screens.settings.shared

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.enaboapps.switchify.components.PreferenceTimeStepper
import com.enaboapps.switchify.components.rememberPreferenceState
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueSettings

/**
 * Sets how long each block stays highlighted, for any technique that scans blocks.
 */
@Composable
fun BlockScanSpeedStepper(
    settings: BlockTechniqueSettings,
    @StringRes titleResId: Int,
    @StringRes summaryResId: Int,
    @StringRes explanationResId: Int
) {
    val blockScanRate = rememberPreferenceState(settings::getBlockScanRate, settings::setBlockScanRate)
    PreferenceTimeStepper(
        value = blockScanRate.value,
        titleResId = titleResId,
        summaryResId = summaryResId,
        explanationResId = explanationResId,
        min = 100,
        max = 5000,
        step = 100,
        onValueChanged = blockScanRate::update
    )
}
