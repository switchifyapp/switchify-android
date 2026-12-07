package com.enaboapps.switchify.switches

import android.content.Context
import com.enaboapps.switchify.service.scanning.ScanMode
import com.enaboapps.switchify.service.scanning.ScanSettings

object SupportedActionsPolicy {
    fun supportedActionIds(context: Context): Set<Int> {
        val settings = ScanSettings(context)
        val mode = if (settings.isManualScanMode()) {
            ScanMode.Modes.MODE_MANUAL
        } else {
            ScanMode.Modes.MODE_AUTO
        }
        return supportedActionIdsForMode(mode)
    }

    internal fun supportedActionIdsForMode(mode: String): Set<Int> {
        val sys = setOf(
            SwitchActionType.LAUNCH_APP.id,
            SwitchActionType.OPEN_PC_MOUSE.id,
            SwitchActionType.OPEN_PC_FORWARDING.id,
            SwitchActionType.START_PC_FORWARDING.id,
            SwitchActionType.SYS_HOME.id,
            SwitchActionType.SYS_BACK.id,
            SwitchActionType.SYS_RECENTS.id,
            SwitchActionType.SYS_QUICK_SETTINGS.id,
            SwitchActionType.SYS_NOTIFICATIONS.id,
            SwitchActionType.SYS_LOCK_SCREEN.id,
            SwitchActionType.SYS_HEADSET_HOOK.id,
        )

        return when (mode) {
            ScanMode.Modes.MODE_AUTO -> {
                setOf(
                    SwitchActionType.SELECT.id,
                    SwitchActionType.STOP_SCANNING.id,
                    SwitchActionType.CHANGE_SCANNING_DIRECTION.id,
                    SwitchActionType.TOGGLE_GESTURE_LOCK.id,
                    SwitchActionType.TOGGLE_GESTURE_LOCK_REARM.id,
                    SwitchActionType.TOGGLE_GESTURE_REPEAT.id,
                    SwitchActionType.PAUSE.id
                ) + sys
            }

            ScanMode.Modes.MODE_MANUAL -> {
                setOf(
                    SwitchActionType.SELECT.id,
                    SwitchActionType.MOVE_TO_NEXT_ITEM.id,
                    SwitchActionType.MOVE_TO_PREVIOUS_ITEM.id,
                    SwitchActionType.STOP_SCANNING.id,
                    SwitchActionType.TOGGLE_GESTURE_LOCK.id,
                    SwitchActionType.TOGGLE_GESTURE_LOCK_REARM.id,
                    SwitchActionType.TOGGLE_GESTURE_REPEAT.id,
                    SwitchActionType.PAUSE.id
                ) + sys
            }

            else -> supportedActionIdsForMode(ScanMode.Modes.MODE_AUTO)
        }
    }

    fun supportedActions(context: Context): List<SwitchAction> {
        val allowed = supportedActionIds(context)
        return SwitchAction.actions.filter { allowed.contains(it.id) }
    }

    fun selectableActions(context: Context): List<SwitchAction> = supportedActions(context)
}
