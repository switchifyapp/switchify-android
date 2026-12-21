package com.enaboapps.switchify.pc.forwarding

import android.content.Context
import androidx.core.content.edit
import org.json.JSONException
import org.json.JSONObject

interface PcForwardingPreferenceStore {
    fun holdToStopMs(): Long

    fun setHoldToStopMs(value: Long)

    fun assignments(desktopId: String): Map<String, Int>

    fun saveAssignments(desktopId: String, assignments: Map<String, Int>)
}

object PcForwardingPreferences {
    val HOLD_TO_STOP_OPTIONS_MS = listOf(3_000L, 5_000L, 8_000L)

    fun decodeAssignments(raw: Any?): Map<String, Int> {
        if (raw !is String) return emptyMap()
        return try {
            val values = JSONObject(raw)
            val saved = buildMap<String, Int> {
                for (id in values.keys()) {
                    val code = values.opt(id) as? Int ?: continue
                    if (id.isNotBlank() && code > 0) put(id, code)
                }
            }
            // JSON object order cannot tell us which assignment the user intended.
            val counts = saved.values.groupingBy { it }.eachCount()
            saved.filterValues { counts[it] == 1 }
        } catch (_: JSONException) {
            // A corrupt mapping must leave every switch unassigned until the user chooses again.
            emptyMap()
        }
    }

    fun normalizeHoldToStop(value: Long): Long =
        if (value in HOLD_TO_STOP_OPTIONS_MS) value else PcForwardingController.DEFAULT_HOLD_TO_STOP_MS
}

class SharedPreferencesPcForwardingPreferenceStore(context: Context) : PcForwardingPreferenceStore {
    private val preferences = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun holdToStopMs(): Long =
        PcForwardingPreferences.normalizeHoldToStop(
            preferences.all[HOLD_TO_STOP_KEY] as? Long ?: PcForwardingController.DEFAULT_HOLD_TO_STOP_MS
        )

    override fun setHoldToStopMs(value: Long) {
        preferences.edit { putLong(HOLD_TO_STOP_KEY, PcForwardingPreferences.normalizeHoldToStop(value)) }
    }

    override fun assignments(desktopId: String): Map<String, Int> {
        return PcForwardingPreferences.decodeAssignments(preferences.all[ASSIGNMENTS_PREFIX + desktopId])
    }

    override fun saveAssignments(desktopId: String, assignments: Map<String, Int>) {
        preferences.edit { putString(ASSIGNMENTS_PREFIX + desktopId, JSONObject(assignments).toString()) }
    }

    private companion object {
        const val FILE_NAME = "switchify_pc_forwarding"
        const val HOLD_TO_STOP_KEY = "holdToStopMs"
        const val ASSIGNMENTS_PREFIX = "assignments."
    }
}
