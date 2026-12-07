package com.enaboapps.switchify.service.techniques.radar

import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueModeLabels
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueSettings
import com.enaboapps.switchify.service.techniques.radar.sweep.RadarPivot
import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils

object RadarSettings : BlockTechniqueSettings(
    modeKey = PreferenceManager.Keys.PREFERENCE_KEY_RADAR_MODE,
    blockCountKey = PreferenceManager.Keys.PREFERENCE_KEY_RADAR_BLOCK_COUNT,
    blockScanRateKey = PreferenceManager.Keys.PREFERENCE_KEY_RADAR_BLOCK_SCAN_RATE,
    speedLevelKey = PreferenceManager.Keys.PREFERENCE_KEY_RADAR_SPEED_LEVEL,
    singleModeLabels = BlockTechniqueModeLabels(
        R.string.radar_mode_radar_only,
        R.string.radar_mode_desc_radar_only
    ),
    blockModeLabels = BlockTechniqueModeLabels(
        R.string.radar_mode_grid_radar,
        R.string.radar_mode_desc_grid_radar
    )
) {

    object StartingPosition {
        const val TOP = "top"
        const val BOTTOM = "bottom"
        const val CENTER = "center"
    }

    fun getAngularSpeedDegreesPerSecond(): Float =
        ContinuousLineSpeedUtils.getRadarAngularSpeedDegreesPerSecond(getSpeedLevel())

    fun isSlowDownThenSelectEnabled(): Boolean {
        return preferenceManager?.getBooleanValue(PreferenceManager.Keys.PREFERENCE_KEY_RADAR_SLOW_DOWN_THEN_SELECT)
            ?: false
    }

    fun setSlowDownThenSelectEnabled(enabled: Boolean) {
        preferenceManager?.setBooleanValue(
            PreferenceManager.Keys.PREFERENCE_KEY_RADAR_SLOW_DOWN_THEN_SELECT,
            enabled
        )
    }

    fun getStartingPosition(): String {
        return preferenceManager?.getStringValue(
            PreferenceManager.Keys.PREFERENCE_KEY_RADAR_STARTING_POSITION,
            StartingPosition.TOP
        ) ?: StartingPosition.TOP
    }

    fun setStartingPosition(position: String) {
        preferenceManager?.setStringValue(
            PreferenceManager.Keys.PREFERENCE_KEY_RADAR_STARTING_POSITION,
            position
        )
    }

    fun getPivot(): RadarPivot {
        return when (getStartingPosition()) {
            StartingPosition.BOTTOM -> RadarPivot.BOTTOM
            StartingPosition.CENTER -> RadarPivot.CENTER
            else -> RadarPivot.TOP
        }
    }
}
