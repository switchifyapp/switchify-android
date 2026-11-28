package com.enaboapps.switchify.screens.settings.switches

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import com.enaboapps.switchify.components.SwitchifyAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.enaboapps.switchify.theme.Dimens
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.ActionButton
import com.enaboapps.switchify.components.ActionButtonType
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.LoadingIndicator
import com.enaboapps.switchify.components.Panel
import com.enaboapps.switchify.screens.settings.switches.actions.SwitchActionField
import com.enaboapps.switchify.screens.settings.switches.models.AddEditExternalSwitchScreenModel
import com.enaboapps.switchify.switches.JoystickDirection
import com.enaboapps.switchify.switches.JoystickDirectionDetector
import com.enaboapps.switchify.switches.JoystickSwitchCapture
import kotlinx.coroutines.launch

@Composable
fun AddEditExternalSwitchScreen(
    navController: NavController,
    code: String? = null,
    profileId: String? = null
) {
    val context = LocalContext.current
    val profileContext = rememberSwitchProfileContext(profileId)
    HandleMissingSwitchProfile(profileContext, navController)
    val editing = code != null
    val screenTitle =
        if (editing) R.string.screen_title_edit_switch else R.string.screen_title_add_switch
    val targetProfileId = profileContext.targetProfileId
    if (targetProfileId == null) {
        BaseView(
            titleResId = screenTitle,
            navController = navController,
            enableScroll = false
        ) {
            LoadingIndicator()
        }
        return
    }
    val scope = rememberCoroutineScope()
    val addEditExternalSwitchScreenModel = androidx.lifecycle.viewmodel.compose.viewModel(key = "external:$code:$targetProfileId") {
        AddEditExternalSwitchScreenModel().apply {
            init(code, context, targetProfileId)
        }
    }
    val shouldSave by addEditExternalSwitchScreenModel.shouldSave.observeAsState()
    val isValid by addEditExternalSwitchScreenModel.isValid.observeAsState()
    val hasUnsavedChanges by addEditExternalSwitchScreenModel.hasUnsavedChanges.observeAsState(false)
    val captured by addEditExternalSwitchScreenModel.switchCaptured.observeAsState()
    val showDeleteConfirmation = remember { mutableStateOf(false) }

    if (!captured!!) {
        BaseView(
            titleResId = screenTitle,
            navController = navController,
            navBarTrailingContent = {
                SwitchProfileIndicator(
                    profileContext,
                    navController,
                    confirmBeforeLeaving = hasUnsavedChanges
                )
            },
            enableScroll = false,
            padding = 0.dp
        ) {
            SwitchListener(
                navController = navController,
                onKeyEvent = { keyEvent: KeyEvent ->
                    addEditExternalSwitchScreenModel.processKeyCode(keyEvent.key, context)
                },
                onJoystickDirection = { direction ->
                    addEditExternalSwitchScreenModel.processSwitchCode(direction.code, context)
                }
            )
        }
    } else {
        BaseView(
            titleResId = screenTitle,
            navController = navController,
            navBarTrailingContent = {
                SwitchProfileIndicator(
                    profileContext,
                    navController,
                    confirmBeforeLeaving = hasUnsavedChanges
                )
            },
            bottomBar = {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionButton(
                        textResId = R.string.button_save,
                        enabled = shouldSave == true,
                        onClick = {
                            if (isValid != true) {
                                Toast.makeText(
                                    context,
                                    R.string.toast_switch_save_error,
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else addEditExternalSwitchScreenModel.save(context) { success ->
                                scope.launch {
                                    if (success) {
                                        Toast.makeText(
                                            context,
                                            R.string.toast_switch_saved,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        navController.popBackStack()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            R.string.toast_switch_save_error,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        applyPadding = false
                    )
                    if (editing) {
                        ActionButton(
                            textResId = R.string.button_delete,
                            type = ActionButtonType.DESTRUCTIVE,
                            onClick = { showDeleteConfirmation.value = true },
                            modifier = Modifier.weight(1f),
                            applyPadding = false
                        )
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SwitchNameHeader(
                    name = addEditExternalSwitchScreenModel.name.value,
                    onNameChange = { addEditExternalSwitchScreenModel.updateName(it) }
                )
                Spacer(modifier = Modifier.padding(8.dp))
                SwitchActionSection(
                    navController,
                    addEditExternalSwitchScreenModel,
                    code,
                    targetProfileId
                )
                Spacer(modifier = Modifier.padding(12.dp))
            }

            if (showDeleteConfirmation.value) {
                SwitchifyAlertDialog(
                    onDismissRequest = { showDeleteConfirmation.value = false },
                    title = { Text(stringResource(R.string.dialog_title_delete)) },
                    text = { Text(stringResource(R.string.dialog_message_delete)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteConfirmation.value = false
                                addEditExternalSwitchScreenModel.delete(context) { success ->
                                    scope.launch {
                                        if (success) {
                                            navController.popBackStack()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                R.string.toast_switch_delete_error,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        ) {
                            Text(stringResource(R.string.button_delete))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showDeleteConfirmation.value = false }) {
                            Text(stringResource(R.string.button_cancel))
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SwitchListener(
    navController: NavController,
    onKeyEvent: (KeyEvent) -> Unit,
    onJoystickDirection: (JoystickDirection) -> Unit
) {
    val requester = remember { FocusRequester() }
    JoystickDirectionListener(onJoystickDirection)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .onKeyEvent { keyEvent ->
                when {
                    keyEvent.key == Key.Back -> false
                    (keyEvent.nativeKeyEvent.flags and android.view.KeyEvent.FLAG_FALLBACK) != 0 -> true
                    keyEvent.type == KeyEventType.KeyDown -> {
                        onKeyEvent(keyEvent)
                        true
                    }
                    else -> true
                }
            }
            .fillMaxWidth()
            .focusRequester(requester)
            .focusable(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Spacer(modifier = Modifier.weight(1f))
        Image(
            painter = painterResource(id = R.drawable.ic_hand_switch_press),
            contentDescription = stringResource(R.string.switch_listener_press_switch),
            modifier = Modifier.size(160.dp),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
        )
        Spacer(modifier = Modifier.padding(16.dp))
        Text(
            text = stringResource(R.string.switch_listener_press_switch),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.padding(8.dp))
        Text(
            text = stringResource(R.string.switch_listener_is_switch_not_working),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.padding(16.dp))
        ActionButton(
            textResId = R.string.button_cancel,
            type = ActionButtonType.SECONDARY,
            onClick = {
                navController.popBackStack()
            }
        )
        Spacer(modifier = Modifier.weight(1f))
    }
    LaunchedEffect(requester) {
        requester.requestFocus()
    }
}

@Composable
private fun JoystickDirectionListener(onJoystickDirection: (JoystickDirection) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    val view = LocalView.current
    val currentOnJoystickDirection by rememberUpdatedState(onJoystickDirection)
    DisposableEffect(view) {
        val detector = JoystickDirectionDetector()
        JoystickSwitchCapture.begin()
        view.setOnGenericMotionListener { _, event ->
            if (!JoystickDirectionDetector.isJoystickEvent(event)) return@setOnGenericMotionListener false
            detector.process(event).firstOrNull { it.pressed }?.let {
                currentOnJoystickDirection(it.direction)
            }
            true
        }
        onDispose {
            view.setOnGenericMotionListener(null)
            JoystickSwitchCapture.end()
        }
    }
}


@Composable
fun SwitchNameHeader(
    name: String,
    onNameChange: (String) -> Unit
) {
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.label_switch_name),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = { showRenameDialog = true }) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.rename_switch_description, name)
            )
        }
    }

    if (showRenameDialog) {
        SwitchRenameDialog(
            currentName = name,
            onDismiss = { showRenameDialog = false },
            onSave = {
                onNameChange(it)
                showRenameDialog = false
            }
        )
    }
}

@Composable
private fun SwitchRenameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    SwitchifyAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_switch_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_switch_name)) },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(Dimens.spaceXs))
                Text(
                    text = stringResource(R.string.rename_switch_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) {
                Text(stringResource(R.string.button_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_cancel)) }
        }
    )
}

@Composable
fun SwitchActionSection(
    navController: NavController,
    viewModel: AddEditExternalSwitchScreenModel,
    switchCode: String?,
    profileId: String
) {
    val allowLongPress = viewModel.allowLongPress.observeAsState()
    val pressAction = viewModel.pressAction.observeAsState()
    val longPressActions = viewModel.longPressActions.observeAsState()
    val refreshingLongPressActions = viewModel.refreshingLongPressActions.observeAsState()
    val context = LocalContext.current

    SwitchActionField(
        navController = navController,
        titleResId = R.string.section_title_press_action,
        switchAction = pressAction.value!!,
        profileId = profileId,
        onChange = {
            viewModel.setPressAction(it, context)
        }
    )

    Spacer(modifier = Modifier.height(16.dp))

    if (allowLongPress.value == true && refreshingLongPressActions.value != true) {
        val actions = longPressActions.value ?: emptyList()
        val actionCount = actions.size

        LongPressActionsCard(
            actionCount = actionCount,
            onClick = {
                if (switchCode != null) {
                    val route = SwitchProfileRoutes.longPressActions(profileId, switchCode)
                    navController.navigate(route)
                }
            },
            enabled = switchCode != null
        )

        if (switchCode == null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.long_press_actions_save_first),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun LongPressActionsCard(
    actionCount: Int,
    onClick: () -> Unit,
    enabled: Boolean
) {
    Panel(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.medium,
        onClick = if (enabled) onClick else null
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.section_title_long_press_actions).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(Dimens.spaceXs))
                Text(
                    text = when (actionCount) {
                        0 -> stringResource(R.string.long_press_actions_none)
                        else -> pluralStringResource(
                            R.plurals.long_press_actions_count,
                            actionCount,
                            actionCount
                        )
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(Dimens.spaceXs))
                Text(
                    text = stringResource(R.string.switch_listener_each_switch_can_have_multiple_actions_for_long_press),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.padding(start = Dimens.spaceM)
            )
        }
    }
}
