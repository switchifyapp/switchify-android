package com.enaboapps.switchify.service.techniques.pointscan

import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueModeLabels
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueSettings

object PointScanSettings : BlockTechniqueSettings(
    modeKey = PreferenceManager.Keys.PREFERENCE_KEY_CURSOR_MODE,
    blockCountKey = PreferenceManager.Keys.PREFERENCE_KEY_CURSOR_BLOCK_COUNT,
    blockScanRateKey = PreferenceManager.Keys.PREFERENCE_KEY_CURSOR_BLOCK_SCAN_RATE,
    speedLevelKey = PreferenceManager.Keys.PREFERENCE_KEY_POINT_SCAN_LINE_SPEED_LEVEL,
    singleModeLabels = BlockTechniqueModeLabels(
        R.string.point_scan_mode_line_only,
        R.string.point_scan_mode_desc_line_only
    ),
    blockModeLabels = BlockTechniqueModeLabels(
        R.string.point_scan_mode_grid_line,
        R.string.point_scan_mode_desc_grid_line
    )
)
