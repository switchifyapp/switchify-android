package com.enaboapps.switchify.screens.settings.techniques

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.Picker
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.rememberBooleanPreference
import com.enaboapps.switchify.components.rememberPreferenceManager
import com.enaboapps.switchify.components.rememberPreferenceState
import com.enaboapps.switchify.components.rememberStringPreference
import com.enaboapps.switchify.screens.settings.shared.ItemScanSpeedStepper
import com.enaboapps.switchify.service.scanning.ScanHighlightStyle
import com.enaboapps.switchify.service.scanning.ScanSettings
import com.enaboapps.switchify.utils.Resources

@Composable
fun ItemScanSettingsView() {
    val context = LocalContext.current
    val preferenceManager = rememberPreferenceManager()
    val scanHighlightStyle = remember(context) { ScanHighlightStyle(context) }
    val highlightStyle = rememberPreferenceState(scanHighlightStyle::getType, scanHighlightStyle::setType)
    val highlightMovement = rememberPreferenceState(
        read = scanHighlightStyle::isMovementEnabled,
        write = { preferenceManager.setBooleanValue(PreferenceManager.PREFERENCE_KEY_SCAN_HIGHLIGHT_MOVEMENT, it) }
    )
    val highlightCountdown = rememberPreferenceState(
        read = scanHighlightStyle::isCountdownEnabled,
        write = { preferenceManager.setBooleanValue(PreferenceManager.PREFERENCE_KEY_SCAN_HIGHLIGHT_COUNTDOWN, it) }
    )
    val rowColumnScan = rememberBooleanPreference(PreferenceManager.PREFERENCE_KEY_ROW_COLUMN_SCAN)
    val groupScan = rememberBooleanPreference(PreferenceManager.PREFERENCE_KEY_GROUP_SCAN)
    val itemScanSpeech = rememberBooleanPreference(PreferenceManager.PREFERENCE_KEY_ITEM_SCAN_SPEECH)
    val scanCycles = rememberStringPreference(
        PreferenceManager.Keys.PREFERENCE_KEY_SCAN_CYCLES,
        ScanSettings.DEFAULT_SCAN_CYCLES.toString()
    )

    Section(titleResId = R.string.section_title_item_scan_timing) {
        ItemScanSpeedStepper()
    }

    Section(titleResId = R.string.section_title_item_scan_highlight_style) {
        Picker(
            titleResId = R.string.preference_title_scan_highlight_type,
            selectedItem = highlightStyle.value,
            items = ScanHighlightStyle.ALL,
            onItemSelected = highlightStyle::update,
            itemToString = { scanHighlightStyle.getName(it) },
            itemDescription = { scanHighlightStyle.getDescription(it) }
        )

        PreferenceSwitch(
            titleResId = R.string.preference_title_scan_highlight_movement,
            summaryResId = R.string.preference_summary_scan_highlight_movement,
            checked = highlightMovement.value,
            onCheckedChange = highlightMovement::update
        )

        PreferenceSwitch(
            titleResId = R.string.preference_title_scan_highlight_countdown,
            summaryResId = R.string.preference_summary_scan_highlight_countdown,
            checked = highlightCountdown.value,
            onCheckedChange = highlightCountdown::update
        )
    }

    Section(titleResId = R.string.section_title_scan_pattern) {
        PreferenceSwitch(
            titleResId = R.string.preference_title_row_column_scan,
            summaryResId = R.string.preference_summary_row_column_scan,
            checked = rowColumnScan.value,
            onCheckedChange = rowColumnScan::update
        )

        PreferenceSwitch(
            titleResId = R.string.preference_title_group_scan,
            summaryResId = R.string.preference_summary_group_scan,
            checked = groupScan.value,
            enabled = rowColumnScan.value,
            onCheckedChange = groupScan::update
        )

        PreferenceSwitch(
            titleResId = R.string.preference_title_item_scan_speech,
            summaryResId = R.string.preference_summary_item_scan_speech,
            checked = itemScanSpeech.value,
            onCheckedChange = itemScanSpeech::update
        )

        Picker(
            titleResId = R.string.preference_title_scan_cycles,
            selectedItem = scanCycles.value,
            items = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"),
            onItemSelected = scanCycles::update,
            itemToString = { it },
            itemDescription = { Resources.getString(R.string.preference_summary_scan_cycles) }
        )
    }
}
