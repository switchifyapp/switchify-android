package com.enaboapps.switchify.service.utils

import com.enaboapps.switchify.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinuousLineSpeedUtilsTest {

    @Test
    fun `legacy levels map to expected presets`() {
        (1..5).forEach { level ->
            assertEquals(R.string.speed_preset_very_slow, ContinuousLineSpeedUtils.getDisplayNameRes(level))
        }
        (6..10).forEach { level ->
            assertEquals(R.string.speed_preset_slow, ContinuousLineSpeedUtils.getDisplayNameRes(level))
        }
        (11..15).forEach { level ->
            assertEquals(R.string.speed_preset_medium, ContinuousLineSpeedUtils.getDisplayNameRes(level))
        }
        (16..20).forEach { level ->
            assertEquals(R.string.speed_preset_fast, ContinuousLineSpeedUtils.getDisplayNameRes(level))
        }
        (21..25).forEach { level ->
            assertEquals(R.string.speed_preset_very_fast, ContinuousLineSpeedUtils.getDisplayNameRes(level))
        }
    }

    @Test
    fun `invalid levels map to medium`() {
        assertEquals(R.string.speed_preset_medium, ContinuousLineSpeedUtils.getDisplayNameRes(0))
        assertEquals(R.string.speed_preset_medium, ContinuousLineSpeedUtils.getDisplayNameRes(26))
    }

    @Test
    fun `default level is medium representative`() {
        assertEquals(13, ContinuousLineSpeedUtils.getDefaultSpeedLevel())
    }

    @Test
    fun `representative levels are stable`() {
        val representativeLevels = ContinuousLineSpeedUtils.getPresetOptions()
            .map { it.representativeLevel }

        assertEquals(listOf(3, 8, 13, 18, 23), representativeLevels)
    }

    @Test
    fun `linear speed increases by preset`() {
        val speeds = ContinuousLineSpeedUtils.getPresetOptions()
            .map { it.linearSpeedDpPerSecond }

        speeds.zipWithNext().forEach { (previous, next) ->
            assertTrue(next > previous)
        }
    }

    @Test
    fun `radar angular speed increases by preset`() {
        val speeds = ContinuousLineSpeedUtils.getPresetOptions()
            .map { it.radarAngularSpeedDegreesPerSecond }

        speeds.zipWithNext().forEach { (previous, next) ->
            assertTrue(next > previous)
        }
    }
}
