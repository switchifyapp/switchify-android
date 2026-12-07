package com.enaboapps.switchify.service.techniques.blocks

import com.enaboapps.switchify.service.techniques.AccessTechniqueInterface

/**
 * Picks a point on screen, or inside a block once [setBlock] has narrowed the
 * area: the point scan line or the radar sweep.
 */
interface BlockRefiner : AccessTechniqueInterface {
    fun setBlock(block: ScanBlock?)

    fun getCurrentBlock(): ScanBlock?

    fun isAutoScanning(): Boolean
}
