package com.enaboapps.switchify.service.techniques

import com.enaboapps.switchify.service.techniques.AccessTechnique.Technique
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TechniqueFromStoredTest {

    @Test
    fun everyStoredValueParsesToItsTechnique() {
        val expected = mapOf(
            "point_scan" to Technique.POINT_SCAN,
            "radar" to Technique.RADAR,
            "item_scan" to Technique.ITEM_SCAN,
            "menu" to Technique.MENU
        )
        expected.forEach { (stored, technique) -> assertEquals(technique, Technique.fromStored(stored)) }
        assertEquals(expected.values.toSet(), Technique.entries.toSet())
    }

    @Test
    fun storedValuesAreUnchanged() {
        assertEquals(
            listOf("point_scan", "radar", "item_scan", "menu"),
            Technique.entries.map { it.storedValue }
        )
    }

    @Test
    fun legacyCursorValueReadsAsPointScan() {
        assertEquals(Technique.POINT_SCAN, Technique.fromStored("cursor"))
    }

    @Test
    fun missingOrUnknownValueReadsAsNull() {
        assertNull(Technique.fromStored(null))
        assertNull(Technique.fromStored(""))
        assertNull(Technique.fromStored("future_technique"))
        assertNull(Technique.fromStored("POINT_SCAN"))
    }

    @Test
    fun scanTechniquesAreOfferedInOrderWithoutMenu() {
        assertEquals(
            listOf(Technique.ITEM_SCAN, Technique.POINT_SCAN, Technique.RADAR),
            Technique.SCAN_TECHNIQUES
        )
    }
}
