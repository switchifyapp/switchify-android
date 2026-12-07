package com.enaboapps.switchify.service.techniques.blocks

import android.content.Context
import com.enaboapps.switchify.service.techniques.AccessTechniqueUIBase

/**
 * Overlay for a [BlockRefiner]: its own cursor views plus the outline of the
 * block it is refining inside.
 */
abstract class BlockRefinerUI(context: Context) : AccessTechniqueUIBase() {
    private val blockOutline = BlockOutline(context, this)

    open fun setBlock(block: ScanBlock?) {
        blockOutline.show(block)
    }

    fun reset() {
        removeCursorViews()
        setBlock(null)
        hide()
    }

    /** Removes the refiner's own views and forgets them. */
    protected abstract fun removeCursorViews()
}
