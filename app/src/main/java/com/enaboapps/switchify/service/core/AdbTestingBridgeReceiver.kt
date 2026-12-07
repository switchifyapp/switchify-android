package com.enaboapps.switchify.service.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.enaboapps.switchify.BuildConfig
import com.enaboapps.switchify.service.techniques.AccessTechnique
import com.enaboapps.switchify.service.techniques.AccessTechnique.Technique
import com.enaboapps.switchify.service.window.MenuHighlightHud
import com.enaboapps.switchify.service.window.ServiceMessageHUD
import com.enaboapps.switchify.service.window.ServiceStartupSplash
import com.enaboapps.switchify.service.window.SwitchifyAccessibilityWindow
import com.enaboapps.switchify.switches.SwitchAction
import com.enaboapps.switchify.switches.SwitchActionType

class AdbTestingBridgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (!BuildConfig.DEBUG || intent?.action != ACTION_PERFORM_SWITCH_ACTION) return

        if (intent.hasExtra("switch_key_code")) {
            ServiceBridge.sendCommand(ServiceBridge.ServiceCommand.PerformSwitchEdgeForTesting(
                intent.getIntExtra("switch_key_code", -1), intent.getBooleanExtra("pressed", false)
            ))
            return
        }

        val actionName = intent.getStringExtra(EXTRA_ACTION)?.lowercase()
        if (actionName == "open_menu" || actionName == "close_menu") {
            val menus = com.enaboapps.switchify.service.menu.MenuManager.getInstance()
            if (actionName == "open_menu") menus.openMenu(com.enaboapps.switchify.service.menu.structure.MenuId.MAIN) else menus.closeMenuHierarchy()
            return
        }
        if (actionName == "scan_state") {
            val technique = AccessTechnique
            Log.d(TAG, "Scan state: foreground=${ServiceCore.getScanningManager()?.currentForegroundPackage()} current=${technique.getCurrentTechnique().storedValue} default=${technique.getStoredTechnique()?.storedValue} temporary=${technique.isTemporaryTechniqueActive()}")
            return
        }
        if (actionName == "scan_technique") {
            val manager = ServiceCore.getScanningManager() ?: return
            when (Technique.fromStored(intent.getStringExtra("technique"))) {
                Technique.ITEM_SCAN -> manager.setItemScanType()
                Technique.POINT_SCAN -> manager.setPointScanType()
                Technique.RADAR -> manager.setRadarType()
                Technique.MENU, null -> Unit
            }
            return
        }
        if (actionName == ACTION_RELOAD_SETTINGS) {
            Log.d(TAG, "Performing ADB testing command: $ACTION_RELOAD_SETTINGS")
            ServiceBridge.sendCommand(ServiceBridge.ServiceCommand.ReloadSettings)
            return
        }
        if (actionName == ACTION_DUMP_OVERLAY_STATE) {
            Log.d(TAG, "Performing ADB testing command: $ACTION_DUMP_OVERLAY_STATE")
            SwitchifyAccessibilityWindow.instance.dumpOverlayDebugState()
            return
        }
        if (actionName == ACTION_CLEAR_OVERLAY_STATE) {
            Log.d(TAG, "Performing ADB testing command: $ACTION_CLEAR_OVERLAY_STATE")
            ServiceMessageHUD.instance.dispose()
            MenuHighlightHud.instance.dispose()
            ServiceStartupSplash.instance.dispose()
            SwitchifyAccessibilityWindow.instance.cleanup()
            return
        }

        val actionId = resolveActionId(intent)
        if (!isValidActionId(actionId)) {
            Log.w(TAG, "Ignoring invalid ADB testing action: ${actionName ?: actionId}")
            return
        }
        ServiceBridge.sendCommand(
            ServiceBridge.ServiceCommand.PerformSwitchActionForTesting(
                actionId = actionId,
                source = "adb"
            )
        )
    }

    private fun resolveActionId(intent: Intent): Int {
        if (intent.hasExtra(EXTRA_ACTION_ID)) {
            return intent.getIntExtra(EXTRA_ACTION_ID, INVALID_ACTION_ID)
        }
        return actionNameToId[intent.getStringExtra(EXTRA_ACTION)?.lowercase()] ?: INVALID_ACTION_ID
    }

    private fun isValidActionId(actionId: Int): Boolean {
        return SwitchAction.actions.any { it.id == actionId }
    }

    companion object {
        const val ACTION_PERFORM_SWITCH_ACTION =
            "com.enaboapps.switchify.debug.PERFORM_SWITCH_ACTION"
        const val EXTRA_ACTION = "action"
        const val EXTRA_ACTION_ID = "action_id"
        const val ACTION_RELOAD_SETTINGS = "reload_settings"
        const val ACTION_DUMP_OVERLAY_STATE = "dump_overlay_state"
        const val ACTION_CLEAR_OVERLAY_STATE = "clear_overlay_state"
        private const val INVALID_ACTION_ID = -1
        private const val TAG = "AdbTestingBridge"

        val actionNameToId = mapOf(
            "none" to SwitchActionType.NONE.id,
            "select" to SwitchActionType.SELECT.id,
            "stop_scanning" to SwitchActionType.STOP_SCANNING.id,
            "change_scanning_direction" to SwitchActionType.CHANGE_SCANNING_DIRECTION.id,
            "next" to SwitchActionType.MOVE_TO_NEXT_ITEM.id,
            "previous" to SwitchActionType.MOVE_TO_PREVIOUS_ITEM.id,
            "toggle_gesture_lock" to SwitchActionType.TOGGLE_GESTURE_LOCK.id,
            "home" to SwitchActionType.SYS_HOME.id,
            "back" to SwitchActionType.SYS_BACK.id,
            "recents" to SwitchActionType.SYS_RECENTS.id,
            "quick_settings" to SwitchActionType.SYS_QUICK_SETTINGS.id,
            "notifications" to SwitchActionType.SYS_NOTIFICATIONS.id,
            "lock_screen" to SwitchActionType.SYS_LOCK_SCREEN.id,
            "media_play_pause" to SwitchActionType.SYS_HEADSET_HOOK.id,
            "pause" to SwitchActionType.PAUSE.id,
            "toggle_gesture_lock_rearm" to SwitchActionType.TOGGLE_GESTURE_LOCK_REARM.id,
            "toggle_gesture_repeat" to SwitchActionType.TOGGLE_GESTURE_REPEAT.id,
        )
    }
}
