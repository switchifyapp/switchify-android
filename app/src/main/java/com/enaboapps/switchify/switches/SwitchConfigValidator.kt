package com.enaboapps.switchify.switches

import android.content.Context
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.scanning.ScanMode

internal data class SwitchConfigValidationResult(
    val missingActionIds: Set<Int>,
    val unsupportedActionIds: Set<Int>
) {
    val isValid: Boolean
        get() = missingActionIds.isEmpty() && unsupportedActionIds.isEmpty()
}

internal object SwitchConfigValidator {
    fun validate(context: Context, events: Iterable<SwitchEvent>): SwitchConfigValidationResult {
        val preferenceManager = PreferenceManager(context)
        return validate(
            events,
            preferenceManager.getStringValue(PreferenceManager.PREFERENCE_KEY_SCAN_MODE),
            SwitchHoldPolicy.isEnabled(preferenceManager)
        )
    }

    /**
     * Resolves [storedScanMode] through [ScanMode.fromId], so an unknown or unset mode is
     * validated as auto scan, the mode the scanning service runs in that case.
     */
    fun validate(
        events: Iterable<SwitchEvent>,
        storedScanMode: String,
        holdEnabled: Boolean
    ): SwitchConfigValidationResult {
        val scanMode = ScanMode.fromId(storedScanMode).id
        val configured = SwitchHoldPolicy.configuredActionIds(events, holdEnabled)
        val supported = SupportedActionsPolicy.supportedActionIdsForMode(scanMode) + SwitchActionType.NONE.id
        return SwitchConfigValidationResult(
            missingActionIds = requiredActionIds(scanMode) - configured,
            unsupportedActionIds = configured - supported
        )
    }

    private fun requiredActionIds(scanMode: String): Set<Int> = when (scanMode) {
        ScanMode.Modes.MODE_MANUAL -> setOf(
            SwitchActionType.SELECT.id,
            SwitchActionType.MOVE_TO_NEXT_ITEM.id,
            SwitchActionType.MOVE_TO_PREVIOUS_ITEM.id
        )

        else -> setOf(SwitchActionType.SELECT.id)
    }
}
