package com.enaboapps.switchify.service.techniques.blocks

import android.content.Context
import androidx.annotation.StringRes
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils
import com.enaboapps.switchify.utils.Resources

/**
 * Whether a technique refines over the whole screen ([SINGLE]) or first scans a
 * block grid and refines inside the chosen block ([BLOCK]).
 */
enum class BlockTechniqueMode(val storedValue: String) {
    SINGLE("single"),
    BLOCK("block");

    companion object {
        fun fromStoredValue(storedValue: String?): BlockTechniqueMode =
            entries.firstOrNull { it.storedValue == storedValue } ?: SINGLE
    }
}

data class BlockTechniqueModeLabels(
    @StringRes val nameResId: Int,
    @StringRes val descriptionResId: Int
)

/**
 * Preferences shared by the techniques that can scan a block grid before
 * refining a point: the mode, the grid size, the block scan rate and the speed
 * of the refining line or sweep. Each technique supplies its own keys and labels.
 */
abstract class BlockTechniqueSettings(
    private val modeKey: String,
    private val blockCountKey: String,
    private val blockScanRateKey: String,
    private val speedLevelKey: String,
    private val singleModeLabels: BlockTechniqueModeLabels,
    private val blockModeLabels: BlockTechniqueModeLabels
) {
    companion object {
        const val DEFAULT_BLOCK_COUNT = 4
        const val DEFAULT_BLOCK_SCAN_RATE_MS = 1000L

        /** A grid needs at least one block per side; anything else falls back to the default. */
        fun parseBlockCount(storedValue: String?): Int =
            storedValue?.toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT_BLOCK_COUNT
    }

    protected var preferenceManager: PreferenceManager? = null
        private set

    fun init(context: Context) {
        preferenceManager = PreferenceManager(context)
    }

    fun getMode(): BlockTechniqueMode =
        BlockTechniqueMode.fromStoredValue(preferenceManager?.getStringValue(modeKey))

    fun setMode(mode: BlockTechniqueMode) {
        preferenceManager?.setStringValue(modeKey, mode.storedValue)
    }

    fun isBlockMode(): Boolean = getMode() == BlockTechniqueMode.BLOCK

    fun getModeName(mode: BlockTechniqueMode): String =
        Resources.getString(labelsFor(mode).nameResId)

    fun getModeDescription(mode: BlockTechniqueMode): String =
        Resources.getString(labelsFor(mode).descriptionResId)

    private fun labelsFor(mode: BlockTechniqueMode): BlockTechniqueModeLabels = when (mode) {
        BlockTechniqueMode.SINGLE -> singleModeLabels
        BlockTechniqueMode.BLOCK -> blockModeLabels
    }

    fun getBlockCount(): Int =
        parseBlockCount(preferenceManager?.getStringValue(blockCountKey, DEFAULT_BLOCK_COUNT.toString()))

    fun setBlockCount(count: Int) {
        preferenceManager?.setStringValue(blockCountKey, count.toString())
    }

    fun getBlockScanRate(): Long =
        preferenceManager?.getLongValue(blockScanRateKey, DEFAULT_BLOCK_SCAN_RATE_MS)
            ?: DEFAULT_BLOCK_SCAN_RATE_MS

    fun setBlockScanRate(rate: Long) {
        preferenceManager?.setLongValue(blockScanRateKey, rate)
    }

    fun getSpeedLevel(): Int {
        val defaultLevel = ContinuousLineSpeedUtils.getDefaultSpeedLevel()
        val storedLevel = preferenceManager?.getIntegerValue(speedLevelKey, defaultLevel) ?: defaultLevel
        return ContinuousLineSpeedUtils.getRepresentativeLevel(storedLevel)
    }

    fun setSpeedLevel(speedLevel: Int) {
        preferenceManager?.setIntegerValue(
            speedLevelKey,
            ContinuousLineSpeedUtils.getRepresentativeLevel(speedLevel)
        )
    }

    fun getLinearSpeedPxPerSecond(context: Context): Float =
        ContinuousLineSpeedUtils.getLinearSpeedPxPerSecond(context, getSpeedLevel())
}
