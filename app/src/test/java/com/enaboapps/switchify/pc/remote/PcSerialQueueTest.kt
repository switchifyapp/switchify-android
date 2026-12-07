package com.enaboapps.switchify.pc.remote

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PcSerialQueueTest {
    private val queue = PcSerialQueue()

    @Test
    fun returnsTheBlockResult() = runTest {
        assertEquals(42, queue.enqueue { 42 })
    }

    @Test
    fun laterWorkWaitsForEarlierWorkToFinish() = runTest {
        val gate = CompletableDeferred<Unit>()
        val order = mutableListOf<String>()
        launch { queue.enqueue { order += "first start"; gate.await(); order += "first end" } }
        launch { queue.enqueue { order += "second" } }
        runCurrent()
        assertEquals(listOf("first start"), order)

        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf("first start", "first end", "second"), order)
    }

    @Test
    fun aFailedBlockDoesNotStallTheQueue() = runTest {
        val failed = runCatching { queue.enqueue { throw IllegalStateException("fixture failure") } }
        assertTrue(failed.isFailure)
        assertEquals("after", queue.enqueue { "after" })
    }

    @Test
    fun aCancelledWaiterDoesNotRunAndLetsLaterWorkThroughInOrder() = runTest {
        val gate = CompletableDeferred<Unit>()
        val order = mutableListOf<String>()
        launch { queue.enqueue { gate.await(); order += "first" } }
        val cancelled = launch { queue.enqueue { order += "cancelled" } }
        val last = async { queue.enqueue { order += "last" } }
        runCurrent()

        cancelled.cancel()
        runCurrent()
        assertFalse(last.isCompleted)

        gate.complete(Unit)
        last.await()
        assertEquals(listOf("first", "last"), order)
    }

    @Test
    fun idleWaitsForQueuedWork() = runTest {
        val gate = CompletableDeferred<Unit>()
        launch { queue.enqueue { gate.await() } }
        runCurrent()
        val idle = async { queue.idle() }
        runCurrent()
        assertFalse(idle.isCompleted)

        gate.complete(Unit)
        runCurrent()
        assertTrue(idle.isCompleted)
    }

    @Test
    fun idleReturnsAtOnceWhenNothingWasQueued() = runTest {
        queue.idle()
    }
}
