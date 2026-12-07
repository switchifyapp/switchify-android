package com.enaboapps.switchify.screens.settings.shared

import androidx.compose.runtime.Composable
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueMode
import com.enaboapps.switchify.service.techniques.pointscan.PointScanSettings

/**
 * Point scan line speed. The same stored speed is shown as the single line speed, or as the
 * precision speed inside a block when point scan uses blocks.
 */
@Composable
fun PointScanSpeedSelector(mode: BlockTechniqueMode) {
    when (mode) {
        BlockTechniqueMode.SINGLE -> ContinuousLineSpeedSelector(
            settings = PointScanSettings,
            titleResId = R.string.preference_title_single_point_scan_speed,
            summaryResId = R.string.preference_summary_single_point_scan_speed
        )

        BlockTechniqueMode.BLOCK -> ContinuousLineSpeedSelector(
            settings = PointScanSettings,
            titleResId = R.string.preference_title_precision_point_scan_speed,
            summaryResId = R.string.preference_summary_precision_point_scan_speed
        )
    }
}
