package com.enaboapps.switchify.service.scanning

import com.enaboapps.switchify.service.techniques.AccessTechnique

interface ScanModeController {
    fun currentTechnique(): AccessTechnique.Technique
    fun preferredTechnique(): AccessTechnique.Technique
    fun isTemporaryTechniqueActive(): Boolean
    fun setTemporaryTechnique(technique: AccessTechnique.Technique)
    fun restoreTemporaryTechnique(technique: AccessTechnique.Technique)
}

class ScanningManagerScanModeController(
    private val scanningManager: ScanningManager
) : ScanModeController {
    override fun currentTechnique(): AccessTechnique.Technique = AccessTechnique.getCurrentTechnique()
    override fun preferredTechnique(): AccessTechnique.Technique =
        if (currentTechnique() == AccessTechnique.Technique.MENU) {
            AccessTechnique.getStoredTechnique() ?: AccessTechnique.Technique.ITEM_SCAN
        } else {
            currentTechnique()
        }
    override fun isTemporaryTechniqueActive(): Boolean =
        AccessTechnique.isTemporaryTechniqueActive()
    override fun setTemporaryTechnique(technique: AccessTechnique.Technique) =
        scanningManager.setTemporaryScanType(technique)
    override fun restoreTemporaryTechnique(technique: AccessTechnique.Technique) =
        scanningManager.restoreTemporaryScanType(technique)
}

class TemporaryScanModeSession internal constructor(
    private val controller: ScanModeController,
    private val targetTechnique: AccessTechnique.Technique
) {
    constructor(
        scanningManager: ScanningManager,
        targetTechnique: AccessTechnique.Technique
    ) : this(ScanningManagerScanModeController(scanningManager), targetTechnique)

    private var previousTechnique: AccessTechnique.Technique? = null
    private var started = false
    private var overrideApplied = false

    fun start(): Boolean {
        if (started) return true
        if (controller.currentTechnique() == AccessTechnique.Technique.MENU) return false
        started = true
        previousTechnique = controller.preferredTechnique()
        if (controller.currentTechnique() != targetTechnique) {
            controller.setTemporaryTechnique(targetTechnique)
            overrideApplied = true
        }
        return true
    }

    fun close() {
        if (!started) return
        started = false
        val previous = previousTechnique ?: return
        previousTechnique = null
        if (!overrideApplied) return
        overrideApplied = false
        if (!controller.isTemporaryTechniqueActive() || controller.currentTechnique() != targetTechnique) return
        if (previous in AccessTechnique.Technique.SCAN_TECHNIQUES) controller.restoreTemporaryTechnique(previous)
    }
}
