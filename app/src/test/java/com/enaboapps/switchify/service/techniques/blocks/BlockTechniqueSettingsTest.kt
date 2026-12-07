package com.enaboapps.switchify.service.techniques.blocks

import org.junit.Assert.assertEquals
import org.junit.Test

class BlockTechniqueSettingsTest {
    @Test
    fun storedBlockCountIsUsedWhenItIsAPositiveNumber() {
        assertEquals(2, BlockTechniqueSettings.parseBlockCount("2"))
        assertEquals(10, BlockTechniqueSettings.parseBlockCount("10"))
    }

    @Test
    fun malformedBlockCountFallsBackToTheDefault() {
        listOf(null, "", "four", "4.5", "0", "-3").forEach { stored ->
            assertEquals(
                BlockTechniqueSettings.DEFAULT_BLOCK_COUNT,
                BlockTechniqueSettings.parseBlockCount(stored)
            )
        }
    }

    @Test
    fun modesKeepTheirStoredValues() {
        assertEquals("single", BlockTechniqueMode.SINGLE.storedValue)
        assertEquals("block", BlockTechniqueMode.BLOCK.storedValue)
        BlockTechniqueMode.entries.forEach { mode ->
            assertEquals(mode, BlockTechniqueMode.fromStoredValue(mode.storedValue))
        }
    }

    @Test
    fun unknownOrMissingModeFallsBackToSingle() {
        listOf(null, "", "BLOCK", "grid").forEach { stored ->
            assertEquals(BlockTechniqueMode.SINGLE, BlockTechniqueMode.fromStoredValue(stored))
        }
    }
}
