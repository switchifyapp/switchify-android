package com.enaboapps.switchify.screens.settings.sections

import androidx.compose.runtime.Composable
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.PreferenceTimeStepper
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.rememberBooleanPreference
import com.enaboapps.switchify.components.rememberLongPreference

@Composable
fun SelectionSection() {
    val autoSelect = rememberBooleanPreference(PreferenceManager.Keys.PREFERENCE_KEY_AUTO_SELECT)
    val autoSelectDelay = rememberLongPreference(PreferenceManager.Keys.PREFERENCE_KEY_AUTO_SELECT_DELAY)
    val directlySelectKeyboardKeys =
        rememberBooleanPreference(PreferenceManager.Keys.PREFERENCE_KEY_DIRECTLY_SELECT_KEYBOARD_KEYS)
    val assistedSelection =
        rememberBooleanPreference(PreferenceManager.Keys.PREFERENCE_KEY_ASSISTED_SELECTION)

    Section(titleResId = R.string.settings_section_selection) {
        PreferenceSwitch(
            titleResId = R.string.settings_title_auto_select,
            summaryResId = R.string.settings_summary_auto_select,
            checked = autoSelect.value,
            onCheckedChange = autoSelect::update
        )
        if (autoSelect.value) {
            PreferenceTimeStepper(
                value = autoSelectDelay.value,
                titleResId = R.string.settings_title_auto_select_delay,
                summaryResId = R.string.settings_summary_auto_select_delay,
                min = 100,
                max = 100000,
                onValueChanged = autoSelectDelay::update
            )
        }
        PreferenceSwitch(
            titleResId = R.string.settings_title_directly_select_keyboard,
            summaryResId = R.string.settings_summary_directly_select_keyboard,
            checked = directlySelectKeyboardKeys.value,
            onCheckedChange = directlySelectKeyboardKeys::update
        )
        PreferenceSwitch(
            titleResId = R.string.settings_title_assisted_selection,
            summaryResId = R.string.settings_summary_assisted_selection,
            checked = assistedSelection.value,
            onCheckedChange = assistedSelection::update
        )
    }
}
