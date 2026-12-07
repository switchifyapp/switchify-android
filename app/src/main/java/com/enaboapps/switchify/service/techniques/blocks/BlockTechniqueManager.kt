package com.enaboapps.switchify.service.techniques.blocks

import android.content.Context
import android.graphics.PointF
import com.enaboapps.switchify.service.gestures.GestureManager
import com.enaboapps.switchify.service.gestures.GesturePoint
import com.enaboapps.switchify.service.gestures.placement.FingerMode
import com.enaboapps.switchify.service.selection.SelectionHandler
import com.enaboapps.switchify.service.techniques.AccessTechniqueInterface

/**
 * Coordinates the optional block grid and a [BlockRefiner]. In single mode the
 * refiner covers the whole screen. In block mode the blocks are scanned first
 * and the refiner then works inside the chosen block. The chosen point is tapped.
 */
abstract class BlockTechniqueManager(
    context: Context,
    private val settings: BlockTechniqueSettings,
    createRefiner: (Context, onPointSelected: (PointF) -> Unit) -> BlockRefiner
) : AccessTechniqueInterface {
    init {
        settings.init(context)
    }

    private val blockManager = BlockManager(
        context,
        gridSizeProvider = settings::getBlockCount,
        scanRateProvider = settings::getBlockScanRate,
        onBlockSelected = ::setBlock
    )
    private val refiner = createRefiner(context, ::tapSelectedPoint)

    init {
        blockManager.initializeBlocks()
    }

    internal fun refreshStructure() {
        val shouldResume = blockManager.getScanTree().isAutoScanning() || refiner.isAutoScanning()
        resetForNextUse()
        blockManager.initializeBlocks()
        if (shouldResume) {
            startAutoScanning()
        }
    }

    internal fun refreshBlockTiming() {
        blockManager.refreshTiming()
    }

    private fun setBlock(position: Int) {
        val block = blockManager.getBlock(position)
        blockManager.enterRefinePhase()
        refiner.setBlock(block)
        refiner.startAutoScanning()
    }

    private fun tapSelectedPoint(point: PointF) {
        GesturePoint.x = point.x.toInt()
        GesturePoint.y = point.y.toInt()
        SelectionHandler.setSelectAction {
            GestureManager.instance.performTap(overrideFingerMode = FingerMode.ONE)
        }
        SelectionHandler.setStartScanningAction { startAutoScanning() }
        SelectionHandler.performSelectionAction()
        resetForNextUse()
    }

    private fun activeScanner(): AccessTechniqueInterface = when (settings.getMode()) {
        BlockTechniqueMode.SINGLE -> refiner
        BlockTechniqueMode.BLOCK -> if (refiner.getCurrentBlock() == null) blockManager.getScanTree() else refiner
    }

    override fun startAutoScanning() {
        if (settings.isBlockMode() && !blockManager.isInitialized()) {
            return
        }
        activeScanner().startAutoScanning()
    }

    override fun stopScanningAndReset() {
        super.stopScanningAndReset()
        activeScanner().stopScanningAndReset()
    }

    override fun resetUI() {
        resetForNextUse()
    }

    override fun resetForNextUse() {
        blockManager.resetForNextUse()
        refiner.resetForNextUse()
    }

    override fun pauseAutoScanning() {
        activeScanner().pauseAutoScanning()
    }

    override fun resumeAutoScanning() {
        activeScanner().resumeAutoScanning()
    }

    override fun swapScanDirection() {
        activeScanner().swapScanDirection()
    }

    override fun stepScanningForward() {
        activeScanner().stepScanningForward()
    }

    override fun stepScanningBackward() {
        activeScanner().stepScanningBackward()
    }

    override fun stepScanningUp() {
        activeScanner().stepScanningUp()
    }

    override fun stepScanningDown() {
        activeScanner().stepScanningDown()
    }

    override fun stepScanningLeft() {
        activeScanner().stepScanningLeft()
    }

    override fun stepScanningRight() {
        activeScanner().stepScanningRight()
    }

    override fun performSelectionAction() {
        blockManager.refreshTiming()
        activeScanner().performSelectionAction()
    }

    override fun cleanup() {
        super.cleanup()
        blockManager.cleanup()
        refiner.cleanup()
    }
}
