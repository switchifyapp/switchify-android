package com.enaboapps.switchify.service.stats

import com.enaboapps.switchify.switches.SwitchEventKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsEventTypeTest {

    @Test
    fun eventTypeStoredValuesAreUnchanged() {
        assertEquals("switch_press", StatsEventType.SWITCH_PRESS.storedValue)
        assertEquals("menu_open", StatsEventType.MENU_OPEN.storedValue)
    }

    @Test
    fun storedSwitchSubtypesRoundTrip() {
        val external = StatsSwitchSubtype(SwitchEventKind.EXTERNAL, "66")
        val camera = StatsSwitchSubtype(SwitchEventKind.CAMERA, "smile_left")

        assertEquals("external_66", external.storedValue)
        assertEquals("camera_smile_left", camera.storedValue)
        assertEquals(external, StatsSwitchSubtype.parse("external_66"))
        assertEquals(camera, StatsSwitchSubtype.parse("camera_smile_left"))
    }

    @Test
    fun unknownOrMissingSubtypeIsNull() {
        assertNull(StatsSwitchSubtype.parse(null))
        assertNull(StatsSwitchSubtype.parse("joystick_1"))
        assertNull(StatsSwitchSubtype.parse("external"))
    }
}
