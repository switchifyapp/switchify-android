package com.enaboapps.switchify.switches

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchActionTest {
    @Test
    fun actionsIncludesToggleGestureLockRearm() {
        val ids = SwitchAction.actions.map { it.id }

        assertTrue(ids.contains(SwitchActionType.TOGGLE_GESTURE_LOCK_REARM.id))
    }

    @Test
    fun actionsIncludesToggleGestureRepeat() {
        val ids = SwitchAction.actions.map { it.id }

        assertTrue(ids.contains(SwitchActionType.TOGGLE_GESTURE_REPEAT.id))
    }



    @Test
    fun actionIdsAreUnique() {
        val ids = SwitchAction.actions.map { it.id }

        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun toggleGestureLockRearmUsesStableAppendedId() {
        assertTrue(SwitchActionType.TOGGLE_GESTURE_LOCK_REARM.id == 15)
    }

    @Test
    fun toggleGestureRepeatUsesStableAppendedId() {
        assertTrue(SwitchActionType.TOGGLE_GESTURE_REPEAT.id == 16)
    }


}
