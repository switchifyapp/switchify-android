package com.enaboapps.switchify.screens.stats

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.enaboapps.switchify.components.SwitchifyAlertDialog
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.ActionButton
import com.enaboapps.switchify.components.ActionButtonType
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.ScrollableView
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.SwitchifyTextFieldShape
import com.enaboapps.switchify.components.switchifyTextFieldColors
import com.enaboapps.switchify.screens.stats.components.ActivityChart
import com.enaboapps.switchify.screens.stats.components.BreakdownList
import com.enaboapps.switchify.screens.stats.components.StatCard
import com.enaboapps.switchify.service.stats.models.TimeRange
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import com.enaboapps.switchify.utils.StatsFormatter

/**
 * Stats screen displaying usage statistics.
 */
@Composable
fun StatsScreen(navController: NavController) {
    val context = LocalContext.current
    val viewModel: StatsScreenModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return StatsScreenModel(context.applicationContext as android.app.Application) as T
            }
        }
    )
    val uiState by viewModel.uiState.collectAsState()

    var selectedTimeRange by remember { mutableStateOf(TimeRange.WEEK) }
    var showClearDialog by remember { mutableStateOf(false) }

    // Log when stats screen is opened
    LaunchedEffect(Unit) {
        Logger.log(LogEvent.StatsScreenOpened)
    }

    // Load stats when time range changes or when screen appears (via navigation)
    LaunchedEffect(selectedTimeRange, navController.currentBackStackEntry) {
        viewModel.loadStats(selectedTimeRange)
    }

    BaseView(
        titleResId = R.string.screen_title_stats,
        navController = navController,
        enableScroll = false
    ) {
        ScrollableView {
            // Time range selector
            TimeRangeSelector(
                selectedRange = selectedTimeRange,
                onRangeSelected = { range ->
                    selectedTimeRange = range
                    Logger.log(LogEvent.StatsTimeRangeChanged)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Show loading indicator
            if (uiState.isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.stats_loading),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Show error if any
            uiState.error?.let { error ->
                Text(
                    text = stringResource(R.string.stats_error, error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(vertical = 16.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            // Show stats when loaded
            if (!uiState.isLoading && uiState.error == null) {
                // Switch press stats
                Section(titleResId = R.string.stats_section_switch_presses) {
                    val switchStats = uiState.switchStats
                    if (switchStats != null) {
                        StatCard(
                            label = stringResource(R.string.stats_total_presses),
                            value = StatsFormatter.formatNumber(switchStats.totalPresses)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StatCard(
                                label = stringResource(R.string.stats_external_switches),
                                value = StatsFormatter.formatNumber(switchStats.externalSwitchPresses.values.sum()),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatCard(
                                label = stringResource(R.string.stats_camera_gestures),
                                value = StatsFormatter.formatNumber(switchStats.cameraSwitchPresses.values.sum()),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // External switch breakdown
                        if (switchStats.externalSwitchPresses.isNotEmpty()) {
                            BreakdownList(
                                title = stringResource(R.string.stats_external_breakdown),
                                items = viewModel.getExternalSwitchBreakdown()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Camera gesture breakdown
                        if (switchStats.cameraSwitchPresses.isNotEmpty()) {
                            BreakdownList(
                                title = stringResource(R.string.stats_camera_breakdown),
                                items = viewModel.getCameraGestureBreakdown()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Menu interaction stats
                Section(titleResId = R.string.stats_section_menu_interactions) {
                    val menuStats = uiState.menuStats
                    if (menuStats != null) {
                        StatCard(
                            label = stringResource(R.string.stats_total_menu_opens),
                            value = StatsFormatter.formatNumber(menuStats.totalMenuOpens)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Top menus
                        val topMenus = viewModel.getTopMenus(5)
                        if (topMenus.isNotEmpty()) {
                            BreakdownList(
                                title = stringResource(R.string.stats_top_menus),
                                items = topMenus
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Activity over time chart
                Section(titleResId = R.string.stats_section_activity) {
                    uiState.activityData?.let { data ->
                        ActivityChart(
                            data = data,
                            title = stringResource(R.string.stats_activity_over_time)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Clear data button
                ActionButton(
                    textResId = R.string.stats_clear_data,
                    onClick = { showClearDialog = true },
                    type = ActionButtonType.DESTRUCTIVE,
                    applyPadding = false,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Clear data confirmation dialog
    val clearDataSuccessMessage = stringResource(R.string.stats_clear_data_success)
    if (showClearDialog) {
        SwitchifyAlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.stats_clear_data)) },
            text = { Text(stringResource(R.string.stats_clear_data_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearAllStats(
                            onSuccess = {
                                Toast.makeText(
                                    context,
                                    clearDataSuccessMessage,
                                    Toast.LENGTH_SHORT
                                ).show()
                                // Reload stats to show empty state
                                viewModel.loadStats(selectedTimeRange)
                            },
                            onError = { error ->
                                Toast.makeText(
                                    context,
                                    error,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeRangeSelector(
    selectedRange: TimeRange,
    onRangeSelected: (TimeRange) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        TextField(
            value = when (selectedRange) {
                TimeRange.TODAY -> stringResource(R.string.stats_time_today)
                TimeRange.WEEK -> stringResource(R.string.stats_time_week)
                TimeRange.MONTH -> stringResource(R.string.stats_time_month)
                TimeRange.ALL_TIME -> stringResource(R.string.stats_time_all)
            },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.stats_time_range_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = SwitchifyTextFieldShape,
            colors = switchifyTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            TimeRange.entries.forEach { range ->
                DropdownMenuItem(
                    text = {
                        Text(when (range) {
                            TimeRange.TODAY -> stringResource(R.string.stats_time_today)
                            TimeRange.WEEK -> stringResource(R.string.stats_time_week)
                            TimeRange.MONTH -> stringResource(R.string.stats_time_month)
                            TimeRange.ALL_TIME -> stringResource(R.string.stats_time_all)
                        })
                    },
                    onClick = {
                        onRangeSelected(range)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
