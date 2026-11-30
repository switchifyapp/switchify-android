package com.enaboapps.switchify.service.camera

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Standardized lifecycle interface for all camera-related components.
 * Provides consistent initialization, cleanup, and state management patterns.
 */
interface CameraLifecycle {

    /**
     * Current lifecycle state of the component.
     */
    enum class State {
        UNINITIALIZED,
        INITIALIZING,
        READY,
        ERROR,
        CLEANING_UP,
        DESTROYED
    }

    /**
     * Observable state flow for the current lifecycle state.
     */
    val lifecycleState: StateFlow<State>

    /**
     * Initialize the component asynchronously.
     * Should be idempotent - safe to call multiple times.
     *
     * @return true if initialization started successfully, false if already initialized or failed
     */
    suspend fun initialize(): Boolean

    /**
     * Clean up all resources asynchronously.
     * Should be idempotent - safe to call multiple times.
     * Should handle partial initialization cleanup gracefully.
     *
     * @return true if cleanup completed successfully
     */
    suspend fun cleanup(): Boolean

    /**
     * Check if the component is currently ready for use.
     */
    fun isReady(): Boolean = lifecycleState.value == State.READY

    /**
     * Check if the component has been destroyed.
     */
    fun isDestroyed(): Boolean = lifecycleState.value == State.DESTROYED

    companion object {
        /**
         * Settles a cleanup call that has nothing to do.
         *
         * @return the result cleanup should return straight away, or null when it should proceed
         */
        fun skipCleanup(state: MutableStateFlow<State>, tag: String): Boolean? {
            return when (state.value) {
                State.DESTROYED -> {
                    Log.d(tag, "Already cleaned up")
                    true
                }

                State.CLEANING_UP -> {
                    Log.d(tag, "Cleanup already in progress")
                    false
                }

                State.UNINITIALIZED -> {
                    Log.d(tag, "Nothing to clean up")
                    state.value = State.DESTROYED
                    true
                }

                else -> null
            }
        }
    }
}
