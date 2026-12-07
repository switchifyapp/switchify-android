package com.enaboapps.switchify.screens.settings.gestures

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
fun ScrollingSettingsScreen(navController: NavController) {
    val autoScroll = rememberBooleanPreference(PreferenceManager.Keys.PREFERENCE_KEY_AUTO_SCROLL)
    val autoScrollDelay = rememberLongPreference(PreferenceManager.Keys.PREFERENCE_KEY_AUTO_SCROLL_DELAY)

    BaseView(
        titleResId = R.string.screen_title_scrolling_settings,
        navController = navController
    ) {
        Section(
            titleResId = R.string.section_title_scrolling
        ) {
            PreferenceSwitch(
                titleResId = R.string.preference_title_auto_scroll,
                summaryResId = R.string.preference_summary_auto_scroll,
                checked = autoScroll.value,
                onCheckedChange = autoScroll::update
            )
            if (autoScroll.value) {
                PreferenceTimeStepper(
                    titleResId = R.string.preference_title_auto_scroll_delay,
                    summaryResId = R.string.preference_summary_auto_scroll_delay,
                    min = 100,
                    max = 10000,
                    value = autoScrollDelay.value,
                    onValueChanged = autoScrollDelay::update
                )
            }
        }
    }
}
