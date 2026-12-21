package com.enaboapps.switchify.screens.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.ActionButton
import com.enaboapps.switchify.components.ActionButtonType
import com.enaboapps.switchify.components.Panel
import com.enaboapps.switchify.components.PreferenceValueSelector
import com.enaboapps.switchify.components.SwitchifyAlertDialog
import com.enaboapps.switchify.pc.connection.PcConnectionGraph
import com.enaboapps.switchify.pc.connection.PcConnectionState
import com.enaboapps.switchify.pc.connection.PcProfileStatus
import com.enaboapps.switchify.pc.control.PcControlRequests
import com.enaboapps.switchify.pc.forwarding.InAppSwitchBridge
import com.enaboapps.switchify.pc.forwarding.PcForwardingMessage
import com.enaboapps.switchify.pc.forwarding.PcForwardingPhase
import com.enaboapps.switchify.pc.forwarding.PcForwardingPreferences
import com.enaboapps.switchify.pc.forwarding.PcForwardingState
import com.enaboapps.switchify.pc.forwarding.SharedPreferencesPcForwardingPreferenceStore
import com.enaboapps.switchify.pc.protocol.PcCommands
import com.enaboapps.switchify.pc.protocol.PcSwitch
import com.enaboapps.switchify.theme.Dimens
import com.enaboapps.switchify.utils.findActivity

@Composable
fun PcForwardingSurface(onOpenPcs: () -> Unit) {
    val context = LocalContext.current
    val graph = remember { PcConnectionGraph.getInstance(context) }
    val viewModel: PcForwardingViewModel = viewModel {
        PcForwardingViewModel(
            manager = graph.manager,
            bridge = InAppSwitchBridge,
            preferences = SharedPreferencesPcForwardingPreferenceStore(context)
        )
    }
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val forwarding by viewModel.forwarding.collectAsStateWithLifecycle()
    val holdToStopMs by viewModel.holdToStopMs.collectAsStateWithLifecycle()
    val holdToStopLabels = PcForwardingPreferences.HOLD_TO_STOP_OPTIONS_MS.associate { milliseconds ->
        val seconds = (milliseconds / 1000).toInt()
        milliseconds.toInt() to pluralStringResource(R.plurals.duration_seconds, seconds, seconds)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel, context) {
        val activity = context.findActivity()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.attach()
                Lifecycle.Event.ON_STOP -> viewModel.detach(changingConfigurations = activity?.isChangingConfigurations == true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.detach(changingConfigurations = activity?.isChangingConfigurations == true)
        }
    }
    LaunchedEffect(viewModel) { viewModel.refreshHoldToStop() }

    val startRequested by PcControlRequests.forwardingStart.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, startRequested) {
        if (startRequested && PcControlRequests.consumeForwardingStart()) viewModel.requestStart()
    }

    val view = LocalView.current
    val forwardingActive = forwarding.phase == PcForwardingPhase.Active
    DisposableEffect(view, forwardingActive) {
        view.keepScreenOn = forwardingActive
        onDispose { view.keepScreenOn = false }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceM)
    ) {
        when (val current = connection) {
            is PcConnectionState.Connected -> if (current.profile == null) {
                InfoPanel(
                    title = stringResource(
                        if (current.profileStatus == PcProfileStatus.Recovering) R.string.pc_forwarding_profile_recovering_title
                        else R.string.pc_forwarding_profile_unavailable_title
                    ),
                    body = stringResource(R.string.pc_forwarding_profile_unavailable_body)
                )
            } else {
                ForwardingBody(
                    pcName = current.desktop.displayName,
                    state = forwarding,
                    holdToStopMs = holdToStopMs,
                    onAssign = viewModel::assign,
                    onRefresh = viewModel::refresh,
                    onToggle = viewModel::toggle
                )
            }
            else -> InfoPanel(
                title = stringResource(R.string.pc_forwarding_not_connected_title),
                body = stringResource(R.string.pc_forwarding_not_connected_body)
            ) {
                ActionButton(
                    textResId = R.string.pc_forwarding_open_pcs,
                    type = ActionButtonType.SECONDARY,
                    leadingIcon = Icons.Rounded.Computer,
                    onClick = onOpenPcs,
                    applyPadding = false
                )
            }
        }

        Text(
            text = stringResource(R.string.pc_forwarding_settings_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() }
        )
        Panel(modifier = Modifier.fillMaxWidth()) {
            PreferenceValueSelector(
                value = holdToStopMs.toInt(),
                titleResId = R.string.pc_forwarding_hold_to_stop_title,
                summaryResId = R.string.pc_forwarding_hold_to_stop_summary,
                values = PcForwardingPreferences.HOLD_TO_STOP_OPTIONS_MS.map { it.toInt() }.toIntArray(),
                buttonLabelFormatter = { holdToStopLabels.getValue(it) },
                displayFormatter = { holdToStopLabels.getValue(it) },
                onValueChanged = { viewModel.setHoldToStopMs(it.toLong()) }
            )
        }
    }
}

@Composable
private fun ForwardingBody(
    pcName: String,
    state: PcForwardingState,
    holdToStopMs: Long,
    onAssign: (String, Int?) -> Unit,
    onRefresh: () -> Unit,
    onToggle: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val seconds = (holdToStopMs / 1000).toInt()
    Panel(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (state.phase == PcForwardingPhase.Active) scheme.primaryContainer else scheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .padding(Dimens.spaceM)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)
        ) {
            Text(
                text = stringResource(phaseTitle(state.phase)),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = when {
                    state.phase == PcForwardingPhase.Active -> pluralStringResource(R.plurals.pc_forwarding_active_body, seconds, pcName, seconds)
                    state.tooManyAssignments -> stringResource(R.string.pc_switches_too_many, PcCommands.MAX_SWITCHES)
                    else -> stringResource(R.string.pc_forwarding_idle_body, pcName)
                },
                style = MaterialTheme.typography.bodyMedium
            )
            state.message?.let { message ->
                Text(
                    text = stringResource(messageText(message)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.informational) MaterialTheme.colorScheme.onSurface else scheme.error
                )
            }
        }
    }

    ActionButton(
        textResId = if (state.phase == PcForwardingPhase.Active) R.string.pc_forwarding_stop else R.string.pc_forwarding_start,
        type = if (state.phase == PcForwardingPhase.Active) ActionButtonType.DESTRUCTIVE else ActionButtonType.PRIMARY,
        enabled = state.phase == PcForwardingPhase.Active ||
            (!state.running && !state.loading && state.assigned.size in 1..PcCommands.MAX_SWITCHES),
        leadingIcon = if (state.phase == PcForwardingPhase.Active) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
        onClick = onToggle,
        applyPadding = false,
        modifier = Modifier.fillMaxWidth()
    )

    if (!state.running) {
        ActionButton(
            textResId = R.string.pc_switches_refresh,
            type = ActionButtonType.SECONDARY,
            enabled = !state.loading,
            onClick = onRefresh,
            applyPadding = false,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.switches.isNotEmpty() && state.external.isEmpty() && state.message != PcForwardingMessage.CaptureUnavailable) {
            Text(stringResource(R.string.pc_forwarding_message_capture_unavailable))
        }
        state.switches.forEach { pc ->
            SwitchAssignment(pc, state, onAssign)
        }
    }
}

@Composable
private fun SwitchAssignment(pc: PcSwitch, state: PcForwardingState, onAssign: (String, Int?) -> Unit) {
    var choosing by remember(pc.id, state.loading) { mutableStateOf(false) }
    val savedCode = state.assignments[pc.id]
    val selected = state.external.firstOrNull { it.keyCode == savedCode }
    val unassigned = stringResource(R.string.pc_switches_unassigned)
    val label = when {
        savedCode == null -> unassigned
        selected == null -> stringResource(R.string.pc_switches_unavailable)
        else -> selected.name
    }
    Panel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dimens.spaceM)) {
            Text(pc.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.pc_switches_press, pc.action))
            TextButton(
                onClick = { choosing = true },
                enabled = !state.loading && (savedCode != null || state.external.isNotEmpty()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.pc_switches_assignment, pc.name, label))
            }
        }
    }
    if (choosing) {
        SwitchifyAlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(pc.name) },
            text = {
                LazyColumn {
                    item {
                        TextButton(onClick = {
                            onAssign(pc.id, null)
                            choosing = false
                        }, modifier = Modifier.fillMaxWidth()) { Text(unassigned) }
                    }
                    items(state.external) { external ->
                        val other = state.switches.firstOrNull {
                            it.id != pc.id && state.assignments[it.id] == external.keyCode
                        }
                        TextButton(
                            onClick = {
                                onAssign(pc.id, external.keyCode)
                                choosing = false
                            },
                            enabled = state.canAssign(pc.id, external.keyCode),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (other == null) external.name
                                else stringResource(R.string.pc_switches_move, external.name, other.name)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.button_cancel)) }
            }
        )
    }
}

@Composable
private fun InfoPanel(title: String, body: String, action: @Composable () -> Unit = {}) {
    Panel(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Dimens.spaceM),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)
        ) {
            Column(modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            action()
        }
    }
}

private fun phaseTitle(phase: PcForwardingPhase): Int = when (phase) {
    PcForwardingPhase.Idle -> R.string.pc_forwarding_status_idle
    PcForwardingPhase.Starting -> R.string.pc_forwarding_status_starting
    PcForwardingPhase.Active -> R.string.pc_forwarding_status_active
    PcForwardingPhase.Failed -> R.string.pc_forwarding_status_failed
}

private fun messageText(message: PcForwardingMessage): Int = when (message) {
    PcForwardingMessage.NoSwitches -> R.string.pc_forwarding_message_no_switches
    PcForwardingMessage.Unsupported -> R.string.pc_forwarding_message_unsupported
    PcForwardingMessage.CaptureUnavailable -> R.string.pc_forwarding_message_capture_unavailable
    PcForwardingMessage.AssignmentRequired -> R.string.pc_switches_assignment_required
    PcForwardingMessage.StartFailed -> R.string.pc_forwarding_message_start_failed
    PcForwardingMessage.SwitchifyUnavailable -> R.string.pc_forwarding_message_switchify_unavailable
    PcForwardingMessage.QueueFull -> R.string.pc_forwarding_message_queue_full
    PcForwardingMessage.MissedEdge -> R.string.pc_forwarding_message_missed_edge
    PcForwardingMessage.ConfigurationChanged -> R.string.pc_forwarding_message_configuration_changed
    PcForwardingMessage.HeldToStop -> R.string.pc_forwarding_message_held_to_stop
    PcForwardingMessage.PcScanningStopped -> R.string.pc_forwarding_message_pc_scanning_stopped
    PcForwardingMessage.IdleTimeout -> R.string.pc_forwarding_message_idle_timeout
    PcForwardingMessage.SelectionSaveFailed -> R.string.pc_forwarding_message_selection_save_failed
    PcForwardingMessage.Revoked -> R.string.pc_forwarding_message_revoked
    PcForwardingMessage.LeftScreen -> R.string.pc_forwarding_message_left_screen
}
