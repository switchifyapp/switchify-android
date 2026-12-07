package com.enaboapps.switchify.service.techniques

import com.enaboapps.switchify.service.techniques.AccessTechnique.Technique
import org.junit.Assert.assertEquals
import org.junit.Test

class TechniqueFromStoredTest {

    @Test
    fun legacyCursorValueReadsAsPointScan() {
        assertEquals(Technique.POINT_SCAN, Technique.fromStored("cursor"))
    }

    @Test
    fun currentStoredValuesAreUnchanged() {
        listOf("point_scan", "radar", "item_scan", "menu").forEach { stored ->
            assertEquals(stored, Technique.fromStored(stored))
        }
    }

    @Test
    fun unknownValuePassesThroughUnchanged() {
        assertEquals("future_technique", Technique.fromStored("future_technique"))
    }
}
