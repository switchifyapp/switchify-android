package com.enaboapps.switchify.service.face.detection

import org.junit.Assert.assertEquals
import org.junit.Test

class HeadTurnSensitivityTest {
    @Test
    fun eachLevelKeepsItsThreshold() {
        assertEquals(
            listOf(5f, 8f, 12f, 15f, 18f, 22f, 25f, 28f, 32f, 35f),
            (1..10).map { HeadTurnSensitivity.thresholdDegrees(it) }
        )
    }

    @Test
    fun defaultLevelTurnsFifteenDegrees() {
        assertEquals(15f, HeadTurnSensitivity.thresholdDegrees(HeadTurnSensitivity.DEFAULT_LEVEL), 0f)
    }

    @Test
    fun levelsOutsideTheRangeClampToTheNearestLevel() {
        assertEquals(5f, HeadTurnSensitivity.thresholdDegrees(0), 0f)
        assertEquals(35f, HeadTurnSensitivity.thresholdDegrees(11), 0f)
    }
}
