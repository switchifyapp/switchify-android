package com.enaboapps.switchify.pc.forwarding

import com.enaboapps.switchify.pc.protocol.PcCommandTypes
import com.enaboapps.switchify.pc.protocol.PcResponse
import com.enaboapps.switchify.pc.protocol.PcResponseMode
import com.enaboapps.switchify.pc.protocol.PcSwitchProfileCatalog
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PcForwardingControllerTest {
    private class Harness(
        val bridge: FakeBridge,
        val connection: FakeConnection,
        val controller: PcForwardingController
    )

    private fun TestScope.harness(
        commands: List<String> = GENERIC_COMMANDS,
        noAckCommands: List<String> = emptyList(),
        switchScanning: Boolean = false,
        connection: FakeConnection = FakeConnection(),
        bridge: FakeBridge = FakeBridge(),
        holdToStopMs: Long = 5_000,
        sessionId: String = "00000000-0000-4000-8000-000000000001"
    ): Harness {
        val controller = PcForwardingController(
            connection = connection,
            bridge = bridge,
            pointerProfile = pointerProfile(commands, noAckCommands, switchScanning),
            scope = backgroundScope,
            holdToStopMs = { holdToStopMs },
            sessionIds = { sessionId }
        )
        return Harness(bridge, connection, controller)
    }

    private fun scanningHarness(scope: TestScope, connection: FakeConnection = FakeConnection(catalog(scanningProfile))) =
        scope.harness(noAckCommands = listOf(PcCommandTypes.SWITCH_EDGE), switchScanning = true, connection = connection)

    private fun page(offset: Int, next: Int?) = PcResponse.SwitchProfileCatalog(
        "catalog",
        PcSwitchProfileCatalog(
            1, listOf(scanningProfile),
            pcSwitches.mapIndexed { index, pc -> pc.copy(id = "pc-" + (offset + index + 1)) },
            next
        )
    )

    @Test
    fun loadsAllPagesInOrderAndLimitsAssignmentsToEight() = runTest {
        val h = scanningHarness(this)
        val offsets = (0 until 128 step 8).toList()
        offsets.forEach { offset -> h.connection.pages.add(page(offset, (offset + 8).takeIf { it < 128 })) }
        h.controller.loadSwitches(assignments)
        val state = h.controller.state.value
        assertEquals((1..128).map { "pc-$it" }, state.switches.map { it.id })
        assertEquals(offsets, h.connection.requests.map { it.payload["pcSwitchOffset"] ?: 0 })
        assertFalse(state.canAssign("pc-128", 29))
        h.controller.assign("pc-128", 20) {}
        assertTrue(h.controller.start())
        val start = h.connection.of("switch.session.start").single().payload
        assertEquals((2..8).map { "pc-$it" } + "pc-128", start["switchIds"])
        h.controller.cleanup()
    }

    @Test
    fun keepsRestoredAssignmentsUntilTheUserClearsTheExtraSwitch() = runTest {
        val h = scanningHarness(this)
        h.connection.pages.add(page(0, 8))
        h.connection.pages.add(page(8, null))
        val saved = assignments + ("pc-9" to 28)
        h.controller.loadSwitches(saved)
        assertTrue(h.controller.state.value.tooManyAssignments)
        assertFalse(h.controller.start())
        assertEquals(saved, h.controller.state.value.assignments)
        h.controller.assign("pc-9", null) { assertEquals(assignments, it) }
        assertFalse(h.controller.state.value.tooManyAssignments)
        assertTrue(h.controller.start())
        h.controller.cleanup()
    }

    @Test
    fun acceptsAShortPageOnlyAtTheEndOfTheList() = runTest {
        val second = page(8, null)
        for (next in listOf(9, null)) {
            val h = scanningHarness(this)
            h.connection.pages.add(page(0, 8))
            h.connection.pages.add(second.copy(catalog = second.catalog.copy(
                pcSwitches = second.catalog.pcSwitches?.take(1),
                nextPcSwitchOffset = next
            )))
            h.controller.loadSwitches(assignments)
            assertEquals(2, h.connection.requests.size)
            assertEquals(if (next == null) 9 else 0, h.controller.state.value.switches.size)
        }
    }

    @Test
    fun rejectsMissingDuplicateOrOutOfSequencePagesWithoutPublishingPartialResults() = runTest {
        val second = page(8, null)
        val changed = second.copy(catalog = second.catalog.copy(catalogRevision = 2))
        for (invalid in listOf(null, page(0, null), page(8, 8), page(8, 17), changed)) {
            val h = scanningHarness(this)
            h.connection.pages.add(page(0, 8))
            h.connection.pages.add(invalid)
            h.controller.loadSwitches(assignments)
            val state = h.controller.state.value
            assertEquals(PcForwardingPhase.Failed, state.phase)
            assertTrue(state.switches.isEmpty())
            assertEquals(assignments, state.assignments)
            assertEquals(2, h.connection.requests.size)
        }
    }

    @Test
    fun showsWhichPcSwitchEachExternalSwitchControls() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(mapOf("pc-1" to 20, "pc-2" to 99, "removed" to 21))
        val state = h.controller.state.value
        assertEquals("pc-1", state.pcSwitchFor(20)?.id)
        assertEquals(20, state.externalFor("pc-1")?.keyCode)
        assertNull(state.externalFor("pc-2"))
        assertNull(state.pcSwitchFor(21))
        assertTrue(state.canStart)
        assertFalse(state.canRefresh)
        assertNull(state.notice)
    }

    @Test
    fun explainsWhyStartIsUnavailable() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(emptyMap())
        assertFalse(h.controller.state.value.canStart)
        assertEquals(PcForwardingMessage.AssignmentRequired, h.controller.state.value.notice)
        h.bridge.emit(PcSwitchBridgeEvent.Snapshot(PcSwitchBridgeSnapshot.Unavailable))
        runCurrent()
        assertEquals(PcForwardingMessage.CaptureUnavailable, h.controller.state.value.notice)
        h.controller.cleanup()
    }

    @Test
    fun offersRefreshWhenSwitchesCannotLoadOrStart() = runTest {
        val unloaded = scanningHarness(this, FakeConnection(null))
        unloaded.controller.loadSwitches(assignments)
        assertTrue(unloaded.controller.state.value.canRefresh)
        val rejected = scanningHarness(this)
        rejected.connection.onSend = { _, _ -> false }
        rejected.controller.loadSwitches(assignments)
        assertFalse(rejected.controller.start())
        assertTrue(rejected.controller.state.value.canRefresh)
        rejected.controller.assign("pc-1", null) {}
        assertTrue(rejected.controller.state.value.canRefresh)
    }

    @Test
    fun explainsThatSwitchesAreUnavailableAfterTheServiceStops() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        assertTrue(h.controller.start())
        h.bridge.emit(PcSwitchBridgeEvent.Revoked(41))
        h.bridge.emit(PcSwitchBridgeEvent.Snapshot(PcSwitchBridgeSnapshot.Unavailable))
        runCurrent()
        assertEquals(PcForwardingMessage.Revoked, h.controller.state.value.message)
        assertEquals(PcForwardingMessage.CaptureUnavailable, h.controller.state.value.notice)
        h.controller.cleanup()
    }

    @Test
    fun aBlockedStartIsExplainedInsteadOfAnOldStopMessage() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        assertTrue(h.controller.start())
        h.controller.stop(PcForwardingMessage.HeldToStop)
        assertEquals(PcForwardingMessage.HeldToStop, h.controller.state.value.notice)
        h.bridge.emit(PcSwitchBridgeEvent.Snapshot(PcSwitchBridgeSnapshot(true, listOf(PcExternalSwitch(90, "New switch")))))
        runCurrent()
        assertEquals(PcForwardingMessage.AssignmentRequired, h.controller.state.value.notice)
        val tooMany = PcForwardingState(
            switches = pcSwitches + pcSwitches.first().copy(id = "pc-9"),
            external = h.bridge.value.externalSwitches,
            assignments = assignments + ("pc-9" to 28),
            message = PcForwardingMessage.HeldToStop
        )
        assertTrue(tooMany.tooManyAssignments)
        assertNull(tooMany.notice)
        h.controller.cleanup()
    }

    @Test
    fun aFailedSaveIsShownUnlessNoSwitchesAreAvailable() {
        val unsaved = PcForwardingState(
            switches = pcSwitches,
            external = listOf(PcExternalSwitch(20, "Switch 1")),
            message = PcForwardingMessage.SelectionSaveFailed
        )
        assertEquals(PcForwardingMessage.SelectionSaveFailed, unsaved.notice)
        assertEquals(PcForwardingMessage.CaptureUnavailable, unsaved.copy(external = emptyList()).notice)
    }

    @Test
    fun stopsAskingForSwitchesOnceTheyAreAvailable() = runTest {
        val h = scanningHarness(this)
        val available = h.bridge.value
        h.bridge.value = PcSwitchBridgeSnapshot.Unavailable
        h.controller.loadSwitches(assignments)
        assertFalse(h.controller.start())
        assertEquals(PcForwardingMessage.CaptureUnavailable, h.controller.state.value.notice)
        assertFalse(h.controller.state.value.canRefresh)
        h.bridge.emit(PcSwitchBridgeEvent.Snapshot(available))
        runCurrent()
        assertNull(h.controller.state.value.notice)
        assertTrue(h.controller.state.value.canStart)
        h.controller.cleanup()
    }

    @Test
    fun clearsAnUnavailableAssignmentWithoutAnyExternalSwitches() = runTest {
        val h = scanningHarness(this)
        h.bridge.value = PcSwitchBridgeSnapshot(true, emptyList())
        h.controller.loadSwitches(mapOf("pc-1" to 20))
        val before = h.controller.state.value
        assertTrue(before.assigned.isEmpty())
        assertTrue(before.canAssign("pc-1", null))
        var saved = before.assignments
        h.controller.assign("pc-1", null) { saved = it }
        assertTrue(saved.isEmpty())
        assertTrue(h.controller.state.value.assignments.isEmpty())
    }

    @Test
    fun stopsAScanningSessionOnHoldToStopWithoutSendingASelectingRelease() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        h.bridge.edge(2, 20, down = false, downTimeMs = 0, eventTimeMs = 4_999)
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.controller.state.value.phase)
        h.bridge.edge(3, 20, down = true, downTimeMs = 6_000, eventTimeMs = 6_000)
        runCurrent()
        h.bridge.edge(4, 20, down = false, downTimeMs = 6_000, eventTimeMs = 11_000)
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
        assertEquals(PcForwardingMessage.HeldToStop, h.controller.state.value.message)
        assertEquals(listOf("down", "up", "down"), h.connection.edgeStates())
        val ordered = h.connection.sent.map { it.type }.filter { it == "switch.edge" || it == "switch.session.stop" }
        assertEquals("switch.session.stop", ordered.last())
        assertEquals(1, ordered.count { it == "switch.session.stop" })
        h.controller.cleanup()
    }

    @Test
    fun keepsAScanningSessionAliveAndWithdrawsACancelledPressWithASync() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        assertEquals(mapOf("includeScanning" to true, "includePcSwitches" to true), h.connection.requests.single().payload)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        h.bridge.edge(2, 20, down = false, downTimeMs = 0, eventTimeMs = 20, cancelled = true)
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.controller.state.value.phase)
        assertTrue(h.connection.of("switch.session.stop").isEmpty())
        assertEquals(listOf("down"), h.connection.edgeStates())
        assertEquals(emptyList<Int>(), h.connection.of("switch.sync").last().payload["pressedSwitchIds"])
        assertFalse(h.controller.state.value.mappings.first { it.keyCode == 20 }.pressed)
        h.controller.cleanup()
    }

    @Test
    fun keepsAScanningSessionAliveAndWithdrawsAReplacedPressBeforePressingAgain() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        h.bridge.edge(2, 20, down = true, downTimeMs = 1, eventTimeMs = 20)
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.controller.state.value.phase)
        assertTrue(h.connection.of("switch.session.stop").isEmpty())
        assertEquals(listOf("down", "down"), h.connection.edgeStates())
        val calls = h.connection.sent.filter { it.type == "switch.sync" || it.type == "switch.edge" }
        val withdraw = calls.indexOfFirst {
            it.type == "switch.sync" && it.payload["pressedSwitchIds"] == emptyList<Int>() && (it.payload["sequence"] as Long) > 2
        }
        assertTrue(withdraw > 0)
        assertEquals("switch.edge", calls[withdraw + 1].type)
        assertEquals("down", calls[withdraw + 1].payload["state"])
        h.controller.cleanup()
    }

    @Test
    fun scanningEdgesAlwaysRequestAcknowledgement() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        assertEquals(PcResponseMode.Ack, h.connection.of("switch.edge").single().responseMode)
        h.controller.cleanup()
    }

    @Test
    fun stopsScanningForwardingAfterSixtySecondsWithoutSwitchActivity() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        h.bridge.edge(2, 20, down = false, downTimeMs = 0, eventTimeMs = 20)
        runCurrent()
        advanceTimeBy(PcForwardingController.IDLE_TIMEOUT_MS - 1_000)
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.controller.state.value.phase)
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
        assertEquals(PcForwardingMessage.IdleTimeout, h.controller.state.value.message)
        assertEquals(1, h.connection.of("switch.session.stop").size)
    }

    @Test
    fun syncsHeldSwitchesEverySecondSoThePcSessionDoesNotExpire() = runTest {
        val h = scanningHarness(this)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        advanceTimeBy(PC_SESSION_EXPIRY_MS)
        runCurrent()
        val syncs = h.connection.of("switch.sync")
        assertTrue(syncs.size >= (PC_SESSION_EXPIRY_MS / PcForwardingController.SYNC_INTERVAL_MS).toInt())
        assertEquals(listOf(1), syncs.last().payload["pressedSwitchIds"])
        val sequences = h.connection.sent.mapNotNull { it.payload["sequence"] as? Long }
        assertEquals(sequences.sorted(), sequences)
        assertEquals(sequences.distinct(), sequences)
        h.controller.cleanup()
    }

    @Test
    fun stopsScanningWhenThePcRejectsASyncAfterItsSessionExpired() = runTest {
        val connection = FakeConnection(catalog(scanningProfile))
        val h = scanningHarness(this, connection)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        connection.onSend = { command, _ -> command.type != "switch.sync" }
        advanceTimeBy(PcForwardingController.SYNC_INTERVAL_MS + 1)
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
        assertEquals(PcForwardingMessage.PcScanningStopped, h.controller.state.value.message)
    }

    @Test
    fun preservesQueuedEdgeSemanticsAcrossDelayedAcknowledgementAndStop() = runTest {
        val down = CompletableDeferred<Boolean>()
        val connection = FakeConnection(catalog(scanningProfile))
        connection.onSend = { command, _ -> if (command.type == "switch.edge" && command.payload["state"] == "down") down.await() else true }
        val h = harness(connection = connection)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        h.bridge.edge(2, 20, down = false, downTimeMs = 0, eventTimeMs = 50)
        runCurrent()
        val stopped = async { h.controller.stop() }
        runCurrent()
        down.complete(true)
        stopped.await()
        assertTrue(connection.sent.none { it.type == "switch.edge" && it.payload["state"] == "up" })
        h.controller.cleanup()
    }

    @Test
    fun preservesQueuedEdgeSemanticsAcrossDelayedAcknowledgementAndSync() = runTest {
        val down = CompletableDeferred<Boolean>()
        val connection = FakeConnection(catalog(scanningProfile))
        connection.onSend = { command, _ -> if (command.type == "switch.edge" && command.payload["state"] == "down") down.await() else true }
        val h = harness(connection = connection)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        advanceTimeBy(PcForwardingController.SYNC_INTERVAL_MS + 1)
        h.bridge.edge(2, 20, down = false, downTimeMs = 0, eventTimeMs = 50)
        runCurrent()
        down.complete(true)
        runCurrent()
        val syncs = connection.of("switch.sync")
        assertEquals(listOf(1), syncs[1].payload["pressedSwitchIds"])
        assertEquals(1, connection.sent.count { it.type == "switch.edge" && it.payload["state"] == "up" })
        h.controller.cleanup()
    }

    @Test
    fun mapsEightSwitchesSendsOrderedEdgesAndCleansUp() = runTest {
        val h = harness(noAckCommands = listOf(PcCommandTypes.SWITCH_EDGE))
        h.controller.loadSwitches(assignments)
        assertTrue(h.controller.start())
        assertEquals(8, h.controller.state.value.mappings.size)
        h.bridge.edge(1, 20, down = true, downTimeMs = 10, eventTimeMs = 10)
        h.bridge.edge(2, 20, down = false, downTimeMs = 10, eventTimeMs = 20)
        runCurrent()
        val start = h.connection.of("switch.session.start").single().payload
        assertEquals(scanningProfile.id, start["profileId"])
        assertEquals(1L, start["profileVersion"])
        assertEquals(assignments.keys.toList(), start["switchIds"])
        assertEquals(8, start["switchCount"])
        val firstEdge = h.connection.of("switch.edge").first()
        assertEquals(1, firstEdge.payload["switchId"])
        assertEquals("down", firstEdge.payload["state"])
        assertEquals(2L, firstEdge.payload["sequence"])
        assertEquals(PcResponseMode.Ack, firstEdge.responseMode)
        h.controller.stop()
        assertEquals(listOf(41L to true, 41L to false), h.bridge.active)
    }

    @Test
    fun usesADesktopCompatibleUuidSessionId() = runTest {
        val bridge = FakeBridge()
        val connection = FakeConnection()
        val controller = PcForwardingController(connection, bridge, pointerProfile(GENERIC_COMMANDS), backgroundScope)
        controller.loadSwitches(assignments)
        assertTrue(controller.start())
        val sessionId = connection.of("switch.session.start").single().payload["sessionId"] as String
        assertTrue(Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE).matches(sessionId))
        controller.cleanup()
    }

    @Test
    fun stopsOnMissingEdge() = runTest {
        val h = harness()
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(2, 20, true, 0, 0)
        runCurrent()
        assertEquals(PcForwardingMessage.MissedEdge, h.controller.state.value.message)
        assertEquals(1, h.connection.of("switch.session.stop").size)
    }

    @Test
    fun mapsOnlyAssignedSwitchesInCatalogOrderIncludingKeysBeyondTheFirstEight() = runTest {
        val h = harness()
        h.controller.loadSwitches(mapOf("pc-8" to 20, "pc-3" to 29, "pc-1" to 99, "missing" to 22))
        assertTrue(h.controller.start())
        val start = h.connection.of("switch.session.start").single().payload
        assertEquals(listOf("pc-3", "pc-8"), start["switchIds"])
        assertEquals(2, start["switchCount"])
        h.bridge.edge(1, 21, true, 0, 0)
        h.bridge.edge(2, 20, true, 0, 0)
        runCurrent()
        advanceTimeBy(PcForwardingController.SYNC_INTERVAL_MS + 1)
        assertEquals(2, h.connection.of("switch.edge").single().payload["switchId"])
        assertEquals(listOf(2), h.connection.of("switch.sync").last().payload["pressedSwitchIds"])
        h.controller.cleanup()
    }

    @Test
    fun requiresCaptureAndStopsAfterAFiveSecondHoldRelease() = runTest {
        val h = harness()
        h.controller.loadSwitches(assignments)
        h.bridge.value = PcSwitchBridgeSnapshot(false, emptyList())
        assertFalse(h.controller.start())
        assertEquals(PcForwardingMessage.CaptureUnavailable, h.controller.state.value.message)
        h.bridge.value = PcSwitchBridgeSnapshot(true, listOf(PcExternalSwitch(20, "Switch")))
        assertTrue(h.controller.start())
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        h.bridge.edge(2, 20, down = false, downTimeMs = 0, eventTimeMs = 5_000)
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
        assertEquals(listOf("down"), h.connection.edgeStates())
    }

    @Test
    fun honoursTheConfiguredHoldToStopDuration() = runTest {
        val h = harness(holdToStopMs = 3_000)
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0)
        h.bridge.edge(2, 20, down = false, downTimeMs = 0, eventTimeMs = 3_000)
        runCurrent()
        assertEquals(PcForwardingMessage.HeldToStop, h.controller.state.value.message)
    }

    @Test
    fun stopsSafelyWhenTheConfiguredExternalSwitchSetChanges() = runTest {
        val h = harness()
        h.controller.loadSwitches(assignments)
        h.controller.start()
        val renamed = listOf(PcExternalSwitch(20, "Renamed switch")) + h.bridge.value.externalSwitches.drop(1)
        h.bridge.emit(PcSwitchBridgeEvent.Snapshot(PcSwitchBridgeSnapshot(true, renamed)))
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
        assertEquals(PcForwardingMessage.ConfigurationChanged, h.controller.state.value.message)
    }

    @Test
    fun ignoresAnIdenticalSnapshotWhileForwarding() = runTest {
        val h = harness()
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.emit(PcSwitchBridgeEvent.Snapshot(h.bridge.value))
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.controller.state.value.phase)
        h.controller.cleanup()
    }

    @Test
    fun cannotReactivateAfterCleanupWhileSessionStartIsInFlight() = runTest {
        val pendingStart = CompletableDeferred<Boolean>()
        val connection = FakeConnection()
        connection.onSend = { command, _ -> if (command.type == "switch.session.start") pendingStart.await() else true }
        val h = harness(connection = connection)
        h.controller.loadSwitches(assignments)
        val starting = async { h.controller.start() }
        runCurrent()
        h.controller.cleanup()
        pendingStart.complete(true)
        assertFalse(starting.await())
        assertTrue(h.bridge.active.none { it.second })
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
    }

    @Test
    fun cancelsAnInFlightStartWhenConfiguredSwitchesChange() = runTest {
        val pendingStart = CompletableDeferred<Boolean>()
        val connection = FakeConnection()
        connection.onSend = { command, _ -> if (command.type == "switch.session.start") pendingStart.await() else true }
        val h = harness(connection = connection)
        h.controller.loadSwitches(assignments)
        val starting = async { h.controller.start() }
        runCurrent()
        h.bridge.emit(
            PcSwitchBridgeEvent.Snapshot(
                PcSwitchBridgeSnapshot(true, listOf(PcExternalSwitch(5, "New first switch")) + h.bridge.value.externalSwitches)
            )
        )
        runCurrent()
        pendingStart.complete(true)
        assertFalse(starting.await())
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
        assertTrue(h.bridge.active.none { it.second })
    }

    @Test
    fun reportsWhenTheSwitchesCannotBeClaimedWhileTheSessionStarts() = runTest {
        val bridge = FakeBridge()
        val connection = FakeConnection()
        connection.onSend = { command, _ ->
            if (command.type == "switch.session.start") bridge.acceptActivation = false
            true
        }
        val h = harness(bridge = bridge, connection = connection)
        h.controller.loadSwitches(assignments)
        assertFalse(h.controller.start())
        assertEquals(PcForwardingPhase.Failed, h.controller.state.value.phase)
        assertEquals(PcForwardingMessage.SwitchifyUnavailable, h.controller.state.value.message)
        assertEquals(1, h.connection.of("switch.session.stop").size)
    }

    @Test
    fun aThrowingConnectionNeitherCrashesNorLeavesForwardingStarting() = runTest {
        val connection = FakeConnection()
        val h = harness(connection = connection)
        h.controller.loadSwitches(assignments)
        connection.onSend = { _, _ -> throw IllegalStateException("transport") }
        assertFalse(h.controller.start())
        assertEquals(PcForwardingPhase.Failed, h.controller.state.value.phase)
        assertEquals(PcForwardingMessage.StartFailed, h.controller.state.value.message)
        assertTrue(h.bridge.active.none { it.second })
    }

    @Test
    fun aThrowingStartStepFailsInsteadOfStayingInStarting() = runTest {
        val bridge = object : PcSwitchBridge by FakeBridge() {
            override fun setForwardingActive(generation: Long, active: Boolean): Boolean =
                if (active) throw IllegalStateException("binder") else true
        }
        val connection = FakeConnection()
        val controller = PcForwardingController(connection, bridge, pointerProfile(GENERIC_COMMANDS), backgroundScope)
        controller.loadSwitches(assignments)
        assertFalse(controller.start())
        assertEquals(PcForwardingPhase.Failed, controller.state.value.phase)
        assertEquals(PcForwardingMessage.StartFailed, controller.state.value.message)
        assertEquals(1, connection.of("switch.session.stop").size)
    }

    @Test
    fun aThrowingProfileRequestFallsBackInsteadOfCrashing() = runTest {
        val connection = object : PcForwardingConnection {
            override suspend fun request(command: com.enaboapps.switchify.pc.protocol.PcCommand, responseMode: PcResponseMode) =
                throw IllegalStateException("transport")

            override suspend fun send(command: com.enaboapps.switchify.pc.protocol.PcCommand, responseMode: PcResponseMode) = true
        }
        val controller = PcForwardingController(connection, FakeBridge(), pointerProfile(GENERIC_COMMANDS), backgroundScope)
        controller.loadSwitches(assignments)
        assertEquals(PcForwardingMessage.Unsupported, controller.state.value.message)
    }

    @Test
    fun reportsWhenSwitchifyCannotForward() = runTest {
        val h = harness(bridge = FakeBridge().apply { acceptActivation = false })
        h.controller.loadSwitches(assignments)
        assertFalse(h.controller.start())
        assertEquals(PcForwardingMessage.SwitchifyUnavailable, h.controller.state.value.message)
    }

    @Test
    fun stopsSafelyWhenSwitchifyRevokesForwarding() = runTest {
        val h = harness()
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.emit(PcSwitchBridgeEvent.Revoked(generation = 7))
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.controller.state.value.phase)
        h.bridge.emit(PcSwitchBridgeEvent.Revoked(generation = 41))
        runCurrent()
        assertEquals(PcForwardingPhase.Idle, h.controller.state.value.phase)
        assertEquals(PcForwardingMessage.Revoked, h.controller.state.value.message)
        assertEquals(1, h.connection.of("switch.session.stop").size)
    }

    @Test
    fun ignoresEdgesFromAnotherGenerationAndUnmappedSwitches() = runTest {
        val h = harness()
        h.controller.loadSwitches(assignments)
        h.controller.start()
        h.bridge.edge(1, 20, down = true, downTimeMs = 0, eventTimeMs = 0, generation = 40)
        h.bridge.edge(1, 29, down = true, downTimeMs = 0, eventTimeMs = 0)
        runCurrent()
        assertEquals(PcForwardingPhase.Active, h.controller.state.value.phase)
        assertTrue(h.connection.of("switch.edge").isEmpty())
        h.controller.cleanup()
    }

    @Test
    fun rejectsOldPcsAndEmptyOrInvalidAssignments() = runTest {
        val old = harness(connection = FakeConnection(PcResponse.SwitchProfileCatalog(
            "old", PcSwitchProfileCatalog(1, listOf(scanningProfile))
        )))
        old.controller.loadSwitches(assignments)
        assertEquals(PcForwardingMessage.Unsupported, old.controller.state.value.message)
        assertFalse(old.controller.start())
        val h = harness()
        for (invalid in listOf(emptyMap(), mapOf("pc-9" to 28), assignments + ("pc-2" to 20))) {
            h.controller.loadSwitches(invalid)
            assertFalse(h.controller.start())
        }
        assertTrue(h.connection.sent.isEmpty())
    }

    @Test
    fun startingTwiceDoesNotOpenASecondSession() = runTest {
        val h = harness()
        h.controller.loadSwitches(assignments)
        assertTrue(h.controller.start())
        assertFalse(h.controller.start())
        assertEquals(1, h.connection.of("switch.session.start").size)
        h.controller.cleanup()
    }

    private companion object {
        const val PC_SESSION_EXPIRY_MS = 5_000L
    }
}
