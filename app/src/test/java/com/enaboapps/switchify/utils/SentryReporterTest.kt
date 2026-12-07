package com.enaboapps.switchify.utils

import io.sentry.SentryLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SentryReporterTest {
    @Test
    fun mapsLogEventLevelsToSentryLevels() {
        assertEquals(SentryLevel.INFO, SentryReporter.sentryLevel(LogLevel.INFO))
        assertEquals(SentryLevel.WARNING, SentryReporter.sentryLevel(LogLevel.WARN))
        assertEquals(SentryLevel.ERROR, SentryReporter.sentryLevel(LogLevel.ERROR))
    }

    @Test
    fun levelAndDatasetWireValuesAreUnchanged() {
        assertEquals(listOf("info", "warn", "error"), LogLevel.entries.map { it.wireValue })
        assertEquals(
            listOf("app", "service", "onboarding", "input", "camera", "ui", "stats", "iap", "auth", "feedback", "ai", "pc"),
            LogDataset.entries.map { it.wireValue }
        )
    }

    @Test
    fun capturesErrorOnly() {
        assertFalse(SentryReporter.isCapturable(LogLevel.INFO))
        assertFalse(SentryReporter.isCapturable(LogLevel.WARN))
        assertTrue(SentryReporter.isCapturable(LogLevel.ERROR))
    }

    @Test
    fun infoEventsBecomeBreadcrumbs() {
        assertFalse(SentryReporter.isCapturable(LogEvent.AppLaunched.level))
        assertFalse(SentryReporter.isCapturable(LogEvent.MenuOpened.level))
    }

    @Test
    fun warnLevelProductEventsStayBreadcrumbs() {
        assertFalse(SentryReporter.isCapturable(LogEvent.TrialExpired.level))
        assertFalse(SentryReporter.isCapturable(LogEvent.TrialWarningShown.level))
        assertFalse(SentryReporter.isCapturable(LogEvent.ScanTargetMissing.level))
    }

    @Test
    fun errorEventsAreCaptured() {
        assertTrue(SentryReporter.isCapturable(LogEvent.GoogleSignInSupabaseError.level))
        assertTrue(SentryReporter.isCapturable(LogEvent.ScanCycleFailed.level))
        assertTrue(SentryReporter.isCapturable(LogEvent.CameraBindFailed.level))
    }

    @Test
    fun truncatesOversizedExtras() {
        val truncated = SentryReporter.stringifyExtra("x".repeat(20_000))

        assertEquals(8 * 1024, truncated.length)
    }

    @Test
    fun stringifiesNonStringExtras() {
        assertEquals("42", SentryReporter.stringifyExtra(42))
        assertEquals("true", SentryReporter.stringifyExtra(true))
    }
}
