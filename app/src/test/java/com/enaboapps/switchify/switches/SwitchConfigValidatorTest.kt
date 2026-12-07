package com.enaboapps.switchify.switches

import com.enaboapps.switchify.service.scanning.ScanMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchConfigValidatorTest {
    @Test
    fun autoScanRequiresSelect() {
        val result = SwitchConfigValidator.validate(
            listOf(event("stop", SwitchActionType.STOP_SCANNING.id)),
            ScanMode.Modes.MODE_AUTO,
            true
        )

        assertFalse(result.isValid)
        assertEquals(setOf(SwitchActionType.SELECT), result.missingActions)
    }

    @Test
    fun manualScanRequiresSelectNextAndPreviousAcrossPressAndHold() {
        val result = SwitchConfigValidator.validate(
            listOf(
                event("select", SwitchActionType.SELECT.id, SwitchActionType.MOVE_TO_NEXT_ITEM.id),
                event("previous", SwitchActionType.MOVE_TO_PREVIOUS_ITEM.id)
            ),
            ScanMode.Modes.MODE_MANUAL,
            true
        )

        assertTrue(result.isValid)
    }

    @Test
    fun manualScanReportsEveryMissingAction() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchActionType.SELECT.id)),
            ScanMode.Modes.MODE_MANUAL,
            true
        )

        assertEquals(
            setOf(SwitchActionType.MOVE_TO_NEXT_ITEM, SwitchActionType.MOVE_TO_PREVIOUS_ITEM),
            result.missingActions
        )
    }

    @Test
    fun unknownAndUnsetScanModesAreValidatedAsAutoScan() {
        val selectOnly = listOf(event("select", SwitchActionType.SELECT.id))

        listOf("", "unknown").forEach { mode ->
            val result = SwitchConfigValidator.validate(selectOnly, mode, true)
            assertEquals(SwitchConfigValidator.validate(selectOnly, ScanMode.Modes.MODE_AUTO, true), result)
            assertTrue(result.isValid)
        }
    }

    @Test
    fun legacyDirectionalScanModeIsValidatedAsManualScan() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchActionType.SELECT.id)),
            "directional",
            true
        )

        assertEquals(
            setOf(SwitchActionType.MOVE_TO_NEXT_ITEM, SwitchActionType.MOVE_TO_PREVIOUS_ITEM),
            result.missingActions
        )
    }

    @Test
    fun actionsUnsupportedByTheScanModeAreRejected() {
        val result = SwitchConfigValidator.validate(
            listOf(
                event("select", SwitchActionType.SELECT.id),
                event("next", SwitchActionType.MOVE_TO_NEXT_ITEM.id),
                event("unknown", 999)
            ),
            ScanMode.Modes.MODE_AUTO,
            true
        )

        assertFalse(result.isValid)
        assertTrue(result.missingActions.isEmpty())
        assertEquals(setOf(SwitchActionType.MOVE_TO_NEXT_ITEM), result.unsupportedActions)
        assertTrue(result.hasUnknownActions)
    }

    @Test
    fun noActionIsAlwaysSupported() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchActionType.SELECT.id, SwitchActionType.NONE.id)),
            ScanMode.Modes.MODE_AUTO,
            true
        )

        assertTrue(result.isValid)
    }

    @Test
    fun disabledHoldActionsDoNotSatisfyRequirements() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchActionType.NONE.id, SwitchActionType.SELECT.id)),
            ScanMode.Modes.MODE_AUTO,
            false
        )

        assertFalse(result.isValid)
        assertEquals(setOf(SwitchActionType.SELECT), result.missingActions)
    }

    @Test
    fun disabledUnsupportedHoldActionsAreIgnored() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchActionType.SELECT.id, 999)),
            ScanMode.Modes.MODE_AUTO,
            false
        )

        assertTrue(result.isValid)
        assertTrue(result.unsupportedActions.isEmpty())
        assertFalse(result.hasUnknownActions)
    }

    private fun event(code: String, pressAction: Int, vararg holdActions: Int) = SwitchEvent(
        name = code,
        code = code,
        pressAction = SwitchAction(pressAction),
        holdActions = holdActions.map(::SwitchAction)
    )
}
