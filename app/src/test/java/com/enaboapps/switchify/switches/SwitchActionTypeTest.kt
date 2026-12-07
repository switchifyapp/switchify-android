package com.enaboapps.switchify.switches

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwitchActionTypeTest {

    @Test
    fun everyStoredIdParsesToTheSameAction() {
        val stored = mapOf(
            0 to SwitchActionType.NONE,
            1 to SwitchActionType.SELECT,
            2 to SwitchActionType.STOP_SCANNING,
            3 to SwitchActionType.CHANGE_SCANNING_DIRECTION,
            4 to SwitchActionType.MOVE_TO_NEXT_ITEM,
            5 to SwitchActionType.MOVE_TO_PREVIOUS_ITEM,
            6 to SwitchActionType.TOGGLE_GESTURE_LOCK,
            7 to SwitchActionType.SYS_HOME,
            8 to SwitchActionType.SYS_BACK,
            9 to SwitchActionType.SYS_RECENTS,
            10 to SwitchActionType.SYS_QUICK_SETTINGS,
            11 to SwitchActionType.SYS_NOTIFICATIONS,
            12 to SwitchActionType.SYS_LOCK_SCREEN,
            13 to SwitchActionType.SYS_HEADSET_HOOK,
            14 to SwitchActionType.PAUSE,
            15 to SwitchActionType.TOGGLE_GESTURE_LOCK_REARM,
            16 to SwitchActionType.TOGGLE_GESTURE_REPEAT,
            17 to SwitchActionType.OPEN_PC_MOUSE,
            18 to SwitchActionType.OPEN_PC_FORWARDING,
            19 to SwitchActionType.LAUNCH_APP,
            20 to SwitchActionType.START_PC_FORWARDING
        )

        assertEquals(SwitchActionType.entries.size, stored.size)
        stored.forEach { (id, type) ->
            assertEquals(type, SwitchActionType.fromId(id))
            assertEquals(id, type.id)
            assertEquals(type, SwitchAction(id).type)
            assertEquals(id, SwitchAction(type).id)
        }
    }

    @Test
    fun unknownIdHasNoType() {
        assertNull(SwitchActionType.fromId(99))
        assertNull(SwitchAction(-1).type)
    }
}
