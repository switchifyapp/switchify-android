package com.enaboapps.switchify.service.techniques.radar

import android.content.Context
import com.enaboapps.switchify.service.techniques.blocks.BlockTechniqueManager
import com.enaboapps.switchify.service.techniques.radar.sweep.RadarSweepManager

/** Radar: a sweeping line and a travelling circle pick a point, optionally inside a chosen grid block. */
class RadarManager(context: Context) :
    BlockTechniqueManager(context, RadarSettings, ::RadarSweepManager)
