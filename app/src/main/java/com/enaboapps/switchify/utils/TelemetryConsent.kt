package com.enaboapps.switchify.utils

import com.enaboapps.switchify.backend.preferences.PreferenceManager

object TelemetryConsent {
    fun setEnabled(preferenceManager: PreferenceManager, enabled: Boolean) {
        preferenceManager.setTelemetryEnabled(enabled)
        SentryReporter.setEnabled(enabled)
    }
}
