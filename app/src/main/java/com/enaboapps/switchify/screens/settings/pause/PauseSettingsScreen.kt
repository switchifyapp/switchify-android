package com.enaboapps.switchify.screens.settings.pause

import androidx.compose.runtime.Composable
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.PreferenceValueSelector
import com.enaboapps.switchify.screens.settings.pause.models.PauseSettingsScreenModel
import com.enaboapps.switchify.utils.DurationText

@Composable
fun PauseSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val pauseSettingsScreenModel: PauseSettingsScreenModel =
        viewModel { PauseSettingsScreenModel(context) }
    BaseView(
        titleResId = R.string.screen_title_pause_settings,
        navController = navController
    ) {
        PreferenceValueSelector(
            value = pauseSettingsScreenModel.pauseTimeout.observeAsState().value ?: 30000,
            titleResId = R.string.preference_title_pause_timeout,
            summaryResId = R.string.preference_summary_pause_timeout,
            values = intArrayOf(30000, 60000, 120000, 180000, 240000, 300000),
            buttonLabelFormatter = { value -> DurationText.short(resources, value.toLong()) },
            displayFormatter = { value -> DurationText.full(resources, value.toLong()) },
            onValueChanged = {
                pauseSettingsScreenModel.setPauseTimeout(it)
            }
        )
        PreferenceValueSelector(
            value = pauseSettingsScreenModel.holdToUnpauseDuration.observeAsState().value ?: 2000,
            titleResId = R.string.preference_title_hold_to_unpause_duration,
            summaryResId = R.string.preference_summary_hold_to_unpause_duration,
            values = intArrayOf(500, 1000, 2000, 3000, 5000),
            buttonLabelFormatter = { value -> DurationText.short(resources, value.toLong()) },
            displayFormatter = { value -> DurationText.full(resources, value.toLong()) },
            onValueChanged = {
                pauseSettingsScreenModel.setHoldToUnpauseDuration(it)
            }
        )
    }
}
