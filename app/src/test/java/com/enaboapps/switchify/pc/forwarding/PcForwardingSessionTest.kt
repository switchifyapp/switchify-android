package com.enaboapps.switchify.pc.forwarding

import com.enaboapps.switchify.pc.connection.PcConnectionState
import com.enaboapps.switchify.pc.connection.PcProfileStatus
import com.enaboapps.switchify.pc.protocol.PcPlatform
import com.enaboapps.switchify.pc.protocol.PcResponse
import com.enaboapps.switchify.pc.protocol.PcSwitchProfileCatalog
import com.enaboapps.switchify.pc.transport.PcDiscoveredDesktop
import com.enaboapps.switchify.pc.transport.PcUnsubscribe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PcForwardingSessionTest {
    private val desktop = PcDiscoveredDesktop("desktop", "Desk", PcPlatform.Windows, null, "peripheral", null)

    private class Harness(
        val connectionState: MutableStateFlow<PcConnectionState>,
        val connection: FakeConnection,
        val bridge: FakeBridge,
        val preferences: FakePreferences,
        val cleanups: MutableList<suspend () -> Unit>,
        val session: PcForwardingSession
    )

    private fun connected(profileCommands: List<String> = GENERIC_COMMANDS) =
        PcConnectionState.Connected(desktop, pointerProfile(profileCommands), PcProfileStatus.Ready)

    private fun TestScope.harness(connection: FakeConnection = FakeConnection(), attached: Boolean = true): Harness {
        val state = MutableStateFlow<PcConnectionState>(connected())
        val bridge = FakeBridge()
        val preferences = FakePreferences()
        val cleanups = mutableListOf<suspend () -> Unit>()
        val session = PcForwardingSession(
            connectionState = state,
            connection = connection,
            registerCleanup = { cleanup ->
                cleanups += cleanup
                PcUnsubscribe { cleanups -= cleanup }
            },
            bridge = bridge,
            preferences = preferences,
            scope = backgroundScope,
            sessionIds = { "00000000-0000-4000-8000-000000000001" }
        )
        if (attached) session.attach()
        runCurrent()
        return Harness(state, connection, bridge, preferences, cleanups, session)
    }

    @Test
    fun movesAndClearsAssignmentsAndKeepsThemSeparatePerPc() = runTest {
        val h = harness()
        h.session.assign("pc-8", 20)
        h.session.assign("pc-2", null)
        runCurrent()
        val saved = assignments - "pc-1" - "pc-2" + ("pc-8" to 20)
        assertEquals(saved, h.session.state.value.assignments)
        h.connectionState.value = connected().copy(desktop = desktop.copy(desktopId = "other"))
        runCurrent()
        assertTrue(h.session.state.value.assignments.isEmpty())
        h.connectionState.value = connected()
        runCurrent()
        assertEquals(saved, h.session.state.value.assignments)
        h.preferences.failSaves = true
        h.session.assign("pc-8", null)
        runCurrent()
        assertEquals(saved, h.session.state.value.assignments)
        assertEquals(PcForwardingMessage.SelectionSaveFailed, h.session.state.value.message)
    }

    @Test
    fun refreshKeepsAssignmentsByIdAfterEdits() = runTest {
        val h = harness()
        val renamed = pcSwitches[2].copy(name = "New name", action = "Select")
        h.connection.response = PcResponse.SwitchProfileCatalog(
            "new", PcSwitchProfileCatalog(2, listOf(scanningProfile), listOf(renamed))
        )
        h.session.refresh()
        runCurrent()
        assertEquals(listOf(renamed), h.session.state.value.assigned)
        h.session.toggle()
        runCurrent()
        h.session.assign(renamed.id, null)
        assertEquals(22, h.preferences.saved["desktop"]?.get(renamed.id))
        h.bridge.edge(1, 22, true, 0, 0)
        runCurrent()
        assertEquals(1, h.connection.of("switch.edge").single().payload["switchId"])
    }

    @Test
    fun clearsAnOldListWhenRefreshReturnsNoEnabledSwitches() = runTest {
        val h = harness()
        h.connection.response = PcResponse.SwitchProfileCatalog(
            "empty", PcSwitchProfileCatalog(2, listOf(scanningProfile), emptyList())
        )
        h.session.refresh()
        runCurrent()
        assertTrue(h.session.state.value.switches.isEmpty())
        assertEquals(PcForwardingMessage.NoSwitches, h.session.state.value.message)
        h.session.toggle()
        runCurrent()
        assertTrue(h.connection.sent.isEmpty())
    }

    @Test
    fun doesNotRestartScanningOrAfterAManualStop() = runTest {
        val scanning = harness(FakeConnection(catalog(scanningProfile)))
        scanning.session.toggle()
        runCurrent()
        assertEquals(PcForwardingPhase.Active, scanning.session.state.value.phase)
        scanning.connectionState.value = PcConnectionState.Reconnecting(desktop, 1)
        runCurrent()
        scanning.connectionState.value = connected()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, scanning.session.state.value.phase)

        val manual = harness()
        manual.session.toggle()
        runCurrent()
        manual.session.toggle()
        runCurrent()
        manual.connectionState.value = PcConnectionState.Reconnecting(desktop, 1)
        runCurrent()
        manual.connectionState.value = connected()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, manual.session.state.value.phase)
        assertEquals(1, manual.connection.of("switch.session.start").size)
    }

    @Test
    fun aDisconnectRunsTheRegisteredCleanupAndDoesNotRestart() = runTest {
        val h = harness()
        h.session.toggle()
        runCurrent()
        assertEquals(1, h.cleanups.size)
        h.cleanups.toList().forEach { it() }
        runCurrent()
        assertEquals(1, h.connection.of("switch.session.stop").size)
        assertEquals(listOf(41L to true, 41L to false), h.bridge.active)
        h.connectionState.value = PcConnectionState.Idle(emptyList())
        runCurrent()
        assertTrue(h.cleanups.isEmpty())
        h.connectionState.value = connected()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
    }

    @Test
    fun leavingTheSurfaceThenReconnectingDoesNotRestart() = runTest {
        val h = harness()
        h.session.toggle()
        runCurrent()
        h.session.detach(changingConfigurations = false)
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(PcForwardingMessage.LeftScreen, h.session.state.value.message)
        h.connectionState.value = PcConnectionState.Reconnecting(desktop, 1)
        runCurrent()
        h.connectionState.value = connected()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
        h.session.attach()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
    }

    @Test
    fun reconnectingThenLeavingTheSurfaceDoesNotRestart() = runTest {
        val h = harness()
        h.session.toggle()
        runCurrent()
        h.connectionState.value = PcConnectionState.Reconnecting(desktop, 1)
        runCurrent()
        h.session.detach(changingConfigurations = false)
        runCurrent()
        h.connectionState.value = connected()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
        h.session.attach()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
    }

    @Test
    fun aReconnectWhileTheSurfaceIsHiddenNeverStartsForwarding() = runTest {
        listOf(true, false).forEach { changingConfigurations ->
            val h = harness()
            h.session.toggle()
            runCurrent()
            h.connectionState.value = PcConnectionState.Reconnecting(desktop, 1)
            runCurrent()
            h.session.detach(changingConfigurations)
            h.connectionState.value = connected()
            runCurrent()
            assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
            assertEquals(1, h.connection.of("switch.session.start").size)
            assertEquals(1, h.bridge.active.count { it.second })
        }
    }

    @Test
    fun aStartWaitingOnAStopAckIsStoppedWhenTheSurfaceIsLeft() = runTest {
        val stopAck = CompletableDeferred<Boolean>()
        val connection = FakeConnection()
        connection.onSend = { command, _ -> if (command.type == "switch.session.stop") stopAck.await() else true }
        val h = harness(connection)
        h.session.toggle()
        runCurrent()
        h.session.toggle()
        runCurrent()
        h.session.toggle()
        runCurrent()
        h.session.detach(changingConfigurations = false)
        runCurrent()
        stopAck.complete(true)
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(PcForwardingMessage.LeftScreen, h.session.state.value.message)
        assertFalse(h.bridge.active.last().second)
        h.connectionState.value = PcConnectionState.Reconnecting(desktop, 1)
        runCurrent()
        h.connectionState.value = connected()
        h.session.attach()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
    }

    @Test
    fun rotatingKeepsAnActiveSession() = runTest {
        val h = harness()
        h.session.toggle()
        runCurrent()
        h.session.detach(changingConfigurations = true)
        h.session.attach()
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
    }

    @Test
    fun startingWhileHiddenStopsAtOnce() = runTest {
        val h = harness(attached = false)
        h.session.toggle()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(PcForwardingMessage.LeftScreen, h.session.state.value.message)
        h.connectionState.value = PcConnectionState.Reconnecting(desktop, 1)
        runCurrent()
        h.connectionState.value = connected()
        h.session.attach()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
    }

    @Test
    fun aStartRequestStartsForwardingOnceSwitchesLoad() = runTest {
        val connection = FakeConnection()
        val state = MutableStateFlow<PcConnectionState>(PcConnectionState.Idle(emptyList()))
        val session = PcForwardingSession(state, connection, { PcUnsubscribe {} }, FakeBridge(), FakePreferences(), backgroundScope)
        session.requestStart()
        session.attach()
        runCurrent()
        assertTrue(connection.of("switch.session.start").isEmpty())
        state.value = connected()
        runCurrent()
        assertEquals(PcForwardingPhase.Active, session.state.value.phase)
        assertEquals(1, connection.of("switch.session.start").size)
        session.requestStart()
        runCurrent()
        assertEquals(PcForwardingPhase.Active, session.state.value.phase)
        assertEquals(1, connection.of("switch.session.start").size)
    }

    @Test
    fun aStartRequestWithoutAnAvailableAssignmentExplainsHowToStart() = runTest {
        val h = harness()
        h.preferences.saved.clear()
        h.session.refresh()
        runCurrent()
        h.session.requestStart()
        runCurrent()
        assertEquals(PcForwardingMessage.AssignmentRequired, h.session.state.value.message)
        assertTrue(h.connection.of("switch.session.start").isEmpty())
        h.session.assign("pc-1", 20)
        runCurrent()
        assertNull(h.session.state.value.message)
    }

    @Test
    fun aStartRequestIsDroppedWhenTheScreenIsLeft() = runTest {
        val h = harness(attached = false)
        h.session.requestStart()
        h.session.detach(changingConfigurations = false)
        h.session.attach()
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.session.state.value.phase)
        assertTrue(h.connection.of("switch.session.start").isEmpty())
    }

    @Test
    fun anEqualProfileFromTheSamePcKeepsTheRunningController() = runTest {
        val h = harness()
        h.session.toggle()
        runCurrent()
        h.connectionState.value = connected()
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.session.state.value.phase)
        assertEquals(1, h.connection.of("switch.session.start").size)
        assertTrue(h.connection.of("switch.session.stop").isEmpty())
    }

    @Test
    fun closingStopsTheActiveSession() = runTest {
        val h = harness()
        h.session.toggle()
        runCurrent()
        h.session.close().join()
        assertEquals(1, h.connection.of("switch.session.stop").size)
        assertFalse(h.bridge.active.last().second)
        assertTrue(h.cleanups.isEmpty())
    }

    @Test
    fun readsOnlyValidSavedSwitchIdsAndKeyCodes() {
        val raw = """{"blue":24,"red":"25","":20,"invalid":-1}"""
        assertEquals(mapOf("blue" to 24), PcForwardingPreferences.decodeAssignments(raw))
        assertTrue(PcForwardingPreferences.decodeAssignments("broken").isEmpty())
        assertTrue(PcForwardingPreferences.decodeAssignments(42).isEmpty())
    }

    @Test
    fun keepsOnlyUnambiguousSavedAssignments() {
        val raw = """{"left":20,"right":20,"head":24}"""
        assertEquals(mapOf("head" to 24), PcForwardingPreferences.decodeAssignments(raw))
    }

    @Test
    fun holdToStopIsLimitedToTheOfferedDurations() = runTest {
        val h = harness()
        h.session.setHoldToStopMs(8_000)
        assertEquals(8_000L, h.session.holdToStopMs.value)
        h.session.setHoldToStopMs(4_000)
        assertEquals(PcForwardingController.DEFAULT_HOLD_TO_STOP_MS, h.session.holdToStopMs.value)
    }
}
