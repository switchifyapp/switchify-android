package com.enaboapps.switchify.service.core

import android.util.Log
import com.enaboapps.switchify.service.techniques.AccessTechnique
import com.enaboapps.switchify.switches.SwitchActionType
import com.enaboapps.switchify.switches.profiles.SwitchProfileActivationFailure
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Unified communication bridge between the main app and accessibility service.
 * Replaces SwitchEventBus and provides bidirectional communication.
 *
 * This handles:
 * - App UI requesting service actions (commands)
 * - Service notifying app of state changes (events)
 * - Switch event updates (replaces SwitchEventBus)
 * - Settings change notifications
 */
object ServiceBridge {
    private const val TAG = "ServiceBridge"

    private val _serviceCommands = MutableSharedFlow<ServiceCommand>(
        replay = 0,
        extraBufferCapacity = 10
    )

    private val _serviceEvents = MutableSharedFlow<ServiceEvent>(
        replay = 1,
        extraBufferCapacity = 10
    )

    /**
     * Flow that emits service commands for the accessibility service to handle.
     */
    val serviceCommands: SharedFlow<ServiceCommand> = _serviceCommands.asSharedFlow()

    /**
     * Flow that emits service events for the app UI to handle.
     * Replaces SwitchEventBus.switchEventsUpdated and adds more event types.
     */
    val serviceEvents: SharedFlow<ServiceEvent> = _serviceEvents.asSharedFlow()

    /**
     * Send a command to the accessibility service.
     * Used by UI components to trigger service actions.
     */
    fun sendCommand(command: ServiceCommand) {
        val ok = _serviceCommands.tryEmit(command)
        if (!ok) {
            Log.w(TAG, "Dropped command: ${command::class.simpleName}")
            Logger.log(
                LogEvent.ServiceBridgeCommandDropped,
                data = mapOf(
                    "result" to "dropped",
                    "reason" to "shared_flow_buffer_full",
                    "command" to (command::class.simpleName ?: "unknown"),
                    "extra_buffer_capacity" to 10
                )
            )
        }
    }

    /**
     * Emit a service event.
     * Used by the accessibility service to notify the app of changes.
     */
    fun emitEvent(event: ServiceEvent) {
        val ok = _serviceEvents.tryEmit(event)
        if (!ok) {
            Log.w(TAG, "Dropped event: ${event::class.simpleName}")
            Logger.log(
                LogEvent.ServiceBridgeEventDropped,
                data = mapOf(
                    "result" to "dropped",
                    "reason" to "shared_flow_buffer_full",
                    "event" to (event::class.simpleName ?: "unknown"),
                    "extra_buffer_capacity" to 10
                )
            )
        }
    }

    /**
     * Commands that can be sent from app to service.
     */
    sealed class ServiceCommand {
        /**
         * Request service to reload all settings from preferences.
         */
        object ReloadSettings : ServiceCommand()

        /**
         * Request service to clear internal caches.
         */
        object ClearCache : ServiceCommand()

        /**
         * Request service to update switch configuration.
         */
        object UpdateSwitches : ServiceCommand()

        /**
         * Request service to handle access technique change and re-evaluate camera state.
         * @param technique The new access technique
         */
        data class AccessTechniqueChanged(val technique: AccessTechnique.Technique) : ServiceCommand()

        data class BeginSwitchProfileActivation(val profileId: String) : ServiceCommand()

        data object CancelSwitchProfileActivation : ServiceCommand()

        /**
         * Request service to validate and update configuration.
         * @param key The preference key that changed
         * @param value The new value (for validation purposes)
         */
        data class UpdateConfiguration(val key: String, val value: Any?) : ServiceCommand()

        data class PerformSwitchActionForTesting(
            val actionId: Int,
            val source: String = "adb"
        ) : ServiceCommand()

        data class PerformSwitchEdgeForTesting(val keyCode: Int, val pressed: Boolean) : ServiceCommand()
    }

    /**
     * Events that can be emitted from service to app.
     */
    sealed class ServiceEvent {
        /**
         * Service has updated technique compatibility.
         * @param newTechnique The technique that was set after enforcement
         */
        data class TechniqueEnforced(val newTechnique: AccessTechnique.Technique) : ServiceEvent()

        /**
         * Service configuration has been updated.
         */
        object ConfigurationUpdated : ServiceEvent()

        /**
         * Switch events have been updated.
         * Replaces SwitchEventBus.switchEventsUpdated.
         */
        object SwitchEventsUpdated : ServiceEvent()

        object SwitchProfilesUpdated : ServiceEvent()

        data class SwitchProfileVerificationStarted(
            val profileId: String,
            val profileName: String,
            val expiresAtMillis: Long,
            val usesConfirmationMenu: Boolean
        ) : ServiceEvent()

        data class SwitchProfileActivationFailed(
            val profileId: String,
            val reason: SwitchProfileActivationFailure,
            val missingActions: Set<SwitchActionType> = emptySet(),
            val unsupportedActions: Set<SwitchActionType> = emptySet()
        ) : ServiceEvent()

        data class SwitchProfileActivated(
            val profileId: String,
            val profileName: String
        ) : ServiceEvent()

        data object SwitchProfileActivationCancelled : ServiceEvent()

        /**
         * Service is ready and fully initialized.
         */
        object ServiceReady : ServiceEvent()

        /**
         * Service encountered an error.
         * @param error Brief error description for logging/debugging
         */
        data class ServiceError(val error: String) : ServiceEvent()
    }
}
