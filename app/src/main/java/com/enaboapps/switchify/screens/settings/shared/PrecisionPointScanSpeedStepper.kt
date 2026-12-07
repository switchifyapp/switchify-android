package com.enaboapps.switchify.screens.settings.shared

import androidx.compose.runtime.Composable
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.techniques.pointscan.PointScanSettings

@Composable
fun PrecisionPointScanSpeedStepper() {
    ContinuousLineSpeedSelector(
        value = PointScanSettings.getLineSpeedLevel(),
        titleResId = R.string.preference_title_precision_point_scan_speed,
        summaryResId = R.string.preference_summary_precision_point_scan_speed,
        onValueChanged = { newSpeedLevel ->
            PointScanSettings.setLineSpeedLevel(newSpeedLevel)
        }
    )
}
