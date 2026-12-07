package com.enaboapps.switchify.service.scanning

import android.content.Context
import android.os.SystemClock
import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils

/**
 * Drives a continuous scan in auto scan mode: calls [onFrame] every update
 * period with the time since the previous frame. Start, pause and resume do
 * nothing in manual scan mode.
 */
class ContinuousScanTicker(
    context: Context,
    onFrame: (elapsedMs: Long) -> Unit
) {
    private val scanSettings = ScanSettings(context)
    private val frameClock = ContinuousScanFrameClock(SystemClock::elapsedRealtime)
    private val scheduler = ScanningScheduler(context) { onFrame(frameClock.nextElapsedMs()) }

    fun start() {
        if (scheduler.isScanning() || !scanSettings.isAutoScanMode()) return
        frameClock.restart()
        scheduler.startScanning(
            initialDelay = ContinuousLineSpeedUtils.UPDATE_PERIOD_MS,
            period = ContinuousLineSpeedUtils.UPDATE_PERIOD_MS
        )
    }

    fun pause() {
        if (scanSettings.isAutoScanMode()) {
            scheduler.pauseScanning()
        }
    }

    fun resume() {
        if (scanSettings.isAutoScanMode()) {
            frameClock.restart()
            scheduler.resumeScanning()
        }
    }

    fun stop() {
        scheduler.stopScanning()
    }

    fun reset() {
        scheduler.stopScanning()
        frameClock.reset()
    }

    fun restartFrameClock() {
        frameClock.restart()
    }

    fun isScanning(): Boolean = scheduler.isScanning()

    fun shutdown() {
        scheduler.shutdown()
    }
}
