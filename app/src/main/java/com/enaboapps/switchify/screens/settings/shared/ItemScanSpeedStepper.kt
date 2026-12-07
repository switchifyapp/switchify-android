package com.enaboapps.switchify.screens.settings.shared

import androidx.compose.runtime.Composable
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.PreferenceTimeStepper
import com.enaboapps.switchify.components.rememberLongPreference

@Composable
fun ItemScanSpeedStepper() {
    val scanRate = rememberLongPreference(PreferenceManager.PREFERENCE_KEY_SCAN_RATE)

    PreferenceTimeStepper(
        value = scanRate.value,
        titleResId = R.string.preference_title_item_scan_speed,
        summaryResId = R.string.preference_summary_item_scan_speed,
        min = 200,
        max = 10000,
        step = 100,
        onValueChanged = scanRate::update
    )
}
