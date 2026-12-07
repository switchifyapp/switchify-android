package com.enaboapps.switchify.screens.settings.switches

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.PreferenceTimeStepper
import com.enaboapps.switchify.components.rememberBooleanPreference
import com.enaboapps.switchify.components.rememberLongPreference

@Composable
fun SwitchStabilityScreen(navController: NavController) {
    val ignoreRepeat = rememberBooleanPreference(PreferenceManager.Keys.PREFERENCE_KEY_SWITCH_IGNORE_REPEAT)
    val ignoreRepeatDelay =
        rememberLongPreference(PreferenceManager.Keys.PREFERENCE_KEY_SWITCH_IGNORE_REPEAT_DELAY)
    BaseView(
        titleResId = R.string.screen_title_switch_stability,
        navController = navController
    ) {
        PreferenceSwitch(
            titleResId = R.string.preference_title_ignore_repeat,
            summaryResId = R.string.preference_summary_ignore_repeat,
            checked = ignoreRepeat.value,
            onCheckedChange = ignoreRepeat::update
        )
        if (ignoreRepeat.value) {
            PreferenceTimeStepper(
                titleResId = R.string.preference_title_ignore_repeat_delay,
                summaryResId = R.string.preference_summary_ignore_repeat_delay,
                min = 100,
                max = 10000,
                value = ignoreRepeatDelay.value,
                onValueChanged = ignoreRepeatDelay::update
            )
        }
    }
}
