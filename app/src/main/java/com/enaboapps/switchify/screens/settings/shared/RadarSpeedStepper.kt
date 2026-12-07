package com.enaboapps.switchify.screens.settings.shared

import androidx.compose.runtime.Composable
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.techniques.radar.RadarSettings

@Composable
fun RadarSpeedStepper() {
    ContinuousLineSpeedSelector(
        settings = RadarSettings,
        titleResId = R.string.preference_title_radar_speed,
        summaryResId = R.string.preference_summary_radar_speed
    )
}
