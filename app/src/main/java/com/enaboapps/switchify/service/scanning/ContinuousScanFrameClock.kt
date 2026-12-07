package com.enaboapps.switchify.service.scanning

import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils

/**
 * Measures the time between frames of a continuous scan (the point scan line or
 * the radar sweep) so movement follows the clock rather than the scheduler's
 * tick. A late frame is capped at [MAX_ELAPSED_MS] so the scan never jumps.
 */
class ContinuousScanFrameClock(private val now: () -> Long) {
    companion object {
        const val MIN_ELAPSED_MS = 1L
        const val MAX_ELAPSED_MS = 250L
    }

    private var lastFrameTime: Long? = null

    fun nextElapsedMs(): Long {
        val frameTime = now()
        val elapsedMs = lastFrameTime?.let { frameTime - it } ?: ContinuousLineSpeedUtils.UPDATE_PERIOD_MS
        lastFrameTime = frameTime
        return elapsedMs.coerceIn(MIN_ELAPSED_MS, MAX_ELAPSED_MS)
    }

    /** Starts timing from now, so a pause or a slow-down is not counted as movement. */
    fun restart() {
        lastFrameTime = now()
    }

    /** Forgets the last frame, so the next frame moves one update period. */
    fun reset() {
        lastFrameTime = null
    }
}
