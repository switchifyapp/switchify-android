package com.enaboapps.switchify.screens.settings.scanning

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.GroupPanel
import com.enaboapps.switchify.components.LaunchableAppPicker
import com.enaboapps.switchify.components.PanelListRow
import com.enaboapps.switchify.components.PickerOption
import com.enaboapps.switchify.components.SwitchifyAlertDialog
import com.enaboapps.switchify.service.scanning.AppScanTechniqueSettings
import com.enaboapps.switchify.service.techniques.AccessTechnique
import com.enaboapps.switchify.service.utils.AppLauncher
import com.enaboapps.switchify.theme.Dimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class AppScanTechniquesScreenModel(context: Context) : ViewModel() {
    private val settings = AppScanTechniqueSettings(context.applicationContext)
    private val preferences = PreferenceManager(context.applicationContext)
    private val currentRules = MutableStateFlow(settings.rules())
    val rules = currentRules.asStateFlow()
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PreferenceManager.PREFERENCE_KEY_APP_SCAN_TECHNIQUES) currentRules.value = settings.rules()
    }
    init { preferences.registerChangeListener(listener) }
    fun setRule(app: String, technique: AccessTechnique.Technique?) = settings.setRule(app, technique)
    override fun onCleared() { preferences.unregisterChangeListener(listener) }
}

@Composable
fun AppScanTechniquesScreen(navController: NavController) {
    val context = LocalContext.current
    val model = viewModel { AppScanTechniquesScreenModel(context) }
    val rules by model.rules.collectAsState()
    val appLauncher = remember(context) { AppLauncher(context) }
    var choosingApp by rememberSaveable { mutableStateOf(false) }
    var editingApp by rememberSaveable { mutableStateOf<String?>(null) }
    BaseView(titleResId = R.string.app_scan_techniques_title, navController = navController) {
        if (rules.isEmpty()) {
            Text(
                text = stringResource(R.string.app_scan_techniques_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.spaceM, vertical = Dimens.spaceS)
            )
        }
        GroupPanel {
            rules.keys.sorted().forEach { app ->
                PanelListRow(
                    runtimeTitle = appLauncher.label(app),
                    runtimeSummary = AccessTechnique.getName(rules.getValue(app)),
                    onClick = { editingApp = app }
                )
            }
            PanelListRow(
                titleResId = R.string.app_scan_techniques_add,
                leadingIcon = Icons.Rounded.Add,
                onClick = { choosingApp = true }
            )
        }
    }
    if (choosingApp) LaunchableAppPicker(onDismiss = { choosingApp = false }, onSelect = {
        choosingApp = false
        editingApp = it
    })
    editingApp?.let { app ->
        val currentRule = rules[app]
        SwitchifyAlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text(appLauncher.label(app)) },
            confirmButton = {
                TextButton(onClick = { editingApp = null }) { Text(stringResource(android.R.string.cancel)) }
            },
            text = {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)
                ) {
                    AccessTechnique.Technique.SCAN_TECHNIQUES.forEach { technique ->
                        PickerOption(
                            label = AccessTechnique.getName(technique),
                            selected = currentRule == technique,
                            onClick = {
                                model.setRule(app, technique)
                                editingApp = null
                            }
                        )
                    }
                    PickerOption(
                        label = stringResource(R.string.app_scan_techniques_default),
                        selected = currentRule == null,
                        onClick = {
                            model.setRule(app, null)
                            editingApp = null
                        }
                    )
                }
            }
        )
    }
}
