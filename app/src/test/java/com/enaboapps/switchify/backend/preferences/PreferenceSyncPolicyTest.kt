package com.enaboapps.switchify.backend.preferences

import com.enaboapps.switchify.pc.storage.LegacyPcDataCleanup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferenceSyncPolicyTest {
    private val legacyKey = LegacyPcDataCleanup.LEGACY_PREFERENCE_KEYS.first()

    @Test
    fun ordinaryKeysSync() {
        assertTrue(PreferenceSyncPolicy.isSyncable(PreferenceManager.PREFERENCE_KEY_SCAN_RATE))
    }

    @Test
    fun blacklistedAndLegacyKeysDoNotSync() {
        PreferenceManager.Keys.BLACKLISTED_KEYS.forEach { assertFalse(it, PreferenceSyncPolicy.isSyncable(it)) }
        assertFalse(PreferenceSyncPolicy.isSyncable(legacyKey))
    }

    @Test
    fun syncableValuesKeepsEverySupportedType() {
        val values = mapOf<String, Any?>("s" to "text", "b" to true, "i" to 1, "l" to 2L, "f" to 1.5f)
        assertEquals(values, PreferenceSyncPolicy.syncableValues(values))
    }

    @Test
    fun syncableValuesDropsUnsupportedTypesAndNulls() {
        val values = mapOf<String, Any?>("set" to setOf("a"), "double" to 1.0, "missing" to null, "kept" to "yes")
        assertEquals(mapOf("kept" to "yes"), PreferenceSyncPolicy.syncableValues(values))
    }

    @Test
    fun syncableValuesDropsKeysThatMustStayOnTheDevice() {
        val values = mapOf<String, Any?>(
            PreferenceManager.PREFERENCE_KEY_PRO to true,
            legacyKey to "old",
            PreferenceManager.PREFERENCE_KEY_SCAN_RATE to 1000L
        )
        assertEquals(
            mapOf(PreferenceManager.PREFERENCE_KEY_SCAN_RATE to 1000L),
            PreferenceSyncPolicy.syncableValues(values)
        )
    }
}
