package com.enaboapps.switchify.pc.connection

import com.enaboapps.switchify.pc.protocol.PcClock
import com.enaboapps.switchify.pc.transport.PcConnectionStage
import com.enaboapps.switchify.pc.transport.PcConnectionStageObserver
import com.enaboapps.switchify.pc.transport.PcConnectionStageOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicLong

enum class PcDiagnosticLevel(val label: String) {
    Info("info"),
    Warning("warning"),
    Error("error")
}

data class PcDiagnosticEntry(
    val id: Long,
    val timestamp: Long,
    val level: PcDiagnosticLevel,
    val code: String,
    val detail: PcDiagnosticDetail
)

sealed class PcDiagnosticDetail {
    data class Event(val event: PcDiagnosticEvent) : PcDiagnosticDetail()
    data class Stage(val stage: PcConnectionStage, val outcome: PcConnectionStageOutcome) : PcDiagnosticDetail()
}

enum class PcDiagnosticEvent(val code: String) {
    ScanStarted("scan_started"),
    ScanFailed("scan_failed"),
    Connecting("connecting"),
    Connected("connected"),
    ConnectionLost("connection_lost"),
    ConnectionHealthFailed("connection_health_failed"),
    ProfileRecoveryStarted("profile_recovery_started"),
    ProfileRecovered("profile_recovered"),
    ProfileRecoveryExhausted("profile_recovery_exhausted"),
    PairingRequested("pairing_requested"),
    PairingIntentPublished("pairing_intent_published"),
    PairingIntentNotPublished("pairing_intent_not_published"),
    PairingRejected("pairing_rejected"),
    AuthenticationFailed("authentication_failed"),
    Disconnected("disconnected"),
    CommandFailed("command_failed"),
    RemoteNameSyncFailed("remote_name_sync_failed"),
    UnpairFailed("unpair_failed"),
    CleanupComplete("cleanup_complete")
}

class PcDiagnosticLog(private val clock: PcClock = PcClock.System) : PcConnectionStageObserver {
    private val nextId = AtomicLong(1)
    private val _entries = MutableStateFlow<List<PcDiagnosticEntry>>(emptyList())
    val entries: StateFlow<List<PcDiagnosticEntry>> = _entries.asStateFlow()

    fun add(event: PcDiagnosticEvent, level: PcDiagnosticLevel = PcDiagnosticLevel.Info) {
        append(event.code, level, PcDiagnosticDetail.Event(event))
    }

    fun addConnectionStage(stage: PcConnectionStage, outcome: PcConnectionStageOutcome) {
        val level = if (outcome == PcConnectionStageOutcome.Failed || outcome == PcConnectionStageOutcome.TimedOut) {
            PcDiagnosticLevel.Warning
        } else {
            PcDiagnosticLevel.Info
        }
        append(
            "${stage.code}_${outcome.code}",
            level,
            PcDiagnosticDetail.Stage(stage, outcome)
        )
    }

    override fun onConnectionStage(stage: PcConnectionStage, outcome: PcConnectionStageOutcome) =
        addConnectionStage(stage, outcome)

    fun clear() {
        _entries.value = emptyList()
    }

    /** Plain-text log for support, with each entry's message written by [describe]. */
    fun export(describe: (PcDiagnosticEntry) -> String): String = _entries.value.joinToString("\n") { entry ->
        "${TIMESTAMP_FORMAT.format(Instant.ofEpochMilli(entry.timestamp))} [${entry.level.label}] ${entry.code}: ${describe(entry)}"
    }

    private fun append(code: String, level: PcDiagnosticLevel, detail: PcDiagnosticDetail) {
        val entry = PcDiagnosticEntry(nextId.getAndIncrement(), clock.nowMillis(), level, code, detail)
        _entries.update { (listOf(entry) + it).take(MAX_ENTRIES) }
    }

    companion object {
        const val MAX_ENTRIES = 200

        private val TIMESTAMP_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)
    }
}
