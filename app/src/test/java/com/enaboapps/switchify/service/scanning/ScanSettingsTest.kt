package com.enaboapps.switchify.service.scanning

import org.junit.Assert.assertEquals
import org.junit.Test

class ScanSettingsTest {
    @Test
    fun storedScanCyclesAreUsedWhenTheyAreANumber() {
        assertEquals(1, ScanSettings.parseScanCycles("1"))
        assertEquals(10, ScanSettings.parseScanCycles("10"))
    }

    @Test
    fun malformedScanCyclesFallBackToTheDefault() {
        listOf(null, "", "three", "2.5").forEach { stored ->
            assertEquals(ScanSettings.DEFAULT_SCAN_CYCLES, ScanSettings.parseScanCycles(stored))
        }
    }
}
