package com.enaboapps.switchify.screens.settings.shared

import androidx.compose.runtime.Composable
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.techniques.radar.RadarSettings

@Composable
fun BlockRadarSpeedStepper() {
    BlockScanSpeedStepper(
        settings = RadarSettings,
        titleResId = R.string.preference_title_block_radar_speed,
        summaryResId = R.string.preference_summary_block_radar_speed,
        explanationResId = R.string.feature_explanation_block_radar_speed
    )
}
