package com.enaboapps.switchify.screens.pc.remote

import com.enaboapps.switchify.pc.connection.PcConnectionState
import com.enaboapps.switchify.pc.connection.PcProfileStatus
import com.enaboapps.switchify.pc.protocol.PcCommands
import com.enaboapps.switchify.pc.protocol.PcModifierKey
import com.enaboapps.switchify.pc.protocol.PcPlatform
import com.enaboapps.switchify.pc.remote.PcRemoteSurface
import com.enaboapps.switchify.pc.remote.PcRepeatKind
import com.enaboapps.switchify.pc.remote.PcTypingMode
import com.enaboapps.switchify.pc.remote.remoteProfile
import com.enaboapps.switchify.pc.storage.PcSavedPc
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PcRemoteViewModelTest {
    private suspend fun TestScope.holdEverything(viewModel: PcRemoteViewModel) {
        val session = viewModel.holder.value!!.session
        session.toggleDrag()
        session.toggleModifier(PcModifierKey.Shift)
        session.streamChunk("hello")
        session.mouse(PcCommands.move(10.0, 0.0), repeatable = true)
        advanceUntilIdle()
    }

    @Test
    fun failedRetryIsContainedSoALaterRetryStillRuns() = remoteViewModelTest { connection, viewModel, _ ->
        connection.failure = IllegalStateException("fixture connect failed")
        viewModel.retry()
        advanceUntilIdle()

        connection.failure = null
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(2, connection.connectCalls)
    }

    @Test
    fun failedSwitchToIsContainedSoALaterSwitchStillRuns() = remoteViewModelTest { connection, viewModel, _ ->
        val saved = PcSavedPc("desktop-2", "Laptop", PcPlatform.Windows, "ble-2", 0L)
        connection.failure = IllegalStateException("fixture switch failed")
        viewModel.switchTo(saved)
        advanceUntilIdle()

        connection.failure = null
        viewModel.switchTo(saved)
        advanceUntilIdle()

        assertEquals(2, connection.switchCalls)
    }

    @Test
    fun hidingReleasesHeldInputWithoutTouchingTheConnection() = remoteViewModelTest { connection, viewModel, switchStop ->
        holdEverything(viewModel)
        assertNotNull(switchStop.armed)
        connection.sender.calls.clear()

        viewModel.onHidden(changingConfigurations = false)
        advanceUntilIdle()

        assertEquals(
            listOf("mouse.repeat.stop", "mouse.dragEnd", "keyboard.modifierUp", "keyboard.textStream.close"),
            connection.sender.types
        )
        val state = viewModel.holder.value!!.session.snapshot()
        assertNull(state.repeat)
        assertFalse(state.dragging)
        assertEquals(emptyList<String>(), state.modifiers)
        assertFalse(state.streamOpen)
        assertNull(switchStop.armed)
        assertEquals(0, connection.connectCalls)
        assertNotNull(viewModel.holder.value)
    }

    @Test
    fun configurationChangeKeepsHeldInput() = remoteViewModelTest { connection, viewModel, _ ->
        holdEverything(viewModel)
        connection.sender.calls.clear()

        viewModel.onHidden(changingConfigurations = true)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), connection.sender.types)
        assertEquals(PcRepeatKind.MOVE, viewModel.holder.value!!.session.snapshot().repeat)
    }

    @Test
    fun sessionUsableAgainAfterBecomingVisible() = remoteViewModelTest { connection, viewModel, _ ->
        viewModel.onHidden(changingConfigurations = false)
        advanceUntilIdle()
        viewModel.onVisible()
        advanceUntilIdle()
        viewModel.holder.value!!.session.toggleDrag()
        assertEquals("mouse.dragStart", connection.sender.types.last())
        assertEquals(0, connection.connectCalls)
    }

    @Test
    fun disconnectRetiresSessionAndReleasesInput() = remoteViewModelTest { connection, viewModel, switchStop ->
        holdEverything(viewModel)
        connection.sender.calls.clear()
        connection.state.value = PcConnectionState.Idle(emptyList())
        advanceUntilIdle()
        assertNull(viewModel.holder.value)
        assertEquals("mouse.repeat.stop", connection.sender.types.first())
        assertNull(switchStop.armed)
        assertEquals(0, connection.cleanups.size)
    }

    @Test
    fun theDraftSurfaceAndEditModeSurviveABackgroundDisconnect() = remoteViewModelTest { connection, viewModel, _ ->
        viewModel.selectSurface(PcRemoteSurface.Typing)
        viewModel.selectTypingMode(PcTypingMode.Draft)
        viewModel.setDraft("unsent words")
        viewModel.toggleLayoutEditing()
        advanceUntilIdle()

        connection.state.value = PcConnectionState.Idle(emptyList())
        advanceUntilIdle()
        connection.state.value = PcConnectionState.Connected(officeDesktop, remoteProfile(), PcProfileStatus.Ready)
        advanceUntilIdle()

        assertEquals("unsent words", viewModel.preferences.draft.value)
        assertEquals(PcRemoteSurface.Typing, viewModel.preferences.surface.value)
        assertEquals(PcTypingMode.Draft, viewModel.preferences.typingMode.value)
        assertTrue(viewModel.editingLayout.value)
        assertNotNull(viewModel.holder.value)
    }

    @Test
    fun switchingToForwardingReleasesHeldInputAndLeavesEditMode() = remoteViewModelTest { connection, viewModel, switchStop ->
        viewModel.toggleLayoutEditing()
        holdEverything(viewModel)
        connection.sender.calls.clear()

        viewModel.selectSurface(PcRemoteSurface.Forwarding)
        advanceUntilIdle()

        assertEquals(
            listOf("mouse.repeat.stop", "mouse.dragEnd", "keyboard.modifierUp", "keyboard.textStream.close"),
            connection.sender.types
        )
        assertNull(switchStop.armed)
        assertFalse(viewModel.editingLayout.value)
        assertEquals(PcRemoteSurface.Forwarding, viewModel.preferences.surface.value)
    }

    @Test
    fun switchingBetweenLayoutSurfacesKeepsHeldInput() = remoteViewModelTest { connection, viewModel, _ ->
        viewModel.toggleLayoutEditing()
        holdEverything(viewModel)
        connection.sender.calls.clear()

        viewModel.selectSurface(PcRemoteSurface.Window)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), connection.sender.types)
        assertTrue(viewModel.editingLayout.value)
    }
}
