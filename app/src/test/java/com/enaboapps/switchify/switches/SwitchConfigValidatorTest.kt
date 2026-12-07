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
            listOf(event("stop", SwitchAction.ACTION_STOP_SCANNING)),
            ScanMode.Modes.MODE_AUTO,
            true
        )

        assertFalse(result.isValid)
        assertEquals(setOf(SwitchAction.ACTION_SELECT), result.missingActionIds)
    }

    @Test
    fun manualScanRequiresSelectNextAndPreviousAcrossPressAndHold() {
        val result = SwitchConfigValidator.validate(
            listOf(
                event("select", SwitchAction.ACTION_SELECT, SwitchAction.ACTION_MOVE_TO_NEXT_ITEM),
                event("previous", SwitchAction.ACTION_MOVE_TO_PREVIOUS_ITEM)
            ),
            ScanMode.Modes.MODE_MANUAL,
            true
        )

        assertTrue(result.isValid)
    }

    @Test
    fun manualScanReportsEveryMissingAction() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchAction.ACTION_SELECT)),
            ScanMode.Modes.MODE_MANUAL,
            true
        )

        assertEquals(
            setOf(SwitchAction.ACTION_MOVE_TO_NEXT_ITEM, SwitchAction.ACTION_MOVE_TO_PREVIOUS_ITEM),
            result.missingActionIds
        )
    }

    @Test
    fun unknownAndUnsetScanModesAreValidatedAsAutoScan() {
        val selectOnly = listOf(event("select", SwitchAction.ACTION_SELECT))

        listOf("", "unknown").forEach { mode ->
            val result = SwitchConfigValidator.validate(selectOnly, mode, true)
            assertEquals(SwitchConfigValidator.validate(selectOnly, ScanMode.Modes.MODE_AUTO, true), result)
            assertTrue(result.isValid)
        }
    }

    @Test
    fun legacyDirectionalScanModeIsValidatedAsManualScan() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchAction.ACTION_SELECT)),
            "directional",
            true
        )

        assertEquals(
            setOf(SwitchAction.ACTION_MOVE_TO_NEXT_ITEM, SwitchAction.ACTION_MOVE_TO_PREVIOUS_ITEM),
            result.missingActionIds
        )
    }

    @Test
    fun actionsUnsupportedByTheScanModeAreRejected() {
        val result = SwitchConfigValidator.validate(
            listOf(
                event("select", SwitchAction.ACTION_SELECT),
                event("next", SwitchAction.ACTION_MOVE_TO_NEXT_ITEM),
                event("unknown", 999)
            ),
            ScanMode.Modes.MODE_AUTO,
            true
        )

        assertFalse(result.isValid)
        assertTrue(result.missingActionIds.isEmpty())
        assertEquals(setOf(SwitchAction.ACTION_MOVE_TO_NEXT_ITEM, 999), result.unsupportedActionIds)
    }

    @Test
    fun noActionIsAlwaysSupported() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchAction.ACTION_SELECT, SwitchAction.ACTION_NONE)),
            ScanMode.Modes.MODE_AUTO,
            true
        )

        assertTrue(result.isValid)
    }

    @Test
    fun disabledHoldActionsDoNotSatisfyRequirements() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchAction.ACTION_NONE, SwitchAction.ACTION_SELECT)),
            ScanMode.Modes.MODE_AUTO,
            false
        )

        assertFalse(result.isValid)
        assertEquals(setOf(SwitchAction.ACTION_SELECT), result.missingActionIds)
    }

    @Test
    fun disabledUnsupportedHoldActionsAreIgnored() {
        val result = SwitchConfigValidator.validate(
            listOf(event("select", SwitchAction.ACTION_SELECT, 999)),
            ScanMode.Modes.MODE_AUTO,
            false
        )

        assertTrue(result.isValid)
        assertTrue(result.unsupportedActionIds.isEmpty())
    }

    private fun event(code: String, pressAction: Int, vararg holdActions: Int) = SwitchEvent(
        name = code,
        code = code,
        pressAction = SwitchAction(pressAction),
        holdActions = holdActions.map(::SwitchAction)
    )
}
