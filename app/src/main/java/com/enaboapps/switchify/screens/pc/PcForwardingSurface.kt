package com.enaboapps.switchify.screens.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enaboapps.switchify.R
import com.enaboapps.switchify.activities.ui.theme.SwitchifyTheme
import com.enaboapps.switchify.components.ActionButton
import com.enaboapps.switchify.components.ActionButtonType
import com.enaboapps.switchify.components.Panel
import com.enaboapps.switchify.components.PanelListRow
import com.enaboapps.switchify.components.SwitchifyAlertDialog
import com.enaboapps.switchify.pc.connection.PcConnectionGraph
import com.enaboapps.switchify.pc.connection.PcConnectionState
import com.enaboapps.switchify.pc.connection.PcProfileStatus
import com.enaboapps.switchify.pc.control.PcControlRequests
import com.enaboapps.switchify.pc.forwarding.InAppSwitchBridge
import com.enaboapps.switchify.pc.forwarding.PcExternalSwitch
import com.enaboapps.switchify.pc.forwarding.PcForwardingController
import com.enaboapps.switchify.pc.forwarding.PcForwardingMessage
import com.enaboapps.switchify.pc.forwarding.PcForwardingPhase
import com.enaboapps.switchify.pc.forwarding.PcForwardingState
import com.enaboapps.switchify.pc.forwarding.SharedPreferencesPcForwardingPreferenceStore
import com.enaboapps.switchify.pc.protocol.PcCommands
import com.enaboapps.switchify.pc.protocol.PcSwitch
import com.enaboapps.switchify.screens.pc.remote.PcControlButton
import com.enaboapps.switchify.theme.Dimens
import com.enaboapps.switchify.utils.DurationText
import com.enaboapps.switchify.utils.findActivity

private val StartButtonHeight = 56.dp
private val StopButtonHeight = 96.dp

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
    val holdToStop = DurationText.full(LocalContext.current.resources, holdToStopMs)
    val active = state.phase == PcForwardingPhase.Active
    if (state.running) RunningPanel(pcName, holdToStop, active)

    ActionButton(
        textResId = if (active) R.string.pc_forwarding_stop else R.string.pc_forwarding_start,
        enabled = active || state.canStart,
        leadingIcon = if (active) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
        onClick = onToggle,
        applyPadding = false,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (active) StopButtonHeight else StartButtonHeight)
    )
    if (state.running) return

    val notice = state.notice
    val noticeText = when {
        state.loading -> stringResource(R.string.pc_switches_loading)
        notice != null -> stringResource(messageText(notice))
        state.tooManyAssignments -> stringResource(R.string.pc_switches_too_many, PcCommands.MAX_SWITCHES)
        else -> null
    }
    if (noticeText != null) {
        Text(
            text = noticeText,
            style = MaterialTheme.typography.bodyMedium,
            color = if (notice == null || notice.informational) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
    if (state.canRefresh) {
        ActionButton(
            textResId = R.string.pc_switches_refresh,
            type = ActionButtonType.SECONDARY,
            onClick = onRefresh,
            applyPadding = false,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (state.loading || state.switches.isEmpty() || state.external.isEmpty()) return

    SwitchList(state, onAssign)
    Text(
        text = stringResource(R.string.pc_forwarding_idle_body, pcName, holdToStop),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RunningPanel(pcName: String, holdToStop: String, active: Boolean) {
    Panel(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Column(
            modifier = Modifier
                .padding(Dimens.spaceM)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)
        ) {
            Text(
                text = if (active) stringResource(R.string.pc_forwarding_status_active, pcName)
                else stringResource(R.string.pc_forwarding_status_starting),
                style = MaterialTheme.typography.titleLarge
            )
            if (active) {
                Text(
                    text = stringResource(R.string.pc_forwarding_active_body, holdToStop),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
private fun SwitchList(state: PcForwardingState, onAssign: (String, Int?) -> Unit) {
    var choosingKeyCode by remember { mutableStateOf<Int?>(null) }
    Panel(modifier = Modifier.fillMaxWidth()) {
        Column {
            state.external.forEachIndexed { index, external ->
                if (index > 0) HorizontalDivider()
                PanelListRow(
                    onClick = { choosingKeyCode = external.keyCode },
                    runtimeTitle = external.name,
                    runtimeSummary = state.pcSwitchFor(external.keyCode)?.let { pcSwitchLabel(it) }
                        ?: stringResource(R.string.pc_switches_not_used)
                )
            }
        }
    }
    state.external.firstOrNull { it.keyCode == choosingKeyCode }?.let { external ->
        PcSwitchPicker(
            external = external,
            state = state,
            onAssign = { id, keyCode ->
                onAssign(id, keyCode)
                choosingKeyCode = null
            },
            onDismiss = { choosingKeyCode = null }
        )
    }
}

@Composable
private fun PcSwitchPicker(
    external: PcExternalSwitch,
    state: PcForwardingState,
    onAssign: (String, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val current = state.pcSwitchFor(external.keyCode)
    val (free, taken) = state.switches.partition { pc ->
        state.externalFor(pc.id).let { it == null || it == external }
    }
    SwitchifyAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(external.name) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
                if (current == null && state.assigned.size >= PcCommands.MAX_SWITCHES) {
                    item { Text(stringResource(R.string.pc_switches_limit, PcCommands.MAX_SWITCHES)) }
                }
                item {
                    PcControlButton(
                        label = stringResource(R.string.pc_switches_not_used),
                        onClick = { if (current == null) onDismiss() else onAssign(current.id, null) },
                        selected = current == null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(free + taken, key = { it.id }) { pc ->
                    val holder = state.externalFor(pc.id)?.takeIf { it != external }
                    val label = pcSwitchLabel(pc)
                    PcControlButton(
                        label = if (holder == null) label else stringResource(R.string.pc_switches_used_by, label, holder.name),
                        onClick = { onAssign(pc.id, external.keyCode) },
                        selected = pc == current,
                        enabled = state.canAssign(pc.id, external.keyCode),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_cancel)) }
        }
    )
}

@Composable
private fun pcSwitchLabel(pc: PcSwitch): String = stringResource(R.string.pc_switches_label, pc.name, pc.action)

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

@Composable
private fun ForwardingPreview(state: PcForwardingState) {
    SwitchifyTheme {
        Surface {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.spaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceM)
            ) {
                ForwardingBody(
                    pcName = "Office PC",
                    state = state,
                    holdToStopMs = PcForwardingController.DEFAULT_HOLD_TO_STOP_MS,
                    onAssign = { _, _ -> },
                    onRefresh = {},
                    onToggle = {}
                )
            }
        }
    }
}

private val PreviewState = PcForwardingState(
    switches = listOf(
        PcSwitch("main", "Main switch", "Select"),
        PcSwitch("side", "Side switch", "Next"),
        PcSwitch("back", "Back switch", "Previous")
    ),
    external = listOf(PcExternalSwitch(1, "Blue button"), PcExternalSwitch(2, "Red button"), PcExternalSwitch(3, "Foot pedal")),
    assignments = mapOf("main" to 1, "side" to 2)
)

@Preview(showBackground = true, name = "PC Switches — ready")
@Composable
private fun ForwardingReadyPreview() = ForwardingPreview(PreviewState)

@Preview(showBackground = true, name = "PC Switches — nothing chosen")
@Composable
private fun ForwardingUnassignedPreview() = ForwardingPreview(PreviewState.copy(assignments = emptyMap()))

@Preview(showBackground = true, name = "PC Switches — running")
@Composable
private fun ForwardingRunningPreview() = ForwardingPreview(PreviewState.copy(phase = PcForwardingPhase.Active))
