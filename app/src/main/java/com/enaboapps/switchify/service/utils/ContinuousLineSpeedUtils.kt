package com.enaboapps.switchify.service.utils

import android.content.Context
import androidx.annotation.StringRes
import com.enaboapps.switchify.R

data class ContinuousLineSpeedPreset(
    @StringRes val nameRes: Int,
    val representativeLevel: Int,
    val minLegacyLevel: Int,
    val maxLegacyLevel: Int,
    val linearSpeedDpPerSecond: Float,
    val radarAngularSpeedDegreesPerSecond: Float
)

object ContinuousLineSpeedUtils {

    const val UPDATE_PERIOD_MS = 33L

    private val defaultPreset = ContinuousLineSpeedPreset(
        nameRes = R.string.speed_preset_medium,
        representativeLevel = 13,
        minLegacyLevel = 11,
        maxLegacyLevel = 15,
        linearSpeedDpPerSecond = 120f,
        radarAngularSpeedDegreesPerSecond = 30f
    )

    private val presets = listOf(
        ContinuousLineSpeedPreset(
            nameRes = R.string.speed_preset_very_slow,
            representativeLevel = 3,
            minLegacyLevel = 1,
            maxLegacyLevel = 5,
            linearSpeedDpPerSecond = 45f,
            radarAngularSpeedDegreesPerSecond = 12f
        ),
        ContinuousLineSpeedPreset(
            nameRes = R.string.speed_preset_slow,
            representativeLevel = 8,
            minLegacyLevel = 6,
            maxLegacyLevel = 10,
            linearSpeedDpPerSecond = 75f,
            radarAngularSpeedDegreesPerSecond = 18f
        ),
        defaultPreset,
        ContinuousLineSpeedPreset(
            nameRes = R.string.speed_preset_fast,
            representativeLevel = 18,
            minLegacyLevel = 16,
            maxLegacyLevel = 20,
            linearSpeedDpPerSecond = 180f,
            radarAngularSpeedDegreesPerSecond = 45f
        ),
        ContinuousLineSpeedPreset(
            nameRes = R.string.speed_preset_very_fast,
            representativeLevel = 23,
            minLegacyLevel = 21,
            maxLegacyLevel = 25,
            linearSpeedDpPerSecond = 270f,
            radarAngularSpeedDegreesPerSecond = 60f
        )
    )

    fun getDefaultSpeedLevel(): Int = defaultPreset.representativeLevel

    fun getPresetForStoredLevel(level: Int): ContinuousLineSpeedPreset {
        return presets.firstOrNull { level in it.minLegacyLevel..it.maxLegacyLevel } ?: defaultPreset
    }

    fun getPresetOptions(): List<ContinuousLineSpeedPreset> = presets

    @StringRes
    fun getDisplayNameRes(level: Int): Int = getPresetForStoredLevel(level).nameRes

    fun getRepresentativeLevel(level: Int): Int = getPresetForStoredLevel(level).representativeLevel

    fun getLinearSpeedPxPerSecond(context: Context, level: Int): Float {
        return getPresetForStoredLevel(level).linearSpeedDpPerSecond * context.resources.displayMetrics.density
    }

    fun getRadarAngularSpeedDegreesPerSecond(level: Int): Float {
        return getPresetForStoredLevel(level).radarAngularSpeedDegreesPerSecond
    }

    fun isValidSpeedLevel(speedLevel: Int): Boolean = speedLevel in 1..25
}
