package com.enaboapps.switchify.switches

import android.content.Context
import androidx.annotation.StringRes
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.utils.AppLabelResolver
import com.enaboapps.switchify.utils.Resources
import com.google.gson.annotations.SerializedName

/** The actions a switch can perform. [id] is stored in switch files and profiles and must not change. */
enum class SwitchActionType(val id: Int, @StringRes val nameRes: Int, @StringRes val descriptionRes: Int) {
    NONE(0, R.string.action_none, R.string.action_none_desc),
    SELECT(1, R.string.action_select, R.string.action_select_desc),
    STOP_SCANNING(2, R.string.action_stop_scan, R.string.action_stop_scan_desc),
    CHANGE_SCANNING_DIRECTION(3, R.string.action_change_scan_direction, R.string.action_change_scan_direction_desc),
    MOVE_TO_NEXT_ITEM(4, R.string.action_next_item, R.string.action_next_item_desc),
    MOVE_TO_PREVIOUS_ITEM(5, R.string.action_previous_item, R.string.action_previous_item_desc),
    TOGGLE_GESTURE_LOCK(6, R.string.system_gesture_lock, R.string.system_gesture_lock_desc),
    SYS_HOME(7, R.string.system_home, R.string.system_home_desc),
    SYS_BACK(8, R.string.system_back, R.string.system_back_desc),
    SYS_RECENTS(9, R.string.system_recents, R.string.system_recents_desc),
    SYS_QUICK_SETTINGS(10, R.string.system_quick_settings, R.string.system_quick_settings_desc),
    SYS_NOTIFICATIONS(11, R.string.system_notifications, R.string.system_notifications_desc),
    SYS_LOCK_SCREEN(12, R.string.system_lock_screen, R.string.system_lock_screen_desc),
    SYS_HEADSET_HOOK(13, R.string.action_headset, R.string.action_headset_desc),
    PAUSE(14, R.string.action_pause, R.string.action_pause_desc),
    TOGGLE_GESTURE_LOCK_REARM(15, R.string.system_gesture_lock_rearm, R.string.system_gesture_lock_rearm_desc),
    TOGGLE_GESTURE_REPEAT(16, R.string.system_gesture_repeat, R.string.system_gesture_repeat_desc),
    LAUNCH_APP(19, R.string.action_launch_app, R.string.action_launch_app_description),
    OPEN_PC_MOUSE(17, R.string.action_open_pc_mouse, R.string.action_open_pc_mouse_desc),
    OPEN_PC_FORWARDING(18, R.string.action_open_pc_forwarding, R.string.action_open_pc_forwarding_desc),
    START_PC_FORWARDING(20, R.string.action_start_pc_forwarding, R.string.action_start_pc_forwarding_desc);

    val isScanMovement: Boolean
        get() = when (this) {
            CHANGE_SCANNING_DIRECTION, MOVE_TO_NEXT_ITEM, MOVE_TO_PREVIOUS_ITEM -> true
            NONE, SELECT, STOP_SCANNING, TOGGLE_GESTURE_LOCK, SYS_HOME, SYS_BACK, SYS_RECENTS, SYS_QUICK_SETTINGS,
            SYS_NOTIFICATIONS, SYS_LOCK_SCREEN, SYS_HEADSET_HOOK, PAUSE, TOGGLE_GESTURE_LOCK_REARM,
            TOGGLE_GESTURE_REPEAT, LAUNCH_APP, OPEN_PC_MOUSE, OPEN_PC_FORWARDING, START_PC_FORWARDING -> false
        }

    companion object {
        fun fromId(id: Int): SwitchActionType? = entries.firstOrNull { it.id == id }
    }
}

data class SwitchAction(
    @SerializedName("id") val id: Int,
    @SerializedName("package_name") val packageName: String? = null
) {
    constructor(type: SwitchActionType, packageName: String? = null) : this(type.id, packageName)

    /** Null when the stored id is not a known action, for example one written by a newer app version. */
    val type: SwitchActionType? get() = SwitchActionType.fromId(id)

    companion object {
        fun fromMap(map: Map<String, Any>): SwitchAction {
            val id = (map["id"] as Number).toInt()
            return SwitchAction(id, map["package_name"] as? String).normalized()
        }

        val actions: List<SwitchAction> = SwitchActionType.entries.map { SwitchAction(it) }

        private const val RETIRED_REMOTE_PACKAGE = "com.enaboapps.switchify.remote"
    }

    fun normalized(): SwitchAction =
        if (type == SwitchActionType.LAUNCH_APP && packageName == RETIRED_REMOTE_PACKAGE) {
            SwitchAction(SwitchActionType.OPEN_PC_MOUSE)
        } else this

    fun toMap(): Map<String, Any?> = mapOf("id" to id, "package_name" to packageName)

    fun getDisplayName(context: Context): String =
        if (type == SwitchActionType.LAUNCH_APP && !packageName.isNullOrBlank()) {
            context.getString(R.string.action_launch_app_target, AppLabelResolver(context).label(packageName))
        } else getActionName()

    fun getActionName(): String = Resources.getString(type?.nameRes ?: R.string.unknown)

    fun getActionDescription(): String = Resources.getString(type?.descriptionRes ?: R.string.unknown)
}

fun SwitchAction.isScanMovementAction(): Boolean = type?.isScanMovement == true
