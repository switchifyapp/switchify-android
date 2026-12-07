package com.enaboapps.switchify.service.trial

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.enaboapps.switchify.BuildConfig
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.iap.IAPHandler
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.window.MessageSeverity
import com.enaboapps.switchify.service.window.ServiceMessageHUD
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import com.enaboapps.switchify.utils.Resources
import java.util.Locale

/**
 * Manages the trial period for non-pro users of the accessibility service.
 * Pro users have unlimited access. Non-pro users get fresh trials with unlimited restarts.
 * Trials are only started when the device is unlocked to prevent unauthorized access.
 *
 * Trial Duration:
 * - Release builds: 1-hour trials
 * - Debug builds: 30-second trials for testing
 */
class ServiceTrialManager(
    private val context: Context,
    private val onTrialExpired: () -> Unit,
    private val deviceLockCheck: () -> Boolean
) {
    private val preferenceManager = PreferenceManager(context)

    companion object {
        private const val TAG = "ServiceTrialManager"
        private const val TRIAL_DURATION_MS = 3600000L // 1 hour in milliseconds
        private const val WARNING_TIME_MS =
            3000000L // 50 minutes into trial (10 minutes before expiry)

        // Debug mode for testing - reduces trial to 30 seconds
        private const val DEBUG_TRIAL_DURATION_MS = 30000L // 30 seconds
        private const val DEBUG_WARNING_TIME_MS = 20000L // 10 seconds before expiry

    }

    private var trialStartTime: Long = 0
    private var isTrialActive: Boolean = false
    private var warningHandler: Handler? = null
    private var expiryHandler: Handler? = null

    /**
     * Gets whether trials are disabled for debugging
     */
    fun isTrialDisabled(): Boolean {
        return preferenceManager.getBooleanValue(
            PreferenceManager.PREFERENCE_KEY_DEBUG_TRIAL_DISABLED,
            false
        )
    }

    /**
     * Sets whether trials are disabled for debugging
     */
    fun setTrialDisabled(disabled: Boolean) {
        preferenceManager.setBooleanValue(
            PreferenceManager.PREFERENCE_KEY_DEBUG_TRIAL_DISABLED,
            disabled
        )
    }

    /**
     * Starts the trial period for this service session.
     * Only applies to non-pro users. Pro users have unlimited access.
     * New trials are prevented when the device is locked for security, but existing trials continue.
     * Called when the accessibility service connects.
     */
    fun startTrial() {
        // Check if trials are disabled for debugging (only in debug builds)
        if (BuildConfig.DEBUG && isTrialDisabled()) {
            Log.d(TAG, "Trials disabled for debugging - unlimited access")
            Logger.log(
                LogEvent.TrialBlocked,
                data = mapOf(
                    "result" to "skipped",
                    "reason" to "debug_trial_disabled"
                )
            )
            ServiceMessageHUD.instance.showMessage(
                R.string.debug_trial_disabled_message,
                ServiceMessageHUD.MessageType.DISAPPEARING,
                severity = MessageSeverity.Info
            )
            return
        }

        // Check if user has pro - if so, no trial needed
        if (IAPHandler.isPro()) {
            Log.d(TAG, "User has pro - no trial restrictions")
            Logger.log(
                LogEvent.TrialBlocked,
                data = mapOf(
                    "result" to "skipped",
                    "reason" to "pro_user"
                )
            )
            return
        }

        // Check if device is locked - prevent NEW trial activation for security
        if (!deviceLockCheck()) {
            Log.d(TAG, "Device is locked - preventing NEW trial activation")
            Logger.log(
                LogEvent.TrialBlocked,
                data = mapOf(
                    "result" to "blocked",
                    "reason" to "device_locked"
                )
            )
            ServiceMessageHUD.instance.showMessage(
                R.string.trial_blocked_device_locked_message,
                ServiceMessageHUD.MessageType.PERMANENT,
                severity = MessageSeverity.Warning
            )
            return
        }

        if (isTrialActive) {
            Log.w(TAG, "Trial already active")
            Logger.log(
                LogEvent.TrialBlocked,
                data = mapOf(
                    "result" to "skipped",
                    "reason" to "already_active"
                )
            )
            return
        }

        Log.d(TAG, "Device is unlocked - proceeding with trial activation")

        trialStartTime = SystemClock.elapsedRealtime()
        isTrialActive = true

        val durationText = if (BuildConfig.DEBUG) "30-second debug" else "1-hour"
        Log.d(TAG, "Starting $durationText service trial for non-pro user")
        Logger.log(
            LogEvent.TrialStarted,
            data = mapOf(
                "result" to "success",
                "reason" to "eligible_non_pro_user",
                "duration_ms" to if (BuildConfig.DEBUG) DEBUG_TRIAL_DURATION_MS else TRIAL_DURATION_MS
            )
        )

        scheduleWarning()
        scheduleExpiry()

        val messageRes =
            if (BuildConfig.DEBUG) R.string.debug_trial_started_message else R.string.trial_started_message
        ServiceMessageHUD.instance.showMessage(
            messageRes,
            ServiceMessageHUD.MessageType.DISAPPEARING,
            severity = MessageSeverity.Success
        )
    }

    /**
     * Stops the trial and cleans up timers.
     * Called from the service teardown, which runs on both unbind and destroy.
     */
    fun stopTrial() {
        cancelTimers()
        if (!isTrialActive) return
        isTrialActive = false
        Log.d(TAG, "Trial stopped")
        Logger.log(
            LogEvent.TrialStopped,
            data = mapOf(
                "result" to "success"
            )
        )
    }

    /**
     * Gets the remaining trial time in milliseconds.
     * @return Remaining time in ms, or 0 if trial expired or not active
     */
    fun getRemainingTime(): Long {
        if (!isTrialActive) return 0

        val elapsed = SystemClock.elapsedRealtime() - trialStartTime
        val duration = if (BuildConfig.DEBUG) DEBUG_TRIAL_DURATION_MS else TRIAL_DURATION_MS
        val remaining = duration - elapsed
        return maxOf(0, remaining)
    }

    /**
     * Ends an active trial without restrictions once pro entitlement is confirmed,
     * for example when RevenueCat delivers CustomerInfo after the trial already started.
     */
    fun stopTrialForPro(): Boolean {
        if (!isTrialActive) return false
        isTrialActive = false
        cancelTimers()
        Log.d(TAG, "Trial stopped - pro entitlement confirmed")
        Logger.log(
            LogEvent.TrialStopped,
            data = mapOf(
                "result" to "success",
                "reason" to "pro_confirmed"
            )
        )
        return true
    }

    /**
     * Gets the remaining trial time formatted as a string.
     * @return Formatted time string (e.g., "45:30")
     */
    fun getRemainingTimeFormatted(): String {
        val remainingMs = getRemainingTime()
        val totalMinutes = (remainingMs / 60000).toInt()
        val minutes = totalMinutes % 60
        val hours = totalMinutes / 60

        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d", hours, minutes)
        } else {
            Resources.getString(R.string.trial_remaining_minutes, minutes)
        }
    }

    /**
     * Checks if the trial is currently active.
     * Pro users and disabled trials are never in trial mode.
     * @return true if trial is active for non-pro user, false otherwise
     */
    fun isTrialActive(): Boolean {
        // Disabled trials don't have restrictions
        if (isTrialDisabled()) {
            return false
        }
        // Pro users don't have trial restrictions
        if (IAPHandler.isPro()) {
            return false
        }
        return isTrialActive && getRemainingTime() > 0
    }

    /**
     * Checks if trial is in warning period (< 10 minutes remaining).
     * Used by trial overlay to change visual state.
     * @return true if < 10 minutes remaining (or < 10 seconds in debug mode)
     */
    fun isInWarningPeriod(): Boolean {
        if (!isTrialActive()) return false
        val remaining = getRemainingTime()
        val warningThreshold = if (BuildConfig.DEBUG) 10000L else 600000L // 10s debug, 10min release
        return remaining in 1..warningThreshold
    }

    /**
     * Schedules the warning before trial expiry.
     */
    private fun scheduleWarning() {
        warningHandler = Handler(Looper.getMainLooper())
        val warningTime = if (BuildConfig.DEBUG) DEBUG_WARNING_TIME_MS else WARNING_TIME_MS
        warningHandler?.postDelayed({
            if (isTrialActive && IAPHandler.isPro()) {
                stopTrialForPro()
                return@postDelayed
            }
            if (isTrialActive) {
                ServiceMessageHUD.instance.showMessage(
                    R.string.trial_warning_message,
                    ServiceMessageHUD.MessageType.PERMANENT,
                    severity = MessageSeverity.Warning
                )
                val timeText = if (BuildConfig.DEBUG) "10 seconds" else "10 minutes"
                Log.d(TAG, "Trial warning shown - $timeText remaining")
                Logger.log(
                    LogEvent.TrialWarningShown,
                    data = mapOf(
                        "result" to "success",
                        "reason" to "time_threshold_reached",
                        "remaining_label" to timeText
                    )
                )
            }
        }, warningTime)
    }

    /**
     * Schedules the trial expiry.
     */
    private fun scheduleExpiry() {
        expiryHandler = Handler(Looper.getMainLooper())
        val duration = if (BuildConfig.DEBUG) DEBUG_TRIAL_DURATION_MS else TRIAL_DURATION_MS
        expiryHandler?.postDelayed({
            if (isTrialActive && IAPHandler.isPro()) {
                stopTrialForPro()
                return@postDelayed
            }
            if (isTrialActive) {
                Log.d(TAG, "Trial expired - shutting down service")
                Logger.log(
                    LogEvent.TrialExpired,
                    data = mapOf(
                        "result" to "success",
                        "reason" to "duration_elapsed",
                        "duration_ms" to duration
                    )
                )
                ServiceMessageHUD.instance.showMessage(
                    R.string.trial_expired_message,
                    ServiceMessageHUD.MessageType.PERMANENT,
                    severity = MessageSeverity.Warning
                )
                isTrialActive = false
                onTrialExpired()
            }
        }, duration)
    }

    /**
     * Cancels all scheduled timers.
     */
    private fun cancelTimers() {
        warningHandler?.removeCallbacksAndMessages(null)
        expiryHandler?.removeCallbacksAndMessages(null)
        warningHandler = null
        expiryHandler = null
    }
}
