package com.enaboapps.switchify.service.scanning

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.enaboapps.switchify.pc.control.PcControlLink
import com.enaboapps.switchify.pc.remote.PcRemoteSurface
import com.enaboapps.switchify.service.actions.GlobalActionManager
import com.enaboapps.switchify.service.core.ServiceCore
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.core.Tasks
import com.enaboapps.switchify.service.gestures.GestureLockManager
import com.enaboapps.switchify.service.gestures.GestureManager
import com.enaboapps.switchify.service.gestures.GestureRepeatManager
import com.enaboapps.switchify.service.gestures.visuals.GestureTargetIndicatorController
import com.enaboapps.switchify.service.menu.MenuManager
import com.enaboapps.switchify.service.selection.SelectionHandler
import com.enaboapps.switchify.service.scanning.preferences.ScanPreferenceEffect
import com.enaboapps.switchify.service.scanning.preferences.ScanPreferenceUpdatePlan
import com.enaboapps.switchify.service.techniques.AccessTechnique
import com.enaboapps.switchify.service.techniques.AccessTechniqueInterface
import com.enaboapps.switchify.service.techniques.ActiveAccessTechnique
import com.enaboapps.switchify.service.techniques.nodes.Node
import com.enaboapps.switchify.service.techniques.nodes.scanners.NodeScannerUI
import com.enaboapps.switchify.service.window.SwitchifyAccessibilityWindow
import com.enaboapps.switchify.switches.SwitchAction
import com.enaboapps.switchify.switches.SwitchActionType
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger

/**
 * ScanningManager is responsible for managing the scanning process in the application.
 * It coordinates different scanning methods (point scan, radar, item scan) and handles user actions.
 *
 * @property accessibilityService The accessibility service instance used for system-level actions.
 */
class ScanningManager(
    private val accessibilityService: SwitchifyAccessibilityService,
    private val gestureTargetIndicator: GestureTargetIndicatorController
) {
    companion object {
        private const val TAG = "ScanningManager"
        private const val SCAN_METHOD_CHANGE_TIMEOUT_MS = 1000L
        private const val TARGET_MISSING_LOG_INTERVAL_MS = 30000L
    }

    private var isAcceptingActions = true
    private var lastTargetMissingLogMs = 0L

    // Active scan method manager
    private val activeScanMethod = ActiveAccessTechnique(accessibilityService)


    private val appScanTechniqueOverrideCoordinator = AppScanTechniqueOverrideCoordinator(
        ScanningManagerScanModeController(this),
        AppScanTechniqueSettings(accessibilityService)
    )

    private val emptyNodesFallback = EmptyNodesFallback(ScanningManagerScanModeController(this))

    @Volatile
    private var foregroundPackageName: String? = null

    private var moveRepeatManager: MoveRepeatManager? = MoveRepeatManager(accessibilityService)

    // Scan settings
    private val scanSettings = ScanSettings(accessibilityService)

    /**
     * Provides the current active scanning state method on the current scanning method.
     */
    private val currentScanMethod: AccessTechniqueInterface
        get() = activeScanMethod.currentAccessTechnique

    /**
     * Provides access to the active scan method manager
     */
    fun getActiveScanMethod(): ActiveAccessTechnique = activeScanMethod


    init {
        activeScanMethod.setOnScanningStartCallback {
            if (scanSettings.getAutomaticallyStartScanAfterSelection()) {
                currentScanMethod.startAutoScanning()
            }
        }
    }

    /**
     * Sets up the scanning manager, initializing necessary components.
     */
    fun setup() {
        SwitchifyAccessibilityWindow.instance.setup(accessibilityService)
        SwitchifyAccessibilityWindow.instance.show()
        MenuManager.getInstance().setup(this, accessibilityService, gestureTargetIndicator)
    }

    /**
     * Updates the nodes in the SystemNodeScanner with the current layout information.
     *
     * @param nodes List of Node instances representing the current screen layout.
     */
    fun updateActionableNodes(nodes: List<Node>, source: String? = null) {
        if (nodes.isNotEmpty() && emptyNodesFallback.isActive) {
            Log.d(TAG, "Actionable nodes available again - restoring item scan")
            emptyNodesFallback.onNodesAvailable()
        }
        activeScanMethod.updateActionableNodes(nodes, source)
    }

    /**
     * Called by the node scanner when the screen has had nothing scannable for a while.
     * Falls back to point scan without changing the saved technique.
     */
    internal fun enterEmptyNodesFallback(): Boolean = emptyNodesFallback.enter()

    /**
     * Updates the nodes in the KeyboardScanner with the current layout information.
     *
     * @param nodes List of Node instances representing the current screen layout.
     */
    fun updateKeyboardNodes(nodes: List<Node>, source: String? = null) {
        activeScanMethod.updateKeyboardNodes(nodes, source)
    }

    fun setPointScanType() {
        if (!appScanTechniqueOverrideCoordinator.selectForCurrentVisit(AccessTechnique.Technique.POINT_SCAN)) {
            setType(AccessTechnique.Technique.POINT_SCAN, TechniqueChange.PERSISTENT)
        }
    }

    /**
     * Sets the scanning method to radar type.
     */
    fun setRadarType() {
        if (!appScanTechniqueOverrideCoordinator.selectForCurrentVisit(AccessTechnique.Technique.RADAR)) {
            setType(AccessTechnique.Technique.RADAR, TechniqueChange.PERSISTENT)
        }
    }

    /**
     * Sets the scanning method to item scan type and starts the timeout to revert to point scan.
     */
    fun setItemScanType() {
        if (!appScanTechniqueOverrideCoordinator.selectForCurrentVisit(AccessTechnique.Technique.ITEM_SCAN)) {
            setType(AccessTechnique.Technique.ITEM_SCAN, TechniqueChange.PERSISTENT)
        }
    }

    internal fun setTemporaryScanType(type: String) {
        setType(type, TechniqueChange.TEMPORARY)
    }

    internal fun restoreTemporaryScanType(type: String) {
        setType(type, TechniqueChange.RESTORE)
    }

    internal suspend fun updateForegroundApplication(packageName: String?) {
        foregroundPackageName = packageName
        appScanTechniqueOverrideCoordinator.onForegroundApplicationChanged(packageName)
    }

    fun currentForegroundPackage(): String? = foregroundPackageName

    internal fun clearAppScanTechniqueOverride() {
        foregroundPackageName = null
        appScanTechniqueOverrideCoordinator.clear()
    }

    internal fun refreshAppScanTechniqueOverride() {
        appScanTechniqueOverrideCoordinator.refreshForegroundOverride()
    }

    internal fun applyPreferenceUpdate(plan: ScanPreferenceUpdatePlan) {
        if (plan.contains(ScanPreferenceEffect.REFRESH_APP_RULES)) {
            appScanTechniqueOverrideCoordinator.refreshForegroundOverride()
        }
        if (plan.contains(ScanPreferenceEffect.REFRESH_HIGHLIGHT)) {
            NodeScannerUI.instance.refreshPreferences()
        }
        if (plan.contains(ScanPreferenceEffect.RESET_SCAN_MODE)) {
            activeScanMethod.resetForScanModeChange()
            return
        }
        if (plan.contains(ScanPreferenceEffect.REFRESH_ITEM_STRUCTURE)) {
            activeScanMethod.refreshItemScanConfiguration()
        } else if (plan.contains(ScanPreferenceEffect.REFRESH_ITEM_TIMING)) {
            activeScanMethod.refreshItemScanTiming()
        }
        if (plan.contains(ScanPreferenceEffect.REFRESH_POINT_STRUCTURE)) {
            activeScanMethod.refreshPointScanStructure()
        } else if (plan.contains(ScanPreferenceEffect.REFRESH_POINT_TIMING)) {
            activeScanMethod.refreshPointScanTiming()
        }
        if (plan.contains(ScanPreferenceEffect.REFRESH_RADAR_STRUCTURE)) {
            activeScanMethod.refreshRadarStructure()
        } else if (plan.contains(ScanPreferenceEffect.REFRESH_RADAR_TIMING)) {
            activeScanMethod.refreshRadarTiming()
        }
    }

    /**
     * Sets the scanning method to menu type.
     */
    fun setMenuType() {
        setType(AccessTechnique.Technique.MENU, TechniqueChange.PERSISTENT)
    }

    /**
     * Helper method to set the scanning method type and perform necessary cleanup.
     *
     * @param type The AccessTechnique.Technique to set. Must be a valid type.
     */
    private fun setType(type: String, change: TechniqueChange) {
        val previousType = AccessTechnique.getCurrentTechnique()
        startAcceptingActionsTimeout()
        if (change == TechniqueChange.PERSISTENT) emptyNodesFallback.drop()
        when (change) {
            TechniqueChange.PERSISTENT -> AccessTechnique.setCurrentTechnique(type)
            TechniqueChange.TEMPORARY -> AccessTechnique.setTemporaryTechnique(type)
            TechniqueChange.RESTORE -> AccessTechnique.restoreTemporaryTechnique(type)
        }
        NodeScannerUI.instance.hideAll()
        activeScanMethod.resetNodeScanner()
        if (type == AccessTechnique.Technique.ITEM_SCAN) {
            SelectionHandler.setStartScanningAction { activeScanMethod.currentAccessTechnique.startAutoScanning() }
            activeScanMethod.getNodeScanner().startTimeoutToRevertToCursor()
        }
        if (previousType != type) {
            Logger.log(
                LogEvent.ScanModeChanged,
                data = mapOf(
                    "result" to "success",
                    "from" to previousType,
                    "to" to type
                )
            )
        }
    }

    /**
     * Starts the timeout to pause accepting actions.
     */
    private fun startAcceptingActionsTimeout() {
        isAcceptingActions = false
        Handler(Looper.getMainLooper()).postDelayed({
            isAcceptingActions = true
        }, SCAN_METHOD_CHANGE_TIMEOUT_MS)
    }

    /**
     * Performs the selection action for the current scanning state.
     */
    fun select() {
        if (!isAcceptingActions) return
        try {
            currentScanMethod.performSelectionAction()
        } catch (e: Exception) {
            val now = System.currentTimeMillis()
            if (now - lastTargetMissingLogMs >= TARGET_MISSING_LOG_INTERVAL_MS) {
                Logger.log(
                    LogEvent.ScanTargetMissing,
                    data = mapOf(
                        "result" to "missing",
                        "reason" to "selection_target_unavailable",
                        "technique" to AccessTechnique.getCurrentTechnique(),
                        "sample_interval_ms" to TARGET_MISSING_LOG_INTERVAL_MS
                    ),
                    throwable = e
                )
                lastTargetMissingLogMs = now
            }
            throw e
        }
    }

    fun checkOngoingTasks(): Boolean {
        return Tasks.getInstance().stopOngoingTaskForSwitchPress()
    }

    /**
     * Performs the specified action based on the SwitchAction type.
     */
    fun performAction(action: SwitchAction) {
        if (!isAcceptingActions) return

        if (ServiceCore.getSwitchProfileActivationCoordinator()?.intercept(action) == true) return

        if (GestureManager.instance.performGestureLockAction()) return

        try {
            when (action.type) {
                SwitchActionType.LAUNCH_APP -> {
                    if (!com.enaboapps.switchify.service.utils.AppLauncher(accessibilityService).launch(action.packageName)) {
                        android.widget.Toast.makeText(accessibilityService, com.enaboapps.switchify.R.string.app_launch_unavailable, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
                SwitchActionType.OPEN_PC_MOUSE -> PcControlLink.open(accessibilityService, PcRemoteSurface.Mouse)
                SwitchActionType.OPEN_PC_FORWARDING -> PcControlLink.open(accessibilityService, PcRemoteSurface.Forwarding)
                SwitchActionType.START_PC_FORWARDING -> PcControlLink.open(accessibilityService, PcRemoteSurface.Forwarding, startForwarding = true)
                SwitchActionType.SELECT -> select()
                SwitchActionType.STOP_SCANNING -> currentScanMethod.stopScanningAndReset()
                SwitchActionType.CHANGE_SCANNING_DIRECTION -> currentScanMethod.swapScanDirection()
                SwitchActionType.MOVE_TO_NEXT_ITEM -> currentScanMethod.stepScanningForward()
                SwitchActionType.MOVE_TO_PREVIOUS_ITEM -> currentScanMethod.stepScanningBackward()
                SwitchActionType.TOGGLE_GESTURE_LOCK -> GestureManager.instance
                    .toggleGestureLock()

                SwitchActionType.TOGGLE_GESTURE_LOCK_REARM -> GestureLockManager.instance
                    .toggleAutoReenable(
                        context = accessibilityService,
                        syncGestureLock = true
                    )

                SwitchActionType.TOGGLE_GESTURE_REPEAT -> GestureRepeatManager.instance
                    .toggleAutoRepeat(
                        context = accessibilityService,
                        syncGestureLock = true
                    )

                SwitchActionType.SYS_HOME -> GlobalActionManager.goHome()
                SwitchActionType.SYS_BACK -> GlobalActionManager.goBack()
                SwitchActionType.SYS_RECENTS -> GlobalActionManager.openRecents()
                SwitchActionType.SYS_QUICK_SETTINGS -> GlobalActionManager.openQuickSettings()
                SwitchActionType.SYS_NOTIFICATIONS -> GlobalActionManager.openNotifications()
                SwitchActionType.SYS_LOCK_SCREEN -> GlobalActionManager.lockScreen()
                SwitchActionType.SYS_HEADSET_HOOK -> GlobalActionManager.toggleMediaPlayback()
                SwitchActionType.PAUSE -> {
                    Log.d(TAG, "ACTION_PAUSE triggered")
                    val pauseManager = ServiceCore.getPauseManager()
                    Log.d(TAG, "Starting pause via PauseManager")
                    pauseManager.startPause()
                }

                SwitchActionType.NONE, null -> Unit
            }
        } catch (e: Exception) {
            Logger.log(
                LogEvent.ScanCycleFailed,
                data = mapOf(
                    "result" to "failure",
                    "reason" to "perform_action_exception",
                    "action_id" to action.id,
                    "technique" to AccessTechnique.getCurrentTechnique()
                ),
                throwable = e
            )
            throw e
        }
    }

    /**
     * Pauses the scanning process for the current scanning state.
     */
    fun pauseScanning() {
        if (isAcceptingActions) currentScanMethod.pauseAutoScanning()
    }

    /**
     * Stops scanning and clears the highlight for the current scanning state.
     */
    fun stopScanning() {
        moveRepeatManager?.stop()
        currentScanMethod.stopScanningAndReset()
    }

    /**
     * Resumes the scanning process for the current scanning state.
     */
    fun resumeScanning() {
        if (isAcceptingActions) currentScanMethod.resumeAutoScanning()
    }

    /**
     * Starts the move repeat functionality.
     *
     * @param action The action to be performed when the move repeat is triggered.
     * @return True if the move repeat was started, false otherwise.
     */
    fun startMoveRepeat(action: SwitchAction): Boolean {
        val allowRepeat = scanSettings.isMoveRepeatEnabled()
        if (allowRepeat) {
            when (action.type) {
                SwitchActionType.MOVE_TO_NEXT_ITEM -> {
                    moveRepeatManager?.setNextAction {
                        performAction(SwitchAction(SwitchActionType.MOVE_TO_NEXT_ITEM))
                    }
                    return moveRepeatManager?.start() ?: false
                }

                SwitchActionType.MOVE_TO_PREVIOUS_ITEM -> {
                    moveRepeatManager?.setPreviousAction {
                        performAction(SwitchAction(SwitchActionType.MOVE_TO_PREVIOUS_ITEM))
                    }
                    return moveRepeatManager?.start() ?: false
                }

                else -> Unit
            }
        }
        return false
    }

    /**
     * Stops the move repeat functionality.
     *
     * @return True if the move repeat was stopped, false otherwise.
     */
    fun stopMoveRepeat(): Boolean {
        if (scanSettings.isMoveRepeatEnabled()) {
            moveRepeatManager?.stop()
            return true
        }
        return false
    }

    /**
     * Resets the scanning manager, stopping all scanning processes and cleaning up resources.
     */
    fun reset() {
        moveRepeatManager?.stop()
        pauseScanning()
        activeScanMethod.cleanupAll()
        MenuManager.getInstance().closeMenuHierarchy()
    }

    /**
     * Shuts down the scanning manager, stopping all processes and cleaning up resources.
     */
    fun shutdown() {
        moveRepeatManager?.stop()
        moveRepeatManager = null
        emptyNodesFallback.drop()
        clearAppScanTechniqueOverride()
        pauseScanning()
        activeScanMethod.destroy()
    }

    private enum class TechniqueChange {
        PERSISTENT,
        TEMPORARY,
        RESTORE
    }
}
