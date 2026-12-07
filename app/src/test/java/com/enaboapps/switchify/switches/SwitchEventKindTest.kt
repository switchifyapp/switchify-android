package com.enaboapps.switchify.switches

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwitchEventKindTest {

    @Test
    fun everyStoredTypeParses() {
        assertEquals(SwitchEventKind.EXTERNAL, SwitchEventKind.fromWireValue("external"))
        assertEquals(SwitchEventKind.CAMERA, SwitchEventKind.fromWireValue("camera"))
        assertEquals("external", SwitchEventKind.EXTERNAL.wireValue)
        assertEquals("camera", SwitchEventKind.CAMERA.wireValue)
    }

    @Test
    fun unknownOrMissingTypeIsNull() {
        assertNull(SwitchEventKind.fromWireValue("joystick"))
        assertNull(SwitchEventKind.fromWireValue(""))
        assertNull(SwitchEventKind.fromWireValue(null))
    }

    @Test
    fun eventBuiltFromKindStoresTheSameType() {
        val event = SwitchEvent(SwitchEventKind.CAMERA, "Smile", "smile", SwitchAction(SwitchActionType.SELECT), emptyList())

        assertEquals("camera", event.type)
        assertEquals("camera", event.toMap()["type"])
        assertEquals(SwitchEventKind.CAMERA, event.kind)
    }
}
