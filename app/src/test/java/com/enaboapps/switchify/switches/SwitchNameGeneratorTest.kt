package com.enaboapps.switchify.switches

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwitchNameGeneratorTest {

    @Test
    fun stripsPrefixAndTitleCasesWords() {
        assertEquals("Button A", SwitchNameGenerator.fromKeyCodeString("KEYCODE_BUTTON_A"))
        assertEquals("Media Next", SwitchNameGenerator.fromKeyCodeString("KEYCODE_MEDIA_NEXT"))
        assertEquals("Dpad Up", SwitchNameGenerator.fromKeyCodeString("KEYCODE_DPAD_UP"))
    }

    @Test
    fun keepsShortTokensUppercase() {
        assertEquals("F1", SwitchNameGenerator.fromKeyCodeString("KEYCODE_F1"))
        assertEquals("A", SwitchNameGenerator.fromKeyCodeString("KEYCODE_A"))
        assertEquals("Numpad 5", SwitchNameGenerator.fromKeyCodeString("KEYCODE_NUMPAD_5"))
    }

    @Test
    fun hasNoNameForUnknownCodes() {
        assertNull(SwitchNameGenerator.fromKeyCodeString("999"))
        assertNull(SwitchNameGenerator.fromKeyCodeString(null))
        assertNull(SwitchNameGenerator.fromKeyCodeString(""))
    }
}
