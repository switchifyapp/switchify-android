package com.enaboapps.switchify.pc.forwarding

import com.enaboapps.switchify.pc.connection.PcConnectionState
import com.enaboapps.switchify.pc.protocol.PcPointerProfile
import com.enaboapps.switchify.pc.transport.PcUnsubscribe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class PcForwardingSession(
    private val connectionState: StateFlow<PcConnectionState>,
    private val connection: PcForwardingConnection,
    private val registerCleanup: (suspend () -> Unit) -> PcUnsubscribe,
    private val bridge: PcSwitchBridge,
    private val preferences: PcForwardingPreferenceStore,
    private val scope: CoroutineScope,
    private val sessionIds: () -> String = { UUID.randomUUID().toString() }
) {
    private enum class Visibility { Visible, Rotating, Hidden }

    private class Active(
        val desktopId: String,
        val profile: PcPointerProfile,
        val controller: PcForwardingController,
        val stateJob: Job,
        val unregisterCleanup: PcUnsubscribe
    ) {
        var loaded = false
    }

    private val _state = MutableStateFlow(PcForwardingState())
    val state: StateFlow<PcForwardingState> = _state.asStateFlow()

    private val _holdToStopMs = MutableStateFlow(preferences.holdToStopMs())
    val holdToStopMs: StateFlow<Long> = _holdToStopMs.asStateFlow()

    private var active: Active? = null
    private var visibility = Visibility.Hidden
    private var leaves = 0
    private var startRequested = false
    private val connectionJob: Job = scope.launch { connectionState.collect(::onConnection) }

    fun toggle() {
        val current = active ?: return
        scope.launch {
            val controller = current.controller
            if (controller.state.value.phase == PcForwardingPhase.Active) {
                controller.stop()
            } else if (current.loaded) {
                start(current)
            }
        }
    }

    fun requestStart() {
        startRequested = true
        active?.let(::startIfRequested)
    }

    fun assign(id: String, keyCode: Int?) {
        val current = active ?: return
        try {
            current.controller.assign(id, keyCode) { preferences.saveAssignments(current.desktopId, it) }
        } catch (_: IllegalStateException) {
            current.controller.report(PcForwardingMessage.SelectionSaveFailed)
        }
    }

    fun refresh() {
        val current = active ?: return
        if (!current.loaded || current.controller.state.value.running) return
        load(current)
    }

    fun setHoldToStopMs(value: Long) {
        preferences.setHoldToStopMs(value)
        _holdToStopMs.value = preferences.holdToStopMs()
    }

    fun refreshHoldToStop() {
        _holdToStopMs.value = preferences.holdToStopMs()
    }

    fun attach() {
        if (visibility == Visibility.Hidden) refresh()
        visibility = Visibility.Visible
        active?.let(::startIfRequested)
    }

    fun detach(changingConfigurations: Boolean) {
        if (changingConfigurations) {
            if (visibility == Visibility.Visible) visibility = Visibility.Rotating
            return
        }
        visibility = Visibility.Hidden
        leaves += 1
        startRequested = false
        val controller = active?.controller ?: return
        if (!controller.state.value.running) return
        scope.launch { controller.stop(PcForwardingMessage.LeftScreen) }
    }

    fun close(): Job {
        connectionJob.cancel()
        return dispose() ?: Job().apply { complete() }
    }

    private fun onConnection(state: PcConnectionState) {
        val profile = (state as? PcConnectionState.Connected)?.profile
        if (state !is PcConnectionState.Connected || profile == null) {
            dispose()
            _state.value = PcForwardingState()
            return
        }
        val current = active
        if (current != null && current.desktopId == state.desktop.desktopId && current.profile == profile) return
        dispose()
        _state.value = PcForwardingState()
        create(state.desktop.desktopId, profile)
    }

    private fun create(desktopId: String, profile: PcPointerProfile) {
        val controller = PcForwardingController(
            connection = connection,
            bridge = bridge,
            pointerProfile = profile,
            scope = scope,
            holdToStopMs = { _holdToStopMs.value },
            sessionIds = sessionIds
        )
        val stateJob = scope.launch { controller.state.collect { _state.value = it } }
        val unregister = registerCleanup {
            scope.launch {
                controller.cleanup()
            }.join()
        }
        val next = Active(desktopId, profile, controller, stateJob, unregister)
        active = next
        load(next)
    }

    private fun load(next: Active) {
        next.loaded = false
        scope.launch {
            if (active !== next) return@launch
            next.controller.loadSwitches(preferences.assignments(next.desktopId))
            if (active !== next) return@launch
            next.loaded = true
            startIfRequested(next)
        }
    }

    private fun startIfRequested(current: Active) {
        if (!startRequested || visibility != Visibility.Visible || !current.loaded) return
        startRequested = false
        if (current.controller.state.value.running) return
        scope.launch { start(current) }
    }

    private suspend fun start(current: Active) {
        if (active !== current || !current.loaded) return
        val controller = current.controller
        val leavesBefore = leaves
        if (!controller.start()) return
        if (leftSince(leavesBefore, current)) {
            controller.stop(PcForwardingMessage.LeftScreen)
            return
        }
    }

    private fun leftSince(leavesBefore: Int, current: Active): Boolean =
        leaves != leavesBefore || visibility == Visibility.Hidden || active !== current

    private fun dispose(): Job? {
        val current = active ?: return null
        active = null
        startRequested = false
        current.unregisterCleanup.unsubscribe()
        current.stateJob.cancel()
        return scope.launch { current.controller.cleanup() }
    }
}
