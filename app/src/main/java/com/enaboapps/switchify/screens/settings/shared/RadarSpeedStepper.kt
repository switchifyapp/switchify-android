package com.enaboapps.switchify.screens.settings.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.techniques.radar.RadarSettings

@Composable
fun RadarSpeedStepper() {
    val context = LocalContext.current

    // Initialize RadarSettings if not already done
    RadarSettings.init(context)

    ContinuousLineSpeedSelector(
        value = RadarSettings.getSpeedLevel(),
        titleResId = R.string.preference_title_radar_speed,
        summaryResId = R.string.preference_summary_radar_speed,
        onValueChanged = { newSpeedLevel ->
            RadarSettings.setSpeedLevel(newSpeedLevel)
        }
    )
}
