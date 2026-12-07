package com.enaboapps.switchify.screens.settings.pause

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.PreferenceValueSelector
import com.enaboapps.switchify.components.rememberLongPreference
import com.enaboapps.switchify.utils.DurationText

@Composable
fun PauseSettingsScreen(navController: NavController) {
    val resources = LocalResources.current
    val pauseTimeout = rememberLongPreference(PreferenceManager.Keys.PREFERENCE_KEY_PAUSE_TIMEOUT, 30000L)
    val holdToUnpauseDuration =
        rememberLongPreference(PreferenceManager.Keys.PREFERENCE_KEY_HOLD_TO_UNPAUSE_DURATION, 2000L)
    BaseView(
        titleResId = R.string.screen_title_pause_settings,
        navController = navController
    ) {
        PreferenceValueSelector(
            value = pauseTimeout.value.toInt(),
            titleResId = R.string.preference_title_pause_timeout,
            summaryResId = R.string.preference_summary_pause_timeout,
            values = intArrayOf(30000, 60000, 120000, 180000, 240000, 300000),
            buttonLabelFormatter = { value -> DurationText.short(resources, value.toLong()) },
            displayFormatter = { value -> DurationText.full(resources, value.toLong()) },
            onValueChanged = { pauseTimeout.update(it.toLong()) }
        )
        PreferenceValueSelector(
            value = holdToUnpauseDuration.value.toInt(),
            titleResId = R.string.preference_title_hold_to_unpause_duration,
            summaryResId = R.string.preference_summary_hold_to_unpause_duration,
            values = intArrayOf(500, 1000, 2000, 3000, 5000),
            buttonLabelFormatter = { value -> DurationText.short(resources, value.toLong()) },
            displayFormatter = { value -> DurationText.full(resources, value.toLong()) },
            onValueChanged = { holdToUnpauseDuration.update(it.toLong()) }
        )
    }
}
