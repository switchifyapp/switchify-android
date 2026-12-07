package com.enaboapps.switchify.screens.settings.scanning

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
fun AutoScanSettingsScreen(navController: NavController) {
    val autoStartScanning = rememberBooleanPreference(
        PreferenceManager.PREFERENCE_KEY_AUTOMATICALLY_START_SCAN_AFTER_SELECTION,
        true
    )
    val pauseOnFirstItem = rememberBooleanPreference(PreferenceManager.PREFERENCE_KEY_PAUSE_ON_FIRST_ITEM)
    val pauseOnFirstItemDelay =
        rememberLongPreference(PreferenceManager.PREFERENCE_KEY_PAUSE_ON_FIRST_ITEM_DELAY)

    BaseView(
        titleResId = R.string.screen_title_auto_scan_settings,
        navController = navController
    ) {
        Section(titleResId = R.string.section_title_auto_scan_behavior) {
            PreferenceSwitch(
                titleResId = R.string.preference_title_auto_start_scanning,
                summaryResId = R.string.preference_summary_auto_start_scanning,
                checked = autoStartScanning.value,
                onCheckedChange = autoStartScanning::update
            )
            Spacer(modifier = Modifier.height(8.dp))
            PreferenceSwitch(
                titleResId = R.string.preference_title_first_item_pause,
                summaryResId = R.string.preference_summary_first_item_pause,
                checked = pauseOnFirstItem.value,
                onCheckedChange = pauseOnFirstItem::update
            )

            AnimatedVisibility(
                visible = pauseOnFirstItem.value,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PreferenceTimeStepper(
                    value = pauseOnFirstItemDelay.value,
                    titleResId = R.string.preference_title_first_item_pause_duration,
                    summaryResId = R.string.preference_summary_first_item_pause_duration,
                    min = 500,
                    max = 3000,
                    step = 100,
                    onValueChanged = pauseOnFirstItemDelay::update
                )
            }
        }
    }
}
