package com.enaboapps.switchify.switches

import android.content.Context
import com.enaboapps.switchify.service.scanning.ScanMode
import com.enaboapps.switchify.service.scanning.ScanSettings

object SupportedActionsPolicy {
    fun supportedActionTypes(context: Context): Set<SwitchActionType> {
        val settings = ScanSettings(context)
        val mode = if (settings.isManualScanMode()) {
            ScanMode.Modes.MODE_MANUAL
        } else {
            ScanMode.Modes.MODE_AUTO
        }
        return supportedActionTypesForMode(mode)
    }

    internal fun supportedActionTypesForMode(mode: String): Set<SwitchActionType> {
        val sys = setOf(
            SwitchActionType.LAUNCH_APP,
            SwitchActionType.OPEN_PC_MOUSE,
            SwitchActionType.OPEN_PC_FORWARDING,
            SwitchActionType.START_PC_FORWARDING,
            SwitchActionType.SYS_HOME,
            SwitchActionType.SYS_BACK,
            SwitchActionType.SYS_RECENTS,
            SwitchActionType.SYS_QUICK_SETTINGS,
            SwitchActionType.SYS_NOTIFICATIONS,
            SwitchActionType.SYS_LOCK_SCREEN,
            SwitchActionType.SYS_HEADSET_HOOK,
        )

        return when (mode) {
            ScanMode.Modes.MODE_AUTO -> {
                setOf(
                    SwitchActionType.SELECT,
                    SwitchActionType.STOP_SCANNING,
                    SwitchActionType.CHANGE_SCANNING_DIRECTION,
                    SwitchActionType.TOGGLE_GESTURE_LOCK,
                    SwitchActionType.TOGGLE_GESTURE_LOCK_REARM,
                    SwitchActionType.TOGGLE_GESTURE_REPEAT,
                    SwitchActionType.PAUSE
                ) + sys
            }

            ScanMode.Modes.MODE_MANUAL -> {
                setOf(
                    SwitchActionType.SELECT,
                    SwitchActionType.MOVE_TO_NEXT_ITEM,
                    SwitchActionType.MOVE_TO_PREVIOUS_ITEM,
                    SwitchActionType.STOP_SCANNING,
                    SwitchActionType.TOGGLE_GESTURE_LOCK,
                    SwitchActionType.TOGGLE_GESTURE_LOCK_REARM,
                    SwitchActionType.TOGGLE_GESTURE_REPEAT,
                    SwitchActionType.PAUSE
                ) + sys
            }

            else -> supportedActionTypesForMode(ScanMode.Modes.MODE_AUTO)
        }
    }

    fun supportedActions(context: Context): List<SwitchAction> {
        val allowed = supportedActionTypes(context)
        return SwitchAction.actions.filter { it.type in allowed }
    }

    fun selectableActions(context: Context): List<SwitchAction> = supportedActions(context)
}
