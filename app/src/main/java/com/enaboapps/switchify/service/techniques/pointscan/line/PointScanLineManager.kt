package com.enaboapps.switchify.service.techniques.pointscan.line

import android.content.Context
import android.graphics.PointF
import android.graphics.Rect
import com.enaboapps.switchify.service.scanning.ContinuousScanTicker
import com.enaboapps.switchify.service.scanning.ScanDirection
import com.enaboapps.switchify.service.scanning.ScanSettings
import com.enaboapps.switchify.service.scanning.ScanVisualConstants
import com.enaboapps.switchify.service.techniques.blocks.BlockRefiner
import com.enaboapps.switchify.service.techniques.blocks.ScanBlock
import com.enaboapps.switchify.service.techniques.pointscan.PointScanSettings
import com.enaboapps.switchify.service.utils.ContinuousLineSpeedUtils
import com.enaboapps.switchify.service.utils.ScreenUtils

class PointScanLineManager(
    private val context: Context,
    private val onPointSelected: (PointF) -> Unit
) : BlockRefiner {

    private val ticker = ContinuousScanTicker(context) { elapsedMs -> stepScanning(getAutoMovementDelta(elapsedMs)) }
    private var currentDirection: ScanDirection = ScanDirection.RIGHT
    private var currentX: Float = 0f
    private var currentY: Float = 0f
    private var currentBlock: ScanBlock? = null
    private val lineUI = LineUI(context)

    private val scanSettings = ScanSettings(context)

    private fun getScreenBounds(): Rect {
        return Rect(0, 0, ScreenUtils.getWidth(context), ScreenUtils.getHeight(context))
    }

    private fun stepManualScanning() {
        stepScanning(getManualMovementDelta())
    }

    private fun getAutoMovementDelta(elapsedMs: Long): Float {
        return PointScanSettings.getLinearSpeedPxPerSecond(context) * elapsedMs / 1000f
    }

    private fun getManualMovementDelta(): Float {
        return (PointScanSettings.getLinearSpeedPxPerSecond(context) * ContinuousLineSpeedUtils.UPDATE_PERIOD_MS / 1000f)
            .coerceAtLeast(1f)
    }

    private fun stepScanning(lineMovement: Float) {
        val lineThickness = ScreenUtils.dpToPx(context, ScanVisualConstants.CURSOR_LINE_DP)
        val bounds = currentBlock?.let { block ->
            Rect(
                block.left + lineThickness,
                block.top + lineThickness,
                block.right - lineThickness,
                block.bottom - lineThickness
            )
        } ?: getScreenBounds()

        when (currentDirection) {
            ScanDirection.LEFT -> {
                if (currentX > bounds.left + lineMovement) {
                    currentX -= lineMovement
                    lineUI.showXScanLine(currentX.toInt())
                } else {
                    currentX = bounds.right.toFloat()
                    lineUI.showXScanLine(currentX.toInt())
                }
            }

            ScanDirection.RIGHT -> {
                if (currentX < bounds.right - lineMovement) {
                    currentX += lineMovement
                    lineUI.showXScanLine(currentX.toInt())
                } else {
                    currentX = bounds.left.toFloat()
                    lineUI.showXScanLine(currentX.toInt())
                }
            }

            ScanDirection.UP -> {
                if (currentY > bounds.top + lineMovement) {
                    currentY -= lineMovement
                    lineUI.showYScanLine(currentY.toInt())
                } else {
                    currentY = bounds.bottom.toFloat()
                    lineUI.showYScanLine(currentY.toInt())
                }
            }

            ScanDirection.DOWN -> {
                if (currentY < bounds.bottom - lineMovement) {
                    currentY += lineMovement
                    lineUI.showYScanLine(currentY.toInt())
                } else {
                    currentY = bounds.top.toFloat()
                    lineUI.showYScanLine(currentY.toInt())
                }
            }
        }
    }

    override fun startAutoScanning() {
        ticker.start()
    }

    override fun stopScanningAndReset() {
        super.stopScanningAndReset()
        ticker.stop()
    }

    override fun resetUI() {
        lineUI.reset()
    }

    override fun pauseAutoScanning() {
        ticker.pause()
    }

    override fun resumeAutoScanning() {
        ticker.resume()
    }

    override fun stepScanningForward() {
        // If direction is left, swap to right, if up, swap to down
        currentDirection = when (currentDirection) {
            ScanDirection.LEFT -> ScanDirection.RIGHT
            ScanDirection.UP -> ScanDirection.DOWN
            else -> currentDirection
        }
        // Step scanning
        stepManualScanning()
    }

    override fun stepScanningBackward() {
        // If direction is right, swap to left, if down, swap to up
        currentDirection = when (currentDirection) {
            ScanDirection.RIGHT -> ScanDirection.LEFT
            ScanDirection.DOWN -> ScanDirection.UP
            else -> currentDirection
        }
        // Step scanning
        stepManualScanning()
    }

    override fun swapScanDirection() {
        currentDirection = when (currentDirection) {
            ScanDirection.LEFT -> ScanDirection.RIGHT
            ScanDirection.RIGHT -> ScanDirection.LEFT
            ScanDirection.UP -> ScanDirection.DOWN
            ScanDirection.DOWN -> ScanDirection.UP
        }
    }

    override fun performSelectionAction() {
        if (!ticker.isScanning() && scanSettings.isAutoScanMode()) {
            startAutoScanning()
            lineUI.showXScanLine(currentX.toInt())
            return
        }

        if (currentDirection == ScanDirection.LEFT || currentDirection == ScanDirection.RIGHT) {
            currentDirection = ScanDirection.DOWN
            lineUI.showYScanLine(currentY.toInt())

            return
        }

        onPointSelected(PointF(currentX, currentY))
    }

    override fun stepScanningUp() {
        currentDirection = ScanDirection.UP
        stepManualScanning()
    }

    override fun stepScanningDown() {
        currentDirection = ScanDirection.DOWN
        stepManualScanning()
    }

    override fun stepScanningLeft() {
        currentDirection = ScanDirection.LEFT
        stepManualScanning()
    }

    override fun stepScanningRight() {
        currentDirection = ScanDirection.RIGHT
        stepManualScanning()
    }

    override fun cleanup() {
        super.cleanup()
        ticker.shutdown()
    }

    override fun resetForNextUse() {
        ticker.reset() // can't use stopScanningAndReset() because it will recursively call resetForNextUse()
        lineUI.reset()
        currentBlock = null
        currentX = 0f
        currentY = 0f
        currentDirection = ScanDirection.RIGHT
    }

    override fun setBlock(block: ScanBlock?) {
        currentBlock = block
        lineUI.setBlock(block)
        currentX = block?.left?.toFloat() ?: 0f
        currentY = block?.top?.toFloat() ?: 0f
        lineUI.showXScanLine(currentX.toInt())
    }

    override fun getCurrentBlock(): ScanBlock? = currentBlock

    override fun isAutoScanning(): Boolean = ticker.isScanning()
}
