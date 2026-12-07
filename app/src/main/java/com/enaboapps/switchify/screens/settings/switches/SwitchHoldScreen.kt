package com.enaboapps.switchify.screens.settings.switches

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.PreferenceTimeStepper
import com.enaboapps.switchify.components.rememberLongPreference
import com.enaboapps.switchify.components.rememberPreferenceManager
import com.enaboapps.switchify.components.rememberPreferenceState
import com.enaboapps.switchify.switches.SwitchHoldPolicy

@Composable
fun SwitchHoldScreen(navController: NavController) {
    val preferenceManager = rememberPreferenceManager()
    val switchHoldEnabled = rememberPreferenceState(
        read = { SwitchHoldPolicy.isEnabled(preferenceManager) },
        write = { preferenceManager.setBooleanValue(PreferenceManager.PREFERENCE_KEY_SWITCH_HOLD_ENABLED, it) }
    )
    val switchHoldTime = rememberLongPreference(PreferenceManager.PREFERENCE_KEY_SWITCH_HOLD_TIME)

    BaseView(
        titleResId = R.string.screen_title_switch_hold,
        navController = navController
    ) {
        PreferenceSwitch(
            titleResId = R.string.preference_title_switch_hold_enabled,
            summaryResId = R.string.preference_summary_switch_hold_enabled,
            checked = switchHoldEnabled.value,
            onCheckedChange = switchHoldEnabled::update
        )
        if (switchHoldEnabled.value) {
            PreferenceTimeStepper(
                titleResId = R.string.preference_title_switch_hold_time,
                summaryResId = R.string.preference_summary_switch_hold_time,
                min = 100,
                max = 10000,
                value = switchHoldTime.value,
                onValueChanged = switchHoldTime::update
            )
        }
    }
}
