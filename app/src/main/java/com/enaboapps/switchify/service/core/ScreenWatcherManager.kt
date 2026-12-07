package com.enaboapps.switchify.service.core

import android.content.Context
import com.enaboapps.switchify.service.remotebridge.SwitchifyRemoteBridgeCoordinator
import com.enaboapps.switchify.service.gestures.GestureLockManager
import com.enaboapps.switchify.service.gestures.GestureRepeatManager
import com.enaboapps.switchify.service.menu.MenuManager
import com.enaboapps.switchify.service.scanning.ScanningManager
import com.enaboapps.switchify.service.switches.external.ExternalSwitchListener
import com.enaboapps.switchify.service.utils.ScreenWatcher
import com.enaboapps.switchify.switches.profiles.SwitchProfileActivationCancelReason

class ScreenWatcherManager(
    private val context: Context
) {
    private var screenWatcher: ScreenWatcher? = null

    fun register(scanningManager: ScanningManager, externalSwitchListener: ExternalSwitchListener) {
        screenWatcher = ScreenWatcher(
            onScreenWake = {
                (context as? SwitchifyAccessibilityService)?.setNodeProcessingSuspended(false)
            },
            onScreenSleep = {
                (context as? SwitchifyAccessibilityService)?.setNodeProcessingSuspended(true)
                MenuManager.getInstance().cancelAccessibilityActionResolution()
                ServiceCore.getSwitchProfileActivationCoordinator()?.cancel(
                    reason = SwitchProfileActivationCancelReason.SCREEN_SLEEP,
                    showMessage = false
                )
                SwitchifyRemoteBridgeCoordinator.clearActive()
                scanningManager.clearAppScanTechniqueOverride()
                val pauseManager = ServiceCore.getPauseManager()
                if (pauseManager.isPaused) pauseManager.resume()
                GestureRepeatManager.instance.clearServiceState()
                GestureLockManager.instance.clearServiceState()
                Tasks.getInstance().checkOngoingTasks()
                externalSwitchListener.reset()
                scanningManager.reset()
            },
            onOrientationChanged = {
                scanningManager.reset()
            }
        )
        screenWatcher?.register(context)
    }

    fun unregister() {
        screenWatcher?.unregister(context)
        screenWatcher = null
    }
}
