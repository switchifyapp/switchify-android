package com.enaboapps.switchify.switches

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchHoldPolicyTest {
    private val event = SwitchEvent(
        name = "Primary",
        code = "1",
        pressAction = SwitchAction(SwitchActionType.SELECT),
        holdActions = listOf(
            SwitchAction(SwitchActionType.MOVE_TO_NEXT_ITEM),
            SwitchAction(SwitchActionType.MOVE_TO_PREVIOUS_ITEM)
        )
    )

    @Test
    fun enabledHoldActionsRemainEffective() {
        assertEquals(event.holdActions, SwitchHoldPolicy.effectiveHoldActions(event, true))
    }

    @Test
    fun disabledHoldActionsAreHiddenWithoutChangingStoredActions() {
        val effective = SwitchHoldPolicy.effectiveHoldActions(event, false)

        assertTrue(effective.isEmpty())
        assertEquals(2, event.holdActions.size)
    }

    @Test
    fun configuredActionsExcludeDisabledHoldActions() {
        val configured = SwitchHoldPolicy.configuredActions(listOf(event), false)

        assertEquals(listOf(SwitchAction(SwitchActionType.SELECT)), configured)
    }
}
