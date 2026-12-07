package com.enaboapps.switchify.service.scanning

import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ContinuousScanFrameClockTest {
    private var now = 10_000L
    private val clock = ContinuousScanFrameClock { now }

    @Test
    fun firstFrameMovesOneUpdatePeriod() {
        assertEquals(ContinuousLineSpeedUtils.UPDATE_PERIOD_MS, clock.nextElapsedMs())
    }

    @Test
    fun laterFramesMeasureTimeSinceThePreviousFrame() {
        clock.nextElapsedMs()
        now += 40L
        assertEquals(40L, clock.nextElapsedMs())
    }

    @Test
    fun restartTimesFromNow() {
        clock.nextElapsedMs()
        now += 5_000L
        clock.restart()
        now += 20L
        assertEquals(20L, clock.nextElapsedMs())
    }

    @Test
    fun longGapIsCapped() {
        clock.restart()
        now += 5_000L
        assertEquals(ContinuousScanFrameClock.MAX_ELAPSED_MS, clock.nextElapsedMs())
    }

    @Test
    fun zeroOrBackwardsGapIsRaisedToTheMinimum() {
        clock.restart()
        assertEquals(ContinuousScanFrameClock.MIN_ELAPSED_MS, clock.nextElapsedMs())
        now -= 10L
        assertEquals(ContinuousScanFrameClock.MIN_ELAPSED_MS, clock.nextElapsedMs())
    }

    @Test
    fun resetForgetsThePreviousFrame() {
        clock.restart()
        now += 100L
        clock.reset()
        assertEquals(ContinuousLineSpeedUtils.UPDATE_PERIOD_MS, clock.nextElapsedMs())
    }
}
