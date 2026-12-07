package com.enaboapps.switchify.screens.settings.patterns

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.AnimatedTabContent
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.Panel
import com.enaboapps.switchify.components.PillTab
import com.enaboapps.switchify.components.PillTabRow
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.ReorderMode
import com.enaboapps.switchify.components.ReorderableList
import com.enaboapps.switchify.components.ScrollableView
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.SwitchifyTextField
import com.enaboapps.switchify.nav.NavigationRoute
import com.enaboapps.switchify.screens.settings.search.SettingsSearchHighlight
import com.enaboapps.switchify.service.gestures.patterns.model.GesturePattern

@Composable
fun GesturePatternsScreen(navController: NavController) {
    val context = LocalContext.current
    val viewModel: GesturePatternsViewModel = viewModel()

    var selectedTabIndex by remember {
        mutableIntStateOf(SettingsSearchHighlight.initialTab(NavigationRoute.GesturePatterns.name, 0))
    }
    val tabTitles = listOf(
        stringResource(R.string.tab_gesture_patterns_list),
        stringResource(R.string.tab_gesture_patterns_settings)
    )

    // Initialize the ViewModel
    LaunchedEffect(Unit) {
        viewModel.initialize(context)
    }

    BaseView(
        titleResId = R.string.screen_title_gesture_patterns,
        navController = navController,
        enableScroll = false  // Tabs manage scrolling
    ) {
        Column {
            PillTabRow(
                tabs = tabTitles.map { PillTab(it) },
                selectedIndex = selectedTabIndex,
                onTabSelected = { selectedTabIndex = it },
                modifier = Modifier.padding(vertical = 8.dp)
            )

            AnimatedTabContent(targetState = selectedTabIndex) { tabIndex ->
                when (tabIndex) {
                    0 -> PatternListTab(viewModel = viewModel)
                    1 -> PatternSettingsTab()
                }
            }
        }
    }
}

@Composable
private fun PatternListTab(viewModel: GesturePatternsViewModel) {
    val context = LocalContext.current

    // Collect state from ViewModel
    val patterns by viewModel.patterns.collectAsState()
    val isEditDialogVisible by viewModel.isEditDialogVisible.collectAsState()
    val selectedPattern by viewModel.selectedPattern.collectAsState()
    val newPatternName by viewModel.newPatternName.collectAsState()

    // State for delete confirmation dialog
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var patternToDelete by remember { mutableStateOf<GesturePattern?>(null) }

    val patternDeletedMessage = stringResource(R.string.pattern_deleted_message)

    // Edit Dialog
    if (isEditDialogVisible && selectedPattern != null) {
        EditPatternNameDialog(
            currentName = newPatternName,
            onNameChange = { viewModel.updatePatternName(it) },
            onDismiss = { viewModel.hideEditDialog() },
            onSave = { viewModel.savePatternName() }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmation && patternToDelete != null) {
        DeleteConfirmationDialog(
            patternName = patternToDelete!!.name,
            onConfirm = {
                viewModel.deletePattern(patternToDelete!!)
                Toast.makeText(
                    context,
                    patternDeletedMessage,
                    Toast.LENGTH_SHORT
                ).show()
                showDeleteConfirmation = false
                patternToDelete = null
            },
            onDismiss = {
                showDeleteConfirmation = false
                patternToDelete = null
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.gesture_patterns_description),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp)
        )

        Section(titleResId = R.string.gesture_patterns_title) {
            if (patterns.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.gesture_patterns_empty),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                ReorderableList(
                    items = patterns,
                    onMove = { from, to -> viewModel.movePattern(from, to) },
                    key = { it.id },
                    defaultMode = ReorderMode.DRAG
                ) { pattern, isDragging, reorderControls ->
                    PatternItem(
                        pattern = pattern,
                        onEdit = { viewModel.showEditDialog(pattern) },
                        onDelete = {
                            patternToDelete = pattern
                            showDeleteConfirmation = true
                        },
                        isDragging = isDragging,
                        reorderControls = reorderControls
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternSettingsTab() {
    val context = LocalContext.current
    val preferenceManager = PreferenceManager(context)

    val manualProgression = remember {
        preferenceManager.getBooleanValue(
            PreferenceManager.Keys.PREFERENCE_KEY_GESTURE_PATTERN_MANUAL_PROGRESSION
        )
    }
    val stopPatternOnSwitch = remember {
        preferenceManager.getBooleanValue(
            PreferenceManager.Keys.PREFERENCE_KEY_STOP_PATTERN_ON_SWITCH
        )
    }

    ScrollableView {
        Section(titleResId = R.string.section_title_gesture_pattern_settings) {
            PreferenceSwitch(
                titleResId = R.string.preference_title_manual_pattern_progression,
                summaryResId = R.string.preference_summary_manual_pattern_progression,
                checked = manualProgression,
                onCheckedChange = {
                    preferenceManager.setBooleanValue(
                        PreferenceManager.Keys.PREFERENCE_KEY_GESTURE_PATTERN_MANUAL_PROGRESSION,
                        it
                    )
                }
            )
            PreferenceSwitch(
                titleResId = R.string.preference_title_stop_pattern_on_switch,
                summaryResId = R.string.preference_summary_stop_pattern_on_switch,
                checked = stopPatternOnSwitch,
                onCheckedChange = {
                    preferenceManager.setBooleanValue(
                        PreferenceManager.Keys.PREFERENCE_KEY_STOP_PATTERN_ON_SWITCH,
                        it
                    )
                }
            )
        }
    }
}

@Composable
private fun PatternItem(
    pattern: GesturePattern,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isDragging: Boolean = false,
    reorderControls: @Composable () -> Unit = {}
) {
    Panel(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.medium,
        containerColor = if (isDragging) {
            MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
        } else {
            MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
        }
    ) {
        BoxWithConstraints {
            val compact = maxWidth < 360.dp
            if (compact) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        reorderControls()
                        PatternActions(patternName = pattern.name, onEdit = onEdit, onDelete = onDelete)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pattern.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 1
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    reorderControls()
                    Text(
                        text = pattern.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    PatternActions(patternName = pattern.name, onEdit = onEdit, onDelete = onDelete)
                }
            }
        }
    }
}

@Composable
private fun PatternActions(
    patternName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = stringResource(R.string.content_desc_edit_item, patternName)
            )
        }

        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.content_desc_delete_item, patternName)
            )
        }
    }
}

@Composable
private fun EditPatternNameDialog(
    currentName: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.edit_pattern_name),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                SwitchifyTextField(
                    value = currentName,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.pattern_name)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(onClick = onSave, shape = MaterialTheme.shapes.small) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteConfirmationDialog(
    patternName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.delete_pattern_confirmation),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Text(
                    text = stringResource(
                        R.string.delete_pattern_confirmation_message,
                        patternName
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(onClick = onConfirm, shape = MaterialTheme.shapes.small) {
                        Text(stringResource(R.string.delete))
                    }
                }
            }
        }
    }
}
