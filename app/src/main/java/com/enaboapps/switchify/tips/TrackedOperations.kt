package com.enaboapps.switchify.tips

import java.util.concurrent.TimeoutException

class TrackedOperations<T : Any>(
    private val await: (T, Long) -> Unit,
    private val onLateCompletion: (T, () -> Unit) -> Unit
) {
    private val tracked = mutableMapOf<String, T>()
    private val watched = mutableSetOf<T>()

    fun run(name: String, timeoutSeconds: Long, lateCompletion: () -> Unit, start: () -> T) {
        val operation = tracked[name] ?: start().also { tracked[name] = it }
        try {
            await(operation, timeoutSeconds)
        } catch (e: TimeoutException) {
            if (watched.add(operation)) onLateCompletion(operation, lateCompletion)
            throw TipOperationPendingException(name)
        } catch (e: Exception) {
            release(name, operation)
            throw e
        }
        release(name, operation)
    }

    fun settle(name: String, timeoutSeconds: Long, lateCompletion: () -> Unit) {
        val operation = tracked[name] ?: return
        try {
            run(name, timeoutSeconds, lateCompletion) { operation }
        } catch (e: TipOperationPendingException) {
            throw e
        } catch (_: Exception) {
            // A failed operation has already been released by run, so there is nothing left to settle.
        }
    }

    fun forget(name: String) {
        tracked.remove(name)?.let { watched.remove(it) }
    }

    private fun release(name: String, operation: T) {
        tracked.remove(name, operation)
        watched.remove(operation)
    }
}
