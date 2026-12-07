package com.enaboapps.switchify.utils

/** Severity of a telemetry event. [wireValue] is sent to Timberlogs and must not change. */
enum class LogLevel(val wireValue: String) {
    INFO("info"),
    WARN("warn"),
    ERROR("error")
}

/** Telemetry dataset an event belongs to. [wireValue] is sent to Timberlogs and Sentry and must not change. */
enum class LogDataset(val wireValue: String) {
    APP("app"),
    SERVICE("service"),
    ONBOARDING("onboarding"),
    INPUT("input"),
    CAMERA("camera"),
    UI("ui"),
    STATS("stats"),
    IAP("iap"),
    AUTH("auth"),
    FEEDBACK("feedback"),
    AI("ai"),
    PC("pc")
}


sealed class LogEvent(
    val eventName: String,
    val level: LogLevel = LogLevel.INFO,
    val dataset: LogDataset = LogDataset.APP,
    val tags: List<String> = emptyList()
) {
    object AppLaunched : LogEvent("app_launched", dataset = LogDataset.APP, tags = listOf("lifecycle"))

    object ServiceConnected : LogEvent("service_connected", dataset = LogDataset.SERVICE, tags = listOf("lifecycle"))
    object ServiceInterrupted : LogEvent("service_interrupted", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("lifecycle"))
    object ServiceUnbound : LogEvent("service_unbound", dataset = LogDataset.SERVICE, tags = listOf("lifecycle"))
    object ServiceDestroyed : LogEvent("service_destroyed", dataset = LogDataset.SERVICE, tags = listOf("lifecycle"))

    object TrialStarted : LogEvent("trial_started", dataset = LogDataset.SERVICE, tags = listOf("trial"))
    object TrialWarningShown : LogEvent("trial_warning_shown", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("trial"))
    object TrialExpired : LogEvent("trial_expired", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("trial"))
    object TrialStopped : LogEvent("trial_stopped", dataset = LogDataset.SERVICE, tags = listOf("trial"))
    object TrialBlocked : LogEvent("trial_blocked", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("trial"))

    object OnboardingUserTypeEndUser : LogEvent("onboarding_user_type_end_user", dataset = LogDataset.ONBOARDING)
    object OnboardingUserTypeSpecialist : LogEvent("onboarding_user_type_specialist", dataset = LogDataset.ONBOARDING)
    object OnboardingUserTypeCarerFamily : LogEvent("onboarding_user_type_carer_family", dataset = LogDataset.ONBOARDING)
    object OnboardingUserTypeOther : LogEvent("onboarding_user_type_other", dataset = LogDataset.ONBOARDING)
    object OnboardingCompleted : LogEvent("onboarding_completed", dataset = LogDataset.ONBOARDING)

    object SwitchAdded : LogEvent("switch_added", dataset = LogDataset.INPUT, tags = listOf("switches"))
    object SwitchUpdated : LogEvent("switch_updated", dataset = LogDataset.INPUT, tags = listOf("switches"))
    object SwitchRemoved : LogEvent("switch_removed", dataset = LogDataset.INPUT, tags = listOf("switches"))

    object RadarTrialExpired : LogEvent("radar_trial_expired", dataset = LogDataset.SERVICE)

    object AccessibilitySettingsOpened : LogEvent("accessibility_settings_opened", dataset = LogDataset.UI, tags = listOf("settings"))

    object ProCheckResult : LogEvent("pro_check_result", dataset = LogDataset.IAP, tags = listOf("entitlement"))

    object ReviewRequested : LogEvent("review_requested", dataset = LogDataset.UI, tags = listOf("review"))
    object ReviewLaunched : LogEvent("review_launched", dataset = LogDataset.UI, tags = listOf("review"))
    object ReviewCompleted : LogEvent("review_completed", dataset = LogDataset.UI, tags = listOf("review"))

    object StatsScreenOpened : LogEvent("stats_screen_opened", dataset = LogDataset.STATS, tags = listOf("ui"))
    object StatsTimeRangeChanged : LogEvent("stats_time_range_changed", dataset = LogDataset.STATS, tags = listOf("ui"))
    object Milestone100SwitchPresses : LogEvent("milestone_100_switch_presses", dataset = LogDataset.STATS, tags = listOf("milestone"))
    object Milestone1000SwitchPresses : LogEvent("milestone_1000_switch_presses", dataset = LogDataset.STATS, tags = listOf("milestone"))
    object StatsFlushFailed : LogEvent("stats_flush_failed", level = LogLevel.ERROR, dataset = LogDataset.STATS, tags = listOf("flush", "failure"))

    object ServiceCommandHandled : LogEvent("service_command_handled", dataset = LogDataset.SERVICE, tags = listOf("command"))
    object ServiceCommandFailed : LogEvent("service_command_failed", level = LogLevel.ERROR, dataset = LogDataset.SERVICE, tags = listOf("command", "failure"))
    object PcConnectionUnexpectedError : LogEvent("pc_connection_unexpected_error", level = LogLevel.ERROR, dataset = LogDataset.PC, tags = listOf("connection", "failure"))
    object PcStorageCorrupt : LogEvent("pc_storage_corrupt", level = LogLevel.WARN, dataset = LogDataset.PC, tags = listOf("storage", "failure"))
    object PcLayoutsLoadFailed : LogEvent("pc_layouts_load_failed", level = LogLevel.ERROR, dataset = LogDataset.PC, tags = listOf("layouts", "failure"))

    object GestureDispatchStarted : LogEvent("gesture_dispatch_started", dataset = LogDataset.INPUT, tags = listOf("gesture", "dispatch"))
    object GestureDispatchCompleted : LogEvent("gesture_dispatch_completed", dataset = LogDataset.INPUT, tags = listOf("gesture", "dispatch"))
    object GestureDispatchCancelled : LogEvent("gesture_dispatch_cancelled", level = LogLevel.WARN, dataset = LogDataset.INPUT, tags = listOf("gesture", "dispatch"))
    object GestureListenerNotifyFailed : LogEvent("gesture_listener_notify_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("gesture", "listener", "failure"))
    object GestureDispatchFailed : LogEvent("gesture_dispatch_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("gesture", "dispatch", "failure"))

    object CameraStateEvaluated : LogEvent("camera_state_evaluated", dataset = LogDataset.CAMERA, tags = listOf("lifecycle"))
    object CameraStartAttempt : LogEvent("camera_start_attempt", dataset = LogDataset.CAMERA, tags = listOf("lifecycle"))
    object CameraStartFailed : LogEvent("camera_start_failed", level = LogLevel.ERROR, dataset = LogDataset.CAMERA, tags = listOf("lifecycle", "failure"))
    object CameraStop : LogEvent("camera_stop", dataset = LogDataset.CAMERA, tags = listOf("lifecycle"))
    object CameraPermissionMissing : LogEvent("camera_permission_missing", level = LogLevel.ERROR, dataset = LogDataset.CAMERA, tags = listOf("permission", "failure"))
    object CameraBindFailed : LogEvent("camera_bind_failed", level = LogLevel.ERROR, dataset = LogDataset.CAMERA, tags = listOf("bind", "failure"))

    object SwitchConfigLoaded : LogEvent("switch_config_loaded", dataset = LogDataset.INPUT, tags = listOf("switches", "config"))
    object SwitchConfigEmpty : LogEvent("switch_config_empty", level = LogLevel.WARN, dataset = LogDataset.INPUT, tags = listOf("switches", "config"))
    object SwitchReloadTriggered : LogEvent("switch_reload_triggered", dataset = LogDataset.INPUT, tags = listOf("switches", "config"))
    object CameraSwitchAvailabilityChanged : LogEvent("camera_switch_availability_changed", dataset = LogDataset.INPUT, tags = listOf("switches", "camera"))


    object GesturePatternExecutionStarted : LogEvent("gesture_pattern_execution_started", dataset = LogDataset.INPUT, tags = listOf("gesture", "pattern"))
    object GesturePatternExecutionCompleted : LogEvent("gesture_pattern_execution_completed", dataset = LogDataset.INPUT, tags = listOf("gesture", "pattern"))
    object GesturePatternExecutionFailed : LogEvent("gesture_pattern_execution_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("gesture", "pattern", "failure"))
    object PatternStoreReadFailed : LogEvent("pattern_store_read_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("gesture", "pattern", "storage"))
    object PatternStoreWriteFailed : LogEvent("pattern_store_write_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("gesture", "pattern", "storage"))

    object MenuOpened : LogEvent("menu_opened", dataset = LogDataset.UI, tags = listOf("menu"))
    object MenuClosed : LogEvent("menu_closed", dataset = LogDataset.UI, tags = listOf("menu"))
    object MenuActionResolveFailed : LogEvent("menu_action_resolve_failed", level = LogLevel.ERROR, dataset = LogDataset.UI, tags = listOf("menu", "failure"))

    object SwitchStoreReadFailed : LogEvent("switch_store_read_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("switches", "storage"))
    object SwitchStoreWriteFailed : LogEvent("switch_store_write_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("switches", "storage"))
    object SwitchConflictDetected : LogEvent("switch_conflict_detected", level = LogLevel.WARN, dataset = LogDataset.INPUT, tags = listOf("switches", "conflict"))
    object SwitchSaveFailed : LogEvent("switch_save_failed", level = LogLevel.ERROR, dataset = LogDataset.INPUT, tags = listOf("switches", "failure"))

    object NodeTreeProcessingTimeout : LogEvent("node_tree_processing_timeout", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("nodes", "performance"))
    object NodeTreeTooLarge : LogEvent("node_tree_too_large", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("nodes", "performance"))
    object NodeExaminerFailed : LogEvent("node_examiner_failed", level = LogLevel.ERROR, dataset = LogDataset.SERVICE, tags = listOf("nodes", "failure"))
    object NodeExaminerCircuitBreakerTripped : LogEvent("node_examiner_circuit_breaker_tripped", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("nodes", "circuit_breaker"))

    object ServiceBridgeCommandDropped : LogEvent("service_bridge_command_dropped", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("bridge", "drop"))
    object ServiceBridgeEventDropped : LogEvent("service_bridge_event_dropped", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("bridge", "drop"))

    object IapLifecycle : LogEvent("iap_lifecycle", dataset = LogDataset.IAP, tags = listOf("lifecycle"))
    object PurchaseCapabilityChecked : LogEvent("purchase_capability_checked", dataset = LogDataset.IAP, tags = listOf("capability"))


    object AppSetupStageFailed : LogEvent("app_setup_stage_failed", level = LogLevel.ERROR, dataset = LogDataset.APP, tags = listOf("setup", "failure"))

    object MenuDynamicItemsLoadFailed : LogEvent("menu_dynamic_items_load_failed", level = LogLevel.ERROR, dataset = LogDataset.UI, tags = listOf("menu", "failure"))
    object MenuStackChanged : LogEvent("menu_stack_changed", dataset = LogDataset.UI, tags = listOf("menu", "stack"))


    object ScanModeChanged : LogEvent("scan_mode_changed", dataset = LogDataset.SERVICE, tags = listOf("scan", "mode"))
    object ScanCycleFailed : LogEvent("scan_cycle_failed", level = LogLevel.ERROR, dataset = LogDataset.SERVICE, tags = listOf("scan", "failure"))
    object ScanTargetMissing : LogEvent("scan_target_missing", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("scan", "target"))
    object TechniqueOverlayFailed : LogEvent("technique_overlay_failed", level = LogLevel.WARN, dataset = LogDataset.SERVICE, tags = listOf("technique", "overlay", "failure"))

    object GoogleSignInSupabaseError : LogEvent("google_sign_in_supabase_error", level = LogLevel.ERROR, dataset = LogDataset.AUTH, tags = listOf("google_sign_in", "failure"))
    object GoogleSignInClientError : LogEvent("google_sign_in_client_error", level = LogLevel.ERROR, dataset = LogDataset.AUTH, tags = listOf("google_sign_in", "failure"))

    object UserFeedbackSubmitted : LogEvent("user_feedback_submitted", dataset = LogDataset.FEEDBACK, tags = listOf("feedback"))
    object UserFeedbackSubmissionError : LogEvent("user_feedback_submission_error", level = LogLevel.ERROR, dataset = LogDataset.FEEDBACK, tags = listOf("feedback", "failure"))

    object OnDeviceAiFailed : LogEvent("on_device_ai_failed", level = LogLevel.ERROR, dataset = LogDataset.AI, tags = listOf("ai", "failure"))

}
