package com.enaboapps.switchify.pc.remote.actions

import com.enaboapps.switchify.pc.protocol.PcModifierKey
import org.junit.Assert.assertEquals
import org.junit.Test

class PcActionCatalogTest {

    @Test
    fun keyboardAndWindowActionIdsMatchStoredLayouts() {
        assertEquals(
            listOf("modifier.Ctrl", "modifier.Alt", "modifier.Shift", "modifier.Meta"),
            PcActionCatalog.idsIn(PcActionCategory.Modifiers)
        )
        assertEquals(
            listOf(
                "window.switchNext", "window.switchPrevious", "window.taskView", "window.showDesktop",
                "window.minimizeFocused", "window.maximizeFocused", "window.closeFocused"
            ),
            PcActionCatalog.idsIn(PcActionCategory.Windows)
        )
        assertEquals(
            listOf("shortcut.A", "shortcut.C", "shortcut.V", "shortcut.X"),
            PcActionCatalog.idsIn(PcActionCategory.Shortcuts)
        )
        assertEquals(
            listOf(
                "key.Backspace", "key.Enter", "key.Escape", "key.Tab",
                "key.ArrowLeft", "key.ArrowUp", "key.ArrowDown", "key.ArrowRight"
            ),
            PcActionCatalog.idsIn(PcActionCategory.PcKeys)
        )
    }

    @Test
    fun everyKeyActionCarriesItsOwnKeyAndName() {
        PcKey.entries.forEach { key ->
            val action = PcActionCatalog.get("key.${key.protocolValue}")
            assertEquals(PcActionBehavior.Key(key), action?.behavior)
            assertEquals(key.nameRes, action?.nameRes)
        }
    }

    @Test
    fun modifierWireValuesAreUnchanged() {
        assertEquals(listOf("Ctrl", "Alt", "Shift", "Meta"), PcModifierKey.entries.map { it.protocolValue })
    }
}
