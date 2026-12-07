package com.enaboapps.switchify.switches

import android.content.Context
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.scanning.ScanMode

/**
 * [hasUnknownActions] is true when a switch uses an action id this version does not know,
 * for example one written by a newer app version. Such a configuration is not valid.
 */
internal data class SwitchConfigValidationResult(
    val missingActions: Set<SwitchActionType>,
    val unsupportedActions: Set<SwitchActionType>,
    val hasUnknownActions: Boolean
) {
    val isValid: Boolean
        get() = missingActions.isEmpty() && unsupportedActions.isEmpty() && !hasUnknownActions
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
        val configured = SwitchHoldPolicy.configuredActions(events, holdEnabled).map { it.type }.toSet()
        val known = configured.filterNotNull().toSet()
        val supported = SupportedActionsPolicy.supportedActionTypesForMode(scanMode) + SwitchActionType.NONE
        return SwitchConfigValidationResult(
            missingActions = requiredActions(scanMode) - known,
            unsupportedActions = known - supported,
            hasUnknownActions = null in configured
        )
    }

    private fun requiredActions(scanMode: String): Set<SwitchActionType> = when (scanMode) {
        ScanMode.Modes.MODE_MANUAL -> setOf(
            SwitchActionType.SELECT,
            SwitchActionType.MOVE_TO_NEXT_ITEM,
            SwitchActionType.MOVE_TO_PREVIOUS_ITEM
        )

        else -> setOf(SwitchActionType.SELECT)
    }
}
