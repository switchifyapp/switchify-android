package com.enaboapps.switchify.screens.pc.remote

import com.enaboapps.switchify.pc.connection.PcConnectionState
import com.enaboapps.switchify.pc.connection.PcProfileStatus
import com.enaboapps.switchify.pc.connection.PcSendOutcome
import com.enaboapps.switchify.pc.protocol.PcCommand
import com.enaboapps.switchify.pc.protocol.PcPlatform
import com.enaboapps.switchify.pc.protocol.PcResponseMode
import com.enaboapps.switchify.pc.remote.FakeRemoteSender
import com.enaboapps.switchify.pc.remote.FakeSwitchStop
import com.enaboapps.switchify.pc.remote.InMemoryPcRemotePreferences
import com.enaboapps.switchify.pc.remote.PcRemoteConnection
import com.enaboapps.switchify.pc.remote.PcRemotePreferences
import com.enaboapps.switchify.pc.remote.layouts.InMemoryPcLayoutStore
import com.enaboapps.switchify.pc.remote.layouts.PcLayoutStore
import com.enaboapps.switchify.pc.remote.remoteProfile
import com.enaboapps.switchify.pc.storage.PcSavedPc
import com.enaboapps.switchify.pc.transport.PcDiscoveredDesktop
import com.enaboapps.switchify.pc.transport.PcUnsubscribe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

internal val officeDesktop = PcDiscoveredDesktop("desktop-1", "Office", PcPlatform.Windows, null, "ble-1", -40)

internal class FakeRemoteConnection : PcRemoteConnection {
    val sender = FakeRemoteSender()
    val cleanups = mutableListOf<suspend () -> Unit>()
    var connectCalls = 0
    var switchCalls = 0
    var failure: Exception? = null

    override val state = MutableStateFlow<PcConnectionState>(PcConnectionState.Idle(emptyList()))

    override suspend fun send(command: PcCommand, responseMode: PcResponseMode) =
        sender.send(command, responseMode) == PcSendOutcome.Accepted

    override suspend fun sendWithOutcome(command: PcCommand, responseMode: PcResponseMode) = sender.send(command, responseMode)

    override fun registerCleanup(cleanup: suspend () -> Unit): PcUnsubscribe {
        cleanups += cleanup
        return PcUnsubscribe { cleanups -= cleanup }
    }

    override suspend fun connectPreferred() {
        connectCalls += 1
        failure?.let { throw it }
    }

    override suspend fun listSaved(): List<PcSavedPc> = emptyList()

    override suspend fun switchSaved(pc: PcSavedPc) {
        switchCalls += 1
        failure?.let { throw it }
    }
}

/**
 * Runs [block] against a remote view model whose connection is already connected to [officeDesktop].
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun remoteViewModelTest(
    preferences: PcRemotePreferences = InMemoryPcRemotePreferences(),
    store: PcLayoutStore = InMemoryPcLayoutStore(),
    block: suspend TestScope.(FakeRemoteConnection, PcRemoteViewModel, FakeSwitchStop) -> Unit
) = runTest {
    val dispatcher = StandardTestDispatcher(testScheduler)
    Dispatchers.setMain(dispatcher)
    val sessionScope = CoroutineScope(SupervisorJob() + dispatcher)
    val connection = FakeRemoteConnection()
    val switchStop = FakeSwitchStop()
    val viewModel = PcRemoteViewModel(connection, preferences, store, switchStop, sessionScope)
    try {
        connection.state.value = PcConnectionState.Connected(officeDesktop, remoteProfile(), PcProfileStatus.Ready)
        advanceUntilIdle()
        block(connection, viewModel, switchStop)
    } finally {
        sessionScope.cancel()
        Dispatchers.resetMain()
    }
}
