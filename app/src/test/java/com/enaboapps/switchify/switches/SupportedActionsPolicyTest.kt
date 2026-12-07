package com.enaboapps.switchify.switches

import org.junit.Assert.*
import org.junit.Test

class SupportedActionsPolicyTest {
    @Test fun launchAndPcControlActionsAreSupportedInEveryMode() {
        listOf("auto", "manual", "unknown").forEach { mode ->
            val supported = SupportedActionsPolicy.supportedActionTypesForMode(mode)
            assertTrue(SwitchActionType.LAUNCH_APP in supported)
            assertTrue(SwitchActionType.SELECT in supported)
            assertTrue(SwitchActionType.OPEN_PC_MOUSE in supported)
            assertTrue(SwitchActionType.OPEN_PC_FORWARDING in supported)
            assertTrue(SwitchActionType.START_PC_FORWARDING in supported)
        }
        assertTrue(SwitchAction.actions.any { it.id == 17 } && SwitchAction.actions.any { it.id == 18 })
        assertTrue(SwitchAction.actions.any { it.id == 20 })
    }
}
