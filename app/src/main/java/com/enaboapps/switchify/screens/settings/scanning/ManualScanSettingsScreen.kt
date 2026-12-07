package com.enaboapps.switchify.screens.settings.scanning

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.PreferenceTimeStepper
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.rememberBooleanPreference
import com.enaboapps.switchify.components.rememberLongPreference

@Composable
fun ManualScanSettingsScreen(navController: NavController) {
    val moveRepeat = rememberBooleanPreference(PreferenceManager.PREFERENCE_KEY_MOVE_REPEAT)
    val moveRepeatDelay = rememberLongPreference(PreferenceManager.PREFERENCE_KEY_MOVE_REPEAT_DELAY, 500)

    BaseView(
        titleResId = R.string.screen_title_manual_settings,
        navController = navController
    ) {
        Section(titleResId = R.string.section_title_manual_scan_behavior) {
            PreferenceSwitch(
                titleResId = R.string.preference_title_move_repeat,
                summaryResId = R.string.preference_summary_move_repeat,
                checked = moveRepeat.value,
                onCheckedChange = moveRepeat::update
            )

            AnimatedVisibility(
                visible = moveRepeat.value,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PreferenceTimeStepper(
                    value = moveRepeatDelay.value,
                    titleResId = R.string.preference_title_move_repeat_delay,
                    summaryResId = R.string.preference_summary_move_repeat_delay,
                    min = 100,
                    max = 2000,
                    step = 100,
                    onValueChanged = moveRepeatDelay::update
                )
            }
        }
    }
}
