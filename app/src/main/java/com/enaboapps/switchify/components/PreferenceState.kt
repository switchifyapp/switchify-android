package com.enaboapps.switchify.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.enaboapps.switchify.backend.preferences.PreferenceManager

/**
 * A stored setting held as Compose state: [value] is what the screen shows, and [update]
 * changes it on screen and writes it to storage in one step.
 */
@Stable
class PreferenceState<T>(initialValue: T, private val write: (T) -> Unit) {
    var value: T by mutableStateOf(initialValue)
        private set

    fun update(newValue: T) {
        value = newValue
        write(newValue)
    }
}

@Composable
fun <T> rememberPreferenceState(read: () -> T, write: (T) -> Unit): PreferenceState<T> =
    remember { PreferenceState(read(), write) }

@Composable
fun rememberPreferenceManager(): PreferenceManager {
    val context = LocalContext.current
    return remember(context) { PreferenceManager(context) }
}

@Composable
fun rememberBooleanPreference(key: String, defaultValue: Boolean = false): PreferenceState<Boolean> {
    val preferenceManager = rememberPreferenceManager()
    return remember(key) {
        PreferenceState(preferenceManager.getBooleanValue(key, defaultValue)) {
            preferenceManager.setBooleanValue(key, it)
        }
    }
}

@Composable
fun rememberLongPreference(
    key: String,
    defaultValue: Long = PreferenceManager.DEFAULT_LONG_VALUE
): PreferenceState<Long> {
    val preferenceManager = rememberPreferenceManager()
    return remember(key) {
        PreferenceState(preferenceManager.getLongValue(key, defaultValue)) {
            preferenceManager.setLongValue(key, it)
        }
    }
}

@Composable
fun rememberIntPreference(key: String, defaultValue: Int): PreferenceState<Int> {
    val preferenceManager = rememberPreferenceManager()
    return remember(key) {
        PreferenceState(preferenceManager.getIntegerValue(key, defaultValue)) {
            preferenceManager.setIntegerValue(key, it)
        }
    }
}

@Composable
fun rememberStringPreference(key: String, defaultValue: String): PreferenceState<String> {
    val preferenceManager = rememberPreferenceManager()
    return remember(key) {
        PreferenceState(preferenceManager.getStringValue(key, defaultValue)) {
            preferenceManager.setStringValue(key, it)
        }
    }
}
