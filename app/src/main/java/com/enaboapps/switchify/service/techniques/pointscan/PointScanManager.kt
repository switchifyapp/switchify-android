package com.enaboapps.switchify.service.techniques.pointscan

import android.content.Context
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueManager
import com.enaboapps.switchify.service.techniques.pointscan.line.PointScanLineManager

/** Point scan: crossing lines pick a point, optionally inside a chosen grid block. */
class PointScanManager(context: Context) :
    BlockTechniqueManager(context, PointScanSettings, ::PointScanLineManager)
