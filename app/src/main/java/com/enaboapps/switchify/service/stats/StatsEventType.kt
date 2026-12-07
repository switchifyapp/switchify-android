package com.enaboapps.switchify.service.stats

import com.enaboapps.switchify.switches.SwitchEventKind

/** Kinds of stats events. [storedValue] is the `event_type` column in the stats database and must not change. */
enum class StatsEventType(val storedValue: String) {
    SWITCH_PRESS("switch_press"),
    MENU_OPEN("menu_open")
}

/** A switch press subtype, stored as `<source>_<code>` (for example `external_66` or `camera_smile`). */
data class StatsSwitchSubtype(val source: SwitchEventKind, val code: String) {
    val storedValue: String get() = "${source.wireValue}$SEPARATOR$code"

    companion object {
        private const val SEPARATOR = "_"

        fun parse(storedValue: String?): StatsSwitchSubtype? {
            if (storedValue == null) return null
            val source = SwitchEventKind.entries.firstOrNull { storedValue.startsWith(it.wireValue + SEPARATOR) }
                ?: return null
            return StatsSwitchSubtype(source, storedValue.removePrefix(source.wireValue + SEPARATOR))
        }
    }
}
