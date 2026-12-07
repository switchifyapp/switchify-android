package com.enaboapps.switchify.utils

import android.content.res.Resources
import com.enaboapps.switchify.R
import java.text.NumberFormat

/**
 * Formats millisecond durations as localized text, such as "1 minute" or "0.5s".
 */
object DurationText {
    private const val MILLIS_PER_SECOND = 1000L
    private const val MILLIS_PER_MINUTE = 60_000L

    /** Spelled-out duration, such as "2 minutes" or "0.5 seconds". */
    fun full(resources: Resources, millis: Long): String {
        if (isWholeMinutes(millis)) {
            val minutes = (millis / MILLIS_PER_MINUTE).toInt()
            return resources.getQuantityString(R.plurals.duration_minutes, minutes, minutes)
        }
        if (millis % MILLIS_PER_SECOND == 0L) {
            val seconds = (millis / MILLIS_PER_SECOND).toInt()
            return resources.getQuantityString(R.plurals.duration_seconds, seconds, seconds)
        }
        return resources.getString(R.string.duration_seconds_fractional, formatSeconds(millis))
    }

    /** Abbreviated duration for compact buttons, such as "2m" or "0.5s". */
    fun short(resources: Resources, millis: Long): String =
        if (isWholeMinutes(millis)) {
            resources.getString(R.string.duration_minutes_short, (millis / MILLIS_PER_MINUTE).toInt())
        } else {
            resources.getString(R.string.duration_seconds_short, formatSeconds(millis))
        }

    private fun isWholeMinutes(millis: Long): Boolean =
        millis >= MILLIS_PER_MINUTE && millis % MILLIS_PER_MINUTE == 0L

    private fun formatSeconds(millis: Long): String =
        NumberFormat.getNumberInstance().format(millis.toDouble() / MILLIS_PER_SECOND)
}
