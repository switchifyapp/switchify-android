package com.enaboapps.switchify.screens.settings.switches

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.foundation.layout.height
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.ReorderMode
import com.enaboapps.switchify.components.ReorderableList
import com.enaboapps.switchify.screens.settings.switches.actions.SwitchActionField
import com.enaboapps.switchify.switches.SwitchAction
import com.enaboapps.switchify.switches.SwitchActionType
import com.enaboapps.switchify.switches.SwitchEventStore
import com.enaboapps.switchify.switches.SwitchHoldPolicy

/**
 * A dedicated screen for managing long press actions for an external switch.
 * Changes are saved directly to the store immediately.
 *
 * @param navController Navigation controller for navigation.
 * @param code The switch code to load/save long press actions for.
 */
@Composable
fun LongPressActionsScreen(
    navController: NavController,
    backStackEntry: NavBackStackEntry,
    code: String,
    profileId: String? = null
) {
    val context = LocalContext.current
    val profileContext = rememberSwitchProfileContext(profileId)
    val targetProfileId = profileContext.targetProfileId
    HandleMissingSwitchProfile(profileContext, navController)
    val switchHoldEnabled = remember {
        SwitchHoldPolicy.isEnabled(PreferenceManager(context))
    }
    if (!switchHoldEnabled) {
        LaunchedEffect(Unit) {
            navController.popBackStack()
        }
        return
    }
    val resolvedProfileId = targetProfileId ?: return
    val store = remember { SwitchEventStore.getInstance() }

    // Load actions from store - refresh key triggers reload
    var refreshKey by remember { mutableIntStateOf(0) }
    var actions by remember(refreshKey, resolvedProfileId) {
        mutableStateOf(store.find(code, resolvedProfileId)?.holdActions ?: emptyList())
    }

    // Save helper that updates store and refreshes UI
    fun saveAndRefresh(newActions: List<SwitchAction>) {
        store.updateHoldActions(code, newActions, context, resolvedProfileId) { success ->
            if (success) {
                refreshKey++
            }
        }
    }

    BaseView(
        titleResId = R.string.screen_title_long_press_actions,
        navController = navController,
        navBarTrailingContent = {
            SwitchProfileIndicator(profileContext, navController)
        },
        enableScroll = false,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    saveAndRefresh(actions + SwitchAction(SwitchActionType.SELECT))
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.button_add_long_press_action)
                )
            }
        }
    ) {
        if (actions.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.long_press_actions_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            ReorderableList(
                items = actions,
                onMove = { from, to ->
                    val mutableList = actions.toMutableList()
                    val item = mutableList.removeAt(from)
                    mutableList.add(to, item)
                    actions = mutableList
                    store.updateHoldActions(code, mutableList, context, resolvedProfileId) {}
                },
                key = { action -> System.identityHashCode(action) },
                defaultMode = ReorderMode.DRAG
            ) { action, _, reorderControls ->
                val index = actions.indexOfFirst { it === action }
                Column {
                    SwitchActionField(
                        navController = navController,
                        backStackEntry = backStackEntry,
                        titleResId = R.string.section_title_long_press_action,
                        titleResIdArgs = arrayOf(index + 1),
                        switchAction = action,
                        profileId = resolvedProfileId,
                        onChange = { newAction ->
                            val mutableList = actions.toMutableList()
                            mutableList[index] = newAction
                            saveAndRefresh(mutableList)
                        },
                        onDelete = {
                            val mutableList = actions.toMutableList()
                            mutableList.removeAt(index)
                            saveAndRefresh(mutableList)
                        },
                        reorderControls = reorderControls
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
