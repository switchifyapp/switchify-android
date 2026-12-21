package com.enaboapps.switchify.pc.forwarding

import com.enaboapps.switchify.pc.protocol.PcCommand
import com.enaboapps.switchify.pc.protocol.PcCommandTypes
import com.enaboapps.switchify.pc.protocol.PcCommands
import com.enaboapps.switchify.pc.protocol.PcPointerProfile
import com.enaboapps.switchify.pc.protocol.PcResponse
import com.enaboapps.switchify.pc.protocol.PcResponseMode
import com.enaboapps.switchify.pc.protocol.PcSwitch
import com.enaboapps.switchify.pc.protocol.PcSwitchProfileKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

interface PcForwardingConnection {
    suspend fun request(command: PcCommand, responseMode: PcResponseMode = PcResponseMode.Ack): PcResponse?

    suspend fun send(command: PcCommand, responseMode: PcResponseMode = PcResponseMode.Ack): Boolean
}

enum class PcForwardingPhase {
    Idle,
    Starting,
    Active,
    Failed
}

enum class PcForwardingMessage {
    NoSwitches,
    Unsupported,
    CaptureUnavailable,
    AssignmentRequired,
    StartFailed,
    SwitchifyUnavailable,
    QueueFull,
    MissedEdge,
    ConfigurationChanged,
    HeldToStop,
    PcScanningStopped,
    IdleTimeout,
    SelectionSaveFailed,
    Revoked,
    LeftScreen;

    val informational: Boolean
        get() = this == HeldToStop || this == LeftScreen || this == AssignmentRequired
}

data class PcForwardingMapping(
    val keyCode: Int,
    val switchId: Int,
    val pressed: Boolean,
    val downTimeMs: Long?
)

data class PcForwardingState(
    val phase: PcForwardingPhase = PcForwardingPhase.Idle,
    val switches: List<PcSwitch> = emptyList(),
    val external: List<PcExternalSwitch> = emptyList(),
    val assignments: Map<String, Int> = emptyMap(),
    val mappings: List<PcForwardingMapping> = emptyList(),
    val loading: Boolean = false,
    val message: PcForwardingMessage? = null
) {
    val running: Boolean
        get() = phase == PcForwardingPhase.Starting || phase == PcForwardingPhase.Active

    val assigned: List<PcSwitch>
        get() = switches.filter { externalFor(it.id) != null }

    val tooManyAssignments: Boolean
        get() = assigned.size > PcCommands.MAX_SWITCHES

    val canStart: Boolean
        get() = !running && !loading && assigned.size in 1..PcCommands.MAX_SWITCHES

    val canRefresh: Boolean
        get() = !running && !loading &&
            (switches.isEmpty() || (phase == PcForwardingPhase.Failed && external.isNotEmpty()))

    val notice: PcForwardingMessage?
        get() = when {
            running || loading || switches.isEmpty() -> message
            external.isEmpty() -> PcForwardingMessage.CaptureUnavailable
            message == PcForwardingMessage.SelectionSaveFailed -> message
            assigned.isEmpty() -> PcForwardingMessage.AssignmentRequired
            tooManyAssignments || message == PcForwardingMessage.CaptureUnavailable -> null
            else -> message
        }

    fun pcSwitchFor(keyCode: Int): PcSwitch? = switches.firstOrNull { assignments[it.id] == keyCode }

    fun externalFor(id: String): PcExternalSwitch? = external.firstOrNull { it.keyCode == assignments[id] }

    fun canAssign(id: String, code: Int?): Boolean {
        if (running || loading || switches.none { it.id == id }) return false
        if (code == null) return true
        if (external.none { it.keyCode == code }) return false
        return assigned.size < PcCommands.MAX_SWITCHES || assigned.any { it.id == id || assignments[it.id] == code }
    }
}

class PcForwardingController(
    private val connection: PcForwardingConnection,
    private val bridge: PcSwitchBridge,
    private val pointerProfile: PcPointerProfile,
    private val scope: CoroutineScope,
    private val holdToStopMs: () -> Long = { DEFAULT_HOLD_TO_STOP_MS },
    private val sessionIds: () -> String = { UUID.randomUUID().toString() }
) {
    private val _state = MutableStateFlow(PcForwardingState())
    val state: StateFlow<PcForwardingState> = _state.asStateFlow()

    private var generation = 0L
    private var sessionId = ""
    private var sequence = 0L
    private var bridgeSequence = 0L
    private var attempt = 0
    private var disposed = false
    private var stopping: Deferred<Unit>? = null
    private var starting: Deferred<Boolean>? = null
    private var pending = 0
    private var expectedSwitches = emptyList<PcExternalSwitch>()
    private var syncJob: Job? = null
    private var idleJob: Job? = null
    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val unsubscribe: () -> Unit

    init {
        scope.launch {
            for (operation in queue) operation()
        }
        unsubscribe = bridge.subscribe { event -> scope.launch { accept(event) } }
    }

    suspend fun loadSwitches(saved: Map<String, Int>) {
        if (disposed || state.value.running || state.value.loading) return
        set { copy(loading = true, message = null) }
        val switches = requestSwitches()
        if (disposed) return
        val snapshot = bridge.snapshot()
        set {
            PcForwardingState(
                phase = if (switches == null) PcForwardingPhase.Failed else PcForwardingPhase.Idle,
                switches = switches.orEmpty(),
                external = snapshot.externalSwitches,
                assignments = saved,
                message = when {
                    switches == null -> PcForwardingMessage.Unsupported
                    switches.isEmpty() -> PcForwardingMessage.NoSwitches
                    else -> null
                }
            )
        }
    }

    private suspend fun requestSwitches(): List<PcSwitch>? {
        if (!GENERIC_COMMANDS.all(pointerProfile.capabilities::supports)) return null
        val switches = mutableListOf<PcSwitch>()
        val ids = mutableSetOf<String>()
        var revision: Long? = null
        while (!disposed) {
            val response = requestSafely(PcCommands.switchProfileList(switches.size))
            val catalog = (response as? PcResponse.SwitchProfileCatalog)?.catalog ?: return null
            if (revision != null && revision != catalog.catalogRevision) return null
            revision = catalog.catalogRevision
            val supportsScanning = catalog.profiles.any { profile ->
                profile.kind == PcSwitchProfileKind.Scanning && profile.id == PcCommands.SCANNING_PROFILE &&
                    profile.version == PcCommands.SCANNING_VERSION
            }
            if (!supportsScanning) return null
            val page = catalog.pcSwitches ?: return null
            if (page.isEmpty() && switches.isNotEmpty()) return null
            if (switches.size + page.size > PcCommands.MAX_CATALOG_SWITCHES || page.any { !ids.add(it.id) }) return null
            switches.addAll(page)
            val next = catalog.nextPcSwitchOffset ?: return switches
            if (page.size != PcCommands.MAX_SWITCHES || next != switches.size || next >= PcCommands.MAX_CATALOG_SWITCHES) return null
        }
        return null
    }

    fun assign(id: String, code: Int?, save: (Map<String, Int>) -> Unit) {
        val current = state.value
        if (disposed || !current.canAssign(id, code)) return
        val next = current.assignments.filterValues { it != code }.toMutableMap()
        if (code == null) next.remove(id) else next[id] = code
        save(next)
        set { copy(assignments = next, message = null) }
    }

    fun report(message: PcForwardingMessage) = set { copy(message = message) }

    suspend fun start(): Boolean {
        stopping?.await()
        starting?.let { inFlight ->
            if (_state.value.running) return false
            inFlight.await()
        }
        if (_state.value.running) return false
        val job = scope.async(start = CoroutineStart.UNDISPATCHED) {
            try {
                startNow()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failStart()
                false
            }
        }
        starting = job
        try {
            return job.await()
        } finally {
            if (starting === job) starting = null
        }
    }

    suspend fun stop(message: PcForwardingMessage? = null) {
        stopping?.let { return it.await() }
        attempt += 1
        if (!_state.value.running) return
        val stoppedGeneration = generation
        clearTimers()
        set {
            copy(
                phase = PcForwardingPhase.Idle,
                mappings = mappings.map { it.copy(pressed = false, downTimeMs = null) },
                message = message
            )
        }
        val job = scope.async(start = CoroutineStart.UNDISPATCHED) {
            bridge.setForwardingActive(stoppedGeneration, false)
            enqueue { stopPc() }.await()
        }
        stopping = job
        try {
            job.await()
        } finally {
            if (stopping === job) stopping = null
        }
    }

    suspend fun cleanup() {
        disposed = true
        stop()
        unsubscribe()
        queue.close()
    }

    private suspend fun startNow(): Boolean {
        if (_state.value.running || disposed) return false
        val current = ++attempt
        val snapshot = bridge.snapshot()
        val currentState = state.value
        if (currentState.loading || currentState.switches.isEmpty()) return false
        if (!snapshot.captureAvailable || snapshot.externalSwitches.isEmpty()) {
            set {
                copy(
                    phase = PcForwardingPhase.Failed,
                    external = snapshot.externalSwitches,
                    message = PcForwardingMessage.CaptureUnavailable
                )
            }
            return false
        }
        val updated = currentState.copy(external = snapshot.externalSwitches)
        val assigned = updated.assigned
        val codes = assigned.map { currentState.assignments.getValue(it.id) }
        if (assigned.size !in 1..PcCommands.MAX_SWITCHES || codes.distinct().size != codes.size) {
            set { updated.copy(message = if (updated.tooManyAssignments) null else PcForwardingMessage.AssignmentRequired) }
            return false
        }
        set { copy(phase = PcForwardingPhase.Starting, message = null) }
        generation = bridge.nextGeneration()
        sessionId = sessionIds()
        sequence = 0
        bridgeSequence = 0
        expectedSwitches = snapshot.externalSwitches.sortedBy { it.keyCode }
        val mappings = codes.mapIndexed { index, code ->
            PcForwardingMapping(code, index + 1, pressed = false, downTimeMs = null)
        }
        val ok = sendSafely(PcCommands.switchSessionStart(sessionId, assigned.map { it.id }))
        if (current != attempt || disposed) {
            if (ok) stopPc()
            return false
        }
        if (!ok) {
            set { copy(phase = PcForwardingPhase.Failed, message = PcForwardingMessage.StartFailed) }
            return false
        }
        if (!bridge.setForwardingActive(generation, true)) {
            stopPc()
            if (current == attempt && !disposed) {
                set { copy(phase = PcForwardingPhase.Failed, message = PcForwardingMessage.SwitchifyUnavailable) }
            }
            return false
        }
        if (current != attempt || disposed) {
            bridge.setForwardingActive(generation, false)
            stopPc()
            return false
        }
        set {
            copy(
                phase = PcForwardingPhase.Active,
                mappings = mappings,
                message = null
            )
        }
        syncNow(heldIds(), current)
        if (current != attempt || disposed) return false
        syncJob = scope.launch {
            while (true) {
                delay(SYNC_INTERVAL_MS)
                if (pending >= MAX_PENDING) {
                    fire { stop(PcForwardingMessage.QueueFull) }
                    return@launch
                }
                val held = heldIds()
                enqueue { syncNow(held, current) }
            }
        }
        resetIdle()
        return true
    }

    private fun accept(event: PcSwitchBridgeEvent) {
        val current = _state.value
        when (event) {
            is PcSwitchBridgeEvent.Revoked -> {
                if (event.generation == generation && current.running) {
                    fire { stop(PcForwardingMessage.Revoked) }
                }
                return
            }
            is PcSwitchBridgeEvent.Snapshot -> {
                set { copy(external = event.snapshot.externalSwitches) }
                if (!current.running) return
                val configured = event.snapshot.externalSwitches.sortedBy { it.keyCode }
                if (!event.snapshot.captureAvailable || configured != expectedSwitches) {
                    fire { stop(PcForwardingMessage.ConfigurationChanged) }
                }
                return
            }
            is PcSwitchBridgeEvent.SwitchEdge -> acceptEdge(event)
        }
    }

    private fun acceptEdge(event: PcSwitchBridgeEvent.SwitchEdge) {
        if (event.generation != generation || _state.value.phase != PcForwardingPhase.Active) return
        if (pending >= MAX_PENDING) {
            fire { stop(PcForwardingMessage.QueueFull) }
            return
        }
        if (event.sequence != bridgeSequence + 1) {
            fire { stop(PcForwardingMessage.MissedEdge) }
            return
        }
        bridgeSequence = event.sequence
        val mapping = _state.value.mappings.firstOrNull { it.keyCode == event.keyCode } ?: return
        resetIdle()
        val duration = (event.eventTimeMs - event.downTimeMs).coerceAtLeast(0)
        val holdToStop = holdToStopMs()
        val heldLongEnough = !event.down && !event.cancelled && duration >= holdToStop
        if (heldLongEnough) {
            fire { stop(PcForwardingMessage.HeldToStop) }
            return
        }
        if (event.cancelled) {
            updateMapping(event.keyCode, pressed = false, downTimeMs = null)
            val current = attempt
            val held = heldIds()
            enqueue { syncNow(held, current) }
            return
        }
        val replacement = event.down && mapping.pressed && mapping.downTimeMs != event.downTimeMs
        val withdrawn = if (replacement) heldIds().filter { it != mapping.switchId } else null
        updateMapping(event.keyCode, pressed = event.down, downTimeMs = if (event.down) event.downTimeMs else null)
        val current = attempt
        enqueue {
            if (current != attempt || _state.value.phase != PcForwardingPhase.Active) return@enqueue
            if (withdrawn != null) syncNow(withdrawn, current)
            if (current != attempt || _state.value.phase != PcForwardingPhase.Active) return@enqueue
            edge(mapping.switchId, event.down)
        }
    }

    private suspend fun edge(switchId: Int, down: Boolean) {
        sequence += 1
        val ok = sendSafely(PcCommands.switchEdge(switchId, down, sessionId, sequence))
        if (!ok) fire { stop(PcForwardingMessage.PcScanningStopped) }
    }

    private suspend fun syncNow(held: List<Int>, current: Int) {
        if (current != attempt || _state.value.phase != PcForwardingPhase.Active) return
        sequence += 1
        val ok = sendSafely(PcCommands.switchSync(sessionId, sequence, held))
        if (current == attempt && !ok) {
            fire { stop(PcForwardingMessage.PcScanningStopped) }
        }
    }

    private suspend fun stopPc() {
        sequence += 1
        sendSafely(PcCommands.switchSessionStop(sessionId, sequence))
    }

    private fun resetIdle() {
        idleJob?.cancel()
        idleJob = null
        idleJob = scope.launch {
            delay(IDLE_TIMEOUT_MS)
            fire { stop(PcForwardingMessage.IdleTimeout) }
        }
    }

    private fun clearTimers() {
        syncJob?.cancel()
        idleJob?.cancel()
        syncJob = null
        idleJob = null
    }

    private fun heldIds(): List<Int> = _state.value.mappings.filter { it.pressed }.map { it.switchId }

    private fun updateMapping(keyCode: Int, pressed: Boolean, downTimeMs: Long?) = set {
        copy(mappings = mappings.map { if (it.keyCode == keyCode) it.copy(pressed = pressed, downTimeMs = downTimeMs) else it })
    }

    private fun enqueue(operation: suspend () -> Unit): Deferred<Unit> {
        val done = CompletableDeferred<Unit>()
        pending += 1
        val queued = queue.trySend {
            try {
                operation()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Queued operations report their own failures through state; one failing must not stop the queue.
            } finally {
                pending -= 1
                done.complete(Unit)
            }
        }
        if (!queued.isSuccess) {
            pending -= 1
            done.complete(Unit)
        }
        return done
    }

    private fun fire(block: suspend () -> Unit) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { block() }
    }

    private suspend fun failStart() {
        attempt += 1
        clearTimers()
        if (generation != 0L) bridge.setForwardingActive(generation, false)
        if (sessionId.isNotEmpty()) stopPc()
        set {
            copy(
                phase = PcForwardingPhase.Failed,
                mappings = mappings.map { it.copy(pressed = false, downTimeMs = null) },
                message = PcForwardingMessage.StartFailed
            )
        }
    }

    private suspend fun requestSafely(command: PcCommand): PcResponse? = try {
        connection.request(command)
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private suspend fun sendSafely(command: PcCommand, responseMode: PcResponseMode = PcResponseMode.Ack): Boolean = try {
        connection.send(command, responseMode)
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        false
    }

    private fun set(transform: PcForwardingState.() -> PcForwardingState) = _state.update(transform)

    companion object {
        const val DEFAULT_HOLD_TO_STOP_MS = 5_000L
        const val SYNC_INTERVAL_MS = 1_000L
        const val IDLE_TIMEOUT_MS = 60_000L
        const val MAX_PENDING = 64

        val GENERIC_COMMANDS = listOf(
            PcCommandTypes.SWITCH_PROFILE_LIST,
            PcCommandTypes.SWITCH_SESSION_START,
            PcCommandTypes.SWITCH_EDGE,
            PcCommandTypes.SWITCH_SYNC,
            PcCommandTypes.SWITCH_SESSION_STOP
        )
    }
}
